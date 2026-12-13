package com.example.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

/**
 * Deterministic, unit-testable clinical preparation rule engine.
 * Never uses AI to generate or alter medical instructions.
 */
object PreparationRuleEngine {

    private const val HOUR_MS = 3_600_000L
    private const val MINUTE_MS = 60_000L
    private const val DAY_MS = 24 * HOUR_MS

    val HOSPITAL_TIME_ZONE: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")

    const val UNAVAILABLE_INSTRUCTIONS_MESSAGE: String =
        "Please contact your healthcare provider for preparation instructions."

    private val BLOOD_THINNER_KEYWORDS = listOf(
        "warfarin", "clopidogrel", "apixaban", "rivaroxaban", "dabigatran", "heparin", "blood thinner"
    )

    fun calculateAgeFromDob(
        dob: String,
        nowEpochMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = HOSPITAL_TIME_ZONE
    ): Int? = computeAgeFromIsoDob(dob, nowEpochMs, timeZone)

    fun calculateBmi(heightCm: Double, weightKg: Double): Double? {
        if (heightCm < 50.0 || heightCm > 260.0 || weightKg < 10.0 || weightKg > 400.0) return null
        val heightMeters = heightCm / 100.0
        val bmi = weightKg / (heightMeters * heightMeters)
        return (bmi * 10.0).roundToInt() / 10.0
    }

    fun isSlotAvailable(slots: List<AppointmentSlot>, slotId: String): Boolean {
        val cleanId = slotId.trim()
        if (cleanId.isEmpty()) return false
        val slot = slots.firstOrNull { it.id == cleanId } ?: return false
        return !slot.booked
    }

    fun formatDateTime(epochMs: Long, timeZone: TimeZone = HOSPITAL_TIME_ZONE): String {
        val sdf = SimpleDateFormat("h:mm a 'on' d MMM", Locale.ENGLISH)
        sdf.timeZone = timeZone
        return sdf.format(Date(epochMs))
    }

    fun formatDateOnly(epochMs: Long, timeZone: TimeZone = HOSPITAL_TIME_ZONE): String {
        val sdf = SimpleDateFormat("EEE, d MMM", Locale.ENGLISH)
        sdf.timeZone = timeZone
        return sdf.format(Date(epochMs))
    }

    fun formatTimeOnly(epochMs: Long, timeZone: TimeZone = HOSPITAL_TIME_ZONE): String {
        val sdf = SimpleDateFormat("h:mm a", Locale.ENGLISH)
        sdf.timeZone = timeZone
        return sdf.format(Date(epochMs))
    }

    fun phaseForOffsetMs(appointmentEpochMs: Long, dueEpochMs: Long): TimelinePhase {
        val hoursBefore = (appointmentEpochMs - dueEpochMs).toDouble() / HOUR_MS.toDouble()
        return when {
            hoursBefore > 36.0 -> TimelinePhase.SEVEN_DAYS_BEFORE
            hoursBefore > 12.0 -> TimelinePhase.ONE_DAY_BEFORE
            hoursBefore > 1.0 -> TimelinePhase.MORNING_OF
            else -> TimelinePhase.AT_HOSPITAL
        }
    }

