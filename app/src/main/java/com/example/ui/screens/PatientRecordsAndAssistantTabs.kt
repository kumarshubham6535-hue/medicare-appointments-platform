package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.MedicalReport
import com.example.domain.PatientLanguage
import com.example.domain.PatientPreparationPlan
import com.example.domain.PreparationRuleEngine
import com.example.ui.AiResponseState
import com.example.ui.QaMessage
import com.example.ui.components.MedicareCard
import com.example.ui.components.ReportStatusBadge
import com.example.ui.components.StatusBadgePill
import com.example.ui.components.VisualBadgeTone
import com.example.ui.theme.MedicareMintLight

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatientRecordsTabContent(
    reports: List<MedicalReport>,
    completedPlans: List<PatientPreparationPlan>,
    selectedCategoryFilter: String,
    onCategoryFilterChange: (String) -> Unit,
    onUploadReportClick: () -> Unit,
    onBookFollowUp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var previewReport by remember { mutableStateOf<MedicalReport?>(null) }

    val categories = listOf("All", "Lab Report", "Prescription", "Medical Document", "Diagnosis Record")
    val filteredReports = remember(reports, selectedCategoryFilter) {
        when (selectedCategoryFilter) {
            "All" -> reports
            "Medical Document" -> reports.filter {
                it.category.equals("Medical Document", ignoreCase = true) ||
                    it.category.contains("Imaging", ignoreCase = true) ||
                    it.category.contains("Scan", ignoreCase = true) ||
                    it.category.contains("Discharge", ignoreCase = true)
            }
            else -> reports.filter { it.category.equals(selectedCategoryFilter, ignoreCase = true) }
        }
    }

    LazyColumn(
        modifier = modifier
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Medical Records & Reports",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Reviewed by your care team. Medicare never auto-diagnoses.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onUploadReportClick,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("reports_tab_upload_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Upload")
                }
            }
        }

        // Category Filter Row
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { category ->
                    FilterChip(
                        selected = selectedCategoryFilter == category,
                        onClick = { onCategoryFilterChange(category) },
                        label = { Text(category) },
                        modifier = Modifier.testTag("records_filter_$category")
                    )
                }
            }
        }

        // Non-diagnostic safety card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MedicareMintLight,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HealthAndSafety,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Clinical Safety: Always discuss lab results, prescriptions, and imaging reports directly with your doctor.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Completed Visits & Follow-up Guidance
        if (completedPlans.isNotEmpty()) {
            item {
                Text(
                    text = "Doctor Follow-Up & Visit Notes",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            items(completedPlans, key = { "rec_fu_${it.appointment.id}" }) { plan ->
                val appt = plan.appointment
                MedicareCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = appt.procedureName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "${PreparationRuleEngine.formatDateOnly(appt.appointmentEpochMs)} • ${appt.doctorName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            ReportStatusBadge(appt.parsedReportStatus())
                        }
                        if (appt.followUpDateText.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Next Follow-Up: ${appt.followUpDateText}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (appt.followUpInstructions.isNotBlank()) {
                            Text(
                                text = appt.followUpInstructions,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (appt.doctorNotes.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        Icons.Rounded.Lock,
                                        contentDescription = "Read-only doctor note",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp).padding(top = 2.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Clinician Note: ${appt.doctorNotes}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = onBookFollowUp,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.MedicalServices, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Book Follow-Up Visit")
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Uploaded & Lab Records (${filteredReports.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (filteredReports.isEmpty()) {
            item {
                MedicareCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "No records in \"$selectedCategoryFilter\"",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Upload lab reports, prescriptions, or scan summaries as PDF or image files so your doctor can review them.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = onUploadReportClick) {
                            Text("Upload Medical Record")
                        }
                    }
                }
            }
        } else {
            items(filteredReports, key = { it.id }) { report ->
                MedicareRecordItemCard(
                    report = report,
                    onPreview = { previewReport = report },
                    onShare = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = if (report.fileUri.isNotBlank()) report.mimeType else "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "${report.title} — Medicare Record")
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Medicare Health Record\nTitle: ${report.title}\nCategory: ${report.category}\nFile: ${report.fileName}\nUploaded by: ${report.uploadedBy}\nStatus: ${report.parsedStatus().label}\nNotes: ${report.notes}"
                            )
                            if (report.fileUri.isNotBlank()) {
                                putExtra(Intent.EXTRA_STREAM, Uri.parse(report.fileUri))
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(shareIntent, "Share or Export Record"))
                        }
                    }
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    val activePreview = previewReport
    if (activePreview != null) {
        AlertDialog(
            onDismissRequest = { previewReport = null },
            title = { Text(activePreview.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadgePill(label = activePreview.category, tone = VisualBadgeTone.INFO)
                        ReportStatusBadge(activePreview.parsedStatus())
                    }
                    HorizontalDivider()
                    Text("File: ${activePreview.fileName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "Uploaded: ${PreparationRuleEngine.formatDateTime(activePreview.uploadedEpochMs)} • By ${activePreview.uploadedBy}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (activePreview.notes.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        ) {
                            Text(
                                text = activePreview.notes,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    if (activePreview.fileUri.isNotBlank()) {
                        Button(
                            onClick = {
                                runCatching {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(activePreview.fileUri)).apply {
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(intent)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open File in Device Viewer")
                        }
                    } else {
                        Text(
                            text = "Hospital laboratory summary verified in your Medicare records. Use Share / Export to save a copy.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { previewReport = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun MedicareRecordItemCard(
    report: MedicalReport,
    onPreview: () -> Unit,
    onShare: () -> Unit
) {
    MedicareCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = report.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${report.category} • ${PreparationRuleEngine.formatDateOnly(report.uploadedEpochMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                ReportStatusBadge(report.parsedStatus())
            }
            Text(
                text = "${report.fileName} • Uploaded by ${report.uploadedBy}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (report.notes.isNotBlank()) {
                Text(
                    text = report.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPreview,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Preview")
                }
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share or download record", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatientAssistantTabContent(
    selectedLanguage: PatientLanguage,
    onLanguageChange: (PatientLanguage) -> Unit,
    qaHistory: List<QaMessage>,
    qaState: AiResponseState,
    speakingMessageId: String?,
    onAskQuestion: (String, PatientLanguage) -> Unit,
    onSpeakText: (id: String, text: String, lang: PatientLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }
    val suggestedQuestions = listOf(
        "How should I prepare for my appointment?",
        "What documents should I bring?",
        "What does fasting mean?",
        "How can I reschedule my appointment?",
        "Where can I find my medical reports?"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Header + Language Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Medicare AI Assistant",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Medicare AI Assistant",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Preparation, documents & clinic guidance",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Disclaimer Banner
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f))
        ) {
            Text(
                text = stringResource(R.string.ai_firebase_notice),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }

        Spacer(Modifier.height(8.dp))

        // Language chips
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PatientLanguage.entries.forEach { lang ->
                FilterChip(
                    selected = selectedLanguage == lang,
                    onClick = { onLanguageChange(lang) },
                    label = { Text(lang.displayName, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("assistant_lang_${lang.name}")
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
                    MedicareCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Suggested Questions",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Tap a quick topic below or ask your own question in ${selectedLanguage.displayName}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                suggestedQuestions.forEachIndexed { idx, q ->
                                    OutlinedButton(
                                        onClick = { onAskQuestion(q, selectedLanguage) },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.testTag("assistant_faq_$idx")
                                    ) {
                                        Text(q, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            items(qaHistory.size) { idx ->
                val msg = qaHistory[idx]
                val msgId = "dash_qa_$idx"
                val isSpeaking = speakingMessageId == msgId
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isFromPatient) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (msg.isFromPatient) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = if (msg.isFromPatient) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.widthIn(max = 330.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (msg.isFromPatient) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                            if (!msg.isFromPatient) {
                                Spacer(Modifier.height(4.dp))
                                TextButton(
                                    onClick = { onSpeakText(msgId, msg.text, selectedLanguage) },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isSpeaking) Icons.Rounded.StopCircle else Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = if (isSpeaking) "Stop audio" else "Listen aloud",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isSpeaking) "Stop" else "Listen", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            when (qaState) {
                is AiResponseState.Loading -> {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Medicare Assistant is preparing your answer...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                is AiResponseState.Streaming -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = qaState.text,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp)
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
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Ask Medicare Assistant...") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("assistant_input_field"),
                shape = RoundedCornerShape(16.dp),
                maxLines = 2
            )
            Button(
                onClick = {
                    val clean = inputText.trim()
                    if (clean.isNotEmpty()) {
                        inputText = ""
                        onAskQuestion(clean, selectedLanguage)
                    }
                },
                modifier = Modifier
                    .size(52.dp)
                    .testTag("assistant_send_button"),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send question")
            }
        }
    }
}
