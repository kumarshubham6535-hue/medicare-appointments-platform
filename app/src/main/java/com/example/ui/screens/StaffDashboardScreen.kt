package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.PatientPreparationPlan
import com.example.domain.PreparationRuleEngine
import com.example.domain.ReadinessStatus
import com.example.domain.RiskSeverity
import com.example.domain.StaffAnalytics
import com.example.domain.StaffOverviewMetrics
import com.example.ui.components.AnimatedProgressBar
import com.example.ui.components.BookingStatusBadge
import com.example.ui.components.InitialsAvatarCircle
import com.example.ui.components.MedicareCard
import com.example.ui.components.ReadinessBadge
import com.example.ui.components.ReportStatusBadge
import com.example.ui.components.SafetyBannerCard
import com.example.ui.theme.StatusCompletedVisitBg
import com.example.ui.theme.StatusCompletedVisitFg
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusInfoFg
import com.example.ui.theme.StatusPartialBg
import com.example.ui.theme.StatusPartialFg
import com.example.ui.theme.StatusReadyBg
import com.example.ui.theme.StatusReadyFg
import com.example.ui.theme.StatusRiskBg
import com.example.ui.theme.StatusRiskFg

enum class StaffSortOption(val label: String) {
    URGENCY("Urgency"),
    DATE("Date"),
    PROGRESS("Progress %"),
    NAME("Name")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StaffDashboardScreen(
    staffName: String?,
    plans: List<PatientPreparationPlan>,
    analytics: StaffAnalytics,
    overviewMetrics: StaffOverviewMetrics = PreparationRuleEngine.computeStaffOverviewMetrics(plans),
    syncError: String?,
    onDismissSyncError: () -> Unit,
    onOpenPatientDetail: (appointmentId: String) -> Unit,
    onOpenCreateAppointment: () -> Unit,
    onOpenRuleEditor: () -> Unit,
    onSendReminder: (appointmentId: String, note: String) -> Unit,
    onSignOut: () -> Unit,
    onBackToLanding: () -> Unit
) {
    var statusFilter by remember { mutableStateOf<ReadinessStatus?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var sortOption by remember { mutableStateOf(StaffSortOption.URGENCY) }
    var callTargetPlan by remember { mutableStateOf<PatientPreparationPlan?>(null) }

    val filteredPlans = remember(plans, statusFilter, searchQuery, sortOption) {
        val cleanQuery = searchQuery.trim().lowercase()
        val byStatus = if (statusFilter == null) plans else plans.filter { it.readinessStatus == statusFilter }
        val bySearch = if (cleanQuery.isBlank()) {
            byStatus
        } else {
            byStatus.filter { plan ->
                val a = plan.appointment
                a.patientName.lowercase().contains(cleanQuery) ||
                    a.patientCode.lowercase().contains(cleanQuery) ||
                    a.accessCode.lowercase().contains(cleanQuery) ||
                    a.procedureName.lowercase().contains(cleanQuery) ||
                    a.doctorName.lowercase().contains(cleanQuery) ||
                    a.department.lowercase().contains(cleanQuery)
            }
        }
        when (sortOption) {
            StaffSortOption.URGENCY -> bySearch.sortedWith(
                compareBy<PatientPreparationPlan> {
                    when (it.readinessStatus) {
                        ReadinessStatus.AT_RISK -> 0
                        ReadinessStatus.NOT_OPENED -> 1
                        ReadinessStatus.PARTIALLY_READY -> 2
                        ReadinessStatus.READY -> 3
                    }
                }.thenBy { it.appointment.appointmentEpochMs }
            )
            StaffSortOption.DATE -> bySearch.sortedBy { it.appointment.appointmentEpochMs }
            StaffSortOption.PROGRESS -> bySearch.sortedBy { it.readinessPercent }
            StaffSortOption.NAME -> bySearch.sortedBy { it.appointment.patientName.lowercase() }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Medicare • Staff Console", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(
                            text = staffName?.takeIf { it.isNotBlank() } ?: "Nurse Coordinator",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackToLanding,
                        modifier = Modifier.testTag("staff_dashboard_home")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Home")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenRuleEditor,
                        modifier = Modifier.testTag("staff_open_rules_button")
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Clinical Admin & Analytics")
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("staff_sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign out")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onOpenCreateAppointment,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("New Appointment") },
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("fab_new_appointment"),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 860.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (syncError != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Sync notice: $syncError",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onDismissSyncError) { Text("Dismiss") }
                            }
                        }
                    }
                }

