package com.example.data.model

data class NotificationSettings(
    val isEnabled: Boolean = true,
    val dueDayOfMonth: Int = 10,
    val leadTimeDays: Int = 3,
    val customNotes: String = "Kindly deposit the academy monthly fee before the due date to avoid late fine.",
    val lastSentTimestamp: Long = 0L
)
