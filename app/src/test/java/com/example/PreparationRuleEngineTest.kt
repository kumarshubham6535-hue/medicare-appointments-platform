package com.example

import com.example.domain.Appointment
import com.example.domain.AppointmentSlot
import com.example.domain.AppointmentStatus
import com.example.domain.ChecklistCategory
import com.example.domain.FastingPolicy
import com.example.domain.MedicalReport
import com.example.domain.PatientProfile
import com.example.domain.PreparationRuleEngine
import com.example.domain.ProcedureRule
import com.example.domain.ReadinessStatus
import com.example.domain.ReportStatus
import com.example.domain.RiskSeverity
import com.example.domain.SeedData
import com.example.domain.TimelinePhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class PreparationRuleEngineTest {

    private val utc = TimeZone.getTimeZone("UTC")
    private val fixedNow = 1_765_400_000_000L
    private val labPanelApptTime = fixedNow + 24 * 3_600_000L

    private fun sampleLabPanelAppointment(
        testCodes: List<String>,
        conditions: List<String> = emptyList()
    ): Appointment = Appointment(
        id = "appt_lab_test",
        userId = "test",
        accessCode = "PV-9999",
        patientName = "Priya Sharma",
        patientAge = 44,
        patientDob = "1982-05-14",
        patientPhone = "9876543210",
        procedureId = "fasting_blood_test",
        procedureName = "Fasting Blood Test Panel",
        testCodes = testCodes,
        appointmentEpochMs = labPanelApptTime,
        department = "Pathology & Lab",
        doctorName = "Dr. Ananya Sharma",
        conditions = conditions,
        portalOpened = true
    )

    @Test
    fun `diabetic patient on insulin for endoscopy gets doctor-confirmation insulin rule and exact fasting cutoff`() {
        val rules = SeedData.defaultProcedureRules("test").associateBy { it.procedureCode }
        val ramesh = SeedData.defaultAppointments("test", fixedNow).first { it.id == "appt_ramesh_endoscopy" }
        val rule = rules.getValue("endoscopy")

        val plan = PreparationRuleEngine.generatePlan(ramesh, rule, fixedNow, utc)

        // Exact fasting cutoff calculation: 8h solid food, 2h water
        assertTrue(plan.fastingWindow.hasFasting)
        assertEquals(ramesh.appointmentEpochMs - 8 * 3_600_000L, plan.fastingWindow.stopFoodEpochMs)
        assertEquals(ramesh.appointmentEpochMs - 2 * 3_600_000L, plan.fastingWindow.stopWaterEpochMs)

        // Insulin & Metformin medication items must both require doctor confirmation
        val medItems = plan.items.filter { it.category == ChecklistCategory.MEDICATION }
        assertTrue(medItems.any { it.title.contains("Insulin", ignoreCase = true) && it.requiresDoctorConfirmation && it.highRisk })
        assertTrue(medItems.any { it.title.contains("Metformin", ignoreCase = true) && it.requiresDoctorConfirmation })
        assertTrue(medItems.all { it.requiresDoctorConfirmation })
    }

    @Test
    fun `warfarin patient for minor surgery is auto-flagged high risk until confirmed`() {
        val rules = SeedData.defaultProcedureRules("test").associateBy { it.procedureCode }
        val sunita = SeedData.defaultAppointments("test", fixedNow).first { it.id == "appt_sunita_surgery" }
        val rule = rules.getValue("minor_surgery")

        val plan = PreparationRuleEngine.generatePlan(sunita, rule, fixedNow, utc)

        assertEquals(ReadinessStatus.AT_RISK, plan.readinessStatus)
        assertTrue(plan.riskFlags.any { it.severity == RiskSeverity.CRITICAL && it.reason.contains("blood thinner", ignoreCase = true) })
        assertTrue(plan.items.any { it.title.contains("Warfarin", ignoreCase = true) && it.requiresDoctorConfirmation })
    }

    @Test
    fun `kidney disease patient for contrast MRI requires creatinine lab and flags when not uploaded within 48h`() {
        val rules = SeedData.defaultProcedureRules("test").associateBy { it.procedureCode }
        val arjun = SeedData.defaultAppointments("test", fixedNow).first { it.id == "appt_arjun_mri" }
        val rule = rules.getValue("mri_contrast")

        val plan = PreparationRuleEngine.generatePlan(arjun, rule, fixedNow, utc)

        assertTrue(plan.items.any { it.category == ChecklistCategory.LABS && it.title.contains("Creatinine", ignoreCase = true) })
        assertEquals(ReadinessStatus.AT_RISK, plan.readinessStatus)
        assertTrue(plan.riskFlags.any { it.severity == RiskSeverity.CRITICAL && it.reason.contains("not uploaded within 48h", ignoreCase = true) })
    }

    @Test
    fun `reschedule request flags patient as AT_RISK immediately`() {
        val rules = SeedData.defaultProcedureRules("test").associateBy { it.procedureCode }
        val kavitha = SeedData.defaultAppointments("test", fixedNow)
            .first { it.id == "appt_kavitha_colonoscopy" }
            .copy(rescheduleRequested = true, rescheduleReason = "Could not complete prep")
        val rule = rules.getValue("colonoscopy")

        val plan = PreparationRuleEngine.generatePlan(kavitha, rule, fixedNow, utc)

        assertEquals(ReadinessStatus.AT_RISK, plan.readinessStatus)
        assertTrue(plan.riskFlags.any { it.reason.contains("Reschedule requested", ignoreCase = true) })
    }

    @Test
    fun `reminders simulation generates 4 timed checkpoints T-7d T-2d T-1d T-3h`() {
        val rules = SeedData.defaultProcedureRules("test").associateBy { it.procedureCode }
        val kavitha = SeedData.defaultAppointments("test", fixedNow).first { it.id == "appt_kavitha_colonoscopy" }
        val plan = PreparationRuleEngine.generatePlan(kavitha, rules.getValue("colonoscopy"), fixedNow, utc)

        assertEquals(listOf("T-7d", "T-2d", "T-1d", "T-3h"), plan.simulatedReminders.map { it.offsetLabel })
        assertEquals(ReadinessStatus.READY, plan.readinessStatus)
        assertEquals(100, plan.readinessPercent)
    }

    @Test
    fun `FBS-only visit derives 8h fasting with plain water allowed and no water cutoff item`() {
        val rules = SeedData.defaultProcedureRules("test").associateBy { it.procedureCode }
        val appt = sampleLabPanelAppointment(testCodes = listOf("FBS"))
        val plan = PreparationRuleEngine.generatePlan(appt, rules.getValue("fasting_blood_test"), fixedNow, utc)

        assertTrue(plan.fastingWindow.hasFasting)
        assertEquals(appt.appointmentEpochMs - 8 * 3_600_000L, plan.fastingWindow.stopFoodEpochMs)
        assertEquals("Allowed until check-in", plan.fastingWindow.formattedStopWater)

        val fastingItems = plan.items.filter { it.category == ChecklistCategory.FASTING }
        assertEquals(1, fastingItems.size)
        assertTrue(fastingItems.first().detail.contains("Fasting Blood Sugar (FBS)"))
        assertFalse(fastingItems.any { it.title.contains("Stop drinking water", ignoreCase = true) })
    }

    @Test
    fun `HbA1c-only visit requires no fasting and shows explicit no fasting needed info item`() {
        val rules = SeedData.defaultProcedureRules("test").associateBy { it.procedureCode }
        val appt = sampleLabPanelAppointment(testCodes = listOf("HbA1c"))
        val plan = PreparationRuleEngine.generatePlan(appt, rules.getValue("fasting_blood_test"), fixedNow, utc)

        assertFalse(plan.fastingWindow.hasFasting)
        assertTrue(plan.items.none { it.category == ChecklistCategory.FASTING })
        assertTrue(
            plan.items.any {
                it.title.contains("No fasting needed", ignoreCase = true) &&
                    it.title.contains("HbA1c", ignoreCase = true)
            }
        )
    }

    @Test
    fun `CBC-only visit requires no fasting and shows routine no-fasting info item`() {
        val rules = SeedData.defaultProcedureRules("test").associateBy { it.procedureCode }
        val appt = sampleLabPanelAppointment(testCodes = listOf("CBC"))
        val plan = PreparationRuleEngine.generatePlan(appt, rules.getValue("fasting_blood_test"), fixedNow, utc)

        assertFalse(plan.fastingWindow.hasFasting)
        assertTrue(plan.items.none { it.category == ChecklistCategory.FASTING })
        assertTrue(
            plan.items.any {
                it.title.contains("No fasting needed", ignoreCase = true) &&
                    it.title.contains("Complete Blood Count (CBC)", ignoreCase = true)
            }
        )
        assertTrue(plan.riskFlags.none { it.severity == RiskSeverity.CRITICAL })
    }

    @Test
    fun `Thyroid visit generates morning after wake window and patient-dependent confirm note`() {
        val rules = SeedData.defaultProcedureRules("test").associateBy { it.procedureCode }
        val appt = sampleLabPanelAppointment(testCodes = listOf("THYROID_PROFILE"))
        val plan = PreparationRuleEngine.generatePlan(appt, rules.getValue("fasting_blood_test"), fixedNow, utc)

        assertFalse(plan.fastingWindow.hasFasting)
        val confirmItem = plan.items.firstOrNull {
            it.category == ChecklistCategory.FASTING &&
                it.title.contains("Confirm food timing", ignoreCase = true)
        }
        assertTrue("Expected patient-dependent fasting confirmation item", confirmItem != null)
        assertTrue(confirmItem!!.requiresDoctorConfirmation)
        assertTrue(confirmItem.detail.contains("confirm with your doctor or lab", ignoreCase = true))

        val morningItem = plan.items.firstOrNull {
            it.phase == TimelinePhase.MORNING_OF &&
                it.title.contains("1 to 2 hours after waking up", ignoreCase = true)
        }
        assertTrue("Expected MORNING_AFTER_WAKE item", morningItem != null)
        assertTrue(morningItem!!.formattedDueTime.contains("Wake"))
    }

    @Test
    fun `CBC plus FBS plus Thyroid combined visit uses strictest fasting in one combined instruction listing FBS`() {
        val rules = SeedData.defaultProcedureRules("test").associateBy { it.procedureCode }
        val appt = sampleLabPanelAppointment(testCodes = listOf("CBC", "FBS", "THYROID_PROFILE"))
        val plan = PreparationRuleEngine.generatePlan(appt, rules.getValue("fasting_blood_test"), fixedNow, utc)

        // Strictest fasting policy wins: FBS REQUIRED (8h) > Thyroid PATIENT_DEPENDENT > CBC NOT_REQUIRED
        assertTrue(plan.fastingWindow.hasFasting)
        assertEquals(appt.appointmentEpochMs - 8 * 3_600_000L, plan.fastingWindow.stopFoodEpochMs)

        // Exactly ONE combined fasting instruction listing which test caused it
        val fastingItems = plan.items.filter { it.category == ChecklistCategory.FASTING }
        assertEquals(1, fastingItems.size)
        assertTrue(fastingItems.first().detail.contains("Fasting Blood Sugar (FBS)"))

        // Thyroid morning window & CBC no-fasting info items are also present
        assertTrue(plan.items.any { it.title.contains("1 to 2 hours after waking up", ignoreCase = true) })
        assertTrue(plan.items.any { it.title.contains("No fasting needed for Complete Blood Count (CBC)", ignoreCase = true) })
    }

    @Test
    fun `endoscopy plus FBS enforces the stricter of procedure fasting and test fasting`() {
        val rules = SeedData.defaultProcedureRules("test").associateBy { it.procedureCode }
        val endoscopyRule = rules.getValue("endoscopy")
        val ramesh = SeedData.defaultAppointments("test", fixedNow).first { it.id == "appt_ramesh_endoscopy" }

        // Default catalog: endoscopy (8h food, 2h water cutoff) + FBS (8h food, water allowed) + HbA1c (no fasting)
        val defaultPlan = PreparationRuleEngine.generatePlan(ramesh, endoscopyRule, fixedNow, utc)
        assertEquals(ramesh.appointmentEpochMs - 8 * 3_600_000L, defaultPlan.fastingWindow.stopFoodEpochMs)
        assertEquals(ramesh.appointmentEpochMs - 2 * 3_600_000L, defaultPlan.fastingWindow.stopWaterEpochMs)
        // Verify split endoscopy labs include both FBS and HbA1c separately
        assertTrue(defaultPlan.items.any { it.title.contains("Fasting Blood Sugar (FBS)") })
        assertTrue(defaultPlan.items.any { it.title.contains("No fasting needed for HbA1c") })

        // Custom catalog where FBS is configured to 12h: 12h test food cutoff wins over 8h endoscopy, while 2h water cutoff from endoscopy is preserved
        val catalog12hFbs = SeedData.defaultLabTests("test").associateBy { it.testCode }.toMutableMap().apply {
            this["FBS"] = getValue("FBS").copy(fastingHours = 12)
        }
        val stricterPlan = PreparationRuleEngine.generatePlan(ramesh, endoscopyRule, fixedNow, utc, catalog12hFbs)
        assertEquals(ramesh.appointmentEpochMs - 12 * 3_600_000L, stricterPlan.fastingWindow.stopFoodEpochMs)
        assertEquals(ramesh.appointmentEpochMs - 2 * 3_600_000L, stricterPlan.fastingWindow.stopWaterEpochMs)
        val foodItem = stricterPlan.items.first { it.id == "fasting_food_endoscopy" }
        assertTrue(foodItem.detail.contains("Upper GI Endoscopy"))
        assertTrue(foodItem.detail.contains("Fasting Blood Sugar (FBS)"))
    }

    @Test
    fun `LFT without clinical indication requires no fasting and flags missing clinical indication`() {
        val rules = SeedData.defaultProcedureRules("test").associateBy { it.procedureCode }
        val appt = sampleLabPanelAppointment(testCodes = listOf("LFT"), conditions = emptyList())
        val plan = PreparationRuleEngine.generatePlan(appt, rules.getValue("fasting_blood_test"), fixedNow, utc)

        assertFalse(plan.fastingWindow.hasFasting)
        assertTrue(plan.items.any { it.title.contains("No fasting needed for Liver Function Test (LFT)", ignoreCase = true) })
        val indicationItem = plan.items.firstOrNull {
            it.title.contains("Confirm clinical indication", ignoreCase = true) &&
                it.title.contains("LFT", ignoreCase = true)
        }
        assertTrue("Expected clinical indication confirmation item for LFT", indicationItem != null)
        assertTrue(indicationItem!!.requiresDoctorConfirmation)
        assertTrue(
            plan.riskFlags.any {
                it.severity == RiskSeverity.WARNING &&
                    it.reason.contains("clinical indication", ignoreCase = true)
            }
        )
    }

    @Test
    fun `FBS plus LIPID_PROFILE visit uses stricter 10h cutoff and single fasting item lists both tests`() {
        val rules = SeedData.defaultProcedureRules("test").associateBy { it.procedureCode }
        val appt = sampleLabPanelAppointment(testCodes = listOf("FBS", "LIPID_PROFILE"))
        val plan = PreparationRuleEngine.generatePlan(appt, rules.getValue("fasting_blood_test"), fixedNow, utc)

        assertTrue(plan.fastingWindow.hasFasting)
        assertEquals(appt.appointmentEpochMs - 10 * 3_600_000L, plan.fastingWindow.stopFoodEpochMs)
        assertEquals("Allowed until check-in", plan.fastingWindow.formattedStopWater)

        val fastingItems = plan.items.filter { it.category == ChecklistCategory.FASTING }
        assertEquals(1, fastingItems.size)
        val detail = fastingItems.first().detail
        assertTrue(detail.contains("Fasting Blood Sugar (FBS)"))
        assertTrue(detail.contains("Lipid Profile (Cholesterol)"))
    }

    @Test
    fun `VIT_D plus ESR visit has no fasting and shows No fasting needed items`() {
        val rules = SeedData.defaultProcedureRules("test").associateBy { it.procedureCode }
        val appt = sampleLabPanelAppointment(testCodes = listOf("VIT_D", "ESR"))
        val plan = PreparationRuleEngine.generatePlan(appt, rules.getValue("fasting_blood_test"), fixedNow, utc)

        assertFalse(plan.fastingWindow.hasFasting)
        assertTrue(plan.items.none { it.category == ChecklistCategory.FASTING })
        assertTrue(
            plan.items.any {
                it.title.contains("No fasting needed", ignoreCase = true) &&
                    it.title.contains("Vitamin D (25-OH)", ignoreCase = true)
            }
        )
        assertTrue(
            plan.items.any {
                it.title.contains("No fasting needed", ignoreCase = true) &&
                    it.title.contains("ESR", ignoreCase = true)
            }
        )
    }

    @Test
    fun `IRON_STUDIES visit shows both the fasting item and the morning wake-window item`() {
        val rules = SeedData.defaultProcedureRules("test").associateBy { it.procedureCode }
        val appt = sampleLabPanelAppointment(testCodes = listOf("IRON_STUDIES"))
        val plan = PreparationRuleEngine.generatePlan(appt, rules.getValue("fasting_blood_test"), fixedNow, utc)

        assertTrue(plan.fastingWindow.hasFasting)
        assertEquals(appt.appointmentEpochMs - 8 * 3_600_000L, plan.fastingWindow.stopFoodEpochMs)

        val fastingItems = plan.items.filter { it.category == ChecklistCategory.FASTING }
        assertEquals(1, fastingItems.size)
        assertTrue(fastingItems.first().detail.contains("Iron Studies"))

        val morningItem = plan.items.firstOrNull {
            it.phase == TimelinePhase.MORNING_OF &&
                it.title.contains("1 to 3 hours after waking up", ignoreCase = true)
        }
        assertTrue("Expected morning wake-window item for IRON_STUDIES", morningItem != null)
        assertTrue(morningItem!!.detail.contains("No iron tablets for 24h", ignoreCase = true))
    }

    @Test
    fun `catalog sanity checks unique testCodes, REQUIRED fastingHours in 1 to 16, and NOT_REQUIRED fastingHours is 0`() {
        val catalog = SeedData.defaultLabTests("test")
        assertEquals(18, catalog.size)

        val normalizedCodes = catalog.map { it.testCode.trim().uppercase() }
        assertEquals(
            "Expected all testCodes to be unique",
            normalizedCodes.size,
            normalizedCodes.toSet().size
        )

        catalog.forEach { test ->
            when (test.parsedFastingPolicy()) {
                FastingPolicy.REQUIRED -> {
                    assertTrue(
                        "REQUIRED test ${test.testCode} must have fastingHours in 1..16, got ${test.fastingHours}",
                        test.fastingHours in 1..16
                    )
                }
                FastingPolicy.NOT_REQUIRED -> {
                    assertEquals(
                        "NOT_REQUIRED test ${test.testCode} must have fastingHours == 0",
                        0,
                        test.fastingHours
                    )
                }
                FastingPolicy.PATIENT_DEPENDENT -> {
                    assertEquals(0, test.fastingHours)
                }
            }
        }
    }

    @Test
    fun `seeding missingLabTests returns only missing seed tests and preserves existing ids`() {
        val existingIds = setOf("FBS", "CBC", "HbA1c", "THYROID_PROFILE", "LIPID_PROFILE")
        val missing = SeedData.missingLabTests(existingIds)
        val missingCodes = missing.map { it.testCode }.toSet()

        assertEquals(SeedData.defaultLabTests().size - existingIds.size, missing.size)
        existingIds.forEach { existingId ->
            assertFalse("Must not overwrite existing test $existingId", existingId in missingCodes)
        }
        assertTrue("OGTT" in missingCodes)
        assertTrue("IRON_STUDIES" in missingCodes)
        assertTrue("VIT_D" in missingCodes)
        assertTrue("CREATININE" in missingCodes)
    }

    @Test
    fun `hospital default timezone is Asia Kolkata and age 60+ without kidney condition skips kidney-only MRI lab`() {
        assertEquals("Asia/Kolkata", PreparationRuleEngine.HOSPITAL_TIME_ZONE.id)

        val rules = SeedData.defaultProcedureRules("test").associateBy { it.procedureCode }
        val mriRule = rules.getValue("mri_contrast")
        val seniorWithoutKidneyDisease = SeedData.defaultAppointments("test", fixedNow)
            .first { it.id == "appt_arjun_mri" }
            .copy(
                patientAge = 67,
                conditions = listOf("Hypertension")
            )

        val plan = PreparationRuleEngine.generatePlan(seniorWithoutKidneyDisease, mriRule, fixedNow)
        assertFalse(
            "Kidney-only lab should not apply based solely on age >= 60",
            plan.items.any { it.category == ChecklistCategory.LABS && it.title.contains("Creatinine", ignoreCase = true) }
        )
    }

    @Test
    fun `calculateAgeFromDob computes exact age and PatientProfile completionPercent scales properly`() {
        // fixedNow is Dec 2025
        val age = PreparationRuleEngine.calculateAgeFromDob("1990-06-15", fixedNow, utc)
        assertEquals(35, age)
        assertNull(PreparationRuleEngine.calculateAgeFromDob("invalid-date", fixedNow, utc))

        val emptyProfile = PatientProfile()
        assertEquals(0, emptyProfile.completionPercent())

        val seededProfile = SeedData.defaultPatientProfile("test", fixedNow)
        assertTrue("Expected seeded profile to be nearly complete", seededProfile.completionPercent() >= 90)
    }

    @Test
    fun `isSlotAvailable prevents double booking on booked or nonexistent slots`() {
        val slots = listOf(
            AppointmentSlot(id = "slot_open", booked = false),
            AppointmentSlot(id = "slot_taken", booked = true, bookedAppointmentId = "appt_1")
        )
        assertTrue(PreparationRuleEngine.isSlotAvailable(slots, "slot_open"))
        assertFalse(PreparationRuleEngine.isSlotAvailable(slots, "slot_taken"))
        assertFalse(PreparationRuleEngine.isSlotAvailable(slots, "slot_missing"))
    }

    @Test
    fun `ultrasound abdomen generates 6h fasting window and full bladder preparation instructions`() {
        val rules = SeedData.defaultProcedureRules("test").associateBy { it.procedureCode }
        val usgRule = rules.getValue("ultrasound_abdomen")
        val appt = sampleLabPanelAppointment(testCodes = emptyList()).copy(
            procedureId = "ultrasound_abdomen",
            procedureName = "Ultrasound Abdomen",
            department = "Radiology & Imaging"
        )
        val plan = PreparationRuleEngine.generatePlan(appt, usgRule, fixedNow, utc)

        assertTrue(plan.fastingWindow.hasFasting)
        assertEquals(appt.appointmentEpochMs - 6 * 3_600_000L, plan.fastingWindow.stopFoodEpochMs)
        assertTrue(plan.items.any { it.title.contains("bladder", ignoreCase = true) || it.detail.contains("bladder", ignoreCase = true) })
    }

    @Test
    fun `unconfigured procedure rule emits deterministic medical safety fallback instead of inventing instructions`() {
        val emptyRule = ProcedureRule(
            id = "custom_unknown",
            procedureCode = "custom_unknown",
            procedureName = "Specialty Consult",
            department = "Specialty Clinic",
            fastingNoFoodHours = 0,
            fastingWaterUntilHours = 0,
            fastingNote = "",
            requiredLabs = emptyList(),
            medicationRules = emptyList(),
            requiredDocuments = emptyList(),
            logistics = emptyList()
        )
        val appt = sampleLabPanelAppointment(testCodes = emptyList()).copy(
            procedureId = "custom_unknown",
            procedureName = "Specialty Consult"
        )
        val plan = PreparationRuleEngine.generatePlan(appt, emptyRule, fixedNow, utc)

        assertTrue(
            "Expected mandatory safety fallback when no preparation protocol is configured",
            plan.items.any {
                it.title == PreparationRuleEngine.UNAVAILABLE_INSTRUCTIONS_MESSAGE &&
                    it.requiresDoctorConfirmation
            }
        )
    }

    @Test
    fun `cancelled appointment suppresses both simulated and smart notifications`() {
        val rules = SeedData.defaultProcedureRules("test").associateBy { it.procedureCode }
        val cancelledAppt = SeedData.defaultAppointments("test", fixedNow)
            .first { it.id == "appt_ramesh_endoscopy" }
            .copy(bookingStatus = AppointmentStatus.CANCELLED.name)
        val plan = PreparationRuleEngine.generatePlan(cancelledAppt, rules.getValue("endoscopy"), fixedNow, utc)

        assertTrue("Cancelled appointment must not emit simulated reminders", plan.simulatedReminders.isEmpty())

        val smartSchedule = PreparationRuleEngine.buildSmartNotificationSchedule(
            plans = listOf(plan),
            nowEpochMs = fixedNow,
            timeZone = utc
        )
        assertTrue("Cancelled appointment must not emit smart notifications", smartSchedule.isEmpty())
    }

    @Test
    fun `smart notification schedule produces 4 stages plus follow-up and respects channel preferences`() {
        val rules = SeedData.defaultProcedureRules("test").associateBy { it.procedureCode }
        val appts = SeedData.defaultAppointments("test", fixedNow)
        val activePlan = PreparationRuleEngine.generatePlan(
            appts.first { it.id == "appt_ramesh_endoscopy" },
            rules.getValue("endoscopy"),
            fixedNow,
            utc
        )
        val completedFollowUpPlan = PreparationRuleEngine.generatePlan(
            appts.first { it.id == "appt_ramesh_completed_panel" },
            rules.getValue("fasting_blood_test"),
            fixedNow,
            utc
        )
        val prefProfile = SeedData.defaultPatientProfile("test", fixedNow).copy(
            notifyInApp = true,
            notifyPush = false,
            notifySms = true,
            notifyEmail = false
        )

        val notifications = PreparationRuleEngine.buildSmartNotificationSchedule(
            plans = listOf(activePlan, completedFollowUpPlan),
            profile = prefProfile,
            nowEpochMs = fixedNow,
            timeZone = utc
        )

        val activeStages = notifications.filter { it.appointmentId == "appt_ramesh_endoscopy" }.map { it.stageLabel }.toSet()
        assertEquals(setOf("On Booking", "24–48h Before", "Night Before", "2–3h Before"), activeStages)
        assertTrue(notifications.any { it.appointmentId == "appt_ramesh_completed_panel" && it.isFollowUp })
        assertTrue(notifications.all { it.channels == listOf("In-App", "SMS") })
    }

    @Test
    fun `computePatientDashboardSummary accurately counts total, upcoming, completed, and pending reports`() {
        val appts = listOf(
            sampleLabPanelAppointment(emptyList()).copy(id = "a1", bookingStatus = AppointmentStatus.CONFIRMED.name),
            sampleLabPanelAppointment(emptyList()).copy(id = "a2", bookingStatus = AppointmentStatus.COMPLETED.name, appointmentEpochMs = fixedNow - 86_400_000L),
            sampleLabPanelAppointment(emptyList()).copy(id = "a3", bookingStatus = AppointmentStatus.CANCELLED.name)
        )
        val reps = listOf(
            MedicalReport(id = "r1", status = ReportStatus.PENDING.name),
            MedicalReport(id = "r2", status = ReportStatus.PROCESSING.name),
            MedicalReport(id = "r3", status = ReportStatus.AVAILABLE.name)
        )

        val summary = PreparationRuleEngine.computePatientDashboardSummary(appts, reps, fixedNow)
        assertEquals(3, summary.totalAppointments)
        assertEquals(1, summary.upcomingAppointments)
        assertEquals(1, summary.completedTests)
        assertEquals(2, summary.pendingReports)
    }

    @Test
    fun `calculateBmi and PatientProfile BMI helpers classify healthy overweight and missing vitals`() {
        assertNull(PreparationRuleEngine.calculateBmi(0.0, 70.0))
        assertEquals(22.9, PreparationRuleEngine.calculateBmi(175.0, 70.0))

        val pendingProfile = PatientProfile(heightCm = 0.0, weightKg = 0.0)
        assertEquals("Not recorded", pendingProfile.bmiFormatted())
        assertEquals("Pending vitals", pendingProfile.bmiCategory())

        val healthyProfile = PatientProfile(heightCm = 175.0, weightKg = 70.0)
        assertEquals("22.9", healthyProfile.bmiFormatted())
        assertEquals("Healthy range", healthyProfile.bmiCategory())

        val overweightProfile = PatientProfile(heightCm = 170.0, weightKg = 80.0)
        assertEquals("27.7", overweightProfile.bmiFormatted())
        assertEquals("Overweight", overweightProfile.bmiCategory())
    }

    @Test
    fun `computeStaffOverviewMetrics accurately aggregates patient and readiness counts`() {
        val rules = SeedData.defaultProcedureRules("test").associateBy { it.procedureCode }
        val endoscopyRule = rules.getValue("endoscopy")
        val panelRule = rules.getValue("fasting_blood_test")

        val todayAppt = sampleLabPanelAppointment(emptyList()).copy(
            id = "s_today",
            patientCode = "MC-P-001",
            patientName = "Patient One",
            appointmentEpochMs = fixedNow + 2 * 3_600_000L,
            bookingStatus = AppointmentStatus.CONFIRMED.name,
            portalOpened = false
        )
        val readyBase = sampleLabPanelAppointment(emptyList()).copy(
            id = "s_ready",
            patientCode = "MC-P-002",
            patientName = "Patient Two",
            appointmentEpochMs = fixedNow + 24 * 3_600_000L,
            bookingStatus = AppointmentStatus.CONFIRMED.name,
            portalOpened = true
        )
        val readyUpcoming = readyBase.copy(
            completedItemIds = PreparationRuleEngine.generatePlan(
                readyBase,
                panelRule,
                fixedNow,
                utc
            ).items.map { it.id }
        )
        val completedFollowUp = sampleLabPanelAppointment(emptyList()).copy(
            id = "s_completed",
            patientCode = "MC-P-001",
            patientName = "Patient One",
            appointmentEpochMs = fixedNow - 48 * 3_600_000L,
            bookingStatus = AppointmentStatus.COMPLETED.name,
            followUpDateText = "20 Dec",
            followUpInstructions = "Review lab report"
        )
        val cancelledAppt = sampleLabPanelAppointment(emptyList()).copy(
            id = "s_cancelled",
            patientCode = "MC-P-003",
            patientName = "Patient Three",
            appointmentEpochMs = fixedNow + 4 * 3_600_000L,
            bookingStatus = AppointmentStatus.CANCELLED.name
        )

        val plans = listOf(
            PreparationRuleEngine.generatePlan(todayAppt, endoscopyRule, fixedNow, utc),
            PreparationRuleEngine.generatePlan(readyUpcoming, panelRule, fixedNow, utc),
            PreparationRuleEngine.generatePlan(completedFollowUp, panelRule, fixedNow, utc),
            PreparationRuleEngine.generatePlan(cancelledAppt, panelRule, fixedNow, utc)
        )

        val metrics = PreparationRuleEngine.computeStaffOverviewMetrics(plans, fixedNow, utc)
        assertEquals(3, metrics.totalPatients)
        assertEquals(1, metrics.todaysAppointments)
        assertEquals(2, metrics.upcomingAppointments)
        assertEquals(1, metrics.pendingPreparations)
        assertEquals(1, metrics.completedAppointments)
        assertEquals(1, metrics.followUpCases)
    }

    @Test
    fun `defaultDemoPatientShowcase contains 7 distinct scenarios linked to seeded appointments`() {
        val showcase = SeedData.defaultDemoPatientShowcase("demo", fixedNow)
        val seededApptIds = SeedData.defaultAppointments("demo", fixedNow).map { it.id }.toSet()

        assertEquals(7, showcase.size)
        val codes = showcase.map { it.profile.patientCode }.toSet()
        assertEquals(
            setOf(
                "MC-DEMO-101",
                "MC-DEMO-102",
                "MC-DEMO-103",
                "MC-DEMO-104",
                "MC-DEMO-105",
                "MC-DEMO-106",
                "MC-DEMO-107"
            ),
            codes
        )
        assertTrue(showcase.all { it.linkedAppointmentId.isNotBlank() && it.linkedAppointmentId in seededApptIds })
    }
}



