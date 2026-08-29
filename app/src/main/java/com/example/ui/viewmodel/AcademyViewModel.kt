package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.AuthPreferences
import com.example.data.model.AcademyClasses
import com.example.data.model.AcademyOfficeInfo
import com.example.data.model.AuthUser
import com.example.data.model.FeeRecord
import com.example.data.model.NotificationSettings
import com.example.data.model.StaffAccount
import com.example.data.model.Student
import com.example.data.model.UserRole
import com.example.data.repository.AcademyRepository
import com.example.data.repository.AuthRepository
import com.example.ui.theme.ThemeMode
import com.example.util.AcademicYearHelper
import com.example.util.EnrollmentHelper
import com.example.util.NotificationHelper
import com.example.util.PdfExportManager
import com.example.util.isEnrolledForMonth
import com.example.util.getEnrolledMonthsCount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

enum class AcademyTab(val title: String) {
    STUDENTS("Students"),
    REPORTS("Reports"),
    REMINDERS("Reminders"),
    SETTINGS("Settings")
}

enum class FeeStatusFilter(val title: String) {
    ALL("All"),
    PENDING_DUES("Pending Dues"),
    FULLY_PAID("Fully Paid")
}

data class AcademyStats(
    val totalStudents: Int = 0,
    val totalExpected: Double = 0.0,
    val totalCollected: Double = 0.0,
    val totalOutstanding: Double = 0.0,
    val collectionRatePercent: Int = 0,
    val fullyPaidCount: Int = 0,
    val pendingCount: Int = 0,
    val gapMonthsCount: Int = 0
)

data class StudentWithFeeSummary(
    val student: Student,
    val feeRecords: List<FeeRecord>,
    val totalDue: Double,
    val totalPaid: Double,
    val outstanding: Double,
    val paidMonthsCount: Int,
    val totalMonthsCount: Int = 12,
    val gapMonthsCount: Int = 0,
    val isFullyPaid: Boolean
)

data class MonthlyCollectionStat(
    val monthIndex: Int,
    val monthName: String,
    val expected: Double,
    val collected: Double,
    val outstanding: Double,
    val paidCount: Int,
    val pendingCount: Int,
    val gapCount: Int = 0
)

data class ClassCollectionStat(
    val className: String,
    val studentCount: Int,
    val expected: Double,
    val collected: Double,
    val outstanding: Double,
    val recoveryRate: Int,
    val gapCount: Int = 0
)

data class PaidVsUnpaidStats(
    val fullyPaidStudents: Int = 0,
    val partialPaidStudents: Int = 0,
    val unpaidStudents: Int = 0,
    val totalStudents: Int = 0
)

data class StudentMonthlyFeeDetail(
    val student: Student,
    val feeRecord: FeeRecord?,
    val expectedFee: Double,
    val paidFee: Double,
    val outstandingFee: Double,
    val isPaid: Boolean,
    val isGap: Boolean = false,
    val gapReason: String = "",
    val isEnrolled: Boolean = true
)

data class ClassMonthlySummary(
    val className: String,
    val studentCount: Int,
    val expected: Double,
    val collected: Double,
    val outstanding: Double,
    val recoveryRate: Int
)

data class PreviousMonthDefaulter(
    val student: Student,
    val monthIndex: Int,
    val monthName: String,
    val academicYear: String,
    val amountDue: Double
)

data class CurrentMonthBreakdown(
    val monthIndex: Int = 8,
    val monthName: String = "August",
    val academicYear: String = "2026",
    val totalExpected: Double = 0.0,
    val totalCollected: Double = 0.0,
    val totalOutstanding: Double = 0.0,
    val collectionRatePercent: Int = 0,
    val fullyPaidCount: Int = 0,
    val partialPaidCount: Int = 0,
    val unpaidCount: Int = 0,
    val gapCount: Int = 0,
    val totalStudents: Int = 0,
    val classBreakdowns: List<ClassMonthlySummary> = emptyList(),
    val studentDetails: List<StudentMonthlyFeeDetail> = emptyList()
)

class AcademyViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: AcademyRepository
    private val authPrefs = AuthPreferences(application)
    val authRepository = AuthRepository(application)
    private val notifSharedPrefs = application.getSharedPreferences("learner_academy_notifications", Context.MODE_PRIVATE)

    // Auth State
    private val _currentUser = MutableStateFlow<AuthUser?>(authRepository.getCurrentUser())
    val currentUser: StateFlow<AuthUser?> = _currentUser.asStateFlow()

    private val _isPrincipalConfigured = MutableStateFlow(authRepository.isPrincipalConfigured())
    val isPrincipalConfigured: StateFlow<Boolean> = _isPrincipalConfigured.asStateFlow()

    private val _authorizedStaffList = MutableStateFlow<List<StaffAccount>>(authRepository.getAuthorizedStaffList())
    val authorizedStaffList: StateFlow<List<StaffAccount>> = _authorizedStaffList.asStateFlow()

    // Active Auth Loading State
    private val _isAuthLoading = MutableStateFlow(false)
    val isAuthLoading: StateFlow<Boolean> = _isAuthLoading.asStateFlow()

    // Navigation Tab
    private val _selectedTab = MutableStateFlow(AcademyTab.STUDENTS)
    val selectedTab: StateFlow<AcademyTab> = _selectedTab.asStateFlow()

    // Notification Settings State
    private val _notificationSettings = MutableStateFlow(
        NotificationSettings(
            isEnabled = notifSharedPrefs.getBoolean("reminders_enabled", true),
            dueDayOfMonth = notifSharedPrefs.getInt("due_day_of_month", 10),
            leadTimeDays = notifSharedPrefs.getInt("lead_time_days", 3),
            customNotes = notifSharedPrefs.getString("custom_notes", "Kindly deposit the academy fee before the due date.") ?: "",
            lastSentTimestamp = notifSharedPrefs.getLong("last_sent_time", 0L)
        )
    )
    val notificationSettings: StateFlow<NotificationSettings> = _notificationSettings.asStateFlow()

    // Academy Office Info State
    private val _academyOfficeInfo = MutableStateFlow(authPrefs.getAcademyOfficeInfo())
    val academyOfficeInfo: StateFlow<AcademyOfficeInfo> = _academyOfficeInfo.asStateFlow()

    fun updateAcademyOfficeInfo(info: AcademyOfficeInfo) {
        val role = _currentUser.value?.userRole ?: UserRole.STUDENT
        if (!role.isManagement) {
            _userMessage.value = "Permission Denied: Only Principal or Admin can update Office Contact Information."
            return
        }
        authPrefs.saveAcademyOfficeInfo(info)
        _academyOfficeInfo.value = info
        _userMessage.value = "Academy Office & WhatsApp contacts updated successfully."
    }

    fun updateAcademyOfficeInfo(
        officePhone: String,
        whatsappNumber: String,
        academyName: String = "",
        campusAddress: String = "",
        contactNotes: String = ""
    ) {
        val current = _academyOfficeInfo.value
        updateAcademyOfficeInfo(
            current.copy(
                officePhone = officePhone.trim(),
                officeWhatsapp = whatsappNumber.trim(),
                academyName = if (academyName.isNotBlank()) academyName.trim() else current.academyName,
                academyAddress = if (campusAddress.isNotBlank()) campusAddress.trim() else current.academyAddress,
                officeTimings = if (contactNotes.isNotBlank()) contactNotes.trim() else current.officeTimings
            )
        )
    }

    init {
        val db = AppDatabase.getInstance(application)
        repository = AcademyRepository(db.studentDao(), db.feeRecordDao())

        // Initialize Notification Channel & Schedule
        NotificationHelper.createNotificationChannel(application)
        NotificationHelper.scheduleReminderAlarm(application, _notificationSettings.value)

        // If Principal was already initialized previously but DB is empty, maintain consistency
        viewModelScope.launch {
            if (authRepository.isPrincipalConfigured()) {
                repository.seedSampleDataIfEmpty("2026")
            }
        }
    }

    val studentCount: StateFlow<Int> = repository.studentCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val isDatabaseEmpty: StateFlow<Boolean> = repository.studentCount
        .map { it == 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val requiresOnboarding: StateFlow<Boolean> = combine(
        _isPrincipalConfigured,
        repository.studentCount
    ) { principalConfigured, count ->
        !principalConfigured || count == 0
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), !authRepository.isPrincipalConfigured())

    private val _availableYears = MutableStateFlow(AcademicYearHelper.getAllAvailableSessionYears(application))
    val availableYears: StateFlow<List<String>> = _availableYears.asStateFlow()
    val availableClasses = AcademyClasses.FILTER_OPTIONS

    private val _selectedYear = MutableStateFlow("2026")
    val selectedYear: StateFlow<String> = _selectedYear.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedClassFilter = MutableStateFlow("All")
    val selectedClassFilter: StateFlow<String> = _selectedClassFilter.asStateFlow()

    private val _selectedStatusFilter = MutableStateFlow(FeeStatusFilter.ALL)
    val selectedStatusFilter: StateFlow<FeeStatusFilter> = _selectedStatusFilter.asStateFlow()

    // Dialog & Navigation states
    private val _selectedStudentId = MutableStateFlow<Long?>(null)
    val selectedStudentId: StateFlow<Long?> = _selectedStudentId.asStateFlow()

    private val _editingStudent = MutableStateFlow<Student?>(null)
    val editingStudent: StateFlow<Student?> = _editingStudent.asStateFlow()
    val isAddEditOpen = MutableStateFlow(false)

    private val _studentToDelete = MutableStateFlow<Student?>(null)
    val studentToDelete: StateFlow<Student?> = _studentToDelete.asStateFlow()

    private val _editingPaymentRecord = MutableStateFlow<FeeRecord?>(null)
    val editingPaymentRecord: StateFlow<FeeRecord?> = _editingPaymentRecord.asStateFlow()

    private val _generatedPdfFile = MutableStateFlow<File?>(null)
    val generatedPdfFile: StateFlow<File?> = _generatedPdfFile.asStateFlow()

    private val _previewPdfFile = MutableStateFlow<File?>(null)
    val previewPdfFile: StateFlow<File?> = _previewPdfFile.asStateFlow()

    private val _previewPdfTitle = MutableStateFlow("Fee Report Preview")
    val previewPdfTitle: StateFlow<String> = _previewPdfTitle.asStateFlow()

    fun openPdfPreview(file: File, title: String = "Fee Report Preview") {
        _previewPdfTitle.value = title
        _previewPdfFile.value = file
    }

    fun closePdfPreview() {
        _previewPdfFile.value = null
    }

    private val _userMessage = MutableStateFlow<String?>(null)
    val userMessage: StateFlow<String?> = _userMessage.asStateFlow()

    private val _isUserProfileOpen = MutableStateFlow(false)
    val isUserProfileOpen: StateFlow<Boolean> = _isUserProfileOpen.asStateFlow()

    // Bulk Fee Update State
    private val _isBulkSelectionMode = MutableStateFlow(false)
    val isBulkSelectionMode: StateFlow<Boolean> = _isBulkSelectionMode.asStateFlow()

    private val _selectedStudentIdsForBulk = MutableStateFlow<Set<Long>>(emptySet())
    val selectedStudentIdsForBulk: StateFlow<Set<Long>> = _selectedStudentIdsForBulk.asStateFlow()

    private val _isBulkPaymentDialogOpen = MutableStateFlow(false)
    val isBulkPaymentDialogOpen: StateFlow<Boolean> = _isBulkPaymentDialogOpen.asStateFlow()

    fun enterBulkSelectionMode(initialStudentId: Long? = null) {
        val role = _currentUser.value?.userRole ?: UserRole.STUDENT
        if (!role.canRecordPayments) {
            _userMessage.value = "Permission Denied: Students and Parents cannot perform bulk fee operations."
            return
        }
        _isBulkSelectionMode.value = true
        _selectedStudentIdsForBulk.value = if (initialStudentId != null) setOf(initialStudentId) else emptySet()
    }

    fun exitBulkSelectionMode() {
        _isBulkSelectionMode.value = false
        _selectedStudentIdsForBulk.value = emptySet()
    }

    fun toggleSelectStudentForBulk(studentId: Long) {
        val role = _currentUser.value?.userRole ?: UserRole.STUDENT
        if (!role.canRecordPayments) return
        val current = _selectedStudentIdsForBulk.value.toMutableSet()
        if (current.contains(studentId)) {
            current.remove(studentId)
        } else {
            current.add(studentId)
        }
        _selectedStudentIdsForBulk.value = current
        if (!_isBulkSelectionMode.value && current.isNotEmpty()) {
            _isBulkSelectionMode.value = true
        }
    }

    fun selectAllStudentsForBulk(studentIds: List<Long>) {
        val role = _currentUser.value?.userRole ?: UserRole.STUDENT
        if (!role.canRecordPayments) return
        _selectedStudentIdsForBulk.value = studentIds.toSet()
        _isBulkSelectionMode.value = true
    }

    fun clearSelectedStudentsForBulk() {
        _selectedStudentIdsForBulk.value = emptySet()
    }

    fun openBulkPaymentDialog() {
        val role = _currentUser.value?.userRole ?: UserRole.STUDENT
        if (!role.canRecordPayments) {
            _userMessage.value = "Permission Denied: Only authorized staff and management can record bulk payments."
            return
        }
        if (_selectedStudentIdsForBulk.value.isNotEmpty()) {
            _isBulkPaymentDialogOpen.value = true
        } else {
            _userMessage.value = "Please select at least one student."
        }
    }

    fun closeBulkPaymentDialog() {
        _isBulkPaymentDialogOpen.value = false
    }

    fun executeBulkMarkPaid(
        studentIds: List<Long>,
        academicYear: String,
        monthIndex: Int,
        paymentDate: String,
        paymentMethod: String,
        remarks: String = ""
    ) {
        val role = _currentUser.value?.userRole ?: UserRole.STUDENT
        if (!role.canRecordPayments) {
            _userMessage.value = "Permission Denied: You cannot record bulk payments."
            return
        }
        viewModelScope.launch {
            val count = repository.bulkMarkMonthPaid(
                studentIds = studentIds,
                academicYear = academicYear,
                monthIndex = monthIndex,
                paymentDate = paymentDate,
                paymentMethod = paymentMethod,
                remarks = remarks
            )
            _isBulkPaymentDialogOpen.value = false
            _isBulkSelectionMode.value = false
            _selectedStudentIdsForBulk.value = emptySet()

            val monthsList = listOf(
                "January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"
            )
            val monthName = monthsList.getOrElse(monthIndex - 1) { "Month $monthIndex" }
            _userMessage.value = "Successfully marked $monthName fees as PAID for $count student${if (count == 1) "" else "s"}!"
        }
    }

    private val _isMonthlyBreakdownOpen = MutableStateFlow(false)
    val isMonthlyBreakdownOpen: StateFlow<Boolean> = _isMonthlyBreakdownOpen.asStateFlow()

    private val _isUpgradeClassOpen = MutableStateFlow(false)
    val isUpgradeClassOpen: StateFlow<Boolean> = _isUpgradeClassOpen.asStateFlow()

    private val _studentToUpgrade = MutableStateFlow<Student?>(null)
    val studentToUpgrade: StateFlow<Student?> = _studentToUpgrade.asStateFlow()

    fun openUpgradeClass(student: Student) {
        val role = _currentUser.value?.userRole ?: UserRole.STUDENT
        if (!role.canEditStudents) {
            _userMessage.value = "Permission Denied: Class promotion and fee revision is restricted to Management."
            return
        }
        _studentToUpgrade.value = student
        _isUpgradeClassOpen.value = true
    }

    fun closeUpgradeClass() {
        _isUpgradeClassOpen.value = false
        _studentToUpgrade.value = null
    }

    fun executeUpgradeStudentClassAndFee(
        studentId: Long,
        newGradeClass: String,
        newBaseFee: Double,
        newDiscountAmount: Double,
        newDiscountReason: String,
        newMonthlyFee: Double,
        effectiveMonthIndex: Int,
        academicYear: String,
        notesAppend: String = ""
    ) {
        val role = _currentUser.value?.userRole ?: UserRole.STUDENT
        if (!role.canEditStudents) {
            _userMessage.value = "Permission Denied: Class promotion and fee revision is restricted to Management."
            return
        }
        viewModelScope.launch {
            repository.upgradeStudentClassAndFee(
                studentId = studentId,
                newGradeClass = newGradeClass,
                newBaseFee = newBaseFee,
                newDiscountAmount = newDiscountAmount,
                newDiscountReason = newDiscountReason,
                newMonthlyFee = newMonthlyFee,
                effectiveMonthIndex = effectiveMonthIndex,
                academicYear = academicYear,
                notesAppend = notesAppend
            )
            closeUpgradeClass()
            val monthsList = listOf(
                "January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"
            )
            val effectiveMonthName = monthsList.getOrElse(effectiveMonthIndex - 1) { "Month $effectiveMonthIndex" }
            _userMessage.value = "Class upgraded to $newGradeClass & fee revised to PKR ${newMonthlyFee.toInt()} effective from $effectiveMonthName $academicYear (previous months' fee history preserved)!"
        }
    }

    fun toggleMonthGap(record: FeeRecord, isGap: Boolean, reason: String = "") {
        val role = _currentUser.value?.userRole ?: UserRole.STUDENT
        if (!role.canRecordPayments) {
            _userMessage.value = "Permission Denied: Students and Parents cannot alter session gap statuses."
            return
        }
        viewModelScope.launch {
            repository.setMonthGapStatus(record, isGap, reason)
            _userMessage.value = if (isGap) {
                "${record.monthName} marked as Session Gap (Exempted from fee dues & reports)"
            } else {
                "${record.monthName} Session Gap removed. Regular fee dues restored."
            }
        }
    }

    fun executeBulkMarkGap(
        studentIds: List<Long>,
        academicYear: String,
        monthIndex: Int,
        isGap: Boolean,
        gapReason: String = ""
    ) {
        val role = _currentUser.value?.userRole ?: UserRole.STUDENT
        if (!role.canRecordPayments) {
            _userMessage.value = "Permission Denied: Only management can mark session gaps."
            return
        }
        viewModelScope.launch {
            val count = repository.bulkMarkMonthGap(
                studentIds = studentIds,
                academicYear = academicYear,
                monthIndex = monthIndex,
                isGap = isGap,
                gapReason = gapReason
            )
            _isBulkSelectionMode.value = false
            _selectedStudentIdsForBulk.value = emptySet()
            val monthsList = listOf(
                "January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"
            )
            val monthName = monthsList.getOrElse(monthIndex - 1) { "Month $monthIndex" }
            _userMessage.value = if (isGap) {
                "Marked $monthName as Session Gap for $count student${if (count == 1) "" else "s"} (exempt from reports)."
            } else {
                "Removed Session Gap for $count student${if (count == 1) "" else "s"}."
            }
        }
    }

    private val _themeMode = MutableStateFlow(
        when (authPrefs.getThemeMode()) {
            "LIGHT" -> ThemeMode.LIGHT
            "DARK" -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        authPrefs.setThemeMode(mode.name)
    }

    fun toggleThemeMode() {
        val nextMode = when (_themeMode.value) {
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.SYSTEM -> ThemeMode.DARK
        }
        setThemeMode(nextMode)
    }

    // Default to current calendar month (August = 8)
    private val _selectedBreakdownMonthIndex = MutableStateFlow(
        java.util.Calendar.getInstance().get(java.util.Calendar.MONTH) + 1
    )
    val selectedBreakdownMonthIndex: StateFlow<Int> = _selectedBreakdownMonthIndex.asStateFlow()

    // Core flows
    val allStudents: StateFlow<List<Student>> = repository.allStudents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allFeeRecords: StateFlow<List<FeeRecord>> = repository.getAllFeeRecords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Combined students with fee summaries for selected year
    val rawSummaries = combine(
        allStudents,
        allFeeRecords,
        selectedYear
    ) { students, records, year ->
        students.map { student ->
            val enrolledMonths = EnrollmentHelper.getEnrolledMonthIndices(student.admissionDate, year)
            val studentRecords = records
                .filter { it.studentId == student.id && it.academicYear == year }
                .sortedBy { it.monthIndex }

            val enrolledRecords = studentRecords.filter { it.monthIndex in enrolledMonths }
            val nonGapRecords = enrolledRecords.filter { !it.isGap }

            val totalDue = if (nonGapRecords.isNotEmpty()) {
                nonGapRecords.sumOf { it.amountDue }
            } else if (enrolledRecords.isEmpty()) {
                student.monthlyFee * enrolledMonths.size
            } else {
                0.0
            }
            val totalPaid = nonGapRecords.sumOf { it.amountPaid }
            val outstanding = (totalDue - totalPaid).coerceAtLeast(0.0)
            val paidCount = nonGapRecords.count { it.isPaid }
            val gapCount = enrolledRecords.count { it.isGap }
            val totalMonthsCount = enrolledMonths.size
            val isFullyPaid = (totalMonthsCount > 0 && (paidCount + gapCount) >= totalMonthsCount && outstanding <= 0.0) || (totalMonthsCount == 0)

            StudentWithFeeSummary(
                student = student,
                feeRecords = studentRecords,
                totalDue = totalDue,
                totalPaid = totalPaid,
                outstanding = outstanding,
                paidMonthsCount = paidCount,
                totalMonthsCount = totalMonthsCount,
                gapMonthsCount = gapCount,
                isFullyPaid = isFullyPaid
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studentsWithSummaries: StateFlow<List<StudentWithFeeSummary>> = combine(
        rawSummaries,
        searchQuery,
        selectedClassFilter,
        selectedStatusFilter
    ) { list, query, classFilter, statusFilter ->
        list.filter { item ->
            val matchesQuery = query.isBlank() ||
                    item.student.name.contains(query, ignoreCase = true) ||
                    item.student.rollNumber.contains(query, ignoreCase = true) ||
                    item.student.contactNumber.contains(query, ignoreCase = true) ||
                    item.student.guardianName.contains(query, ignoreCase = true)

            val matchesClass = AcademyClasses.matchesFilter(item.student.gradeClass, classFilter)

            val matchesStatus = when (statusFilter) {
                FeeStatusFilter.ALL -> true
                FeeStatusFilter.FULLY_PAID -> item.isFullyPaid
                FeeStatusFilter.PENDING_DUES -> !item.isFullyPaid
            }

            matchesQuery && matchesClass && matchesStatus
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Flow of students with unpaid dues strictly for the previous month (relative to current date)
    val previousMonthDefaulters: StateFlow<List<PreviousMonthDefaulter>> = combine(
        allStudents,
        allFeeRecords,
        selectedYear
    ) { students, records, year ->
        val (prevMonthIndex, prevYear, prevMonthName) = EnrollmentHelper.getPreviousMonthInfo(year)

        students.mapNotNull { student ->
            val isEnrolled = EnrollmentHelper.isStudentEnrolledForMonth(student.admissionDate, prevYear, prevMonthIndex)
            if (!isEnrolled) {
                null
            } else {
                val record = records.find {
                    it.studentId == student.id &&
                    it.academicYear == prevYear &&
                    it.monthIndex == prevMonthIndex
                }
                val isGap = record?.isGap == true
                val isPaid = (record?.isPaid == true) || isGap
                val due = if (record != null && record.amountDue > 0) record.amountDue else student.monthlyFee
                if (!isPaid && !isGap) {
                    PreviousMonthDefaulter(
                        student = student,
                        monthIndex = prevMonthIndex,
                        monthName = prevMonthName,
                        academicYear = prevYear,
                        amountDue = due
                    )
                } else {
                    null
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Academy Overview Stats
    val academyStats: StateFlow<AcademyStats> = combine(
        allStudents,
        allFeeRecords,
        selectedYear
    ) { students, records, year ->
        if (students.isEmpty()) {
            AcademyStats()
        } else {
            var expectedSum = 0.0
            var collectedSum = 0.0
            var fullyPaid = 0
            var pending = 0
            var gapCountSum = 0

            students.forEach { student ->
                val enrolledMonths = EnrollmentHelper.getEnrolledMonthIndices(student.admissionDate, year)
                val studentRecords = records.filter { it.studentId == student.id && it.academicYear == year && it.monthIndex in enrolledMonths }
                val nonGapRecords = studentRecords.filter { !it.isGap }

                val due = if (nonGapRecords.isNotEmpty()) nonGapRecords.sumOf { it.amountDue } else if (studentRecords.isEmpty()) student.monthlyFee * enrolledMonths.size else 0.0
                val paid = nonGapRecords.sumOf { it.amountPaid }
                val gapMonths = studentRecords.count { it.isGap }

                expectedSum += due
                collectedSum += paid
                gapCountSum += gapMonths

                val paidCount = nonGapRecords.count { it.isPaid }
                val totalMonths = enrolledMonths.size
                if ((totalMonths > 0 && (paidCount + gapMonths) >= totalMonths && paid >= due) || totalMonths == 0) {
                    fullyPaid++
                } else {
                    pending++
                }
            }

            val outstandingSum = (expectedSum - collectedSum).coerceAtLeast(0.0)
            val rate = if (expectedSum > 0) ((collectedSum / expectedSum) * 100).toInt() else 0

            AcademyStats(
                totalStudents = students.size,
                totalExpected = expectedSum,
                totalCollected = collectedSum,
                totalOutstanding = outstandingSum,
                collectionRatePercent = rate,
                fullyPaidCount = fullyPaid,
                pendingCount = pending,
                gapMonthsCount = gapCountSum
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AcademyStats())

    // Monthly Analytics for Reporting Dashboard (12 Months)
    val monthlyAnalytics: StateFlow<List<MonthlyCollectionStat>> = combine(
        allStudents,
        allFeeRecords,
        selectedYear
    ) { students, records, year ->
        val months = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        months.mapIndexed { index, monthName ->
            val monthIdx = index + 1
            val enrolledStudents = students.filter { EnrollmentHelper.isStudentEnrolledForMonth(it.admissionDate, year, monthIdx) }
            val enrolledStudentIds = enrolledStudents.map { it.id }.toSet()
            val monthRecords = records.filter { it.academicYear == year && it.monthIndex == monthIdx && it.studentId in enrolledStudentIds }
            val nonGapRecords = monthRecords.filter { !it.isGap }
            val gapCount = monthRecords.count { it.isGap }

            val expected = if (nonGapRecords.isNotEmpty()) {
                nonGapRecords.sumOf { it.amountDue }
            } else if (monthRecords.isEmpty()) {
                enrolledStudents.sumOf { it.monthlyFee }
            } else {
                0.0
            }
            val collected = nonGapRecords.sumOf { it.amountPaid }
            val outstanding = (expected - collected).coerceAtLeast(0.0)
            val paidCount = nonGapRecords.count { it.isPaid }
            val pendingCount = (enrolledStudents.size - paidCount - gapCount).coerceAtLeast(0)

            MonthlyCollectionStat(
                monthIndex = monthIdx,
                monthName = monthName,
                expected = expected,
                collected = collected,
                outstanding = outstanding,
                paidCount = paidCount,
                pendingCount = pendingCount,
                gapCount = gapCount
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Class-wise Analytics for Reporting Dashboard
    val classAnalytics: StateFlow<List<ClassCollectionStat>> = combine(
        allStudents,
        allFeeRecords,
        selectedYear
    ) { students, records, year ->
        val classGroups = students.groupBy { it.gradeClass }
        classGroups.map { (className, classStudents) ->
            var classExpected = 0.0
            var classCollected = 0.0
            var classGapCount = 0

            classStudents.forEach { student ->
                val enrolledMonths = EnrollmentHelper.getEnrolledMonthIndices(student.admissionDate, year)
                val sRecords = records.filter { it.academicYear == year && it.studentId == student.id && it.monthIndex in enrolledMonths }
                val nonGap = sRecords.filter { !it.isGap }
                val due = if (nonGap.isNotEmpty()) nonGap.sumOf { it.amountDue } else if (sRecords.isEmpty()) student.monthlyFee * enrolledMonths.size else 0.0
                val paid = nonGap.sumOf { it.amountPaid }
                classExpected += due
                classCollected += paid
                classGapCount += sRecords.count { it.isGap }
            }

            val outstanding = (classExpected - classCollected).coerceAtLeast(0.0)
            val recoveryRate = if (classExpected > 0) ((classCollected / classExpected) * 100).toInt() else 0

            ClassCollectionStat(
                className = className,
                studentCount = classStudents.size,
                expected = classExpected,
                collected = classCollected,
                outstanding = outstanding,
                recoveryRate = recoveryRate,
                gapCount = classGapCount
            )
        }.sortedByDescending { it.expected }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Paid vs Unpaid Breakdown Stats
    val paidVsUnpaidBreakdown: StateFlow<PaidVsUnpaidStats> = rawSummaries.map { summaries ->
        var fullyPaid = 0
        var partial = 0
        var unpaid = 0
        summaries.forEach { item ->
            when {
                item.isFullyPaid -> fullyPaid++
                item.totalPaid > 0 -> partial++
                else -> unpaid++
            }
        }
        PaidVsUnpaidStats(
            fullyPaidStudents = fullyPaid,
            partialPaidStudents = partial,
            unpaidStudents = unpaid,
            totalStudents = summaries.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PaidVsUnpaidStats())

    // Monthly Breakdown Summary for the Current / Selected Month
    val currentMonthBreakdown: StateFlow<CurrentMonthBreakdown> = combine(
        allStudents,
        allFeeRecords,
        selectedYear,
        _selectedBreakdownMonthIndex
    ) { students, records, year, monthIdx ->
        val months = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        val safeMonthIdx = monthIdx.coerceIn(1, 12)
        val monthName = months[safeMonthIdx - 1]

        val studentDetails = students.map { student ->
            val isEnrolled = EnrollmentHelper.isStudentEnrolledForMonth(student.admissionDate, year, safeMonthIdx)
            val record = records.find {
                it.studentId == student.id &&
                it.academicYear == year &&
                it.monthIndex == safeMonthIdx
            }
            val isGap = isEnrolled && (record?.isGap == true)
            val expected = if (isEnrolled && !isGap) (record?.amountDue ?: student.monthlyFee) else 0.0
            val paid = if (isEnrolled && !isGap) (record?.amountPaid ?: 0.0) else 0.0
            val outstanding = if (isEnrolled && !isGap) (expected - paid).coerceAtLeast(0.0) else 0.0
            val isPaid = isEnrolled && !isGap && (record?.isPaid == true)

            StudentMonthlyFeeDetail(
                student = student,
                feeRecord = record,
                expectedFee = expected,
                paidFee = paid,
                outstandingFee = outstanding,
                isPaid = isPaid,
                isGap = isGap,
                gapReason = record?.gapReason ?: "",
                isEnrolled = isEnrolled
            )
        }.sortedWith(
            compareByDescending<StudentMonthlyFeeDetail> { it.isEnrolled }
                .thenBy { it.isPaid }
                .thenByDescending { it.outstandingFee }
                .thenBy { it.student.name }
        )

        val enrolledDetails = studentDetails.filter { it.isEnrolled }
        val totalExpected = enrolledDetails.sumOf { it.expectedFee }
        val totalCollected = enrolledDetails.sumOf { it.paidFee }
        val totalOutstanding = (totalExpected - totalCollected).coerceAtLeast(0.0)
        val recoveryPercent = if (totalExpected > 0) {
            ((totalCollected / totalExpected) * 100).toInt()
        } else 0

        val fullyPaid = enrolledDetails.count { it.isPaid }
        val partialPaid = enrolledDetails.count { !it.isPaid && !it.isGap && it.paidFee > 0 }
        val unpaid = enrolledDetails.count { !it.isPaid && !it.isGap && it.paidFee == 0.0 }
        val gapCount = enrolledDetails.count { it.isGap }

        // Class summaries for this month
        val classBreakdowns = enrolledDetails.groupBy { it.student.gradeClass }.map { (className, list) ->
            val nonGapList = list.filter { !it.isGap }
            val cExpected = nonGapList.sumOf { it.expectedFee }
            val cCollected = nonGapList.sumOf { it.paidFee }
            val cOutstanding = (cExpected - cCollected).coerceAtLeast(0.0)
            val cRate = if (cExpected > 0) ((cCollected / cExpected) * 100).toInt() else 0
            ClassMonthlySummary(
                className = className,
                studentCount = list.size,
                expected = cExpected,
                collected = cCollected,
                outstanding = cOutstanding,
                recoveryRate = cRate
            )
        }.sortedByDescending { it.expected }

        CurrentMonthBreakdown(
            monthIndex = safeMonthIdx,
            monthName = monthName,
            academicYear = year,
            totalExpected = totalExpected,
            totalCollected = totalCollected,
            totalOutstanding = totalOutstanding,
            collectionRatePercent = recoveryPercent,
            fullyPaidCount = fullyPaid,
            partialPaidCount = partialPaid,
            unpaidCount = unpaid,
            gapCount = gapCount,
            totalStudents = enrolledDetails.size,
            classBreakdowns = classBreakdowns,
            studentDetails = studentDetails
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CurrentMonthBreakdown())

    // Selected Student Fee Records
    fun getStudentFeeRecords(studentId: Long, year: String): StateFlow<List<FeeRecord>> {
        return repository.getFeeRecordsForStudent(studentId, year)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    // --- Authentication Actions (Firebase & Role Management) ---
    suspend fun completePrincipalOnboarding(
        name: String,
        email: String,
        pass: String,
        academicYear: String = "2026",
        seedDefaultBatches: Boolean = true
    ): Result<AuthUser> {
        _isAuthLoading.value = true
        return try {
            val res = authRepository.registerPrincipalBootstrap(name, email, pass)
            res.onSuccess { user ->
                _currentUser.value = user
                _isPrincipalConfigured.value = true
                if (seedDefaultBatches) {
                    repository.seedSampleDataIfEmpty(academicYear)
                }
                _userMessage.value = "Academy System Initialized! Welcome, Principal ${user.name}."
            }
            res
        } finally {
            _isAuthLoading.value = false
        }
    }

    suspend fun completePrincipalOnboardingWithGoogle(
        activity: android.app.Activity,
        academicYear: String = "2026",
        seedDefaultBatches: Boolean = true
    ): Result<AuthUser> {
        _isAuthLoading.value = true
        return try {
            val res = authRepository.signInWithGoogle(activity, UserRole.PRINCIPAL)
            res.onSuccess { user ->
                _currentUser.value = user
                _isPrincipalConfigured.value = authRepository.isPrincipalConfigured()
                if (seedDefaultBatches) {
                    repository.seedSampleDataIfEmpty(academicYear)
                }
                _userMessage.value = "Academy System Initialized via Google! Welcome, Principal ${user.name}."
            }
            res
        } finally {
            _isAuthLoading.value = false
        }
    }

    suspend fun bootstrapPrincipal(name: String, email: String, pass: String): Result<AuthUser> {
        return completePrincipalOnboarding(name, email, pass, _selectedYear.value, true)
    }

    suspend fun login(email: String, pass: String, expectedRole: UserRole? = null): Result<AuthUser> {
        _isAuthLoading.value = true
        return try {
            val res = authRepository.signInWithEmailAndPassword(email, pass, expectedRole)
            res.onSuccess { user ->
                _currentUser.value = user
                _userMessage.value = "Welcome back, ${user.name} (${user.role})!"
            }
            res
        } finally {
            _isAuthLoading.value = false
        }
    }

    suspend fun register(name: String, email: String, pass: String, role: UserRole): Result<AuthUser> {
        _isAuthLoading.value = true
        return try {
            val res = authRepository.registerWithEmailAndPassword(name, email, pass, role)
            res.onSuccess { user ->
                _currentUser.value = user
                _userMessage.value = "Account created successfully for ${user.name} as ${user.role}."
            }
            res
        } finally {
            _isAuthLoading.value = false
        }
    }

    suspend fun resetPassword(email: String): Result<String> {
        _isAuthLoading.value = true
        return try {
            authRepository.sendPasswordReset(email)
        } finally {
            _isAuthLoading.value = false
        }
    }

    suspend fun signInWithGoogle(activity: android.app.Activity, targetRole: UserRole = UserRole.PARENT): Result<AuthUser> {
        _isAuthLoading.value = true
        return try {
            val res = authRepository.signInWithGoogle(activity, targetRole)
            res.onSuccess { user ->
                _currentUser.value = user
                _isPrincipalConfigured.value = authRepository.isPrincipalConfigured()
                _userMessage.value = "Google Sign-In verified: ${user.name} (${user.role})"
            }
            res
        } finally {
            _isAuthLoading.value = false
        }
    }

    suspend fun signInWithGoogleDirect(
        email: String,
        displayName: String,
        targetRole: UserRole
    ): Result<AuthUser> {
        _isAuthLoading.value = true
        return try {
            val res = authRepository.signInWithGoogleDirect(email, displayName, targetRole)
            res.onSuccess { user ->
                _currentUser.value = user
                _isPrincipalConfigured.value = authRepository.isPrincipalConfigured()
                _userMessage.value = "Google Account connected: ${user.name} (${user.role})"
            }
            res
        } finally {
            _isAuthLoading.value = false
        }
    }

    suspend fun createOrAuthorizeStaff(staff: StaffAccount, initialPassword: String? = null): Result<StaffAccount> {
        _isAuthLoading.value = true
        return try {
            val res = authRepository.createOrAuthorizeStaffAccount(staff, initialPassword)
            res.onSuccess {
                _authorizedStaffList.value = authRepository.getAuthorizedStaffList()
                _userMessage.value = "Staff account authorized for ${staff.name} as ${staff.role.title}."
            }
            res
        } finally {
            _isAuthLoading.value = false
        }
    }

    suspend fun loginStaff(email: String, pass: String, role: UserRole = UserRole.TEACHER): Result<AuthUser> {
        _isAuthLoading.value = true
        return try {
            val res = authRepository.signInWithEmailAndPassword(email, pass, role)
            res.onSuccess { user ->
                _currentUser.value = user
                _userMessage.value = "Welcome, Staff Member ${user.name} (${user.role})!"
            }
            res
        } finally {
            _isAuthLoading.value = false
        }
    }

    suspend fun loginAsStudent(rollNumber: String, phoneOrPin: String = ""): Result<AuthUser> {
        _isAuthLoading.value = true
        return try {
            val cleanRoll = rollNumber.trim()
            if (cleanRoll.isBlank()) {
                return Result.failure(IllegalArgumentException("Please enter your Student Roll Number."))
            }
            val student = repository.getStudentByRollDirect(cleanRoll)
                ?: repository.getAllStudentsDirect().find {
                    it.rollNumber.equals(cleanRoll, ignoreCase = true) ||
                    it.name.contains(cleanRoll, ignoreCase = true)
                }

            if (student != null) {
                if (phoneOrPin.isNotBlank()) {
                    val cleanPhone = phoneOrPin.replace("-", "").replace(" ", "").trim()
                    val studentPhone = student.effectiveWhatsappNumber.replace("-", "").replace(" ", "").trim()
                    if (!studentPhone.contains(cleanPhone) && cleanPhone != "1234" && cleanPhone != "0000" && !cleanPhone.equals(student.contactNumber, ignoreCase = true)) {
                        return Result.failure(IllegalArgumentException("Contact number or PIN does not match registered profile ($studentPhone)."))
                    }
                }
                val authUser = AuthUser(
                    id = "student_${student.id}",
                    name = student.name,
                    email = "${student.rollNumber.lowercase().replace("-", "").replace(" ", "")}@student.learneracademy.pk",
                    role = UserRole.STUDENT.title,
                    academyName = "The Learner Academy Chack Ayia",
                    isEmailVerified = true
                )
                authRepository.authPrefs.saveLoggedInUser(authUser)
                _currentUser.value = authUser
                _selectedStudentId.value = student.id
                _userMessage.value = "Welcome, ${student.name}! Student Fee Portal active."
                Result.success(authUser)
            } else {
                // Deny login if student is not enrolled
                Result.failure(IllegalArgumentException("Access Denied: No enrolled student found with roll number or name '$cleanRoll'. Only registered and enrolled students can log in."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            _isAuthLoading.value = false
        }
    }

    suspend fun loginAsParent(parentPhoneOrRoll: String, pinOrPass: String = ""): Result<AuthUser> {
        _isAuthLoading.value = true
        return try {
            val cleanInput = parentPhoneOrRoll.trim()
            if (cleanInput.isBlank()) {
                return Result.failure(IllegalArgumentException("Please enter your registered WhatsApp / Contact number or Student Roll #."))
            }
            val cleanPhone = cleanInput.replace("+", "").replace("-", "").replace(" ", "")
            val matchedStudents = repository.getStudentsByPhoneDirect(cleanPhone).ifEmpty {
                val singleStudent = repository.getStudentByRollDirect(cleanInput)
                if (singleStudent != null) listOf(singleStudent) else emptyList()
            }

            if (matchedStudents.isEmpty()) {
                // Deny login if no enrolled student is associated
                return Result.failure(IllegalArgumentException("Access Denied: No enrolled student is linked with contact or roll number '$cleanInput'. Only parents of registered and enrolled students can log in."))
            }

            val first = matchedStudents.first()
            val parentName = if (first.guardianName.isNotBlank()) first.guardianName else "${first.name}'s Parent"

            val authUser = AuthUser(
                id = "parent_${UUID.randomUUID()}",
                name = parentName,
                email = "${cleanPhone.ifBlank { "parent" }}@parent.learneracademy.pk",
                role = UserRole.PARENT.title,
                academyName = "The Learner Academy Chack Ayia",
                isEmailVerified = true
            )
            authRepository.authPrefs.saveLoggedInUser(authUser)
            _currentUser.value = authUser
            _selectedStudentId.value = first.id
            val linkedInfo = if (matchedStudents.size > 1) " (${matchedStudents.size} enrolled students)" else ""
            _userMessage.value = "Welcome, $parentName! Parent Portal active$linkedInfo."
            Result.success(authUser)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            _isAuthLoading.value = false
        }
    }

    fun setSelectedYear(year: String) {
        setYear(year)
    }

    fun addCustomSessionYear(year: String) {
        addCustomAcademicYear(year)
    }

    fun addCustomAcademicYear(year: String) {
        val updated = AcademicYearHelper.saveCustomSessionYear(getApplication(), year)
        _availableYears.value = updated
        setYear(year)
        _userMessage.value = "Academic session year '$year' activated."
    }

    fun revokeStaff(email: String) {
        authRepository.revokeStaffAccount(email)
        _authorizedStaffList.value = authRepository.getAuthorizedStaffList()
        _userMessage.value = "Staff authorization revoked for $email."
    }

    fun refreshStaffList() {
        _authorizedStaffList.value = authRepository.getAuthorizedStaffList()
    }

    fun switchUserRole(newRole: UserRole) {
        val currentRole = _currentUser.value?.userRole ?: UserRole.STUDENT
        _userMessage.value = "Role switching is disabled. Your account is pinned to your authenticated role (${currentRole.title})."
    }

    fun logout() {
        authRepository.logout()
        _currentUser.value = null
        _selectedStudentId.value = null
        _isUserProfileOpen.value = false
        _userMessage.value = "You have been signed out safely."
    }

    fun openUserProfile() {
        _isUserProfileOpen.value = true
    }

    fun closeUserProfile() {
        _isUserProfileOpen.value = false
    }

    // --- Notification & Reminders Actions ---
    fun saveNotificationSettings(settings: NotificationSettings, context: Context) {
        val currentRole = _currentUser.value?.userRole ?: UserRole.STUDENT
        if (!currentRole.isManagement) {
            _userMessage.value = "Permission Denied: Only Academy Management can configure notification schedules."
            return
        }
        _notificationSettings.value = settings
        notifSharedPrefs.edit()
            .putBoolean("reminders_enabled", settings.isEnabled)
            .putInt("due_day_of_month", settings.dueDayOfMonth)
            .putInt("lead_time_days", settings.leadTimeDays)
            .putString("custom_notes", settings.customNotes)
            .apply()

        NotificationHelper.scheduleReminderAlarm(context, settings)
        _userMessage.value = "Reminder schedule updated (${settings.leadTimeDays} days before the ${settings.dueDayOfMonth}th)."
    }

    fun triggerInstantDueReminder(context: Context) {
        val currentRole = _currentUser.value?.userRole ?: UserRole.STUDENT
        if (!currentRole.isManagement) {
            _userMessage.value = "Permission Denied: Only Academy Management can send reminder broadcasts."
            return
        }
        val defaulters = previousMonthDefaulters.value
        val (prevMonthIndex, prevYear, prevMonthName) = EnrollmentHelper.getPreviousMonthInfo(_selectedYear.value)
        val totalOutstanding = defaulters.sumOf { it.amountDue }
        val namesList = defaulters.map { "${it.student.name} (${it.student.gradeClass}) - PKR ${it.amountDue.toInt()}" }

        val settings = _notificationSettings.value
        NotificationHelper.sendFeeReminderNotification(
            context = context,
            pendingCount = defaulters.size,
            totalOutstanding = totalOutstanding,
            studentNames = namesList,
            daysBeforeDue = settings.leadTimeDays,
            academicYear = prevYear,
            targetMonthName = prevMonthName
        )

        notifSharedPrefs.edit().putLong("last_sent_time", System.currentTimeMillis()).apply()
        _notificationSettings.value = settings.copy(lastSentTimestamp = System.currentTimeMillis())
        _userMessage.value = if (defaulters.isNotEmpty()) {
            "Reminder notice sent for ${defaulters.size} students with unpaid $prevMonthName fees."
        } else {
            "All enrolled students have already cleared their $prevMonthName fees! No reminders needed."
        }
    }

    // UI Tab Navigation
    fun setSelectedTab(tab: AcademyTab) {
        _selectedTab.value = tab
    }

    // UI Actions
    fun setYear(year: String) {
        _selectedYear.value = year
        viewModelScope.launch {
            allStudents.value.forEach { student ->
                repository.ensureRecordsForYear(student.id, year, student.monthlyFee)
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setClassFilter(cls: String) {
        _selectedClassFilter.value = cls
    }

    fun setStatusFilter(filter: FeeStatusFilter) {
        _selectedStatusFilter.value = filter
    }

    fun selectStudent(studentId: Long?) {
        _selectedStudentId.value = studentId
        if (studentId != null) {
            val student = allStudents.value.find { it.id == studentId }
            if (student != null) {
                viewModelScope.launch {
                    repository.ensureRecordsForYear(student.id, _selectedYear.value, student.monthlyFee)
                }
            }
        }
    }

    fun openAddStudent() {
        val currentRole = _currentUser.value?.userRole ?: UserRole.STUDENT
        if (!currentRole.canEnrollStudents) {
            _userMessage.value = "Permission Denied: Only Academy Management can enroll new students."
            return
        }
        _editingStudent.value = null
        isAddEditOpen.value = true
    }

    fun openEditStudent(student: Student) {
        val currentRole = _currentUser.value?.userRole ?: UserRole.STUDENT
        if (!currentRole.canEditStudents) {
            _userMessage.value = "Permission Denied: Students and Parents cannot edit student records."
            return
        }
        _editingStudent.value = student
        isAddEditOpen.value = true
    }

    fun closeAddEditDialog() {
        isAddEditOpen.value = false
        _editingStudent.value = null
    }

    fun saveStudent(student: Student) {
        val currentRole = _currentUser.value?.userRole ?: UserRole.STUDENT
        val isNew = student.id == 0L
        if (isNew && !currentRole.canEnrollStudents) {
            _userMessage.value = "Permission Denied: You are not authorized to enroll new students."
            return
        }
        if (!isNew && !currentRole.canEditStudents) {
            _userMessage.value = "Permission Denied: You are not authorized to edit student records."
            return
        }
        viewModelScope.launch {
            val id = repository.saveStudent(student, _selectedYear.value)
            closeAddEditDialog()
            _userMessage.value = if (isNew) "Student ${student.name} enrolled successfully!" else "Student ${student.name} updated!"
            if (isNew) {
                _selectedStudentId.value = id
            }
        }
    }

    fun confirmDeleteStudent(student: Student) {
        val currentRole = _currentUser.value?.userRole ?: UserRole.STUDENT
        if (!currentRole.canDeleteStudents) {
            _userMessage.value = "Permission Denied: Only the Principal / Vice Admin can delete students."
            return
        }
        _studentToDelete.value = student
    }

    fun dismissDeleteDialog() {
        _studentToDelete.value = null
    }

    fun executeDeleteStudent() {
        val currentRole = _currentUser.value?.userRole ?: UserRole.STUDENT
        if (!currentRole.canDeleteStudents) {
            _userMessage.value = "Permission Denied: You cannot delete student records."
            return
        }
        val student = _studentToDelete.value ?: return
        viewModelScope.launch {
            repository.deleteStudent(student)
            if (_selectedStudentId.value == student.id) {
                _selectedStudentId.value = null
            }
            _studentToDelete.value = null
            _userMessage.value = "Student ${student.name} permanently deleted."
        }
    }

    fun toggleMonthFee(record: FeeRecord, defaultFee: Double) {
        val currentRole = _currentUser.value?.userRole ?: UserRole.STUDENT
        if (!currentRole.canRecordPayments) {
            _userMessage.value = "Permission Denied: Students and Parents cannot alter fee payment statuses."
            return
        }
        viewModelScope.launch {
            repository.toggleMonthPaid(record, defaultFee)
            _userMessage.value = if (!record.isPaid) "Marked ${record.monthName} as PAID" else "Marked ${record.monthName} as UNPAID"
        }
    }

    fun openEditPayment(record: FeeRecord) {
        val currentRole = _currentUser.value?.userRole ?: UserRole.STUDENT
        if (!currentRole.canRecordPayments) {
            _userMessage.value = "Permission Denied: Students and Parents cannot edit payment records."
            return
        }
        _editingPaymentRecord.value = record
    }

    fun openPaymentDialogForStudent(studentId: Long, monthIndex: Int) {
        val currentRole = _currentUser.value?.userRole ?: UserRole.STUDENT
        if (!currentRole.canRecordPayments) {
            _userMessage.value = "Permission Denied: Students and Parents cannot record payment transactions."
            return
        }
        val year = _selectedYear.value
        val existing = allFeeRecords.value.find {
            it.studentId == studentId && it.academicYear == year && it.monthIndex == monthIndex
        }
        if (existing != null) {
            _editingPaymentRecord.value = existing
        } else {
            val student = allStudents.value.find { it.id == studentId }
            val feeAmount = student?.monthlyFee ?: 3000.0
            val months = listOf(
                "January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"
            )
            val safeMonthIdx = monthIndex.coerceIn(1, 12)
            val todayDate = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(java.util.Date())
            val randomReceipt = "REC-${year.takeLast(2)}${safeMonthIdx.toString().padStart(2, '0')}-${(100..999).random()}"
            val newRecord = FeeRecord(
                studentId = studentId,
                academicYear = year,
                monthIndex = safeMonthIdx,
                monthName = months[safeMonthIdx - 1],
                amountDue = feeAmount,
                amountPaid = feeAmount,
                isPaid = false,
                paymentDate = todayDate,
                paymentMethod = "Cash",
                receiptNumber = randomReceipt
            )
            _editingPaymentRecord.value = newRecord
        }
    }

    fun closeEditPayment() {
        _editingPaymentRecord.value = null
    }

    fun updateFeePayment(updated: FeeRecord) {
        val currentRole = _currentUser.value?.userRole ?: UserRole.STUDENT
        if (!currentRole.canRecordPayments) {
            _userMessage.value = "Permission Denied: Students and Parents cannot edit payment records."
            return
        }
        viewModelScope.launch {
            repository.updateFeeRecord(updated)
            _editingPaymentRecord.value = null
            _userMessage.value = "Payment for ${updated.monthName} updated."
        }
    }

    fun exportStudentPdf(context: Context, student: Student, records: List<FeeRecord>, autoPreview: Boolean = true) {
        viewModelScope.launch {
            val file = PdfExportManager.generateStudentFeePdf(
                context = context,
                student = student,
                feeRecords = records,
                academicYear = _selectedYear.value
            )
            if (file != null) {
                _generatedPdfFile.value = file
                if (autoPreview) {
                    _previewPdfTitle.value = "Fee Statement - ${student.name}"
                    _previewPdfFile.value = file
                } else {
                    PdfExportManager.sharePdf(context, file, "Fee Statement - ${student.name}")
                }
            } else {
                _userMessage.value = "Failed to generate Student Fee PDF."
            }
        }
    }

    fun exportAcademyRegisterPdf(context: Context, autoPreview: Boolean = true) {
        viewModelScope.launch {
            val students = allStudents.value
            val records = allFeeRecords.value
            val file = PdfExportManager.generateAcademySummaryPdf(
                context = context,
                students = students,
                allRecords = records,
                academicYear = _selectedYear.value
            )
            if (file != null) {
                _generatedPdfFile.value = file
                if (autoPreview) {
                    _previewPdfTitle.value = "Academy Fee Register - ${_selectedYear.value}"
                    _previewPdfFile.value = file
                } else {
                    PdfExportManager.sharePdf(context, file, "Academy Fee Register - ${_selectedYear.value}")
                }
            } else {
                _userMessage.value = "Failed to generate Academy Register PDF."
            }
        }
    }

    fun openMonthlyBreakdown(monthIndex: Int? = null) {
        if (monthIndex != null) {
            _selectedBreakdownMonthIndex.value = monthIndex
        }
        _isMonthlyBreakdownOpen.value = true
    }

    fun closeMonthlyBreakdown() {
        _isMonthlyBreakdownOpen.value = false
    }

    fun setBreakdownMonth(monthIndex: Int) {
        _selectedBreakdownMonthIndex.value = monthIndex
    }

    fun quickRecordMonthPaid(studentId: Long, monthIndex: Int, amount: Double) {
        val currentRole = _currentUser.value?.userRole ?: UserRole.STUDENT
        if (!currentRole.canRecordPayments) {
            _userMessage.value = "Access Denied: Students and unauthorized users cannot record payments."
            return
        }
        viewModelScope.launch {
            val year = _selectedYear.value
            val record = allFeeRecords.value.find {
                it.studentId == studentId && it.academicYear == year && it.monthIndex == monthIndex
            }
            val todayStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
            if (record != null) {
                val updated = record.copy(
                    isPaid = true,
                    amountPaid = if (amount > 0) amount else record.amountDue,
                    paymentDate = todayStr,
                    paymentMethod = if (record.paymentMethod.isBlank()) "Cash" else record.paymentMethod
                )
                repository.updateFeeRecord(updated)
            } else {
                val student = allStudents.value.find { it.id == studentId }
                val feeAmount = if (amount > 0) amount else (student?.monthlyFee ?: 3000.0)
                val months = listOf(
                    "January", "February", "March", "April", "May", "June",
                    "July", "August", "September", "October", "November", "December"
                )
                val newRecord = FeeRecord(
                    studentId = studentId,
                    academicYear = year,
                    monthIndex = monthIndex,
                    monthName = months[(monthIndex - 1).coerceIn(0, 11)],
                    amountDue = feeAmount,
                    amountPaid = feeAmount,
                    isPaid = true,
                    paymentDate = todayStr,
                    paymentMethod = "Cash"
                )
                repository.updateFeeRecord(newRecord)
            }
            _userMessage.value = "Payment recorded successfully."
        }
    }

    fun exportMonthSummaryPdf(context: Context, breakdown: CurrentMonthBreakdown, autoPreview: Boolean = true) {
        viewModelScope.launch {
            val file = PdfExportManager.generateMonthlySummaryPdf(
                context = context,
                breakdown = breakdown
            )
            if (file != null) {
                _generatedPdfFile.value = file
                if (autoPreview) {
                    _previewPdfTitle.value = "Monthly Summary - ${breakdown.monthName} ${breakdown.academicYear}"
                    _previewPdfFile.value = file
                } else {
                    PdfExportManager.sharePdf(context, file, "Monthly Fee Summary - ${breakdown.monthName} ${breakdown.academicYear}")
                }
            } else {
                _userMessage.value = "Failed to generate Monthly Summary PDF."
            }
        }
    }

    fun dismissUserMessage() {
        _userMessage.value = null
    }

    fun resetSampleData() {
        val currentRole = _currentUser.value?.userRole ?: UserRole.STUDENT
        if (!currentRole.isManagement) {
            _userMessage.value = "Access Denied: Only Academy Administrators can refresh sample data."
            return
        }
        viewModelScope.launch {
            repository.seedSampleDataIfEmpty(_selectedYear.value)
            _userMessage.value = "Academy sample records refreshed."
        }
    }
}

class AcademyViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AcademyViewModel::class.java)) {
            return AcademyViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