    fun generatePlan(
        appointment: Appointment,
        rule: ProcedureRule,
        nowEpochMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = HOSPITAL_TIME_ZONE,
        labTestCatalog: Map<String, LabTestDefinition> = SeedData.defaultLabTests().associateBy { it.testCode }
    ): PatientPreparationPlan {
        val apptMs = appointment.appointmentEpochMs
        val completedSet = appointment.completedItemIds.toSet()
        val items = mutableListOf<ChecklistItem>()

        val normalizedConditions = appointment.conditions.map { it.trim().lowercase(Locale.ENGLISH) }
        val normalizedMeds = appointment.medications.map { it.trim().lowercase(Locale.ENGLISH) }
        val hasRecordedClinicalIndication = normalizedConditions.any { it.isNotEmpty() && it != "none" }

        // Lookup table keyed by normalized uppercase testCode
        val catalogByUpperCode = labTestCatalog.entries.associate { (k, v) ->
            k.trim().uppercase(Locale.ENGLISH) to v
        }

        // Determine applicable procedure-level pre-visit labs first so we can link their testCodes
        val applicableLabs = rule.parsedLabs().mapIndexedNotNull { idx, lab ->
            val filter = lab.conditionFilter.trim().lowercase(Locale.ENGLISH)
            val applies = filter.isEmpty() ||
                filter == "all" ||
                normalizedConditions.any { it.contains(filter) || filter.contains(it) }
            if (applies) idx to lab else null
        }

        // Collect all unique linked LabTestDefinitions (from applicable LabRequirements + Appointment.testCodes)
        val linkedTestsMap = LinkedHashMap<String, LabTestDefinition>()
        applicableLabs.forEach { (_, lab) ->
            val code = lab.testCode?.trim()?.uppercase(Locale.ENGLISH)
            if (!code.isNullOrEmpty()) {
                catalogByUpperCode[code]?.let { linkedTestsMap.putIfAbsent(code, it) }
            }
        }
        appointment.testCodes.forEach { rawCode ->
            val code = rawCode.trim().uppercase(Locale.ENGLISH)
            if (code.isNotEmpty()) {
                catalogByUpperCode[code]?.let { linkedTestsMap.putIfAbsent(code, it) }
            }
        }
        val linkedTests = linkedTestsMap.values.toList()

        // 1. Combined Fasting Resolution (strictest of procedure-level fasting and all linked lab tests)
        // Precedence across tests: REQUIRED > PATIENT_DEPENDENT > NOT_REQUIRED
        val procedureRequiresFasting = rule.fastingNoFoodHours > 0
        val procedureFoodHours = rule.fastingNoFoodHours.coerceAtLeast(0)
        val procedureWaterHours = if (procedureRequiresFasting) rule.fastingWaterUntilHours.coerceAtLeast(0) else 0

        val requiredFastingTests = linkedTests.filter {
            it.parsedFastingPolicy() == FastingPolicy.REQUIRED && it.fastingHours > 0
        }
        val patientDependentTests = linkedTests.filter {
            it.parsedFastingPolicy() == FastingPolicy.PATIENT_DEPENDENT
        }
        val notRequiredTests = linkedTests.filter {
            it.parsedFastingPolicy() == FastingPolicy.NOT_REQUIRED
        }

        val maxTestFoodHours = requiredFastingTests.maxOfOrNull { it.fastingHours } ?: 0
        val waterDisallowedTests = requiredFastingTests.filter { !it.waterAllowed }
        val maxTestWaterHours = waterDisallowedTests.maxOfOrNull { it.fastingHours } ?: 0

        val hasFasting = procedureRequiresFasting || requiredFastingTests.isNotEmpty()
        val effectiveFoodHours = if (hasFasting) maxOf(procedureFoodHours, maxTestFoodHours) else 0
        val effectiveWaterHours = if (hasFasting) maxOf(procedureWaterHours, maxTestWaterHours) else 0

        val fastingCauses = buildList {
            if (procedureRequiresFasting) {
                add("${rule.procedureName} (${procedureFoodHours}h)")
            }
            requiredFastingTests.forEach { test ->
                add("${test.displayName} (${test.fastingHours}h)")
            }
        }

        val stopFoodMs = apptMs - effectiveFoodHours * HOUR_MS
        val stopWaterMs = apptMs - effectiveWaterHours * HOUR_MS

        val combinedFastingNote = when {
            hasFasting -> {
                val causesText = "Required for: ${fastingCauses.joinToString(", ")}."
                val requiredNotes = requiredFastingTests
                    .mapNotNull { it.patientNote.trim().takeIf(String::isNotEmpty) }
                    .distinct()
                    .joinToString(" ")
                val waterText = if (effectiveWaterHours == 0 && !requiredNotes.contains("water", ignoreCase = true)) {
                    "Plain water is allowed."
                } else {
                    ""
                }
                listOf(causesText, rule.fastingNote.trim(), requiredNotes, waterText)
                    .filter { it.isNotEmpty() }
                    .joinToString(" ")
            }
            patientDependentTests.isNotEmpty() -> {
                val names = patientDependentTests.joinToString(", ") { it.displayName }
                "Food timing for $names depends on your individual profile — confirm with your doctor or lab."
            }
            notRequiredTests.isNotEmpty() -> {
                val names = notRequiredTests.joinToString(", ") { it.displayName }
                "No fasting required for $names."
            }
            else -> rule.fastingNote
        }

        val fastingInfo = FastingWindowInfo(
            hasFasting = hasFasting,
            stopFoodEpochMs = stopFoodMs,
            stopWaterEpochMs = stopWaterMs,
            formattedStopFood = when {
                hasFasting -> formatDateTime(stopFoodMs, timeZone)
                patientDependentTests.isNotEmpty() -> "Confirm with doctor/lab"
                else -> "No fasting required"
            },
            formattedStopWater = if (effectiveWaterHours > 0) formatDateTime(stopWaterMs, timeZone) else "Allowed until check-in",
            fastingNote = combinedFastingNote
        )

        if (hasFasting) {
            val foodId = "fasting_food_${rule.procedureCode}"
            items.add(
                ChecklistItem(
                    id = foodId,
                    title = "Stop eating solid food by ${formatTimeOnly(stopFoodMs, timeZone)}",
                    detail = "No solid food, milk, or heavy drinks after ${formatDateTime(stopFoodMs, timeZone)} (${effectiveFoodHours}h before visit). $combinedFastingNote".trim(),
                    category = ChecklistCategory.FASTING,
                    phase = phaseForOffsetMs(apptMs, stopFoodMs),
                    dueEpochMs = stopFoodMs,
                    formattedDueTime = formatDateTime(stopFoodMs, timeZone),
                    completed = foodId in completedSet
                )
            )
            if (effectiveWaterHours > 0) {
                val waterId = "fasting_water_${rule.procedureCode}"
                items.add(
                    ChecklistItem(
                        id = waterId,
                        title = "Stop drinking water by ${formatTimeOnly(stopWaterMs, timeZone)}",
                        detail = "Plain clear water is allowed until ${formatDateTime(stopWaterMs, timeZone)} (${effectiveWaterHours}h before visit). After that, keep your stomach completely empty.",
                        category = ChecklistCategory.FASTING,
                        phase = TimelinePhase.MORNING_OF,
                        dueEpochMs = stopWaterMs,
                        formattedDueTime = formatDateTime(stopWaterMs, timeZone),
                        completed = waterId in completedSet
                    )
                )
            }
        } else if (patientDependentTests.isNotEmpty()) {
            val confirmId = "fasting_confirm_${rule.procedureCode}"
            val testNames = patientDependentTests.joinToString(", ") { it.displayName }
            val notes = patientDependentTests.mapNotNull { it.patientNote.takeIf(String::isNotBlank) }.joinToString(" ")
            val dueMs = apptMs - DAY_MS
            items.add(
                ChecklistItem(
                    id = confirmId,
                    title = "Confirm food timing for $testNames with your doctor or lab",
                    detail = notes.ifBlank {
                        "Whether to eat before or after $testNames depends on the patient — confirm with your doctor or lab."
                    },
                    category = ChecklistCategory.FASTING,
                    phase = TimelinePhase.ONE_DAY_BEFORE,
                    dueEpochMs = dueMs,
                    formattedDueTime = "Confirm by ${formatDateOnly(dueMs, timeZone)}",
                    requiresDoctorConfirmation = true,
                    completed = confirmId in completedSet
                )
            )
        }

        // 2. Pre-visit Labs & Tests (procedure requirements + per-test catalog rules)
        applicableLabs.forEach { (idx, lab) ->
            val filter = lab.conditionFilter.trim().lowercase(Locale.ENGLISH)
            val dueMs = apptMs - lab.deadlineDaysBefore * DAY_MS
            val itemId = "lab_${rule.procedureCode}_$idx"
            val uploaded = appointment.uploadedFileForItem(itemId)
            items.add(
                ChecklistItem(
                    id = itemId,
                    title = "Complete ${lab.labName}",
                    detail = "${lab.details} Complete at least ${lab.deadlineDaysBefore} day(s) before your visit (by ${formatDateOnly(dueMs, timeZone)}) and upload your report.",
                    category = ChecklistCategory.LABS,
                    phase = if (lab.deadlineDaysBefore >= 2) TimelinePhase.SEVEN_DAYS_BEFORE else TimelinePhase.ONE_DAY_BEFORE,
                    dueEpochMs = dueMs,
                    formattedDueTime = "By ${formatDateOnly(dueMs, timeZone)}",
                    requiresUpload = true,
                    highRisk = filter.contains("kidney") || lab.labName.contains("creatinine", ignoreCase = true) || lab.labName.contains("inr", ignoreCase = true),
                    completed = itemId in completedSet || uploaded != null,
                    uploadedFileName = uploaded
                )
            )
        }

        // 2b. Per-Test Catalog Checklist Items (NO_FASTING info, PATIENT_DEPENDENT note, MORNING_AFTER_WAKE, Clinical Indication)
        linkedTests.forEach { test ->
            val codeKey = test.testCode.trim().lowercase(Locale.ENGLISH)
            when (test.parsedFastingPolicy()) {
                FastingPolicy.NOT_REQUIRED -> {
                    val infoId = "test_nofast_$codeKey"
                    val dueMs = apptMs - DAY_MS
                    val noteSuffix = if (hasFasting) {
                        " Note: fasting is still required for ${fastingCauses.joinToString(", ")}."
                    } else {
                        ""
                    }
                    val baseNote = test.patientNote.ifBlank { "Can be done after food; no fasting needed." }
                    items.add(
                        ChecklistItem(
                            id = infoId,
                            title = "No fasting needed for ${test.displayName}",
                            detail = "$baseNote$noteSuffix".trim(),
                            category = ChecklistCategory.LABS,
                            phase = TimelinePhase.ONE_DAY_BEFORE,
                            dueEpochMs = dueMs,
                            formattedDueTime = "Info • ${test.testCode}",
                            requiresUpload = false,
                            completed = infoId in completedSet
                        )
                    )
                }
                FastingPolicy.PATIENT_DEPENDENT -> {
                    // When a stricter fasting requirement already emitted the combined FASTING card,
                    // still surface the patient-dependent guidance if it isn't already covered by a morning window item
                    if (hasFasting && test.parsedCollectionWindow() != CollectionWindow.MORNING_AFTER_WAKE) {
                        val depId = "test_confirm_$codeKey"
                        val dueMs = apptMs - DAY_MS
                        items.add(
                            ChecklistItem(
                                id = depId,
                                title = "Confirm food timing for ${test.displayName} with your doctor or lab",
                                detail = test.patientNote.ifBlank {
                                    "Confirm with your doctor or lab whether special food or medication timing applies for ${test.displayName}."
                                },
                                category = ChecklistCategory.LABS,
                                phase = TimelinePhase.ONE_DAY_BEFORE,
                                dueEpochMs = dueMs,
                                formattedDueTime = "Confirm by ${formatDateOnly(dueMs, timeZone)}",
                                requiresDoctorConfirmation = true,
                                requiresUpload = false,
                                completed = depId in completedSet
                            )
                        )
                    }
                }
                FastingPolicy.REQUIRED -> {
                    // Covered by the single combined fasting checklist item above.
                }
            }

            if (test.parsedCollectionWindow() == CollectionWindow.MORNING_AFTER_WAKE) {
                val minH = test.wakeToDrawMinHours.coerceAtLeast(1)
                val maxH = test.wakeToDrawMaxHours.coerceAtLeast(minH)
                val earliestWakeMs = apptMs - maxH * HOUR_MS
                val latestWakeMs = apptMs - minH * HOUR_MS
                val wakeWindowText = "${formatTimeOnly(earliestWakeMs, timeZone)} – ${formatTimeOnly(latestWakeMs, timeZone)}"
                val drawTimeText = formatTimeOnly(apptMs, timeZone)
                val windowId = "test_window_$codeKey"
                val extraNote = test.patientNote.trim()
                items.add(
                    ChecklistItem(
                        id = windowId,
                        title = "Get blood drawn first thing in the morning, about $minH to $maxH hours after waking up",
                        detail = "For ${test.displayName} scheduled at $drawTimeText, aim to wake up between $wakeWindowText (suggested draw window: $minH–$maxH hours after waking). $extraNote".trim(),
                        category = ChecklistCategory.LABS,
                        phase = TimelinePhase.MORNING_OF,
                        dueEpochMs = latestWakeMs,
                        formattedDueTime = "Wake $wakeWindowText • Draw $drawTimeText",
                        requiresDoctorConfirmation = test.parsedFastingPolicy() == FastingPolicy.PATIENT_DEPENDENT && hasFasting,
                        requiresUpload = false,
                        completed = windowId in completedSet
                    )
                )
            }

            if (test.requiresClinicalIndication) {
                val indId = "test_indication_$codeKey"
                val dueMs = apptMs - DAY_MS
                if (!hasRecordedClinicalIndication) {
                    items.add(
                        ChecklistItem(
                            id = indId,
                            title = "Confirm clinical indication for ${test.displayName}",
                            detail = "No clinical indication is listed on this appointment yet. Please bring your doctor's reason for ordering ${test.displayName} or confirm with ${appointment.doctorName}. ${test.patientNote}".trim(),
                            category = ChecklistCategory.LABS,
                            phase = TimelinePhase.ONE_DAY_BEFORE,
                            dueEpochMs = dueMs,
                            formattedDueTime = "Confirm by ${formatDateOnly(dueMs, timeZone)}",
                            requiresDoctorConfirmation = true,
                            requiresUpload = false,
                            completed = indId in completedSet
                        )
                    )
                } else {
                    items.add(
                        ChecklistItem(
                            id = indId,
                            title = "Bring doctor's order with clinical indication for ${test.displayName}",
                            detail = "Recorded clinical profile: ${appointment.conditions.joinToString(", ")}. ${test.patientNote}".trim(),
                            category = ChecklistCategory.LABS,
                            phase = TimelinePhase.ONE_DAY_BEFORE,
                            dueEpochMs = dueMs,
                            formattedDueTime = "Pack by ${formatDateOnly(dueMs, timeZone)}",
                            requiresUpload = false,
                            completed = indId in completedSet
                        )
                    )
                }
            }
        }

        // 3. Conditional Medication Adjustments (ALWAYS marked requiresDoctorConfirmation = true)
        rule.parsedMedicationRules().forEachIndexed { idx, medRule ->
            val trigger = medRule.triggerMedOrCondition.trim().lowercase(Locale.ENGLISH)
            val matchesMed = normalizedMeds.any { it.contains(trigger) || trigger.contains(it) }
            val matchesCond = normalizedConditions.any { it.contains(trigger) || trigger.contains(it) }

            if (trigger.isNotEmpty() && (matchesMed || matchesCond)) {
                val dueMs = if (medRule.daysBefore == 0) {
                    apptMs - 4 * HOUR_MS
                } else {
                    apptMs - medRule.daysBefore * DAY_MS
                }
                val itemId = "med_${rule.procedureCode}_$idx"
                val phase = when {
                    medRule.daysBefore >= 2 -> TimelinePhase.SEVEN_DAYS_BEFORE
                    medRule.daysBefore == 1 -> TimelinePhase.ONE_DAY_BEFORE
                    else -> TimelinePhase.MORNING_OF
                }
                val timingLabel = when (medRule.daysBefore) {
                    0 -> "Morning of ${formatDateOnly(apptMs, timeZone)}"
                    1 -> "1 day before (${formatDateOnly(dueMs, timeZone)})"
                    else -> "${medRule.daysBefore} days before (${formatDateOnly(dueMs, timeZone)})"
                }
                items.add(
                    ChecklistItem(
                        id = itemId,
                        title = "${medRule.triggerMedOrCondition}: ${medRule.actionSummary}",
                        detail = "Personalized for your medication profile (${medRule.triggerMedOrCondition}). Target timing: $timingLabel. Confirm exact dosing or hold schedule with ${appointment.doctorName}.",
                        category = ChecklistCategory.MEDICATION,
                        phase = phase,
                        dueEpochMs = dueMs,
                        formattedDueTime = timingLabel,
                        requiresDoctorConfirmation = true,
                        highRisk = medRule.highRisk || BLOOD_THINNER_KEYWORDS.any { trigger.contains(it) },
                        completed = itemId in completedSet
                    )
                )
            }
        }

        // 4. Safety Profile Alerts (Pregnancy, Allergies, Mobility)
        if (appointment.parsedPregnantStatus() == PregnantStatus.YES) {
            val pregId = "safety_pregnancy_${rule.procedureCode}"
            val dueMs = apptMs - 2 * DAY_MS
            items.add(
                ChecklistItem(
                    id = pregId,
                    title = "Notify radiology/procedure team of pregnancy",
                    detail = "Call ${appointment.department} before your appointment so ${appointment.doctorName} can confirm safe imaging or sedation protocols during pregnancy.",
                    category = ChecklistCategory.MEDICATION,
                    phase = TimelinePhase.SEVEN_DAYS_BEFORE,
                    dueEpochMs = dueMs,
                    formattedDueTime = "Before ${formatDateOnly(dueMs, timeZone)}",
                    requiresDoctorConfirmation = true,
                    highRisk = true,
                    completed = pregId in completedSet
                )
            )
        }

        val allergyClean = appointment.allergies.trim()
        if (allergyClean.isNotEmpty() && !allergyClean.equals("none", ignoreCase = true)) {
            val allergyId = "safety_allergy_${rule.procedureCode}"
            val dueMs = apptMs - DAY_MS
            items.add(
                ChecklistItem(
                    id = allergyId,
                    title = "Confirm allergy alert ($allergyClean) with care team",
                    detail = "Your profile lists allergy: $allergyClean. Verify pre-medication or alternative dye/latex-free supplies with ${appointment.doctorName}.",
                    category = ChecklistCategory.MEDICATION,
                    phase = TimelinePhase.ONE_DAY_BEFORE,
                    dueEpochMs = dueMs,
                    formattedDueTime = "By ${formatDateOnly(dueMs, timeZone)}",
                    requiresDoctorConfirmation = true,
                    highRisk = allergyClean.contains("contrast", ignoreCase = true) || allergyClean.contains("iodine", ignoreCase = true),
                    completed = allergyId in completedSet
                )
            )
        }

        // 5. Required Documents
        rule.requiredDocuments.forEachIndexed { idx, docName ->
            val itemId = "doc_${rule.procedureCode}_$idx"
            val dueMs = apptMs - 16 * HOUR_MS
            val needsUpload = docName.contains("ID", ignoreCase = true) ||
                docName.contains("report", ignoreCase = true) ||
                docName.contains("insurance", ignoreCase = true) ||
                docName.contains("referral", ignoreCase = true)
            val uploaded = appointment.uploadedFileForItem(itemId)
            items.add(
                ChecklistItem(
                    id = itemId,
                    title = "Prepare: $docName",
                    detail = "Keep your $docName ready in your visit folder (or upload a copy ahead of time for faster check-in at ${appointment.department}).",
                    category = ChecklistCategory.DOCUMENTS,
                    phase = TimelinePhase.ONE_DAY_BEFORE,
                    dueEpochMs = dueMs,
                    formattedDueTime = "Pack by ${formatDateOnly(dueMs, timeZone)}",
                    requiresUpload = needsUpload,
                    completed = itemId in completedSet || uploaded != null,
                    uploadedFileName = uploaded
                )
            )
        }

        // 6. Arrival & Logistics
        val arrivalMs = apptMs - rule.arriveEarlyMinutes * MINUTE_MS
        val arriveId = "log_arrive_${rule.procedureCode}"
        items.add(
            ChecklistItem(
                id = arriveId,
                title = "Arrive by ${formatTimeOnly(arrivalMs, timeZone)} (${rule.arriveEarlyMinutes} min early)",
                detail = "Check in at ${appointment.department} reception with ${appointment.doctorName}'s team by ${formatDateTime(arrivalMs, timeZone)}.",
                category = ChecklistCategory.LOGISTICS,
                phase = TimelinePhase.AT_HOSPITAL,
                dueEpochMs = arrivalMs,
                formattedDueTime = formatDateTime(arrivalMs, timeZone),
                completed = arriveId in completedSet
            )
        )

        if (rule.escortRequired) {
            val escortId = "log_escort_${rule.procedureCode}"
            items.add(
                ChecklistItem(
                    id = escortId,
                    title = "Arrange an adult escort for discharge",
                    detail = "Sedation or eye drops are used for ${rule.procedureName}. You cannot drive yourself home; bring a family member or caregiver.",
                    category = ChecklistCategory.LOGISTICS,
                    phase = TimelinePhase.ONE_DAY_BEFORE,
                    dueEpochMs = apptMs - DAY_MS,
                    formattedDueTime = "Confirm by ${formatDateOnly(apptMs - DAY_MS, timeZone)}",
                    completed = escortId in completedSet
                )
            )
        }

        rule.logistics.forEachIndexed { idx, tip ->
            val itemId = "log_${rule.procedureCode}_$idx"
            val dueMs = apptMs - 2 * HOUR_MS
            items.add(
                ChecklistItem(
                    id = itemId,
                    title = tip,
                    detail = "Day-of preparation step for ${rule.procedureName}.",
                    category = ChecklistCategory.LOGISTICS,
                    phase = TimelinePhase.MORNING_OF,
                    dueEpochMs = dueMs,
                    formattedDueTime = "Morning of ${formatDateOnly(apptMs, timeZone)}",
                    completed = itemId in completedSet
                )
            )
        }

        val mobilityClean = appointment.mobilityNeeds.trim()
        if (mobilityClean.isNotEmpty() && !mobilityClean.equals("none", ignoreCase = true)) {
            val mobId = "log_mobility_${rule.procedureCode}"
            items.add(
                ChecklistItem(
                    id = mobId,
                    title = "Mobility support requested: $mobilityClean",
                    detail = "Hospital reception has been alerted to arrange $mobilityClean upon your arrival at ${formatTimeOnly(arrivalMs, timeZone)}.",
                    category = ChecklistCategory.LOGISTICS,
                    phase = TimelinePhase.AT_HOSPITAL,
                    dueEpochMs = arrivalMs,
                    formattedDueTime = formatTimeOnly(arrivalMs, timeZone),
                    completed = mobId in completedSet
                )
            )
        }

        // 6b. Medical Safety Fallback: never invent or assume instructions if none are configured
        val hasAnyConfiguredGuidance = hasFasting ||
            linkedTests.isNotEmpty() ||
            applicableLabs.isNotEmpty() ||
            rule.parsedMedicationRules().isNotEmpty() ||
            rule.requiredDocuments.isNotEmpty() ||
            rule.logistics.isNotEmpty() ||
            rule.fastingNote.isNotBlank()

        if (!hasAnyConfiguredGuidance) {
            val fallbackId = "fallback_provider_${rule.procedureCode.ifBlank { "unknown" }}"
            val dueMs = apptMs - DAY_MS
            items.add(
                ChecklistItem(
                    id = fallbackId,
                    title = UNAVAILABLE_INSTRUCTIONS_MESSAGE,
                    detail = "No approved preparation protocol is currently stored for ${appointment.procedureName.ifBlank { "this appointment" }}. $UNAVAILABLE_INSTRUCTIONS_MESSAGE",
                    category = ChecklistCategory.LOGISTICS,
                    phase = TimelinePhase.ONE_DAY_BEFORE,
                    dueEpochMs = dueMs,
                    formattedDueTime = "Confirm with care team",
                    requiresDoctorConfirmation = true,
                    completed = fallbackId in completedSet
                )
            )
        }

        // Chronological sorting (phase first, then dueEpochMs)
        val sortedItems = items.sortedWith(compareBy<ChecklistItem> { it.phase.order }.thenBy { it.dueEpochMs })

        // Readiness %
        val totalCount = sortedItems.size.coerceAtLeast(1)
        val doneCount = sortedItems.count { it.completed }
        val readinessPercent = ((doneCount.toDouble() / totalCount.toDouble()) * 100.0).roundToInt()

        // High-Risk Auto-Flagging
        val riskFlags = evaluateRiskFlags(appointment, sortedItems, nowEpochMs)

        // Overall Readiness Status Badge
        val status = when {
            appointment.rescheduleRequested -> ReadinessStatus.AT_RISK
            riskFlags.any { it.severity == RiskSeverity.CRITICAL } -> ReadinessStatus.AT_RISK
            !appointment.portalOpened && doneCount == 0 -> ReadinessStatus.NOT_OPENED
            readinessPercent == 100 -> ReadinessStatus.READY
            else -> ReadinessStatus.PARTIALLY_READY
        }

        // Reminder simulation schedule (T-7d, T-2d, T-1d, T-3h)
        val reminders = buildSimulatedReminders(appointment, fastingInfo, sortedItems, nowEpochMs, timeZone)

        return PatientPreparationPlan(
            appointment = appointment,
            rule = rule,
            items = sortedItems,
            fastingWindow = fastingInfo,
            readinessPercent = readinessPercent,
            readinessStatus = status,
            riskFlags = riskFlags,
            simulatedReminders = reminders
        )
    }

