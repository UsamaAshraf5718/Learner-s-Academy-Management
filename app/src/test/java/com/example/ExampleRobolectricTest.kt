package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AuthPreferences
import com.example.data.model.StaffAccount
import com.example.data.model.UserRole
import com.example.data.repository.AuthRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var authPrefs: AuthPreferences
    private lateinit var authRepository: AuthRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        val sp = context.getSharedPreferences("learner_academy_auth_prefs", Context.MODE_PRIVATE)
        sp.edit().clear().commit()
        authPrefs = AuthPreferences(context)
        authRepository = AuthRepository(context)
    }

    @Test
    fun `read string from context`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("Learner Academy Fees Tracker", appName)
    }

    @Test
    fun `first launch requires Principal bootstrap`() = runBlocking {
        // Initially when app starts fresh, Principal should not be configured
        authPrefs.logout()
        // If not configured, can bootstrap Principal
        val bootstrapResult = authRepository.registerPrincipalBootstrap(
            name = "Principal Test",
            email = "principal@learneracademy.edu",
            pass = "PrincipalPass123"
        )
        assertTrue(bootstrapResult.isSuccess)
        val user = bootstrapResult.getOrNull()
        assertNotNull(user)
        assertEquals("Principal", user?.role)
        assertTrue(authRepository.isPrincipalConfigured())
    }

    @Test
    fun `parent and student can register without principal permission`() = runBlocking {
        val parentResult = authRepository.registerWithEmailAndPassword(
            name = "Parent User",
            email = "parent.sample@gmail.com",
            pass = "ParentPass123",
            role = UserRole.PARENT
        )
        assertTrue(parentResult.isSuccess)
        assertEquals(UserRole.PARENT.title, parentResult.getOrNull()?.role)

        val studentResult = authRepository.registerWithEmailAndPassword(
            name = "Student User",
            email = "student.sample@gmail.com",
            pass = "StudentPass123",
            role = UserRole.STUDENT
        )
        assertTrue(studentResult.isSuccess)
        assertEquals(UserRole.STUDENT.title, studentResult.getOrNull()?.role)
    }

    @Test
    fun `staff registration blocked without prior principal authorization`() = runBlocking {
        val unauthTeacherResult = authRepository.registerWithEmailAndPassword(
            name = "Unauthorized Teacher",
            email = "unauthorized.teacher@gmail.com",
            pass = "TeacherPass123",
            role = UserRole.TEACHER
        )
        // Must fail because teacher was not pre-authorized by Principal
        assertTrue(unauthTeacherResult.isFailure)
        assertTrue(unauthTeacherResult.exceptionOrNull() is SecurityException)

        // Now Principal authorizes the teacher
        val staffAuth = authRepository.createOrAuthorizeStaffAccount(
            StaffAccount(
                email = "authorized.teacher@gmail.com",
                name = "Authorized Teacher",
                role = UserRole.TEACHER
            )
        )
        assertTrue(staffAuth.isSuccess)

        // Now teacher can register and gain Teacher permissions
        val teacherResult = authRepository.registerWithEmailAndPassword(
            name = "Authorized Teacher",
            email = "authorized.teacher@gmail.com",
            pass = "TeacherPass123",
            role = UserRole.TEACHER
        )
        assertTrue(teacherResult.isSuccess)
        assertEquals(UserRole.TEACHER.title, teacherResult.getOrNull()?.role)
    }

    @Test
    fun `manual onboarding initializes system and populates shared database`() = runBlocking {
        val db = com.example.data.local.AppDatabase.getInMemoryInstance(context)
        val academyRepo = com.example.data.repository.AcademyRepository(db.studentDao(), db.feeRecordDao())

        // Database empty check before onboarding
        val initialCount = academyRepo.getStudentCountDirect()
        assertEquals(0, initialCount)
        
        // Complete Principal Onboarding
        val bootstrapResult = authRepository.registerPrincipalBootstrap(
            name = "Rana Umair",
            email = "principal.umair@learneracademy.edu",
            pass = "MasterPrincipal2026"
        )
        assertTrue(bootstrapResult.isSuccess)
        assertTrue(authRepository.isPrincipalConfigured())

        // Seed shared registry
        academyRepo.seedSampleDataIfEmpty("2026")
        val populatedCount = academyRepo.getStudentCountDirect()
        assertTrue(populatedCount > 0)

        db.close()
    }
}
