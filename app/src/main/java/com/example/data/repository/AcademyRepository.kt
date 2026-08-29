package com.example.data.repository

import com.example.data.local.FeeRecordDao
import com.example.data.local.StudentDao
import com.example.data.model.FeeRecord
import com.example.data.model.Student
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AcademyRepository(
    private val studentDao: StudentDao,
    private val feeRecordDao: FeeRecordDao
) {
    val months = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    val allStudents: Flow<List<Student>> = studentDao.getAllStudents()
    val studentCount: Flow<Int> = studentDao.getStudentCountFlow()

    suspend fun getAllStudentsDirect(): List<Student> = studentDao.getAllStudentsDirect()

    suspend fun isDatabaseEmpty(): Boolean = studentDao.getStudentCount() == 0

    suspend fun getStudentCountDirect(): Int = studentDao.getStudentCount()

    fun getStudentById(id: Long): Flow<Student?> = studentDao.getStudentById(id)

    suspend fun getStudentByIdDirect(id: Long): Student? = studentDao.getStudentByIdDirect(id)

    suspend fun getStudentByRollDirect(roll: String): Student? = studentDao.getStudentByRollDirect(roll.trim())

    suspend fun getStudentsByPhoneDirect(phone: String): List<Student> = studentDao.getStudentsByPhoneDirect(phone.trim())

    fun getFeeRecordsForStudent(studentId: Long, year: String): Flow<List<FeeRecord>> =
        feeRecordDao.getFeeRecordsForStudent(studentId, year)

    suspend fun getFeeRecordsForStudentDirect(studentId: Long, year: String): List<FeeRecord> =
        feeRecordDao.getFeeRecordsForStudentDirect(studentId, year)

    fun getAllFeeRecords(): Flow<List<FeeRecord>> = feeRecordDao.getAllFeeRecords()

    fun getAllFeeRecordsForYear(year: String): Flow<List<FeeRecord>> =
        feeRecordDao.getAllFeeRecordsForYear(year)

    suspend fun saveStudent(student: Student, currentYear: String): Long {
        val studentId: Long
        if (student.id == 0L) {
            studentId = studentDao.insertStudent(student)
            // Generate 12 months fee records for current year
            val records = months.mapIndexed { index, monthName ->
                FeeRecord(
                    studentId = studentId,
                    academicYear = currentYear,
                    monthIndex = index + 1,
                    monthName = monthName,
                    isPaid = false,
                    amountDue = student.monthlyFee,
                    amountPaid = 0.0,
                    paymentDate = null,
                    paymentMethod = "Cash",
                    receiptNumber = "",
                    remarks = ""
                )
            }
            feeRecordDao.insertFeeRecords(records)
        } else {
            studentId = student.id
            studentDao.updateStudent(student)
        }
        return studentId
    }

    suspend fun ensureRecordsForYear(studentId: Long, year: String, monthlyFee: Double) {
        val existing = feeRecordDao.getFeeRecordsForStudentDirect(studentId, year)
        if (existing.isEmpty()) {
            val records = months.mapIndexed { index, monthName ->
                FeeRecord(
                    studentId = studentId,
                    academicYear = year,
                    monthIndex = index + 1,
                    monthName = monthName,
                    isPaid = false,
                    amountDue = monthlyFee,
                    amountPaid = 0.0,
                    paymentDate = null,
                    paymentMethod = "Cash",
                    receiptNumber = "",
                    remarks = ""
                )
            }
            feeRecordDao.insertFeeRecords(records)
        }
    }

    suspend fun updateFeeRecord(record: FeeRecord) {
        feeRecordDao.updateFeeRecord(record)
    }

    suspend fun toggleMonthPaid(record: FeeRecord, defaultFee: Double) {
        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val today = dateFormat.format(Date())
        val updated = if (record.isPaid) {
            record.copy(
                isPaid = false,
                amountPaid = 0.0,
                paymentDate = null,
                receiptNumber = ""
            )
        } else {
            val amount = if (record.amountDue > 0) record.amountDue else defaultFee
            val randomReceipt = "REC-${record.academicYear.takeLast(2)}${record.monthIndex.toString().padStart(2, '0')}-${(100..999).random()}"
            record.copy(
                isPaid = true,
                amountDue = amount,
                amountPaid = amount,
                paymentDate = today,
                paymentMethod = if (record.paymentMethod.isBlank()) "Cash" else record.paymentMethod,
                receiptNumber = if (record.receiptNumber.isBlank()) randomReceipt else record.receiptNumber
            )
        }
        feeRecordDao.updateFeeRecord(updated)
    }

    suspend fun bulkMarkMonthPaid(
        studentIds: List<Long>,
        academicYear: String,
        monthIndex: Int,
        paymentDate: String,
        paymentMethod: String = "Cash",
        remarks: String = ""
    ): Int {
        if (studentIds.isEmpty()) return 0
        val safeMonthIdx = monthIndex.coerceIn(1, 12)
        val monthName = months[safeMonthIdx - 1]
        val recordsToUpsert = mutableListOf<FeeRecord>()

        for (studentId in studentIds) {
            val student = studentDao.getStudentByIdDirect(studentId) ?: continue
            val existingRecords = feeRecordDao.getFeeRecordsForStudentDirect(studentId, academicYear)
            val targetRecord = existingRecords.find { it.monthIndex == safeMonthIdx }

            val amount = if (targetRecord != null && targetRecord.amountDue > 0) targetRecord.amountDue else student.monthlyFee
            val randomReceipt = "REC-${academicYear.takeLast(2)}${safeMonthIdx.toString().padStart(2, '0')}-${(1000..9999).random()}"

            val updatedRecord = (targetRecord ?: FeeRecord(
                studentId = studentId,
                academicYear = academicYear,
                monthIndex = safeMonthIdx,
                monthName = monthName,
                isPaid = false,
                amountDue = student.monthlyFee,
                amountPaid = 0.0,
                paymentDate = null,
                paymentMethod = paymentMethod,
                receiptNumber = "",
                remarks = ""
            )).copy(
                isPaid = true,
                amountDue = amount,
                amountPaid = amount,
                paymentDate = paymentDate,
                paymentMethod = if (paymentMethod.isNotBlank()) paymentMethod else "Cash",
                receiptNumber = if (targetRecord?.receiptNumber.isNullOrBlank()) randomReceipt else targetRecord!!.receiptNumber,
                remarks = if (remarks.isNotBlank()) remarks else (targetRecord?.remarks ?: "")
            )
            recordsToUpsert.add(updatedRecord)
        }

        if (recordsToUpsert.isNotEmpty()) {
            feeRecordDao.insertFeeRecords(recordsToUpsert)
        }
        return recordsToUpsert.size
    }

    suspend fun setMonthGapStatus(record: FeeRecord, isGap: Boolean, gapReason: String = "") {
        val updated = if (isGap) {
            record.copy(
                isGap = true,
                gapReason = gapReason.ifBlank { "Session Gap / On Leave" },
                isPaid = false,
                amountPaid = 0.0,
                paymentDate = null
            )
        } else {
            record.copy(
                isGap = false,
                gapReason = ""
            )
        }
        feeRecordDao.updateFeeRecord(updated)
    }

    suspend fun bulkMarkMonthGap(
        studentIds: List<Long>,
        academicYear: String,
        monthIndex: Int,
        isGap: Boolean,
        gapReason: String = ""
    ): Int {
        if (studentIds.isEmpty()) return 0
        val safeMonthIdx = monthIndex.coerceIn(1, 12)
        val monthName = months[safeMonthIdx - 1]
        val recordsToUpsert = mutableListOf<FeeRecord>()

        for (studentId in studentIds) {
            val student = studentDao.getStudentByIdDirect(studentId) ?: continue
            val existingRecords = feeRecordDao.getFeeRecordsForStudentDirect(studentId, academicYear)
            val targetRecord = existingRecords.find { it.monthIndex == safeMonthIdx }

            val updatedRecord = (targetRecord ?: FeeRecord(
                studentId = studentId,
                academicYear = academicYear,
                monthIndex = safeMonthIdx,
                monthName = monthName,
                isPaid = false,
                amountDue = student.monthlyFee,
                amountPaid = 0.0,
                paymentDate = null,
                paymentMethod = "Cash",
                receiptNumber = "",
                remarks = ""
            )).copy(
                isGap = isGap,
                gapReason = if (isGap) gapReason.ifBlank { "Session Gap / On Leave" } else "",
                isPaid = if (isGap) false else (targetRecord?.isPaid ?: false),
                amountPaid = if (isGap) 0.0 else (targetRecord?.amountPaid ?: 0.0)
            )
            recordsToUpsert.add(updatedRecord)
        }

        if (recordsToUpsert.isNotEmpty()) {
            feeRecordDao.insertFeeRecords(recordsToUpsert)
        }
        return recordsToUpsert.size
    }

    suspend fun upgradeStudentClassAndFee(
        studentId: Long,
        newGradeClass: String,
        newBaseFee: Double,
        newDiscountAmount: Double,
        newDiscountReason: String,
        newMonthlyFee: Double,
        effectiveMonthIndex: Int, // 1..12 from which new fee applies
        academicYear: String,
        notesAppend: String = ""
    ) {
        val currentStudent = studentDao.getStudentByIdDirect(studentId) ?: return

        val updatedNotes = if (notesAppend.isNotBlank()) {
            if (currentStudent.notes.isNotBlank()) "${currentStudent.notes} • $notesAppend" else notesAppend
        } else currentStudent.notes

        val updatedStudent = currentStudent.copy(
            gradeClass = newGradeClass,
            baseFee = newBaseFee,
            discountAmount = newDiscountAmount,
            discountReason = newDiscountReason,
            monthlyFee = newMonthlyFee,
            notes = updatedNotes
        )
        studentDao.updateStudent(updatedStudent)

        // Ensure records exist for the year
        val existingRecords = feeRecordDao.getFeeRecordsForStudentDirect(studentId, academicYear)
        val recordsToUpsert = mutableListOf<FeeRecord>()

        for (mIdx in 1..12) {
            val monthName = months[mIdx - 1]
            val existing = existingRecords.find { it.monthIndex == mIdx }

            if (mIdx < effectiveMonthIndex) {
                // HISTORICAL MONTH: PRESERVE EXACT HISTORICAL AMOUNT AND PAID STATUS
                if (existing == null) {
                    // Create with previous fee rate
                    recordsToUpsert.add(
                        FeeRecord(
                            studentId = studentId,
                            academicYear = academicYear,
                            monthIndex = mIdx,
                            monthName = monthName,
                            isPaid = false,
                            isGap = false,
                            gradeClassAtTime = currentStudent.gradeClass,
                            amountDue = currentStudent.monthlyFee,
                            amountPaid = 0.0
                        )
                    )
                } else if (existing.gradeClassAtTime.isBlank()) {
                    // Tag existing historical record with past class
                    recordsToUpsert.add(existing.copy(gradeClassAtTime = currentStudent.gradeClass))
                }
            } else {
                // EFFECTIVE & FUTURE MONTH: UPDATE TO REVISED CLASS AND REVISED FEE (If unpaid or uncollected)
                if (existing == null) {
                    recordsToUpsert.add(
                        FeeRecord(
                            studentId = studentId,
                            academicYear = academicYear,
                            monthIndex = mIdx,
                            monthName = monthName,
                            isPaid = false,
                            isGap = false,
                            gradeClassAtTime = newGradeClass,
                            amountDue = newMonthlyFee,
                            amountPaid = 0.0
                        )
                    )
                } else {
                    // Only update amountDue if not paid, or revise expected fee while preserving already paid amount
                    val newDue = if (!existing.isPaid && !existing.isGap) newMonthlyFee else existing.amountDue
                    recordsToUpsert.add(
                        existing.copy(
                            amountDue = if (existing.isGap) 0.0 else newMonthlyFee,
                            gradeClassAtTime = newGradeClass
                        )
                    )
                }
            }
        }

        if (recordsToUpsert.isNotEmpty()) {
            feeRecordDao.insertFeeRecords(recordsToUpsert)
        }
    }

    suspend fun deleteStudent(student: Student) {
        studentDao.deleteStudent(student)
        feeRecordDao.deleteFeeRecordsByStudent(student.id)
    }

    suspend fun deleteStudentById(id: Long) {
        studentDao.deleteStudentById(id)
        feeRecordDao.deleteFeeRecordsByStudent(id)
    }

    suspend fun seedSampleDataIfEmpty(currentYear: String) {
        val count = studentDao.getStudentCount()
        if (count > 0) return

        val sampleStudents = listOf(
            Student(
                name = "Muhammad Ali Khan",
                rollNumber = "TLA-101",
                gradeClass = "Pre 9th (Sci-Computer)",
                contactNumber = "+92 300 1234567",
                whatsappNumber = "+92 300 1234567",
                address = "Main Bazar, Chack Ayia",
                guardianName = "Tariq Mahmood",
                baseFee = 2500.0,
                discountAmount = 0.0,
                monthlyFee = 2500.0,
                admissionDate = "15 Jan 2024",
                notes = "Pre 9th Science, Regular attendance"
            ),
            Student(
                name = "Ayesha Fatima",
                rollNumber = "TLA-102",
                gradeClass = "Class 10 (Sci-Computer)",
                contactNumber = "+92 321 7654321",
                whatsappNumber = "+92 321 7654321",
                address = "Near Post Office, Chack Ayia",
                guardianName = "Dr. Zahid Hussain",
                baseFee = 3000.0,
                discountAmount = 500.0,
                discountReason = "Merit Scholarship",
                monthlyFee = 2500.0,
                admissionDate = "10 Mar 2023",
                notes = "Top ranker in class"
            ),
            Student(
                name = "Hamza Farooq",
                rollNumber = "TLA-103",
                gradeClass = "Class 8",
                contactNumber = "+92 333 9876543",
                whatsappNumber = "+92 333 9876543",
                address = "House #14, Street 2, Chack Ayia",
                guardianName = "Farooq Ahmed",
                baseFee = 2500.0,
                discountAmount = 300.0,
                discountReason = "Sibling Concession",
                monthlyFee = 2200.0,
                admissionDate = "01 Apr 2024",
                notes = "Elder brother in Class 10"
            ),
            Student(
                name = "Zainab Bibi",
                rollNumber = "TLA-104",
                gradeClass = "Class 5",
                contactNumber = "+92 345 5544332",
                whatsappNumber = "+92 345 5544332",
                address = "Village Chack Ayia West",
                guardianName = "Muhammad Aslam",
                baseFee = 1800.0,
                discountAmount = 0.0,
                monthlyFee = 1800.0,
                admissionDate = "20 Aug 2024",
                notes = "Primary section"
            ),
            Student(
                name = "Abdullah Bilal",
                rollNumber = "TLA-105",
                gradeClass = "Class 9 (Sci-Bio)",
                contactNumber = "+92 312 3322110",
                whatsappNumber = "+92 312 3322110",
                address = "Canal Road, Chack Ayia",
                guardianName = "Bilal Siddiqui",
                baseFee = 3000.0,
                discountAmount = 0.0,
                monthlyFee = 3000.0,
                admissionDate = "05 Feb 2024",
                notes = "Evening coaching batch"
            )
        )

        for ((index, sample) in sampleStudents.withIndex()) {
            val studentId = studentDao.insertStudent(sample)
            // Generate 12 months for current year with realistic paid statuses
            val records = months.mapIndexed { mIndex, monthName ->
                // First 3-5 months paid for some, 1-2 unpaid
                val isPaid = when (index) {
                    0 -> mIndex < 6 // Ali paid 6 months
                    1 -> mIndex < 8 // Ayesha paid 8 months
                    2 -> mIndex < 3 // Hamza paid 3 months
                    3 -> mIndex < 7 // Zainab paid 7 months
                    else -> mIndex < 2 // Abdullah paid 2 months
                }
                val due = sample.monthlyFee
                val paid = if (isPaid) due else 0.0
                val date = if (isPaid) "${5 + mIndex} ${months[mIndex].take(3)} 2026" else null
                val receipt = if (isPaid) "REC-${currentYear.takeLast(2)}${(mIndex + 1).toString().padStart(2, '0')}-${100 + index}" else ""

                FeeRecord(
                    studentId = studentId,
                    academicYear = currentYear,
                    monthIndex = mIndex + 1,
                    monthName = monthName,
                    isPaid = isPaid,
                    amountDue = due,
                    amountPaid = paid,
                    paymentDate = date,
                    paymentMethod = if (index % 2 == 0) "Cash" else "JazzCash",
                    receiptNumber = receipt,
                    remarks = if (isPaid) "Paid on time" else "Pending"
                )
            }
            feeRecordDao.insertFeeRecords(records)
        }
    }
}