    fun evaluateRiskFlags(
        appointment: Appointment,
        items: List<ChecklistItem>,
        nowEpochMs: Long
    ): List<RiskFlag> {
        val flags = mutableListOf<RiskFlag>()
        val hoursUntilAppt = (appointment.appointmentEpochMs - nowEpochMs).toDouble() / HOUR_MS.toDouble()

        if (appointment.rescheduleRequested) {
            val detail = appointment.rescheduleReason.ifBlank { "Patient reported difficulty following preparation" }
            flags.add(RiskFlag(RiskSeverity.CRITICAL, "Reschedule requested: $detail"))
        }

        // Blood thinner unconfirmed
        val onBloodThinner = appointment.medications.any { med ->
            val lower = med.lowercase(Locale.ENGLISH)
            BLOOD_THINNER_KEYWORDS.any { lower.contains(it) }
        }
        val unconfirmedHighRiskMeds = items.filter { it.category == ChecklistCategory.MEDICATION && it.highRisk && !it.completed }
        if (onBloodThinner && unconfirmedHighRiskMeds.isNotEmpty()) {
            flags.add(
                RiskFlag(
                    RiskSeverity.CRITICAL,
                    "On blood thinner (${appointment.medications.joinToString()}) with no doctor confirmation"
                )
            )
        } else if (unconfirmedHighRiskMeds.isNotEmpty() && hoursUntilAppt <= 48.0) {
            flags.add(
                RiskFlag(
                    RiskSeverity.CRITICAL,
                    "High-risk medication adjustment unconfirmed within 48h (${unconfirmedHighRiskMeds.first().title})"
                )
            )
        }

        // Labs not uploaded within 48h (only pre-visit labs that actually require report upload)
        val pendingLabs = items.filter {
            it.category == ChecklistCategory.LABS && it.requiresUpload && it.uploadedFileName == null && !it.completed
        }
        if (pendingLabs.isNotEmpty() && hoursUntilAppt <= 48.0) {
            flags.add(
                RiskFlag(
                    RiskSeverity.CRITICAL,
                    "Required lab (${pendingLabs.first().title}) not uploaded within 48h of procedure"
                )
            )
        }

        // Clinical indication missing for tests that require one (e.g., LFT, KFT)
        val missingIndicationItems = items.filter {
            it.id.startsWith("test_indication_") && it.requiresDoctorConfirmation && !it.completed
        }
        missingIndicationItems.forEach { item ->
            flags.add(
                RiskFlag(
                    RiskSeverity.WARNING,
                    "Missing clinical indication: ${item.title}"
                )
            )
        }

        // Portal not opened within 24h
        if (!appointment.portalOpened && hoursUntilAppt <= 24.0) {
            flags.add(
                RiskFlag(
                    RiskSeverity.CRITICAL,
                    "Patient has not opened preparation guide (<24h to appointment)"
                )
            )
        } else if (!appointment.portalOpened && hoursUntilAppt <= 48.0) {
            flags.add(
                RiskFlag(
                    RiskSeverity.WARNING,
                    "Preparation link not yet opened"
                )
            )
        }

        return flags
    }

