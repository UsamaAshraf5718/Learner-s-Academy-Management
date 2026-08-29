package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer
import com.example.ui.theme.PartialOrange
import com.example.ui.theme.PartialOrangeContainer
import com.example.ui.theme.UnpaidRed
import com.example.ui.theme.UnpaidRedContainer
import com.example.ui.viewmodel.CurrentMonthBreakdown
import com.example.ui.viewmodel.StudentMonthlyFeeDetail
import java.util.Calendar
import java.util.Locale

private val monthNames = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December"
)

private enum class StudentFilterType {
    ALL, PENDING_ONLY, PAID_ONLY
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthlyBreakdownModal(
    breakdown: CurrentMonthBreakdown,
    onDismiss: () -> Unit,
    onSelectMonth: (Int) -> Unit,
    onQuickRecordPaid: (Long, Int, Double) -> Unit,
    onExportPdf: (Context, CurrentMonthBreakdown) -> Unit,
    onSelectStudent: (Long) -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(StudentFilterType.ALL) }

    val currentRealMonth = Calendar.getInstance().get(Calendar.MONTH) + 1

    val filteredStudents = remember(breakdown.studentDetails, searchQuery, selectedFilter) {
        breakdown.studentDetails.filter { item ->
            val matchesSearch = searchQuery.isBlank() ||
                item.student.name.contains(searchQuery, ignoreCase = true) ||
                item.student.rollNumber.contains(searchQuery, ignoreCase = true) ||
                item.student.gradeClass.contains(searchQuery, ignoreCase = true)

            val matchesFilter = when (selectedFilter) {
                StudentFilterType.ALL -> true
                StudentFilterType.PENDING_ONLY -> item.isEnrolled && !item.isPaid
                StudentFilterType.PAID_ONLY -> item.isEnrolled && item.isPaid
            }
            matchesSearch && matchesFilter
        }
    }

