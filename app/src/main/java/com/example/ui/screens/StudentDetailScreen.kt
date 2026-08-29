package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Discount
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedAssistChip
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.FeeRecord
import com.example.data.model.Student
import com.example.ui.components.SelectOrAddYearDialog
import com.example.ui.theme.AvatarBlueBg
import com.example.ui.theme.AvatarBlueFg
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer
import com.example.ui.theme.UnpaidRed
import com.example.ui.theme.UnpaidRedContainer
import com.example.ui.viewmodel.AcademyViewModel
import com.example.util.EnrollmentHelper
import com.example.util.isEnrolledForMonth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDetailScreen(
    studentId: Long,
    viewModel: AcademyViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val officeInfo by viewModel.academyOfficeInfo.collectAsStateWithLifecycle()
    val allStudents by viewModel.allStudents.collectAsStateWithLifecycle()
    val student = allStudents.find { it.id == studentId }

    val selectedYear by viewModel.selectedYear.collectAsStateWithLifecycle()
    val availableYears by viewModel.availableYears.collectAsStateWithLifecycle()
    val allFeeRecords by viewModel.allFeeRecords.collectAsStateWithLifecycle()

    val canEditStudent = currentUser?.canEditStudent == true
    val canDeleteStudent = currentUser?.canDeleteStudent == true
    val canRecordFees = currentUser?.canRecordPayments == true
    val canBroadcast = currentUser?.canBroadcastReminders == true

    val feeRecords = allFeeRecords
        .filter { it.studentId == studentId && it.academicYear == selectedYear }
        .sortedBy { it.monthIndex }

    if (student == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Student not found.")
        }
        return
    }

    val enrolledMonths = (1..12).filter { EnrollmentHelper.isStudentEnrolledForMonth(student.admissionDate, selectedYear, it) }
    val enrolledRecords = feeRecords.filter { it.monthIndex in enrolledMonths }
    val nonGapRecords = enrolledRecords.filter { !it.isGap }
    val gapMonthsCount = enrolledRecords.count { it.isGap }

    val totalExpected = if (nonGapRecords.isNotEmpty()) nonGapRecords.sumOf { it.amountDue } else if (gapMonthsCount == enrolledMonths.size) 0.0 else (student.monthlyFee * (enrolledMonths.size - gapMonthsCount))
    val totalPaid = nonGapRecords.sumOf { it.amountPaid }
    val totalBalance = (totalExpected - totalPaid).coerceAtLeast(0.0)
    val paidMonthsCount = nonGapRecords.count { it.isPaid }
    val totalEnrolledMonths = enrolledMonths.size
    val activeChargeableMonths = (totalEnrolledMonths - gapMonthsCount).coerceAtLeast(0)

    var unpayConfirmRecord by remember { mutableStateOf<FeeRecord?>(null) }
    var gapPromptRecord by remember { mutableStateOf<FeeRecord?>(null) }
    var readOnlyReceiptRecord by remember { mutableStateOf<FeeRecord?>(null) }
    var customGapReason by remember { mutableStateOf("Session Absence / Leave") }
    var showCustomYearDialog by remember { mutableStateOf(false) }

    val progress by animateFloatAsState(
        targetValue = if (totalExpected > 0) (totalPaid / totalExpected).toFloat().coerceIn(0f, 1f) else 0f,
        label = "PaidProgress"
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = student.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                        Text(
                            text = "${student.rollNumber} • ${student.gradeClass}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (canEditStudent) {
                        IconButton(
                            onClick = { viewModel.openUpgradeClass(student) },
                            modifier = Modifier.testTag("upgrade_student_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Upgrade,
                                contentDescription = "Upgrade Class / Promote",
                                tint = Color(0xFF2563EB)
                            )
                        }
                        IconButton(
                            onClick = { viewModel.openEditStudent(student) },
                            modifier = Modifier.testTag("edit_student_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Student",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (canDeleteStudent) {
                        IconButton(
                            onClick = { viewModel.confirmDeleteStudent(student) },
                            modifier = Modifier.testTag("delete_student_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete Student",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            viewModel.exportStudentPdf(context, student, feeRecords)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_student_pdf_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Fee Statement", fontWeight = FontWeight.Bold)
                    }

                    if (canBroadcast) {
                        Button(
                            onClick = {
                                sendMonthlyNoticeWhatsApp(context, student, feeRecords, selectedYear)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("whatsapp_statement_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PaidGreen,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Send Notice", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = {
                                val wp = officeInfo.effectiveWhatsappNumber
                                val ph = officeInfo.effectiveOfficePhone
                                if (wp.isNotBlank()) {
                                    val uri = Uri.parse("https://api.whatsapp.com/send?phone=${Uri.encode(wp)}&text=${Uri.encode("Hello Academy Office, I am inquiring about student: ${student.name} (${student.gradeClass}, Roll: ${student.rollNumber}).")}")
                                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                } else if (ph.isNotBlank()) {
                                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$ph"))
                                    context.startActivity(intent)
                                } else {
                                    Toast.makeText(context, "Academy office contact is not configured yet.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("contact_office_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PaidGreen,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Contact Office", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Student Info Card (Sleek Surface Card with Contact, Address & Discount)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                    shadowElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(AvatarBlueBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = student.name.firstOrNull()?.uppercase() ?: "S",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 20.sp
                                        ),
                                        color = AvatarBlueFg
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = student.name,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Guardian: ${student.guardianName.ifBlank { "N/A" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Quick Call & WhatsApp Direct Actions
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val callPhone = student.contactNumber.ifBlank { student.whatsappNumber }
                                if (callPhone.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            val intent = Intent(Intent.ACTION_DIAL).apply {
                                                data = Uri.parse("tel:${callPhone.replace(" ", "")}")
                                            }
                                            context.startActivity(intent)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Call,
                                            contentDescription = "Call Parent",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                if (student.effectiveWhatsappNumber.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            sendMonthlyNoticeWhatsApp(context, student, feeRecords, selectedYear)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = "WhatsApp Monthly Notice",
                                            tint = PaidGreen
                                        )
                                    }
                                }
                            }
                        }

                        // Phone & WhatsApp & Address Section
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = "Phone: ${student.contactNumber.ifBlank { "Not provided" }}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    if (student.whatsappNumber.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Default.Send, contentDescription = null, tint = PaidGreen, modifier = Modifier.size(14.dp))
                                            Text(
                                                text = "WA: ${student.whatsappNumber}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                                                color = PaidGreen
                                            )
                                        }
                                    }
                                }

                                if (student.address.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = "Address: ${student.address}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Details Grid (Class, Monthly Fee, Admission)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Class / Stream", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(student.gradeClass, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                            }
                            Column {
                                Text("Monthly Fee", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("PKR ${String.format(Locale.getDefault(), "%,.0f", student.monthlyFee)}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                            }
                            Column {
                                Text("Admission", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(student.admissionDate.ifBlank { "N/A" }, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                            }
                        }

                        // Special Discount Badge / Banner if applicable
                        if (student.hasDiscount) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = PaidGreenContainer.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, PaidGreen.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Discount, contentDescription = null, tint = PaidGreen, modifier = Modifier.size(16.dp))
                                    Column {
                                        Text(
                                            text = "Fee Concession: -PKR ${String.format(Locale.getDefault(), "%,.0f", student.discountAmount)}/mo (${student.discountReason.ifBlank { "Special Discount" }})",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                        )
                                        if (student.baseFee > 0) {
                                            Text(
                                                text = "Standard Base Fee: PKR ${String.format(Locale.getDefault(), "%,.0f", student.baseFee)} → Effective: PKR ${String.format(Locale.getDefault(), "%,.0f", student.monthlyFee)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, color = Color(0xFF166534))
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (student.notes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Notes, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(student.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Year Selector
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Session:",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    availableYears.forEach { yr ->
                        ElevatedAssistChip(
                            onClick = { viewModel.setYear(yr) },
                            label = { Text(yr, fontWeight = if (selectedYear == yr) FontWeight.Bold else FontWeight.Normal) },
                            shape = RoundedCornerShape(16.dp),
                            colors = androidx.compose.material3.AssistChipDefaults.elevatedAssistChipColors(
                                containerColor = if (selectedYear == yr) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                            )
                        )
                    }

                    ElevatedAssistChip(
                        onClick = { showCustomYearDialog = true },
                        label = { Text("+ Custom Year", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                        leadingIcon = {
                            Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = androidx.compose.material3.AssistChipDefaults.elevatedAssistChipColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        )
                    )
                }
            }

            // Annual Balance & Progress Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                    shadowElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Annual Fee Overview ($selectedYear)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (gapMonthsCount > 0) {
                                    Text(
                                        text = "$gapMonthsCount month${if (gapMonthsCount == 1) "" else "s"} marked as Session Gap (Exempted)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = Color(0xFFB45309)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (totalBalance == 0.0) PaidGreenContainer else UnpaidRedContainer
                            ) {
                                Text(
                                    text = if (totalBalance == 0.0) "CLEARED ✓" else "DUES: PKR ${String.format(Locale.getDefault(), "%,.0f", totalBalance)}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.sp,
                                        color = if (totalBalance == 0.0) Color(0xFF15803D) else Color(0xFFDC2626)
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = PaidGreen,
                            trackColor = Color(0xFFF1F5F9)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Target: PKR ${String.format(Locale.getDefault(), "%,.0f", totalExpected)} ($activeChargeableMonths active mos)",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Paid: PKR ${String.format(Locale.getDefault(), "%,.0f", totalPaid)} ($paidMonthsCount/$activeChargeableMonths)",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, color = PaidGreen)
                            )
                        }
                    }
                }
            }

            // 12 Months Ledger Section Title
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "12 Months Ledger",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Tap circle to toggle status",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 12 Month Cards
            items(
                items = feeRecords,
                key = { it.id }
            ) { record ->
                val isEnrolled = EnrollmentHelper.isStudentEnrolledForMonth(student.admissionDate, selectedYear, record.monthIndex)
                MonthFeeCard(
                    record = record,
                    student = student,
                    defaultFee = student.monthlyFee,
                    isEnrolled = isEnrolled,
                    admissionDate = student.admissionDate,
                    canManageFees = canRecordFees,
                    canSendReminders = canBroadcast,
                    onToggle = {
                        if (record.isGap) {
                            viewModel.openEditPayment(record)
                        } else if (!record.isPaid) {
                            viewModel.openEditPayment(record)
                        } else {
                            unpayConfirmRecord = record
                        }
                    },
                    onEdit = { viewModel.openEditPayment(record) },
                    onViewReceipt = { readOnlyReceiptRecord = record },
                    onPromptGap = {
                        customGapReason = record.gapReason.ifBlank { "Session Absence / Leave" }
                        gapPromptRecord = record
                    },
                    onSendNotice = {
                        val due = if (record.amountDue > 0) record.amountDue else student.monthlyFee
                        sendSingleMonthNoticeWhatsApp(context, student, record.monthName, selectedYear, due)
                    }
                )
            }
        }

        // Read-only Receipt Details Dialog for Students / Parents
        readOnlyReceiptRecord?.let { receipt ->
            val due = if (receipt.amountDue > 0) receipt.amountDue else student.monthlyFee
            AlertDialog(
                onDismissRequest = { readOnlyReceiptRecord = null },
                shape = RoundedCornerShape(20.dp),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = if (receipt.isPaid) Icons.Default.CheckCircle else Icons.Default.Info,
                            contentDescription = null,
                            tint = if (receipt.isPaid) PaidGreen else Color(0xFF2563EB)
                        )
                        Text(
                            text = "${receipt.monthName} $selectedYear Fee Details",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (receipt.isPaid) PaidGreenContainer else UnpaidRedContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (receipt.isPaid) "Status: PAID" else "Status: PENDING DUES",
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (receipt.isPaid) Color(0xFF15803D) else Color(0xFFDC2626)
                                )
                                Text(
                                    text = "PKR ${String.format(Locale.getDefault(), "%,.0f", if (receipt.isPaid) receipt.amountPaid else due)}",
                                    fontWeight = FontWeight.Bold,
                                    color = if (receipt.isPaid) Color(0xFF15803D) else Color(0xFFDC2626)
                                )
                            }
                        }

                        if (receipt.isPaid) {
                            if (receipt.receiptNumber.isNotBlank()) {
                                Text("• Receipt Number: ${receipt.receiptNumber}", style = MaterialTheme.typography.bodyMedium)
                            }
                            if (!receipt.paymentDate.isNullOrBlank()) {
                                Text("• Date of Payment: ${receipt.paymentDate}", style = MaterialTheme.typography.bodyMedium)
                            }
                            if (receipt.paymentMethod.isNotBlank()) {
                                Text("• Method: ${receipt.paymentMethod}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }

                        if (officeInfo.effectiveOfficePhone.isNotBlank() || officeInfo.effectiveWhatsappNumber.isNotBlank()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                text = "Academy Office Contacts:",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            if (officeInfo.effectiveOfficePhone.isNotBlank()) {
                                Text("📞 Phone: ${officeInfo.effectiveOfficePhone}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (officeInfo.effectiveWhatsappNumber.isNotBlank()) {
                                Text("💬 WhatsApp: ${officeInfo.effectiveWhatsappNumber}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { readOnlyReceiptRecord = null },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text("Close")
                    }
                }
            )
        }

        // Session Gap Setup / Toggle Dialog
        gapPromptRecord?.let { recordToGap ->
            AlertDialog(
                onDismissRequest = { gapPromptRecord = null },
                shape = RoundedCornerShape(20.dp),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = if (recordToGap.isGap) Icons.Default.PlayCircle else Icons.Default.PauseCircle,
                            contentDescription = null,
                            tint = if (recordToGap.isGap) PaidGreen else Color(0xFFD97706)
                        )
                        Text(
                            text = if (recordToGap.isGap) "Resume Fee for ${recordToGap.monthName}?" else "Mark ${recordToGap.monthName} as Session Gap?",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (recordToGap.isGap) {
                            Text(
                                text = "${recordToGap.monthName} ${recordToGap.academicYear} is currently marked as a Session Gap. Removing the gap will restore regular tuition fee dues (PKR ${String.format(Locale.getDefault(), "%,.0f", student.monthlyFee)}) and include it in reports.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        } else {
                            Text(
                                text = "Marking ${recordToGap.monthName} as a Session Gap means the student was absent or on leave. The fee for this month will be exempted (PKR 0) and excluded from all financial reports, outstanding totals, and reminder notices.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            OutlinedTextField(
                                value = customGapReason,
                                onValueChange = { customGapReason = it },
                                label = { Text("Reason for Gap / Leave") },
                                placeholder = { Text("e.g. Academy Leave, Medical Break, Out of Station") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (recordToGap.isGap) {
                                viewModel.toggleMonthGap(recordToGap, false, "")
                            } else {
                                viewModel.toggleMonthGap(recordToGap, true, customGapReason.trim().ifBlank { "Session Absence / Leave" })
                            }
                            gapPromptRecord = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (recordToGap.isGap) PaidGreen else Color(0xFFD97706),
                            contentColor = Color.White
                        )
                    ) {
                        Text(if (recordToGap.isGap) "Restore Fee" else "Mark as Gap")
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = { gapPromptRecord = null }
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Unmark Paid Confirmation Dialog
        unpayConfirmRecord?.let { recordToUnpay ->
            AlertDialog(
                onDismissRequest = { unpayConfirmRecord = null },
                shape = RoundedCornerShape(20.dp),
                title = {
                    Text(
                        text = "Mark ${recordToUnpay.monthName} as Unpaid?",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                text = {
                    Text(
                        text = "Are you sure you want to reset and clear the recorded payment for ${recordToUnpay.monthName} ${recordToUnpay.academicYear}? Dues will be marked as pending.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.toggleMonthFee(recordToUnpay, student.monthlyFee)
                            unpayConfirmRecord = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = UnpaidRed,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Mark as Unpaid")
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = { unpayConfirmRecord = null }
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (showCustomYearDialog) {
            SelectOrAddYearDialog(
                currentYear = selectedYear,
                availableYears = availableYears,
                onDismiss = { showCustomYearDialog = false },
                onYearSelected = { viewModel.setYear(it) },
                onAddNewCustomYear = { viewModel.addCustomAcademicYear(it) }
            )
        }
    }
}

@Composable
fun MonthFeeCard(
    record: FeeRecord,
    student: Student,
    defaultFee: Double,
    isEnrolled: Boolean,
    admissionDate: String,
    canManageFees: Boolean,
    canSendReminders: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onViewReceipt: () -> Unit,
    onPromptGap: () -> Unit,
    onSendNotice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPaid = record.isPaid && isEnrolled && !record.isGap
    var showMenu by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = isEnrolled && !canManageFees) {
                onViewReceipt()
            }
            .testTag("month_fee_card_${record.monthIndex}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Month Index, Name, Payment Details
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Month Number Badge
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (!isEnrolled) Color(0xFFF1F5F9)
                            else if (record.isGap) Color(0xFFFEF3C7)
                            else if (isPaid) PaidGreenContainer
                            else UnpaidRedContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${record.monthIndex}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (!isEnrolled) Color(0xFF64748B) else if (record.isGap) Color(0xFFB45309) else if (isPaid) Color(0xFF15803D) else Color(0xFFDC2626)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = record.monthName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        if (!isEnrolled) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color(0xFFF1F5F9))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "NOT ENROLLED",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    ),
                                    color = Color(0xFF64748B)
                                )
                            }
                        } else if (record.isGap) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color(0xFFFEF3C7))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "GAP (EXEMPT) ⏸",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 9.sp
                                    ),
                                    color = Color(0xFFB45309)
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (isPaid) PaidGreenContainer else UnpaidRedContainer)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (isPaid) "PAID ✓" else "UNPAID",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 9.sp
                                    ),
                                    color = if (isPaid) Color(0xFF15803D) else Color(0xFFDC2626)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    if (!isEnrolled) {
                        Text(
                            text = "Admitted: ${admissionDate.ifBlank { "N/A" }} • Pre-Admission (No dues)",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = Color(0xFF94A3B8)
                        )
                    } else if (record.isGap) {
                        Text(
                            text = "Session Gap: ${record.gapReason.ifBlank { "Absent / Leave" }} • No dues",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
                            color = Color(0xFFB45309)
                        )
                    } else if (isPaid) {
                        Text(
                            text = "Paid PKR ${String.format(Locale.getDefault(), "%,.0f", record.amountPaid)} • ${record.paymentDate ?: "Cleared"}",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (record.receiptNumber.isNotBlank()) {
                            Text(
                                text = "Ref: ${record.receiptNumber} (${record.paymentMethod})",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else {
                        val due = if (record.amountDue > 0) record.amountDue else defaultFee
                        Text(
                            text = "Due: PKR ${String.format(Locale.getDefault(), "%,.0f", due)} • Pending",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
                            color = UnpaidRed
                        )
                    }
                }
            }

            // Right: Actions
            if (isEnrolled) {
                if (canManageFees) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (!isPaid && !record.isGap && student.effectiveWhatsappNumber.isNotBlank() && canSendReminders) {
                            IconButton(
                                onClick = onSendNotice,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Send WhatsApp Notice for ${record.monthName}",
                                    tint = PaidGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onToggle,
                            modifier = Modifier.testTag("toggle_month_${record.monthIndex}")
                        ) {
                            Icon(
                                imageVector = if (record.isGap) Icons.Default.PauseCircle else if (isPaid) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                contentDescription = "Toggle Paid",
                                tint = if (record.isGap) Color(0xFFD97706) else if (isPaid) PaidGreen else Color(0xFF94A3B8),
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Box {
                            IconButton(
                                onClick = { showMenu = true },
                                modifier = Modifier.size(28.dp).testTag("more_month_${record.monthIndex}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "More actions",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Edit Payment Details") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        showMenu = false
                                        onEdit()
                                    }
                                )

                                DropdownMenuItem(
                                    text = { Text(if (record.isGap) "Remove Session Gap" else "Mark as Session Gap (Absent)") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (record.isGap) Icons.Default.PlayCircle else Icons.Default.PauseCircle,
                                            contentDescription = null,
                                            tint = if (record.isGap) PaidGreen else Color(0xFFD97706),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        onPromptGap()
                                    }
                                )
                            }
                        }
                    }
                } else {
                    // Read-only indicator for students / parents
                    IconButton(
                        onClick = onViewReceipt,
                        modifier = Modifier.size(32.dp).testTag("view_receipt_${record.monthIndex}")
                    ) {
                        Icon(
                            imageVector = if (record.isGap) Icons.Default.PauseCircle else if (isPaid) Icons.Default.CheckCircle else Icons.Default.Info,
                            contentDescription = "View Details",
                            tint = if (record.isGap) Color(0xFFD97706) else if (isPaid) PaidGreen else Color(0xFF94A3B8),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Text(
                        text = "Pre-Admission",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.sp
                        ),
                        color = Color(0xFF94A3B8),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

private fun sendMonthlyNoticeWhatsApp(
    context: Context,
    student: Student,
    records: List<FeeRecord>,
    year: String
) {
    try {
        val targetPhone = student.effectiveWhatsappNumber
        val cleanNumber = targetPhone.replace("+", "").replace(" ", "").replace("-", "")

        val enrolledMonths = (1..12).filter { EnrollmentHelper.isStudentEnrolledForMonth(student.admissionDate, year, it) }
        val nonGapRecords = records.filter { it.monthIndex in enrolledMonths && !it.isGap }
        val firstUnpaid = nonGapRecords.firstOrNull { !it.isPaid }

        val monthName = if (firstUnpaid != null) {
            EnrollmentHelper.getMonthName(firstUnpaid.monthIndex)
        } else {
            SimpleDateFormat("MMMM", Locale.getDefault()).format(Date())
        }

        val monthlyFeeFormatted = String.format(Locale.getDefault(), "%,.0f", firstUnpaid?.amountDue ?: student.monthlyFee)

        val message = """
            📋 *THE LEARNER ACADEMY CHACK AYIA*
            *Monthly Fee Notice - $monthName $year*
            
            Respected Parent / Guardian of *${student.name}*,
            • *Roll No:* ${student.rollNumber}
            • *Class:* ${student.gradeClass}
            • *Monthly Tuition Fee:* PKR $monthlyFeeFormatted
            
            Kindly deposit the monthly fee for *$monthName* at the academy accounts desk.
            
            _Administration, The Learner Academy Chack Ayia_
        """.trimIndent()

        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("https://api.whatsapp.com/send?phone=$cleanNumber&text=${Uri.encode(message)}")
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Could not open WhatsApp", Toast.LENGTH_SHORT).show()
    }
}

private fun sendSingleMonthNoticeWhatsApp(
    context: Context,
    student: Student,
    monthName: String,
    year: String,
    monthlyDue: Double
) {
    try {
        val targetPhone = student.effectiveWhatsappNumber
        val cleanNumber = targetPhone.replace("+", "").replace(" ", "").replace("-", "")
        val dueFormatted = String.format(Locale.getDefault(), "%,.0f", if (monthlyDue > 0) monthlyDue else student.monthlyFee)

        val message = """
            📋 *THE LEARNER ACADEMY CHACK AYIA*
            *Monthly Fee Notice - $monthName $year*
            
            Respected Parent / Guardian of *${student.name}*,
            • *Roll No:* ${student.rollNumber}
            • *Class:* ${student.gradeClass}
            • *Monthly Fee:* PKR $dueFormatted
            
            Kindly submit the tuition fee for *$monthName $year* at the academy accounts desk.
            
            _Administration, The Learner Academy Chack Ayia_
        """.trimIndent()

        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("https://api.whatsapp.com/send?phone=$cleanNumber&text=${Uri.encode(message)}")
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Could not open WhatsApp", Toast.LENGTH_SHORT).show()
    }
}

