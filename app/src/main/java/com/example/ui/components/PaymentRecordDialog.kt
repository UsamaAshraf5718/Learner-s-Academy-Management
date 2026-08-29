package com.example.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Money
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Warning
import com.example.data.model.FeeRecord
import com.example.data.model.Student
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer
import com.example.ui.theme.UnpaidRed
import com.example.ui.theme.UnpaidRedContainer
import com.example.util.NotificationHelper
import com.example.util.ValidationUtils
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class PaymentMethodOption(
    val id: String,
    val label: String,
    val icon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentRecordDialog(
    record: FeeRecord,
    student: Student?,
    studentName: String = student?.name ?: "Student",
    onDismiss: () -> Unit,
    onSave: (FeeRecord) -> Unit
) {
    val context = LocalContext.current

    // Payment Form States
    var isGap by remember { mutableStateOf(record.isGap) }
    var gapReason by remember { mutableStateOf(record.gapReason.ifBlank { "Session Leave / Absent" }) }

    var isPaid by remember { mutableStateOf(if (record.isGap) false else (record.isPaid || record.amountPaid > 0)) }
    var amountDueStr by remember {
        val initialDue = if (record.amountDue > 0) record.amountDue else (student?.monthlyFee ?: 0.0)
        mutableStateOf(String.format(Locale.getDefault(), "%.0f", initialDue))
    }
    var amountPaidStr by remember {
        val initialPaid = if (record.isPaid && record.amountPaid > 0) {
            record.amountPaid
        } else if (record.amountDue > 0) {
            record.amountDue
        } else {
            student?.monthlyFee ?: 0.0
        }
        mutableStateOf(String.format(Locale.getDefault(), "%.0f", initialPaid))
    }

    val todayDate = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
    var paymentDate by remember {
        mutableStateOf(record.paymentDate ?: todayDate)
    }

    val paymentMethods = listOf(
        PaymentMethodOption("Cash", "Cash", Icons.Default.Money),
        PaymentMethodOption("JazzCash", "JazzCash", Icons.Default.PhoneAndroid),
        PaymentMethodOption("EasyPaisa", "EasyPaisa", Icons.Default.PhoneAndroid),
        PaymentMethodOption("Bank Transfer", "Bank Transfer", Icons.Default.AccountBalance),
        PaymentMethodOption("Others", "Others", Icons.Default.CreditCard)
    )

    var selectedMethod by remember {
        mutableStateOf(
            if (record.paymentMethod.isNotBlank()) record.paymentMethod else "Cash"
        )
    }
    var customMethodText by remember { mutableStateOf("") }

    var receiptNumber by remember {
        val defaultReceipt = if (record.receiptNumber.isNotBlank()) {
            record.receiptNumber
        } else {
            "REC-${record.academicYear.takeLast(2)}${record.monthIndex.toString().padStart(2, '0')}-${(100..999).random()}"
        }
        mutableStateOf(defaultReceipt)
    }

    var remarks by remember { mutableStateOf(record.remarks) }

    // Validation State
    var gapReasonError by remember { mutableStateOf<String?>(null) }
    var dueError by remember { mutableStateOf<String?>(null) }
    var paidError by remember { mutableStateOf<String?>(null) }
    var customMethodError by remember { mutableStateOf<String?>(null) }
    var receiptError by remember { mutableStateOf<String?>(null) }
    var paymentValidationSummary by remember { mutableStateOf<String?>(null) }

    // Step 2 Dialog: WhatsApp Confirmation Notice State
    var showWhatsAppConfirmDialog by remember { mutableStateOf(false) }
    var pendingSavedRecord by remember { mutableStateOf<FeeRecord?>(null) }

    if (showWhatsAppConfirmDialog && pendingSavedRecord != null) {
        val saved = pendingSavedRecord!!
        val studentRef = student

        AlertDialog(
            onDismissRequest = {
                // If dismissed without sending, still save the record
                onSave(saved)
                showWhatsAppConfirmDialog = false
            },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFDCFCE7)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF15803D),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Payment Recorded ✓",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF15803D)
                        )
                        Text(
                            text = "Send WhatsApp Confirmation Receipt?",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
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
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "• Student: $studentName",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (studentRef != null) {
                                Text(
                                    text = "• Class: ${studentRef.gradeClass} • Roll #${studentRef.rollNumber}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "• Parent/Guardian: ${studentRef.guardianName.ifBlank { "Parent" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "• WhatsApp No: ${studentRef.effectiveWhatsappNumber}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                text = "• Month: ${saved.monthName} ${saved.academicYear}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "• Amount Paid: PKR ${String.format(Locale.getDefault(), "%,.0f", saved.amountPaid)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            )
                            Text(
                                text = "• Method: ${saved.paymentMethod} • Date: ${saved.paymentDate}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp).padding(top = 2.dp)
                            )
                            Text(
                                text = "Press 'Yes, Send Receipt' to launch WhatsApp. Press 'No / Skip' if you are uploading backlogged records for previous months and notifications are not needed.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (studentRef != null) {
                            NotificationHelper.sendPaymentConfirmationWhatsApp(
                                context = context,
                                student = studentRef,
                                record = saved,
                                receiptNumber = saved.receiptNumber,
                                paymentDate = saved.paymentDate ?: "",
                                paymentMethod = saved.paymentMethod,
                                amountPaid = saved.amountPaid
                            )
                        }
                        onSave(saved)
                        showWhatsAppConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF15803D),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("send_whatsapp_receipt_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Yes, Send Receipt")
                }
            },
            dismissButton = {
                FilledTonalButton(
                    onClick = {
                        // User chose not to send notification (useful for backlogged data upload)
                        onSave(saved)
                        showWhatsAppConfirmDialog = false
                    },
                    modifier = Modifier.testTag("skip_whatsapp_receipt_button")
                ) {
                    Text("No / Skip (Upload Only)")
                }
            }
        )
        return
    }

    // Step 1: Payment Details Dialog (Date, Method, Amount, Remarks)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEFF6FF)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Payments,
                        contentDescription = null,
                        tint = Color(0xFF2563EB),
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column {
                    Text(
                        text = "Record Fee Payment",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${record.monthName} ${record.academicYear} • $studentName",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Top Validation Error Summary Banner
                AnimatedVisibility(
                    visible = paymentValidationSummary != null,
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
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = paymentValidationSummary ?: "",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                // Session Gap / Absence Exemption Card
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp)),
                    color = if (isGap) Color(0xFFFEF3C7) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (isGap) Color(0xFFF59E0B) else MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = if (isGap) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = if (isGap) "Session Gap / Leave Marked" else "Session Gap (Absent Month)",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isGap) Color(0xFFB45309) else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isGap) "Fee excluded from all reports & alerts" else "Exempt fee for temporary absence",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = if (isGap) Color(0xFF92400E) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Switch(
                                checked = isGap,
                                onCheckedChange = {
                                    isGap = it
                                    if (it) isPaid = false
                                    gapReasonError = null
                                    paymentValidationSummary = null
                                },
                                modifier = Modifier.testTag("session_gap_switch")
                            )
                        }

                        if (isGap) {
                            OutlinedTextField(
                                value = gapReason,
                                onValueChange = {
                                    gapReason = it
                                    if (gapReasonError != null && it.trim().length >= 3) {
                                        gapReasonError = null
                                    }
                                },
                                label = { Text("Reason for Gap / Leave *") },
                                placeholder = { Text("e.g. Medical leave, Academy break, Family travel") },
                                singleLine = true,
                                isError = gapReasonError != null,
                                supportingText = gapReasonError?.let { msg ->
                                    { Text(msg, color = MaterialTheme.colorScheme.error) }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("gap_reason_input")
                            )
                        }
                    }
                }

                if (!isGap) {
                    // 1. Paid / Unpaid Status Toggle
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                isPaid = !isPaid
                                if (isPaid && (amountPaidStr.toDoubleOrNull() ?: 0.0) == 0.0) {
                                    amountPaidStr = amountDueStr
                                }
                            },
                        color = if (isPaid) PaidGreenContainer else UnpaidRedContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (isPaid) Color(0xFF86EFAC) else Color(0xFFFECACA))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPaid) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = if (isPaid) Color(0xFF15803D) else Color(0xFFDC2626),
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = if (isPaid) "Status: MARK AS PAID" else "Status: UNPAID",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isPaid) Color(0xFF15803D) else Color(0xFFDC2626)
                                    )
                                    Text(
                                        text = if (isPaid) "Fee cleared & receipt generated" else "Fee pending",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = if (isPaid) Color(0xFF166534) else Color(0xFF991B1B)
                                    )
                                }
                            }

                            Switch(
                                checked = isPaid,
                                onCheckedChange = {
                                    isPaid = it
                                    if (it && (amountPaidStr.toDoubleOrNull() ?: 0.0) == 0.0) {
                                        amountPaidStr = amountDueStr
                                    }
                                },
                                modifier = Modifier.testTag("fee_status_switch")
                            )
                        }
                    }

                    // 2. PAYMENT DATE SELECTION & PRESETS
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Payment Date",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        OutlinedTextField(
                            value = paymentDate,
                            onValueChange = { paymentDate = it },
                            label = { Text("Date (e.g. 27 Aug 2026)") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = Color(0xFF2563EB)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("payment_date_input")
                        )

                        // Quick Date Chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
                            val yesterdayDate = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(yesterdayCal.time)
                            val firstOfMonth = "01 ${record.monthName.take(3)} ${record.academicYear}"
                            val tenthOfMonth = "10 ${record.monthName.take(3)} ${record.academicYear}"

                            listOf(
                                "Today" to todayDate,
                                "Yesterday" to yesterdayDate,
                                "1st of Month" to firstOfMonth,
                                "10th of Month" to tenthOfMonth
                            ).forEach { (label, dateVal) ->
                                val isSelected = paymentDate == dateVal
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { paymentDate = dateVal }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 10.5.sp
                                        ),
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 3. PAYMENT METHOD (HOW PAID: Cash, JazzCash, EasyPaisa, Bank Transfer, Others)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "How Paid (Payment Method)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        // Interactive Method Selector Chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            paymentMethods.forEach { method ->
                                val isSelected = selectedMethod.equals(method.id, ignoreCase = true) ||
                                    (method.id == "Others" && !paymentMethods.any { it.id.equals(selectedMethod, ignoreCase = true) && it.id != "Others" })

                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedMethod = method.id
                                    },
                                    label = {
                                        Text(
                                            text = method.label,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 12.sp
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = method.icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }

                        // If "Others" is chosen or custom method
                        if (selectedMethod.equals("Others", ignoreCase = true)) {
                            OutlinedTextField(
                                value = customMethodText,
                                onValueChange = {
                                    customMethodText = it
                                    if (customMethodError != null && it.isNotBlank()) customMethodError = null
                                },
                                label = { Text("Specify Payment Method (e.g. Cheque, NBP, etc.) *") },
                                isError = customMethodError != null,
                                supportingText = customMethodError?.let { msg ->
                                    { Text(msg, color = MaterialTheme.colorScheme.error) }
                                },
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // 4. AMOUNT PAID & AMOUNT DUE
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = amountDueStr,
                            onValueChange = {
                                amountDueStr = it
                                if (dueError != null) dueError = null
                                if (paymentValidationSummary != null) paymentValidationSummary = null
                            },
                            label = { Text("Amount Due *") },
                            prefix = { Text("PKR ", fontSize = 12.sp, color = Color(0xFF64748B)) },
                            shape = RoundedCornerShape(12.dp),
                            isError = dueError != null,
                            supportingText = dueError?.let { msg ->
                                { Text(msg, color = MaterialTheme.colorScheme.error) }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )

                        OutlinedTextField(
                            value = amountPaidStr,
                            onValueChange = {
                                amountPaidStr = it
                                val paid = it.toDoubleOrNull() ?: 0.0
                                if (paid > 0) isPaid = true
                                if (paidError != null) paidError = null
                                if (paymentValidationSummary != null) paymentValidationSummary = null
                            },
                            label = { Text("Amount Paid *") },
                            prefix = { Text("PKR ", fontSize = 12.sp, color = Color(0xFF15803D)) },
                            shape = RoundedCornerShape(12.dp),
                            isError = paidError != null,
                            supportingText = paidError?.let { msg ->
                                { Text(msg, color = MaterialTheme.colorScheme.error) }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("amount_paid_input")
                        )
                    }

                    // 5. RECEIPT NUMBER & REMARKS
                    OutlinedTextField(
                        value = receiptNumber,
                        onValueChange = {
                            receiptNumber = it
                            if (receiptError != null && it.isNotBlank()) receiptError = null
                            if (paymentValidationSummary != null) paymentValidationSummary = null
                        },
                        label = { Text("Receipt / Voucher Ref No *") },
                        leadingIcon = {
                            Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = Color(0xFF64748B))
                        },
                        shape = RoundedCornerShape(12.dp),
                        isError = receiptError != null,
                        supportingText = receiptError?.let { msg ->
                            { Text(msg, color = MaterialTheme.colorScheme.error) }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("receipt_no_input")
                    )
                }

                OutlinedTextField(
                    value = remarks,
                    onValueChange = { remarks = it },
                    label = { Text("Remarks / Notes (Optional)") },
                    leadingIcon = {
                        Icon(Icons.Default.Notes, contentDescription = null, tint = Color(0xFF64748B))
                    },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val validation = ValidationUtils.validateFeePayment(
                        isGap = isGap,
                        gapReason = gapReason,
                        isPaid = isPaid,
                        amountDueStr = amountDueStr,
                        amountPaidStr = amountPaidStr,
                        paymentDate = paymentDate,
                        paymentMethod = selectedMethod,
                        customMethod = customMethodText,
                        receiptNumber = receiptNumber
                    )

                    if (!validation.isValid) {
                        paymentValidationSummary = validation.errorMessage
                        if (isGap && gapReason.trim().length < 3) {
                            gapReasonError = "Gap reason must be at least 3 characters"
                        }
                        if (amountDueStr.toDoubleOrNull() == null || (amountDueStr.toDoubleOrNull() ?: 0.0) < 0) {
                            dueError = "Enter valid amount due"
                        }
                        if (isPaid && (amountPaidStr.toDoubleOrNull() == null || (amountPaidStr.toDoubleOrNull() ?: 0.0) <= 0)) {
                            paidError = "Enter amount paid > 0"
                        }
                        if (isPaid && selectedMethod.equals("Others", ignoreCase = true) && customMethodText.isBlank()) {
                            customMethodError = "Specify payment method"
                        }
                        if (isPaid && receiptNumber.isBlank()) {
                            receiptError = "Receipt reference required"
                        }
                        return@Button
                    }

                    paymentValidationSummary = null
                    gapReasonError = null
                    dueError = null
                    paidError = null
                    customMethodError = null
                    receiptError = null

                    if (isGap) {
                        val updated = record.copy(
                            isGap = true,
                            gapReason = gapReason.trim().ifBlank { "Session Leave / Absent" },
                            amountDue = 0.0,
                            amountPaid = 0.0,
                            isPaid = false,
                            paymentDate = null,
                            remarks = remarks.trim()
                        )
                        onSave(updated)
                    } else {
                        val due = amountDueStr.toDoubleOrNull() ?: (if (record.amountDue > 0) record.amountDue else (student?.monthlyFee ?: 0.0))
                        val paid = amountPaidStr.toDoubleOrNull() ?: if (isPaid) due else 0.0
                        val actuallyPaid = isPaid && paid > 0

                        val effectiveMethod = if (selectedMethod.equals("Others", ignoreCase = true) && customMethodText.isNotBlank()) {
                            customMethodText.trim()
                        } else {
                            selectedMethod
                        }

                        val updated = record.copy(
                            isGap = false,
                            gapReason = "",
                            isPaid = actuallyPaid,
                            amountDue = due,
                            amountPaid = if (actuallyPaid) paid else 0.0,
                            paymentDate = if (actuallyPaid) paymentDate.trim() else null,
                            paymentMethod = effectiveMethod,
                            receiptNumber = if (actuallyPaid) receiptNumber.trim() else "",
                            remarks = remarks.trim()
                        )

                        if (actuallyPaid) {
                            // Move to Step 2: Confirmation Notice Dialog for WhatsApp
                            pendingSavedRecord = updated
                            showWhatsAppConfirmDialog = true
                        } else {
                            onSave(updated)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isGap) Color(0xFFD97706) else Color(0xFF2563EB),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("save_payment_record_button")
            ) {
                Icon(
                    imageVector = if (isGap) Icons.Default.Info else Icons.Default.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isGap) "Save Gap Status" else "Confirm Payment", fontWeight = FontWeight.Bold)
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
