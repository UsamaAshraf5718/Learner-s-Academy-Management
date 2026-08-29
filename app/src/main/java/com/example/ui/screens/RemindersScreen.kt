package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.NotificationSettings
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer
import com.example.ui.theme.UnpaidRed
import com.example.ui.theme.UnpaidRedContainer
import com.example.ui.viewmodel.AcademyViewModel
import com.example.ui.viewmodel.PreviousMonthDefaulter
import com.example.util.EnrollmentHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    viewModel: AcademyViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings by viewModel.notificationSettings.collectAsStateWithLifecycle()
    val defaulters by viewModel.previousMonthDefaulters.collectAsStateWithLifecycle()
    val selectedYear by viewModel.selectedYear.collectAsStateWithLifecycle()

    val (prevMonthIndex, prevYear, prevMonthName) = EnrollmentHelper.getPreviousMonthInfo(selectedYear)

    var isEnabled by remember(settings) { mutableStateOf(settings.isEnabled) }
    var dueDayOfMonth by remember(settings) { mutableIntStateOf(settings.dueDayOfMonth) }
    var leadTimeDays by remember(settings) { mutableIntStateOf(settings.leadTimeDays) }
    var customNotes by remember(settings) { mutableStateOf(settings.customNotes) }

    var dueDayDropdownExpanded by remember { mutableStateOf(false) }
    var leadDropdownExpanded by remember { mutableStateOf(false) }

    // Dialog & WhatsApp dispatch states
    var showConfirmReminderDialog by remember { mutableStateOf(false) }
    var activeWhatsAppDispatchIndex by remember { mutableStateOf<Int?>(null) }

    val dueDayOptions = listOf(5, 10, 15, 20, 25, 28)
    val leadTimeOptions = listOf(1, 2, 3, 5, 7)

    val totalDefaultersDues = defaulters.sumOf { it.amountDue }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            Toast.makeText(context, "Notification permission granted!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Notifications permission denied.", Toast.LENGTH_SHORT).show()
        }
    }

    val scrollState = rememberScrollState()

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = 32.dp)
        ) {
            // Header Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                shadowElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Text(
                        text = "FEE REMINDERS & NOTIFICATIONS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.5.sp,
                            fontSize = 11.sp
                        ),
                        color = Color(0xFF2563EB)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Previous Month Fee Reminders",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Direct WhatsApp notices strictly for parents with unpaid $prevMonthName $prevYear fees",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. MASTER TOGGLE & TRIGGER CARD (AUTOMATIC VS MANUAL)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(if (isEnabled) Color(0xFFDBEAFE) else Color(0xFFF1F5F9)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                                        contentDescription = null,
                                        tint = if (isEnabled) Color(0xFF2563EB) else Color(0xFF94A3B8),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        if (isEnabled) "Automated Mode (Active)" else "Manual Mode (Switch Off)",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        if (isEnabled) "Automatic scheduled alerts enabled" else "Manual WhatsApp notices only",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isEnabled) PaidGreen else Color(0xFF64748B)
                                    )
                                }
                            }

                            Switch(
                                checked = isEnabled,
                                onCheckedChange = {
                                    isEnabled = it
                                    val updated = settings.copy(isEnabled = it)
                                    viewModel.saveNotificationSettings(updated, context)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Color(0xFF2563EB)
                                ),
                                modifier = Modifier.testTag("reminders_master_switch")
                            )
                        }

                        // Operational Mode Banner
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isEnabled) Color(0xFFEFF6FF) else Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, if (isEnabled) Color(0xFFBFDBFE) else Color(0xFFE2E8F0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isEnabled) Icons.Default.Alarm else Icons.Default.Info,
                                    contentDescription = null,
                                    tint = if (isEnabled) Color(0xFF2563EB) else Color(0xFF64748B),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isEnabled) {
                                        "AUTOMATIC MODE ON: Scheduled background checks will automatically notify accounts about unpaid $prevMonthName fees."
                                    } else {
                                        "MANUAL MODE: Background alarm is off. Tap the button below to review and manually send WhatsApp notices to parents with unpaid $prevMonthName fees."
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = if (isEnabled) Color(0xFF1E40AF) else Color(0xFF475569)
                                )
                            }
                        }

                        HorizontalDivider(
                            color = Color(0xFFF1F5F9),
                            modifier = Modifier.padding(vertical = 14.dp)
                        )

                        // Action: Send Fee Due Reminder Now -> Opens Confirmation Dialog Box
                        Button(
                            onClick = {
                                showConfirmReminderDialog = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("trigger_due_reminder_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF2563EB),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Send Fee Due Reminder Now", fontWeight = FontWeight.Bold)
                        }

                        if (settings.lastSentTimestamp > 0) {
                            Spacer(modifier = Modifier.height(8.dp))
                            val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
                            Text(
                                text = "Last notification fired: ${sdf.format(Date(settings.lastSentTimestamp))}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = Color(0xFF64748B),
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                        }
                    }
                }

                // 2. SCHEDULE & LEAD TIME CONFIGURATION
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            "Reminder Schedule Configuration",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Monthly Due Day Selector
                            ExposedDropdownMenuBox(
                                expanded = dueDayDropdownExpanded,
                                onExpandedChange = { dueDayDropdownExpanded = it },
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedTextField(
                                    value = "${dueDayOfMonth}th of month",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Fee Due Date") },
                                    shape = RoundedCornerShape(12.dp),
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dueDayDropdownExpanded) },
                                    modifier = Modifier
                                        .menuAnchor()
                                        .fillMaxWidth()
                                        .testTag("dropdown_due_day")
                                )
                                ExposedDropdownMenu(
                                    expanded = dueDayDropdownExpanded,
                                    onDismissRequest = { dueDayDropdownExpanded = false }
                                ) {
                                    dueDayOptions.forEach { day ->
                                        DropdownMenuItem(
                                            text = { Text("${day}th of month") },
                                            onClick = {
                                                dueDayOfMonth = day
                                                dueDayDropdownExpanded = false
                                                val updated = settings.copy(dueDayOfMonth = day)
                                                viewModel.saveNotificationSettings(updated, context)
                                            }
                                        )
                                    }
                                }
                            }

                            // Lead Time Days Selector (X days before due date)
                            ExposedDropdownMenuBox(
                                expanded = leadDropdownExpanded,
                                onExpandedChange = { leadDropdownExpanded = it },
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedTextField(
                                    value = "$leadTimeDays Days Before",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Reminder Lead Time") },
                                    shape = RoundedCornerShape(12.dp),
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = leadDropdownExpanded) },
                                    modifier = Modifier
                                        .menuAnchor()
                                        .fillMaxWidth()
                                        .testTag("dropdown_lead_time")
                                )
                                ExposedDropdownMenu(
                                    expanded = leadDropdownExpanded,
                                    onDismissRequest = { leadDropdownExpanded = false }
                                ) {
                                    leadTimeOptions.forEach { days ->
                                        DropdownMenuItem(
                                            text = { Text("$days Days Before Due Date") },
                                            onClick = {
                                                leadTimeDays = days
                                                leadDropdownExpanded = false
                                                val updated = settings.copy(leadTimeDays = days)
                                                viewModel.saveNotificationSettings(updated, context)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Schedule Explanatory Banner
                        val triggerDay = (dueDayOfMonth - leadTimeDays).coerceAtLeast(1)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFEFF6FF),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Alarm, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(20.dp))
                                Text(
                                    text = "Alerts will trigger on the ${triggerDay}th of each month ($leadTimeDays days before ${dueDayOfMonth}th due date).",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = Color(0xFF1E40AF)
                                )
                            }
                        }

                        // Custom Remarks / Notice Notes
                        OutlinedTextField(
                            value = customNotes,
                            onValueChange = {
                                customNotes = it
                                val updated = settings.copy(customNotes = it)
                                viewModel.saveNotificationSettings(updated, context)
                            },
                            label = { Text("Custom Reminder Notice Template") },
                            shape = RoundedCornerShape(12.dp),
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 3. TARGET AUDIENCE: STUDENTS WITH UNPAID PREVIOUS MONTH FEES ONLY
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    "Unpaid $prevMonthName $prevYear (${defaulters.size})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Total Previous Month Due: PKR ${String.format(Locale.getDefault(), "%,.0f", totalDefaultersDues)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = UnpaidRed
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = UnpaidRedContainer
                            ) {
                                Text(
                                    text = "Previous Month Only",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color(0xFF991B1B),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Only students whose $prevMonthName fee is currently unpaid and were enrolled for that month are targeted. Students who paid before the reminder date are excluded.",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = Color(0xFF64748B)
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        if (defaulters.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = PaidGreenContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = PaidGreen)
                                    Text(
                                        "All enrolled students have cleared their $prevMonthName $prevYear fees! No reminders need to be sent.",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF065F46)
                                    )
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                defaulters.forEach { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFFF8FAFC))
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                item.student.name,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                "Class ${item.student.gradeClass} • Roll #${item.student.rollNumber}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                                color = Color(0xFF64748B)
                                            )
                                            Text(
                                                "WA: ${item.student.effectiveWhatsappNumber} • Due: PKR ${String.format(Locale.getDefault(), "%,.0f", item.amountDue)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = UnpaidRed
                                            )
                                        }

                                        // WhatsApp Direct Notice Button (Previous Month Fee Notice)
                                        IconButton(
                                            onClick = {
                                                sendStudentPreviousMonthWhatsAppNotice(
                                                    context = context,
                                                    student = item.student,
                                                    monthName = item.monthName,
                                                    academicYear = item.academicYear,
                                                    amountDue = item.amountDue,
                                                    dueDayOfMonth = dueDayOfMonth
                                                )
                                            },
                                            modifier = Modifier.testTag("whatsapp_notice_${item.student.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Share,
                                                contentDescription = "Send WhatsApp Previous Month Notice",
                                                tint = Color(0xFF15803D),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // --- 1. CONFIRMATION DIALOG BOX FOR SENDING REMINDERS ---
    if (showConfirmReminderDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmReminderDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFDBEAFE)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = Color(0xFF2563EB),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            "Confirm Fee Due Reminder",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            "Target: $prevMonthName $prevYear (Previous Month Only)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFF2563EB)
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
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFEFF6FF),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = null,
                                tint = Color(0xFF2563EB),
                                modifier = Modifier.size(18.dp).padding(top = 2.dp)
                            )
                            Text(
                                text = "Do you want to send the Fee Due Reminder notification to parents on WhatsApp for students whose $prevMonthName $prevYear fee is NOT paid yet?",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF1E40AF)
                            )
                        }
                    }

                    if (defaulters.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PaidGreenContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = PaidGreen)
                                Text(
                                    "All enrolled students have already paid their $prevMonthName fees! No reminders need to be sent.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF065F46)
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Target Parents (${defaulters.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                "Total: PKR ${String.format(Locale.getDefault(), "%,.0f", totalDefaultersDues)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = UnpaidRed
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            defaulters.forEachIndexed { idx, item ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "${idx + 1}. ${item.student.name}",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                "Class ${item.student.gradeClass} • Roll #${item.student.rollNumber}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                                color = Color(0xFF64748B)
                                            )
                                            Text(
                                                "WA: ${item.student.effectiveWhatsappNumber} • Due: PKR ${String.format(Locale.getDefault(), "%,.0f", item.amountDue)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color(0xFF0F766E)
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                sendStudentPreviousMonthWhatsAppNotice(
                                                    context = context,
                                                    student = item.student,
                                                    monthName = item.monthName,
                                                    academicYear = item.academicYear,
                                                    amountDue = item.amountDue,
                                                    dueDayOfMonth = dueDayOfMonth
                                                )
                                            }
                                        ) {
                                            Icon(
                                                Icons.Default.Share,
                                                contentDescription = "Send WhatsApp Notice",
                                                tint = Color(0xFF15803D),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (defaulters.isNotEmpty()) {
                    Button(
                        onClick = {
                            showConfirmReminderDialog = false
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            viewModel.triggerInstantDueReminder(context)
                            // Start guided WhatsApp dispatch sequence at index 0
                            activeWhatsAppDispatchIndex = 0
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF15803D),
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("confirm_send_reminders_button")
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Send Reminders (${defaulters.size})")
                    }
                }
            },
            dismissButton = {
                FilledTonalButton(
                    onClick = { showConfirmReminderDialog = false },
                    modifier = Modifier.testTag("cancel_reminder_dialog_button")
                ) {
                    Text(if (defaulters.isEmpty()) "Close" else "Cancel")
                }
            }
        )
    }

    // --- 2. GUIDED WHATSAPP DISPATCH ASSISTANT (SEQUENTIAL SENDER) ---
    val currentIndex = activeWhatsAppDispatchIndex
    if (currentIndex != null && currentIndex in defaulters.indices) {
        val currentDefaulter = defaulters[currentIndex]
        AlertDialog(
            onDismissRequest = { activeWhatsAppDispatchIndex = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = Color(0xFF15803D))
                    Text("WhatsApp Reminder (${currentIndex + 1} of ${defaulters.size})")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Send reminder to Parent / Guardian of ${currentDefaulter.student.name}:",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF1F5F9),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("• Student: ${currentDefaulter.student.name} (${currentDefaulter.student.gradeClass})", style = MaterialTheme.typography.bodySmall)
                            Text("• Roll No: ${currentDefaulter.student.rollNumber}", style = MaterialTheme.typography.bodySmall)
                            Text("• Guardian: ${currentDefaulter.student.guardianName.ifBlank { "Parent" }}", style = MaterialTheme.typography.bodySmall)
                            Text("• WhatsApp: ${currentDefaulter.student.effectiveWhatsappNumber}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                            Text("• Unpaid Month: ${currentDefaulter.monthName} ${currentDefaulter.academicYear}", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "• Due Amount: PKR ${String.format(Locale.getDefault(), "%,.0f", currentDefaulter.amountDue)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, color = UnpaidRed)
                            )
                        }
                    }
                    Text(
                        text = "Tap 'Open WhatsApp' below to launch WhatsApp with the pre-formatted reminder text.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF64748B)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        sendStudentPreviousMonthWhatsAppNotice(
                            context = context,
                            student = currentDefaulter.student,
                            monthName = currentDefaulter.monthName,
                            academicYear = currentDefaulter.academicYear,
                            amountDue = currentDefaulter.amountDue,
                            dueDayOfMonth = dueDayOfMonth
                        )
                        if (currentIndex + 1 < defaulters.size) {
                            activeWhatsAppDispatchIndex = currentIndex + 1
                        } else {
                            activeWhatsAppDispatchIndex = null
                            Toast.makeText(context, "All reminders processed!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D))
                ) {
                    Text(if (currentIndex + 1 < defaulters.size) "Open WhatsApp & Next ➔" else "Open WhatsApp & Finish")
                }
            },
            dismissButton = {
                if (currentIndex + 1 < defaulters.size) {
                    FilledTonalButton(
                        onClick = { activeWhatsAppDispatchIndex = currentIndex + 1 }
                    ) {
                        Text("Skip")
                    }
                } else {
                    FilledTonalButton(
                        onClick = { activeWhatsAppDispatchIndex = null }
                    ) {
                        Text("Done")
                    }
                }
            }
        )
    }
}

private fun sendStudentPreviousMonthWhatsAppNotice(
    context: Context,
    student: com.example.data.model.Student,
    monthName: String,
    academicYear: String,
    amountDue: Double,
    dueDayOfMonth: Int
) {
    try {
        val targetPhone = student.effectiveWhatsappNumber
        val cleanNumber = targetPhone.replace("+", "").replace(" ", "").replace("-", "")
        val dueFormatted = String.format(Locale.getDefault(), "%,.0f", amountDue)

        val message = """
            📋 *THE LEARNER ACADEMY CHACK AYIA*
            *Fee Due Reminder - $monthName $academicYear*
            
            Respected Parent / Guardian of *${student.name}*,
            • *Roll No:* ${student.rollNumber}
            • *Class:* ${student.gradeClass}
            • *Unpaid Fee Month:* $monthName $academicYear
            • *Outstanding Amount:* PKR $dueFormatted
            
            This is a gentle reminder that the tuition fee for *$monthName $academicYear* has not been deposited yet. Kindly clear the pending dues at the academy accounts desk.
            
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

