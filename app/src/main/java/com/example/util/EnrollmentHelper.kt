package com.example.util

import com.example.data.model.Student
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object EnrollmentHelper {

    private val supportedDateFormats = listOf(
        SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH),
        SimpleDateFormat("dd MMMM yyyy", Locale.ENGLISH),
        SimpleDateFormat("d MMM yyyy", Locale.ENGLISH),
        SimpleDateFormat("d MMMM yyyy", Locale.ENGLISH),
        SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH),
        SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH),
        SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH),
        SimpleDateFormat("MMM yyyy", Locale.ENGLISH),
        SimpleDateFormat("MMMM yyyy", Locale.ENGLISH),
        SimpleDateFormat("yyyy", Locale.ENGLISH)
    )

    /**
     * Parses admission date string into (Year, Month 1..12).
     * Returns null if string is empty or cannot be parsed.
     */
    fun parseAdmissionDate(admissionDate: String?): Pair<Int, Int>? {
        if (admissionDate.isNullOrBlank()) return null
        val cleanDate = admissionDate.trim()

        for (format in supportedDateFormats) {
            try {
                format.isLenient = true
                val date: Date = format.parse(cleanDate) ?: continue
                val cal = Calendar.getInstance().apply { time = date }
                val year = cal.get(Calendar.YEAR)
                val month = cal.get(Calendar.MONTH) + 1 // 1-12
                // Sanity check on parsed year
                if (year in 2000..2099) {
                    return Pair(year, month)
                }
            } catch (_: Exception) {
                // Try next pattern
            }
        }

        // Fallback: search for 4-digit year and month name
        try {
            val yearMatch = Regex("""\b(20\d{2})\b""").find(cleanDate)?.value?.toIntOrNull()
            if (yearMatch != null) {
                val months = listOf(
                    "jan", "feb", "mar", "apr", "may", "jun",
                    "jul", "aug", "sep", "oct", "nov", "dec"
                )
                val lower = cleanDate.lowercase(Locale.ENGLISH)
                var monthFound = 1
                for ((idx, m) in months.withIndex()) {
                    if (lower.contains(m)) {
                        monthFound = idx + 1
                        break
                    }
                }
                return Pair(yearMatch, monthFound)
            }
        } catch (_: Exception) {
            // Ignore
        }

        return null
    }

    /**
     * Extracts integer year from academic year string (e.g., "2026" -> 2026, "2025-2026" -> 2025 or 2026).
     */
    fun parseAcademicYear(academicYear: String): Int {
        val digits = academicYear.filter { it.isDigit() }
        return if (digits.length >= 4) {
            digits.take(4).toIntOrNull() ?: 2026
        } else {
            2026
        }
    }

    /**
     * Checks whether a student is enrolled for a given monthIndex (1..12) in an academicYear.
     * If admissionDate is blank or invalid, defaults to true (enrolled).
     * If month is strictly before the admission month/year, returns false.
     */
    fun isStudentEnrolledForMonth(
        admissionDate: String?,
        academicYear: String,
        monthIndex: Int
    ): Boolean {
        val parsed = parseAdmissionDate(admissionDate) ?: return true
        val (admYear, admMonth) = parsed
        val targetYear = parseAcademicYear(academicYear)
        val targetMonth = monthIndex.coerceIn(1, 12)

        return when {
            admYear < targetYear -> true // Admitted in an earlier year -> fully enrolled
            admYear > targetYear -> false // Admitted in a future year -> not enrolled yet
            else -> targetMonth >= admMonth // Same year -> enrolled from admMonth onwards
        }
    }

    /**
     * Returns the count of enrolled months (0..12) for the given academic year.
     */
    fun getEnrolledMonthsCount(admissionDate: String?, academicYear: String): Int {
        val parsed = parseAdmissionDate(admissionDate) ?: return 12
        val (admYear, admMonth) = parsed
        val targetYear = parseAcademicYear(academicYear)

        return when {
            admYear < targetYear -> 12
            admYear > targetYear -> 0
            else -> (12 - admMonth + 1).coerceIn(0, 12)
        }
    }

    /**
     * Returns the month name for month index (1..12).
     */
    fun getMonthName(monthIndex: Int): String {
        val months = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        return months.getOrElse((monthIndex - 1).coerceIn(0, 11)) { "Month $monthIndex" }
    }

    /**
     * Returns Triple(monthIndex, academicYear, monthName) for the previous month relative to current calendar date.
     */
    fun getPreviousMonthInfo(academicYear: String = "2026"): Triple<Int, String, String> {
        val cal = java.util.Calendar.getInstance()
        val currentMonth = cal.get(java.util.Calendar.MONTH) + 1 // 1..12
        val currentYear = cal.get(java.util.Calendar.YEAR)

        val (prevMonthIndex, prevYear) = if (currentMonth == 1) {
            Pair(12, (currentYear - 1).toString())
        } else {
            Pair(currentMonth - 1, academicYear.ifBlank { currentYear.toString() })
        }

        val prevMonthName = getMonthName(prevMonthIndex)
        return Triple(prevMonthIndex, prevYear, prevMonthName)
    }

    /**
     * Returns the list of month indices (1..12) where student is actively enrolled.
     */
    fun getEnrolledMonthIndices(admissionDate: String?, academicYear: String): List<Int> {
        return (1..12).filter { isStudentEnrolledForMonth(admissionDate, academicYear, it) }
    }
}

// Student extension functions
fun Student.isEnrolledForMonth(academicYear: String, monthIndex: Int): Boolean {
    return EnrollmentHelper.isStudentEnrolledForMonth(admissionDate, academicYear, monthIndex)
}

fun Student.getEnrolledMonthsCount(academicYear: String): Int {
    return EnrollmentHelper.getEnrolledMonthsCount(admissionDate, academicYear)
}