    private fun buildSimulatedReminders(
        appointment: Appointment,
        fastingInfo: FastingWindowInfo,
        items: List<ChecklistItem>,
        nowEpochMs: Long,
        timeZone: TimeZone
    ): List<ReminderSimulationItem> {
        if (appointment.parsedBookingStatus() == AppointmentStatus.CANCELLED) {
            return emptyList()
        }
        val apptMs = appointment.appointmentEpochMs
        val firstLab = items.firstOrNull { it.category == ChecklistCategory.LABS }?.title
        val firstMed = items.firstOrNull { it.category == ChecklistCategory.MEDICATION }?.title

        val entries = listOf(
            Triple(
                "T-7d",
                apptMs - 7 * DAY_MS,
                Pair(
                    "WhatsApp",
                    "Hi ${appointment.patientName}, your ${appointment.procedureName} is in 7 days (${formatDateOnly(apptMs, timeZone)}). ${firstLab ?: "Open your PreVisit checklist"} & review medications with ${appointment.doctorName}."
                )
            ),
            Triple(
                "T-2d",
                apptMs - 2 * DAY_MS,
                Pair(
                    "SMS",
                    "PreVisit Reminder: 2 days until ${appointment.procedureName}. ${firstMed ?: "Please upload lab reports and pack your ID/insurance card."} Code: ${appointment.accessCode}."
                )
            ),
            Triple(
                "T-1d",
                apptMs - DAY_MS,
                Pair(
                    "WhatsApp",
                    "Tomorrow is your ${appointment.procedureName}. ${if (fastingInfo.hasFasting) "Fasting starts: stop eating by ${fastingInfo.formattedStopFood}." else "No fasting needed."} Tap PreVisit to confirm."
                )
            ),
            Triple(
                "T-3h",
                apptMs - 3 * HOUR_MS,
                Pair(
                    "SMS",
                    "See you soon! ${if (fastingInfo.hasFasting) "Water cutoff: ${fastingInfo.formattedStopWater}. " else ""}Check in at ${appointment.department} for ${appointment.procedureName}."
                )
            )
        )

        return entries.map { (offset, scheduledMs, channelMsg) ->
            ReminderSimulationItem(
                offsetLabel = offset,
                channel = channelMsg.first,
                scheduledEpochMs = scheduledMs,
                scheduledTimeText = formatDateTime(scheduledMs, timeZone),
                messagePreview = channelMsg.second,
                delivered = scheduledMs <= nowEpochMs
            )
        }
    }

