package com.example.util

import android.content.Context
import java.util.Calendar

object AcademicYearHelper {
    private const val PREFS_NAME = "academic_sessions_prefs"
    private const val KEY_CUSTOM_YEARS = "custom_academic_sessions"

    /**
     * Computes a dynamic baseline range of academic sessions for lifetime usage.
     * Generates sessions from (Current Year - 4) to (Current Year + 15).
     * Includes both single-year formats ("2026", "2027") and academic span formats ("2026-2027").
     */
    fun getDefaultSessionYears(): List<String> {
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val sessions = linkedSetOf<String>()

        // Ensure standard anchors
        sessions.add("2026")
        sessions.add("2025-2026")
        sessions.add("2026-2027")
        sessions.add("2027")
        sessions.add("2027-2028")

        // Dynamic forward generation for lifetime usage (e.g. 2024 up to 2040)
        val startYear = minOf(2024, currentYear - 2)
        val endYear = maxOf(2035, currentYear + 12)

        for (yr in startYear..endYear) {
            sessions.add("$yr")
            sessions.add("$yr-${yr + 1}")
        }

        return sessions.toList()
    }

    /**
     * Retrieves all available session years, combining built-in baseline and user-added custom session years.
     */
    fun getAllAvailableSessionYears(context: Context): List<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val customSet = prefs.getStringSet(KEY_CUSTOM_YEARS, emptySet()) ?: emptySet()
        val combined = linkedSetOf<String>()

        // Add built-ins
        combined.addAll(getDefaultSessionYears())
        // Add custom entered sessions
        combined.addAll(customSet)

        return combined.toList()
    }

    /**
     * Adds a user-specified custom academic session year for lifetime support (e.g. "2032-2033" or "2035").
     */
    fun saveCustomSessionYear(context: Context, newYear: String): List<String> {
        val clean = newYear.trim()
        if (clean.isBlank()) return getAllAvailableSessionYears(context)

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val currentSet = prefs.getStringSet(KEY_CUSTOM_YEARS, emptySet())?.toMutableSet() ?: mutableSetOf()
        currentSet.add(clean)
        prefs.edit().putStringSet(KEY_CUSTOM_YEARS, currentSet).apply()

        return getAllAvailableSessionYears(context)
    }

    /**
     * Checks if a custom academic session format is valid.
     */
    fun isValidSessionFormat(input: String): Boolean {
        val clean = input.trim()
        if (clean.length < 4) return false
        // Matches "2026" or "2026-2027" or "2026-27"
        val singleYearRegex = Regex("^\\d{4}$")
        val spanYearRegex = Regex("^\\d{4}-\\d{2,4}$")
        return singleYearRegex.matches(clean) || spanYearRegex.matches(clean)
    }
}
