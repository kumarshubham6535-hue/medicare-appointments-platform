package com.example.data

import android.content.Context
import com.example.R
import com.example.domain.Appointment
import com.example.domain.AppointmentSlot
import com.example.domain.AppointmentStatus
import com.example.domain.AuditLog
import com.example.domain.HospitalDoctor
import com.example.domain.LabTestDefinition
import com.example.domain.MedicalReport
import com.example.domain.NotificationTemplate
import com.example.domain.PatientProfile
import com.example.domain.ProcedureRule
import com.example.domain.ReportStatus
import com.example.domain.SeedData
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PreVisitFirestoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Google Sign-In is required before accessing cloud health records.")
        }
        return uid
    }

    private fun handleStreamError(error: Throwable, uid: String, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
    }

    fun observeAppointments(): Flow<List<Appointment>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/appointments"
        emitAll(
            db.collection("users").document(uid).collection("appointments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Appointment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.appointmentEpochMs }
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observeProcedureRules(): Flow<List<ProcedureRule>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/procedure_rules"
        emitAll(
            db.collection("users").document(uid).collection("procedure_rules")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ProcedureRule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.procedureName }
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observeAuditLogs(): Flow<List<AuditLog>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/audit_logs"
        emitAll(
            db.collection("users").document(uid).collection("audit_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observeLabTests(): Flow<List<LabTestDefinition>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/lab_tests"
        emitAll(
            db.collection("users").document(uid).collection("lab_tests")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LabTestDefinition::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName }
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observePatientProfile(): Flow<PatientProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid/patient_profiles/primary"
        emitAll(
            db.collection("users").document(uid).collection("patient_profiles").document("primary")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(PatientProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observeMedicalReports(): Flow<List<MedicalReport>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/medical_reports"
        emitAll(
            db.collection("users").document(uid).collection("medical_reports")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MedicalReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.uploadedEpochMs }
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observeAppointmentSlots(): Flow<List<AppointmentSlot>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/appointment_slots"
        emitAll(
            db.collection("users").document(uid).collection("appointment_slots")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppointmentSlot::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.slotEpochMs }
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observeDoctors(): Flow<List<HospitalDoctor>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/doctors"
        emitAll(
            db.collection("users").document(uid).collection("doctors")
                .snapshots()
                .map { snap ->
                    snap.toObjects(HospitalDoctor::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.fullName }
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observeNotificationTemplates(): Flow<List<NotificationTemplate>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/notification_templates"
        emitAll(
            db.collection("users").document(uid).collection("notification_templates")
                .snapshots()
                .map { snap ->
                    snap.toObjects(NotificationTemplate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    suspend fun seedDemoDataIfEmpty(): Result<Unit> {
        var currentPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)

            // 1. Procedure Rules (seed any missing rules non-destructively)
            val rulesCol = userDoc.collection("procedure_rules")
            currentPath = rulesCol.path
            val existingRuleIds = rulesCol.get().await().documents.map { it.id }.toSet()
            val missingRules = SeedData.missingById(existingRuleIds, SeedData.defaultProcedureRules(uid)) { it.procedureCode }
            if (missingRules.isNotEmpty()) {
                val batch = db.batch()
                missingRules.forEach { rule ->
                    batch.set(rulesCol.document(rule.procedureCode), rule.toCreateMap(uid))
                }
                batch.commit().await()
            }

            // 2. Appointments & Audit Logs (seed only if appointments collection is empty)
            val apptCol = userDoc.collection("appointments")
            currentPath = apptCol.path
            if (apptCol.limit(1).get().await().isEmpty) {
                val batch = db.batch()
                SeedData.defaultAppointments(uid).forEach { appt ->
                    batch.set(apptCol.document(appt.id), appt.toCreateMap(uid))
                }
                val auditCol = userDoc.collection("audit_logs")
                SeedData.defaultAuditLogs(uid).forEach { log ->
                    batch.set(auditCol.document(log.id), log.toCreateMap(uid))
                }
                batch.commit().await()
            }

            // 3. Lab Test Catalog (non-destructive merge)
            val labTestsCol = userDoc.collection("lab_tests")
            currentPath = labTestsCol.path
            val existingLabTestIds = labTestsCol.get().await().documents.map { it.id }.toSet()
            val missingTests = SeedData.missingLabTests(
                existingIds = existingLabTestIds,
                seedTests = SeedData.defaultLabTests(uid)
            )
            if (missingTests.isNotEmpty()) {
                val labBatch = db.batch()
                missingTests.forEach { test ->
                    labBatch.set(labTestsCol.document(test.testCode), test.toCreateMap(uid))
                }
                labBatch.commit().await()
            }

            // 4. Primary Patient Profile (seed if absent)
            val profileRef = userDoc.collection("patient_profiles").document("primary")
            currentPath = profileRef.path
            if (!profileRef.get().await().exists()) {
                val user = auth.currentUser
                val defaultProfile = SeedData.defaultPatientProfile(uid).let { base ->
                    base.copy(
                        fullName = user?.displayName?.takeIf { it.isNotBlank() } ?: base.fullName,
                        email = user?.email?.takeIf { it.isNotBlank() } ?: base.email
                    )
                }
                profileRef.set(defaultProfile.toCreateMap(uid)).await()
            }

            // 5. Doctors (non-destructive)
            val doctorsCol = userDoc.collection("doctors")
            currentPath = doctorsCol.path
            val existingDocIds = doctorsCol.get().await().documents.map { it.id }.toSet()
            val missingDocs = SeedData.missingById(existingDocIds, SeedData.defaultDoctors(uid)) { it.id }
            if (missingDocs.isNotEmpty()) {
                val batch = db.batch()
                missingDocs.forEach { doc -> batch.set(doctorsCol.document(doc.id), doc.toCreateMap(uid)) }
                batch.commit().await()
            }

            // 6. Appointment Slots (seed if collection empty)
            val slotsCol = userDoc.collection("appointment_slots")
            currentPath = slotsCol.path
            if (slotsCol.limit(1).get().await().isEmpty) {
                val batch = db.batch()
                SeedData.defaultAppointmentSlots(uid).forEach { slot ->
                    batch.set(slotsCol.document(slot.id), slot.toCreateMap(uid))
                }
                batch.commit().await()
            }

            // 7. Medical Reports (seed if collection empty)
            val reportsCol = userDoc.collection("medical_reports")
            currentPath = reportsCol.path
            if (reportsCol.limit(1).get().await().isEmpty) {
                val batch = db.batch()
                SeedData.defaultMedicalReports(uid).forEach { rep ->
                    batch.set(reportsCol.document(rep.id), rep.toCreateMap(uid))
                }
                batch.commit().await()
            }

            // 8. Notification Templates (non-destructive)
            val tplCol = userDoc.collection("notification_templates")
            currentPath = tplCol.path
            val existingTplIds = tplCol.get().await().documents.map { it.id }.toSet()
            val missingTpls = SeedData.missingById(existingTplIds, SeedData.defaultNotificationTemplates(uid)) { it.id }
            if (missingTpls.isNotEmpty()) {
                val batch = db.batch()
                missingTpls.forEach { tpl -> batch.set(tplCol.document(tpl.id), tpl.toCreateMap(uid)) }
                batch.commit().await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun createAppointment(appointment: Appointment): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/appointments"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("appointments")
            val docRef = colRef.document()
            docPath = docRef.path
            docRef.set(appointment.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Atomically books an appointment slot (preventing double booking) and creates the appointment.
     */
    suspend fun bookAppointmentWithSlot(appointment: Appointment, slotId: String?): Result<String> {
        val cleanSlotId = slotId?.trim().orEmpty()
        if (cleanSlotId.isEmpty()) {
            return createAppointment(appointment)
        }
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/appointment_slots/$cleanSlotId"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            val slotRef = userDoc.collection("appointment_slots").document(cleanSlotId)
            val apptRef = userDoc.collection("appointments").document()
            docPath = slotRef.path

            val createdId = db.runTransaction { tx ->
                val slotSnap = tx.get(slotRef)
                if (!slotSnap.exists()) {
                    throw IllegalStateException("Selected time slot is no longer available.")
                }
                val alreadyBooked = slotSnap.getBoolean("booked") ?: false
                if (alreadyBooked) {
                    throw IllegalStateException("This time slot has already been booked. Please select another slot.")
                }
                tx.update(
                    slotRef,
                    mapOf(
                        "booked" to true,
                        "bookedAppointmentId" to apptRef.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val finalAppt = appointment.copy(
                    slotId = cleanSlotId,
                    bookingStatus = AppointmentStatus.CONFIRMED.name
                )
                tx.set(apptRef, finalAppt.toCreateMap(uid))
                apptRef.id
            }.await()

            Result.success(createdId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelAppointment(appointmentId: String, slotId: String?): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/appointments/$appointmentId"
        return try {
            val uid = requireUserId()
            require(appointmentId.isNotBlank()) { "Appointment ID cannot be blank" }
            val userDoc = db.collection("users").document(uid)
            val apptRef = userDoc.collection("appointments").document(appointmentId)
            val cleanSlotId = slotId?.trim().orEmpty()
            docPath = apptRef.path

            db.runTransaction { tx ->
                val slotRef = if (cleanSlotId.isNotEmpty()) {
                    userDoc.collection("appointment_slots").document(cleanSlotId)
                } else null
                val slotSnap = slotRef?.let { tx.get(it) }

                tx.update(
                    apptRef,
                    mapOf(
                        "bookingStatus" to AppointmentStatus.CANCELLED.name,
                        "slotId" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (slotRef != null && slotSnap != null && slotSnap.exists()) {
                    tx.update(
                        slotRef,
                        mapOf(
                            "booked" to false,
                            "bookedAppointmentId" to "",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                Unit
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun rescheduleAppointmentToSlot(
        appointmentId: String,
        oldSlotId: String?,
        newSlot: AppointmentSlot
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/appointments/$appointmentId"
        return try {
            val uid = requireUserId()
            require(appointmentId.isNotBlank()) { "Appointment ID cannot be blank" }
            require(newSlot.id.isNotBlank()) { "New slot ID cannot be blank" }
            val userDoc = db.collection("users").document(uid)
            val apptRef = userDoc.collection("appointments").document(appointmentId)
            val newSlotRef = userDoc.collection("appointment_slots").document(newSlot.id)
            val cleanOldId = oldSlotId?.trim().orEmpty()
            val oldSlotRef = if (cleanOldId.isNotEmpty() && cleanOldId != newSlot.id) {
                userDoc.collection("appointment_slots").document(cleanOldId)
            } else null
            docPath = apptRef.path

            db.runTransaction { tx ->
                val newSlotSnap = tx.get(newSlotRef)
                if (!newSlotSnap.exists() || (newSlotSnap.getBoolean("booked") == true)) {
                    throw IllegalStateException("The selected reschedule slot is already booked.")
                }
                val oldSlotSnap = oldSlotRef?.let { tx.get(it) }

                if (oldSlotRef != null && oldSlotSnap != null && oldSlotSnap.exists()) {
                    tx.update(
                        oldSlotRef,
                        mapOf(
                            "booked" to false,
                            "bookedAppointmentId" to "",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.update(
                    newSlotRef,
                    mapOf(
                        "booked" to true,
                        "bookedAppointmentId" to appointmentId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    apptRef,
                    mapOf(
                        "appointmentEpochMs" to newSlot.slotEpochMs,
                        "slotId" to newSlot.id,
                        "hospitalName" to newSlot.hospitalName.take(120),
                        "location" to newSlot.location.take(160),
                        "department" to newSlot.department.take(100),
                        "doctorName" to newSlot.doctorName.take(100),
                        "bookingStatus" to AppointmentStatus.RESCHEDULED.name,
                        "rescheduleRequested" to false,
                        "rescheduleReason" to "",
                        "reschedulePreferredSlot" to "${newSlot.dateLabel} ${newSlot.timeLabel}".take(120),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                Unit
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAppointmentStaffRecord(
        appointmentId: String,
        bookingStatus: String,
        reportStatus: String,
        followUpDateText: String,
        followUpInstructions: String,
        doctorNotes: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/appointments/$appointmentId"
        return try {
            val uid = requireUserId()
            require(appointmentId.isNotBlank()) { "Appointment ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("appointments").document(appointmentId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "bookingStatus" to bookingStatus,
                    "reportStatus" to reportStatus,
                    "followUpDateText" to followUpDateText.trim().take(120),
                    "followUpInstructions" to followUpInstructions.trim().take(600),
                    "doctorNotes" to doctorNotes.trim().take(800),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePatientProfile(profile: PatientProfile): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/patient_profiles/primary"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("patient_profiles").document("primary")
            docPath = docRef.path
            val existing = docRef.get().await()
            val nowMs = System.currentTimeMillis()
            if (existing.exists()) {
                // Patients may update personal details, preferred language, and notification settings,
                // while clinician-verified medical history and doctorNotes remain protected.
                docRef.update(
                    mapOf(
                        "fullName" to profile.fullName.trim().take(120).ifBlank { "Patient" },
                        "photoUri" to profile.photoUri.trim().take(400),
                        "dateOfBirth" to profile.dateOfBirth.trim().take(20),
                        "gender" to profile.gender.trim().take(40),
                        "mobileNumber" to profile.mobileNumber.trim().take(30),
                        "email" to profile.email.trim().take(120),
                        "residentialAddress" to profile.residentialAddress.trim().take(300),
                        "emergencyContactName" to profile.emergencyContactName.trim().take(120),
                        "emergencyContactNumber" to profile.emergencyContactNumber.trim().take(30),
                        "preferredLanguage" to profile.preferredLanguage.trim().take(40),
                        "notifyInApp" to profile.notifyInApp,
                        "notifyPush" to profile.notifyPush,
                        "notifySms" to profile.notifySms,
                        "notifyEmail" to profile.notifyEmail,
                        "lastUpdatedEpochMs" to nowMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(profile.copy(lastUpdatedEpochMs = nowMs).toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePatientProfileMedicalByStaff(profile: PatientProfile): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/patient_profiles/primary"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("patient_profiles").document("primary")
            docPath = docRef.path
            val nowMs = System.currentTimeMillis()
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "heightCm" to profile.heightCm.coerceIn(0.0, 300.0),
                        "weightKg" to profile.weightKg.coerceIn(0.0, 500.0),
                        "specialCareNeeds" to profile.specialCareNeeds.trim().take(300),
                        "bloodGroup" to profile.bloodGroup.trim().take(12),
                        "knownAllergies" to profile.knownAllergies.trim().take(400),
                        "existingConditions" to profile.existingConditions.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(30),
                        "currentMedications" to profile.currentMedications.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(30),
                        "previousSurgeries" to profile.previousSurgeries.trim().take(400),
                        "medicalHistory" to profile.medicalHistory.trim().take(800),
                        "familyMedicalHistory" to profile.familyMedicalHistory.trim().take(600),
                        "preferredDoctor" to profile.preferredDoctor.trim().take(120),
                        "hospitalName" to profile.hospitalName.trim().take(120),
                        "lastVisitText" to profile.lastVisitText.trim().take(160),
                        "doctorNotes" to profile.doctorNotes.trim().take(800),
                        "lastUpdatedEpochMs" to nowMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(profile.copy(lastUpdatedEpochMs = nowMs).toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePatientProfileDoctorNotes(doctorNotes: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/patient_profiles/primary"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("patient_profiles").document("primary")
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "doctorNotes" to doctorNotes.trim().take(800),
                    "lastUpdatedEpochMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addMedicalReport(report: MedicalReport): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/medical_reports"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("medical_reports")
            val docRef = colRef.document()
            docPath = docRef.path
            docRef.set(report.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMedicalReportStatus(reportId: String, status: String, notes: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/medical_reports/$reportId"
        return try {
            val uid = requireUserId()
            require(reportId.isNotBlank()) { "Report ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("medical_reports").document(reportId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to status,
                    "notes" to notes.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveAppointmentSlot(slot: AppointmentSlot): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/appointment_slots"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("appointment_slots")
            val docRef = if (slot.id.isNotBlank()) colRef.document(slot.id) else colRef.document()
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "hospitalName" to slot.hospitalName.trim().take(120),
                        "department" to slot.department.trim().take(100),
                        "doctorId" to slot.doctorId.trim().take(64),
                        "doctorName" to slot.doctorName.trim().take(100),
                        "location" to slot.location.trim().take(160),
                        "slotEpochMs" to slot.slotEpochMs.coerceAtLeast(1L),
                        "dateLabel" to slot.dateLabel.trim().take(40),
                        "timeLabel" to slot.timeLabel.trim().take(30),
                        "booked" to slot.booked,
                        "bookedAppointmentId" to slot.bookedAppointmentId.trim().take(64),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(slot.toCreateMap(uid)).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveDoctor(doctor: HospitalDoctor): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/doctors"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("doctors")
            val docRef = if (doctor.id.isNotBlank()) colRef.document(doctor.id) else colRef.document()
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "fullName" to doctor.fullName.trim().take(100),
                        "qualification" to doctor.qualification.trim().take(120),
                        "department" to doctor.department.trim().take(100),
                        "specialty" to doctor.specialty.trim().take(160),
                        "experienceYears" to doctor.experienceYears.coerceIn(0, 80),
                        "hospitalName" to doctor.hospitalName.trim().take(120),
                        "roomLocation" to doctor.roomLocation.trim().take(160),
                        "availableDays" to doctor.availableDays.trim().take(80),
                        "active" to doctor.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(doctor.toCreateMap(uid)).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveNotificationTemplate(template: NotificationTemplate): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notification_templates/${template.id}"
        return try {
            val uid = requireUserId()
            val tplId = template.id.ifBlank { "tpl_${template.stageKey.lowercase()}" }
            val docRef = db.collection("users").document(uid).collection("notification_templates").document(tplId)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "title" to template.title.trim().take(120),
                        "bodyTemplate" to template.bodyTemplate.trim().take(500),
                        "hoursBefore" to template.hoursBefore.coerceIn(-1, 168),
                        "enabled" to template.enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(template.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePatientProgress(
        appointmentId: String,
        portalOpened: Boolean,
        completedItemIds: List<String>,
        uploadedDocuments: List<String>,
        language: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/appointments/$appointmentId"
        return try {
            val uid = requireUserId()
            require(appointmentId.isNotBlank()) { "Appointment ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("appointments").document(appointmentId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "portalOpened" to portalOpened,
                    "completedItemIds" to completedItemIds.take(80),
                    "uploadedDocuments" to uploadedDocuments.take(30),
                    "language" to language,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitRescheduleRequest(
        appointmentId: String,
        requested: Boolean,
        reason: String,
        preferredSlot: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/appointments/$appointmentId"
        return try {
            val uid = requireUserId()
            require(appointmentId.isNotBlank()) { "Appointment ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("appointments").document(appointmentId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "rescheduleRequested" to requested,
                    "rescheduleReason" to reason.take(400),
                    "reschedulePreferredSlot" to preferredSlot.take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun logStaffReminder(
        appointmentId: String,
        newCount: Int,
        note: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/appointments/$appointmentId"
        return try {
            val uid = requireUserId()
            require(appointmentId.isNotBlank()) { "Appointment ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("appointments").document(appointmentId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "remindersSentCount" to newCount.coerceIn(0, 100),
                    "lastReminderNote" to note.take(240),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProcedureRule(
        rule: ProcedureRule,
        actorName: String,
        changeSummary: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/procedure_rules/${rule.id}"
        return try {
            val uid = requireUserId()
            val ruleId = rule.id.ifBlank { rule.procedureCode }
            require(ruleId.isNotBlank()) { "Rule ID cannot be blank" }
            val ruleRef = db.collection("users").document(uid).collection("procedure_rules").document(ruleId)
            docPath = ruleRef.path

            val existing = ruleRef.get().await()
            if (existing.exists()) {
                ruleRef.update(
                    mapOf(
                        "procedureName" to rule.procedureName.take(120),
                        "department" to rule.department.take(100),
                        "fastingNoFoodHours" to rule.fastingNoFoodHours.coerceIn(0, 72),
                        "fastingWaterUntilHours" to rule.fastingWaterUntilHours.coerceIn(0, 48),
                        "fastingNote" to rule.fastingNote.take(400),
                        "requiredLabs" to rule.requiredLabs.take(15),
                        "medicationRules" to rule.medicationRules.take(20),
                        "requiredDocuments" to rule.requiredDocuments.take(20),
                        "logistics" to rule.logistics.take(20),
                        "arriveEarlyMinutes" to rule.arriveEarlyMinutes.coerceIn(0, 240),
                        "escortRequired" to rule.escortRequired,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ruleRef.set(rule.toCreateMap(uid)).await()
            }

            val logRef = db.collection("users").document(uid).collection("audit_logs").document()
            docPath = logRef.path
            val auditLog = AuditLog(
                userId = uid,
                actorName = actorName.ifBlank { "Clinical Admin" }.take(100),
                procedureCode = rule.procedureCode.take(64),
                procedureName = rule.procedureName.take(120),
                changeSummary = changeSummary.take(500)
            )
            logRef.set(auditLog.toCreateMap(uid)).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLabTestDefinition(
        test: LabTestDefinition,
        actorName: String,
        changeSummary: String
    ): Result<Unit> {
        val cleanCode = test.testCode.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val testId = test.id.ifBlank { cleanCode }
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/lab_tests/$testId"
        return try {
            val uid = requireUserId()
            require(testId.isNotBlank()) { "Lab test code cannot be blank" }
            val testRef = db.collection("users").document(uid).collection("lab_tests").document(testId)
            docPath = testRef.path

            val minWake = test.wakeToDrawMinHours.coerceIn(0, 12)
            val maxWake = test.wakeToDrawMaxHours.coerceIn(minWake, 12)
            val cleanAliases = test.aliases.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(15)

            val existing = testRef.get().await()
            if (existing.exists()) {
                testRef.update(
                    mapOf(
                        "displayName" to test.displayName.trim().take(120).ifBlank { testId },
                        "aliases" to cleanAliases,
                        "fastingPolicy" to test.parsedFastingPolicy().name,
                        "fastingHours" to test.fastingHours.coerceIn(0, 72),
                        "waterAllowed" to test.waterAllowed,
                        "collectionWindow" to test.parsedCollectionWindow().name,
                        "wakeToDrawMinHours" to minWake,
                        "wakeToDrawMaxHours" to maxWake,
                        "requiresClinicalIndication" to test.requiresClinicalIndication,
                        "patientNote" to test.patientNote.trim().take(400),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                testRef.set(test.copy(testCode = cleanCode).toCreateMap(uid)).await()
            }

            val logRef = db.collection("users").document(uid).collection("audit_logs").document()
            docPath = logRef.path
            val auditLog = AuditLog(
                userId = uid,
                actorName = actorName.ifBlank { "Clinical Admin" }.take(100),
                procedureCode = cleanCode.take(64),
                procedureName = "Lab Test: ${test.displayName.trim().ifBlank { cleanCode }}".take(120),
                changeSummary = changeSummary.take(500)
            )
            logRef.set(auditLog.toCreateMap(uid)).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private fun Appointment.toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "accessCode" to accessCode.take(24).ifBlank { "MC-1000" },
        "patientCode" to patientCode.take(40),
        "patientName" to patientName.take(120).ifBlank { "Patient" },
        "patientAge" to patientAge.coerceIn(0, 125),
        "patientGender" to patientGender.take(40),
        "patientDob" to patientDob.take(20).ifBlank { "1970-01-01" },
        "patientPhone" to patientPhone.take(25).ifBlank { "9999999999" },
        "language" to language,
        "procedureId" to procedureId.take(64),
        "procedureName" to procedureName.take(120),
        "testCodes" to testCodes.map { it.trim().take(64) }.filter { it.isNotEmpty() }.take(20),
        "appointmentEpochMs" to appointmentEpochMs.coerceAtLeast(1L),
        "department" to department.take(100).ifBlank { "Outpatient" },
        "doctorName" to doctorName.take(100).ifBlank { "Attending Physician" },
        "hospitalName" to hospitalName.take(120).ifBlank { "DSU Hospital" },
        "location" to location.take(160),
        "bookingStatus" to parsedBookingStatus().name,
        "slotId" to slotId.take(64),
        "notes" to notes.take(500),
        "reportStatus" to parsedReportStatus().name,
        "followUpDateText" to followUpDateText.take(120),
        "followUpInstructions" to followUpInstructions.take(600),
        "doctorNotes" to doctorNotes.take(800),
        "medications" to medications.take(25),
        "conditions" to conditions.take(25),
        "allergies" to allergies.take(300),
        "pregnantStatus" to pregnantStatus,
        "mobilityNeeds" to mobilityNeeds.take(200),
        "portalOpened" to portalOpened,
        "completedItemIds" to completedItemIds.take(80),
        "uploadedDocuments" to uploadedDocuments.take(30),
        "rescheduleRequested" to rescheduleRequested,
        "rescheduleReason" to rescheduleReason.take(400),
        "reschedulePreferredSlot" to reschedulePreferredSlot.take(120),
        "remindersSentCount" to remindersSentCount.coerceIn(0, 100),
        "lastReminderNote" to lastReminderNote.take(240),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun PatientProfile.toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "patientCode" to patientCode.trim().take(40),
        "fullName" to fullName.trim().take(120).ifBlank { "Patient" },
        "photoUri" to photoUri.trim().take(400),
        "dateOfBirth" to dateOfBirth.trim().take(20),
        "gender" to gender.trim().take(40),
        "mobileNumber" to mobileNumber.trim().take(30),
        "email" to email.trim().take(120),
        "residentialAddress" to residentialAddress.trim().take(300),
        "emergencyContactName" to emergencyContactName.trim().take(120),
        "emergencyContactNumber" to emergencyContactNumber.trim().take(30),
        "heightCm" to heightCm.coerceIn(0.0, 300.0),
        "weightKg" to weightKg.coerceIn(0.0, 500.0),
        "specialCareNeeds" to specialCareNeeds.trim().take(300),
        "bloodGroup" to bloodGroup.trim().take(12),
        "knownAllergies" to knownAllergies.trim().take(400),
        "existingConditions" to existingConditions.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(30),
        "currentMedications" to currentMedications.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(30),
        "previousSurgeries" to previousSurgeries.trim().take(400),
        "medicalHistory" to medicalHistory.trim().take(800),
        "familyMedicalHistory" to familyMedicalHistory.trim().take(600),
        "preferredLanguage" to preferredLanguage.trim().take(40),
        "preferredDoctor" to preferredDoctor.trim().take(120),
        "hospitalName" to hospitalName.trim().take(120),
        "lastVisitText" to lastVisitText.trim().take(160),
        "doctorNotes" to doctorNotes.trim().take(800),
        "notifyInApp" to notifyInApp,
        "notifyPush" to notifyPush,
        "notifySms" to notifySms,
        "notifyEmail" to notifyEmail,
        "lastUpdatedEpochMs" to lastUpdatedEpochMs.coerceAtLeast(1L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun MedicalReport.toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "appointmentId" to appointmentId.trim().take(64),
        "title" to title.trim().take(140).ifBlank { "Medical Report" },
        "category" to category.trim().take(60).ifBlank { "Lab Report" },
        "fileName" to fileName.trim().take(160).ifBlank { "report.pdf" },
        "mimeType" to mimeType.trim().take(80).ifBlank { "application/pdf" },
        "fileUri" to fileUri.trim().take(500),
        "status" to parsedStatus().name,
        "uploadedBy" to uploadedBy.trim().take(100).ifBlank { "Patient Upload" },
        "uploadedEpochMs" to uploadedEpochMs.coerceAtLeast(1L),
        "notes" to notes.trim().take(500),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun AppointmentSlot.toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "hospitalName" to hospitalName.trim().take(120).ifBlank { "DSU Hospital" },
        "department" to department.trim().take(100).ifBlank { "Outpatient" },
        "doctorId" to doctorId.trim().take(64),
        "doctorName" to doctorName.trim().take(100).ifBlank { "Doctor" },
        "location" to location.trim().take(160),
        "slotEpochMs" to slotEpochMs.coerceAtLeast(1L),
        "dateLabel" to dateLabel.trim().take(40).ifBlank { "Upcoming" },
        "timeLabel" to timeLabel.trim().take(30).ifBlank { "09:00 AM" },
        "booked" to booked,
        "bookedAppointmentId" to bookedAppointmentId.trim().take(64),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun HospitalDoctor.toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "fullName" to fullName.trim().take(100).ifBlank { "Doctor" },
        "qualification" to qualification.trim().take(120),
        "department" to department.trim().take(100).ifBlank { "Outpatient" },
        "specialty" to specialty.trim().take(160),
        "experienceYears" to experienceYears.coerceIn(0, 80),
        "hospitalName" to hospitalName.trim().take(120).ifBlank { "DSU Hospital" },
        "roomLocation" to roomLocation.trim().take(160),
        "availableDays" to availableDays.trim().take(80),
        "active" to active,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun NotificationTemplate.toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "stageKey" to stageKey.trim().uppercase().take(32),
        "title" to title.trim().take(120).ifBlank { "Reminder" },
        "bodyTemplate" to bodyTemplate.trim().take(500).ifBlank { "Appointment reminder." },
        "hoursBefore" to hoursBefore.coerceIn(-1, 168),
        "enabled" to enabled,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun ProcedureRule.toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "procedureCode" to procedureCode.take(64),
        "procedureName" to procedureName.take(120),
        "department" to department.take(100),
        "fastingNoFoodHours" to fastingNoFoodHours.coerceIn(0, 72),
        "fastingWaterUntilHours" to fastingWaterUntilHours.coerceIn(0, 48),
        "fastingNote" to fastingNote.take(400),
        "requiredLabs" to requiredLabs.take(15),
        "medicationRules" to medicationRules.take(20),
        "requiredDocuments" to requiredDocuments.take(20),
        "logistics" to logistics.take(20),
        "arriveEarlyMinutes" to arriveEarlyMinutes.coerceIn(0, 240),
        "escortRequired" to escortRequired,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun LabTestDefinition.toCreateMap(uid: String): Map<String, Any> {
        val minWake = wakeToDrawMinHours.coerceIn(0, 12)
        val maxWake = wakeToDrawMaxHours.coerceIn(minWake, 12)
        val cleanCode = testCode.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64)
        return mapOf(
            "userId" to uid,
            "testCode" to cleanCode,
            "displayName" to displayName.trim().take(120).ifBlank { cleanCode },
            "aliases" to aliases.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(15),
            "fastingPolicy" to parsedFastingPolicy().name,
            "fastingHours" to fastingHours.coerceIn(0, 72),
            "waterAllowed" to waterAllowed,
            "collectionWindow" to parsedCollectionWindow().name,
            "wakeToDrawMinHours" to minWake,
            "wakeToDrawMaxHours" to maxWake,
            "requiresClinicalIndication" to requiresClinicalIndication,
            "patientNote" to patientNote.trim().take(400),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun AuditLog.toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "actorName" to actorName.take(100),
        "procedureCode" to procedureCode.take(64),
        "procedureName" to procedureName.take(120),
        "changeSummary" to changeSummary.take(500),
        "createdAt" to FieldValue.serverTimestamp()
    )
}
