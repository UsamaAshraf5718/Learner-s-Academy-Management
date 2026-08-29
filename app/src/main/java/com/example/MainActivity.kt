package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.AddEditStudentDialog
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.MonthlyBreakdownModal
import com.example.ui.components.PaymentRecordDialog
import com.example.ui.components.PdfViewerDialog
import com.example.ui.components.UpgradeClassDialog
import com.example.ui.components.UserProfileDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudentDetailScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.AcademyTab
import com.example.ui.viewmodel.AcademyViewModel
import com.example.ui.viewmodel.AcademyViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val application = context.applicationContext as Application
            val viewModel: AcademyViewModel = viewModel(factory = AcademyViewModelFactory(application))

            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val isDark = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            MyApplicationTheme(darkTheme = isDark) {
                LearnerAcademyApp(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearnerAcademyApp(viewModel: AcademyViewModel) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedStudentId by viewModel.selectedStudentId.collectAsStateWithLifecycle()
    val isAddEditOpen by viewModel.isAddEditOpen.collectAsStateWithLifecycle()
    val editingStudent by viewModel.editingStudent.collectAsStateWithLifecycle()
    val studentToDelete by viewModel.studentToDelete.collectAsStateWithLifecycle()
    val editingPaymentRecord by viewModel.editingPaymentRecord.collectAsStateWithLifecycle()
    val isUserProfileOpen by viewModel.isUserProfileOpen.collectAsStateWithLifecycle()
    val isMonthlyBreakdownOpen by viewModel.isMonthlyBreakdownOpen.collectAsStateWithLifecycle()
    val currentMonthBreakdown by viewModel.currentMonthBreakdown.collectAsStateWithLifecycle()
    val userMessage by viewModel.userMessage.collectAsStateWithLifecycle()
    val allStudents by viewModel.allStudents.collectAsStateWithLifecycle()
    val selectedYear by viewModel.selectedYear.collectAsStateWithLifecycle()
    val isUpgradeClassOpen by viewModel.isUpgradeClassOpen.collectAsStateWithLifecycle()
    val studentToUpgrade by viewModel.studentToUpgrade.collectAsStateWithLifecycle()
    val authorizedStaffList by viewModel.authorizedStaffList.collectAsStateWithLifecycle()
    val previewPdfFile by viewModel.previewPdfFile.collectAsStateWithLifecycle()
    val previewPdfTitle by viewModel.previewPdfTitle.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(userMessage) {
        userMessage?.let { msg ->
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Short
            )
            viewModel.dismissUserMessage()
        }
    }

    // Gated by User Authentication
    if (currentUser == null) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            AuthScreen(
                viewModel = viewModel,
                modifier = Modifier.padding(innerPadding)
            )
        }
        return
    }

    // Handle System Back button when in Detail View
    if (selectedStudentId != null) {
        BackHandler {
            viewModel.selectStudent(null)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (selectedStudentId == null) {
                Surface(
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                        modifier = Modifier.testTag("main_bottom_nav")
                    ) {
                        // 1. Students Tab
                        NavigationBarItem(
                            selected = selectedTab == AcademyTab.STUDENTS,
                            onClick = { viewModel.setSelectedTab(AcademyTab.STUDENTS) },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == AcademyTab.STUDENTS) Icons.Filled.People else Icons.Outlined.People,
                                    contentDescription = "Students",
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            label = {
                                Text(
                                    "Students",
                                    fontWeight = if (selectedTab == AcademyTab.STUDENTS) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 12.sp
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_tab_students")
                        )

                        // 2. Reports Tab
                        NavigationBarItem(
                            selected = selectedTab == AcademyTab.REPORTS,
                            onClick = { viewModel.setSelectedTab(AcademyTab.REPORTS) },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == AcademyTab.REPORTS) Icons.Filled.BarChart else Icons.Outlined.BarChart,
                                    contentDescription = "Reports",
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            label = {
                                Text(
                                    "Reports",
                                    fontWeight = if (selectedTab == AcademyTab.REPORTS) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 12.sp
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_tab_reports")
                        )

                        // 3. Reminders Tab
                        NavigationBarItem(
                            selected = selectedTab == AcademyTab.REMINDERS,
                            onClick = { viewModel.setSelectedTab(AcademyTab.REMINDERS) },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == AcademyTab.REMINDERS) Icons.Filled.NotificationsActive else Icons.Outlined.Notifications,
                                    contentDescription = "Reminders",
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            label = {
                                Text(
                                    "Reminders",
                                    fontWeight = if (selectedTab == AcademyTab.REMINDERS) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 12.sp
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_tab_reminders")
                        )

                        // 4. Settings Tab
                        NavigationBarItem(
                            selected = selectedTab == AcademyTab.SETTINGS,
                            onClick = { viewModel.setSelectedTab(AcademyTab.SETTINGS) },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == AcademyTab.SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings,
                                    contentDescription = "Settings",
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            label = {
                                Text(
                                    "Settings",
                                    fontWeight = if (selectedTab == AcademyTab.SETTINGS) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 12.sp
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_tab_settings")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        AnimatedContent(
            targetState = Pair(selectedStudentId, selectedTab),
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "MainAppTransition",
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { (targetStudentId, currentTab) ->
            if (targetStudentId != null) {
                StudentDetailScreen(
                    studentId = targetStudentId,
                    viewModel = viewModel,
                    onBack = { viewModel.selectStudent(null) }
                )
            } else {
                when (currentTab) {
                    AcademyTab.STUDENTS -> {
                        DashboardScreen(
                            viewModel = viewModel,
                            onStudentClick = { studentId ->
                                viewModel.selectStudent(studentId)
                            }
                        )
                    }
                    AcademyTab.REPORTS -> {
                        ReportsScreen(
                            viewModel = viewModel
                        )
                    }
                    AcademyTab.REMINDERS -> {
                        RemindersScreen(
                            viewModel = viewModel
                        )
                    }
                    AcademyTab.SETTINGS -> {
                        SettingsScreen(
                            viewModel = viewModel
                        )
                    }
                }
            }
        }

        // User Profile & Account Dialog
        if (isUserProfileOpen) {
            currentUser?.let { user ->
                UserProfileDialog(
                    user = user,
                    themeMode = themeMode,
                    onThemeModeChange = { newMode -> viewModel.setThemeMode(newMode) },
                    onDismiss = { viewModel.closeUserProfile() },
                    onLogout = { viewModel.logout() },
                    authorizedStaffList = authorizedStaffList,
                    onAddStaff = { staff, pass -> viewModel.createOrAuthorizeStaff(staff, pass) },
                    onRevokeStaff = { email -> viewModel.revokeStaff(email) }
                )
            }
        }

        // Add / Edit Student Dialog
        if (isAddEditOpen) {
            AddEditStudentDialog(
                student = editingStudent,
                availableClasses = viewModel.availableClasses,
                onDismiss = { viewModel.closeAddEditDialog() },
                onSave = { savedStudent ->
                    viewModel.saveStudent(savedStudent)
                }
            )
        }

        // Delete Confirmation Dialog
        studentToDelete?.let { student ->
            DeleteConfirmDialog(
                student = student,
                onDismiss = { viewModel.dismissDeleteDialog() },
                onConfirmDelete = { viewModel.executeDeleteStudent() }
            )
        }

        // Edit Payment Record Dialog
        editingPaymentRecord?.let { record ->
            val currentStudent = allStudents.find { it.id == record.studentId }
            val studentName = currentStudent?.name ?: "Student"
            PaymentRecordDialog(
                record = record,
                student = currentStudent,
                studentName = studentName,
                onDismiss = { viewModel.closeEditPayment() },
                onSave = { updated ->
                    viewModel.updateFeePayment(updated)
                }
            )
        }

        // Upgrade Class & Revise Fee Dialog
        if (isUpgradeClassOpen) {
            studentToUpgrade?.let { student ->
                UpgradeClassDialog(
                    student = student,
                    currentAcademicYear = selectedYear,
                    onDismiss = { viewModel.closeUpgradeClass() },
                    onConfirmUpgrade = { newClass, newBaseFee, newDiscountAmount, newDiscountReason, newMonthlyFee, effectiveMonthIndex, academicYear, notes ->
                        viewModel.executeUpgradeStudentClassAndFee(
                            studentId = student.id,
                            newGradeClass = newClass,
                            newBaseFee = newBaseFee,
                            newDiscountAmount = newDiscountAmount,
                            newDiscountReason = newDiscountReason,
                            newMonthlyFee = newMonthlyFee,
                            effectiveMonthIndex = effectiveMonthIndex,
                            academicYear = academicYear,
                            notesAppend = notes
                        )
                    }
                )
            }
        }

        // Monthly Breakdown Summary Modal (Current Month Expected vs Collected)
        if (isMonthlyBreakdownOpen) {
            MonthlyBreakdownModal(
                breakdown = currentMonthBreakdown,
                onDismiss = { viewModel.closeMonthlyBreakdown() },
                onSelectMonth = { mIndex -> viewModel.setBreakdownMonth(mIndex) },
                onQuickRecordPaid = { studentId, mIndex, _ ->
                    viewModel.openPaymentDialogForStudent(studentId, mIndex)
                },
                onExportPdf = { ctx, bdown ->
                    viewModel.exportMonthSummaryPdf(ctx, bdown)
                },
                onSelectStudent = { studentId ->
                    viewModel.selectStudent(studentId)
                }
            )
        }

        // In-App PDF Preview Dialog
        previewPdfFile?.let { pdfFile ->
            PdfViewerDialog(
                pdfFile = pdfFile,
                title = previewPdfTitle,
                onDismiss = { viewModel.closePdfPreview() },
                onShare = { /* shared */ }
            )
        }
    }
}
