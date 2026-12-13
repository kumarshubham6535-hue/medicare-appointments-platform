package com.example.domain

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

/**
 * Firestore-serializable Patient Health Profile linked to an authenticated user account.
 * Note: Uses non-'is'-prefixed Boolean names for safe Firestore serialization.
 */
@Keep
@IgnoreExtraProperties
data class PatientProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val patientCode: String = "",
    // Personal information
    val fullName: String = "",
    val photoUri: String = "",
    val dateOfBirth: String = "",
    val gender: String = "Prefer not to say",
    val mobileNumber: String = "",
    val email: String = "",
    val residentialAddress: String = "",
    val emergencyContactName: String = "",
    val emergencyContactNumber: String = "",
    // Vitals & clinical measurements
    val heightCm: Double = 0.0,
    val weightKg: Double = 0.0,
    val specialCareNeeds: String = "",
    // Medical information
    val bloodGroup: String = "",
    val knownAllergies: String = "",
    val existingConditions: List<String> = emptyList(),
    val currentMedications: List<String> = emptyList(),
    val previousSurgeries: String = "",
    val medicalHistory: String = "",
    val familyMedicalHistory: String = "",
    // Hospital preferences & longitudinal summary
    val preferredLanguage: String = "English",
    val preferredDoctor: String = "",
    val hospitalName: String = "DSU Hospital",
    val lastVisitText: String = "",
    // Authorized clinician-only notes (read-only for patients)
    val doctorNotes: String = "",
    // Notification channel preferences
    val notifyInApp: Boolean = true,
    val notifyPush: Boolean = true,
    val notifySms: Boolean = true,
    val notifyEmail: Boolean = true,
    val lastUpdatedEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun calculatedAgeYears(
        nowEpochMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = PreparationRuleEngine.HOSPITAL_TIME_ZONE
    ): Int? = PreparationRuleEngine.calculateAgeFromDob(dateOfBirth, nowEpochMs, timeZone)

    fun bmiValue(): Double? = PreparationRuleEngine.calculateBmi(heightCm, weightKg)

    fun bmiFormatted(): String {
        val bmi = bmiValue() ?: return "Not recorded"
        return String.format(Locale.ENGLISH, "%.1f", bmi)
    }

    fun bmiCategory(): String {
        val bmi = bmiValue() ?: return "Pending vitals"
        return when {
            bmi < 18.5 -> "Underweight"
            bmi < 25.0 -> "Healthy range"
            bmi < 30.0 -> "Overweight"
            else -> "Elevated BMI"
        }
    }

    fun completionPercent(): Int {
        val checks = listOf(
            fullName.isNotBlank(),
            dateOfBirth.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$")),
            gender.isNotBlank() && gender != "Prefer not to say",
            mobileNumber.filter(Char::isDigit).length >= 6,
            email.contains("@"),
            residentialAddress.isNotBlank(),
            emergencyContactName.isNotBlank() && emergencyContactNumber.filter(Char::isDigit).length >= 6,
            bloodGroup.isNotBlank(),
            knownAllergies.isNotBlank(),
            existingConditions.isNotEmpty() || medicalHistory.isNotBlank(),
            currentMedications.isNotEmpty() || previousSurgeries.isNotBlank(),
            familyMedicalHistory.isNotBlank()
        )
        val filled = checks.count { it }
        return ((filled.toDouble() / checks.size.toDouble()) * 100.0).roundToInt()
    }
}

@Keep
@IgnoreExtraProperties
data class MedicalReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val appointmentId: String = "",
    val title: String = "",
    val category: String = "Lab Report",
    val fileName: String = "",
    val mimeType: String = "application/pdf",
    val fileUri: String = "",
    val status: String = ReportStatus.AVAILABLE.name,
    val uploadedBy: String = "Patient Upload",
    val uploadedEpochMs: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedStatus(): ReportStatus = ReportStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class AppointmentSlot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val hospitalName: String = "DSU Hospital",
    val department: String = "",
    val doctorId: String = "",
    val doctorName: String = "",
    val location: String = "DSU Hospital Main Campus, Bengaluru",
    val slotEpochMs: Long = 0L,
    val dateLabel: String = "",
    val timeLabel: String = "",
    val booked: Boolean = false,
    val bookedAppointmentId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HospitalDoctor(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val qualification: String = "",
    val department: String = "",
    val specialty: String = "",
    val experienceYears: Int = 0,
    val hospitalName: String = "DSU Hospital",
    val roomLocation: String = "",
    val availableDays: String = "Mon – Sat",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationTemplate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val stageKey: String = "",
    val title: String = "",
    val bodyTemplate: String = "",
    val hoursBefore: Int = 24,
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class SmartNotificationItem(
    val id: String,
    val appointmentId: String,
    val appointmentTitle: String,
    val stageLabel: String,
    val title: String,
    val message: String,
    val scheduledEpochMs: Long,
    val scheduledTimeText: String,
    val channels: List<String>,
    val sent: Boolean,
    val isFollowUp: Boolean = false
)

data class PatientDashboardSummary(
    val totalAppointments: Int,
    val upcomingAppointments: Int,
    val completedTests: Int,
    val pendingReports: Int
)

data class StaffOverviewMetrics(
    val totalPatients: Int,
    val todaysAppointments: Int,
    val upcomingAppointments: Int,
    val pendingPreparations: Int,
    val completedAppointments: Int,
    val followUpCases: Int
)

data class DemoPatientScenario(
    val profile: PatientProfile,
    val scenarioTag: String,
    val scenarioDescription: String,
    val linkedAppointmentId: String,
    val isDemoSample: Boolean = true
)

internal fun computeAgeFromIsoDob(
    dob: String,
    nowEpochMs: Long,
    timeZone: TimeZone
): Int? {
    val parts = dob.trim().split("-")
    if (parts.size != 3) return null
    val birthYear = parts[0].toIntOrNull() ?: return null
    val birthMonth = parts[1].toIntOrNull() ?: return null
    val birthDay = parts[2].toIntOrNull() ?: return null
    if (birthYear < 1900 || birthMonth !in 1..12 || birthDay !in 1..31) return null

    val nowCal = Calendar.getInstance(timeZone).apply { timeInMillis = nowEpochMs }
    var age = nowCal.get(Calendar.YEAR) - birthYear
    val currentMonth = nowCal.get(Calendar.MONTH) + 1
    val currentDay = nowCal.get(Calendar.DAY_OF_MONTH)
    if (currentMonth < birthMonth || (currentMonth == birthMonth && currentDay < birthDay)) {
        age -= 1
    }
    return age.takeIf { it in 0..130 }
}
