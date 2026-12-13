package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.PreVisitFirestoreRepository
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutFromGoogle
import com.example.ui.PreVisitViewModel
import com.example.ui.screens.AdminRuleEditorScreen
import com.example.ui.screens.CreateAppointmentScreen
import com.example.ui.screens.LandingScreen
import com.example.ui.screens.PatientDashboardScreen
import com.example.ui.screens.PatientHomeScreen
import com.example.ui.screens.PatientVerifyScreen
import com.example.ui.screens.SmartBookAppointmentScreen
import com.example.ui.screens.StaffAuthScreen
import com.example.ui.screens.StaffDashboardScreen
import com.example.ui.screens.StaffPatientDetailScreen
import com.example.ui.theme.PreVisitTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

const val ROUTE_LANDING = "landing"
const val ROUTE_PATIENT_DASHBOARD = "patient_dashboard"
const val ROUTE_SMART_BOOKING = "smart_booking"
const val ROUTE_PATIENT_VERIFY = "patient_verify"
const val ROUTE_PATIENT_HOME = "patient_home/{appointmentId}"
const val ROUTE_STAFF_AUTH = "staff_auth"
const val ROUTE_STAFF_DASHBOARD = "staff_dashboard"
const val ROUTE_STAFF_DETAIL = "staff_detail/{appointmentId}"
const val ROUTE_CREATE_APPOINTMENT = "create_appointment"
const val ROUTE_ADMIN_RULES = "admin_rules"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            PreVisitTheme {
                PreVisitAppRoot()
            }
        }
    }
}

