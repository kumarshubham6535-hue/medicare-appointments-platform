package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.Appointment
import com.example.domain.CollectionWindow
import com.example.domain.FastingPolicy
import com.example.domain.LabTestDefinition
import com.example.domain.PatientLanguage
import com.example.domain.PregnantStatus
import com.example.domain.ProcedureRule
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateAppointmentScreen(
    availableRules: List<ProcedureRule>,
    availableLabTests: List<LabTestDefinition> = emptyList(),
    onCreateAppointment: (Appointment) -> Unit,
    onBack: () -> Unit
) {
    var patientName by remember { mutableStateOf("") }
    var ageText by remember { mutableStateOf("55") }
    var dob by remember { mutableStateOf("1971-04-12") }
    var phone by remember { mutableStateOf("") }
    var language by remember { mutableStateOf(PatientLanguage.ENGLISH) }
    var selectedRule by remember(availableRules) { mutableStateOf(availableRules.firstOrNull()) }
    var selectedTestCodes by remember { mutableStateOf(setOf<String>()) }
    var hoursAhead by remember { mutableIntStateOf(30) }
    var doctorName by remember { mutableStateOf("Dr. Meera Nair") }
    var allergies by remember { mutableStateOf("None") }
    var pregnantStatus by remember { mutableStateOf(PregnantStatus.NOT_APPLICABLE) }
    var mobilityNeeds by remember { mutableStateOf("None") }

    val medOptions = listOf("Metformin", "Warfarin", "Aspirin", "Insulin", "BP Meds", "Clopidogrel")
    var selectedMeds by remember { mutableStateOf(setOf<String>()) }

    val conditionOptions = listOf("Diabetes", "Hypertension", "Kidney Disease", "Atrial Fibrillation")
    var selectedConditions by remember { mutableStateOf(setOf<String>()) }

    var validationError by remember { mutableStateOf<String?>(null) }

    val slotOptions = listOf(
        18 to "Tomorrow (18h)",
        30 to "Tomorrow +1d (30h)",
        52 to "In 2 Days (52h)",
        168 to "In 7 Days (168h)"
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Create Patient Appointment") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("create_appt_back")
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
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("1. Patient & Visit Details", style = MaterialTheme.typography.titleMedium)

                OutlinedTextField(
                    value = patientName,
                    onValueChange = { patientName = it; validationError = null },
                    label = { Text("Patient Full Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_patient_name")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Age") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dob,
                        onValueChange = { dob = it },
                        label = { Text("DOB (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.5f)
                    )
                }

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; validationError = null },
                    label = { Text("Phone Number *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_patient_phone")
                )

                Text("Preferred Language", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PatientLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = language == lang,
                            onClick = { language = lang },
                            label = { Text(lang.displayName) }
                        )
                    }
                }

                Text("Procedure / Visit Type", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    availableRules.forEach { rule ->
                        FilterChip(
                            selected = selectedRule?.procedureCode == rule.procedureCode,
                            onClick = { selectedRule = rule },
                            label = { Text(rule.procedureName) }
                        )
                    }
                }

                if (availableLabTests.isNotEmpty()) {
                    Text(
                        text = "Lab Tests for This Visit (${selectedTestCodes.size} selected)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = "Select individual blood/lab tests. Fasting & collection timing are derived deterministically from each test's policy (strictest rule wins).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        availableLabTests.forEach { test ->
                            val active = test.testCode in selectedTestCodes
                            val hint = when {
                                test.parsedFastingPolicy() == FastingPolicy.REQUIRED -> "${test.fastingHours}h fast"
                                test.parsedCollectionWindow() == CollectionWindow.MORNING_AFTER_WAKE -> "Morning"
                                test.parsedFastingPolicy() == FastingPolicy.PATIENT_DEPENDENT -> "Confirm"
                                test.requiresClinicalIndication -> "Indication"
                                else -> "No fast"
                            }
                            FilterChip(
                                selected = active,
                                onClick = {
                                    selectedTestCodes = if (active) {
                                        selectedTestCodes - test.testCode
                                    } else {
                                        selectedTestCodes + test.testCode
                                    }
                                },
                                label = { Text("${test.testCode} • $hint") },
                                modifier = Modifier.testTag("create_lab_test_chip_${test.testCode}")
                            )
                        }
                    }
                }

                Text("Appointment Schedule", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    slotOptions.forEach { (hrs, label) ->
                        FilterChip(
                            selected = hoursAhead == hrs,
                            onClick = { hoursAhead = hrs },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = doctorName,
                    onValueChange = { doctorName = it },
                    label = { Text("Attending Doctor") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("2. Clinical Risk Profile (Drives Rule Engine)", style = MaterialTheme.typography.titleMedium)

                Text("Current Medications", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    medOptions.forEach { med ->
                        val active = med in selectedMeds
                        FilterChip(
                            selected = active,
                            onClick = {
                                selectedMeds = if (active) selectedMeds - med else selectedMeds + med
                            },
                            label = { Text(med) }
                        )
                    }
                }

                Text("Medical Conditions", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    conditionOptions.forEach { cond ->
                        val active = cond in selectedConditions
                        FilterChip(
                            selected = active,
                            onClick = {
                                selectedConditions = if (active) selectedConditions - cond else selectedConditions + cond
                            },
                            label = { Text(cond) }
                        )
                    }
                }

                OutlinedTextField(
                    value = allergies,
                    onValueChange = { allergies = it },
                    label = { Text("Allergies (e.g. Contrast dye, Penicillin, None)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Pregnancy Status", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PregnantStatus.entries.forEach { st ->
                        FilterChip(
                            selected = pregnantStatus == st,
                            onClick = { pregnantStatus = st },
                            label = { Text(st.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = mobilityNeeds,
                    onValueChange = { mobilityNeeds = it },
                    label = { Text("Mobility Needs (e.g. Wheelchair, Walker, None)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = {
                        val rule = selectedRule
                        if (patientName.isBlank() || phone.filter(Char::isDigit).length < 6 || rule == null) {
                            validationError = "Please enter patient name, a valid phone number, and select a procedure."
                            return@Button
                        }
                        val code = "PV-${Random.nextInt(1000, 9999)}"
                        val newAppt = Appointment(
                            accessCode = code,
                            patientName = patientName.trim(),
                            patientAge = ageText.toIntOrNull()?.coerceIn(0, 125) ?: 50,
                            patientDob = dob.trim().ifBlank { "1975-01-01" },
                            patientPhone = phone.trim(),
                            language = language.name,
                            procedureId = rule.procedureCode,
                            procedureName = rule.procedureName,
                            testCodes = selectedTestCodes.toList(),
                            appointmentEpochMs = System.currentTimeMillis() + hoursAhead * 3_600_000L,
                            department = rule.department,
                            doctorName = doctorName.trim().ifBlank { "Attending Physician" },
                            medications = selectedMeds.toList(),
                            conditions = selectedConditions.toList(),
                            allergies = allergies.trim().ifBlank { "None" },
                            pregnantStatus = pregnantStatus.name,
                            mobilityNeeds = mobilityNeeds.trim().ifBlank { "None" }
                        )
                        onCreateAppointment(newAppt)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("create_appt_submit"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Generate Personalized Checklist", style = MaterialTheme.typography.labelLarge)
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
