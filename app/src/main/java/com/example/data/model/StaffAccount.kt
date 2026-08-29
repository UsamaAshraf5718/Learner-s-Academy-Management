package com.example.data.model

data class StaffAccount(
    val email: String,
    val name: String,
    val role: UserRole,
    val canModifyStudents: Boolean = role.canModifyStudents,
    val canRecordPayments: Boolean = role.canRecordPayments,
    val canAccessReports: Boolean = role.canAccessReports,
    val canAccessSettings: Boolean = role.canAccessSettings,
    val addedByPrincipal: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val isActive: Boolean = true
)
