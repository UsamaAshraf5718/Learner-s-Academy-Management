package com.example.ui.screens

import android.app.Activity
import android.util.Patterns
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UserRole
import com.example.ui.components.OnboardingWizard
import com.example.ui.components.SelectOrAddYearDialog
import com.example.ui.theme.UnpaidRed
import com.example.ui.viewmodel.AcademyViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    viewModel: AcademyViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isAuthLoading by viewModel.isAuthLoading.collectAsStateWithLifecycle()
    val isPrincipalConfigured by viewModel.isPrincipalConfigured.collectAsStateWithLifecycle()
    val requiresOnboarding by viewModel.requiresOnboarding.collectAsStateWithLifecycle()
    val selectedYear by viewModel.selectedYear.collectAsStateWithLifecycle()
    val availableYears by viewModel.availableYears.collectAsStateWithLifecycle()

    var temporarySkipOnboarding by remember { mutableStateOf(false) }
    var showYearDialog by remember { mutableStateOf(false) }

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Login, 1: Register (Parent/Student), 2: Reset Password

    // Sign In Form State
    var selectedLoginRole by remember { mutableStateOf(UserRole.PRINCIPAL) }
    var loginEmail by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var loginPasswordVisible by remember { mutableStateOf(false) }
    var loginErrorMessage by remember { mutableStateOf<String?>(null) }

    // Student Login State
    var studentRollInput by remember { mutableStateOf("") }
    var studentPinInput by remember { mutableStateOf("") }

    // Parent Login State
    var parentPhoneInput by remember { mutableStateOf("") }
    var parentPinInput by remember { mutableStateOf("") }

    // Register Form State (Parent / Student self-registration)
    var regName by remember { mutableStateOf("") }
    var regEmail by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regRole by remember { mutableStateOf(UserRole.PARENT) }
    var regPasswordVisible by remember { mutableStateOf(false) }
    var regErrorMessage by remember { mutableStateOf<String?>(null) }

    // Reset Password State
    var resetEmail by remember { mutableStateOf("") }
    var resetMessage by remember { mutableStateOf<String?>(null) }
    var resetIsError by remember { mutableStateOf(false) }

    // Google Sign-In Target Role Dialog & Direct Sign-In
    var showGoogleRoleDialog by remember { mutableStateOf(false) }
    var googleSelectedRole by remember { mutableStateOf(UserRole.PARENT) }
    var googleEmailInput by remember { mutableStateOf("ranau3491@gmail.com") }
    var googleNameInput by remember { mutableStateOf("") }
    var googleDialogError by remember { mutableStateOf<String?>(null) }

    val scrollState = rememberScrollState()

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Academy Brand Header
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF2563EB)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.School,
                    contentDescription = "Academy Logo",
                    tint = Color.White,
                    modifier = Modifier.size(38.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "LEARNER'S ACADEMY",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp
                ),
                color = Color(0xFF2563EB)
            )

            Text(
                text = "Chack Ayia",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                ),
                color = MaterialTheme.colorScheme.onBackground
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = Color(0xFF10B981),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Role-Gated & Principal-Supervised Architecture",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Check if System Initialization / Principal Onboarding is required
            if (requiresOnboarding && !temporarySkipOnboarding) {
                // FIRST LAUNCH & EMPTY DATABASE ONBOARDING FLOW: Forces Principal Setup
                OnboardingWizard(
                    isAuthLoading = isAuthLoading,
                    onCompleteOnboarding = { name, email, pass, academicYear, seedStandardRegistry ->
                        viewModel.completePrincipalOnboarding(
                            name = name,
                            email = email,
                            pass = pass,
                            academicYear = academicYear,
                            seedDefaultBatches = seedStandardRegistry
                        )
                    },
                    onCompleteGoogleOnboarding = { activity, academicYear, seedStandardRegistry ->
                        viewModel.completePrincipalOnboardingWithGoogle(
                            activity = activity,
                            academicYear = academicYear,
                            seedDefaultBatches = seedStandardRegistry
                        )
                    },
                    onSkipToRegularAuth = {
                        temporarySkipOnboarding = true
                    }
                )
            } else {
                // NORMAL AUTH MODE (Principal configured or non-principal bypass)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    shadowElevation = 3.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        // Academic Session Year Pill
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF1F5F9),
                            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showYearDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = null,
                                        tint = Color(0xFF2563EB),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Session Year: ",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = selectedYear,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF2563EB)
                                    )
                                }
                                Text(
                                    text = "Change / Add Year",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    ),
                                    color = Color(0xFF2563EB)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Auth Tabs
                        TabRow(
                            selectedTabIndex = selectedTab,
                            containerColor = Color(0xFFF8FAFC),
                            modifier = Modifier.clip(RoundedCornerShape(14.dp)),
                            indicator = { tabPositions ->
                                if (selectedTab < tabPositions.size) {
                                    TabRowDefaults.SecondaryIndicator(
                                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                        color = Color(0xFF2563EB),
                                        height = 3.dp
                                    )
                                }
                            },
                            divider = {}
                        ) {
                            Tab(
                                selected = selectedTab == 0,
                                onClick = {
                                    selectedTab = 0
                                    loginErrorMessage = null
                                },
                                text = {
                                    Text(
                                        "Sign In",
                                        fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.sp
                                    )
                                },
                                modifier = Modifier.testTag("tab_login")
                            )
                            Tab(
                                selected = selectedTab == 1,
                                onClick = {
                                    selectedTab = 1
                                    regErrorMessage = null
                                },
                                text = {
                                    Text(
                                        "Register",
                                        fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.sp
                                    )
                                },
                                modifier = Modifier.testTag("tab_register")
                            )
                            Tab(
                                selected = selectedTab == 2,
                                onClick = {
                                    selectedTab = 2
                                    resetMessage = null
                                },
                                text = {
                                    Text(
                                        "Reset Pass",
                                        fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.sp
                                    )
                                },
                                modifier = Modifier.testTag("tab_reset")
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // 1. SIGN IN FORM WITH ROLE SELECTION
                        if (selectedTab == 0) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                // Login Role Selector Header
                                Text(
                                    text = "Select Login Portal / Role",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                // Role selection chips organized by category
                                // 1. Administration & Faculty
                                Text(
                                    text = "ADMINISTRATION & STAFF",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                    color = Color(0xFF64748B)
                                )
                                val staffRoles = listOf(UserRole.PRINCIPAL, UserRole.ADMIN, UserRole.VICE_ADMIN, UserRole.TEACHER)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    staffRoles.forEach { role ->
                                        val isSelected = selectedLoginRole == role
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSelected) Color(role.badgeColorHex).copy(alpha = 0.15f) else Color(0xFFF1F5F9),
                                            border = BorderStroke(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) Color(role.badgeColorHex) else Color(0xFFCBD5E1)
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    selectedLoginRole = role
                                                    loginErrorMessage = null
                                                }
                                                .testTag("login_role_${role.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = role.icon,
                                                    contentDescription = null,
                                                    tint = if (isSelected) Color(role.badgeColorHex) else Color(0xFF64748B),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = role.title,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        fontSize = 11.sp
                                                    ),
                                                    color = if (isSelected) Color(role.badgeColorHex) else Color(0xFF334155)
                                                )
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Default.CheckCircle,
                                                        contentDescription = null,
                                                        tint = Color(role.badgeColorHex),
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // 2. Students & Families
                                Text(
                                    text = "STUDENTS & PARENTS",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                    color = Color(0xFF64748B)
                                )
                                val familyRoles = listOf(UserRole.STUDENT, UserRole.PARENT)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    familyRoles.forEach { role ->
                                        val isSelected = selectedLoginRole == role
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSelected) Color(role.badgeColorHex).copy(alpha = 0.15f) else Color(0xFFF1F5F9),
                                            border = BorderStroke(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) Color(role.badgeColorHex) else Color(0xFFCBD5E1)
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    selectedLoginRole = role
                                                    loginErrorMessage = null
                                                }
                                                .testTag("login_role_${role.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = role.icon,
                                                    contentDescription = null,
                                                    tint = if (isSelected) Color(role.badgeColorHex) else Color(0xFF64748B),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = role.title,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        fontSize = 11.sp
                                                    ),
                                                    color = if (isSelected) Color(role.badgeColorHex) else Color(0xFF334155)
                                                )
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Default.CheckCircle,
                                                        contentDescription = null,
                                                        tint = Color(role.badgeColorHex),
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Role Context Banner
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(selectedLoginRole.badgeColorHex).copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, Color(selectedLoginRole.badgeColorHex).copy(alpha = 0.2f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = selectedLoginRole.icon,
                                            contentDescription = null,
                                            tint = Color(selectedLoginRole.badgeColorHex),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = when (selectedLoginRole) {
                                                UserRole.PRINCIPAL -> "Principal Portal: Full administrative oversight and staff authorization."
                                                UserRole.ADMIN, UserRole.VICE_ADMIN, UserRole.TEACHER -> "Staff Portal (${selectedLoginRole.title}): Requires Principal's authorization."
                                                UserRole.STUDENT -> "Student Portal: Access your fee records, monthly vouchers & status with your Roll #."
                                                UserRole.PARENT -> "Parent Portal: Access your children's fee dues, invoices & receipt cards."
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                // ROLE-SPECIFIC INPUT FORMS
                                when (selectedLoginRole) {
                                    UserRole.STUDENT -> {
                                        OutlinedTextField(
                                            value = studentRollInput,
                                            onValueChange = {
                                                studentRollInput = it
                                                loginErrorMessage = null
                                            },
                                            label = { Text("Student Roll Number / Name *") },
                                            leadingIcon = {
                                                Icon(Icons.Default.Badge, contentDescription = null, tint = Color(selectedLoginRole.badgeColorHex))
                                            },
                                            placeholder = { Text("e.g. 2026-001 or Student Name") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("login_student_roll_input")
                                        )

                                        OutlinedTextField(
                                            value = studentPinInput,
                                            onValueChange = {
                                                studentPinInput = it
                                                loginErrorMessage = null
                                            },
                                            label = { Text("Registered Contact No. or PIN (Optional)") },
                                            leadingIcon = {
                                                Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = Color(selectedLoginRole.badgeColorHex))
                                            },
                                            placeholder = { Text("e.g. 0300-1234567 or 1234") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("login_student_pin_input")
                                        )
                                    }
                                    UserRole.PARENT -> {
                                        OutlinedTextField(
                                            value = parentPhoneInput,
                                            onValueChange = {
                                                parentPhoneInput = it
                                                loginErrorMessage = null
                                            },
                                            label = { Text("Registered WhatsApp / Phone or Child Roll # *") },
                                            leadingIcon = {
                                                Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = Color(selectedLoginRole.badgeColorHex))
                                            },
                                            placeholder = { Text("e.g. 03001234567 or 2026-001") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("login_parent_phone_input")
                                        )

                                        OutlinedTextField(
                                            value = parentPinInput,
                                            onValueChange = {
                                                parentPinInput = it
                                                loginErrorMessage = null
                                            },
                                            label = { Text("Access PIN or Password (Optional)") },
                                            leadingIcon = {
                                                Icon(Icons.Default.Lock, contentDescription = null, tint = Color(selectedLoginRole.badgeColorHex))
                                            },
                                            placeholder = { Text("Optional PIN / Pass") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("login_parent_pin_input")
                                        )
                                    }
                                    else -> {
                                        // Principal & Staff roles (Email + Password)
                                        OutlinedTextField(
                                            value = loginEmail,
                                            onValueChange = {
                                                loginEmail = it
                                                loginErrorMessage = null
                                            },
                                            label = {
                                                Text(if (selectedLoginRole == UserRole.PRINCIPAL) "Principal Email Address" else "Staff Email Address")
                                            },
                                            leadingIcon = {
                                                Icon(Icons.Default.Email, contentDescription = null, tint = Color(selectedLoginRole.badgeColorHex))
                                            },
                                            placeholder = { Text("name@domain.com") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Email,
                                                imeAction = ImeAction.Next
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("login_email_input")
                                        )

                                        OutlinedTextField(
                                            value = loginPassword,
                                            onValueChange = {
                                                loginPassword = it
                                                loginErrorMessage = null
                                            },
                                            label = { Text("Password") },
                                            leadingIcon = {
                                                Icon(Icons.Default.Lock, contentDescription = null, tint = Color(selectedLoginRole.badgeColorHex))
                                            },
                                            trailingIcon = {
                                                IconButton(onClick = { loginPasswordVisible = !loginPasswordVisible }) {
                                                    Icon(
                                                        imageVector = if (loginPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                        contentDescription = "Toggle password visibility"
                                                    )
                                                }
                                            },
                                            visualTransformation = if (loginPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Password,
                                                imeAction = ImeAction.Done
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("login_password_input")
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = loginErrorMessage != null) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFFFEE2E2),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = loginErrorMessage ?: "",
                                            color = UnpaidRed,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        when (selectedLoginRole) {
                                            UserRole.STUDENT -> {
                                                if (studentRollInput.isBlank()) {
                                                    loginErrorMessage = "Please enter your Student Roll Number or Name."
                                                    return@Button
                                                }
                                                coroutineScope.launch {
                                                    val res = viewModel.loginAsStudent(studentRollInput, studentPinInput)
                                                    res.onFailure { loginErrorMessage = it.message }
                                                }
                                            }
                                            UserRole.PARENT -> {
                                                if (parentPhoneInput.isBlank()) {
                                                    loginErrorMessage = "Please enter your registered WhatsApp / Phone or Student Roll #."
                                                    return@Button
                                                }
                                                coroutineScope.launch {
                                                    val res = viewModel.loginAsParent(parentPhoneInput, parentPinInput)
                                                    res.onFailure { loginErrorMessage = it.message }
                                                }
                                            }
                                            UserRole.ADMIN, UserRole.VICE_ADMIN, UserRole.TEACHER -> {
                                                if (loginEmail.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(loginEmail.trim()).matches()) {
                                                    loginErrorMessage = "Please enter a valid, active staff email address."
                                                    return@Button
                                                }
                                                coroutineScope.launch {
                                                    val res = viewModel.loginStaff(loginEmail, loginPassword, selectedLoginRole)
                                                    res.onFailure { loginErrorMessage = it.message }
                                                }
                                            }
                                            UserRole.PRINCIPAL -> {
                                                if (loginEmail.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(loginEmail.trim()).matches()) {
                                                    loginErrorMessage = "Please enter a valid Principal email address."
                                                    return@Button
                                                }
                                                coroutineScope.launch {
                                                    val res = viewModel.login(loginEmail, loginPassword, UserRole.PRINCIPAL)
                                                    res.onFailure { loginErrorMessage = it.message }
                                                }
                                            }
                                        }
                                    },
                                    enabled = !isAuthLoading,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("login_submit_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(selectedLoginRole.badgeColorHex),
                                        contentColor = Color.White
                                    )
                                ) {
                                    if (isAuthLoading) {
                                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Signing into Academy...")
                                    } else {
                                        Icon(Icons.Default.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = when (selectedLoginRole) {
                                                UserRole.STUDENT -> "Access Student Fee Portal"
                                                UserRole.PARENT -> "Access Parent Portal"
                                                UserRole.PRINCIPAL -> "Sign into Principal Portal"
                                                else -> "Sign into Staff Portal"
                                            },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(onClick = { selectedTab = 2 }) {
                                        Text("Forgot Password?", fontSize = 12.sp, color = Color(0xFF2563EB))
                                    }
                                    TextButton(onClick = { selectedTab = 1 }) {
                                        Text("Register (Parent / Student)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2563EB))
                                    }
                                }

                                HorizontalDivider(color = Color(0xFFE2E8F0))

                                // Google Sign-In Button (All Account Types)
                                Button(
                                    onClick = {
                                        googleSelectedRole = selectedLoginRole
                                        showGoogleRoleDialog = true
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("google_sign_in_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF0F172A),
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFF60A5FA))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Sign into Academy with Google", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                }
                            }
                        }

                        // 2. REGISTER (PARENT / STUDENT DIRECT; STAFF VIA PRINCIPAL ONLY)
                        if (selectedTab == 1) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                // Informational note regarding Staff vs Parent/Student permissions
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF2563EB).copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, Color(0xFF2563EB).copy(alpha = 0.2f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(16.dp))
                                        Column {
                                            Text(
                                                text = "Direct Registration: Parents & Students",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color(0xFF2563EB)
                                            )
                                            Text(
                                                text = "Parents and Students can register freely. Administrative and teaching staff accounts (Admin, Vice Admin, Teacher) must be authorized by the Principal.",
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = "Select Account Type",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                // Only Parent and Student are selectable for public self-registration
                                val selfRegRoles = listOf(UserRole.PARENT, UserRole.STUDENT)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    selfRegRoles.forEach { role ->
                                        val isSelected = regRole == role
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSelected) Color(role.badgeColorHex).copy(alpha = 0.15f) else Color(0xFFF1F5F9),
                                            border = BorderStroke(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) Color(role.badgeColorHex) else Color(0xFFCBD5E1)
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { regRole = role }
                                                .testTag("role_chip_${role.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = role.icon,
                                                    contentDescription = null,
                                                    tint = if (isSelected) Color(role.badgeColorHex) else Color(0xFF64748B),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = role.title,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                                                    ),
                                                    color = if (isSelected) Color(role.badgeColorHex) else Color(0xFF334155)
                                                )
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Default.CheckCircle,
                                                        contentDescription = null,
                                                        tint = Color(role.badgeColorHex),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = regName,
                                    onValueChange = {
                                        regName = it
                                        regErrorMessage = null
                                    },
                                    label = { Text("Full Name *") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Person, contentDescription = null, tint = Color(regRole.badgeColorHex))
                                    },
                                    placeholder = { Text("e.g. Parent / Student Name") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("register_name_input")
                                )

                                OutlinedTextField(
                                    value = regEmail,
                                    onValueChange = {
                                        regEmail = it
                                        regErrorMessage = null
                                    },
                                    label = { Text("Valid Google / Email Address *") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Email, contentDescription = null, tint = Color(regRole.badgeColorHex))
                                    },
                                    placeholder = { Text("user@gmail.com") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("register_email_input")
                                )

                                OutlinedTextField(
                                    value = regPassword,
                                    onValueChange = {
                                        regPassword = it
                                        regErrorMessage = null
                                    },
                                    label = { Text("Password (min. 6 characters) *") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Lock, contentDescription = null, tint = Color(regRole.badgeColorHex))
                                    },
                                    trailingIcon = {
                                        IconButton(onClick = { regPasswordVisible = !regPasswordVisible }) {
                                            Icon(
                                                imageVector = if (regPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                contentDescription = "Toggle password visibility"
                                            )
                                        }
                                    },
                                    visualTransformation = if (regPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("register_password_input")
                                )

                                AnimatedVisibility(visible = regErrorMessage != null) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFFFEE2E2),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = regErrorMessage ?: "",
                                            color = UnpaidRed,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        if (regName.isBlank()) {
                                            regErrorMessage = "Please enter full name."
                                            return@Button
                                        }
                                        if (regEmail.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(regEmail.trim()).matches()) {
                                            regErrorMessage = "Please enter a valid, active email address."
                                            return@Button
                                        }
                                        if (regPassword.length < 6) {
                                            regErrorMessage = "Password must be at least 6 characters."
                                            return@Button
                                        }

                                        coroutineScope.launch {
                                            val res = viewModel.register(regName, regEmail, regPassword, regRole)
                                            res.onFailure { regErrorMessage = it.message }
                                        }
                                    },
                                    enabled = !isAuthLoading,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("register_submit_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(regRole.badgeColorHex),
                                        contentColor = Color.White
                                    )
                                ) {
                                    if (isAuthLoading) {
                                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Registering in Academy...")
                                    } else {
                                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Register for Academy", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    }
                                }

                                HorizontalDivider(color = Color(0xFFE2E8F0))

                                // Quick Google Registration
                                OutlinedButton(
                                    onClick = {
                                        googleSelectedRole = regRole
                                        showGoogleRoleDialog = true
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("google_register_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                                ) {
                                    Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFF2563EB))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Sign Up with Google Account", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }

                        // 3. RESET PASSWORD FORM
                        if (selectedTab == 2) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Text(
                                    text = "Enter your registered email address. A secure password reset link will be sent to your active inbox.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                OutlinedTextField(
                                    value = resetEmail,
                                    onValueChange = {
                                        resetEmail = it
                                        resetMessage = null
                                    },
                                    label = { Text("Registered Email Address") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Email, contentDescription = null, tint = Color(0xFF2563EB))
                                    },
                                    placeholder = { Text("user@domain.com") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("reset_email_input")
                                )

                                AnimatedVisibility(visible = resetMessage != null) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (resetIsError) Color(0xFFFEE2E2) else Color(0xFFDCFCE7),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = resetMessage ?: "",
                                            color = if (resetIsError) UnpaidRed else Color(0xFF15803D),
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        if (resetEmail.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(resetEmail.trim()).matches()) {
                                            resetMessage = "Please enter a valid registered email address."
                                            resetIsError = true
                                            return@Button
                                        }
                                        coroutineScope.launch {
                                            val res = viewModel.resetPassword(resetEmail)
                                            if (res.isSuccess) {
                                                resetMessage = res.getOrNull() ?: "Password reset email sent."
                                                resetIsError = false
                                            } else {
                                                resetMessage = res.exceptionOrNull()?.message ?: "Failed to send reset link."
                                                resetIsError = true
                                            }
                                        }
                                    },
                                    enabled = !isAuthLoading,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("reset_submit_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF2563EB),
                                        contentColor = Color.White
                                    )
                                ) {
                                    if (isAuthLoading) {
                                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Default.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Send Reset Link", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Footer info
            Text(
                text = "Learner's Academy Chack Ayia • Official Secure Fee Portal",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
            )
        }
    }

    // Google Sign-In Role Confirmation Dialog
    if (showGoogleRoleDialog) {
        AlertDialog(
            onDismissRequest = {
                showGoogleRoleDialog = false
                googleDialogError = null
            },
            shape = RoundedCornerShape(20.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = Color(0xFF2563EB))
                    Text("Google Account Sign-In", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Sign in using your Google Account for any account role. Authorized staff and Principal credentials are automatically recognized.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "Select Account Role to Activate:",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Role Selection Grid (All 6 Roles)
                    val allRoles = UserRole.values().toList()
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        allRoles.chunked(3).forEach { rowRoles ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowRoles.forEach { role ->
                                    val isSelected = googleSelectedRole == role
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) Color(role.badgeColorHex).copy(alpha = 0.15f) else Color(0xFFF1F5F9),
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) Color(role.badgeColorHex) else Color(0xFFCBD5E1)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                googleSelectedRole = role
                                                googleDialogError = null
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = role.icon,
                                                contentDescription = null,
                                                tint = if (isSelected) Color(role.badgeColorHex) else Color(0xFF64748B),
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = role.title,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                    fontSize = 11.sp
                                                ),
                                                color = if (isSelected) Color(role.badgeColorHex) else Color(0xFF334155),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = googleEmailInput,
                        onValueChange = {
                            googleEmailInput = it
                            googleDialogError = null
                        },
                        label = { Text("Google Account Email") },
                        placeholder = { Text("user@gmail.com") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = Color(0xFF2563EB)) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth().testTag("google_dialog_email_input")
                    )

                    OutlinedTextField(
                        value = googleNameInput,
                        onValueChange = {
                            googleNameInput = it
                            googleDialogError = null
                        },
                        label = { Text("Full Name (Optional)") },
                        placeholder = { Text("e.g. Rana Umair") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF2563EB)) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("google_dialog_name_input")
                    )

                    AnimatedVisibility(visible = googleDialogError != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFEE2E2),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = googleDialogError ?: "",
                                color = UnpaidRed,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (googleEmailInput.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(googleEmailInput.trim()).matches()) {
                                googleDialogError = "Please enter a valid Google Account email (e.g., name@gmail.com)."
                                return@Button
                            }
                            coroutineScope.launch {
                                val res = viewModel.signInWithGoogleDirect(
                                    email = googleEmailInput.trim(),
                                    displayName = googleNameInput.trim(),
                                    targetRole = googleSelectedRole
                                )
                                if (res.isSuccess) {
                                    showGoogleRoleDialog = false
                                } else {
                                    googleDialogError = res.exceptionOrNull()?.message ?: "Google activation failed."
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("google_direct_connect_button")
                    ) {
                        Text("Sign into Academy", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        val activity = context as? Activity
                        if (activity != null) {
                            coroutineScope.launch {
                                val res = viewModel.signInWithGoogle(activity, googleSelectedRole)
                                if (res.isSuccess) {
                                    showGoogleRoleDialog = false
                                } else {
                                    googleDialogError = res.exceptionOrNull()?.message ?: "One-tap sign-in failed. Use 'Sign into Academy' above."
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("google_onetap_button")
                ) {
                    Text("One-Tap Play Auth", fontSize = 11.sp)
                }
            }
        )
    }

    if (showYearDialog) {
        SelectOrAddYearDialog(
            currentYear = selectedYear,
            availableYears = availableYears,
            onDismiss = { showYearDialog = false },
            onYearSelected = { yr ->
                viewModel.setSelectedYear(yr)
                showYearDialog = false
            },
            onAddNewCustomYear = { customYr ->
                viewModel.addCustomSessionYear(customYr)
                showYearDialog = false
            }
        )
    }
}
