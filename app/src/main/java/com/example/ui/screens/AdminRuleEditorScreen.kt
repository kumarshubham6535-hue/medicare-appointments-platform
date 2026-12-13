package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.AppointmentSlot
import com.example.domain.AuditLog
import com.example.domain.HospitalDoctor
import com.example.domain.LabRequirement
import com.example.domain.LabTestDefinition
import com.example.domain.MedicationRule
import com.example.domain.NotificationTemplate
import com.example.domain.PatientPreparationPlan
import com.example.domain.PreparationRuleEngine
import com.example.domain.ProcedureRule
import com.example.domain.StaffOverviewMetrics

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminRuleEditorScreen(
    rules: List<ProcedureRule>,
    labTests: List<LabTestDefinition> = emptyList(),
    auditLogs: List<AuditLog>,
    doctors: List<HospitalDoctor> = emptyList(),
    slots: List<AppointmentSlot> = emptyList(),
    notificationTemplates: List<NotificationTemplate> = emptyList(),
    plans: List<PatientPreparationPlan> = emptyList(),
    overviewMetrics: StaffOverviewMetrics = PreparationRuleEngine.computeStaffOverviewMetrics(plans),
    onSaveRule: (ProcedureRule, String) -> Unit,
    onSaveLabTest: (LabTestDefinition, String) -> Unit = { _, _ -> },
    onSaveDoctor: (HospitalDoctor) -> Unit = {},
    onSaveSlot: (AppointmentSlot) -> Unit = {},
    onSaveTemplate: (NotificationTemplate) -> Unit = {},
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedRuleCode by remember(rules) { mutableStateOf(rules.firstOrNull()?.procedureCode ?: "") }
    val activeRule = remember(rules, selectedRuleCode) {
        rules.firstOrNull { it.procedureCode == selectedRuleCode } ?: rules.firstOrNull()
    }

    var fastingFoodText by remember { mutableStateOf("") }
    var fastingWaterText by remember { mutableStateOf("") }
    var fastingNote by remember { mutableStateOf("") }
    var arriveEarlyText by remember { mutableStateOf("") }
    var escortRequired by remember { mutableStateOf(false) }
    var labs by remember { mutableStateOf<List<LabRequirement>>(emptyList()) }
    var medRules by remember { mutableStateOf<List<MedicationRule>>(emptyList()) }
    var documentsText by remember { mutableStateOf("") }
    var logisticsText by remember { mutableStateOf("") }

    var newLabName by remember { mutableStateOf("") }
    var newLabDays by remember { mutableStateOf("5") }
    var newLabCondition by remember { mutableStateOf("ALL") }
    var newLabTestCode by remember { mutableStateOf<String?>(null) }

    var newMedTrigger by remember { mutableStateOf("") }
    var newMedAction by remember { mutableStateOf("") }
    var newMedDays by remember { mutableStateOf("1") }
    var newMedHighRisk by remember { mutableStateOf(true) }

    LaunchedEffect(activeRule) {
        activeRule?.let { r ->
            fastingFoodText = r.fastingNoFoodHours.toString()
            fastingWaterText = r.fastingWaterUntilHours.toString()
            fastingNote = r.fastingNote
            arriveEarlyText = r.arriveEarlyMinutes.toString()
            escortRequired = r.escortRequired
            labs = r.parsedLabs()
            medRules = r.parsedMedicationRules()
            documentsText = r.requiredDocuments.joinToString("\n")
            logisticsText = r.logistics.joinToString("\n")
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Clinician Rule Engine & Audit") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("admin_rules_back")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 12.dp,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Overview") },
                    icon = { Icon(Icons.Rounded.Analytics, contentDescription = null) },
                    modifier = Modifier.testTag("admin_tab_overview")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Procedures (${rules.size})") },
                    icon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
                    modifier = Modifier.testTag("admin_tab_rules")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Lab Tests (${labTests.size})") },
                    icon = { Icon(Icons.Rounded.Science, contentDescription = null) },
                    modifier = Modifier.testTag("admin_tab_lab_tests")
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text("Doctors & Slots") },
                    icon = { Icon(Icons.Rounded.MedicalServices, contentDescription = null) },
                    modifier = Modifier.testTag("admin_tab_doctors_slots")
                )
                Tab(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    text = { Text("Templates") },
                    icon = { Icon(Icons.Rounded.NotificationsActive, contentDescription = null) },
                    modifier = Modifier.testTag("admin_tab_templates")
                )
                Tab(
                    selected = selectedTab == 5,
                    onClick = { selectedTab = 5 },
                    text = { Text("Audit (${auditLogs.size})") },
                    icon = { Icon(Icons.Rounded.History, contentDescription = null) },
                    modifier = Modifier.testTag("admin_tab_audit")
                )
            }

            if (selectedTab == 0) {
                AdminOverviewTab(
                    plans = plans,
                    rules = rules,
                    labTests = labTests,
                    doctors = doctors,
                    overviewMetrics = overviewMetrics
                )
            } else if (selectedTab == 1) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Text("Select Procedure Rule", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(rules, key = { it.procedureCode }) { rule ->
                                FilterChip(
                                    selected = rule.procedureCode == activeRule?.procedureCode,
                                    onClick = { selectedRuleCode = rule.procedureCode },
                                    label = { Text(rule.procedureName) },
                                    modifier = Modifier.testTag("rule_chip_${rule.procedureCode}")
                                )
                            }
                        }
                    }

                    if (activeRule != null) {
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
                                        text = "${activeRule.procedureName} (${activeRule.department})",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Deterministic fasting & logistics rules (all patient timelines update immediately on save).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = fastingFoodText,
                                            onValueChange = { fastingFoodText = it.filter(Char::isDigit).take(2) },
                                            label = { Text("No Food (hrs)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("rule_fasting_food_input")
                                        )
                                        OutlinedTextField(
                                            value = fastingWaterText,
                                            onValueChange = { fastingWaterText = it.filter(Char::isDigit).take(2) },
                                            label = { Text("Water Cutoff (hrs)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = arriveEarlyText,
                                            onValueChange = { arriveEarlyText = it.filter(Char::isDigit).take(3) },
                                            label = { Text("Arrive Early (m)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    OutlinedTextField(
                                        value = fastingNote,
                                        onValueChange = { fastingNote = it },
                                        label = { Text("Fasting Guidance Note") },
                                        modifier = Modifier.fillMaxWidth(),
                                        maxLines = 2
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Require adult escort for discharge", style = MaterialTheme.typography.bodyMedium)
                                        Switch(checked = escortRequired, onCheckedChange = { escortRequired = it })
                                    }
                                }
                            }
                        }

                        // Pre-visit Labs Editor
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Required Pre-Visit Labs (${labs.size})", style = MaterialTheme.typography.titleMedium)
                                    labs.forEachIndexed { idx, lab ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(lab.labName, style = MaterialTheme.typography.titleSmall)
                                                    val codeTag = lab.testCode?.let { " • Test: $it" } ?: ""
                                                    Text(
                                                        text = "Within ${lab.deadlineDaysBefore}d • Condition: ${lab.conditionFilter}$codeTag",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                IconButton(onClick = {
                                                    labs = labs.toMutableList().apply { removeAt(idx) }
                                                }) {
                                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove lab")
                                                }
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = newLabName,
                                            onValueChange = { newLabName = it },
                                            label = { Text("Add Lab Name") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1.6f)
                                        )
                                        OutlinedTextField(
                                            value = newLabDays,
                                            onValueChange = { newLabDays = it.filter(Char::isDigit).take(2) },
                                            label = { Text("Days") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(0.7f)
                                        )
                                        OutlinedTextField(
                                            value = newLabCondition,
                                            onValueChange = { newLabCondition = it },
                                            label = { Text("Condition") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1.1f)
                                        )
                                    }
                                    if (labTests.isNotEmpty()) {
                                        Text(
                                            text = "Link to Lab Test Catalog Rule (optional)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            item {
                                                FilterChip(
                                                    selected = newLabTestCode == null,
                                                    onClick = { newLabTestCode = null },
                                                    label = { Text("None") }
                                                )
                                            }
                                            items(labTests, key = { it.testCode }) { lt ->
                                                FilterChip(
                                                    selected = newLabTestCode == lt.testCode,
                                                    onClick = {
                                                        newLabTestCode = lt.testCode
                                                        if (newLabName.isBlank()) {
                                                            newLabName = lt.displayName
                                                        }
                                                    },
                                                    label = { Text(lt.testCode) }
                                                )
                                            }
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (newLabName.isNotBlank()) {
                                                labs = labs + LabRequirement(
                                                    labName = newLabName.trim(),
                                                    deadlineDaysBefore = newLabDays.toIntOrNull()?.coerceIn(1, 30) ?: 5,
                                                    conditionFilter = newLabCondition.trim().ifBlank { "ALL" },
                                                    details = "Required clinical lab prior to ${activeRule.procedureName}.",
                                                    testCode = newLabTestCode
                                                )
                                                newLabName = ""
                                                newLabTestCode = null
                                            }
                                        },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Add Lab Requirement")
                                    }
                                }
                            }
                        }

                        // Medication Rules Editor
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Conditional Medication Rules (${medRules.size})",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Every medication rule automatically displays 'Confirm with your doctor before changing any medicine.'",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    medRules.forEachIndexed { idx, mr ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${mr.triggerMedOrCondition} (${mr.daysBefore}d prior)${if (mr.highRisk) " • HIGH RISK" else ""}",
                                                        style = MaterialTheme.typography.titleSmall
                                                    )
                                                    Text(
                                                        text = mr.actionSummary,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                IconButton(onClick = {
                                                    medRules = medRules.toMutableList().apply { removeAt(idx) }
                                                }) {
                                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove medication rule")
                                                }
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = newMedTrigger,
                                            onValueChange = { newMedTrigger = it },
                                            label = { Text("Med / Condition") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1.4f)
                                        )
                                        OutlinedTextField(
                                            value = newMedDays,
                                            onValueChange = { newMedDays = it.filter(Char::isDigit).take(2) },
                                            label = { Text("Days Prior") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(0.8f)
                                        )
                                    }
                                    OutlinedTextField(
                                        value = newMedAction,
                                        onValueChange = { newMedAction = it },
                                        label = { Text("Action Summary (e.g. Hold 5 days before)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Auto-flag staff as High Risk if unconfirmed", style = MaterialTheme.typography.bodySmall)
                                        Switch(checked = newMedHighRisk, onCheckedChange = { newMedHighRisk = it })
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (newMedTrigger.isNotBlank() && newMedAction.isNotBlank()) {
                                                medRules = medRules + MedicationRule(
                                                    triggerMedOrCondition = newMedTrigger.trim(),
                                                    actionSummary = newMedAction.trim(),
                                                    daysBefore = newMedDays.toIntOrNull()?.coerceIn(0, 14) ?: 1,
                                                    highRisk = newMedHighRisk
                                                )
                                                newMedTrigger = ""
                                                newMedAction = ""
                                            }
                                        },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Add Medication Rule")
                                    }
                                }
                            }
                        }

                        // Documents & Logistics Editor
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
                                    OutlinedTextField(
                                        value = documentsText,
                                        onValueChange = { documentsText = it },
                                        label = { Text("Required Documents (one per line)") },
                                        modifier = Modifier.fillMaxWidth(),
                                        minLines = 3
                                    )
                                    OutlinedTextField(
                                        value = logisticsText,
                                        onValueChange = { logisticsText = it },
                                        label = { Text("Logistics Instructions (one per line)") },
                                        modifier = Modifier.fillMaxWidth(),
                                        minLines = 2
                                    )

                                    Button(
                                        onClick = {
                                            val newFoodHrs = fastingFoodText.toIntOrNull()?.coerceIn(0, 72) ?: activeRule.fastingNoFoodHours
                                            val newWaterHrs = fastingWaterText.toIntOrNull()?.coerceIn(0, 48) ?: activeRule.fastingWaterUntilHours
                                            val newArrive = arriveEarlyText.toIntOrNull()?.coerceIn(0, 240) ?: activeRule.arriveEarlyMinutes
                                            val updatedDocs = documentsText.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(20)
                                            val updatedLog = logisticsText.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(20)

                                            val updated = activeRule.copy(
                                                fastingNoFoodHours = newFoodHrs,
                                                fastingWaterUntilHours = newWaterHrs,
                                                fastingNote = fastingNote.trim(),
                                                arriveEarlyMinutes = newArrive,
                                                escortRequired = escortRequired,
                                                requiredLabs = labs.map { it.toMap() },
                                                medicationRules = medRules.map { it.toMap() },
                                                requiredDocuments = updatedDocs,
                                                logistics = updatedLog
                                            )
                                            val summary = "Updated ${activeRule.procedureName}: fasting ${newFoodHrs}h food / ${newWaterHrs}h water, ${labs.size} lab(s), ${medRules.size} med rule(s), arrive ${newArrive}m early."
                                            onSaveRule(updated, summary)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .testTag("admin_save_rule_button"),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(Icons.Rounded.Save, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Save Rule & Log Audit Change", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (selectedTab == 2) {
                LabTestCatalogTab(
                    labTests = labTests,
                    onSaveLabTest = onSaveLabTest
                )
            } else if (selectedTab == 3) {
                DoctorsAndSlotsAdminTab(
                    doctors = doctors,
                    slots = slots,
                    onSaveDoctor = onSaveDoctor,
                    onSaveSlot = onSaveSlot
                )
            } else if (selectedTab == 4) {
                NotificationTemplatesAdminTab(
                    templates = notificationTemplates,
                    onSaveTemplate = onSaveTemplate
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            text = "Immutable Clinical Rule Change Audit Log",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Every rule edit is permanently timestamped for hospital governance and patient safety traceability.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(auditLogs, key = { it.id.ifBlank { it.hashCode().toString() } }) { log ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = log.procedureName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    val tsMs = log.createdAt?.toDate()?.time
                                    Text(
                                        text = if (tsMs != null) PreparationRuleEngine.formatDateTime(tsMs) else "Recorded",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = log.changeSummary,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "Edited by: ${log.actorName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
