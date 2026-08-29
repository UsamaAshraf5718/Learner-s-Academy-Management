package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "fee_records",
    foreignKeys = [
        ForeignKey(
            entity = Student::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["studentId"]),
        Index(value = ["studentId", "academicYear", "monthIndex"], unique = true)
    ]
)
data class FeeRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val studentId: Long,
    val academicYear: String,
    val monthIndex: Int, // 1 to 12
    val monthName: String,
    val isPaid: Boolean = false,
    val isGap: Boolean = false, // Session gap / leave of absence (excluded from reports and dues)
    val gapReason: String = "", // e.g. "Medical Leave", "Session Break", "Family Relocation"
    val gradeClassAtTime: String = "", // Historical class snapshot
    val amountDue: Double = 0.0,
    val amountPaid: Double = 0.0,
    val paymentDate: String? = null,
    val paymentMethod: String = "Cash",
    val receiptNumber: String = "",
    val remarks: String = ""
) {
    val effectiveAmountDue: Double
        get() = if (isGap) 0.0 else amountDue

    val remainingBalance: Double
        get() = if (isPaid || isGap) 0.0 else (amountDue - amountPaid).coerceAtLeast(0.0)
}
