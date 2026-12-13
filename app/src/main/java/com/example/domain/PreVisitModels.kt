package com.example.domain

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PatientLanguage(val displayName: String, val localeTag: String) {
    ENGLISH("English", "en-IN"),
    HINDI("हिन्दी (Hindi)", "hi-IN"),
    KANNADA("ಕನ್ನಡ (Kannada)", "kn-IN");

    companion object {
        fun fromRaw(raw: String?): PatientLanguage =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ENGLISH
    }
}

enum class PregnantStatus(val label: String) {
    NO("No"),
    YES("Yes"),
    NOT_APPLICABLE("Not Applicable");

    companion object {
        fun fromRaw(raw: String?): PregnantStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NOT_APPLICABLE
    }
}

enum class ChecklistCategory(val label: String) {
    FASTING("Fasting"),
    LABS("Labs & Tests"),
    MEDICATION("Medication"),
    DOCUMENTS("Documents"),
    LOGISTICS("Logistics")
}

enum class TimelinePhase(val label: String, val shortLabel: String, val order: Int) {
    SEVEN_DAYS_BEFORE("7 Days Before", "7 Days", 0),
    ONE_DAY_BEFORE("1 Day Before", "1 Day", 1),
    MORNING_OF("Morning Of", "Morning", 2),
    AT_HOSPITAL("At Hospital", "Arrival", 3)
}

enum class ReadinessStatus(val label: String) {
    READY("Ready"),
    PARTIALLY_READY("Partially Ready"),
    AT_RISK("At Risk"),
    NOT_OPENED("Not Opened")
}

enum class RiskSeverity {
    CRITICAL,
    WARNING
}

enum class FastingPolicy(val label: String) {
    REQUIRED("Fasting Required"),
    NOT_REQUIRED("No Fasting Needed"),
    PATIENT_DEPENDENT("Confirm with Doctor/Lab");

    companion object {
        fun fromRaw(raw: String?): FastingPolicy =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NOT_REQUIRED
    }
}

enum class CollectionWindow(val label: String) {
    ANYTIME("Anytime"),
    MORNING_AFTER_WAKE("Morning (After Waking)");

    companion object {
        fun fromRaw(raw: String?): CollectionWindow =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ANYTIME
    }
}