@Composable
fun PreVisitAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val uid = currentUser?.uid
    val displayName = currentUser?.displayName ?: currentUser?.email
    val sessionKey = uid ?: "patient_guest"

    key(sessionKey) {
        val vm: PreVisitViewModel = viewModel(
            key = sessionKey,
            factory = viewModelFactory {
                initializer {
                    val repo = if (uid != null) PreVisitFirestoreRepository(context.applicationContext) else null
                    PreVisitViewModel(
                        currentUserId = uid,
                        currentUserDisplayName = displayName,
                        firestoreRepository = repo
                    )
                }
            }
        )

        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }

        val plans by vm.preparationPlans.collectAsStateWithLifecycle()
        val rules by vm.rules.collectAsStateWithLifecycle()
        val labTests by vm.labTests.collectAsStateWithLifecycle()
        val auditLogs by vm.auditLogs.collectAsStateWithLifecycle()
        val analytics by vm.staffAnalytics.collectAsStateWithLifecycle()
        val overviewMetrics by vm.staffOverviewMetrics.collectAsStateWithLifecycle()
        val demoShowcase by vm.demoPatientShowcase.collectAsStateWithLifecycle()
        val patientProfile by vm.patientProfile.collectAsStateWithLifecycle()
        val medicalReports by vm.medicalReports.collectAsStateWithLifecycle()
        val appointmentSlots by vm.appointmentSlots.collectAsStateWithLifecycle()
        val doctors by vm.doctors.collectAsStateWithLifecycle()
        val notificationTemplates by vm.notificationTemplates.collectAsStateWithLifecycle()
        val dashboardSummary by vm.patientDashboardSummary.collectAsStateWithLifecycle()
        val smartNotifications by vm.smartNotifications.collectAsStateWithLifecycle()
        val syncError by vm.syncError.collectAsStateWithLifecycle()
        val snackbarMsg by vm.snackbarMessage.collectAsStateWithLifecycle()
        val explainTarget by vm.explainTargetItem.collectAsStateWithLifecycle()
        val explainState by vm.explainState.collectAsStateWithLifecycle()
        val qaHistory by vm.qaHistory.collectAsStateWithLifecycle()
        val qaState by vm.qaState.collectAsStateWithLifecycle()

        LaunchedEffect(snackbarMsg) {
            val msg = snackbarMsg
            if (msg != null) {
                snackbarHostState.showSnackbar(msg)
                vm.clearSnackbar()
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = ROUTE_LANDING,
                enterTransition = {
                    fadeIn(animationSpec = tween(220)) +
                        slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(220))
                },
                exitTransition = {
                    fadeOut(animationSpec = tween(180))
                },
                popEnterTransition = {
                    fadeIn(animationSpec = tween(220))
                },
                popExitTransition = {
                    fadeOut(animationSpec = tween(180)) +
                        slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(220))
                }
            ) {
                composable(ROUTE_LANDING) {
                    LandingScreen(
                        isStaffSignedIn = uid != null,
                        staffDisplayName = displayName,
                        onPatientSelected = { navController.navigate(ROUTE_PATIENT_DASHBOARD) },
                        onOpenPassCodeVerify = { navController.navigate(ROUTE_PATIENT_VERIFY) },
                        onStaffSelected = {
                            if (uid != null) {
                                navController.navigate(ROUTE_STAFF_DASHBOARD)
                            } else {
                                navController.navigate(ROUTE_STAFF_AUTH)
                            }
                        }
                    )
                }

                composable(ROUTE_PATIENT_DASHBOARD) {
                    PatientDashboardScreen(
                        profile = patientProfile,
                        summary = dashboardSummary,
                        plans = plans,
                        reports = medicalReports,
                        slots = appointmentSlots,
                        smartNotifications = smartNotifications,
                        qaHistory = qaHistory,
                        qaState = qaState,
                        demoShowcase = demoShowcase,
                        onAskAssistantQuestion = { q, lang -> vm.askDashboardAssistantQuestion(q, lang) },
                        onBookNewAppointment = { navController.navigate(ROUTE_SMART_BOOKING) },
                        onOpenPreparationGuide = { appointmentId ->
                            vm.clearQaForPatient()
                            navController.navigate("patient_home/$appointmentId")
                        },
                        onOpenAccessCodeVerify = { navController.navigate(ROUTE_PATIENT_VERIFY) },
                        onSaveProfile = { updated -> vm.savePatientProfile(updated) },
                        onUploadMedicalReport = { report -> vm.addMedicalReport(report) },
                        onCancelAppointment = { apptId, slotId -> vm.cancelAppointment(apptId, slotId) },
                        onRescheduleToSlot = { apptId, oldSlotId, newSlot ->
                            vm.rescheduleAppointmentToSlot(apptId, oldSlotId, newSlot)
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(ROUTE_SMART_BOOKING) {
                    SmartBookAppointmentScreen(
                        profile = patientProfile,
                        doctors = doctors,
                        slots = appointmentSlots,
                        rules = rules,
                        labTests = labTests,
                        onConfirmBooking = { appt, slotId, onSuccess, onError ->
                            vm.bookSmartAppointment(appt, slotId, onSuccess, onError)
                        },
                        onOpenBookedPrepGuide = { bookedId ->
                            vm.clearQaForPatient()
                            navController.navigate("patient_home/$bookedId") {
                                popUpTo(ROUTE_SMART_BOOKING) { inclusive = true }
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(ROUTE_PATIENT_VERIFY) {
                    PatientVerifyScreen(
                        plans = plans,
                        onVerifyCredentials = { phone, dob -> vm.verifyPatient(phone, dob) },
                        onOpenPatientPortal = { appointmentId ->
                            vm.clearQaForPatient()
                            navController.navigate("patient_home/$appointmentId")
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = ROUTE_PATIENT_HOME,
                    arguments = listOf(navArgument("appointmentId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val appointmentId = backStackEntry.arguments?.getString("appointmentId").orEmpty()
                    val plan = plans.firstOrNull { it.appointment.id == appointmentId }
                    if (plan != null) {
                        PatientHomeScreen(
                            plan = plan,
                            explainTargetItem = explainTarget,
                            explainState = explainState,
                            qaHistory = qaHistory,
                            qaState = qaState,
                            onToggleItem = { itemId -> vm.toggleChecklistItem(appointmentId, itemId) },
                            onUploadDocument = { itemId, fileName -> vm.attachDocument(appointmentId, itemId, fileName) },
                            onChangeLanguage = { lang -> vm.updatePatientLanguage(appointmentId, lang) },
                            onRequestReschedule = { reason, slot -> vm.submitRescheduleRequest(appointmentId, reason, slot) },
                            onExplainItem = { item, lang ->
                                vm.explainChecklistItem(
                                    item = item,
                                    procedureName = plan.appointment.procedureName,
                                    doctorName = plan.appointment.doctorName,
                                    language = lang
                                )
                            },
                            onDismissExplain = { vm.dismissExplanation() },
                            onAskQuestion = { q, lang -> vm.askPatientQuestion(q, plan, lang) },
                            onPortalOpened = { vm.markPortalOpened(appointmentId) },
                            onCancelAppointment = {
                                vm.cancelAppointment(appointmentId, plan.appointment.slotId)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }

                composable(ROUTE_STAFF_AUTH) {
                    if (uid != null) {
                        LaunchedEffect(uid) {
                            navController.navigate(ROUTE_STAFF_DASHBOARD) {
                                popUpTo(ROUTE_STAFF_AUTH) { inclusive = true }
                            }
                        }
                    } else {
                        StaffAuthScreen(
                            onAuthSuccess = {
                                currentUser = Firebase.auth.currentUser
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }

                composable(ROUTE_STAFF_DASHBOARD) {
                    if (uid == null) {
                        StaffAuthScreen(
                            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                            onBack = { navController.popBackStack(ROUTE_LANDING, inclusive = false) }
                        )
                    } else {
                        StaffDashboardScreen(
                            staffName = displayName,
                            plans = plans,
                            analytics = analytics,
                            overviewMetrics = overviewMetrics,
                            syncError = syncError,
                            onDismissSyncError = { vm.clearSyncError() },
                            onOpenPatientDetail = { appointmentId ->
                                navController.navigate("staff_detail/$appointmentId")
                            },
                            onOpenCreateAppointment = { navController.navigate(ROUTE_CREATE_APPOINTMENT) },
                            onOpenRuleEditor = { navController.navigate(ROUTE_ADMIN_RULES) },
                            onSendReminder = { appointmentId, note -> vm.sendStaffReminder(appointmentId, note) },
                            onSignOut = {
                                signOutFromGoogle(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSignOutComplete = { currentUser = null }
                                )
                            },
                            onBackToLanding = { navController.popBackStack(ROUTE_LANDING, inclusive = false) }
                        )
                    }
                }

                composable(
                    route = ROUTE_STAFF_DETAIL,
                    arguments = listOf(navArgument("appointmentId") { type = NavType.StringType })
                ) { backStackEntry ->
                    if (uid == null) {
                        StaffAuthScreen(
                            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                            onBack = { navController.popBackStack(ROUTE_LANDING, inclusive = false) }
                        )
                    } else {
                        val appointmentId = backStackEntry.arguments?.getString("appointmentId").orEmpty()
                        val plan = plans.firstOrNull { it.appointment.id == appointmentId }
                        if (plan != null) {
                            StaffPatientDetailScreen(
                                plan = plan,
                                patientProfile = patientProfile,
                                reports = medicalReports,
                                onSendReminder = { note -> vm.sendStaffReminder(appointmentId, note) },
                                onUpdateStaffRecord = { bStatus, rStatus, fuDate, fuInstr, notes ->
                                    vm.updateAppointmentStaffRecord(
                                        appointmentId = appointmentId,
                                        bookingStatus = bStatus,
                                        reportStatus = rStatus,
                                        followUpDateText = fuDate,
                                        followUpInstructions = fuInstr,
                                        doctorNotes = notes
                                    )
                                },
                                onUpdateStaffPatientMedicalProfile = { updated ->
                                    vm.updateStaffPatientMedicalProfile(updated)
                                },
                                onPublishReport = { report -> vm.addMedicalReport(report) },
                                onPreviewAsPatient = {
                                    vm.clearQaForPatient()
                                    navController.navigate("patient_home/$appointmentId")
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }

                composable(ROUTE_CREATE_APPOINTMENT) {
                    if (uid == null) {
                        StaffAuthScreen(
                            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                            onBack = { navController.popBackStack(ROUTE_LANDING, inclusive = false) }
                        )
                    } else {
                        CreateAppointmentScreen(
                            availableRules = rules,
                            availableLabTests = labTests,
                            onCreateAppointment = { appt ->
                                vm.createAppointment(appt) {
                                    navController.popBackStack()
                                }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }

                composable(ROUTE_ADMIN_RULES) {
                    if (uid == null) {
                        StaffAuthScreen(
                            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                            onBack = { navController.popBackStack(ROUTE_LANDING, inclusive = false) }
                        )
                    } else {
                        AdminRuleEditorScreen(
                            rules = rules,
                            labTests = labTests,
                            auditLogs = auditLogs,
                            doctors = doctors,
                            slots = appointmentSlots,
                            notificationTemplates = notificationTemplates,
                            plans = plans,
                            overviewMetrics = overviewMetrics,
                            onSaveRule = { updatedRule, summary ->
                                vm.saveProcedureRule(updatedRule, summary)
                            },
                            onSaveLabTest = { updatedTest, summary ->
                                vm.saveLabTestDefinition(updatedTest, summary)
                            },
                            onSaveDoctor = { doc -> vm.saveDoctor(doc) },
                            onSaveSlot = { slot -> vm.saveAppointmentSlot(slot) },
                            onSaveTemplate = { tpl -> vm.saveNotificationTemplate(tpl) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp)
            )
        }
    }
}
