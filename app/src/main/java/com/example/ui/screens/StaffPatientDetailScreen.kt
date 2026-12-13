package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MedicalInformation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AppointmentStatus
import com.example.domain.MedicalReport
import com.example.domain.PatientPreparationPlan
import com.example.domain.PatientProfile
import com.example.domain.PreparationRuleEngine
import com.example.domain.ReportStatus
import com.example.ui.components.BookingStatusBadge
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.InitialsAvatarCircle
import com.example.ui.components.MedicareCard
import com.example.ui.components.ReadinessBadge
import com.example.ui.components.ReadinessProgressRing
import com.example.ui.components.ReportStatusBadge
import com.example.ui.theme.StatusPartialBg
import com.example.ui.theme.StatusPartialFg
import com.example.ui.theme.StatusReadyBg
import com.example.ui.theme.StatusReadyFg
import com.example.ui.theme.StatusRiskBg
import com.example.ui.theme.StatusRiskFg

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StaffPatientDetailScreen(
    plan: PatientPreparationPlan,
    patientProfile: PatientProfile = PatientProfile(),
    reports: List<MedicalReport> = emptyList(),
    onSendReminder: (String) -> Unit,
    onUpdateStaffRecord: (
        bookingStatus: String,
        reportStatus: String,
        followUpDateText: String,
        followUpInstructions: String,
        doctorNotes: String
    ) -> Unit = { _, _, _, _, _ -> },
    onUpdateStaffPatientMedicalProfile: (PatientProfile) -> Unit = {},
    onPublishReport: (MedicalReport) -> Unit = {},
    onPreviewAsPatient: () -> Unit,
    onBack: () -> Unit
) {
    val appt = plan.appointment
    var selectedBookingStatus by remember(appt) { mutableStateOf(appt.parsedBookingStatus()) }
    var selectedReportStatus by remember(appt) { mutableStateOf(appt.parsedReportStatus()) }
    var followUpDate by remember(appt) { mutableStateOf(appt.followUpDateText) }
    var followUpInstructions by remember(appt) { mutableStateOf(appt.followUpInstructions) }
    var doctorNotes by remember(appt) { mutableStateOf(appt.doctorNotes) }
    var newReportTitle by remember { mutableStateOf("") }
    var showMedicalEditDialog by remember { mutableStateOf(false) }

    val linkedReports = remember(reports, appt.id) {
        val exact = reports.filter { it.appointmentId == appt.id }
        exact.ifEmpty { reports }
    }

    val isProfileMatched = patientProfile.patientCode.isNotBlank() &&
        patientProfile.patientCode.equals(appt.patientCode, ignoreCase = true)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(appt.patientName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(
                            text = "${appt.patientCode.ifBlank { appt.accessCode }} • ${appt.procedureName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("staff_detail_back")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 780.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Section 4 (Hero Header): Current Appointment & Readiness Ring
                item {
                    MedicareCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ReadinessProgressRing(
                                    percent = plan.readinessPercent,
                                    status = plan.readinessStatus
                                )
                                Spacer(Modifier.width(16.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        BookingStatusBadge(status = appt.parsedBookingStatus())
                                        ReadinessBadge(status = plan.readinessStatus)
                                    }
                                    Text(appt.procedureName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        text = PreparationRuleEngine.formatDateTime(appt.appointmentEpochMs),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${appt.doctorName} • ${appt.department} • ${appt.hospitalName.ifBlank { "DSU Hospital" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onSendReminder("Coordinator direct reminder sent for pending items") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("detail_send_reminder"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Send Reminder")
                                }
                                OutlinedButton(
                                    onClick = onPreviewAsPatient,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("detail_preview_patient"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Patient View")
                                }
                            }
                        }
                    }
                }

                // Section 1: Personal Details
                item {
                    MedicareCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                InitialsAvatarCircle(name = appt.patientName, size = 36.dp)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("1. Personal Details", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        text = "Patient ID: ${appt.patientCode.ifBlank { appt.accessCode }} • Visit Pass: ${appt.accessCode}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            HorizontalDivider()
                            StaffDetailLine("Full Name", appt.patientName)
                            StaffDetailLine("Age & Gender", "${appt.patientAge} yrs • ${appt.patientGender.ifBlank { if (isProfileMatched) patientProfile.gender else "Not recorded" }}")
                            StaffDetailLine("Date of Birth", appt.patientDob)
                            StaffDetailLine("Phone & Language", "${appt.patientPhone} • ${appt.parsedLanguage().displayName}")
                            if (isProfileMatched) {
                                StaffDetailLine("Email", patientProfile.email)
                                StaffDetailLine("Address", patientProfile.residentialAddress)
                                StaffDetailLine("Emergency Contact", "${patientProfile.emergencyContactName} • ${patientProfile.emergencyContactNumber}")
                            }
                            StaffDetailLine("Mobility Needs", appt.mobilityNeeds.ifBlank { "None" })
                        }
                    }
                }

                // Section 2: Medical History & Vitals (Staff-Editable Clinical Record)
                item {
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.MedicalInformation, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("2. Medical History & Vitals", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                }
                                OutlinedButton(
                                    onClick = { showMedicalEditDialog = true },
                                    modifier = Modifier.testTag("staff_edit_medical_profile_button")
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Edit Record")
                                }
                            }
                            HorizontalDivider()
                            if (isProfileMatched) {
                                StaffDetailLine("Blood Group", patientProfile.bloodGroup)
                                StaffDetailLine(
                                    "Vitals (Ht / Wt / BMI)",
                                    "${if (patientProfile.heightCm > 0) "${patientProfile.heightCm.toInt()} cm" else "—"} • ${if (patientProfile.weightKg > 0) "${patientProfile.weightKg.toInt()} kg" else "—"} • BMI ${patientProfile.bmiFormatted()} (${patientProfile.bmiCategory()})"
                                )
                                StaffDetailLine("Previous Surgeries", patientProfile.previousSurgeries)
                                StaffDetailLine("Medical History", patientProfile.medicalHistory)
                                StaffDetailLine("Family History", patientProfile.familyMedicalHistory)
                                StaffDetailLine("Special Care Needs", patientProfile.specialCareNeeds)
                            }
                            StaffDetailLine(
                                "Recorded Conditions",
                                appt.conditions.ifEmpty { listOf("None") }.joinToString(", ")
                            )
                            StaffDetailLine("Pregnancy Status", appt.parsedPregnantStatus().label)
                        }
                    }
                }

                // Section 3: Allergies, Medications & Auto-Flagged Risk Alerts
                item {
                    MedicareCard(
                        containerColor = if (plan.riskFlags.isNotEmpty()) StatusRiskBg.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface,
                        borderColor = if (plan.riskFlags.isNotEmpty()) StatusRiskFg.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = if (plan.riskFlags.isNotEmpty()) StatusRiskFg else MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text("3. Allergies & Medications", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            }
                            HorizontalDivider()
                            StaffDetailLine("Known Allergies", appt.allergies.ifBlank { "None reported" })
                            StaffDetailLine(
                                "Current Medications",
                                appt.medications.ifEmpty { listOf("None") }.joinToString(", ")
                            )
                            plan.riskFlags.forEach { flag ->
                                Surface(shape = RoundedCornerShape(10.dp), color = StatusRiskBg) {
                                    Text(
                                        text = "• ${flag.reason}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = StatusRiskFg,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 6, 7 & 8: Status, Reports, Doctor Notes & Follow-Up Editor
                item {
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
                                Text(
                                    text = "7 & 8. Doctor Notes, Status & Follow-Up",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                ReportStatusBadge(selectedReportStatus)
                            }
                            Text("Appointment Status", style = MaterialTheme.typography.labelMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AppointmentStatus.entries.forEach { st ->
                                    FilterChip(
                                        selected = selectedBookingStatus == st,
                                        onClick = { selectedBookingStatus = st },
                                        label = { Text(st.label) }
                                    )
                                }
                            }
                            Text("Test Report Status", style = MaterialTheme.typography.labelMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ReportStatus.entries.forEach { rst ->
                                    FilterChip(
                                        selected = selectedReportStatus == rst,
                                        onClick = { selectedReportStatus = rst },
                                        label = { Text(rst.label) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = followUpDate,
                                onValueChange = { followUpDate = it },
                                label = { Text("Recommended Follow-Up Date / Time") },
                                placeholder = { Text("e.g., 28 Dec • 10:30 AM") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = followUpInstructions,
                                onValueChange = { followUpInstructions = it },
                                label = { Text("Authorized Follow-Up Instructions") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = doctorNotes,
                                onValueChange = { doctorNotes = it },
                                label = { Text("Doctor's Notes (Visible Read-Only to Patient)") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    onUpdateStaffRecord(
                                        selectedBookingStatus.name,
                                        selectedReportStatus.name,
                                        followUpDate,
                                        followUpInstructions,
                                        doctorNotes
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("staff_save_clinical_record_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save Status, Notes & Follow-Up")
                            }
                        }
                    }
                }

                // Section 6: Uploaded & Hospital Medical Reports
                item {
                    MedicareCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text("6. Uploaded Medical Reports (${linkedReports.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            }
                            linkedReports.take(5).forEach { rep ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(rep.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                            Text("${rep.category} • ${rep.fileName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        ReportStatusBadge(rep.parsedStatus())
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = newReportTitle,
                                    onValueChange = { newReportTitle = it },
                                    label = { Text("Publish Hospital Report Title") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = {
                                        val clean = newReportTitle.trim().ifBlank { "${appt.procedureName} Official Report" }
                                        onPublishReport(
                                            MedicalReport(
                                                appointmentId = appt.id,
                                                title = clean,
                                                category = "Lab Report",
                                                fileName = "${clean.replace(" ", "_")}.pdf",
                                                mimeType = "application/pdf",
                                                fileUri = "",
                                                status = selectedReportStatus.name,
                                                uploadedBy = appt.doctorName.ifBlank { "DSU Hospital Staff" },
                                                uploadedEpochMs = System.currentTimeMillis(),
                                                notes = doctorNotes.ifBlank { "Published by authorized DSU Hospital clinical team." }
                                            )
                                        )
                                        newReportTitle = ""
                                    },
                                    modifier = Modifier.height(52.dp)
                                ) {
                                    Icon(Icons.Rounded.UploadFile, contentDescription = "Publish report", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                // Section 9: Reminder History
                item {
                    MedicareCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text("9. Reminder History", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            }
                            Text(
                                text = "Total Reminders Sent: ${appt.remindersSentCount}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                text = "Latest Log: ${appt.lastReminderNote.ifBlank { "Initial schedule queued" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Section 5: Preparation Checklist Verification
                item {
                    Text(
                        text = "5. Preparation Checklist (${plan.items.count { it.completed }}/${plan.items.size} Done)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                items(plan.items, key = { it.id }) { item ->
                    MedicareCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            CategoryIconBadge(category = item.category)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${item.phase.label} • ${item.formattedDueTime}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(item.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    text = item.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (item.uploadedFileName != null) {
                                    Spacer(Modifier.height(4.dp))
                                    Surface(shape = RoundedCornerShape(8.dp), color = StatusReadyBg) {
                                        Text(
                                            text = "Attachment: ${item.uploadedFileName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusReadyFg,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = if (item.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = if (item.completed) "Done" else "Pending",
                                tint = if (item.completed) StatusReadyFg else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showMedicalEditDialog) {
        StaffEditMedicalProfileDialog(
            initial = if (isProfileMatched) patientProfile else patientProfile.copy(
                patientCode = appt.patientCode,
                fullName = appt.patientName,
                knownAllergies = appt.allergies,
                existingConditions = appt.conditions,
                currentMedications = appt.medications,
                doctorNotes = appt.doctorNotes
            ),
            onDismiss = { showMedicalEditDialog = false },
            onSave = { updated ->
                onUpdateStaffPatientMedicalProfile(updated)
                showMedicalEditDialog = false
            }
        )
    }
}

@Composable
private fun StaffDetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value.ifBlank { "Not recorded" },
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StaffEditMedicalProfileDialog(
    initial: PatientProfile,
    onDismiss: () -> Unit,
    onSave: (PatientProfile) -> Unit
) {
    var bloodGroup by remember { mutableStateOf(initial.bloodGroup) }
    var heightText by remember { mutableStateOf(if (initial.heightCm > 0) initial.heightCm.toInt().toString() else "") }
    var weightText by remember { mutableStateOf(if (initial.weightKg > 0) initial.weightKg.toInt().toString() else "") }
    var allergies by remember { mutableStateOf(initial.knownAllergies) }
    var conditionsCsv by remember { mutableStateOf(initial.existingConditions.joinToString(", ")) }
    var medsCsv by remember { mutableStateOf(initial.currentMedications.joinToString(", ")) }
    var surgeries by remember { mutableStateOf(initial.previousSurgeries) }
    var medHistory by remember { mutableStateOf(initial.medicalHistory) }
    var familyHistory by remember { mutableStateOf(initial.familyMedicalHistory) }
    var specialCare by remember { mutableStateOf(initial.specialCareNeeds) }
    var profNotes by remember { mutableStateOf(initial.doctorNotes) }

    val bloodGroups = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Authorized Staff Medical Edit") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(shape = RoundedCornerShape(10.dp), color = StatusPartialBg) {
                    Text(
                        text = "Clinician-verified fields below are locked from direct patient edits.",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusPartialFg,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                Text("Blood Group", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    bloodGroups.forEach { bg ->
                        FilterChip(
                            selected = bloodGroup.equals(bg, ignoreCase = true),
                            onClick = { bloodGroup = bg },
                            label = { Text(bg) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = heightText,
                        onValueChange = { heightText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Height (cm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Weight (kg)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = allergies,
                    onValueChange = { allergies = it },
                    label = { Text("Known Allergies") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = conditionsCsv,
                    onValueChange = { conditionsCsv = it },
                    label = { Text("Existing Conditions (comma-separated)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = medsCsv,
                    onValueChange = { medsCsv = it },
                    label = { Text("Current Medications (comma-separated)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = surgeries,
                    onValueChange = { surgeries = it },
                    label = { Text("Previous Surgeries") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = medHistory,
                    onValueChange = { medHistory = it },
                    label = { Text("Medical History") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = familyHistory,
                    onValueChange = { familyHistory = it },
                    label = { Text("Family Medical History") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = specialCare,
                    onValueChange = { specialCare = it },
                    label = { Text("Special Care Needs") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = profNotes,
                    onValueChange = { profNotes = it },
                    label = { Text("Profile Doctor Notes") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val h = heightText.toDoubleOrNull()?.coerceIn(0.0, 260.0) ?: initial.heightCm
                    val w = weightText.toDoubleOrNull()?.coerceIn(0.0, 400.0) ?: initial.weightKg
                    val parsedConds = conditionsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    val parsedMeds = medsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    onSave(
                        initial.copy(
                            bloodGroup = bloodGroup.trim(),
                            heightCm = h,
                            weightKg = w,
                            knownAllergies = allergies.trim(),
                            existingConditions = parsedConds,
                            currentMedications = parsedMeds,
                            previousSurgeries = surgeries.trim(),
                            medicalHistory = medHistory.trim(),
                            familyMedicalHistory = familyHistory.trim(),
                            specialCareNeeds = specialCare.trim(),
                            doctorNotes = profNotes.trim()
                        )
                    )
                },
                modifier = Modifier.testTag("staff_save_medical_profile_button")
            ) {
                Text("Save Medical Record")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
