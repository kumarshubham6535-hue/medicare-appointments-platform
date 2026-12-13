package com.example.ui.screens

import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.domain.AppointmentStatus
import com.example.domain.ChecklistItem
import com.example.domain.PatientLanguage
import com.example.domain.PatientPreparationPlan
import com.example.domain.PreparationRuleEngine
import com.example.domain.TimelinePhase
import com.example.ui.AiResponseState
import com.example.ui.QaMessage
import com.example.ui.components.BookingStatusBadge
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.FastingCountdownCard
import com.example.ui.components.MedicationConfirmBanner
import com.example.ui.components.PrivacyConsentFooter
import com.example.ui.components.ReadinessBadge
import com.example.ui.components.ReadinessProgressRing
import com.example.ui.components.ReportStatusBadge
import com.example.ui.components.SafetyBannerCard
import com.example.ui.components.StatusBadgePill
import com.example.ui.components.VisualBadgeTone
import com.example.ui.theme.StatusReadyBg
import com.example.ui.theme.StatusReadyFg
import com.example.ui.theme.StatusRiskBg
import com.example.ui.theme.StatusRiskFg
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientHomeScreen(
    plan: PatientPreparationPlan,
    explainTargetItem: ChecklistItem?,
    explainState: AiResponseState,
    qaHistory: List<QaMessage>,
    qaState: AiResponseState,
    onToggleItem: (String) -> Unit,
    onUploadDocument: (itemId: String, fileName: String) -> Unit,
    onChangeLanguage: (PatientLanguage) -> Unit,
    onRequestReschedule: (reason: String, slot: String) -> Unit,
    onExplainItem: (ChecklistItem, PatientLanguage) -> Unit,
    onDismissExplain: () -> Unit,
    onAskQuestion: (String, PatientLanguage) -> Unit,
    onPortalOpened: () -> Unit,
    onCancelAppointment: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val appt = plan.appointment
    val activeLang = appt.parsedLanguage()

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedPhaseFilter by remember { mutableStateOf<TimelinePhase?>(null) }
    var showRescheduleDialog by remember { mutableStateOf(false) }
    var showCancelConfirm by remember { mutableStateOf(false) }
    var uploadTargetItem by remember { mutableStateOf<ChecklistItem?>(null) }
    var speakingItemId by remember { mutableStateOf<String?>(null) }
    var ttsReady by remember { mutableStateOf(false) }

    // Real Android TextToSpeech engine for accessibility (low literacy, elderly users)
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

    LaunchedEffect(appt.id) {
        onPortalOpened()
    }

    fun speakText(id: String, text: String) {
        if (!ttsReady) return
        if (speakingItemId == id) {
            tts.stop()
            speakingItemId = null
            return
        }
        val locale = Locale.forLanguageTag(activeLang.localeTag)
        val langResult = tts.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.setLanguage(Locale.ENGLISH)
        }
        tts.setSpeechRate(0.92f)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
        speakingItemId = id
    }

    // Zero-permission Android Photo Picker for lab reports & ID upload
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = uploadTargetItem
        if (uri != null && target != null) {
            val fileName = "Photo_${uri.lastPathSegment?.takeLast(10) ?: "Upload"}.jpg"
            onUploadDocument(target.id, fileName)
        }
        uploadTargetItem = null
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = appt.patientName,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${appt.procedureName} • ${PreparationRuleEngine.formatDateTime(appt.appointmentEpochMs)}",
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
                        modifier = Modifier.testTag("patient_home_back")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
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
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.TaskAlt, contentDescription = "Timeline") },
                    label = { Text("Checklist") },
                    modifier = Modifier.testTag("patient_tab_checklist")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Rounded.NotificationsActive, contentDescription = "Reminders") },
                    label = { Text("Reminders") },
                    modifier = Modifier.testTag("patient_tab_reminders")
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Rounded.QuestionAnswer, contentDescription = "Ask PreVisit") },
                    label = { Text("Ask AI") },
                    modifier = Modifier.testTag("patient_tab_qa")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            when (selectedTab) {
                0 -> PatientChecklistTab(
                    plan = plan,
                    activeLang = activeLang,
                    selectedPhaseFilter = selectedPhaseFilter,
                    speakingItemId = speakingItemId,
                    onPhaseSelect = { selectedPhaseFilter = it },
                    onChangeLanguage = onChangeLanguage,
                    onToggleItem = onToggleItem,
                    onExplainItem = { item -> onExplainItem(item, activeLang) },
                    onSpeakItem = { item -> speakText(item.id, "${item.title}. ${item.detail}") },
                    onRequestUpload = { item -> uploadTargetItem = item },
                    onOpenReschedule = { showRescheduleDialog = true },
                    onOpenCancel = if (onCancelAppointment != null && appt.parsedBookingStatus() != AppointmentStatus.CANCELLED && appt.parsedBookingStatus() != AppointmentStatus.COMPLETED) {
                        { showCancelConfirm = true }
                    } else null
                )

                1 -> PatientRemindersTab(plan = plan)

                2 -> PatientQaTab(
                    plan = plan,
                    activeLang = activeLang,
                    qaHistory = qaHistory,
                    qaState = qaState,
                    onChangeLanguage = onChangeLanguage,
                    onAsk = { q -> onAskQuestion(q, activeLang) },
                    onSpeak = { idx, text -> speakText("qa_$idx", text) }
                )
            }
        }
    }

    if (explainTargetItem != null) {
        ExplainInstructionSheet(
            item = explainTargetItem,
            language = activeLang,
            explainState = explainState,
            onRetry = { onExplainItem(explainTargetItem, activeLang) },
            onSpeak = { text -> speakText("explain_sheet", text) },
            onDismiss = {
                tts.stop()
                speakingItemId = null
                onDismissExplain()
            }
        )
    }

    if (showRescheduleDialog) {
        RescheduleRequestDialog(
            onSubmit = { reason, slot ->
                onRequestReschedule(reason, slot)
                showRescheduleDialog = false
            },
            onDismiss = { showRescheduleDialog = false }
        )
    }

    val pendingUpload = uploadTargetItem
    if (pendingUpload != null) {
        MockDocumentUploadDialog(
            itemTitle = pendingUpload.title,
            onPickFromGallery = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onAttachSamplePdf = { sampleFile ->
                onUploadDocument(pendingUpload.id, sampleFile)
                uploadTargetItem = null
            },
            onDismiss = { uploadTargetItem = null }
        )
    }

    if (showCancelConfirm && onCancelAppointment != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            title = { Text("Cancel Appointment?") },
            text = {
                Text("Cancelling ${appt.procedureName} will release your time slot and automatically stop all upcoming reminders.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCancelAppointment()
                        showCancelConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Yes, Cancel")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirm = false }) {
                    Text("Keep Appointment")
                }
            }
        )
    }
}

