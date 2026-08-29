package com.example.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.FeeRecord
import com.example.data.model.NotificationSettings
import com.example.data.model.Student
import java.util.Calendar
import java.util.Locale

object NotificationHelper {
    const val CHANNEL_ID = "learner_academy_fee_reminders"
    private const val CHANNEL_NAME = "Academy Fee Reminders"
    private const val CHANNEL_DESC = "Local fee payment due alerts for The Learner Academy Chack Ayia"
    const val NOTIFICATION_ID = 1001
    const val ALARM_REQUEST_CODE = 2002

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = CHANNEL_DESC
                enableVibration(true)
                setShowBadge(true)
            }
            val notificationManager: NotificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun sendFeeReminderNotification(
        context: Context,
        pendingCount: Int,
        totalOutstanding: Double,
        studentNames: List<String>,
        daysBeforeDue: Int,
        academicYear: String,
        targetMonthName: String = ""
    ) {
        createNotificationChannel(context)

        if (!hasNotificationPermission(context)) {
            return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent: PendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val formattedAmount = String.format(Locale.getDefault(), "%,.0f", totalOutstanding)
        val monthLabel = if (targetMonthName.isNotBlank()) "$targetMonthName Fee Due" else "Fee Due"
        val title = "$monthLabel Reminder: $pendingCount Pending"
        
        val summaryText = if (studentNames.isNotEmpty()) {
            val preview = studentNames.take(4).joinToString(", ")
            val more = if (studentNames.size > 4) " and ${studentNames.size - 4} others" else ""
            "Unpaid: $preview$more\nTotal Outstanding: PKR $formattedAmount ($monthLabel $academicYear)."
        } else {
            "Total outstanding balance: PKR $formattedAmount. Kindly collect pending dues."
        }

        val bigText = StringBuilder()
            .append("The Learner Academy Chack Ayia - Accounts Office\n\n")
            .append("• Reminder Target: $monthLabel ($academicYear)\n")
            .append("• Pending Students: $pendingCount\n")
            .append("• Total Pending Dues: PKR $formattedAmount\n\n")
            .apply {
                if (studentNames.isNotEmpty()) {
                    append("Students with Unpaid Previous Month Fees:\n")
                    studentNames.take(8).forEachIndexed { i, name ->
                        append("${i + 1}. $name\n")
                    }
                }
            }
            .toString()

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(summaryText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)

        try {
            val notificationManager = NotificationManagerCompat.from(context)
            notificationManager.notify(NOTIFICATION_ID, builder.build())
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    fun scheduleReminderAlarm(context: Context, settings: NotificationSettings) {
        if (!settings.isEnabled) {
            cancelReminderAlarm(context)
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, FeeReminderReceiver::class.java).apply {
            action = "com.example.ACTION_FEE_REMINDER"
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Calculate next target alarm time
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)

            val reminderDay = (settings.dueDayOfMonth - settings.leadTimeDays).coerceAtLeast(1)
            set(Calendar.DAY_OF_MONTH, reminderDay)

            // If this month's reminder day has passed, schedule for next month
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.MONTH, 1)
            }
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            } else {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun cancelReminderAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, FeeReminderReceiver::class.java).apply {
            action = "com.example.ACTION_FEE_REMINDER"
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    /**
     * Builds a professional, elegant, and formatted fee payment receipt message for WhatsApp.
     */
    fun buildPaymentConfirmationReceiptText(
        student: Student,
        record: FeeRecord,
        receiptNumber: String = record.receiptNumber,
        paymentDate: String = record.paymentDate ?: "",
        paymentMethod: String = record.paymentMethod,
        amountPaid: Double = record.amountPaid
    ): String {
        val formattedPaid = String.format(Locale.getDefault(), "%,.0f", amountPaid)
        val formattedDue = String.format(Locale.getDefault(), "%,.0f", record.amountDue)
        val displayReceipt = receiptNumber.ifBlank { "REC-${record.academicYear.takeLast(2)}${record.monthIndex.toString().padStart(2, '0')}-PAID" }
        val displayDate = paymentDate.ifBlank { "Recorded on System" }
        val displayMethod = paymentMethod.ifBlank { "Cash" }
        val guardian = student.guardianName.ifBlank { "Parent / Guardian" }

        val concessionText = if (student.hasDiscount && student.discountAmount > 0) {
            val reason = if (student.discountReason.isNotBlank()) " (${student.discountReason})" else ""
            "• *Concession / Discount:* PKR ${String.format(Locale.getDefault(), "%,.0f", student.discountAmount)}$reason\n"
        } else {
            ""
        }

        val remarksText = if (record.remarks.isNotBlank()) {
            "• *Remarks:* ${record.remarks}\n"
        } else {
            ""
        }

        return """
            🧾 *OFFICIAL FEE PAYMENT RECEIPT*
            *THE LEARNER ACADEMY CHACK AYIA*
            ─────────────────────────
            *Receipt Ref:* $displayReceipt
            *Payment Date:* $displayDate
            *Payment Mode:* $displayMethod

            *Student Details:*
            • *Student Name:* ${student.name}
            • *Roll Number:* ${student.rollNumber}
            • *Class / Grade:* ${student.gradeClass}
            • *Guardian:* $guardian

            *Fee Payment Summary:*
            • *Academic Session:* ${record.academicYear}
            • *Fee Month:* ${record.monthName} ${record.academicYear}
            • *Amount Paid:* PKR $formattedPaid
            $concessionText• *Payment Status:* PAID & CLEARED ✓
            $remarksText─────────────────────────
            Thank you for the prompt fee submission. Your payment has been successfully recorded in the academy accounts ledger.

            _Accounts Office, The Learner Academy Chack Ayia_
            _Admin: +92 300 0000000_
        """.trimIndent()
    }

    /**
     * Dispatches a single fee reminder message to a student's guardian via WhatsApp.
     */
    fun sendSingleFeeReminderWhatsApp(
        context: Context,
        student: Student,
        pendingMonths: String,
        totalDue: Double
    ) {
        try {
            val targetPhone = student.effectiveWhatsappNumber
            val cleanNumber = targetPhone.replace("+", "").replace(" ", "").replace("-", "")
            val formattedDue = String.format(Locale.getDefault(), "%,.0f", totalDue)
            val message = """
                📢 *FEE PAYMENT REMINDER*
                *THE LEARNER ACADEMY CHACK AYIA*
                ─────────────────────────
                Dear Guardian of *${student.name}* (Roll #${student.rollNumber}, Class ${student.gradeClass}),
                
                This is a courteous reminder that the tuition fee for *$pendingMonths* amounting to *PKR $formattedDue* is pending.
                
                Kindly deposit the outstanding dues at the academy office at your earliest convenience.
                
                Thank you,
                _Accounts Office, The Learner Academy Chack Ayia_
            """.trimIndent()

            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("https://api.whatsapp.com/send?phone=$cleanNumber&text=${Uri.encode(message)}")
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Could not launch WhatsApp", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Opens WhatsApp conversation to message the academy accounts office.
     */
    fun sendWhatsAppToAcademy(
        context: Context,
        message: String,
        academyPhoneNumber: String = "923001234567"
    ) {
        try {
            val cleanNumber = academyPhoneNumber.replace("+", "").replace(" ", "").replace("-", "")
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("https://api.whatsapp.com/send?phone=$cleanNumber&text=${Uri.encode(message)}")
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Could not launch WhatsApp", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Dispatches the professional fee payment confirmation receipt to parent's WhatsApp number.
     */
    fun sendPaymentConfirmationWhatsApp(
        context: Context,
        student: Student,
        record: FeeRecord,
        receiptNumber: String = record.receiptNumber,
        paymentDate: String = record.paymentDate ?: "",
        paymentMethod: String = record.paymentMethod,
        amountPaid: Double = record.amountPaid
    ) {
        try {
            val targetPhone = student.effectiveWhatsappNumber
            val cleanNumber = targetPhone.replace("+", "").replace(" ", "").replace("-", "")
            val message = buildPaymentConfirmationReceiptText(
                student = student,
                record = record,
                receiptNumber = receiptNumber,
                paymentDate = paymentDate,
                paymentMethod = paymentMethod,
                amountPaid = amountPaid
            )

            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("https://api.whatsapp.com/send?phone=$cleanNumber&text=${Uri.encode(message)}")
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Could not launch WhatsApp", Toast.LENGTH_SHORT).show()
        }
    }
}
