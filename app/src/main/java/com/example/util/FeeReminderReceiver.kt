package com.example.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppDatabase
import com.example.data.model.NotificationSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class FeeReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val prefs = context.getSharedPreferences("learner_academy_notifications", Context.MODE_PRIVATE)
        val isEnabled = prefs.getBoolean("reminders_enabled", true)
        val dueDay = prefs.getInt("due_day_of_month", 10)
        val leadDays = prefs.getInt("lead_time_days", 3)

        val settings = NotificationSettings(
            isEnabled = isEnabled,
            dueDayOfMonth = dueDay,
            leadTimeDays = leadDays
        )

        // Reschedule alarm for the following cycle
        NotificationHelper.scheduleReminderAlarm(context, settings)

        if (!isEnabled) return

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val allStudents = db.studentDao().getAllStudentsDirect()
                val currentYear = "2026"
                val allRecords = db.feeRecordDao().getAllFeeRecordsDirect()

                val (prevMonthIndex, prevYear, prevMonthName) = EnrollmentHelper.getPreviousMonthInfo("2026")

                val pendingStudents = mutableListOf<String>()
                var totalOutstanding = 0.0

                for (student in allStudents) {
                    val isEnrolled = EnrollmentHelper.isStudentEnrolledForMonth(student.admissionDate, prevYear, prevMonthIndex)
                    if (isEnrolled) {
                        val record = allRecords.find {
                            it.studentId == student.id &&
                            it.academicYear == prevYear &&
                            it.monthIndex == prevMonthIndex
                        }
                        val isPaid = record?.isPaid == true
                        val due = record?.amountDue ?: student.monthlyFee
                        if (!isPaid) {
                            pendingStudents.add("${student.name} (${student.gradeClass}) - PKR ${due.toInt()}")
                            totalOutstanding += due
                        }
                    }
                }

                if (pendingStudents.isNotEmpty()) {
                    NotificationHelper.sendFeeReminderNotification(
                        context = context,
                        pendingCount = pendingStudents.size,
                        totalOutstanding = totalOutstanding,
                        studentNames = pendingStudents,
                        daysBeforeDue = leadDays,
                        academicYear = prevYear,
                        targetMonthName = prevMonthName
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
