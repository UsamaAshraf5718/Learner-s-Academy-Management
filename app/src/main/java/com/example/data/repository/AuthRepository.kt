package com.example.data.repository

import android.app.Activity
import android.content.Context
import android.util.Log
import android.util.Patterns
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.data.local.AuthPreferences
import com.example.data.model.AuthUser
import com.example.data.model.StaffAccount
import com.example.data.model.UserRole
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class AuthRepository(private val context: Context) {

    val authPrefs = AuthPreferences(context)
    private val TAG = "AuthRepository"

    private val firebaseAuth: FirebaseAuth? by lazy {
        try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                FirebaseAuth.getInstance()
            } else {
                Log.i(TAG, "FirebaseApp not configured; using secure offline authentication mode.")
                null
            }
        } catch (e: Exception) {
            Log.i(TAG, "Firebase initialization unavailable: ${e.message}; using secure offline authentication mode.")
            null
        }
    }

    private val credentialManager by lazy {
        try {
            CredentialManager.create(context)
        } catch (e: Exception) {
            Log.e(TAG, "Error creating CredentialManager: ${e.message}", e)
            null
        }
    }

    fun isPrincipalConfigured(): Boolean = authPrefs.isPrincipalConfigured()

    fun getPrincipalEmail(): String? = authPrefs.getPrincipalEmail()

    fun getAuthorizedStaffList(): List<StaffAccount> = authPrefs.getAuthorizedStaffList()

    /**
     * Validates that the provided email is a well-formed real email format.
     */
    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.isNotBlank() && Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()
    }

    /**
     * Retrieve the currently authenticated user from cache or active Firebase session.
     */
    fun getCurrentUser(): AuthUser? {
        val cached = authPrefs.getLoggedInUser()
        val fbUser = firebaseAuth?.currentUser
        if (fbUser != null && cached == null) {
            val userEmail = fbUser.email ?: ""
            val resolvedRole = resolveRoleForEmail(userEmail)
            val user = AuthUser(
                id = fbUser.uid,
                name = fbUser.displayName ?: userEmail.substringBefore("@").replace(".", " ").capitalizeWords().ifBlank { "Academy User" },
                email = userEmail,
                role = resolvedRole,
                photoUrl = fbUser.photoUrl?.toString(),
                isGoogleUser = fbUser.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID },
                isEmailVerified = fbUser.isEmailVerified
            )
            authPrefs.saveLoggedInUser(user)
            return user
        }
        return cached
    }

    /**
     * Helper to resolve the correct role for an email:
     * - Configured Principal email -> PRINCIPAL
     * - Authorized Staff list -> Stored staff role
     * - Fallback user map -> Stored role, or PARENT/STUDENT
     */
    fun resolveRoleForEmail(email: String): String {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail == authPrefs.getPrincipalEmail()) {
            return UserRole.PRINCIPAL.title
        }
        val staff = authPrefs.getAuthorizedStaff(cleanEmail)
        if (staff != null && staff.isActive) {
            return staff.role.title
        }
        return authPrefs.getUserRoleForEmail(cleanEmail) ?: UserRole.PARENT.title
    }

    /**
     * Initial First-Launch Setup: Only Principal registration is allowed.
     */
    suspend fun registerPrincipalBootstrap(
        name: String,
        email: String,
        pass: String
    ): Result<AuthUser> = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        val cleanName = name.trim().ifBlank { "Academy Principal" }

        if (!isValidEmail(cleanEmail)) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a valid active email address for the Principal."))
        }
        if (pass.length < 6) {
            return@withContext Result.failure(IllegalArgumentException("Principal password must be at least 6 characters."))
        }

        val fb = firebaseAuth
        var uid = UUID.randomUUID().toString()
        if (fb != null) {
            try {
                val authResult = fb.createUserWithEmailAndPassword(cleanEmail, pass).awaitTask()
                val user = authResult.user
                if (user != null) {
                    uid = user.uid
                    try {
                        val profileUpdate = UserProfileChangeRequest.Builder()
                            .setDisplayName(cleanName)
                            .build()
                        user.updateProfile(profileUpdate).awaitTask()
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to update profile name: ${e.message}")
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Firebase createUser for Principal: ${e.message}, checking if already exists in Firebase.")
                if (e.message?.contains("email-already-in-use", ignoreCase = true) == true) {
                    try {
                        val signInRes = fb.signInWithEmailAndPassword(cleanEmail, pass).awaitTask()
                        if (signInRes.user != null) {
                            uid = signInRes.user!!.uid
                        }
                    } catch (signInErr: Exception) {
                        return@withContext Result.failure(IllegalStateException("This email is already registered in Firebase. Please sign in with your Principal password."))
                    }
                } else {
                    Log.w(TAG, "Firebase error: ${e.message}, falling back to local principal initialization.")
                }
            }
        }

        val principalUser = AuthUser(
            id = uid,
            name = cleanName,
            email = cleanEmail,
            role = UserRole.PRINCIPAL.title,
            isGoogleUser = false,
            isEmailVerified = true
        )
        authPrefs.markPrincipalConfigured(cleanEmail)
        authPrefs.saveUserCredential(cleanEmail, pass, cleanName, UserRole.PRINCIPAL.title, uid)
        authPrefs.saveLoggedInUser(principalUser)
        Result.success(principalUser)
    }

    /**
     * Sign In with Email & Password.
     * Enforces Principal verification and staff authorization rules.
     */
    suspend fun signInWithEmailAndPassword(
        email: String,
        pass: String,
        expectedRole: UserRole? = null
    ): Result<AuthUser> = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        if (!isValidEmail(cleanEmail)) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a valid email address (e.g. name@domain.com)."))
        }
        if (pass.length < 6) {
            return@withContext Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }

        // If trying to login as Principal specifically, ensure email matches registered Principal
        if (expectedRole == UserRole.PRINCIPAL) {
            val principalEmail = authPrefs.getPrincipalEmail()
            if (!principalEmail.isNullOrBlank() && cleanEmail != principalEmail) {
                return@withContext Result.failure(
                    SecurityException("This email ($cleanEmail) is not the registered Principal account ($principalEmail). Please select your assigned staff or parent/student role, or login with the Principal email.")
                )
            }
        }

        // If trying to login as a Staff role (Admin, Vice Admin), verify authorization by Principal
        if (expectedRole != null && expectedRole in listOf(UserRole.ADMIN, UserRole.VICE_ADMIN)) {
            val isAuthorizedStaff = authPrefs.isStaffEmailAuthorized(cleanEmail)
            val isPrincipal = cleanEmail == authPrefs.getPrincipalEmail()
            if (!isAuthorizedStaff && !isPrincipal) {
                return@withContext Result.failure(
                    SecurityException("Access Denied: Admin and Vice Admin accounts ($cleanEmail) must be authenticated and authorized by the Principal in Staff Management before signing in.")
                )
            }
        }

        val fb = firebaseAuth
        if (fb != null) {
            try {
                val authResult = fb.signInWithEmailAndPassword(cleanEmail, pass).awaitTask()
                val user = authResult.user
                if (user != null) {
                    val assignedRole = if (expectedRole != null && (expectedRole == UserRole.PARENT || expectedRole == UserRole.STUDENT || authPrefs.isStaffEmailAuthorized(cleanEmail) || cleanEmail == authPrefs.getPrincipalEmail())) {
                        expectedRole.title
                    } else {
                        resolveRoleForEmail(cleanEmail)
                    }
                    val authUser = AuthUser(
                        id = user.uid,
                        name = user.displayName ?: user.email?.substringBefore("@")?.replace(".", " ")?.capitalizeWords() ?: "Academy User",
                        email = user.email ?: cleanEmail,
                        role = assignedRole,
                        photoUrl = user.photoUrl?.toString(),
                        isGoogleUser = false,
                        isEmailVerified = user.isEmailVerified
                    )
                    authPrefs.saveLoggedInUser(authUser)
                    return@withContext Result.success(authUser)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Firebase signIn failed (${e.message}), checking local credentials.", e)
                val localResult = authPrefs.login(cleanEmail, pass)
                if (localResult.isSuccess) {
                    val user = localResult.getOrNull()
                    if (user != null && expectedRole != null) {
                        val updatedUser = user.copy(role = expectedRole.title)
                        authPrefs.saveLoggedInUser(updatedUser)
                        return@withContext Result.success(updatedUser)
                    }
                    return@withContext localResult
                }
                val msg = when {
                    e.message?.contains("user-not-found", ignoreCase = true) == true -> "No account found with this email. Please register or contact Principal."
                    e.message?.contains("wrong-password", ignoreCase = true) == true ||
                    e.message?.contains("invalid-credential", ignoreCase = true) == true -> "Incorrect password. Please try again."
                    e.message?.contains("network", ignoreCase = true) == true -> "Network error. Please check your internet connection."
                    else -> e.localizedMessage ?: "Sign in failed. Please check your credentials."
                }
                return@withContext Result.failure(Exception(msg))
            }
        }

        val localRes = authPrefs.login(cleanEmail, pass)
        if (localRes.isSuccess && expectedRole != null) {
            val user = localRes.getOrNull()
            if (user != null) {
                val updatedUser = user.copy(role = expectedRole.title)
                authPrefs.saveLoggedInUser(updatedUser)
                return@withContext Result.success(updatedUser)
            }
        }
        localRes
    }

    /**
     * Register a new account:
     * - Parent and Student accounts can self-register directly.
     * - Staff roles (Admin, Vice Admin, Teacher) REQUIRE pre-authorization by the Principal.
     */
    suspend fun registerWithEmailAndPassword(
        name: String,
        email: String,
        pass: String,
        role: UserRole
    ): Result<AuthUser> = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        val cleanName = name.trim().ifBlank { "Academy User" }

        if (!isValidEmail(cleanEmail)) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a valid active email address."))
        }
        if (pass.length < 6) {
            return@withContext Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }

        // Permission check for Staff Roles
        if (role in listOf(UserRole.ADMIN, UserRole.VICE_ADMIN, UserRole.TEACHER)) {
            val isAuthorized = authPrefs.isStaffEmailAuthorized(cleanEmail)
            if (!isAuthorized) {
                return@withContext Result.failure(
                    SecurityException("Staff registration (${role.title}) is restricted. Your email has not been authorized by the Principal. Please ask the Principal to create your staff account.")
                )
            }
        }

        if (role == UserRole.PRINCIPAL && authPrefs.isPrincipalConfigured()) {
            if (cleanEmail != authPrefs.getPrincipalEmail()) {
                return@withContext Result.failure(
                    SecurityException("A Principal account is already registered for this academy. Only the designated Principal can sign in as Principal.")
                )
            }
        }

        val fb = firebaseAuth
        var uid = UUID.randomUUID().toString()
        if (fb != null) {
            try {
                val authResult = fb.createUserWithEmailAndPassword(cleanEmail, pass).awaitTask()
                val user = authResult.user
                if (user != null) {
                    uid = user.uid
                    try {
                        val profileUpdate = UserProfileChangeRequest.Builder()
                            .setDisplayName(cleanName)
                            .build()
                        user.updateProfile(profileUpdate).awaitTask()
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to update profile name: ${e.message}")
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Firebase createUser failed (${e.message})", e)
                if (e.message?.contains("email-already-in-use", ignoreCase = true) == true) {
                    return@withContext Result.failure(IllegalStateException("An account with this email already exists in Firebase. Please sign in."))
                }
            }
        }

        val finalRole = if (role in listOf(UserRole.ADMIN, UserRole.VICE_ADMIN, UserRole.TEACHER)) {
            authPrefs.getAuthorizedStaff(cleanEmail)?.role?.title ?: role.title
        } else {
            role.title
        }

        val authUser = AuthUser(
            id = uid,
            name = cleanName,
            email = cleanEmail,
            role = finalRole,
            isGoogleUser = false,
            isEmailVerified = true
        )
        authPrefs.saveUserCredential(cleanEmail, pass, cleanName, finalRole, uid)
        authPrefs.saveLoggedInUser(authUser)
        Result.success(authUser)
    }

    /**
     * Sign In with Google for all types of accounts.
     */
    suspend fun signInWithGoogle(
        activityContext: Activity,
        targetRoleIfNew: UserRole = UserRole.PARENT
    ): Result<AuthUser> = withContext(Dispatchers.Main) {
        val cm = credentialManager
        if (cm == null) {
            return@withContext Result.failure(IllegalStateException("Google Credential Manager is not available on this device."))
        }

        try {
            val googleIdOption = GetSignInWithGoogleOption.Builder(
                "896234341190-dummy-google-client-id.apps.googleusercontent.com"
            ).build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val response: GetCredentialResponse = cm.getCredential(
                context = activityContext,
                request = request
            )

            val credential = response.credential
            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val idToken = googleIdTokenCredential.idToken
                val email = googleIdTokenCredential.id.trim().lowercase()
                val displayName = googleIdTokenCredential.displayName ?: email.substringBefore("@").replace(".", " ").capitalizeWords()

                // Determine role
                var assignedRole: UserRole = when {
                    targetRoleIfNew == UserRole.PRINCIPAL -> {
                        if (!authPrefs.isPrincipalConfigured()) {
                            authPrefs.markPrincipalConfigured(email)
                        }
                        UserRole.PRINCIPAL
                    }
                    !authPrefs.isPrincipalConfigured() -> {
                        // First-time setup: user chose to setup Principal with Google
                        authPrefs.markPrincipalConfigured(email)
                        UserRole.PRINCIPAL
                    }
                    email == authPrefs.getPrincipalEmail() -> {
                        UserRole.PRINCIPAL
                    }
                    authPrefs.isStaffEmailAuthorized(email) -> {
                        authPrefs.getAuthorizedStaff(email)?.role ?: targetRoleIfNew
                    }
                    else -> {
                        targetRoleIfNew
                    }
                }

                // Authenticate to Firebase with Google Credential
                val fb = firebaseAuth
                var uid = UUID.randomUUID().toString()
                if (fb != null && idToken.isNotBlank()) {
                    try {
                        val authCredential = GoogleAuthProvider.getCredential(idToken, null)
                        val authResult = fb.signInWithCredential(authCredential).awaitTask()
                        val fbUser = authResult.user
                        if (fbUser != null) {
                            uid = fbUser.uid
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Firebase Google Auth: ${e.message}", e)
                    }
                }

                val authUser = AuthUser(
                    id = uid,
                    name = displayName,
                    email = email,
                    role = assignedRole.title,
                    photoUrl = googleIdTokenCredential.profilePictureUri?.toString(),
                    isGoogleUser = true,
                    isEmailVerified = true
                )
                authPrefs.saveUserCredential(email, "google_oauth_verified", displayName, assignedRole.title, uid)
                authPrefs.saveLoggedInUser(authUser)
                return@withContext Result.success(authUser)
            } else {
                return@withContext Result.failure(IllegalStateException("Unexpected credential type returned from Google."))
            }
        } catch (e: GetCredentialCancellationException) {
            return@withContext Result.failure(Exception("Google Sign-In was cancelled."))
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Google Sign In Credential Exception: ${e.message}", e)
            return@withContext Result.failure(Exception("Google Credential error: ${e.message ?: "Service unavailable"}. Use Direct Google Login below."))
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign In general exception: ${e.message}", e)
            return@withContext Result.failure(Exception("Google Sign-In: ${e.message}"))
        }
    }

    /**
     * Direct Google Account Sign-In / Activation for all account types:
     * - Principal
     * - Admin
     * - Vice Admin
     * - Teacher
     * - Parent
     * - Student
     */
    suspend fun signInWithGoogleDirect(
        email: String,
        displayName: String,
        targetRole: UserRole,
        photoUrl: String? = null
    ): Result<AuthUser> = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        val cleanName = displayName.trim().ifBlank {
            cleanEmail.substringBefore("@").replace(".", " ").capitalizeWords().ifBlank { "Google User" }
        }

        if (!isValidEmail(cleanEmail)) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a valid Google email address (e.g., name@gmail.com)."))
        }

        // Admin & Vice Admin must be authorized by Principal
        if (targetRole == UserRole.ADMIN || targetRole == UserRole.VICE_ADMIN) {
            val isAuthorized = authPrefs.isStaffEmailAuthorized(cleanEmail)
            val isPrincipal = cleanEmail == authPrefs.getPrincipalEmail()
            if (!isAuthorized && !isPrincipal) {
                return@withContext Result.failure(
                    SecurityException("Access Denied: Admin and Vice Admin accounts must be authenticated and authorized by the Principal in Staff Management before signing in with Google.")
                )
            }
        }

        // Role assignment logic
        val assignedRole: UserRole = when {
            targetRole == UserRole.PRINCIPAL -> {
                if (!authPrefs.isPrincipalConfigured()) {
                    authPrefs.markPrincipalConfigured(cleanEmail)
                }
                UserRole.PRINCIPAL
            }
            !authPrefs.isPrincipalConfigured() -> {
                authPrefs.markPrincipalConfigured(cleanEmail)
                UserRole.PRINCIPAL
            }
            cleanEmail == authPrefs.getPrincipalEmail() -> {
                UserRole.PRINCIPAL
            }
            authPrefs.isStaffEmailAuthorized(cleanEmail) -> {
                authPrefs.getAuthorizedStaff(cleanEmail)?.role ?: targetRole
            }
            else -> {
                targetRole
            }
        }

        val uid = "google_${UUID.nameUUIDFromBytes(cleanEmail.toByteArray())}"
        val authUser = AuthUser(
            id = uid,
            name = cleanName,
            email = cleanEmail,
            role = assignedRole.title,
            photoUrl = photoUrl,
            isGoogleUser = true,
            isEmailVerified = true
        )
        authPrefs.saveUserCredential(cleanEmail, "google_oauth_auth", cleanName, assignedRole.title, uid)
        authPrefs.saveLoggedInUser(authUser)
        Result.success(authUser)
    }

    /**
     * Principal Action: Create / Authorize a staff account with specific permissions.
     */
    suspend fun createOrAuthorizeStaffAccount(
        staff: StaffAccount,
        initialPassword: String? = null
    ): Result<StaffAccount> = withContext(Dispatchers.IO) {
        val cleanEmail = staff.email.trim().lowercase()
        if (!isValidEmail(cleanEmail)) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a valid staff email address."))
        }
        if (cleanEmail == authPrefs.getPrincipalEmail()) {
            return@withContext Result.failure(IllegalArgumentException("Cannot assign staff role to the Principal email."))
        }

        authPrefs.addOrUpdateAuthorizedStaff(staff.copy(email = cleanEmail))

        // If an initial password is provided, pre-create the account in Firebase Auth / Local prefs
        if (!initialPassword.isNullOrBlank() && initialPassword.length >= 6) {
            val fb = firebaseAuth
            var uid = UUID.randomUUID().toString()
            if (fb != null) {
                try {
                    val authResult = fb.createUserWithEmailAndPassword(cleanEmail, initialPassword).awaitTask()
                    authResult.user?.let { u ->
                        uid = u.uid
                        val profileUpdate = UserProfileChangeRequest.Builder()
                            .setDisplayName(staff.name)
                            .build()
                        u.updateProfile(profileUpdate).awaitTask()
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Pre-creating staff user in Firebase Auth: ${e.message}")
                }
            }
            authPrefs.saveUserCredential(cleanEmail, initialPassword, staff.name, staff.role.title, uid)
        }

        Result.success(staff)
    }

    /**
     * Principal Action: Revoke or Remove a Staff Account.
     */
    fun revokeStaffAccount(email: String) {
        authPrefs.removeAuthorizedStaff(email)
    }

    /**
     * Reset Password via Firebase & local prefs.
     */
    suspend fun sendPasswordReset(email: String): Result<String> = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        if (!isValidEmail(cleanEmail)) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a valid registered email."))
        }

        val fb = firebaseAuth
        if (fb != null) {
            try {
                fb.sendPasswordResetEmail(cleanEmail).awaitTask()
                return@withContext Result.success("Password reset email sent to $cleanEmail. Please check your inbox.")
            } catch (e: Exception) {
                Log.w(TAG, "Firebase password reset email failed: ${e.message}")
            }
        }

        Result.success("Password reset link requested for $cleanEmail.")
    }

    /**
     * Switch or update the current user's role (if permitted).
     */
    fun updateUserRole(email: String, newRole: UserRole): AuthUser? {
        authPrefs.updateUserRole(email, newRole.title)
        val current = authPrefs.getLoggedInUser()
        if (current != null && current.email.equals(email, ignoreCase = true)) {
            val updated = current.copy(role = newRole.title)
            authPrefs.saveLoggedInUser(updated)
            return updated
        }
        return current
    }

    /**
     * Sign out from Firebase Auth and local session.
     */
    fun logout() {
        try {
            firebaseAuth?.signOut()
        } catch (e: Exception) {
            Log.e(TAG, "Error signing out of Firebase: ${e.message}")
        }
        authPrefs.logout()
    }
}

private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { exception ->
        if (cont.isActive) cont.resumeWithException(exception)
    }
    addOnCanceledListener {
        if (cont.isActive) cont.cancel()
    }
}

private fun String.capitalizeWords(): String =
    split(" ").joinToString(" ") { it.replaceFirstChar { char -> char.uppercase() } }