    fun computeAnalytics(plans: List<PatientPreparationPlan>, nowEpochMs: Long = System.currentTimeMillis()): StaffAnalytics {
        if (plans.isEmpty()) {
            return StaffAnalytics(0, 0, 0, 0, 0, emptyList())
        }
        val within24h = plans.filter { (it.appointment.appointmentEpochMs - nowEpochMs) <= 48 * HOUR_MS }
        val pool = within24h.ifEmpty { plans }
        val readyCount = pool.count { it.readinessStatus == ReadinessStatus.READY || it.readinessPercent >= 75 }
        val readyPct = ((readyCount.toDouble() / pool.size.toDouble()) * 100.0).roundToInt()

        val highRisk = plans.count { it.readinessStatus == ReadinessStatus.AT_RISK }
        val reschedules = plans.count { it.appointment.rescheduleRequested }
        val avoided = plans.count { it.readinessPercent >= 50 || it.riskFlags.isNotEmpty() }.coerceAtLeast(1)

        val missedFrequency = mutableMapOf<String, Int>()
        plans.forEach { plan ->
            plan.items.filter { !it.completed }.forEach { item ->
                val bucket = when (item.category) {
                    ChecklistCategory.LABS -> "Pre-visit lab upload"
                    ChecklistCategory.MEDICATION -> "Medication doctor confirmation"
                    ChecklistCategory.FASTING -> "Fasting window acknowledgment"
                    ChecklistCategory.DOCUMENTS -> "ID / Insurance document prep"
                    ChecklistCategory.LOGISTICS -> "Arrival & escort arrangement"
                }
                missedFrequency[bucket] = (missedFrequency[bucket] ?: 0) + 1
            }
        }

        val topMissed = missedFrequency.entries
            .sortedByDescending { it.value }
            .take(3)
            .map { it.key to it.value }

        return StaffAnalytics(
            totalUpcoming = plans.size,
            readyPercentWithin24h = readyPct,
            estimatedCancellationsAvoided = avoided,
            highRiskCount = highRisk,
            rescheduleCount = reschedules,
            topMissedItems = topMissed
        )
    }

