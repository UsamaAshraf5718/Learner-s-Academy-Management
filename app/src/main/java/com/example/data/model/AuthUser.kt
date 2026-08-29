package com.example.data.model

data class AuthUser(
    val id: String,
    val name: String,
    val email: String,
    val role: String = "Principal",
    val academyName: String = "Learner's Academy Chack Ayia",
    val photoUrl: String? = null,
    val isGoogleUser: Boolean = false,
    val isEmailVerified: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    val userRole: UserRole
        get() = UserRole.fromString(role)

    val isPrincipal: Boolean
        get() = userRole == UserRole.PRINCIPAL

    val isAdminOrPrincipal: Boolean
        get() = userRole in listOf(UserRole.PRINCIPAL, UserRole.VICE_ADMIN, UserRole.ADMIN)

    val canManageStudents: Boolean
        get() = userRole.canModifyStudents

    val canEnroll: Boolean
        get() = userRole.canEnrollStudents

    val canEditStudent: Boolean
        get() = userRole.canEditStudents

    val canDeleteStudent: Boolean
        get() = userRole.canDeleteStudents

    val canRecordFees: Boolean
        get() = userRole.canRecordPayments

    val canRecordPayments: Boolean
        get() = userRole.canRecordPayments

    val canBroadcastReminders: Boolean
        get() = userRole.canSendReminders

    val canViewFinancialAudits: Boolean
        get() = userRole.canViewFullFinancials

    val canConfigureOffice: Boolean
        get() = userRole.canConfigureAcademySettings

    val canConfigureAcademySettings: Boolean
        get() = userRole.canConfigureAcademySettings
}