    val progressAnim by animateFloatAsState(
        targetValue = if (breakdown.totalExpected > 0) {
            (breakdown.totalCollected / breakdown.totalExpected).toFloat().coerceIn(0f, 1f)
        } else 0f,
        label = "MonthlyProgress"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFFCBD5E1))
            )
        },
        modifier = modifier.fillMaxHeight(0.92f).testTag("monthly_breakdown_modal")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {
            // Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "MONTHLY BREAKDOWN",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.2.sp,
                                fontSize = 11.sp
                            ),
                            color = Color(0xFF2563EB)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFDBEAFE)
                        ) {
                            Text(
                                text = "Session ${breakdown.academicYear}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                color = Color(0xFF1E40AF),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "${breakdown.monthName} Overview",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF1F5F9))
                        .testTag("close_monthly_modal_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Month Selector Chips (Horizontal Scroll)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                monthNames.forEachIndexed { index, mName ->
                    val mIdx = index + 1
                    val isSelected = mIdx == breakdown.monthIndex
                    val isCurrentMonth = mIdx == currentRealMonth

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) Color(0xFF2563EB) else if (isCurrentMonth) Color(0xFFEFF6FF) else Color(0xFFF8FAFC),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) Color(0xFF2563EB) else if (isCurrentMonth) Color(0xFF93C5FD) else Color(0xFFE2E8F0)
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onSelectMonth(mIdx) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isCurrentMonth) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) Color.White else Color(0xFF2563EB))
                                )
                            }
                            Text(
                                text = if (isCurrentMonth) "$mName (Current)" else mName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected || isCurrentMonth) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 11.sp
                                ),
                                color = if (isSelected) Color.White else if (isCurrentMonth) Color(0xFF1D4ED8) else Color(0xFF475569)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                color = Color(0xFFF1F5F9),
                modifier = Modifier.padding(vertical = 6.dp)
            )

            // Scrollable Content
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. HIGHLIGHT HERO CARD: Total Expected vs Collected
                item {
                    ExpectedVsCollectedHeroCard(
                        breakdown = breakdown,
                        progressAnim = progressAnim
                    )
                }

                // 2. CLASS-WISE MINI BREAKDOWN
                if (breakdown.classBreakdowns.isNotEmpty()) {
                    item {
                        ClassMonthlyBreakdownSection(
                            classBreakdowns = breakdown.classBreakdowns
                        )
                    }
                }

                // 3. STUDENT MONTHLY PAYMENT ROSTER HEADER & FILTERS
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Student Ledger (${breakdown.monthName})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFF1F5F9)
                                ) {
                                    Text(
                                        text = "${filteredStudents.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF475569),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        // Search Field
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search by name, roll, class...", fontSize = 13.sp) },
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = "Search", tint = Color(0xFF94A3B8), modifier = Modifier.size(18.dp))
                            },
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(24.dp)) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear", tint = Color(0xFF94A3B8), modifier = Modifier.size(16.dp))
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF2563EB),
                                unfocusedBorderColor = Color(0xFFE2E8F0),
                                focusedContainerColor = Color(0xFFF8FAFC),
                                unfocusedContainerColor = Color(0xFFF8FAFC)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        )

                        // Filter Chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedFilter == StudentFilterType.ALL,
                                onClick = { selectedFilter = StudentFilterType.ALL },
                                label = { Text("All (${breakdown.totalStudents})", fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFFDBEAFE),
                                    selectedLabelColor = Color(0xFF1E40AF)
                                )
                            )
                            FilterChip(
                                selected = selectedFilter == StudentFilterType.PENDING_ONLY,
                                onClick = { selectedFilter = StudentFilterType.PENDING_ONLY },
                                label = { Text("Pending (${breakdown.unpaidCount + breakdown.partialPaidCount})", fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = UnpaidRedContainer,
                                    selectedLabelColor = Color(0xFFDC2626)
                                )
                            )
                            FilterChip(
                                selected = selectedFilter == StudentFilterType.PAID_ONLY,
                                onClick = { selectedFilter = StudentFilterType.PAID_ONLY },
                                label = { Text("Paid (${breakdown.fullyPaidCount})", fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PaidGreenContainer,
                                    selectedLabelColor = Color(0xFF15803D)
                                )
                            )
                        }
                    }
                }

                // 4. STUDENT LIST ITEMS
                if (filteredStudents.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                            border = BorderStroke(1.dp, Color(0xFFF1F5F9))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(32.dp))
                                Text(
                                    text = "No students match this filter",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = Color(0xFF64748B)
                                )
                            }
                        }
                    }
                } else {
                    items(filteredStudents, key = { it.student.id }) { item ->
                        StudentMonthlyRosterItem(
                            item = item,
                            monthIndex = breakdown.monthIndex,
                            monthName = breakdown.monthName,
                            academicYear = breakdown.academicYear,
                            onQuickRecordPaid = onQuickRecordPaid,
                            onSelectStudent = {
                                onDismiss()
                                onSelectStudent(item.student.id)
                            }
                        )
                    }
                }
            }

            // Sticky Bottom Action Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, Color(0xFFF1F5F9))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Export PDF button
                    Button(
                        onClick = { onExportPdf(context, breakdown) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("export_month_pdf_button")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Preview PDF",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    // Share Text Summary
                    OutlinedButton(
                        onClick = {
                            shareMonthlySummaryText(context, breakdown)
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Share Summary",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF2563EB)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpectedVsCollectedHeroCard(
    breakdown: CurrentMonthBreakdown,
    progressAnim: Float,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 3.dp, shape = RoundedCornerShape(22.dp), spotColor = Color(0xFF2563EB).copy(alpha = 0.2f)),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEFF6FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = Color(0xFF2563EB),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Fee Recovery Highlight",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Expected Target vs Actual Collected",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF64748B)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (breakdown.collectionRatePercent >= 75) PaidGreenContainer else Color(0xFFFEF3C7)
                ) {
                    Text(
                        text = "${breakdown.collectionRatePercent}% Cleared",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (breakdown.collectionRatePercent >= 75) Color(0xFF15803D) else Color(0xFFB45309),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Main 2-Pill Expected vs Collected Display
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Expected Target Box
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Expected Target",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = Color(0xFF64748B)
                            )
                            Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(14.dp))
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "PKR ${String.format(Locale.getDefault(), "%,.0f", breakdown.totalExpected)}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 18.sp),
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "${breakdown.totalStudents} Students Enrolled",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color(0xFF94A3B8)
                        )
                    }
                }

                // Collected Box (Royal Blue Highlight)
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFECFDF5),
                    border = BorderStroke(1.dp, Color(0xFFA7F3D0))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Total Collected",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF065F46)
                            )
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(14.dp))
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "PKR ${String.format(Locale.getDefault(), "%,.0f", breakdown.totalCollected)}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 18.sp),
                            color = Color(0xFF065F46)
                        )
                        Text(
                            text = "${breakdown.fullyPaidCount} Fully Paid",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = Color(0xFF059669)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Recovery Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Monthly Recovery Progress",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = Color(0xFF64748B)
                    )
                    Text(
                        text = "Remaining Dues: PKR ${String.format(Locale.getDefault(), "%,.0f", breakdown.totalOutstanding)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (breakdown.totalOutstanding > 0) UnpaidRed else PaidGreen
                    )
                }

                LinearProgressIndicator(
                    progress = { progressAnim },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (breakdown.collectionRatePercent >= 75) PaidGreen else Color(0xFF2563EB),
                    trackColor = Color(0xFFF1F5F9)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3-Status Summary Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Paid
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = PaidGreenContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(PaidGreen))
                        Column {
                            Text("Cleared", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color(0xFF166534))
                            Text("${breakdown.fullyPaidCount}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color(0xFF166534))
                        }
                    }
                }

                // Partial
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = PartialOrangeContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(PartialOrange))
                        Column {
                            Text("Partial", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color(0xFF9A3412))
                            Text("${breakdown.partialPaidCount}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color(0xFF9A3412))
                        }
                    }
                }

                // Unpaid
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = UnpaidRedContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(UnpaidRed))
                        Column {
                            Text("Unpaid", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color(0xFF991B1B))
                            Text("${breakdown.unpaidCount}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color(0xFF991B1B))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassMonthlyBreakdownSection(
    classBreakdowns: List<com.example.ui.viewmodel.ClassMonthlySummary>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Class-wise Month Recovery",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                classBreakdowns.forEach { cSum ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = cSum.className,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = "${cSum.studentCount} Students • Target: PKR ${String.format(Locale.getDefault(), "%,.0f", cSum.expected)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = Color(0xFF64748B)
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "PKR ${String.format(Locale.getDefault(), "%,.0f", cSum.collected)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF15803D)
                                )
                                Text(
                                    text = "${cSum.recoveryRate}% Recovery",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (cSum.recoveryRate >= 75) Color(0xFF15803D) else Color(0xFFDC2626)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentMonthlyRosterItem(
    item: StudentMonthlyFeeDetail,
    monthIndex: Int,
    monthName: String,
    academicYear: String,
    onQuickRecordPaid: (Long, Int, Double) -> Unit,
    onSelectStudent: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onSelectStudent() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (!item.isEnrolled) Color(0xFFE2E8F0) else if (item.isPaid) Color(0xFFE2E8F0) else Color(0xFFFECACA)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Student Name, Roll & Class
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (!item.isEnrolled) Color(0xFFF1F5F9)
                                else if (item.isPaid) PaidGreenContainer
                                else Color(0xFFEFF6FF)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.student.name.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (!item.isEnrolled) Color(0xFF64748B) else if (item.isPaid) Color(0xFF166534) else Color(0xFF2563EB)
                            )
                        )
                    }

                    Column {
                        Text(
                            text = item.student.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${item.student.gradeClass} • Roll #${item.student.rollNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF64748B)
                        )
                    }
                }

                // Status Badge
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = when {
                        !item.isEnrolled -> Color(0xFFF1F5F9)
                        item.isPaid -> PaidGreenContainer
                        item.paidFee > 0 -> PartialOrangeContainer
                        else -> UnpaidRedContainer
                    }
                ) {
                    Text(
                        text = when {
                            !item.isEnrolled -> "NOT ENROLLED"
                            item.isPaid -> "PAID"
                            item.paidFee > 0 -> "PARTIAL"
                            else -> "UNPAID"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = when {
                            !item.isEnrolled -> Color(0xFF64748B)
                            item.isPaid -> Color(0xFF15803D)
                            item.paidFee > 0 -> Color(0xFF9A3412)
                            else -> Color(0xFFDC2626)
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Dues Breakdown & Quick Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    if (!item.isEnrolled) {
                        Text(
                            text = "Admitted: ${item.student.admissionDate.ifBlank { "N/A" }}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = Color(0xFF475569)
                        )
                        Text(
                            text = "Pre-Admission (No dues)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF94A3B8)
                        )
                    } else {
                        Text(
                            text = "Fee: PKR ${String.format(Locale.getDefault(), "%,.0f", item.expectedFee)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = Color(0xFF475569)
                        )
                        if (!item.isPaid) {
                            Text(
                                text = "Due: PKR ${String.format(Locale.getDefault(), "%,.0f", item.outstandingFee)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFDC2626)
                            )
                        } else {
                            Text(
                                text = "Cleared in full",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF15803D)
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!item.isEnrolled) {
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
                    } else if (!item.isPaid) {
                        // WhatsApp Reminder Button if unpaid
                        IconButton(
                            onClick = {
                                sendWhatsAppFeeNotice(
                                    context = context,
                                    student = item.student,
                                    monthName = monthName,
                                    year = academicYear,
                                    dueAmount = item.outstandingFee
                                )
                            },
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFDCFCE7))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = "Send WhatsApp Notice",
                                tint = Color(0xFF15803D),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        // One-tap Mark as Paid
                        Button(
                            onClick = {
                                onQuickRecordPaid(item.student.id, monthIndex, item.expectedFee)
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF2563EB),
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Mark Paid", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        // Cleared Indicator
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = PaidGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Paid",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = PaidGreen
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun shareMonthlySummaryText(context: Context, breakdown: CurrentMonthBreakdown) {
    val message = """
        *THE LEARNER ACADEMY CHACK AYIA*
        *Monthly Fee Collection Summary: ${breakdown.monthName} ${breakdown.academicYear}*
        
        🎯 Total Expected: PKR ${String.format(Locale.getDefault(), "%,.0f", breakdown.totalExpected)}
        💰 Total Collected: PKR ${String.format(Locale.getDefault(), "%,.0f", breakdown.totalCollected)}
        ⚠️ Outstanding Dues: PKR ${String.format(Locale.getDefault(), "%,.0f", breakdown.totalOutstanding)}
        📊 Recovery Rate: ${breakdown.collectionRatePercent}%
        
        👥 Student Overview:
        • Fully Cleared: ${breakdown.fullyPaidCount}
        • Partial Paid: ${breakdown.partialPaidCount}
        • Unpaid / Pending: ${breakdown.unpaidCount}
        • Total Students: ${breakdown.totalStudents}
        
        Generated from Academy Portal.
    """.trimIndent()

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Fee Summary - ${breakdown.monthName} ${breakdown.academicYear}")
        putExtra(Intent.EXTRA_TEXT, message)
    }
    context.startActivity(Intent.createChooser(intent, "Share Monthly Summary"))
}

private fun sendWhatsAppFeeNotice(
    context: Context,
    student: com.example.data.model.Student,
    monthName: String,
    year: String,
    dueAmount: Double
) {
    val phoneToUse = student.effectiveWhatsappNumber.ifBlank { student.contactNumber }
    val rawPhone = phoneToUse.replace(Regex("[^0-9]"), "")
    val normalizedPhone = when {
        rawPhone.startsWith("0") -> "92" + rawPhone.substring(1)
        rawPhone.startsWith("92") -> rawPhone
        else -> "92$rawPhone"
    }

    val message = """
        *THE LEARNER ACADEMY CHACK AYIA*
        *Monthly Fee Notice - ${monthName} ${year}*
        
        Respected Parent / Guardian of *${student.name}*,
        • *Roll No:* ${student.rollNumber}
        • *Class:* ${student.gradeClass}
        • *Monthly Fee:* PKR ${String.format(Locale.getDefault(), "%,.0f", student.monthlyFee)}
        • *Due for ${monthName}:* PKR ${String.format(Locale.getDefault(), "%,.0f", dueAmount)}
        
        Kindly deposit the monthly fee for *${monthName} ${year}* at the academy accounts desk.
        
        _Administration, The Learner Academy Chack Ayia_
    """.trimIndent()

    try {
        val uri = Uri.parse("https://api.whatsapp.com/send?phone=$normalizedPhone&text=${Uri.encode(message)}")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Could not open WhatsApp: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
}
