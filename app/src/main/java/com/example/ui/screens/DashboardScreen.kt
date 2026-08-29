package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedAssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UserRole
import com.example.ui.components.AcademyHeader
import com.example.ui.components.AcademyStatsCard
import com.example.ui.components.BulkPaymentDialog
import com.example.ui.components.SelectOrAddYearDialog
import com.example.ui.components.StudentCard
import com.example.ui.screens.dashboard.ParentDashboardView
import com.example.ui.screens.dashboard.RoleSwitcherBar
import com.example.ui.screens.dashboard.StaffDashboardView
import com.example.ui.screens.dashboard.StudentDashboardView
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer
import com.example.ui.theme.PrimaryLight
import com.example.ui.theme.UnpaidRed
import com.example.ui.theme.UnpaidRedContainer
import com.example.ui.viewmodel.AcademyViewModel
import com.example.ui.viewmodel.FeeStatusFilter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: AcademyViewModel,
    onStudentClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val selectedYear by viewModel.selectedYear.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedClass by viewModel.selectedClassFilter.collectAsStateWithLifecycle()
    val selectedStatus by viewModel.selectedStatusFilter.collectAsStateWithLifecycle()

    val stats by viewModel.academyStats.collectAsStateWithLifecycle()
    val currentMonthBreakdown by viewModel.currentMonthBreakdown.collectAsStateWithLifecycle()
    val studentsWithSummaries by viewModel.studentsWithSummaries.collectAsStateWithLifecycle()
    val allStudents by viewModel.allStudents.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()

    val isBulkSelectionMode by viewModel.isBulkSelectionMode.collectAsStateWithLifecycle()
    val selectedStudentIdsForBulk by viewModel.selectedStudentIdsForBulk.collectAsStateWithLifecycle()
    val isBulkPaymentDialogOpen by viewModel.isBulkPaymentDialogOpen.collectAsStateWithLifecycle()
    val availableYears by viewModel.availableYears.collectAsStateWithLifecycle()

    var yearMenuExpanded by remember { mutableStateOf(false) }
    var showCustomYearDialog by remember { mutableStateOf(false) }
    val activeRole = currentUser?.userRole ?: UserRole.PRINCIPAL

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            // Only show FABs for Principal and Management roles
            if (activeRole in listOf(UserRole.PRINCIPAL, UserRole.VICE_ADMIN, UserRole.ADMIN)) {
                if (isBulkSelectionMode) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        ExtendedFloatingActionButton(
                            onClick = { viewModel.exitBulkSelectionMode() },
                            icon = { Icon(Icons.Default.Close, contentDescription = "Cancel Selection") },
                            text = { Text("Exit", fontWeight = FontWeight.SemiBold) },
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.testTag("bulk_cancel_fab")
                        )

                        ExtendedFloatingActionButton(
                            onClick = { viewModel.openBulkPaymentDialog() },
                            icon = { Icon(Icons.Default.Payment, contentDescription = "Mark as Paid") },
                            text = {
                                Text(
                                    text = if (selectedStudentIdsForBulk.isNotEmpty()) {
                                        "Mark Paid (${selectedStudentIdsForBulk.size})"
                                    } else {
                                        "Select Students"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.2.sp
                                )
                            },
                            containerColor = if (selectedStudentIdsForBulk.isNotEmpty()) PaidGreen else Color(0xFF94A3B8),
                            contentColor = Color.White,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.testTag("bulk_mark_paid_fab")
                        )
                    }
                } else {
                    ExtendedFloatingActionButton(
                        onClick = { viewModel.openAddStudent() },
                        icon = { Icon(Icons.Default.PersonAdd, contentDescription = "Add Student") },
                        text = { Text("Enroll Student", fontWeight = FontWeight.Bold, letterSpacing = 0.2.sp) },
                        containerColor = Color(0xFF2563EB),
                        contentColor = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("add_student_fab")
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            // Academy Header Banner (Sleek Style)
            item {
                AcademyHeader(
                    academicYear = selectedYear,
                    currentUser = currentUser,
                    onProfileClick = { viewModel.openUserProfile() },
                    onExportRegisterPdf = {
                        viewModel.exportAcademyRegisterPdf(context)
                    }
                )
            }

            // Authenticated Role Status Banner (Displays pinned role & permissions)
            item {
                RoleSwitcherBar(
                    currentRole = activeRole
                )
            }

            // Role-Specific Dashboard Views
            when (activeRole) {
                UserRole.TEACHER -> {
                    // Staff / Teacher Dashboard View
                    item {
                        StaffDashboardView(
                            viewModel = viewModel,
                            currentUser = currentUser,
                            studentsWithSummaries = studentsWithSummaries,
                            allStudents = allStudents,
                            onStudentClick = onStudentClick,
                            onRecordPayment = { record, _ ->
                                viewModel.openEditPayment(record)
                            }
                        )
                    }
                }
                UserRole.PARENT -> {
                    // Parent / Guardian Dashboard View
                    item {
                        ParentDashboardView(
                            viewModel = viewModel,
                            currentUser = currentUser,
                            studentsWithSummaries = studentsWithSummaries,
                            allStudents = allStudents,
                            onStudentClick = onStudentClick
                        )
                    }
                }
                UserRole.STUDENT -> {
                    // Student Self-Service Dashboard View
                    item {
                        StudentDashboardView(
                            viewModel = viewModel,
                            currentUser = currentUser,
                            studentsWithSummaries = studentsWithSummaries,
                            allStudents = allStudents,
                            onStudentClick = onStudentClick
                        )
                    }
                }
                else -> {
                    // Principal / Admin Executive Dashboard View
                    // Stats Card (Sleek 2-Card Hero & Metric Tiles)
                    item {
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            AcademyStatsCard(
                                stats = stats,
                                onOpenMonthlyBreakdown = { viewModel.openMonthlyBreakdown() }
                            )
                        }
                    }

                    // Current Month Quick Breakdown Card Banner (High-contrast, direct access)
                    item {
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { viewModel.openMonthlyBreakdown() }
                                    .testTag("current_month_summary_banner"),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CalendarMonth,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = "${currentMonthBreakdown.monthName} Fee Target",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = if (currentMonthBreakdown.collectionRatePercent >= 75) PaidGreenContainer else Color(0xFFFEF3C7)
                                                ) {
                                                    Text(
                                                        text = "${currentMonthBreakdown.collectionRatePercent}% Cleared",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 9.sp
                                                        ),
                                                        color = if (currentMonthBreakdown.collectionRatePercent >= 75) PaidGreen else Color(0xFFB45309),
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }

                                            Text(
                                                text = "Collected: PKR ${formatCompact(currentMonthBreakdown.totalCollected)} / ${formatCompact(currentMonthBreakdown.totalExpected)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "Summary",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Search Bar & Filter Controls
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 2.dp)
                        ) {
                            // Search Bar
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { viewModel.setSearchQuery(it) },
                                placeholder = { Text("Search by name, roll no, or phone...", fontSize = 14.sp) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotBlank()) {
                                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("search_student_input")
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Year & Quick Status Filter Chips
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Academic Year Dropdown Pill
                                Box {
                                    ElevatedAssistChip(
                                        onClick = { yearMenuExpanded = true },
                                        label = { Text("Year: $selectedYear", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.CalendarMonth,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        },
                                        shape = RoundedCornerShape(14.dp)
                                    )

                                    DropdownMenu(
                                        expanded = yearMenuExpanded,
                                        onDismissRequest = { yearMenuExpanded = false }
                                    ) {
                                        availableYears.forEach { yr ->
                                            DropdownMenuItem(
                                                text = { Text("Academic Session $yr", fontWeight = if (yr == selectedYear) FontWeight.Bold else FontWeight.Normal) },
                                                onClick = {
                                                    viewModel.setYear(yr)
                                                    yearMenuExpanded = false
                                                }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                                    Text("+ Add Custom Session...", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                                }
                                            },
                                            onClick = {
                                                yearMenuExpanded = false
                                                showCustomYearDialog = true
                                            }
                                        )
                                    }
                                }

                                // Status Filter Chips (Sleek pill badges)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(
                                        selected = selectedStatus == FeeStatusFilter.ALL,
                                        onClick = { viewModel.setStatusFilter(FeeStatusFilter.ALL) },
                                        label = { Text("All (${stats.totalStudents})", fontSize = 11.sp, fontWeight = FontWeight.Medium) },
                                        shape = RoundedCornerShape(20.dp)
                                    )

                                    FilterChip(
                                        selected = selectedStatus == FeeStatusFilter.PENDING_DUES,
                                        onClick = { viewModel.setStatusFilter(FeeStatusFilter.PENDING_DUES) },
                                        label = {
                                            Text(
                                                "Dues (${stats.pendingCount})",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selectedStatus == FeeStatusFilter.PENDING_DUES) UnpaidRed else MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        shape = RoundedCornerShape(20.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = UnpaidRedContainer,
                                            selectedLabelColor = UnpaidRed
                                        )
                                    )

                                    FilterChip(
                                        selected = selectedStatus == FeeStatusFilter.FULLY_PAID,
                                        onClick = { viewModel.setStatusFilter(FeeStatusFilter.FULLY_PAID) },
                                        label = {
                                            Text(
                                                "Paid (${stats.fullyPaidCount})",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selectedStatus == FeeStatusFilter.FULLY_PAID) Color(0xFF15803D) else MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        shape = RoundedCornerShape(20.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PaidGreenContainer,
                                            selectedLabelColor = Color(0xFF15803D)
                                        )
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Class Filter Chips (Scrollable Row)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                viewModel.availableClasses.forEach { cls ->
                                    FilterChip(
                                        selected = selectedClass == cls,
                                        onClick = { viewModel.setClassFilter(cls) },
                                        label = { Text(cls, fontSize = 11.sp, fontWeight = FontWeight.Medium) },
                                        shape = RoundedCornerShape(20.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Student Directory Header & Bulk Selection Controls
                    item {
                        if (isBulkSelectionMode) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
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
                                            text = "${selectedStudentIdsForBulk.size} of ${studentsWithSummaries.size} Selected",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Tap cards to select/deselect",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (selectedStudentIdsForBulk.size < studentsWithSummaries.size) {
                                            TextButton(
                                                onClick = {
                                                    viewModel.selectAllStudentsForBulk(studentsWithSummaries.map { it.student.id })
                                                }
                                            ) {
                                                Text("Select All", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                        } else {
                                            TextButton(
                                                onClick = { viewModel.clearSelectedStudentsForBulk() }
                                            ) {
                                                Text("Clear", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                        }

                                        IconButton(
                                            onClick = { viewModel.exitBulkSelectionMode() },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Exit Selection",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Students Directory (${studentsWithSummaries.size})",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (studentsWithSummaries.isNotEmpty()) {
                                        FilledTonalButton(
                                            onClick = { viewModel.enterBulkSelectionMode() },
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .height(34.dp)
                                                .testTag("bulk_select_mode_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Checklist,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Bulk Update",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                            )
                                        }
                                    }

                                    if (studentsWithSummaries.isEmpty()) {
                                        IconButton(
                                            onClick = { viewModel.resetSampleData() },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = "Load Sample Data",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Student Cards
                    if (studentsWithSummaries.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.School,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = "No Students Found",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "No records match your selected filters. Tap 'Enroll Student' to add or click refresh to load sample academy students.",
                                        style = MaterialTheme.typography.bodySmall,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(
                            items = studentsWithSummaries,
                            key = { it.student.id }
                        ) { summaryItem ->
                            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                                StudentCard(
                                    item = summaryItem,
                                    onClick = { onStudentClick(summaryItem.student.id) },
                                    isSelectionMode = isBulkSelectionMode,
                                    isSelected = selectedStudentIdsForBulk.contains(summaryItem.student.id),
                                    onToggleSelect = { viewModel.toggleSelectStudentForBulk(summaryItem.student.id) },
                                    onLongClick = { viewModel.enterBulkSelectionMode(summaryItem.student.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Bulk Fee Payment Dialog
    if (isBulkPaymentDialogOpen) {
        val selectedStudents = allStudents.filter { it.id in selectedStudentIdsForBulk }
        BulkPaymentDialog(
            selectedStudents = selectedStudents,
            currentAcademicYear = selectedYear,
            availableYears = availableYears,
            onDismiss = { viewModel.closeBulkPaymentDialog() },
            onConfirm = { ids, academicYear, monthIndex, paymentDate, paymentMethod, remarks ->
                viewModel.executeBulkMarkPaid(
                    studentIds = ids,
                    academicYear = academicYear,
                    monthIndex = monthIndex,
                    paymentDate = paymentDate,
                    paymentMethod = paymentMethod,
                    remarks = remarks
                )
            }
        )
    }

    // Custom Academic Session Dialog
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

private fun formatCompact(amount: Double): String {
    return when {
        amount >= 1_000_000 -> String.format(java.util.Locale.getDefault(), "%.1fM", amount / 1_000_000)
        amount >= 1_000 -> String.format(java.util.Locale.getDefault(), "%.1fK", amount / 1_000)
        else -> String.format(java.util.Locale.getDefault(), "%,.0f", amount)
    }
}