                item { SafetyBannerCard() }

                // 6 Overview KPI Cards (2 rows of 3)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnalyticsMetricCard(
                                label = "Total Patients",
                                value = "${overviewMetrics.totalPatients}",
                                accentBg = StatusInfoBg,
                                accentFg = StatusInfoFg,
                                modifier = Modifier.weight(1f)
                            )
                            AnalyticsMetricCard(
                                label = "Today's Visits",
                                value = "${overviewMetrics.todaysAppointments}",
                                accentBg = MaterialTheme.colorScheme.primaryContainer,
                                accentFg = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            AnalyticsMetricCard(
                                label = "Upcoming",
                                value = "${overviewMetrics.upcomingAppointments}",
                                accentBg = StatusReadyBg,
                                accentFg = StatusReadyFg,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnalyticsMetricCard(
                                label = "Pending Prep",
                                value = "${overviewMetrics.pendingPreparations}",
                                accentBg = StatusPartialBg,
                                accentFg = StatusPartialFg,
                                modifier = Modifier.weight(1f)
                            )
                            AnalyticsMetricCard(
                                label = "Completed",
                                value = "${overviewMetrics.completedAppointments}",
                                accentBg = StatusCompletedVisitBg,
                                accentFg = StatusCompletedVisitFg,
                                modifier = Modifier.weight(1f)
                            )
                            AnalyticsMetricCard(
                                label = "Follow-Ups",
                                value = "${overviewMetrics.followUpCases}",
                                accentBg = StatusRiskBg,
                                accentFg = StatusRiskFg,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Readiness Summary Strip
                item {
                    MedicareCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("24–48h Readiness Rate", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    text = "${analytics.readyPercentWithin24h}% ready • ${analytics.highRiskCount} high-risk flagged • ${analytics.estimatedCancellationsAvoided} cancellations avoided",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = onOpenRuleEditor) {
                                Text("Admin & Charts")
                            }
                        }
                    }
                }

                // Search Bar
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search patient name, ID (MC-DEMO), code, doctor, procedure...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search patients") },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("staff_search_input")
                    )
                }

                // Filter & Sort Controls
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = statusFilter == null,
                                    onClick = { statusFilter = null },
                                    label = { Text("All (${plans.size})") }
                                )
                            }
                            items(ReadinessStatus.entries) { status ->
                                val count = plans.count { it.readinessStatus == status }
                                FilterChip(
                                    selected = statusFilter == status,
                                    onClick = { statusFilter = if (statusFilter == status) null else status },
                                    label = { Text("${status.label} ($count)") },
                                    modifier = Modifier.testTag("filter_status_${status.name}")
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Sort:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                            StaffSortOption.entries.forEach { option ->
                                FilterChip(
                                    selected = sortOption == option,
                                    onClick = { sortOption = option },
                                    label = { Text(option.label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("staff_sort_${option.name}")
                                )
                            }
                        }
                    }
                }

                if (filteredPlans.isEmpty()) {
                    item {
                        MedicareCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)) {
                            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("No matching patients", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Text("Adjust your search query or readiness filter.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                } else {
                    items(filteredPlans, key = { it.appointment.id }) { plan ->
                        StaffAppointmentCard(
                            plan = plan,
                            onOpenDetail = { onOpenPatientDetail(plan.appointment.id) },
                            onSendReminder = {
                                onSendReminder(
                                    plan.appointment.id,
                                    "Coordinator reminder sent (${plan.readinessPercent}% ready)"
                                )
                            },
                            onCallPatient = { callTargetPlan = plan }
                        )
                    }
                }
            }
        }
    }

    val callTarget = callTargetPlan
    if (callTarget != null) {
        val appt = callTarget.appointment
        AlertDialog(
            onDismissRequest = { callTargetPlan = null },
            title = { Text("Call ${appt.patientName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Phone: ${appt.patientPhone}\nLanguage: ${appt.parsedLanguage().displayName}\nProcedure: ${appt.procedureName}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (callTarget.riskFlags.isNotEmpty()) {
                        Surface(shape = RoundedCornerShape(10.dp), color = StatusRiskBg) {
                            Text(
                                text = "Talking points: ${callTarget.riskFlags.joinToString("; ") { it.reason }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusRiskFg,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSendReminder(appt.id, "Nurse phone outreach logged (${appt.patientPhone})")
                        callTargetPlan = null
                    }
                ) {
                    Text("Log Call Completed")
                }
            },
            dismissButton = {
                TextButton(onClick = { callTargetPlan = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun AnalyticsMetricCard(
    label: String,
    value: String,
    accentBg: Color,
    accentFg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = accentBg
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = accentFg
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = accentFg.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StaffAppointmentCard(
    plan: PatientPreparationPlan,
    onOpenDetail: () -> Unit,
    onSendReminder: () -> Unit,
    onCallPatient: () -> Unit
) {
    val appt = plan.appointment
    val isHighRisk = plan.readinessStatus == ReadinessStatus.AT_RISK

    MedicareCard(
        modifier = Modifier
            .testTag("staff_appt_card_${appt.accessCode}")
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenDetail),
        borderColor = if (isHighRisk) StatusRiskFg.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                InitialsAvatarCircle(
                    name = appt.patientName,
                    size = 44.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${appt.patientName} (${appt.patientAge}y${if (appt.patientGender.isNotBlank()) " • ${appt.patientGender}" else ""})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    if (appt.patientCode.isNotBlank()) {
                        Text(
                            text = "ID: ${appt.patientCode} • Pass: ${appt.accessCode}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "${appt.procedureName} • ${PreparationRuleEngine.formatDateTime(appt.appointmentEpochMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${appt.doctorName} • ${appt.department} • ${appt.parsedLanguage().displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BookingStatusBadge(status = appt.parsedBookingStatus())
                ReadinessBadge(status = plan.readinessStatus)
                ReportStatusBadge(status = appt.parsedReportStatus())
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Prep Progress",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${plan.readinessPercent}% (${plan.items.count { it.completed }}/${plan.items.size})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
                AnimatedProgressBar(
                    percent = plan.readinessPercent,
                    barColor = when (plan.readinessStatus) {
                        ReadinessStatus.READY -> StatusReadyFg
                        ReadinessStatus.AT_RISK -> StatusRiskFg
                        ReadinessStatus.PARTIALLY_READY -> MaterialTheme.colorScheme.primary
                        ReadinessStatus.NOT_OPENED -> MaterialTheme.colorScheme.outline
                    },
                    height = 7.dp
                )
            }

            plan.riskFlags.forEach { flag ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (flag.severity == RiskSeverity.CRITICAL) StatusRiskBg else StatusPartialBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = "High risk flag",
                            tint = if (flag.severity == RiskSeverity.CRITICAL) StatusRiskFg else StatusPartialFg,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = flag.reason,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (flag.severity == RiskSeverity.CRITICAL) StatusRiskFg else StatusPartialFg
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSendReminder,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("staff_remind_${appt.accessCode}"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Send Reminder", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onCallPatient,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("staff_call_${appt.accessCode}"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Call Patient", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
