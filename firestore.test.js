const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "nurse_alice_123";
const BOB_UID = "nurse_bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validAppointmentPayload(uid, createdAt) {
  return {
    userId: uid,
    accessCode: "PV-4821",
    patientName: "Ramesh Kulkarni",
    patientAge: 62,
    patientDob: "1964-08-19",
    patientPhone: "9845011223",
    language: "KANNADA",
    procedureId: "endoscopy",
    procedureName: "Upper GI Endoscopy",
    appointmentEpochMs: Date.now() + 86400000,
    department: "Gastroenterology",
    doctorName: "Dr. Meera Nair",
    medications: ["Insulin", "Metformin"],
    conditions: ["Diabetes"],
    allergies: "None",
    pregnantStatus: "NOT_APPLICABLE",
    mobilityNeeds: "None",
    portalOpened: false,
    completedItemIds: [],
    uploadedDocuments: [],
    rescheduleRequested: false,
    rescheduleReason: "",
    reschedulePreferredSlot: "",
    remindersSentCount: 0,
    lastReminderNote: "",
    createdAt,
    updatedAt: createdAt,
  };
}

function validRulePayload(uid, createdAt) {
  return {
    userId: uid,
    procedureCode: "endoscopy",
    procedureName: "Upper GI Endoscopy",
    department: "Gastroenterology",
    fastingNoFoodHours: 8,
    fastingWaterUntilHours: 2,
    fastingNote: "Stop solid food 8 hours prior.",
    requiredLabs: [
      { labName: "CBC", deadlineDaysBefore: 5, conditionFilter: "ALL", details: "Recent blood count" },
    ],
    medicationRules: [
      { triggerMedOrCondition: "Insulin", actionSummary: "Hold morning rapid-acting insulin", daysBefore: 0, highRisk: true },
    ],
    requiredDocuments: ["Government Photo ID", "Insurance Card"],
    logistics: ["Arrive 30 min early", "Bring an escort"],
    arriveEarlyMinutes: 30,
    escortRequired: true,
    createdAt,
    updatedAt: createdAt,
  };
}

function validLabTestPayload(uid, createdAt) {
  return {
    userId: uid,
    testCode: "FBS",
    displayName: "Fasting Blood Sugar (FBS)",
    aliases: ["FBS", "Fasting Blood Sugar"],
    fastingPolicy: "REQUIRED",
    fastingHours: 8,
    waterAllowed: true,
    collectionWindow: "ANYTIME",
    wakeToDrawMinHours: 0,
    wakeToDrawMaxHours: 0,
    requiresClinicalIndication: false,
    patientNote: "Empty stomach required. Plain water allowed.",
    createdAt,
    updatedAt: createdAt,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write appointments, rules, or audit logs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("appointments").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("appointments").doc("appt_1").set(
      validAppointmentPayload(ALICE_UID, now)
    )
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("procedure_rules").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("lab_tests").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("audit_logs").get());
});

