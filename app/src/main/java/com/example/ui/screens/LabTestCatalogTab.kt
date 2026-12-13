package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.CollectionWindow
import com.example.domain.FastingPolicy
import com.example.domain.LabTestDefinition

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LabTestCatalogTab(
    labTests: List<LabTestDefinition>,
    onSaveLabTest: (LabTestDefinition, String) -> Unit
) {
    var creatingNew by remember { mutableStateOf(false) }
    var selectedTestCode by remember(labTests) {
        mutableStateOf(labTests.firstOrNull()?.testCode ?: "")
    }
    val activeTest = remember(labTests, selectedTestCode, creatingNew) {
        if (creatingNew) null
        else labTests.firstOrNull { it.testCode == selectedTestCode } ?: labTests.firstOrNull()
    }

    var testCodeText by remember { mutableStateOf("") }
    var displayNameText by remember { mutableStateOf("") }
    var aliasesText by remember { mutableStateOf("") }
    var fastingPolicy by remember { mutableStateOf(FastingPolicy.NOT_REQUIRED) }
    var fastingHoursText by remember { mutableStateOf("0") }
    var waterAllowed by remember { mutableStateOf(true) }
    var collectionWindow by remember { mutableStateOf(CollectionWindow.ANYTIME) }
    var wakeMinText by remember { mutableStateOf("1") }
    var wakeMaxText by remember { mutableStateOf("2") }
    var requiresClinicalIndication by remember { mutableStateOf(false) }
    var patientNoteText by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(activeTest, creatingNew) {
        validationError = null
        if (creatingNew) {
            testCodeText = ""
            displayNameText = ""
            aliasesText = ""
            fastingPolicy = FastingPolicy.NOT_REQUIRED
            fastingHoursText = "0"
            waterAllowed = true
            collectionWindow = CollectionWindow.ANYTIME
            wakeMinText = "1"
            wakeMaxText = "2"
            requiresClinicalIndication = false
            patientNoteText = ""
        } else {
            activeTest?.let { t ->
                testCodeText = t.testCode
                displayNameText = t.displayName
                aliasesText = t.aliases.joinToString(", ")
                fastingPolicy = t.parsedFastingPolicy()
                fastingHoursText = t.fastingHours.toString()
                waterAllowed = t.waterAllowed
                collectionWindow = t.parsedCollectionWindow()
                wakeMinText = t.wakeToDrawMinHours.toString()
                wakeMaxText = t.wakeToDrawMaxHours.toString()
                requiresClinicalIndication = t.requiresClinicalIndication
                patientNoteText = t.patientNote
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 760.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Lab Test Preparation Catalog", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Define deterministic fasting, morning draw window, and clinical indication rules per individual lab test.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(labTests, key = { it.testCode }) { test ->
                    FilterChip(
                        selected = !creatingNew && test.testCode == activeTest?.testCode,
                        onClick = {
                            creatingNew = false
                            selectedTestCode = test.testCode
                        },
                        label = { Text(test.testCode) },
                        modifier = Modifier.testTag("lab_catalog_chip_${test.testCode}")
                    )
                }
                item(key = "add_new_lab_test") {
                    FilterChip(
                        selected = creatingNew,
                        onClick = { creatingNew = true },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("New Test") },
                        modifier = Modifier.testTag("lab_catalog_new_chip")
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (creatingNew) "Add New Lab Test Definition" else "Edit ${activeTest?.displayName ?: "Lab Test"}",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = testCodeText,
                            onValueChange = {
                                if (creatingNew) {
                                    testCodeText = it.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '-' }.take(64)
                                    validationError = null
                                }
                            },
                            enabled = creatingNew,
                            label = { Text("Test Code *") },
                            placeholder = { Text("e.g. LIPID_PROFILE") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lab_test_code_input")
                        )
                        OutlinedTextField(
                            value = displayNameText,
                            onValueChange = {
                                displayNameText = it
                                validationError = null
                            },
                            label = { Text("Display Name *") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.5f)
                                .testTag("lab_test_name_input")
                        )
                    }

                    OutlinedTextField(
                        value = aliasesText,
                        onValueChange = { aliasesText = it },
                        label = { Text("Aliases (comma-separated)") },
                        placeholder = { Text("e.g. FBS, Fasting Blood Sugar") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Fasting Policy", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FastingPolicy.entries.forEach { policy ->
                            FilterChip(
                                selected = fastingPolicy == policy,
                                onClick = {
                                    fastingPolicy = policy
                                    if (policy == FastingPolicy.REQUIRED && (fastingHoursText.toIntOrNull() ?: 0) == 0) {
                                        fastingHoursText = "8"
                                    } else if (policy != FastingPolicy.REQUIRED) {
                                        fastingHoursText = "0"
                                    }
                                },
                                label = { Text(policy.label) },
                                modifier = Modifier.testTag("lab_fasting_policy_${policy.name}")
                            )
                        }
                    }

                    if (fastingPolicy == FastingPolicy.REQUIRED) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = fastingHoursText,
                                onValueChange = { fastingHoursText = it.filter(Char::isDigit).take(2) },
                                label = { Text("Fasting Hours") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .width(140.dp)
                                    .testTag("lab_fasting_hours_input")
                            )
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Plain water allowed", style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = waterAllowed,
                                    onCheckedChange = { waterAllowed = it }
                                )
                            }
                        }
                    }

                    Text("Collection Window", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CollectionWindow.entries.forEach { window ->
                            FilterChip(
                                selected = collectionWindow == window,
                                onClick = {
                                    collectionWindow = window
                                    if (window == CollectionWindow.MORNING_AFTER_WAKE) {
                                        if ((wakeMinText.toIntOrNull() ?: 0) == 0) wakeMinText = "1"
                                        if ((wakeMaxText.toIntOrNull() ?: 0) < (wakeMinText.toIntOrNull() ?: 1)) wakeMaxText = "2"
                                    }
                                },
                                label = { Text(window.label) },
                                modifier = Modifier.testTag("lab_collection_window_${window.name}")
                            )
                        }
                    }

                    if (collectionWindow == CollectionWindow.MORNING_AFTER_WAKE) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = wakeMinText,
                                onValueChange = { wakeMinText = it.filter(Char::isDigit).take(2) },
                                label = { Text("Min hrs after wake") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = wakeMaxText,
                                onValueChange = { wakeMaxText = it.filter(Char::isDigit).take(2) },
                                label = { Text("Max hrs after wake") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Requires clinical indication from doctor",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = requiresClinicalIndication,
                            onCheckedChange = { requiresClinicalIndication = it }
                        )
                    }

                    OutlinedTextField(
                        value = patientNoteText,
                        onValueChange = { patientNoteText = it },
                        label = { Text("Patient Guidance Note") },
                        placeholder = { Text("e.g. Confirm food timing with your doctor or lab.") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 4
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
                            val cleanCode = testCodeText.trim()
                            val cleanName = displayNameText.trim()
                            if (cleanCode.isBlank() || cleanName.isBlank()) {
                                validationError = "Please enter both a Test Code and Display Name."
                                return@Button
                            }
                            val parsedFastHrs = if (fastingPolicy == FastingPolicy.REQUIRED) {
                                (fastingHoursText.toIntOrNull() ?: 8).coerceIn(1, 72)
                            } else {
                                0
                            }
                            val minWake = if (collectionWindow == CollectionWindow.MORNING_AFTER_WAKE) {
                                (wakeMinText.toIntOrNull() ?: 1).coerceIn(1, 12)
                            } else {
                                0
                            }
                            val maxWake = if (collectionWindow == CollectionWindow.MORNING_AFTER_WAKE) {
                                (wakeMaxText.toIntOrNull() ?: 2).coerceIn(minWake, 12)
                            } else {
                                0
                            }
                            val parsedAliases = aliasesText
                                .split(",")
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                                .take(15)

                            val base = activeTest ?: LabTestDefinition(id = cleanCode, testCode = cleanCode)
                            val updated = base.copy(
                                id = if (creatingNew) cleanCode else base.id.ifBlank { cleanCode },
                                testCode = cleanCode,
                                displayName = cleanName,
                                aliases = parsedAliases,
                                fastingPolicy = fastingPolicy.name,
                                fastingHours = parsedFastHrs,
                                waterAllowed = waterAllowed,
                                collectionWindow = collectionWindow.name,
                                wakeToDrawMinHours = minWake,
                                wakeToDrawMaxHours = maxWake,
                                requiresClinicalIndication = requiresClinicalIndication,
                                patientNote = patientNoteText.trim()
                            )
                            val summary = "${if (creatingNew) "Added" else "Updated"} lab test $cleanCode ($cleanName): " +
                                "fasting=${fastingPolicy.name}" +
                                (if (fastingPolicy == FastingPolicy.REQUIRED) " (${parsedFastHrs}h, waterAllowed=$waterAllowed)" else "") +
                                ", window=${collectionWindow.name}, requiresIndication=$requiresClinicalIndication."
                            onSaveLabTest(updated, summary)
                            selectedTestCode = cleanCode
                            creatingNew = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("admin_save_lab_test_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (creatingNew) "Add Lab Test & Log Audit Change" else "Save Lab Test & Log Audit Change",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
