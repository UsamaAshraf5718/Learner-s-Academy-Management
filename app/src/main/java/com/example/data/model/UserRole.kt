package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class UserRole(
    val id: String,
    val title: String,
    val description: String,
    val badgeColorHex: Long = 0xFF2563EB,
    val isManagement: Boolean = false,
    val canModifyStudents: Boolean = false,
    val canEnrollStudents: Boolean = false,
    val canEditStudents: Boolean = false,
    val canDeleteStudents: Boolean = false,
    val canRecordPayments: Boolean = false,
    val canSendReminders: Boolean = false,
    val canAccessReports: Boolean = true,
    val canViewFullFinancials: Boolean = false,
    val canAccessSettings: Boolean = false,
    val canConfigureAcademySettings: Boolean = false
) {
    PRINCIPAL(
        id = "principal",
        title = "Principal",
        description = "Chief Executive & Financial Controller (Full Master Access)",
        badgeColorHex = 0xFF7C3AED, // Royal Purple
        isManagement = true,
        canModifyStudents = true,
        canEnrollStudents = true,
        canEditStudents = true,
        canDeleteStudents = true,
        canRecordPayments = true,
        canSendReminders = true,
        canAccessReports = true,
        canViewFullFinancials = true,
        canAccessSettings = true,
        canConfigureAcademySettings = true
    ),
    VICE_ADMIN(
        id = "vice_admin",
        title = "Vice Admin",
        description = "Assistant Administrator & Supervisory Operations",
        badgeColorHex = 0xFF0D9488, // Teal
        isManagement = true,
        canModifyStudents = true,
        canEnrollStudents = true,
        canEditStudents = true,
        canDeleteStudents = true,
        canRecordPayments = true,
        canSendReminders = true,
        canAccessReports = true,
        canViewFullFinancials = true,
        canAccessSettings = true,
        canConfigureAcademySettings = true
    ),
    ADMIN(
        id = "admin",
        title = "Admin",
        description = "Academy Administrator & Fee Accounts Officer",
        badgeColorHex = 0xFF2563EB, // Primary Blue
        isManagement = true,
        canModifyStudents = true,
        canEnrollStudents = true,
        canEditStudents = true,
        canDeleteStudents = false,
        canRecordPayments = true,
        canSendReminders = true,
        canAccessReports = true,
        canViewFullFinancials = true,
        canAccessSettings = true,
        canConfigureAcademySettings = false
    ),
    TEACHER(
        id = "teacher",
        title = "Teacher",
        description = "Class In-charge & Academic Staff Portal",
        badgeColorHex = 0xFF059669, // Emerald Green
        isManagement = false,
        canModifyStudents = false,
        canEnrollStudents = false,
        canEditStudents = false,
        canDeleteStudents = false,
        canRecordPayments = true,
        canSendReminders = false,
        canAccessReports = true,
        canViewFullFinancials = false,
        canAccessSettings = false,
        canConfigureAcademySettings = false
    ),
    STUDENT(
        id = "student",
        title = "Student",
        description = "Student Self-Service Portal (Read-Only Fee Dues & Slips)",
        badgeColorHex = 0xFFEA580C, // Amber / Orange
        isManagement = false,
        canModifyStudents = false,
        canEnrollStudents = false,
        canEditStudents = false,
        canDeleteStudents = false,
        canRecordPayments = false,
        canSendReminders = false,
        canAccessReports = false,
        canViewFullFinancials = false,
        canAccessSettings = false,
        canConfigureAcademySettings = false
    ),
    PARENT(
        id = "parent",
        title = "Parent",
        description = "Guardian Portal (Read-Only Fee Slips & Child Records)",
        badgeColorHex = 0xFFDB2777, // Rose Pink
        isManagement = false,
        canModifyStudents = false,
        canEnrollStudents = false,
        canEditStudents = false,
        canDeleteStudents = false,
        canRecordPayments = false,
        canSendReminders = false,
        canAccessReports = false,
        canViewFullFinancials = false,
        canAccessSettings = false,
        canConfigureAcademySettings = false
    );

    val displayName: String
        get() = title

    val icon: ImageVector
        get() = when (this) {
            PRINCIPAL -> Icons.Default.AccountBalance
            VICE_ADMIN -> Icons.Default.SupervisorAccount
            ADMIN -> Icons.Default.AdminPanelSettings
            TEACHER -> Icons.Default.School
            STUDENT -> Icons.Default.Person
            PARENT -> Icons.Default.FamilyRestroom
        }

    companion object {
        fun fromString(value: String?): UserRole {
            if (value.isNullOrBlank()) return ADMIN
            val clean = value.trim().lowercase()
            return when {
                clean.contains("principal") -> PRINCIPAL
                clean.contains("vice") || clean.contains("vice admin") -> VICE_ADMIN
                clean.contains("admin") -> ADMIN
                clean.contains("teacher") || clean.contains("staff") -> TEACHER
                clean.contains("student") -> STUDENT
                clean.contains("parent") || clean.contains("guardian") -> PARENT
                else -> ADMIN
            }
        }
    }
}