@Keep
@IgnoreExtraProperties
data class LabTestDefinition(
    @DocumentId val id: String = "",
    val userId: String = "",
    val testCode: String = "",
    val displayName: String = "",
    val aliases: List<String> = emptyList(),
    val fastingPolicy: String = FastingPolicy.NOT_REQUIRED.name,
    val fastingHours: Int = 0,
    val waterAllowed: Boolean = true,
    val collectionWindow: String = CollectionWindow.ANYTIME.name,
    val wakeToDrawMinHours: Int = 0,
    val wakeToDrawMaxHours: Int = 0,
    val requiresClinicalIndication: Boolean = false,
    val patientNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedFastingPolicy(): FastingPolicy = FastingPolicy.fromRaw(fastingPolicy)
    fun parsedCollectionWindow(): CollectionWindow = CollectionWindow.fromRaw(collectionWindow)

    fun toMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "testCode" to testCode,
        "displayName" to displayName,
        "aliases" to aliases,
        "fastingPolicy" to fastingPolicy,
        "fastingHours" to fastingHours,
        "waterAllowed" to waterAllowed,
        "collectionWindow" to collectionWindow,
        "wakeToDrawMinHours" to wakeToDrawMinHours,
        "wakeToDrawMaxHours" to wakeToDrawMaxHours,
        "requiresClinicalIndication" to requiresClinicalIndication,
        "patientNote" to patientNote
    )

    companion object {
        fun fromMap(map: Map<*, *>): LabTestDefinition = LabTestDefinition(
            id = map["id"] as? String ?: (map["testCode"] as? String ?: ""),
            userId = map["userId"] as? String ?: "",
            testCode = map["testCode"] as? String ?: "",
            displayName = map["displayName"] as? String ?: "",
            aliases = (map["aliases"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            fastingPolicy = map["fastingPolicy"] as? String ?: FastingPolicy.NOT_REQUIRED.name,
            fastingHours = (map["fastingHours"] as? Number)?.toInt() ?: 0,
            waterAllowed = map["waterAllowed"] as? Boolean ?: true,
            collectionWindow = map["collectionWindow"] as? String ?: CollectionWindow.ANYTIME.name,
            wakeToDrawMinHours = (map["wakeToDrawMinHours"] as? Number)?.toInt() ?: 0,
            wakeToDrawMaxHours = (map["wakeToDrawMaxHours"] as? Number)?.toInt() ?: 0,
            requiresClinicalIndication = map["requiresClinicalIndication"] as? Boolean ?: false,
            patientNote = map["patientNote"] as? String ?: ""
        )
    }
}

@Keep
@IgnoreExtraProperties
data class LabRequirement(
    val labName: String = "",
    val deadlineDaysBefore: Int = 7,
    val conditionFilter: String = "ALL",
    val details: String = "",
    val testCode: String? = null
) {
    fun toMap(): Map<String, Any> = buildMap {
        put("labName", labName)
        put("deadlineDaysBefore", deadlineDaysBefore)
        put("conditionFilter", conditionFilter)
        put("details", details)
        if (!testCode.isNullOrBlank()) {
            put("testCode", testCode)
        }
    }

    companion object {
        fun fromMap(map: Map<*, *>): LabRequirement = LabRequirement(
            labName = map["labName"] as? String ?: "",
            deadlineDaysBefore = (map["deadlineDaysBefore"] as? Number)?.toInt() ?: 7,
            conditionFilter = map["conditionFilter"] as? String ?: "ALL",
            details = map["details"] as? String ?: "",
            testCode = (map["testCode"] as? String)?.takeIf { it.isNotBlank() }
        )
    }
}

@Keep
@IgnoreExtraProperties
data class MedicationRule(
    val triggerMedOrCondition: String = "",
    val actionSummary: String = "",
    val daysBefore: Int = 1,
    val highRisk: Boolean = false
) {
    fun toMap(): Map<String, Any> = mapOf(
        "triggerMedOrCondition" to triggerMedOrCondition,
        "actionSummary" to actionSummary,
        "daysBefore" to daysBefore,
        "highRisk" to highRisk
    )

    companion object {
        fun fromMap(map: Map<*, *>): MedicationRule = MedicationRule(
            triggerMedOrCondition = map["triggerMedOrCondition"] as? String ?: "",
            actionSummary = map["actionSummary"] as? String ?: "",
            daysBefore = (map["daysBefore"] as? Number)?.toInt() ?: 1,
            highRisk = map["highRisk"] as? Boolean ?: false
        )
    }
}

@Keep
@IgnoreExtraProperties
data class ProcedureRule(
    @DocumentId val id: String = "",
    val userId: String = "",
    val procedureCode: String = "",
    val procedureName: String = "",
    val department: String = "",
    val fastingNoFoodHours: Int = 8,
    val fastingWaterUntilHours: Int = 2,
    val fastingNote: String = "",
    val requiredLabs: List<Map<String, Any>> = emptyList(),
    val medicationRules: List<Map<String, Any>> = emptyList(),
    val requiredDocuments: List<String> = emptyList(),
    val logistics: List<String> = emptyList(),
    val arriveEarlyMinutes: Int = 30,
    val escortRequired: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedLabs(): List<LabRequirement> = requiredLabs.map { LabRequirement.fromMap(it) }
    fun parsedMedicationRules(): List<MedicationRule> = medicationRules.map { MedicationRule.fromMap(it) }
}

enum class AppointmentStatus(val label: String) {
    PENDING("Pending"),
    CONFIRMED("Confirmed"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled"),
    RESCHEDULED("Rescheduled");

    companion object {
        fun fromRaw(raw: String?): AppointmentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CONFIRMED
    }
}

enum class ReportStatus(val label: String) {
    PENDING("Pending"),
    PROCESSING("Processing"),
    AVAILABLE("Available"),
    REVIEWED("Reviewed");

    companion object {
        fun fromRaw(raw: String?): ReportStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class Appointment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val accessCode: String = "",
    val patientCode: String = "",
    val patientName: String = "",
    val patientAge: Int = 0,
    val patientGender: String = "",
    val patientDob: String = "",
    val patientPhone: String = "",
    val language: String = PatientLanguage.ENGLISH.name,
    val procedureId: String = "",
    val procedureName: String = "",
    val testCodes: List<String> = emptyList(),
    val appointmentEpochMs: Long = 0L,
    val department: String = "",
    val doctorName: String = "",
    val hospitalName: String = "DSU Hospital",
    val location: String = "DSU Hospital Main Campus, Bengaluru",
    val bookingStatus: String = AppointmentStatus.CONFIRMED.name,
    val slotId: String = "",
    val notes: String = "",
    val reportStatus: String = ReportStatus.PENDING.name,
    val followUpDateText: String = "",
    val followUpInstructions: String = "",
    val doctorNotes: String = "",
    val medications: List<String> = emptyList(),
    val conditions: List<String> = emptyList(),
    val allergies: String = "",
    val pregnantStatus: String = PregnantStatus.NOT_APPLICABLE.name,
    val mobilityNeeds: String = "",
    val portalOpened: Boolean = false,
    val completedItemIds: List<String> = emptyList(),
    val uploadedDocuments: List<String> = emptyList(),
    val rescheduleRequested: Boolean = false,
    val rescheduleReason: String = "",
    val reschedulePreferredSlot: String = "",
    val remindersSentCount: Int = 0,
    val lastReminderNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedLanguage(): PatientLanguage = PatientLanguage.fromRaw(language)
    fun parsedPregnantStatus(): PregnantStatus = PregnantStatus.fromRaw(pregnantStatus)
    fun parsedBookingStatus(): AppointmentStatus = AppointmentStatus.fromRaw(bookingStatus)
    fun parsedReportStatus(): ReportStatus = ReportStatus.fromRaw(reportStatus)

    fun uploadedFileForItem(itemId: String): String? {
        return uploadedDocuments
            .map { it.split("|") }
            .firstOrNull { it.size >= 2 && it[0] == itemId }
            ?.get(1)
    }
}

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actorName: String = "",
    val procedureCode: String = "",
    val procedureName: String = "",
    val changeSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class ChecklistItem(
    val id: String,
    val title: String,
    val detail: String,
    val category: ChecklistCategory,
    val phase: TimelinePhase,
    val dueEpochMs: Long,
    val formattedDueTime: String,
    val requiresDoctorConfirmation: Boolean = false,
    val requiresUpload: Boolean = false,
    val highRisk: Boolean = false,
    val completed: Boolean = false,
    val uploadedFileName: String? = null
)

data class FastingWindowInfo(
    val hasFasting: Boolean,
    val stopFoodEpochMs: Long,
    val stopWaterEpochMs: Long,
    val formattedStopFood: String,
    val formattedStopWater: String,
    val fastingNote: String
)

data class ReminderSimulationItem(
    val offsetLabel: String,
    val channel: String,
    val scheduledEpochMs: Long,
    val scheduledTimeText: String,
    val messagePreview: String,
    val delivered: Boolean
)

data class RiskFlag(
    val severity: RiskSeverity,
    val reason: String
)

data class PatientPreparationPlan(
    val appointment: Appointment,
    val rule: ProcedureRule,
    val items: List<ChecklistItem>,
    val fastingWindow: FastingWindowInfo,
    val readinessPercent: Int,
    val readinessStatus: ReadinessStatus,
    val riskFlags: List<RiskFlag>,
    val simulatedReminders: List<ReminderSimulationItem>
)

data class StaffAnalytics(
    val totalUpcoming: Int,
    val readyPercentWithin24h: Int,
    val estimatedCancellationsAvoided: Int,
    val highRiskCount: Int,
    val rescheduleCount: Int,
    val topMissedItems: List<Pair<String, Int>>
)