    /**
     * Builds the patient's 4-stage reminder cadence (On Booking, 24–48h Before, Night Before,
     * 2–3h Before) plus Follow-Up reminders when present.
     * Strictly suppresses reminders for CANCELLED appointments and respects channel preferences.
     */
    fun buildSmartNotificationSchedule(
        plans: List<PatientPreparationPlan>,
        templates: List<NotificationTemplate> = SeedData.defaultNotificationTemplates(),
        profile: PatientProfile = SeedData.defaultPatientProfile(),
        nowEpochMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = HOSPITAL_TIME_ZONE
    ): List<SmartNotificationItem> {
        val channels = buildList {
            if (profile.notifyInApp) add("In-App")
            if (profile.notifyPush) add("Push")
            if (profile.notifySms) add("SMS")
            if (profile.notifyEmail) add("Email")
        }.ifEmpty { listOf("In-App") }

        val templateByStage = templates.associateBy { it.stageKey.trim().uppercase(Locale.ENGLISH) }
        val results = mutableListOf<SmartNotificationItem>()

        plans.forEach { plan ->
            val appt = plan.appointment
            val status = appt.parsedBookingStatus()
            if (status == AppointmentStatus.CANCELLED) {
                return@forEach
            }

            val apptMs = appt.appointmentEpochMs
            val dateTimeText = formatDateTime(apptMs, timeZone)
            val fastingSummary = if (plan.fastingWindow.hasFasting) {
                "Stop eating by ${plan.fastingWindow.formattedStopFood}."
            } else {
                "No fasting required for this visit."
            }
            val waterSummary = if (plan.fastingWindow.hasFasting) {
                "Water guidance: ${plan.fastingWindow.formattedStopWater}."
            } else {
                "Stay comfortably hydrated."
            }

            fun renderTemplate(stageKey: String, defaultBody: String): String {
                val tpl = templateByStage[stageKey]
                val raw = tpl?.bodyTemplate?.takeIf { it.isNotBlank() } ?: defaultBody
                return raw
                    .replace("{procedure}", appt.procedureName)
                    .replace("{doctor}", appt.doctorName)
                    .replace("{hospital}", appt.hospitalName.ifBlank { "DSU Hospital" })
                    .replace("{location}", appt.location.ifBlank { appt.department })
                    .replace("{dateTime}", dateTimeText)
                    .replace("{code}", appt.accessCode)
                    .replace("{fastingSummary}", fastingSummary)
                    .replace("{waterSummary}", waterSummary)
                    .replace("{followUpSummary}", appt.followUpInstructions.ifBlank { "Check your report status and follow-up date." })
            }

            fun isStageEnabled(stageKey: String): Boolean {
                return templateByStage[stageKey]?.enabled ?: true
            }

            if (status != AppointmentStatus.COMPLETED) {
                if (isStageEnabled("ON_BOOKING")) {
                    val onBookingMs = minOf(nowEpochMs, apptMs - 48 * HOUR_MS)
                    results.add(
                        SmartNotificationItem(
                            id = "notif_${appt.id}_on_booking",
                            appointmentId = appt.id,
                            appointmentTitle = appt.procedureName,
                            stageLabel = "On Booking",
                            title = templateByStage["ON_BOOKING"]?.title ?: "Booking Confirmation & Initial Preparation",
                            message = renderTemplate(
                                "ON_BOOKING",
                                "Confirmed: ${appt.procedureName} with ${appt.doctorName} on $dateTimeText. Review your Before Your Visit guide."
                            ),
                            scheduledEpochMs = onBookingMs,
                            scheduledTimeText = "Sent on booking",
                            channels = channels,
                            sent = true,
                            isFollowUp = false
                        )
                    )
                }

                if (isStageEnabled("PRE_24_48H")) {
                    val hours = (templateByStage["PRE_24_48H"]?.hoursBefore ?: 36).coerceIn(24, 48)
                    val ms = apptMs - hours * HOUR_MS
                    results.add(
                        SmartNotificationItem(
                            id = "notif_${appt.id}_24_48h",
                            appointmentId = appt.id,
                            appointmentTitle = appt.procedureName,
                            stageLabel = "24–48h Before",
                            title = templateByStage["PRE_24_48H"]?.title ?: "24–48 Hours Before Visit",
                            message = renderTemplate(
                                "PRE_24_48H",
                                "Upcoming: ${appt.procedureName} on $dateTimeText. Check labs and medication confirmations."
                            ),
                            scheduledEpochMs = ms,
                            scheduledTimeText = formatDateTime(ms, timeZone),
                            channels = channels,
                            sent = ms <= nowEpochMs,
                            isFollowUp = false
                        )
                    )
                }

                if (isStageEnabled("NIGHT_BEFORE")) {
                    val hours = (templateByStage["NIGHT_BEFORE"]?.hoursBefore ?: 14).coerceIn(10, 20)
                    val ms = apptMs - hours * HOUR_MS
                    results.add(
                        SmartNotificationItem(
                            id = "notif_${appt.id}_night_before",
                            appointmentId = appt.id,
                            appointmentTitle = appt.procedureName,
                            stageLabel = "Night Before",
                            title = templateByStage["NIGHT_BEFORE"]?.title ?: "Night Before Preparation Checklist",
                            message = renderTemplate(
                                "NIGHT_BEFORE",
                                "Tomorrow is your ${appt.procedureName}. $fastingSummary"
                            ),
                            scheduledEpochMs = ms,
                            scheduledTimeText = formatDateTime(ms, timeZone),
                            channels = channels,
                            sent = ms <= nowEpochMs,
                            isFollowUp = false
                        )
                    )
                }

                if (isStageEnabled("PRE_2_3H")) {
                    val hours = (templateByStage["PRE_2_3H"]?.hoursBefore ?: 3).coerceIn(2, 4)
                    val ms = apptMs - hours * HOUR_MS
                    results.add(
                        SmartNotificationItem(
                            id = "notif_${appt.id}_2_3h",
                            appointmentId = appt.id,
                            appointmentTitle = appt.procedureName,
                            stageLabel = "2–3h Before",
                            title = templateByStage["PRE_2_3H"]?.title ?: "2–3 Hours Before Visit",
                            message = renderTemplate(
                                "PRE_2_3H",
                                "Final reminder for ${appt.procedureName}. $waterSummary"
                            ),
                            scheduledEpochMs = ms,
                            scheduledTimeText = formatDateTime(ms, timeZone),
                            channels = channels,
                            sent = ms <= nowEpochMs,
                            isFollowUp = false
                        )
                    )
                }
            }

            if (isStageEnabled("FOLLOW_UP") &&
                (appt.followUpDateText.isNotBlank() || appt.followUpInstructions.isNotBlank())
            ) {
                val followUpMs = maxOf(apptMs + DAY_MS, nowEpochMs + 12 * HOUR_MS)
                results.add(
                    SmartNotificationItem(
                        id = "notif_${appt.id}_follow_up",
                        appointmentId = appt.id,
                        appointmentTitle = appt.procedureName,
                        stageLabel = "Follow-Up",
                        title = templateByStage["FOLLOW_UP"]?.title ?: "Post-Visit Report & Follow-Up Reminder",
                        message = renderTemplate(
                            "FOLLOW_UP",
                            "Follow-up for ${appt.procedureName} (${appt.followUpDateText}): ${appt.followUpInstructions}"
                        ),
                        scheduledEpochMs = followUpMs,
                        scheduledTimeText = appt.followUpDateText.ifBlank { formatDateOnly(followUpMs, timeZone) },
                        channels = channels,
                        sent = false,
                        isFollowUp = true
                    )
                )
            }
        }

        return results.sortedBy { it.scheduledEpochMs }
    }

