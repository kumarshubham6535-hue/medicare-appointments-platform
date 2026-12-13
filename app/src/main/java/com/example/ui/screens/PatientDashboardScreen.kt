package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bloodtype
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.AppointmentSlot
import com.example.domain.AppointmentStatus
import com.example.domain.DemoPatientScenario
import com.example.domain.MedicalReport
import com.example.domain.PatientDashboardSummary
import com.example.domain.PatientLanguage
import com.example.domain.PatientPreparationPlan
import com.example.domain.PatientProfile
import com.example.domain.PreparationRuleEngine
import com.example.domain.SmartNotificationItem
import com.example.ui.AiResponseState
import com.example.ui.QaMessage
import com.example.ui.components.AnimatedProgressBar
import com.example.ui.components.BookingStatusBadge
import com.example.ui.components.InitialsAvatarCircle
import com.example.ui.components.MedicareCard
import com.example.ui.components.ReadinessBadge
import com.example.ui.components.ReadinessProgressRing
import com.example.ui.components.ReportStatusBadge
import com.example.ui.components.SafetyBannerCard
import com.example.ui.theme.HeroCaptionTint
import com.example.ui.theme.HeroSubtitleTint
import com.example.ui.theme.MedicareBlueAccent
import com.example.ui.theme.MedicareTealDeep
import com.example.ui.theme.StatusPartialFg
import com.example.ui.theme.StatusReadyFg
import com.example.ui.theme.StatusRiskFg
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PatientDashboardScreen(
    profile: PatientProfile,
    summary: PatientDashboardSummary,
    plans: List<PatientPreparationPlan>,
    reports: List<MedicalReport>,
    slots: List<AppointmentSlot>,
    smartNotifications: List<SmartNotificationItem>,
    qaHistory: List<QaMessage> = emptyList(),
    qaState: AiResponseState = AiResponseState.Idle,
    demoShowcase: List<DemoPatientScenario> = emptyList(),
    onAskAssistantQuestion: (String, PatientLanguage) -> Unit = { _, _ -> },
    onBookNewAppointment: () -> Unit,
    onOpenPreparationGuide: (String) -> Unit,
    onOpenAccessCodeVerify: () -> Unit,
    onSaveProfile: (PatientProfile) -> Unit,
    onUploadMedicalReport: (MedicalReport) -> Unit,
    onCancelAppointment: (appointmentId: String, slotId: String?) -> Unit,
    onRescheduleToSlot: (appointmentId: String, oldSlotId: String?, newSlot: AppointmentSlot) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var appointmentFilter by remember { mutableStateOf("All") }
    var recordsFilter by remember { mutableStateOf("All") }

    var pendingCancelPlan by remember { mutableStateOf<PatientPreparationPlan?>(null) }
    var pendingReschedulePlan by remember { mutableStateOf<PatientPreparationPlan?>(null) }
    var detailPlan by remember { mutableStateOf<PatientPreparationPlan?>(null) }
    var showContactHospitalDialog by remember { mutableStateOf(false) }

    var showUploadDialog by remember { mutableStateOf(false) }
    var pickedFileName by remember { mutableStateOf("") }
    var pickedMimeType by remember { mutableStateOf("application/pdf") }
    var pickedFileUri by remember { mutableStateOf("") }
    var reportTitle by remember { mutableStateOf("") }
    var reportCategory by remember { mutableStateOf("Lab Report") }

    var assistantLang by remember(profile.preferredLanguage) {
        val initial = PatientLanguage.entries.firstOrNull {
            it.displayName.equals(profile.preferredLanguage, ignoreCase = true)
        } ?: PatientLanguage.ENGLISH
        mutableStateOf(initial)
    }

    // TextToSpeech engine for AI Assistant playback
    var speakingId by remember { mutableStateOf<String?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            ttsReady = (status == TextToSpeech.SUCCESS)
        }
        engine
    }
    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    fun speakMessage(id: String, text: String, lang: PatientLanguage) {
        if (!ttsReady) return
        if (speakingId == id) {
            tts.stop()
            speakingId = null
            return
        }
        val locale = Locale.forLanguageTag(lang.localeTag)
        val res = tts.setLanguage(locale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.setLanguage(Locale.ENGLISH)
        }
        tts.setSpeechRate(0.94f)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
        speakingId = id
    }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            var resolvedName = "Medical_Report.pdf"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) {
                    resolvedName = cursor.getString(idx) ?: resolvedName
                }
            }
            pickedFileName = resolvedName
            pickedMimeType = context.contentResolver.getType(uri) ?: "application/pdf"
            pickedFileUri = uri.toString()
            if (reportTitle.isBlank()) {
                reportTitle = resolvedName.substringBeforeLast(".")
            }
        }
    }

    val upcomingPlans = remember(plans) {
        plans.filter {
            val st = it.appointment.parsedBookingStatus()
            st != AppointmentStatus.CANCELLED && st != AppointmentStatus.COMPLETED
        }.sortedBy { it.appointment.appointmentEpochMs }
    }
    val completedPlans = remember(plans) {
        plans.filter { it.appointment.parsedBookingStatus() == AppointmentStatus.COMPLETED }
            .sortedByDescending { it.appointment.appointmentEpochMs }
    }
    val heroPlan = upcomingPlans.firstOrNull()

    val navItems = listOf(
        Triple("Home", Icons.Rounded.Home, "patient_tab_0"),
        Triple("Appointments", Icons.Rounded.EventAvailable, "patient_tab_1"),
        Triple("Records", Icons.Rounded.FolderShared, "patient_tab_2"),
        Triple("Assistant", Icons.Rounded.AutoAwesome, "patient_tab_3"),
        Triple("Profile", Icons.Rounded.Person, "patient_tab_4")
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Medicare • DSU Hospital",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Patient Health & Care Hub",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            tts.stop()
                            onBack()
                        },
                        modifier = Modifier.testTag("patient_dashboard_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenAccessCodeVerify,
                        modifier = Modifier.testTag("open_qr_verify_button")
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = "Verify with Pass Code or DOB")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                navItems.forEachIndexed { idx, (label, icon, tag) ->
                    NavigationBarItem(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.testTag(tag)
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize()
            ) {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
                    },
                    label = "patient_hub_tabs"
                ) { tabIdx ->
                    when (tabIdx) {
                        0 -> {
                            // HOME TAB
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                contentPadding = PaddingValues(vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // Personalized Greeting Hero
                                item {
                                    PatientGreetingCard(
                                        profile = profile,
                                        onOpenProfile = { selectedTab = 4 }
                                    )
                                }

                                // Hero Upcoming Appointment Card
                                item {
                                    if (heroPlan != null) {
                                        UpcomingHeroAppointmentCard(
                                            plan = heroPlan,
                                            onOpenPrep = { onOpenPreparationGuide(heroPlan.appointment.id) },
                                            onReschedule = { pendingReschedulePlan = heroPlan }
                                        )
                                    } else {
                                        EmptyStateCard(
                                            title = "No upcoming appointment scheduled",
                                            subtitle = "Book your next consultation or lab visit to receive automatic fasting & preparation reminders.",
                                            ctaLabel = "Book Appointment",
                                            onCta = onBookNewAppointment
                                        )
                                    }
                                }

                                // Quick Actions (6 actions in 2x3 clean rounded grid)
                                item {
                                    Text(
                                        text = "Quick Actions",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            QuickActionTile(
                                                title = "Book Appointment",
                                                icon = Icons.Rounded.Add,
                                                accent = MaterialTheme.colorScheme.primary,
                                                tag = "qa_book_appointment",
                                                modifier = Modifier.weight(1f),
                                                onClick = onBookNewAppointment
                                            )
                                            QuickActionTile(
                                                title = "My Appointments",
                                                icon = Icons.Rounded.CalendarMonth,
                                                accent = MaterialTheme.colorScheme.secondary,
                                                tag = "qa_my_appointments",
                                                modifier = Modifier.weight(1f),
                                                onClick = { selectedTab = 1 }
                                            )
                                            QuickActionTile(
                                                title = "Medical Records",
                                                icon = Icons.Rounded.FolderShared,
                                                accent = MaterialTheme.colorScheme.primary,
                                                tag = "qa_medical_records",
                                                modifier = Modifier.weight(1f),
                                                onClick = {
                                                    recordsFilter = "All"
                                                    selectedTab = 2
                                                }
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            QuickActionTile(
                                                title = "Prescriptions",
                                                icon = Icons.Rounded.Medication,
                                                accent = MaterialTheme.colorScheme.secondary,
                                                tag = "qa_prescriptions",
                                                modifier = Modifier.weight(1f),
                                                onClick = {
                                                    recordsFilter = "Prescription"
                                                    selectedTab = 2
                                                }
                                            )
                                            QuickActionTile(
                                                title = "My Reports",
                                                icon = Icons.Rounded.Science,
                                                accent = StatusReadyFg,
                                                tag = "qa_my_reports",
                                                modifier = Modifier.weight(1f),
                                                onClick = {
                                                    recordsFilter = "Lab Report"
                                                    selectedTab = 2
                                                }
                                            )
                                            QuickActionTile(
                                                title = "Contact Hospital",
                                                icon = Icons.Rounded.Call,
                                                accent = StatusPartialFg,
                                                tag = "qa_contact_hospital",
                                                modifier = Modifier.weight(1f),
                                                onClick = { showContactHospitalDialog = true }
                                            )
                                        }
                                    }
                                }

                                // Summary KPI Row
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        DashboardKpiCard(
                                            label = "Upcoming",
                                            value = summary.upcomingAppointments.toString(),
                                            accent = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        DashboardKpiCard(
                                            label = "Completed",
                                            value = summary.completedTests.toString(),
                                            accent = StatusReadyFg,
                                            modifier = Modifier.weight(1f)
                                        )
                                        DashboardKpiCard(
                                            label = "Pending Reports",
                                            value = summary.pendingReports.toString(),
                                            accent = StatusPartialFg,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                // Health Overview Card
                                item {
                                    HealthOverviewSummaryCard(
                                        profile = profile,
                                        onViewFullProfile = { selectedTab = 4 }
                                    )
                                }

                                item { SafetyBannerCard() }

                                // Recent Activity Feed
                                item {
                                    SectionHeaderRow(
                                        title = "Recent Activity & Reminders",
                                        actionLabel = "All Visits",
                                        onAction = { selectedTab = 1 }
                                    )
                                }
                                if (smartNotifications.isEmpty() && reports.isEmpty()) {
                                    item {
                                        Text(
                                            text = "No recent notifications or uploaded reports yet.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    items(smartNotifications.take(2), key = { "home_n_${it.id}" }) { notif ->
                                        SmartNotificationCard(notif)
                                    }
                                    items(reports.take(2), key = { "home_r_${it.id}" }) { report ->
                                        RecentActivityReportRow(
                                            report = report,
                                            onClick = {
                                                recordsFilter = "All"
                                                selectedTab = 2
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        1 -> {
                            // APPOINTMENTS TAB (with status filters, timeline status, reschedule, cancel & reminders)
                            val filters = listOf("All", "Upcoming", "Confirmed", "Pending", "Completed", "Cancelled")
                            val filteredPlans = remember(plans, appointmentFilter) {
                                val sorted = plans.sortedByDescending { it.appointment.appointmentEpochMs }
                                when (appointmentFilter) {
                                    "Upcoming" -> sorted.filter {
                                        val st = it.appointment.parsedBookingStatus()
                                        st != AppointmentStatus.CANCELLED && st != AppointmentStatus.COMPLETED
                                    }
                                    "Confirmed" -> sorted.filter { it.appointment.parsedBookingStatus() == AppointmentStatus.CONFIRMED }
                                    "Pending" -> sorted.filter { it.appointment.parsedBookingStatus() == AppointmentStatus.PENDING }
                                    "Completed" -> sorted.filter { it.appointment.parsedBookingStatus() == AppointmentStatus.COMPLETED }
                                    "Cancelled" -> sorted.filter { it.appointment.parsedBookingStatus() == AppointmentStatus.CANCELLED }
                                    else -> sorted
                                }
                            }

                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                contentPadding = PaddingValues(vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "My Appointments (${filteredPlans.size})",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Button(
                                            onClick = onBookNewAppointment,
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("appointments_tab_book_button"),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Book")
                                        }
                                    }
                                }

                                item {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(filters) { f ->
                                            FilterChip(
                                                selected = appointmentFilter == f,
                                                onClick = { appointmentFilter = f },
                                                label = { Text(f) },
                                                modifier = Modifier.testTag("appt_filter_$f")
                                            )
                                        }
                                    }
                                }

                                if (filteredPlans.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            title = "No appointments in \"$appointmentFilter\"",
                                            subtitle = "Try another filter or book a new appointment slot.",
                                            ctaLabel = "Book New Appointment",
                                            onCta = onBookNewAppointment
                                        )
                                    }
                                } else {
                                    items(filteredPlans, key = { it.appointment.id }) { plan ->
                                        PatientAppointmentCard(
                                            plan = plan,
                                            onOpenDetails = { detailPlan = plan },
                                            onOpenPrep = { onOpenPreparationGuide(plan.appointment.id) },
                                            onReschedule = { pendingReschedulePlan = plan },
                                            onCancel = { pendingCancelPlan = plan }
                                        )
                                    }
                                }

                                // Smart Reminders & Notification Channels inside Appointments Hub
                                item {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Smart Reminders & Alerts (${smartNotifications.size})",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                                item {
                                    NotificationPreferencesCard(
                                        profile = profile,
                                        onUpdatePrefs = { inApp, push, sms, email ->
                                            onSaveProfile(
                                                profile.copy(
                                                    notifyInApp = inApp,
                                                    notifyPush = push,
                                                    notifySms = sms,
                                                    notifyEmail = email
                                                )
                                            )
                                        }
                                    )
                                }
                                items(smartNotifications.take(6), key = { "appt_n_${it.id}" }) { notif ->
                                    SmartNotificationCard(notif)
                                }
                            }
                        }

                        2 -> {
                            // RECORDS TAB
                            PatientRecordsTabContent(
                                reports = reports,
                                completedPlans = completedPlans,
                                selectedCategoryFilter = recordsFilter,
                                onCategoryFilterChange = { recordsFilter = it },
                                onUploadReportClick = { showUploadDialog = true },
                                onBookFollowUp = onBookNewAppointment
                            )
                        }

                        3 -> {
                            // AI ASSISTANT TAB
                            PatientAssistantTabContent(
                                selectedLanguage = assistantLang,
                                onLanguageChange = { assistantLang = it },
                                qaHistory = qaHistory,
                                qaState = qaState,
                                speakingMessageId = speakingId,
                                onAskQuestion = onAskAssistantQuestion,
                                onSpeakText = { id, text, lang -> speakMessage(id, text, lang) }
                            )
                        }

                        4 -> {
                            // PROFILE TAB
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                contentPadding = PaddingValues(vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                item {
                                    PatientProfileTabContent(
                                        profile = profile,
                                        reports = reports,
                                        nextAppointmentLabel = heroPlan?.let {
                                            "${it.appointment.procedureName} • ${PreparationRuleEngine.formatDateTime(it.appointment.appointmentEpochMs)}"
                                        }.orEmpty(),
                                        demoShowcase = demoShowcase,
                                        onSaveProfile = onSaveProfile,
                                        onUploadReportClick = { showUploadDialog = true }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Appointment Details Dialog
    val inspectPlan = detailPlan
    if (inspectPlan != null) {
        val appt = inspectPlan.appointment
        AlertDialog(
            onDismissRequest = { detailPlan = null },
            title = { Text(appt.procedureName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BookingStatusBadge(appt.parsedBookingStatus())
                        ReadinessBadge(inspectPlan.readinessStatus)
                    }
                    HorizontalDivider()
                    Text("Patient: ${appt.patientName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text("Doctor: ${appt.doctorName} (${appt.department})", style = MaterialTheme.typography.bodySmall)
                    Text("Hospital: ${appt.hospitalName.ifBlank { "DSU Hospital" }}", style = MaterialTheme.typography.bodySmall)
                    Text("Location: ${appt.location.ifBlank { appt.department }}", style = MaterialTheme.typography.bodySmall)
                    Text("Time: ${PreparationRuleEngine.formatDateTime(appt.appointmentEpochMs)}", style = MaterialTheme.typography.bodySmall)
                    Text("Access Code: ${appt.accessCode}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Prep Progress: ${inspectPlan.readinessPercent}% • ${inspectPlan.fastingWindow.formattedStopFood}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (appt.notes.isNotBlank()) {
                        Text("Notes: ${appt.notes}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        detailPlan = null
                        onOpenPreparationGuide(appt.id)
                    }
                ) {
                    Text("Open Prep Checklist")
                }
            },
            dismissButton = {
                TextButton(onClick = { detailPlan = null }) {
                    Text("Close")
                }
            }
        )
    }

    // Contact Hospital Dialog
    if (showContactHospitalDialog) {
        AlertDialog(
            onDismissRequest = { showContactHospitalDialog = false },
            title = { Text("Contact DSU Hospital Desk") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "DSU Hospital & Medicare Care Coordination",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text("24x7 Care Helpline: +91 80 4909 2999", style = MaterialTheme.typography.bodyMedium)
                    Text("Emergency & Triage: +91 80 4909 2911", style = MaterialTheme.typography.bodyMedium)
                    Text("Care Desk Email: care@dsuhospital.example.org", style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "Main Campus: Harohalli / Kudlu Gate, Bengaluru • Tower A Reception",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        runCatching {
                            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+918049092999"))
                            context.startActivity(dialIntent)
                        }
                        showContactHospitalDialog = false
                    }
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Call Helpline")
                }
            },
            dismissButton = {
                TextButton(onClick = { showContactHospitalDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    // Cancel Confirmation Dialog
    val cancelTarget = pendingCancelPlan
    if (cancelTarget != null) {
        AlertDialog(
            onDismissRequest = { pendingCancelPlan = null },
            title = { Text("Cancel Appointment?") },
            text = {
                Text(
                    "Cancel ${cancelTarget.appointment.procedureName} on ${PreparationRuleEngine.formatDateTime(cancelTarget.appointment.appointmentEpochMs)}? Your slot will be released and scheduled reminders will stop automatically."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCancelAppointment(cancelTarget.appointment.id, cancelTarget.appointment.slotId)
                        pendingCancelPlan = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_cancel_appointment_button")
                ) {
                    Text("Cancel Appointment")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingCancelPlan = null }) {
                    Text("Keep Appointment")
                }
            }
        )
    }

    // Reschedule to Available Slot Dialog
    val rescheduleTarget = pendingReschedulePlan
    if (rescheduleTarget != null) {
        val openSlots = slots.filter { !it.booked }
        AlertDialog(
            onDismissRequest = { pendingReschedulePlan = null },
            title = { Text("Reschedule to an Open Slot") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Choose a new available slot for ${rescheduleTarget.appointment.procedureName}:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (openSlots.isEmpty()) {
                        Text(
                            text = "No open slots available right now. Please contact DSU Hospital reception.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        openSlots.take(6).forEach { slot ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onRescheduleToSlot(
                                            rescheduleTarget.appointment.id,
                                            rescheduleTarget.appointment.slotId,
                                            slot
                                        )
                                        pendingReschedulePlan = null
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "${slot.dateLabel} • ${slot.timeLabel}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "${slot.doctorName} (${slot.department}) • ${slot.hospitalName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pendingReschedulePlan = null }) {
                    Text("Close")
                }
            }
        )
    }

    // Upload Medical Report Dialog
    if (showUploadDialog) {
        val categories = listOf("Lab Report", "Prescription", "Medical Document", "Diagnosis Record")
        AlertDialog(
            onDismissRequest = { showUploadDialog = false },
            title = { Text("Upload Medical Record (PDF / Image)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = reportTitle,
                        onValueChange = { reportTitle = it },
                        label = { Text("Record Title *") },
                        placeholder = { Text("e.g., Fasting Lipid Profile - Dec") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("upload_report_title_input")
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = reportCategory == cat,
                                onClick = { reportCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            documentPicker.launch(arrayOf("application/pdf", "image/*"))
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_report_file_button")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (pickedFileName.isBlank()) "Choose PDF or Image File" else pickedFileName)
                    }
                    Text(
                        text = "Your uploaded record is stored securely for your care team. Always review results with your doctor.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalTitle = reportTitle.trim().ifBlank { "Patient Uploaded Record" }
                        val finalFile = pickedFileName.ifBlank { "${finalTitle.replace(" ", "_")}.pdf" }
                        onUploadMedicalReport(
                            MedicalReport(
                                appointmentId = upcomingPlans.firstOrNull()?.appointment?.id.orEmpty(),
                                title = finalTitle,
                                category = reportCategory,
                                fileName = finalFile,
                                mimeType = pickedMimeType,
                                fileUri = pickedFileUri,
                                status = "AVAILABLE",
                                uploadedBy = "Patient Upload",
                                uploadedEpochMs = System.currentTimeMillis(),
                                notes = "Uploaded by patient via Medicare Hub."
                            )
                        )
                        reportTitle = ""
                        pickedFileName = ""
                        pickedFileUri = ""
                        showUploadDialog = false
                    },
                    modifier = Modifier.testTag("confirm_upload_report_button")
                ) {
                    Text("Save Record")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUploadDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun PatientGreetingCard(
    profile: PatientProfile,
    onOpenProfile: () -> Unit
) {
    val firstName = profile.fullName.trim().ifBlank { "Patient" }
    MedicareCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.clickable(onClick = onOpenProfile)) {
                if (profile.photoUri.isNotBlank()) {
                    AsyncImage(
                        model = profile.photoUri,
                        contentDescription = "Patient profile photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                    )
                } else {
                    InitialsAvatarCircle(name = firstName, size = 56.dp)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Hello, $firstName!",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Stay on track with your appointments, pre-visit prep & health records.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (profile.patientCode.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "ID: ${profile.patientCode} • Profile ${profile.completionPercent()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpcomingHeroAppointmentCard(
    plan: PatientPreparationPlan,
    onOpenPrep: () -> Unit,
    onReschedule: () -> Unit
) {
    val appt = plan.appointment
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_upcoming_appt_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(MedicareTealDeep, MedicareBlueAccent)
                    )
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "UPCOMING APPOINTMENT",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = HeroCaptionTint
                    )
                    BookingStatusBadge(appt.parsedBookingStatus())
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = appt.procedureName,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "${appt.doctorName} • ${appt.department}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = HeroSubtitleTint
                        )
                        Text(
                            text = "${PreparationRuleEngine.formatDateTime(appt.appointmentEpochMs)} • ${appt.hospitalName.ifBlank { "DSU Hospital" }}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.16f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${plan.readinessPercent}%",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "Prep Ready",
                                style = MaterialTheme.typography.labelSmall,
                                color = HeroCaptionTint
                            )
                        }
                    }
                }

                AnimatedProgressBar(
                    percent = plan.readinessPercent,
                    barColor = Color.White,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    height = 7.dp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenPrep,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = MedicareTealDeep
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("hero_open_prep_button")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Before Your Visit", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onReschedule,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.EventRepeat, contentDescription = "Reschedule appointment", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .testTag(tag)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HealthOverviewSummaryCard(
    profile: PatientProfile,
    onViewFullProfile: () -> Unit
) {
    MedicareCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Bloodtype,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Health Overview",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                TextButton(onClick = onViewFullProfile) {
                    Text("Full Profile")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniVitalChip("Blood", profile.bloodGroup.ifBlank { "—" }, Modifier.weight(1f))
                MiniVitalChip("Height", if (profile.heightCm > 0) "${profile.heightCm.toInt()}cm" else "—", Modifier.weight(1f))
                MiniVitalChip("Weight", if (profile.weightKg > 0) "${profile.weightKg.toInt()}kg" else "—", Modifier.weight(1f))
                MiniVitalChip("BMI", profile.bmiFormatted(), Modifier.weight(1f))
            }
            HorizontalDivider()
            Text(
                text = "Allergies: ${profile.knownAllergies.ifBlank { "None reported" }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Current Meds: ${profile.currentMedications.joinToString(", ").ifBlank { "None recorded" }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MiniVitalChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun RecentActivityReportRow(
    report: MedicalReport,
    onClick: () -> Unit
) {
    MedicareCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(report.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    Text(
                        text = "${report.category} • ${PreparationRuleEngine.formatDateOnly(report.uploadedEpochMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            ReportStatusBadge(report.parsedStatus())
        }
    }
}

@Composable
private fun DashboardKpiCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    MedicareCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
        TextButton(onClick = onAction) {
            Text(actionLabel)
        }
    }
}

@Composable
private fun PatientAppointmentCard(
    plan: PatientPreparationPlan,
    onOpenDetails: () -> Unit,
    onOpenPrep: () -> Unit,
    onReschedule: () -> Unit,
    onCancel: () -> Unit
) {
    val appt = plan.appointment
    val bookingStatus = appt.parsedBookingStatus()
    val statusDotColor = when (bookingStatus) {
        AppointmentStatus.CONFIRMED -> StatusReadyFg
        AppointmentStatus.PENDING -> StatusPartialFg
        AppointmentStatus.RESCHEDULED -> MaterialTheme.colorScheme.secondary
        AppointmentStatus.COMPLETED -> MaterialTheme.colorScheme.primary
        AppointmentStatus.CANCELLED -> StatusRiskFg
    }

    MedicareCard(
        modifier = Modifier.testTag("dashboard_appt_card_${appt.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(statusDotColor)
                    )
                    BookingStatusBadge(bookingStatus)
                }
                ReadinessBadge(plan.readinessStatus)
            }
            Text(
                text = appt.procedureName,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = "${appt.doctorName} • ${appt.department} • ${appt.hospitalName.ifBlank { "DSU Hospital" }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${PreparationRuleEngine.formatDateTime(appt.appointmentEpochMs)} • Code ${appt.accessCode}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (appt.location.isNotBlank()) {
                Text(
                    text = "Location: ${appt.location}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (bookingStatus != AppointmentStatus.CANCELLED && bookingStatus != AppointmentStatus.COMPLETED) {
                AnimatedProgressBar(percent = plan.readinessPercent, height = 6.dp)
                if (plan.fastingWindow.hasFasting) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    ) {
                        Text(
                            text = "Prep Alert: Stop eating by ${plan.fastingWindow.formattedStopFood} (${plan.readinessPercent}% ready)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenPrep,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_prep_guide_${appt.id}"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Before Your Visit")
                }
                OutlinedButton(
                    onClick = onOpenDetails,
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Details")
                }
                if (bookingStatus != AppointmentStatus.CANCELLED && bookingStatus != AppointmentStatus.COMPLETED) {
                    OutlinedButton(
                        onClick = onReschedule,
                        modifier = Modifier.height(48.dp).testTag("reschedule_slot_${appt.id}"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.EventRepeat, contentDescription = "Reschedule", modifier = Modifier.size(16.dp))
                    }
                    OutlinedButton(
                        onClick = onCancel,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.height(48.dp).testTag("cancel_appt_${appt.id}"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Cancel, contentDescription = "Cancel appointment", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationPreferencesCard(
    profile: PatientProfile,
    onUpdatePrefs: (inApp: Boolean, push: Boolean, sms: Boolean, email: Boolean) -> Unit
) {
    MedicareCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Notification Channel Preferences",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
            HorizontalDivider()
            ChannelSwitchRow("In-App Notifications", profile.notifyInApp, "pref_in_app") {
                onUpdatePrefs(it, profile.notifyPush, profile.notifySms, profile.notifyEmail)
            }
            ChannelSwitchRow("Push Notifications", profile.notifyPush, "pref_push") {
                onUpdatePrefs(profile.notifyInApp, it, profile.notifySms, profile.notifyEmail)
            }
            ChannelSwitchRow("SMS Alerts", profile.notifySms, "pref_sms") {
                onUpdatePrefs(profile.notifyInApp, profile.notifyPush, it, profile.notifyEmail)
            }
            ChannelSwitchRow("Email Reminders", profile.notifyEmail, "pref_email") {
                onUpdatePrefs(profile.notifyInApp, profile.notifyPush, profile.notifySms, it)
            }
        }
    }
}

@Composable
private fun ChannelSwitchRow(
    label: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun SmartNotificationCard(item: SmartNotificationItem) {
    MedicareCard(
        containerColor = if (item.isFollowUp) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
        }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = item.stageLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = item.scheduledTimeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "${item.appointmentTitle} — ${item.title}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = item.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Channels: ${item.channels.joinToString(", ")} • ${if (item.sent) "Sent" else "Scheduled"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun EmptyStateCard(
    title: String,
    subtitle: String,
    ctaLabel: String,
    onCta: () -> Unit
) {
    MedicareCard(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(
                onClick = onCta,
                modifier = Modifier.height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(ctaLabel)
            }
        }
    }
}