test("Owner can create, list, and partially update appointments, while invalid/ghost writes fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const apptRef = aliceDb.collection("users").doc(ALICE_UID).collection("appointments").doc("appt_1");

  await assertSucceeds(apptRef.set(validAppointmentPayload(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("appointments").get());

  // Patient progress partial update
  await assertSucceeds(
    apptRef.update({
      portalOpened: true,
      completedItemIds: ["fasting_food"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Staff reminder partial update
  await assertSucceeds(
    apptRef.update({
      remindersSentCount: 1,
      lastReminderNote: "Sent SMS reminder",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reschedule update
  await assertSucceeds(
    apptRef.update({
      rescheduleRequested: true,
      rescheduleReason: "Ate breakfast by mistake",
      reschedulePreferredSlot: "Next Tuesday morning",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject ghost field on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("appointments").doc("appt_ghost").set({
      ...validAppointmentPayload(ALICE_UID, created),
      id: "appt_ghost",
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("appointments").doc("appt_future").set(
      validAppointmentPayload(ALICE_UID, new Date(Date.now() + 60000))
    )
  );

  // Reject createdAt mutation on update
  await assertFails(
    apptRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's clinic records", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("appointments").doc("appt_1").set(
      validAppointmentPayload(ALICE_UID, created)
    );
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("procedure_rules").doc("endoscopy").set(
      validRulePayload(ALICE_UID, created)
    );
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("appointments").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("appointments").doc("appt_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("appointments").doc("appt_1").update({
      portalOpened: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("procedure_rules").get());
});

test("Procedure rules support create/update and audit logs are strictly append-only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const ruleRef = aliceDb.collection("users").doc(ALICE_UID).collection("procedure_rules").doc("endoscopy");

  await assertSucceeds(ruleRef.set(validRulePayload(ALICE_UID, created)));
  await assertSucceeds(
    ruleRef.update({
      fastingNoFoodHours: 10,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const logRef = aliceDb.collection("users").doc(ALICE_UID).collection("audit_logs").doc("log_1");
  await assertSucceeds(
    logRef.set({
      userId: ALICE_UID,
      actorName: "Dr. Admin",
      procedureCode: "endoscopy",
      procedureName: "Upper GI Endoscopy",
      changeSummary: "Updated fasting window from 8h to 10h.",
      createdAt: created,
    })
  );

  // Audit logs cannot be updated or deleted
  await assertFails(logRef.update({ changeSummary: "Tampered" }));
  await assertFails(logRef.delete());
});

test("Lab Test Catalog supports owner CRUD with strict validation, cross-user isolation, and Appointment.testCodes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Appointment with testCodes succeeds
  const panelApptRef = aliceDb.collection("users").doc(ALICE_UID).collection("appointments").doc("appt_panel");
  await assertSucceeds(
    panelApptRef.set({
      ...validAppointmentPayload(ALICE_UID, created),
      procedureId: "fasting_blood_test",
      procedureName: "Fasting Blood Test Panel",
      testCodes: ["FBS", "HbA1c", "THYROID_PROFILE"],
    })
  );

  // Owner creates and updates a LabTestDefinition
  const testRef = aliceDb.collection("users").doc(ALICE_UID).collection("lab_tests").doc("FBS");
  await assertSucceeds(testRef.set(validLabTestPayload(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("lab_tests").get());
  await assertSucceeds(
    testRef.update({
      fastingHours: 10,
      patientNote: "Updated after lab lead review.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable testCode change on update
  await assertFails(
    testRef.update({
      testCode: "MUTATED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid fastingPolicy enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("lab_tests").doc("BAD_ENUM").set({
      ...validLabTestPayload(ALICE_UID, created),
      testCode: "BAD_ENUM",
      fastingPolicy: "MAYBE",
    })
  );

  // Reject wakeToDrawMaxHours < wakeToDrawMinHours
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("lab_tests").doc("BAD_WAKE").set({
      ...validLabTestPayload(ALICE_UID, created),
      testCode: "BAD_WAKE",
      collectionWindow: "MORNING_AFTER_WAKE",
      wakeToDrawMinHours: 3,
      wakeToDrawMaxHours: 1,
    })
  );

  // Reject ghost id field on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("lab_tests").doc("GHOST").set({
      ...validLabTestPayload(ALICE_UID, created),
      testCode: "GHOST",
      id: "GHOST",
    })
  );

  // Cross-user isolation: Bob cannot read or mutate Alice's lab_tests
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("lab_tests").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("lab_tests").doc("FBS").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("lab_tests").doc("FBS").update({
      fastingHours: 12,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner can delete
  await assertSucceeds(testRef.delete());
});

test("Patient profiles, medical reports, slots, doctors, and notification templates enforce strict validation and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // 1. Patient Profile create + update + vitals validation + cross-user block
  const profileRef = aliceDb.collection("users").doc(ALICE_UID).collection("patient_profiles").doc("primary");
  await assertSucceeds(
    profileRef.set({
      userId: ALICE_UID,
      patientCode: "MC-DEMO-105",
      fullName: "Ramesh Kulkarni",
      photoUri: "",
      dateOfBirth: "1964-08-19",
      gender: "Male",
      mobileNumber: "+91 98450 11223",
      email: "ramesh@example.com",
      residentialAddress: "Bengaluru",
      emergencyContactName: "Lakshmi",
      emergencyContactNumber: "9845099887",
      heightCm: 171,
      weightKg: 74,
      specialCareNeeds: "Fasting morning diabetes alert",
      bloodGroup: "B+",
      knownAllergies: "None",
      existingConditions: ["Diabetes"],
      currentMedications: ["Metformin"],
      previousSurgeries: "None",
      medicalHistory: "Managed diabetes",
      familyMedicalHistory: "Father diabetes",
      preferredLanguage: "Kannada",
      preferredDoctor: "Dr. Meera Nair",
      hospitalName: "DSU Hospital",
      lastVisitText: "4 days ago",
      doctorNotes: "Dr. Nair: Follow up in 2 weeks.",
      notifyInApp: true,
      notifyPush: true,
      notifySms: true,
      notifyEmail: false,
      lastUpdatedEpochMs: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    profileRef.update({
      mobileNumber: "+91 98450 00000",
      notifyEmail: true,
      heightCm: 172.5,
      lastUpdatedEpochMs: Date.now(),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    profileRef.update({
      heightCm: -20,
      lastUpdatedEpochMs: Date.now(),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("patient_profiles").doc("primary").get());

  // 2. Medical Report create + status update + invalid status reject
  const repRef = aliceDb.collection("users").doc(ALICE_UID).collection("medical_reports").doc("rep_1");
  await assertSucceeds(
    repRef.set({
      userId: ALICE_UID,
      appointmentId: "appt_1",
      title: "Lipid Profile Report",
      category: "Lab Report",
      fileName: "lipid.pdf",
      mimeType: "application/pdf",
      fileUri: "",
      status: "PROCESSING",
      uploadedBy: "DSU Central Lab",
      uploadedEpochMs: Date.now(),
      notes: "Pending verification",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    repRef.update({
      status: "AVAILABLE",
      notes: "Verified by pathologist",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    repRef.update({
      status: "UNKNOWN_STATUS",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("medical_reports").get());

  // 3. Appointment Slot + Doctor (with qualification & experience) + Notification Template
  const slotRef = aliceDb.collection("users").doc(ALICE_UID).collection("appointment_slots").doc("slot_1");
  await assertSucceeds(
    slotRef.set({
      userId: ALICE_UID,
      hospitalName: "DSU Hospital",
      department: "Radiology & Imaging",
      doctorId: "doc_1",
      doctorName: "Dr. Priya Krishnan",
      location: "Block B, Imaging Suite",
      slotEpochMs: Date.now() + 86400000,
      dateLabel: "Mon, 15 Dec",
      timeLabel: "10:00 AM",
      booked: false,
      bookedAppointmentId: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    slotRef.update({
      booked: true,
      bookedAppointmentId: "appt_new",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  const docRef = aliceDb.collection("users").doc(ALICE_UID).collection("doctors").doc("doc_1");
  await assertSucceeds(
    docRef.set({
      userId: ALICE_UID,
      fullName: "Dr. Priya Krishnan",
      qualification: "MBBS, MD (Radiodiagnosis)",
      department: "Radiology & Imaging",
      specialty: "Consultant Radiologist",
      experienceYears: 11,
      hospitalName: "DSU Hospital",
      roomLocation: "Suite 2",
      availableDays: "Mon - Sat",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  const tplRef = aliceDb.collection("users").doc(ALICE_UID).collection("notification_templates").doc("tpl_night");
  await assertSucceeds(
    tplRef.set({
      userId: ALICE_UID,
      stageKey: "NIGHT_BEFORE",
      title: "Night Before Prep",
      bodyTemplate: "Prepare for {procedure}",
      hoursBefore: 14,
      enabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  // Reject immutable stageKey mutation
  await assertFails(
    tplRef.update({
      stageKey: "FOLLOW_UP",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // 4. Extended Appointment booking/follow-up update
  const apptRef = aliceDb.collection("users").doc(ALICE_UID).collection("appointments").doc("appt_smart");
  await assertSucceeds(
    apptRef.set({
      ...validAppointmentPayload(ALICE_UID, created),
      patientCode: "MC-DEMO-105",
      patientGender: "Male",
      hospitalName: "DSU Hospital",
      location: "Block B, Suite 2",
      bookingStatus: "CONFIRMED",
      slotId: "slot_1",
      notes: "Fasting morning slot",
      reportStatus: "PENDING",
      followUpDateText: "",
      followUpInstructions: "",
      doctorNotes: "",
    })
  );
  await assertSucceeds(
    apptRef.update({
      bookingStatus: "COMPLETED",
      reportStatus: "AVAILABLE",
      followUpDateText: "29 Dec 10:30 AM",
      followUpInstructions: "Bring lipid results to follow-up.",
      doctorNotes: "Visit completed smoothly.",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    apptRef.update({
      bookingStatus: "INVALID_STATE",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

