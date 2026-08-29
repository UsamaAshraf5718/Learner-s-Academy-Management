package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Discount
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Warning
import com.example.data.model.AcademyClasses
import com.example.data.model.Student
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer
import com.example.util.ValidationUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditStudentDialog(
    student: Student?,
    availableClasses: List<String>,
    onDismiss: () -> Unit,
    onSave: (Student) -> Unit
) {
    val isEditing = student != null

    var name by remember { mutableStateOf(student?.name ?: "") }
    var rollNumber by remember {
        mutableStateOf(student?.rollNumber ?: "TLA-${(100..999).random()}")
    }
    var gradeClass by remember {
        mutableStateOf(student?.gradeClass ?: "Pre 9th (Sci-Computer)")
    }
    var contactNumber by remember { mutableStateOf(student?.contactNumber ?: "") }
    var whatsappNumber by remember { mutableStateOf(student?.whatsappNumber ?: "") }
    var address by remember { mutableStateOf(student?.address ?: "") }
    var guardianName by remember { mutableStateOf(student?.guardianName ?: "") }

    // Fee and Discount state
    var baseFeeStr by remember {
        val initialBase = when {
            student != null && student.baseFee > 0 -> student.baseFee
            student != null && student.monthlyFee > 0 -> student.monthlyFee + student.discountAmount
            else -> 2500.0
        }
        mutableStateOf(String.format(Locale.getDefault(), "%.0f", initialBase))
    }

    var hasDiscount by remember {
        mutableStateOf((student?.discountAmount ?: 0.0) > 0.0)
    }
    var discountStr by remember {
        mutableStateOf(
            if ((student?.discountAmount ?: 0.0) > 0.0)
                String.format(Locale.getDefault(), "%.0f", student!!.discountAmount)
            else "500"
        )
    }
    var discountReason by remember {
        mutableStateOf(student?.discountReason?.ifBlank { "Sibling Concession" } ?: "Sibling Concession")
    }

    var admissionDate by remember {
        mutableStateOf(
            student?.admissionDate?.ifBlank {
                SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
            } ?: SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
        )
    }
    var notes by remember { mutableStateOf(student?.notes ?: "") }

    // Validation State
    var nameError by remember { mutableStateOf<String?>(null) }
    var rollError by remember { mutableStateOf<String?>(null) }
    var guardianError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var whatsappError by remember { mutableStateOf<String?>(null) }
    var baseFeeError by remember { mutableStateOf<String?>(null) }
    var discountError by remember { mutableStateOf<String?>(null) }
    var formValidationSummary by remember { mutableStateOf<String?>(null) }

    var classDropdownExpanded by remember { mutableStateOf(false) }

    // Nested categories expansion state
    var matricExpanded by remember {
        mutableStateOf(
            AcademyClasses.MATRIC_CLASSES.contains(gradeClass) ||
            gradeClass.contains("Pre 9", ignoreCase = true) ||
            gradeClass.contains("Class 9", ignoreCase = true) ||
            gradeClass.contains("Class 10", ignoreCase = true) ||
            gradeClass.equals("Matric", ignoreCase = true)
        )
    }
    var interExpanded by remember {
        mutableStateOf(
            AcademyClasses.INTER_CLASSES.contains(gradeClass) ||
            gradeClass.contains("FSC") ||
            gradeClass.contains("ICS") ||
            gradeClass.contains("FA") ||
            gradeClass.equals("Inter", ignoreCase = true)
        )
    }
    var juniorExpanded by remember {
        mutableStateOf(
            AcademyClasses.JUNIOR_CLASSES.contains(gradeClass)
        )
    }

    val baseFeeVal = baseFeeStr.toDoubleOrNull() ?: 2500.0
    val discountVal = if (hasDiscount) (discountStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0) else 0.0
    val finalMonthlyFee = (baseFeeVal - discountVal).coerceAtLeast(0.0)

    val discountReasonsList = listOf(
        "Sibling Concession",
        "Merit Scholarship",
        "Teacher / Staff Ward",
        "Orphan / Need-based",
        "Hafiz-e-Quran",
        "Special Waiver"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isEditing) Icons.Default.Person else Icons.Default.School,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = if (isEditing) "Edit Student Profile" else "Enroll New Student",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "The Learner Academy Chack Ayia",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Validation Error Summary Banner
                AnimatedVisibility(
                    visible = formValidationSummary != null,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Error",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = formValidationSummary ?: "",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                // Section 1: Basic Info
                Text(
                    text = "BASIC INFORMATION",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        fontSize = 11.sp
                    ),
                    color = MaterialTheme.colorScheme.primary
                )

                // Student Name
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (nameError != null) {
                            nameError = ValidationUtils.validateStudentName(it).errorMessage
                        }
                        if (formValidationSummary != null) formValidationSummary = null
                    },
                    label = { Text("Student Full Name *") },
                    leadingIcon = {
                        Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    shape = RoundedCornerShape(12.dp),
                    isError = nameError != null,
                    supportingText = nameError?.let { msg ->
                        { Text(msg, color = MaterialTheme.colorScheme.error) }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_name_input")
                )

                // Roll Number & Class Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = rollNumber,
                        onValueChange = {
                            rollNumber = it
                            if (rollError != null) {
                                rollError = ValidationUtils.validateRollNumber(it).errorMessage
                            }
                            if (formValidationSummary != null) formValidationSummary = null
                        },
                        label = { Text("Roll No *") },
                        leadingIcon = {
                            Icon(Icons.Default.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        shape = RoundedCornerShape(12.dp),
                        isError = rollError != null,
                        supportingText = rollError?.let { msg ->
                            { Text(msg, color = MaterialTheme.colorScheme.error) }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("student_roll_input")
                    )

                    // Nested Class Dropdown
                    ExposedDropdownMenuBox(
                        expanded = classDropdownExpanded,
                        onExpandedChange = { classDropdownExpanded = !classDropdownExpanded },
                        modifier = Modifier.weight(1.3f)
                    ) {
                        OutlinedTextField(
                            value = gradeClass,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Class / Stream *") },
                            shape = RoundedCornerShape(12.dp),
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classDropdownExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = classDropdownExpanded,
                            onDismissRequest = { classDropdownExpanded = false },
                            modifier = Modifier
                                .heightIn(max = 380.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            // Category 1: MATRIC (Includes Pre 9th, Class 9, Class 10)
                            Surface(
                                color = if (matricExpanded) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { matricExpanded = !matricExpanded }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (matricExpanded) Icons.Default.FolderOpen else Icons.Default.Folder,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Matric & Pre-9th",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Surface(
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                            shape = CircleShape
                                        ) {
                                            Text(
                                                text = "${AcademyClasses.MATRIC_CLASSES.size} Streams",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = if (matricExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = matricExpanded,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column {
                                    AcademyClasses.MATRIC_CLASSES.forEach { cls ->
                                        val isSelected = gradeClass == cls
                                        val isPre9th = cls.contains("Pre 9", ignoreCase = true)
                                        DropdownMenuItem(
                                            text = {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(if (isPre9th) 7.dp else 6.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (isSelected) MaterialTheme.colorScheme.primary
                                                                else if (isPre9th) Color(0xFF2563EB)
                                                                else Color.Gray.copy(alpha = 0.4f)
                                                            )
                                                    )
                                                    Text(
                                                        text = cls,
                                                        fontWeight = if (isSelected || isPre9th) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                        fontSize = 13.sp
                                                    )
                                                    if (isPre9th) {
                                                        Surface(
                                                            color = Color(0xFFEFF6FF),
                                                            shape = RoundedCornerShape(4.dp)
                                                        ) {
                                                            Text(
                                                                text = "POPULAR",
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                color = Color(0xFF2563EB),
                                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            },
                                            trailingIcon = if (isSelected) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Selected",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else null,
                                            onClick = {
                                                gradeClass = cls
                                                classDropdownExpanded = false
                                            },
                                            modifier = Modifier.padding(start = 12.dp)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                            // Category 2: INTER (Nested Dropdown)
                            Surface(
                                color = if (interExpanded) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { interExpanded = !interExpanded }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (interExpanded) Icons.Default.FolderOpen else Icons.Default.Folder,
                                            contentDescription = null,
                                            tint = Color(0xFF0D9488),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Inter",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFF0D9488)
                                        )
                                        Surface(
                                            color = Color(0xFF0D9488).copy(alpha = 0.15f),
                                            shape = CircleShape
                                        ) {
                                            Text(
                                                text = "${AcademyClasses.INTER_CLASSES.size} Streams",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFF0D9488),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = if (interExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        tint = Color(0xFF0D9488),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = interExpanded,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column {
                                    AcademyClasses.INTER_CLASSES.forEach { cls ->
                                        val isSelected = gradeClass == cls
                                        DropdownMenuItem(
                                            text = {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(6.dp)
                                                            .clip(CircleShape)
                                                            .background(if (isSelected) Color(0xFF0D9488) else Color.Gray.copy(alpha = 0.4f))
                                                    )
                                                    Text(
                                                        text = cls,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (isSelected) Color(0xFF0D9488) else MaterialTheme.colorScheme.onSurface,
                                                        fontSize = 13.sp
                                                    )
                                                }
                                            },
                                            trailingIcon = if (isSelected) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Selected",
                                                        tint = Color(0xFF0D9488),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else null,
                                            onClick = {
                                                gradeClass = cls
                                                classDropdownExpanded = false
                                            },
                                            modifier = Modifier.padding(start = 12.dp)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                            // Category 3: PRIMARY & MIDDLE
                            Surface(
                                color = if (juniorExpanded) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { juniorExpanded = !juniorExpanded }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.School,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Primary & Middle",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Surface(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f),
                                            shape = CircleShape
                                        ) {
                                            Text(
                                                text = "${AcademyClasses.JUNIOR_CLASSES.size} Classes",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = if (juniorExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = juniorExpanded,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column {
                                    AcademyClasses.JUNIOR_CLASSES.forEach { cls ->
                                        val isSelected = gradeClass == cls
                                        DropdownMenuItem(
                                            text = {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(6.dp)
                                                            .clip(CircleShape)
                                                            .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f))
                                                    )
                                                    Text(
                                                        text = cls,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                        fontSize = 13.sp
                                                    )
                                                }
                                            },
                                            trailingIcon = if (isSelected) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Selected",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else null,
                                            onClick = {
                                                gradeClass = cls
                                                classDropdownExpanded = false
                                            },
                                            modifier = Modifier.padding(start = 12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Father / Guardian Name
                OutlinedTextField(
                    value = guardianName,
                    onValueChange = {
                        guardianName = it
                        if (guardianError != null) {
                            guardianError = ValidationUtils.validateGuardianName(it, isRequired = false).errorMessage
                        }
                    },
                    label = { Text("Father / Guardian Name") },
                    leadingIcon = {
                        Icon(Icons.Default.SupervisorAccount, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    },
                    shape = RoundedCornerShape(12.dp),
                    isError = guardianError != null,
                    supportingText = guardianError?.let { msg ->
                        { Text(msg, color = MaterialTheme.colorScheme.error) }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_guardian_input")
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Section 2: Contact & Address
                Text(
                    text = "CONTACT & ADDRESS DETAILS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        fontSize = 11.sp
                    ),
                    color = MaterialTheme.colorScheme.primary
                )

                // Phone (Calling Number)
                OutlinedTextField(
                    value = contactNumber,
                    onValueChange = {
                        contactNumber = it
                        if (phoneError != null) {
                            phoneError = ValidationUtils.validatePhoneNumber(it, isRequired = true, fieldName = "Calling number").errorMessage
                        }
                        if (formValidationSummary != null) formValidationSummary = null
                    },
                    label = { Text("Calling Phone Number *") },
                    placeholder = { Text("0300 1234567") },
                    leadingIcon = {
                        Icon(Icons.Default.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    shape = RoundedCornerShape(12.dp),
                    isError = phoneError != null,
                    supportingText = phoneError?.let { msg ->
                        { Text(msg, color = MaterialTheme.colorScheme.error) }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_contact_input")
                )

                // WhatsApp Number (with Quick "Same as Phone" button)
                OutlinedTextField(
                    value = whatsappNumber,
                    onValueChange = {
                        whatsappNumber = it
                        if (whatsappError != null) {
                            whatsappError = ValidationUtils.validatePhoneNumber(it, isRequired = false, fieldName = "WhatsApp number").errorMessage
                        }
                    },
                    label = { Text("WhatsApp Number (for Fee Notices)") },
                    placeholder = { Text("0300 1234567") },
                    leadingIcon = {
                        Icon(Icons.Default.Send, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    isError = whatsappError != null,
                    supportingText = whatsappError?.let { msg ->
                        { Text(msg, color = MaterialTheme.colorScheme.error) }
                    },
                    trailingIcon = {
                        if (contactNumber.isNotBlank() && whatsappNumber != contactNumber) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        whatsappNumber = contactNumber
                                        whatsappError = null
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(12.dp))
                                    Text("Same", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_whatsapp_input")
                )

                // Home / Residential Address
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Residential Address / Village") },
                    placeholder = { Text("e.g. House #12, Street 3, Main Bazar, Chack Ayia") },
                    leadingIcon = {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_address_input")
                )

                // Admission Date
                OutlinedTextField(
                    value = admissionDate,
                    onValueChange = { admissionDate = it },
                    label = { Text("Admission Date") },
                    leadingIcon = {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Section 3: Fee & Discount Configuration
                Text(
                    text = "FEE & SPECIAL DISCOUNT CONFIGURATION",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        fontSize = 11.sp
                    ),
                    color = MaterialTheme.colorScheme.primary
                )

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (hasDiscount) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (hasDiscount) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Standard Base Fee
                        OutlinedTextField(
                            value = baseFeeStr,
                            onValueChange = {
                                baseFeeStr = it
                                if (baseFeeError != null) {
                                    baseFeeError = ValidationUtils.validateBaseFee(it).errorMessage
                                }
                                if (formValidationSummary != null) formValidationSummary = null
                            },
                            label = { Text("Base Monthly Fee (PKR) *") },
                            leadingIcon = {
                                Icon(Icons.Default.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            shape = RoundedCornerShape(12.dp),
                            isError = baseFeeError != null,
                            supportingText = baseFeeError?.let { msg ->
                                { Text(msg, color = MaterialTheme.colorScheme.error) }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("student_fee_input")
                        )

                        // Special Discount Switch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Discount,
                                    contentDescription = null,
                                    tint = if (hasDiscount) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "Special Fee Discount / Concession",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (hasDiscount) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Discount for this specific student",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Switch(
                                checked = hasDiscount,
                                onCheckedChange = {
                                    hasDiscount = it
                                    if (!it) discountError = null
                                }
                            )
                        }

                        // Expanded Discount Fields
                        AnimatedVisibility(
                            visible = hasDiscount,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = discountStr,
                                    onValueChange = {
                                        discountStr = it
                                        if (discountError != null) {
                                            discountError = ValidationUtils.validateDiscount(
                                                hasDiscount = true,
                                                discountStr = it,
                                                baseFee = baseFeeVal,
                                                reason = discountReason
                                            ).errorMessage
                                        }
                                    },
                                    label = { Text("Discount Amount (PKR / Month) *") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Discount, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    isError = discountError != null,
                                    supportingText = discountError?.let { msg ->
                                        { Text(msg, color = MaterialTheme.colorScheme.error) }
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_discount_input")
                                )

                                // Preset Discount Chips
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(
                                        "PKR 300" to "300",
                                        "PKR 500" to "500",
                                        "PKR 1000" to "1000",
                                        "50% Off" to String.format(Locale.getDefault(), "%.0f", baseFeeVal * 0.5),
                                        "Full Free" to String.format(Locale.getDefault(), "%.0f", baseFeeVal)
                                    ).forEach { (label, amt) ->
                                        FilterChip(
                                            selected = discountStr == amt,
                                            onClick = {
                                                discountStr = amt
                                                discountError = null
                                            },
                                            label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                    }
                                }

                                // Discount Reason
                                Text(
                                    text = "Concession Type / Reason:",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    discountReasonsList.forEach { reason ->
                                        val isSel = discountReason == reason
                                        FilterChip(
                                            selected = isSel,
                                            onClick = {
                                                discountReason = reason
                                                discountError = null
                                            },
                                            label = { Text(reason, fontSize = 11.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Real-Time Fee Calculation Summary Box
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (hasDiscount) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, if (hasDiscount) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = if (hasDiscount) "Net Monthly Fee (After Discount):" else "Effective Monthly Fee:",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = if (hasDiscount) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                    if (hasDiscount) {
                                        Text(
                                            text = "Base: PKR ${String.format(Locale.getDefault(), "%,.0f", baseFeeVal)} | Discount: -PKR ${String.format(Locale.getDefault(), "%,.0f", discountVal)} ($discountReason)",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = "PKR ${String.format(Locale.getDefault(), "%,.0f", finalMonthlyFee)}/mo",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }
                    }
                }

                // Remarks / Notes
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Special Notes / Remarks") },
                    leadingIcon = {
                        Icon(Icons.Default.Notes, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = false,
                    maxLines = 2,
                    placeholder = { Text("e.g. Science group, evening coaching batch, etc.") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    // Run Comprehensive Field Validations
                    val nameCheck = ValidationUtils.validateStudentName(name)
                    val rollCheck = ValidationUtils.validateRollNumber(rollNumber)
                    val phoneCheck = ValidationUtils.validatePhoneNumber(contactNumber, isRequired = true, fieldName = "Calling phone")
                    val whatsappCheck = ValidationUtils.validatePhoneNumber(whatsappNumber, isRequired = false, fieldName = "WhatsApp number")
                    val guardianCheck = ValidationUtils.validateGuardianName(guardianName, isRequired = false)
                    val baseFeeCheck = ValidationUtils.validateBaseFee(baseFeeStr)
                    val discountCheck = ValidationUtils.validateDiscount(
                        hasDiscount = hasDiscount,
                        discountStr = discountStr,
                        baseFee = baseFeeVal,
                        reason = discountReason
                    )

                    nameError = nameCheck.errorMessage
                    rollError = rollCheck.errorMessage
                    phoneError = phoneCheck.errorMessage
                    whatsappError = whatsappCheck.errorMessage
                    guardianError = guardianCheck.errorMessage
                    baseFeeError = baseFeeCheck.errorMessage
                    discountError = discountCheck.errorMessage

                    val errors = listOfNotNull(
                        nameCheck.errorMessage,
                        rollCheck.errorMessage,
                        phoneCheck.errorMessage,
                        whatsappCheck.errorMessage,
                        guardianCheck.errorMessage,
                        baseFeeCheck.errorMessage,
                        discountCheck.errorMessage
                    )

                    if (errors.isNotEmpty()) {
                        formValidationSummary = errors.first()
                        return@Button
                    }

                    formValidationSummary = null
                    val effectiveBaseFee = baseFeeVal
                    val effectiveDiscount = if (hasDiscount) discountVal else 0.0
                    val effectiveFee = (effectiveBaseFee - effectiveDiscount).coerceAtLeast(0.0)
                    val effectiveReason = if (hasDiscount) discountReason else ""

                    val savedStudent = (student ?: Student(
                        name = name.trim(),
                        rollNumber = rollNumber.trim(),
                        gradeClass = gradeClass,
                        contactNumber = contactNumber.trim(),
                        whatsappNumber = whatsappNumber.trim().ifBlank { contactNumber.trim() },
                        address = address.trim(),
                        guardianName = guardianName.trim(),
                        baseFee = effectiveBaseFee,
                        discountAmount = effectiveDiscount,
                        discountReason = effectiveReason,
                        monthlyFee = effectiveFee,
                        admissionDate = admissionDate.trim(),
                        notes = notes.trim()
                    )).copy(
                        name = name.trim(),
                        rollNumber = rollNumber.trim(),
                        gradeClass = gradeClass,
                        contactNumber = contactNumber.trim(),
                        whatsappNumber = whatsappNumber.trim().ifBlank { contactNumber.trim() },
                        address = address.trim(),
                        guardianName = guardianName.trim(),
                        baseFee = effectiveBaseFee,
                        discountAmount = effectiveDiscount,
                        discountReason = effectiveReason,
                        monthlyFee = effectiveFee,
                        admissionDate = admissionDate.trim(),
                        notes = notes.trim()
                    )
                    onSave(savedStudent)
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("save_student_button")
            ) {
                Text(if (isEditing) "Save Changes" else "Enroll Student", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}
