package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.FeeRecord
import com.example.data.model.Student
import com.example.ui.viewmodel.CurrentMonthBreakdown
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfExportManager {

    private const val PAGE_WIDTH = 595 // A4 standard width in points
    private const val PAGE_HEIGHT = 842 // A4 standard height in points

    fun generateStudentFeePdf(
        context: Context,
        student: Student,
        feeRecords: List<FeeRecord>,
        academicYear: String
    ): File? {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Background
        paint.color = Color.WHITE
        paint.style = Paint.Style.FILL
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), paint)

        // Top Header Banner (Deep Navy)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        headerPaint.color = Color.rgb(30, 58, 138) // #1E3A8A
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 95f, headerPaint)

        // Golden Accent Line
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        goldPaint.color = Color.rgb(217, 119, 6) // #D97706
        canvas.drawRect(0f, 95f, PAGE_WIDTH.toFloat(), 99f, goldPaint)

        // Academy Title
        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 18f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("LEARNER'S ACADEMY CHACK AYIA", (PAGE_WIDTH / 2).toFloat(), 38f, paint)

        // Subtitle
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 11f
        paint.color = Color.rgb(226, 232, 240)
        canvas.drawText("ANNUAL STUDENT FEE STATEMENT & RECORD • SESSION $academicYear", (PAGE_WIDTH / 2).toFloat(), 58f, paint)
        paint.textSize = 9f
        paint.color = Color.rgb(254, 243, 199)
        canvas.drawText("Official Academy Fee Voucher & Clearance Certificate", (PAGE_WIDTH / 2).toFloat(), 74f, paint)

        // Student Info Card Box
        var y = 115f
        val infoBoxRect = RectF(25f, y, (PAGE_WIDTH - 25).toFloat(), y + 85f)
        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        boxPaint.color = Color.rgb(248, 250, 252)
        boxPaint.style = Paint.Style.FILL
        canvas.drawRoundRect(infoBoxRect, 6f, 6f, boxPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        borderPaint.color = Color.rgb(203, 213, 225)
        borderPaint.style = Paint.Style.STROKE
        borderPaint.strokeWidth = 1f
        canvas.drawRoundRect(infoBoxRect, 6f, 6f, borderPaint)

        // Student Info Text
        paint.textAlign = Paint.Align.LEFT
        paint.textSize = 10f

        val leftColX = 40f
        val midColX = 300f

        // Column 1
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.rgb(100, 116, 139)
        canvas.drawText("Student Name:", leftColX, y + 22f, paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.rgb(15, 23, 42)
        canvas.drawText(student.name, leftColX + 80f, y + 22f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.rgb(100, 116, 139)
        canvas.drawText("Father/Guardian:", leftColX, y + 42f, paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.color = Color.rgb(15, 23, 42)
        canvas.drawText(student.guardianName.ifBlank { "N/A" }, leftColX + 90f, y + 42f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.rgb(100, 116, 139)
        canvas.drawText("Contact No:", leftColX, y + 62f, paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.color = Color.rgb(15, 23, 42)
        canvas.drawText(student.contactNumber.ifBlank { "N/A" }, leftColX + 70f, y + 62f, paint)

        // Column 2
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.rgb(100, 116, 139)
        canvas.drawText("Roll Number:", midColX, y + 22f, paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.rgb(30, 58, 138)
        canvas.drawText(student.rollNumber, midColX + 75f, y + 22f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.rgb(100, 116, 139)
        canvas.drawText("Class / Grade:", midColX, y + 42f, paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.color = Color.rgb(15, 23, 42)
        canvas.drawText(student.gradeClass, midColX + 75f, y + 42f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.rgb(100, 116, 139)
        canvas.drawText("Issue Date:", midColX, y + 62f, paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.color = Color.rgb(15, 23, 42)
        val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault())
        canvas.drawText(dateFormat.format(Date()), midColX + 75f, y + 62f, paint)

        // 12 Months Fee Table
        y = 220f

        // Table Header
        val thPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        thPaint.color = Color.rgb(30, 58, 138)
        canvas.drawRect(25f, y, (PAGE_WIDTH - 25).toFloat(), y + 24f, thPaint)

        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 9f

        canvas.drawText("#", 32f, y + 16f, paint)
        canvas.drawText("Month", 52f, y + 16f, paint)
        canvas.drawText("Status", 130f, y + 16f, paint)
        canvas.drawText("Due (PKR)", 200f, y + 16f, paint)
        canvas.drawText("Paid (PKR)", 270f, y + 16f, paint)
        canvas.drawText("Balance", 340f, y + 16f, paint)
        canvas.drawText("Payment Date", 400f, y + 16f, paint)
        canvas.drawText("Receipt / Ref", 485f, y + 16f, paint)

        y += 24f
        var totalDue = 0.0
        var totalPaid = 0.0
        var paidCount = 0
        var gapCount = 0

        val rowHeight = 22f

        for ((idx, record) in feeRecords.sortedBy { it.monthIndex }.withIndex()) {
            val isEnrolled = EnrollmentHelper.isStudentEnrolledForMonth(student.admissionDate, academicYear, record.monthIndex)
            if (isEnrolled) {
                if (record.isGap) {
                    gapCount++
                } else {
                    totalDue += record.amountDue
                    totalPaid += record.amountPaid
                    if (record.isPaid) paidCount++
                }
            }

            // Row background alternate
            val rowBgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            rowBgPaint.color = if (idx % 2 == 0) Color.WHITE else Color.rgb(241, 245, 249)
            canvas.drawRect(25f, y, (PAGE_WIDTH - 25).toFloat(), y + rowHeight, rowBgPaint)

            // Bottom line
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG)
            linePaint.color = Color.rgb(226, 232, 240)
            linePaint.strokeWidth = 0.5f
            canvas.drawLine(25f, y + rowHeight, (PAGE_WIDTH - 25).toFloat(), y + rowHeight, linePaint)

            paint.color = Color.rgb(15, 23, 42)
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.textSize = 8.5f

            canvas.drawText("${idx + 1}", 32f, y + 15f, paint)

            val monthLabel = if (record.gradeClassAtTime.isNotBlank() && record.gradeClassAtTime != student.gradeClass) {
                "${record.monthName} [${record.gradeClassAtTime}]"
            } else {
                record.monthName
            }
            canvas.drawText(monthLabel, 52f, y + 15f, paint)

            if (!isEnrolled) {
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.color = Color.rgb(100, 116, 139) // Slate Gray
                canvas.drawText("NOT ENROLLED", 130f, y + 15f, paint)

                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                paint.color = Color.rgb(148, 163, 184)
                canvas.drawText("-", 200f, y + 15f, paint)
                canvas.drawText("-", 270f, y + 15f, paint)
                canvas.drawText("-", 340f, y + 15f, paint)
                canvas.drawText("Pre-Admission", 400f, y + 15f, paint)
                canvas.drawText("-", 485f, y + 15f, paint)
            } else if (record.isGap) {
                // Session Gap / Absence
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.color = Color.rgb(217, 119, 6) // Amber
                canvas.drawText("GAP (EXEMPT)", 130f, y + 15f, paint)

                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                paint.color = Color.rgb(100, 116, 139)
                canvas.drawText("0", 200f, y + 15f, paint)
                canvas.drawText("-", 270f, y + 15f, paint)
                canvas.drawText("Exempt", 340f, y + 15f, paint)
                val gapNote = if (record.gapReason.isNotBlank()) record.gapReason.take(18) else "Session Gap"
                canvas.drawText(gapNote, 400f, y + 15f, paint)
                canvas.drawText("-", 485f, y + 15f, paint)
            } else {
                // Status Badge
                if (record.isPaid) {
                    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    paint.color = Color.rgb(5, 150, 105) // Green
                    canvas.drawText("PAID", 130f, y + 15f, paint)
                } else {
                    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    paint.color = Color.rgb(220, 38, 38) // Red
                    canvas.drawText("UNPAID", 130f, y + 15f, paint)
                }

                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                paint.color = Color.rgb(15, 23, 42)
                canvas.drawText(String.format(Locale.getDefault(), "%,.0f", record.amountDue), 200f, y + 15f, paint)
                canvas.drawText(String.format(Locale.getDefault(), "%,.0f", record.amountPaid), 270f, y + 15f, paint)

                val balance = (record.amountDue - record.amountPaid).coerceAtLeast(0.0)
                if (balance > 0) {
                    paint.color = Color.rgb(220, 38, 38)
                }
                canvas.drawText(String.format(Locale.getDefault(), "%,.0f", balance), 340f, y + 15f, paint)

                paint.color = Color.rgb(71, 85, 105)
                canvas.drawText(record.paymentDate ?: "-", 400f, y + 15f, paint)
                canvas.drawText(record.receiptNumber.ifBlank { "-" }, 485f, y + 15f, paint)
            }

            y += rowHeight
        }

        // Summary Card at bottom
        y += 15f
        val summaryRect = RectF(25f, y, (PAGE_WIDTH - 25).toFloat(), y + 80f)
        val sumBgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        sumBgPaint.color = Color.rgb(238, 242, 255) // Indigo tint
        canvas.drawRoundRect(summaryRect, 6f, 6f, sumBgPaint)

        val sumBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        sumBorderPaint.color = Color.rgb(199, 210, 254)
        sumBorderPaint.style = Paint.Style.STROKE
        sumBorderPaint.strokeWidth = 1f
        canvas.drawRoundRect(summaryRect, 6f, 6f, sumBorderPaint)

        val totalBalance = (totalDue - totalPaid).coerceAtLeast(0.0)
        val totalEnrolledMonths = EnrollmentHelper.getEnrolledMonthIndices(student.admissionDate, academicYear).size
        val activeChargeableMonths = (totalEnrolledMonths - gapCount).coerceAtLeast(0)

        paint.color = Color.rgb(30, 58, 138)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 10.5f
        canvas.drawText("ANNUAL FINANCIAL SUMMARY", 40f, y + 22f, paint)

        paint.textSize = 9.5f
        paint.color = Color.rgb(15, 23, 42)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("Total Active Fee: PKR ${String.format(Locale.getDefault(), "%,.0f", totalDue)}", 40f, y + 42f, paint)
        val clearedStr = if (gapCount > 0) {
            "Cleared: $paidCount / $activeChargeableMonths Active Months ($gapCount Gaps Exempted)"
        } else {
            "Months Cleared: $paidCount / $activeChargeableMonths Months"
        }
        canvas.drawText(clearedStr, 40f, y + 60f, paint)

        val sumCol2X = 300f
        paint.color = Color.rgb(5, 150, 105)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Total Fee Paid: PKR ${String.format(Locale.getDefault(), "%,.0f", totalPaid)}", sumCol2X, y + 42f, paint)

        if (totalBalance > 0) {
            paint.color = Color.rgb(220, 38, 38)
            canvas.drawText("Outstanding Dues: PKR ${String.format(Locale.getDefault(), "%,.0f", totalBalance)}", sumCol2X, y + 60f, paint)
        } else {
            paint.color = Color.rgb(5, 150, 105)
            canvas.drawText("Account Status: FULLY CLEARED ✓", sumCol2X, y + 60f, paint)
        }

        // Signatures & Academy Stamp Footer
        y += 120f
        val sigLinePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        sigLinePaint.color = Color.rgb(148, 163, 184)
        sigLinePaint.strokeWidth = 1f

        // Accountant Sign
        canvas.drawLine(50f, y, 200f, y, sigLinePaint)
        paint.color = Color.rgb(100, 116, 139)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 9f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("Accountant / Fee Incharge", 125f, y + 15f, paint)

        // Academy Seal / Principal Sign
        canvas.drawLine(395f, y, 545f, y, sigLinePaint)
        canvas.drawText("Principal / Authorized Seal", 470f, y + 15f, paint)

        // Footer note
        paint.textSize = 7.5f
        paint.color = Color.rgb(148, 163, 184)
        canvas.drawText("Learner's Academy Chack Ayia • Generated securely from Official Fee Portal", (PAGE_WIDTH / 2).toFloat(), (PAGE_HEIGHT - 25).toFloat(), paint)

        document.finishPage(page)

        // Save PDF to cache dir
        return try {
            val fileName = "Fee_Statement_${student.name.replace(" ", "_")}_${student.rollNumber}_$academicYear.pdf"
            val outputDir = File(context.cacheDir, "pdf_statements").apply { mkdirs() }
            val outputFile = File(outputDir, fileName)
            val fos = FileOutputStream(outputFile)
            document.writeTo(fos)
            fos.flush()
            fos.close()
            document.close()
            outputFile
        } catch (e: Exception) {
            e.printStackTrace()
            document.close()
            null
        }
    }

    fun generateMonthlySummaryPdf(
        context: Context,
        breakdown: CurrentMonthBreakdown
    ): File? {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Background
        paint.color = Color.WHITE
        paint.style = Paint.Style.FILL
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), paint)

        // Header Navy Banner
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        headerPaint.color = Color.rgb(30, 58, 138)
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 95f, headerPaint)

        // Golden Accent Line
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        goldPaint.color = Color.rgb(217, 119, 6)
        canvas.drawRect(0f, 95f, PAGE_WIDTH.toFloat(), 99f, goldPaint)

        // Title
        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 17f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("LEARNER'S ACADEMY CHACK AYIA", (PAGE_WIDTH / 2).toFloat(), 36f, paint)

        // Subtitle
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 11f
        paint.color = Color.rgb(226, 232, 240)
        canvas.drawText("MONTHLY FEE COLLECTION SUMMARY • ${breakdown.monthName.uppercase()} ${breakdown.academicYear}", (PAGE_WIDTH / 2).toFloat(), 56f, paint)
        paint.textSize = 9f
        paint.color = Color.rgb(254, 243, 199)
        canvas.drawText("Official Financial Audit Voucher & Recovery Analysis", (PAGE_WIDTH / 2).toFloat(), 72f, paint)

        // Highlights Card (Expected vs Collected)
        val cardRect = RectF(30f, 115f, (PAGE_WIDTH - 30).toFloat(), 195f)
        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(248, 250, 252)
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(cardRect, 10f, 10f, cardBgPaint)

        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(203, 213, 225)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(cardRect, 10f, 10f, cardBorderPaint)

        // Highlight Columns
        paint.textAlign = Paint.Align.LEFT
        paint.color = Color.rgb(71, 85, 105)
        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)

        canvas.drawText("TOTAL EXPECTED (TARGET)", 45f, 138f, paint)
        canvas.drawText("TOTAL COLLECTED (RECEIVED)", 210f, 138f, paint)
        canvas.drawText("OUTSTANDING DUES", 390f, 138f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 14f

        paint.color = Color.rgb(30, 58, 138)
        canvas.drawText("PKR ${String.format(Locale.getDefault(), "%,.0f", breakdown.totalExpected)}", 45f, 158f, paint)

        paint.color = Color.rgb(22, 101, 52)
        canvas.drawText("PKR ${String.format(Locale.getDefault(), "%,.0f", breakdown.totalCollected)}", 210f, 158f, paint)

        paint.color = Color.rgb(185, 28, 28)
        canvas.drawText("PKR ${String.format(Locale.getDefault(), "%,.0f", breakdown.totalOutstanding)}", 390f, 158f, paint)

        // Recovery Rate & Status Pills
        paint.textSize = 9f
        paint.color = Color.rgb(100, 116, 139)
        canvas.drawText("Recovery Rate: ${breakdown.collectionRatePercent}%  |  Students: ${breakdown.totalStudents} total (Paid: ${breakdown.fullyPaidCount}, Partial: ${breakdown.partialPaidCount}, Unpaid: ${breakdown.unpaidCount})", 45f, 180f, paint)

        // Class-wise Summary Mini Table
        var curY = 215f
        paint.textSize = 11f
        paint.color = Color.rgb(15, 23, 42)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Class-wise Fee Collection Breakdown", 30f, curY, paint)

        curY += 15f
        val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(241, 245, 249)
            style = Paint.Style.FILL
        }
        canvas.drawRect(30f, curY, (PAGE_WIDTH - 30).toFloat(), curY + 20f, thPaint)

        paint.textSize = 8.5f
        paint.color = Color.rgb(51, 65, 85)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("CLASS / GRADE", 40f, curY + 14f, paint)
        canvas.drawText("STUDENTS", 160f, curY + 14f, paint)
        canvas.drawText("EXPECTED (PKR)", 245f, curY + 14f, paint)
        canvas.drawText("COLLECTED (PKR)", 355f, curY + 14f, paint)
        canvas.drawText("RECOVERY %", 465f, curY + 14f, paint)

        curY += 20f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 8.5f

        breakdown.classBreakdowns.take(6).forEachIndexed { idx, cSum ->
            val rowBg = if (idx % 2 == 0) Color.WHITE else Color.rgb(248, 250, 252)
            val rPaint = Paint().apply { color = rowBg; style = Paint.Style.FILL }
            canvas.drawRect(30f, curY, (PAGE_WIDTH - 30).toFloat(), curY + 18f, rPaint)

            paint.color = Color.rgb(15, 23, 42)
            canvas.drawText(cSum.className, 40f, curY + 13f, paint)
            canvas.drawText("${cSum.studentCount}", 160f, curY + 13f, paint)
            canvas.drawText(String.format(Locale.getDefault(), "%,.0f", cSum.expected), 245f, curY + 13f, paint)

            paint.color = Color.rgb(22, 101, 52)
            canvas.drawText(String.format(Locale.getDefault(), "%,.0f", cSum.collected), 355f, curY + 13f, paint)

            paint.color = if (cSum.recoveryRate >= 75) Color.rgb(22, 101, 52) else Color.rgb(185, 28, 28)
            canvas.drawText("${cSum.recoveryRate}%", 465f, curY + 13f, paint)

            curY += 18f
        }

        // Student Roster Header
        curY += 15f
        paint.textSize = 11f
        paint.color = Color.rgb(15, 23, 42)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Student Monthly Fee Status Roster (${breakdown.monthName})", 30f, curY, paint)

        curY += 14f
        canvas.drawRect(30f, curY, (PAGE_WIDTH - 30).toFloat(), curY + 18f, thPaint)

        paint.textSize = 8f
        paint.color = Color.rgb(51, 65, 85)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("ROLL", 35f, curY + 13f, paint)
        canvas.drawText("STUDENT NAME", 75f, curY + 13f, paint)
        canvas.drawText("CLASS", 215f, curY + 13f, paint)
        canvas.drawText("DUE (PKR)", 295f, curY + 13f, paint)
        canvas.drawText("PAID (PKR)", 375f, curY + 13f, paint)
        canvas.drawText("STATUS", 465f, curY + 13f, paint)

        curY += 18f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 7.5f

        val studentsToShow = breakdown.studentDetails.take(22)
        studentsToShow.forEachIndexed { idx, sDetail ->
            val rowBg = if (idx % 2 == 0) Color.WHITE else Color.rgb(248, 250, 252)
            val rPaint = Paint().apply { color = rowBg; style = Paint.Style.FILL }
            canvas.drawRect(30f, curY, (PAGE_WIDTH - 30).toFloat(), curY + 15f, rPaint)

            paint.color = Color.rgb(71, 85, 105)
            canvas.drawText(sDetail.student.rollNumber, 35f, curY + 11f, paint)

            paint.color = Color.rgb(15, 23, 42)
            val truncatedName = if (sDetail.student.name.length > 20) sDetail.student.name.take(18) + ".." else sDetail.student.name
            canvas.drawText(truncatedName, 75f, curY + 11f, paint)

            paint.color = Color.rgb(71, 85, 105)
            canvas.drawText(sDetail.student.gradeClass, 215f, curY + 11f, paint)

            paint.color = Color.rgb(15, 23, 42)
            canvas.drawText(String.format(Locale.getDefault(), "%,.0f", sDetail.expectedFee), 295f, curY + 11f, paint)

            paint.color = Color.rgb(22, 101, 52)
            canvas.drawText(String.format(Locale.getDefault(), "%,.0f", sDetail.paidFee), 375f, curY + 11f, paint)

            if (sDetail.isGap) {
                paint.color = Color.rgb(217, 119, 6)
                canvas.drawText("GAP", 465f, curY + 11f, paint)
            } else if (sDetail.isPaid) {
                paint.color = Color.rgb(22, 101, 52)
                canvas.drawText("PAID", 465f, curY + 11f, paint)
            } else if (sDetail.paidFee > 0) {
                paint.color = Color.rgb(194, 65, 12)
                canvas.drawText("PARTIAL", 465f, curY + 11f, paint)
            } else {
                paint.color = Color.rgb(185, 28, 28)
                canvas.drawText("UNPAID", 465f, curY + 11f, paint)
            }

            curY += 15f
        }

        // Footer Stamp & Signature
        val footerY = (PAGE_HEIGHT - 45).toFloat()
        paint.color = Color.rgb(203, 213, 225)
        canvas.drawLine(30f, footerY - 15f, (PAGE_WIDTH - 30).toFloat(), footerY - 15f, paint)

        val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        val dateStr = dateFormat.format(Date())

        paint.textSize = 8f
        paint.color = Color.rgb(100, 116, 139)
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText("Generated on: $dateStr | Learner's Academy Chack Ayia", 30f, footerY, paint)

        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Accounts Officer / Principal Stamp: ___________________", (PAGE_WIDTH - 30).toFloat(), footerY, paint)

        document.finishPage(page)

        return try {
            val exportDir = File(context.cacheDir, "pdf_exports")
            if (!exportDir.exists()) exportDir.mkdirs()

            val fileName = "Monthly_Summary_${breakdown.monthName}_${breakdown.academicYear}_${System.currentTimeMillis()}.pdf"
            val outputFile = File(exportDir, fileName)

            val fos = FileOutputStream(outputFile)
            document.writeTo(fos)
            fos.close()
            document.close()

            outputFile
        } catch (e: Exception) {
            e.printStackTrace()
            document.close()
            null
        }
    }

    fun generateAcademySummaryPdf(
        context: Context,
        students: List<Student>,
        allRecords: List<FeeRecord>,
        academicYear: String
    ): File? {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = Color.WHITE
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), paint)

        // Header
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        headerPaint.color = Color.rgb(30, 58, 138)
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 85f, headerPaint)

        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 16f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("LEARNER'S ACADEMY CHACK AYIA", (PAGE_WIDTH / 2).toFloat(), 34f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 10.5f
        paint.color = Color.rgb(226, 232, 240)
        canvas.drawText("MASTER ANNUAL FEE REGISTER & RECOVERY REPORT • $academicYear", (PAGE_WIDTH / 2).toFloat(), 54f, paint)
        paint.textSize = 8.5f
        paint.color = Color.rgb(254, 243, 199)
        val dateFormat = SimpleDateFormat("dd MMMM yyyy, hh:mm a", Locale.getDefault())
        canvas.drawText("Generated on: ${dateFormat.format(Date())} • Total Students: ${students.size}", (PAGE_WIDTH / 2).toFloat(), 70f, paint)

        var y = 105f

        // Table Header
        val thPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        thPaint.color = Color.rgb(15, 23, 42)
        canvas.drawRect(20f, y, (PAGE_WIDTH - 20).toFloat(), y + 22f, thPaint)

        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 8.5f
        paint.textAlign = Paint.Align.LEFT

        canvas.drawText("#", 26f, y + 15f, paint)
        canvas.drawText("Roll No", 45f, y + 15f, paint)
        canvas.drawText("Student Name", 100f, y + 15f, paint)
        canvas.drawText("Class", 220f, y + 15f, paint)
        canvas.drawText("Paid Mos.", 275f, y + 15f, paint)
        canvas.drawText("Total Due", 335f, y + 15f, paint)
        canvas.drawText("Total Paid", 405f, y + 15f, paint)
        canvas.drawText("Balance", 475f, y + 15f, paint)

        y += 22f

        var grandTotalDue = 0.0
        var grandTotalPaid = 0.0

        for ((idx, student) in students.withIndex()) {
            val studentRecords = allRecords.filter { it.studentId == student.id && it.academicYear == academicYear }
            val enrolledRecords = studentRecords.filter { EnrollmentHelper.isStudentEnrolledForMonth(student.admissionDate, academicYear, it.monthIndex) }
            val nonGapRecords = enrolledRecords.filter { !it.isGap }
            val gapMonths = enrolledRecords.count { it.isGap }
            val totalDue = if (nonGapRecords.isNotEmpty()) nonGapRecords.sumOf { it.amountDue } else if (gapMonths == enrolledRecords.size) 0.0 else student.monthlyFee * (enrolledRecords.size - gapMonths)
            val totalPaid = nonGapRecords.sumOf { it.amountPaid }
            val paidMonths = nonGapRecords.count { it.isPaid }
            val balance = (totalDue - totalPaid).coerceAtLeast(0.0)

            grandTotalDue += totalDue
            grandTotalPaid += totalPaid

            val rowBgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            rowBgPaint.color = if (idx % 2 == 0) Color.WHITE else Color.rgb(248, 250, 252)
            canvas.drawRect(20f, y, (PAGE_WIDTH - 20).toFloat(), y + 20f, rowBgPaint)

            paint.color = Color.rgb(15, 23, 42)
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.textSize = 8f

            canvas.drawText("${idx + 1}", 26f, y + 14f, paint)
            canvas.drawText(student.rollNumber, 45f, y + 14f, paint)
            canvas.drawText(student.name.take(22), 100f, y + 14f, paint)
            canvas.drawText(student.gradeClass, 220f, y + 14f, paint)
            val activeMonthsCount = nonGapRecords.size
            val paidStr = if (gapMonths > 0) "$paidMonths/$activeMonthsCount (G:$gapMonths)" else "$paidMonths/$activeMonthsCount"
            canvas.drawText(paidStr, 275f, y + 14f, paint)
            canvas.drawText(String.format(Locale.getDefault(), "%,.0f", totalDue), 335f, y + 14f, paint)
            canvas.drawText(String.format(Locale.getDefault(), "%,.0f", totalPaid), 405f, y + 14f, paint)

            if (balance > 0) {
                paint.color = Color.rgb(220, 38, 38)
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            } else {
                paint.color = Color.rgb(5, 150, 105)
            }
            canvas.drawText(String.format(Locale.getDefault(), "%,.0f", balance), 475f, y + 14f, paint)

            y += 20f
            if (y > PAGE_HEIGHT - 120) break
        }

        // Summary Bar
        y += 10f
        val sumPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        sumPaint.color = Color.rgb(30, 58, 138)
        canvas.drawRect(20f, y, (PAGE_WIDTH - 20).toFloat(), y + 36f, sumPaint)

        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 9.5f

        val grandBalance = (grandTotalDue - grandTotalPaid).coerceAtLeast(0.0)
        canvas.drawText("ACADEMY TOTALS:", 30f, y + 22f, paint)
        canvas.drawText("Expected: PKR ${String.format(Locale.getDefault(), "%,.0f", grandTotalDue)}", 150f, y + 22f, paint)
        canvas.drawText("Collected: PKR ${String.format(Locale.getDefault(), "%,.0f", grandTotalPaid)}", 290f, y + 22f, paint)
        canvas.drawText("Outstanding: PKR ${String.format(Locale.getDefault(), "%,.0f", grandBalance)}", 430f, y + 22f, paint)

        document.finishPage(page)

        return try {
            val fileName = "Academy_Fee_Register_$academicYear.pdf"
            val outputDir = File(context.cacheDir, "pdf_statements").apply { mkdirs() }
            val outputFile = File(outputDir, fileName)
            val fos = FileOutputStream(outputFile)
            document.writeTo(fos)
            fos.flush()
            fos.close()
            document.close()
            outputFile
        } catch (e: Exception) {
            e.printStackTrace()
            document.close()
            null
        }
    }

    fun savePdfToDownloads(context: Context, file: File, customName: String? = null): Boolean {
        val fileName = customName ?: file.name
        return try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                val contentValues = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS + "/LearnersAcademy")
                }
                val uri = context.contentResolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                if (uri != null) {
                    context.contentResolver.openOutputStream(uri)?.use { os ->
                        file.inputStream().use { input ->
                            input.copyTo(os)
                        }
                    }
                    true
                } else {
                    false
                }
            } else {
                val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
                val targetDir = File(downloadsDir, "LearnersAcademy").apply { mkdirs() }
                val targetFile = File(targetDir, fileName)
                file.copyTo(targetFile, overwrite = true)
                true
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun sharePdf(context: Context, file: File, title: String = "Share Fee Statement") {
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, "Official Statement from Learner's Academy Chack Ayia.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            context.startActivity(Intent.createChooser(shareIntent, title))
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Could not share PDF: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    fun viewPdf(context: Context, file: File) {
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            context.startActivity(viewIntent)
        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback to share if no dedicated PDF viewer
            sharePdf(context, file, "Open Fee PDF")
        }
    }
}