@Composable
private fun PatientChecklistTab(
    plan: PatientPreparationPlan,
    activeLang: PatientLanguage,
    selectedPhaseFilter: TimelinePhase?,
    speakingItemId: String?,
    onPhaseSelect: (TimelinePhase?) -> Unit,
    onChangeLanguage: (PatientLanguage) -> Unit,
    onToggleItem: (String) -> Unit,
    onExplainItem: (ChecklistItem) -> Unit,
    onSpeakItem: (ChecklistItem) -> Unit,
    onRequestUpload: (ChecklistItem) -> Unit,
    onOpenReschedule: () -> Unit,
    onOpenCancel: (() -> Unit)? = null
) {
    val appt = plan.appointment
    val grouped = remember(plan.items, selectedPhaseFilter) {
        val visible = if (selectedPhaseFilter == null) plan.items else plan.items.filter { it.phase == selectedPhaseFilter }
        visible.groupBy { it.phase }
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SafetyBannerCard() }

        // Language Switcher Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PatientLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = activeLang == lang,
                        onClick = { onChangeLanguage(lang) },
                        label = { Text(lang.displayName, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag("lang_chip_${lang.name}")
                    )
                }
            }
        }

        // Readiness Ring + Appointment Summary Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReadinessProgressRing(
                        percent = plan.readinessPercent,
                        status = plan.readinessStatus
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BookingStatusBadge(status = appt.parsedBookingStatus())
                            ReadinessBadge(status = plan.readinessStatus)
                        }
                        Text(
                            text = appt.procedureName,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${appt.doctorName} • ${appt.department}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = listOf(appt.hospitalName.ifBlank { "DSU Hospital" }, appt.location)
                                .filter { it.isNotBlank() }
                                .joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val doneCount = plan.items.count { it.completed }
                        Text(
                            text = "$doneCount of ${plan.items.size} preparation steps confirmed",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (onOpenCancel != null) {
                            TextButton(
                                onClick = onOpenCancel,
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("Cancel Appointment", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        // Before Your Visit — Important Things to Remember
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Before Your Visit — Important Things to Remember",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = if (plan.fastingWindow.hasFasting) {
                            "• Stop food by ${plan.fastingWindow.formattedStopFood} • Water: ${plan.fastingWindow.formattedStopWater}\n• Arrive ${plan.rule.arriveEarlyMinutes} min early with ID & medical documents."
                        } else {
                            "• ${plan.fastingWindow.formattedStopFood}\n• Arrive ${plan.rule.arriveEarlyMinutes} min early with ID & any previous reports."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Post-Visit Report & Follow-Up Card (if added by authorized clinical staff)
        if (appt.followUpDateText.isNotBlank() || appt.followUpInstructions.isNotBlank() || appt.doctorNotes.isNotBlank()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f))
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
                            Text(
                                text = "Post-Visit Report & Follow-Up",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            ReportStatusBadge(status = appt.parsedReportStatus())
                        }
                        if (appt.followUpDateText.isNotBlank()) {
                            Text(
                                text = "Follow-Up Date: ${appt.followUpDateText}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (appt.followUpInstructions.isNotBlank()) {
                            Text(
                                text = appt.followUpInstructions,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (appt.doctorNotes.isNotBlank()) {
                            Text(
                                text = "Doctor's Notes: ${appt.doctorNotes}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Reschedule active alert banner if requested
        if (appt.rescheduleRequested) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StatusRiskBg,
                    border = BorderStroke(1.dp, StatusRiskFg.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Reschedule request sent to hospital staff",
                            style = MaterialTheme.typography.titleSmall,
                            color = StatusRiskFg
                        )
                        Text(
                            text = "Reason: ${appt.rescheduleReason}\nPreferred: ${appt.reschedulePreferredSlot}",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusRiskFg
                        )
                    }
                }
            }
        }

        // Fasting Countdown Card
        item { FastingCountdownCard(fastingWindow = plan.fastingWindow) }

        // Timeline Phase Filter Pills
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedPhaseFilter == null,
                        onClick = { onPhaseSelect(null) },
                        label = { Text("Full Timeline") }
                    )
                }
                items(TimelinePhase.entries) { phase ->
                    val count = plan.items.count { it.phase == phase }
                    if (count > 0) {
                        FilterChip(
                            selected = selectedPhaseFilter == phase,
                            onClick = { onPhaseSelect(if (selectedPhaseFilter == phase) null else phase) },
                            label = { Text("${phase.shortLabel} ($count)") }
                        )
                    }
                }
            }
        }

        // Timeline Grouped Expandable Checklist Items
        TimelinePhase.entries.forEach { phase ->
            val phaseItems = grouped[phase].orEmpty()
            if (phaseItems.isNotEmpty()) {
                val doneInPhase = phaseItems.count { it.completed }
                item(key = "header_${phase.name}") {
                    var expanded by remember(phase.name) { mutableStateOf(true) }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .clickable { expanded = !expanded },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${phase.label.uppercase()} ($doneInPhase/${phaseItems.size})",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Icon(
                                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (expanded) "Collapse section" else "Expand section",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        AnimatedVisibility(visible = expanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                phaseItems.forEach { item ->
                                    ChecklistItemCard(
                                        item = item,
                                        isSpeaking = speakingItemId == item.id,
                                        onToggle = { onToggleItem(item.id) },
                                        onExplain = { onExplainItem(item) },
                                        onSpeak = { onSpeakItem(item) },
                                        onUpload = { onRequestUpload(item) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Reschedule / Can't Follow CTA
        item {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = onOpenReschedule,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("patient_reschedule_button"),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, StatusRiskFg.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRiskFg)
            ) {
                Icon(Icons.Rounded.EventBusy, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "I can't follow this / need to reschedule",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        item { PrivacyConsentFooter() }
    }
}

@Composable
private fun ChecklistItemCard(
    item: ChecklistItem,
    isSpeaking: Boolean,
    onToggle: () -> Unit,
    onExplain: () -> Unit,
    onSpeak: () -> Unit,
    onUpload: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("checklist_card_${item.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (item.completed) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (item.highRisk && !item.completed) 1.5.dp else 1.dp,
            color = if (item.highRisk && !item.completed) {
                StatusRiskFg.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                CategoryIconBadge(category = item.category)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        when {
                            item.completed -> StatusBadgePill("Completed", VisualBadgeTone.COMPLETED)
                            item.requiresDoctorConfirmation || item.highRisk -> StatusBadgePill("Requires attention", VisualBadgeTone.REQUIRES_ATTENTION)
                            item.category == com.example.domain.ChecklistCategory.FASTING -> StatusBadgePill("Important", VisualBadgeTone.IMPORTANT)
                            else -> StatusBadgePill("Pending", VisualBadgeTone.PENDING)
                        }
                    }
                    Text(
                        text = item.formattedDueTime,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = item.detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Checkbox(
                    checked = item.completed,
                    onCheckedChange = { onToggle() },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("checklist_checkbox_${item.id}")
                )
            }

            if (item.requiresDoctorConfirmation) {
                MedicationConfirmBanner()
            }

            if (item.uploadedFileName != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StatusReadyBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Uploaded",
                            tint = StatusReadyFg,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Uploaded: ${item.uploadedFileName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = StatusReadyFg
                        )
                    }
                }
            }

            // Action row: Explain this (Gemini) + Listen (TTS) + Upload (if doc/lab)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onExplain,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("explain_btn_${item.id}"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Explain this", style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = onSpeak,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("tts_btn_${item.id}"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Rounded.StopCircle else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = if (isSpeaking) "Stop audio" else "Listen aloud",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isSpeaking) "Stop" else "Listen", style = MaterialTheme.typography.labelMedium)
                }

                if (item.requiresUpload) {
                    TextButton(
                        onClick = onUpload,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("upload_btn_${item.id}")
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (item.uploadedFileName != null) "Replace" else "Upload")
                    }
                }
            }
        }
    }
}

@Composable
private fun PatientRemindersTab(plan: PatientPreparationPlan) {
    LazyColumn(
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Reminder Schedule (Simulation)",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Preview of automated SMS & WhatsApp nudges scheduled for your visit. No live messages are sent in demo mode.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(plan.simulatedReminders) { reminder ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = reminder.offsetLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = reminder.channel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = if (reminder.delivered) "Simulated Sent" else "Scheduled",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (reminder.delivered) StatusReadyFg else MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text(
                        text = reminder.scheduledTimeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = reminder.messagePreview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun PatientQaTab(
    plan: PatientPreparationPlan,
    activeLang: PatientLanguage,
    qaHistory: List<QaMessage>,
    qaState: AiResponseState,
    onChangeLanguage: (PatientLanguage) -> Unit,
    onAsk: (String) -> Unit,
    onSpeak: (Int, String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    val quickPrompts = listOf(
        "When do I have to stop eating and drinking?",
        "What should I do about my medicines?",
        "What documents do I need to bring?"
    )

    Column(
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        SafetyBannerCard()
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PatientLanguage.entries.forEach { lang ->
                FilterChip(
                    selected = activeLang == lang,
                    onClick = { onChangeLanguage(lang) },
                    label = { Text(lang.displayName, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (qaHistory.isEmpty() && qaState is AiResponseState.Idle) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Ask about your preparation",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "PreVisit AI answers questions strictly from your personalized rule-engine checklist in ${activeLang.displayName}.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            quickPrompts.forEach { q ->
                                OutlinedButton(
                                    onClick = { onAsk(q) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(q, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            items(qaHistory.size) { idx ->
                val msg = qaHistory[idx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isFromPatient) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (msg.isFromPatient) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = if (msg.isFromPatient) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (msg.isFromPatient) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                            if (!msg.isFromPatient) {
                                TextButton(
                                    onClick = { onSpeak(idx, msg.text) },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Listen", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Listen", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            when (qaState) {
                is AiResponseState.Loading -> {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("PreVisit AI is checking your checklist...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                is AiResponseState.Streaming -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = qaState.text,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
                is AiResponseState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = qaState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
                else -> Unit
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask a question about your prep...") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("qa_input_field"),
                shape = RoundedCornerShape(16.dp),
                maxLines = 2
            )
            Button(
                onClick = {
                    val q = input.trim()
                    if (q.isNotEmpty()) {
                        input = ""
                        onAsk(q)
                    }
                },
                enabled = input.isNotBlank() && qaState !is AiResponseState.Loading && qaState !is AiResponseState.Streaming,
                modifier = Modifier
                    .size(52.dp)
                    .testTag("qa_send_button"),
                contentPadding = PaddingValues(0.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send question")
            }
        }
    }
}