    fun computePatientDashboardSummary(
        appointments: List<Appointment>,
        reports: List<MedicalReport>,
        nowEpochMs: Long = System.currentTimeMillis()
    ): PatientDashboardSummary {
        val total = appointments.size
        val upcoming = appointments.count { appt ->
            val st = appt.parsedBookingStatus()
            st != AppointmentStatus.CANCELLED &&
                st != AppointmentStatus.COMPLETED &&
                appt.appointmentEpochMs >= nowEpochMs - 2 * HOUR_MS
        }
        val completed = appointments.count { it.parsedBookingStatus() == AppointmentStatus.COMPLETED }
        val pendingReports = reports.count { rep ->
            val st = rep.parsedStatus()
            st == ReportStatus.PENDING || st == ReportStatus.PROCESSING
        }
        return PatientDashboardSummary(
            totalAppointments = total,
            upcomingAppointments = upcoming,
            completedTests = completed,
            pendingReports = pendingReports
        )
    }

    fun computeStaffOverviewMetrics(
        plans: List<PatientPreparationPlan>,
        nowEpochMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = HOSPITAL_TIME_ZONE
    ): StaffOverviewMetrics {
        val nowCal = java.util.Calendar.getInstance(timeZone).apply { timeInMillis = nowEpochMs }
        val todayYear = nowCal.get(java.util.Calendar.YEAR)
        val todayDay = nowCal.get(java.util.Calendar.DAY_OF_YEAR)

        val uniquePatients = plans
            .map { plan ->
                plan.appointment.patientCode.ifBlank {
                    plan.appointment.patientName.trim().lowercase(Locale.ENGLISH)
                }
            }
            .filter { it.isNotBlank() }
            .toSet()
            .size

        val todaysAppointments = plans.count { plan ->
            val cal = java.util.Calendar.getInstance(timeZone).apply {
                timeInMillis = plan.appointment.appointmentEpochMs
            }
            cal.get(java.util.Calendar.YEAR) == todayYear &&
                cal.get(java.util.Calendar.DAY_OF_YEAR) == todayDay &&
                plan.appointment.parsedBookingStatus() != AppointmentStatus.CANCELLED
        }

        val upcomingAppointments = plans.count { plan ->
            val status = plan.appointment.parsedBookingStatus()
            status != AppointmentStatus.CANCELLED &&
                status != AppointmentStatus.COMPLETED &&
                plan.appointment.appointmentEpochMs >= nowEpochMs - 2 * HOUR_MS
        }

        val pendingPreparations = plans.count { plan ->
            val status = plan.appointment.parsedBookingStatus()
            status != AppointmentStatus.CANCELLED &&
                status != AppointmentStatus.COMPLETED &&
                plan.readinessStatus != ReadinessStatus.READY
        }

        val completedAppointments = plans.count {
            it.appointment.parsedBookingStatus() == AppointmentStatus.COMPLETED
        }

        val followUpCases = plans.count {
            it.appointment.followUpDateText.isNotBlank() ||
                it.appointment.followUpInstructions.isNotBlank()
        }

        return StaffOverviewMetrics(
            totalPatients = uniquePatients,
            todaysAppointments = todaysAppointments,
            upcomingAppointments = upcomingAppointments,
            pendingPreparations = pendingPreparations,
            completedAppointments = completedAppointments,
            followUpCases = followUpCases
        )
    }
}
