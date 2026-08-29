package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.AuthUser
import com.example.data.model.StaffAccount
import com.example.data.model.UserRole
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class AuthPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("learner_academy_auth", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_LOGGED_IN_USER = "logged_in_user_json"
        private const val KEY_USERS_LIST = "registered_users_map"
        private const val KEY_AUTHORIZED_STAFF = "authorized_staff_accounts"
        private const val KEY_THEME_MODE = "app_theme_mode"
        private const val KEY_PRINCIPAL_EMAIL = "configured_principal_email"
        private const val KEY_IS_PRINCIPAL_CONFIGURED = "is_principal_configured"
        private const val KEY_OFFICE_ACADEMY_NAME = "office_academy_name"
        private const val KEY_OFFICE_PRINCIPAL_NAME = "office_principal_name"
        private const val KEY_OFFICE_PHONE = "office_phone_no"
        private const val KEY_OFFICE_WHATSAPP = "office_whatsapp_no"
        private const val KEY_OFFICE_EMAIL = "office_email_address"
        private const val KEY_OFFICE_ADDRESS = "office_academy_address"
        private const val KEY_OFFICE_TIMINGS = "office_working_timings"
    }

    fun getAcademyOfficeInfo(): com.example.data.model.AcademyOfficeInfo {
        return com.example.data.model.AcademyOfficeInfo(
            academyName = prefs.getString(KEY_OFFICE_ACADEMY_NAME, "The Learner's Academy Chack Ayia") ?: "The Learner's Academy Chack Ayia",
            principalName = prefs.getString(KEY_OFFICE_PRINCIPAL_NAME, "Rana Umair (Principal)") ?: "Rana Umair (Principal)",
            officePhone = prefs.getString(KEY_OFFICE_PHONE, "0300-1234567") ?: "0300-1234567",
            officeWhatsapp = prefs.getString(KEY_OFFICE_WHATSAPP, "0300-1234567") ?: "0300-1234567",
            officeEmail = prefs.getString(KEY_OFFICE_EMAIL, getPrincipalEmail() ?: "office@learnersacademy.com") ?: "office@learnersacademy.com",
            academyAddress = prefs.getString(KEY_OFFICE_ADDRESS, "Chack Ayia") ?: "Chack Ayia",
            officeTimings = prefs.getString(KEY_OFFICE_TIMINGS, "8:00 AM - 2:00 PM (Mon - Sat)") ?: "8:00 AM - 2:00 PM (Mon - Sat)"
        )
    }

    fun saveAcademyOfficeInfo(info: com.example.data.model.AcademyOfficeInfo) {
        prefs.edit()
            .putString(KEY_OFFICE_ACADEMY_NAME, info.academyName)
            .putString(KEY_OFFICE_PRINCIPAL_NAME, info.principalName)
            .putString(KEY_OFFICE_PHONE, info.officePhone)
            .putString(KEY_OFFICE_WHATSAPP, info.officeWhatsapp)
            .putString(KEY_OFFICE_EMAIL, info.officeEmail)
            .putString(KEY_OFFICE_ADDRESS, info.academyAddress)
            .putString(KEY_OFFICE_TIMINGS, info.officeTimings)
            .apply()
    }

    fun getThemeMode(): String {
        return prefs.getString(KEY_THEME_MODE, "SYSTEM") ?: "SYSTEM"
    }

    fun setThemeMode(mode: String) {
        prefs.edit().putString(KEY_THEME_MODE, mode).apply()
    }

    /**
     * Returns true if a Principal account has been set up on first launch.
     */
    fun isPrincipalConfigured(): Boolean {
        return prefs.getBoolean(KEY_IS_PRINCIPAL_CONFIGURED, false) && !getPrincipalEmail().isNullOrBlank()
    }

    fun getPrincipalEmail(): String? {
        return prefs.getString(KEY_PRINCIPAL_EMAIL, null)
    }

    fun markPrincipalConfigured(email: String) {
        prefs.edit()
            .putBoolean(KEY_IS_PRINCIPAL_CONFIGURED, true)
            .putString(KEY_PRINCIPAL_EMAIL, email.trim().lowercase())
            .apply()
    }

    fun getLoggedInUser(): AuthUser? {
        val userJson = prefs.getString(KEY_LOGGED_IN_USER, null) ?: return null
        return try {
            val obj = JSONObject(userJson)
            AuthUser(
                id = obj.getString("id"),
                name = obj.getString("name"),
                email = obj.getString("email"),
                role = obj.optString("role", UserRole.STUDENT.title),
                academyName = obj.optString("academyName", "The Learner Academy Chack Ayia"),
                photoUrl = if (obj.has("photoUrl") && !obj.isNull("photoUrl")) obj.getString("photoUrl") else null,
                isGoogleUser = obj.optBoolean("isGoogleUser", false),
                isEmailVerified = obj.optBoolean("isEmailVerified", true),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis())
            )
        } catch (e: Exception) {
            null
        }
    }

    fun saveLoggedInUser(user: AuthUser) {
        val obj = JSONObject().apply {
            put("id", user.id)
            put("name", user.name)
            put("email", user.email)
            put("role", user.role)
            put("academyName", user.academyName)
            put("photoUrl", user.photoUrl)
            put("isGoogleUser", user.isGoogleUser)
            put("isEmailVerified", user.isEmailVerified)
            put("createdAt", user.createdAt)
        }
        prefs.edit().putString(KEY_LOGGED_IN_USER, obj.toString()).apply()
    }

    fun logout() {
        prefs.edit().remove(KEY_LOGGED_IN_USER).apply()
    }

    fun getUserRoleForEmail(email: String): String? {
        val cleanEmail = email.trim().lowercase()
        // If it's the registered Principal email
        if (cleanEmail == getPrincipalEmail()) {
            return UserRole.PRINCIPAL.title
        }

        // Check if authorized staff
        val staff = getAuthorizedStaff(cleanEmail)
        if (staff != null && staff.isActive) {
            return staff.role.title
        }

        val usersJson = prefs.getString(KEY_USERS_LIST, "{}") ?: "{}"
        return try {
            val map = JSONObject(usersJson)
            if (map.has(cleanEmail)) {
                map.getJSONObject(cleanEmail).optString("role", null)
            } else null
        } catch (e: Exception) {
            null
        }
    }

    fun updateUserRole(email: String, newRole: String) {
        val cleanEmail = email.trim().lowercase()
        val usersJson = prefs.getString(KEY_USERS_LIST, "{}") ?: "{}"
        try {
            val map = JSONObject(usersJson)
            if (map.has(cleanEmail)) {
                val userObj = map.getJSONObject(cleanEmail)
                userObj.put("role", newRole)
                map.put(cleanEmail, userObj)
                prefs.edit().putString(KEY_USERS_LIST, map.toString()).apply()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // --- Authorized Staff Management (Principal Permissions) ---

    fun getAuthorizedStaffList(): List<StaffAccount> {
        val staffJson = prefs.getString(KEY_AUTHORIZED_STAFF, "[]") ?: "[]"
        val list = mutableListOf<StaffAccount>()
        return try {
            val array = JSONArray(staffJson)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val role = UserRole.fromString(obj.optString("role", "Teacher"))
                list.add(
                    StaffAccount(
                        email = obj.getString("email"),
                        name = obj.optString("name", "Staff Member"),
                        role = role,
                        canModifyStudents = obj.optBoolean("canModifyStudents", role.canModifyStudents),
                        canRecordPayments = obj.optBoolean("canRecordPayments", role.canRecordPayments),
                        canAccessReports = obj.optBoolean("canAccessReports", role.canAccessReports),
                        canAccessSettings = obj.optBoolean("canAccessSettings", role.canAccessSettings),
                        addedByPrincipal = obj.optString("addedByPrincipal", ""),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        isActive = obj.optBoolean("isActive", true)
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveAuthorizedStaffList(list: List<StaffAccount>) {
        val array = JSONArray()
        list.forEach { staff ->
            val obj = JSONObject().apply {
                put("email", staff.email.trim().lowercase())
                put("name", staff.name)
                put("role", staff.role.title)
                put("canModifyStudents", staff.canModifyStudents)
                put("canRecordPayments", staff.canRecordPayments)
                put("canAccessReports", staff.canAccessReports)
                put("canAccessSettings", staff.canAccessSettings)
                put("addedByPrincipal", staff.addedByPrincipal)
                put("createdAt", staff.createdAt)
                put("isActive", staff.isActive)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_AUTHORIZED_STAFF, array.toString()).apply()
    }

    fun addOrUpdateAuthorizedStaff(staff: StaffAccount) {
        val currentList = getAuthorizedStaffList().toMutableList()
        val cleanEmail = staff.email.trim().lowercase()
        val existingIndex = currentList.indexOfFirst { it.email.equals(cleanEmail, ignoreCase = true) }
        if (existingIndex >= 0) {
            currentList[existingIndex] = staff.copy(email = cleanEmail)
        } else {
            currentList.add(staff.copy(email = cleanEmail))
        }
        saveAuthorizedStaffList(currentList)
        updateUserRole(cleanEmail, staff.role.title)
    }

    fun removeAuthorizedStaff(email: String) {
        val currentList = getAuthorizedStaffList().filterNot { it.email.equals(email.trim(), ignoreCase = true) }
        saveAuthorizedStaffList(currentList)
    }

    fun isStaffEmailAuthorized(email: String): Boolean {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail == getPrincipalEmail()) return true
        val staff = getAuthorizedStaff(cleanEmail)
        return staff != null && staff.isActive
    }

    fun getAuthorizedStaff(email: String): StaffAccount? {
        val cleanEmail = email.trim().lowercase()
        return getAuthorizedStaffList().find { it.email.equals(cleanEmail, ignoreCase = true) }
    }

    // --- Local Credentials (Fallback & Offline Mode) ---

    fun register(name: String, email: String, password: String, role: String): Result<AuthUser> {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }
        if (hasUser(cleanEmail)) {
            return Result.failure(IllegalStateException("An account with this email already exists. Please sign in."))
        }

        val user = AuthUser(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "Academy User" },
            email = cleanEmail,
            role = role.trim().ifBlank { UserRole.PARENT.title },
            isGoogleUser = false
        )

        saveUserCredential(cleanEmail, password, user.name, user.role, user.id)
        saveLoggedInUser(user)
        return Result.success(user)
    }

    fun login(email: String, password: String): Result<AuthUser> {
        val cleanEmail = email.trim().lowercase()
        val usersJson = prefs.getString(KEY_USERS_LIST, "{}") ?: "{}"
        return try {
            val map = JSONObject(usersJson)
            if (!map.has(cleanEmail)) {
                return Result.failure(IllegalArgumentException("No account found for $cleanEmail. Please sign up or contact Principal."))
            }
            val record = map.getJSONObject(cleanEmail)
            val storedPassword = record.getString("password")
            if (storedPassword != password) {
                return Result.failure(IllegalArgumentException("Incorrect password. Please try again."))
            }

            val role = getUserRoleForEmail(cleanEmail) ?: record.optString("role", UserRole.STUDENT.title)
            val user = AuthUser(
                id = record.optString("id", UUID.randomUUID().toString()),
                name = record.optString("name", "Academy User"),
                email = cleanEmail,
                role = role,
                academyName = "The Learner Academy Chack Ayia"
            )
            saveLoggedInUser(user)
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun resetPassword(email: String, newPassword: String): Result<Boolean> {
        val cleanEmail = email.trim().lowercase()
        if (!hasUser(cleanEmail)) {
            return Result.failure(IllegalArgumentException("No account found with this email."))
        }
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("New password must be at least 6 characters."))
        }

        val usersJson = prefs.getString(KEY_USERS_LIST, "{}") ?: "{}"
        try {
            val map = JSONObject(usersJson)
            val record = map.getJSONObject(cleanEmail)
            record.put("password", newPassword)
            map.put(cleanEmail, record)
            prefs.edit().putString(KEY_USERS_LIST, map.toString()).apply()
            return Result.success(true)
        } catch (e: Exception) {
            return Result.failure(e)
        }
    }

    fun hasUser(email: String): Boolean {
        val usersJson = prefs.getString(KEY_USERS_LIST, "{}") ?: "{}"
        return try {
            JSONObject(usersJson).has(email.lowercase())
        } catch (e: Exception) {
            false
        }
    }

    fun saveUserCredential(
        email: String,
        password: String,
        name: String,
        role: String,
        id: String = UUID.randomUUID().toString()
    ) {
        val usersJson = prefs.getString(KEY_USERS_LIST, "{}") ?: "{}"
        try {
            val map = JSONObject(usersJson)
            val userObj = JSONObject().apply {
                put("id", id)
                put("email", email.lowercase())
                put("password", password)
                put("name", name)
                put("role", role)
            }
            map.put(email.lowercase(), userObj)
            prefs.edit().putString(KEY_USERS_LIST, map.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
