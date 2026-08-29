package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "students")
data class Student(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val rollNumber: String,
    val gradeClass: String,
    val contactNumber: String,
    val whatsappNumber: String = "",
    val address: String = "",
    val guardianName: String,
    val baseFee: Double = 2000.0,
    val discountAmount: Double = 0.0,
    val discountReason: String = "",
    val monthlyFee: Double = 2000.0,
    val admissionDate: String = "",
    val isActive: Boolean = true,
    val notes: String = ""
) {
    val effectiveWhatsappNumber: String
        get() = whatsappNumber.ifBlank { contactNumber }

    val hasDiscount: Boolean
        get() = discountAmount > 0.0
}

