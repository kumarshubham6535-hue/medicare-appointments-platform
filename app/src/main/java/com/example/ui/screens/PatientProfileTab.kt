package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ContactPhone
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MedicalInformation
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.DemoPatientScenario
import com.example.domain.MedicalReport
import com.example.domain.PatientProfile
import com.example.domain.PreparationRuleEngine
import com.example.ui.components.AnimatedProgressBar
import com.example.ui.components.InitialsAvatarCircle
import com.example.ui.components.MedicareCard
import com.example.ui.components.ReportStatusBadge
import com.example.ui.components.SampleDataNoticeBanner
import com.example.ui.components.StatusBadgePill
import com.example.ui.components.VisualBadgeTone

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatientProfileTabContent(
    profile: PatientProfile,
    reports: List<MedicalReport>,
    nextAppointmentLabel: String = "",
    demoShowcase: List<DemoPatientScenario> = emptyList(),
    onSaveProfile: (PatientProfile) -> Unit,
    onUploadReportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var previewScenario by remember { mutableStateOf<DemoPatientScenario?>(null) }

    val displayedProfile = previewScenario?.profile ?: profile
    val isPreviewMode = previewScenario != null

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null && !isPreviewMode) {
            onSaveProfile(profile.copy(photoUri = uri.toString()))
        }
    }

    val ageYears = displayedProfile.calculatedAgeYears()
    val completionPct = displayedProfile.completionPercent()
    val lastUpdatedLabel = PreparationRuleEngine.formatDateTime(displayedProfile.lastUpdatedEpochMs)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (previewScenario != null) {
            SampleDataNoticeBanner(
                text = "Previewing Fictional Sample: ${previewScenario?.profile?.fullName} (${previewScenario?.scenarioTag}) — read-only preview"
            )
            OutlinedButton(
                onClick = { previewScenario = null },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Return to My Signed-In Profile")
            }
        }

        // 1. Profile Header Card
        MedicareCard {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (displayedProfile.photoUri.isNotBlank()) {
                        AsyncImage(
                            model = displayedProfile.photoUri,
                            contentDescription = "Patient profile photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        InitialsAvatarCircle(
                            name = displayedProfile.fullName.ifBlank { "Patient" },
                            size = 68.dp
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = displayedProfile.fullName.ifBlank { "Patient Profile" },
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        if (displayedProfile.patientCode.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "Patient ID: ${displayedProfile.patientCode}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        val meta = buildList {
                            if (ageYears != null) add("$ageYears yrs")
                            if (displayedProfile.gender.isNotBlank()) add(displayedProfile.gender)
                            if (displayedProfile.bloodGroup.isNotBlank()) add("Blood ${displayedProfile.bloodGroup}")
                        }.joinToString(" • ")
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "Last updated: $lastUpdatedLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Profile Completion Indicator
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Profile Completion",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "$completionPct%",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    AnimatedProgressBar(percent = completionPct, height = 8.dp)
                }

                if (!isPreviewMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showEditDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("edit_patient_profile_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit Personal Info")
                        }
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("change_profile_photo_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = "Update profile photo", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Photo")
                        }
                    }
                }
            }
        }

        // 2. Personal Information Card (Patient-Editable)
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
                        Icon(
                            imageVector = Icons.Rounded.ContactPhone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Personal Information",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    StatusBadgePill(label = "Patient Editable", tone = VisualBadgeTone.INFO)
                }
                HorizontalDivider()
                ProfileInfoRow("Full Name", displayedProfile.fullName)
                ProfileInfoRow(
                    "Date of Birth",
                    "${displayedProfile.dateOfBirth.ifBlank { "Not set" }}${if (ageYears != null) " (Age: $ageYears)" else ""}"
                )
                ProfileInfoRow("Gender", displayedProfile.gender)
                ProfileInfoRow("Mobile Number", displayedProfile.mobileNumber)
                ProfileInfoRow("Email Address", displayedProfile.email)
                ProfileInfoRow("Residential Address", displayedProfile.residentialAddress)
                ProfileInfoRow(
                    "Emergency Contact",
                    listOf(displayedProfile.emergencyContactName, displayedProfile.emergencyContactNumber)
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                )
            }
        }

        // 3. Health Vitals & Medical Information Card (Clinician-Verified Read-Only for Patient)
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
                            imageVector = Icons.Rounded.MedicalInformation,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Health Vitals & Medical Info",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = "Clinician verified",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Clinician-Verified • Editable Only via Authorized Staff Flow",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                // Vitals Strip: Height / Weight / BMI / Blood Group
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VitalMetricBox(
                        label = "Blood Group",
                        value = displayedProfile.bloodGroup.ifBlank { "—" },
                        modifier = Modifier.weight(1f)
                    )
                    VitalMetricBox(
                        label = "Height",
                        value = if (displayedProfile.heightCm > 0) "${displayedProfile.heightCm.toInt()} cm" else "—",
                        modifier = Modifier.weight(1f)
                    )
                    VitalMetricBox(
                        label = "Weight",
                        value = if (displayedProfile.weightKg > 0) "${displayedProfile.weightKg.toInt()} kg" else "—",
                        modifier = Modifier.weight(1f)
                    )
                    VitalMetricBox(
                        label = "BMI",
                        value = displayedProfile.bmiFormatted(),
                        subValue = displayedProfile.bmiCategory(),
                        modifier = Modifier.weight(1.2f)
                    )
                }

                HorizontalDivider()
                ProfileInfoRow("Known Allergies", displayedProfile.knownAllergies)
                ProfileInfoRow(
                    "Existing Conditions",
                    displayedProfile.existingConditions.joinToString(", ").ifBlank { "None recorded" }
                )
                ProfileInfoRow(
                    "Current Medications",
                    displayedProfile.currentMedications.joinToString(", ").ifBlank { "None recorded" }
                )
                ProfileInfoRow("Previous Surgeries", displayedProfile.previousSurgeries)
                ProfileInfoRow("Medical History", displayedProfile.medicalHistory)
                ProfileInfoRow("Family Medical History", displayedProfile.familyMedicalHistory)
                ProfileInfoRow("Special Care Needs", displayedProfile.specialCareNeeds.ifBlank { "None recorded" })
            }
        }

        // 4. Hospital Care & Preferences Summary
        MedicareCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.LocalHospital,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Hospital Preferences & Care Summary",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                HorizontalDivider()
                ProfileInfoRow("Preferred Language", displayedProfile.preferredLanguage.ifBlank { "English" })
                ProfileInfoRow("Preferred Doctor", displayedProfile.preferredDoctor.ifBlank { "Any available specialist" })
                ProfileInfoRow("Primary Hospital", displayedProfile.hospitalName.ifBlank { "DSU Hospital" })
                ProfileInfoRow("Last Visit", displayedProfile.lastVisitText.ifBlank { "No recent visits" })
                if (nextAppointmentLabel.isNotBlank() && !isPreviewMode) {
                    ProfileInfoRow("Next Appointment", nextAppointmentLabel)
                }
            }
        }

        // 5. Authorized Doctor's Notes (Read-only for Patient)
        MedicareCard(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
            borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Read-only doctor notes",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Doctor's Notes (Authorized Staff Only)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Text(
                    text = displayedProfile.doctorNotes.ifBlank { "No doctor's notes have been added yet." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // 6. Notification Channel Preferences (editable when viewing own account)
        if (!isPreviewMode) {
            MedicareCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Reminder Notification Channels",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    HorizontalDivider()
                    ProfileSwitchRow("In-App Alerts", profile.notifyInApp, "profile_notify_inapp") {
                        onSaveProfile(profile.copy(notifyInApp = it))
                    }
                    ProfileSwitchRow("Push Notifications", profile.notifyPush, "profile_notify_push") {
                        onSaveProfile(profile.copy(notifyPush = it))
                    }
                    ProfileSwitchRow("SMS Alerts", profile.notifySms, "profile_notify_sms") {
                        onSaveProfile(profile.copy(notifySms = it))
                    }
                    ProfileSwitchRow("Email Reminders", profile.notifyEmail, "profile_notify_email") {
                        onSaveProfile(profile.copy(notifyEmail = it))
                    }
                }
            }
        }

        // 7. Previous Test Reports Preview + Upload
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
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Previous Test Reports (${reports.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    OutlinedButton(
                        onClick = onUploadReportClick,
                        modifier = Modifier.testTag("profile_upload_report_button")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Upload")
                    }
                }
                if (reports.isEmpty()) {
                    Text(
                        text = "No medical reports uploaded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    reports.take(3).forEach { rep ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rep.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = "${rep.fileName} • ${rep.uploadedBy}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                ReportStatusBadge(rep.parsedStatus())
                            }
                        }
                    }
                }
            }
        }

        // 8. Fictional Sample Showcase Switcher (preview-only, isolated from signed-in account writes)
        if (demoShowcase.isNotEmpty()) {
            MedicareCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Science,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Sample Patient Scenarios (Demo Preview)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    SampleDataNoticeBanner(
                        text = "Fictional Sample Data — preview patient scenarios without modifying your account"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = previewScenario == null,
                            onClick = { previewScenario = null },
                            label = { Text("My Profile") },
                            modifier = Modifier.testTag("showcase_reset_chip")
                        )
                        demoShowcase.forEach { scenario ->
                            FilterChip(
                                selected = previewScenario?.profile?.patientCode == scenario.profile.patientCode,
                                onClick = { previewScenario = scenario },
                                label = { Text("${scenario.profile.fullName.substringBefore(" ")} • ${scenario.scenarioTag}") },
                                modifier = Modifier.testTag("showcase_chip_${scenario.profile.patientCode}")
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        EditPatientProfileDialog(
            initial = profile,
            onDismiss = { showEditDialog = false },
            onSave = { updated ->
                onSaveProfile(updated)
                showEditDialog = false
            }
        )
    }
}

@Composable
private fun VitalMetricBox(
    label: String,
    value: String,
    subValue: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            if (!subValue.isNullOrBlank()) {
                Text(
                    text = subValue,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ProfileSwitchRow(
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
private fun ProfileInfoRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value.ifBlank { "Not provided" },
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditPatientProfileDialog(
    initial: PatientProfile,
    onDismiss: () -> Unit,
    onSave: (PatientProfile) -> Unit
) {
    var fullName by remember { mutableStateOf(initial.fullName) }
    var dob by remember { mutableStateOf(initial.dateOfBirth) }
    var gender by remember { mutableStateOf(initial.gender) }
    var mobile by remember { mutableStateOf(initial.mobileNumber) }
    var email by remember { mutableStateOf(initial.email) }
    var address by remember { mutableStateOf(initial.residentialAddress) }
    var emergencyName by remember { mutableStateOf(initial.emergencyContactName) }
    var emergencyNumber by remember { mutableStateOf(initial.emergencyContactNumber) }
    var preferredLanguage by remember { mutableStateOf(initial.preferredLanguage.ifBlank { "English" }) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val previewAge = PreparationRuleEngine.calculateAgeFromDob(dob)
    val genders = listOf("Female", "Male", "Other")
    val languages = listOf("English", "Hindi", "Kannada")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Personal Information") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Medical vitals, conditions, medications, and doctor notes are managed by authorized clinical staff.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; validationError = null },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_name_input")
                )
                OutlinedTextField(
                    value = dob,
                    onValueChange = { dob = it; validationError = null },
                    label = { Text("Date of Birth (YYYY-MM-DD)") },
                    supportingText = {
                        Text(
                            if (previewAge != null) "Auto-calculated Age: $previewAge years"
                            else "Enter YYYY-MM-DD to auto-calculate age"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_dob_input")
                )
                Text("Gender", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    genders.forEach { g ->
                        FilterChip(
                            selected = gender.equals(g, ignoreCase = true),
                            onClick = { gender = g },
                            label = { Text(g) }
                        )
                    }
                }
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it; validationError = null },
                    label = { Text("Mobile Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; validationError = null },
                    label = { Text("Email Address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Residential Address") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = emergencyName,
                    onValueChange = { emergencyName = it },
                    label = { Text("Emergency Contact Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = emergencyNumber,
                    onValueChange = { emergencyNumber = it },
                    label = { Text("Emergency Contact Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Preferred Language", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    languages.forEach { lang ->
                        FilterChip(
                            selected = preferredLanguage.equals(lang, ignoreCase = true),
                            onClick = { preferredLanguage = lang },
                            label = { Text(lang) }
                        )
                    }
                }
                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = fullName.trim()
                    val cleanDob = dob.trim()
                    val cleanEmail = email.trim()
                    if (cleanName.isBlank()) {
                        validationError = "Please enter your full name."
                        return@Button
                    }
                    if (cleanDob.isNotBlank() && PreparationRuleEngine.calculateAgeFromDob(cleanDob) == null) {
                        validationError = "Date of birth must follow YYYY-MM-DD."
                        return@Button
                    }
                    if (cleanEmail.isNotBlank() && !cleanEmail.contains("@")) {
                        validationError = "Please enter a valid email address."
                        return@Button
                    }
                    onSave(
                        initial.copy(
                            fullName = cleanName,
                            dateOfBirth = cleanDob,
                            gender = gender.trim(),
                            mobileNumber = mobile.trim(),
                            email = cleanEmail,
                            residentialAddress = address.trim(),
                            emergencyContactName = emergencyName.trim(),
                            emergencyContactNumber = emergencyNumber.trim(),
                            preferredLanguage = preferredLanguage
                        )
                    )
                },
                modifier = Modifier.testTag("save_patient_profile_button")
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
