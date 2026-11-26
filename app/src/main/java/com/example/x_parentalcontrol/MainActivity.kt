package com.example.x_parentalcontrol

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.PowerManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.x_parentalcontrol.child.ui.BlockedAppOverlayActivity
import com.example.x_parentalcontrol.child.ui.ChildPairingScreen
import com.example.x_parentalcontrol.child.ui.ChildProvisioningScreen
import com.example.x_parentalcontrol.child.ui.ChildStatusScreen
import com.example.x_parentalcontrol.child.ui.ChildWelcomeScreen
import com.example.x_parentalcontrol.core.datastore.PreferencesManager
import com.example.x_parentalcontrol.core.device.AppInventoryRepository
import com.example.x_parentalcontrol.core.device.DeviceOwnerManager
import com.example.x_parentalcontrol.core.device.ProtectedPackages
import com.example.x_parentalcontrol.core.device.UsageStatsRepository
import com.example.x_parentalcontrol.core.firebase.FirebaseAuthRepository
import com.example.x_parentalcontrol.core.firebase.FirestoreRepository
import com.example.x_parentalcontrol.core.model.ChildDevice
import com.example.x_parentalcontrol.core.model.DevicePolicy
import com.example.x_parentalcontrol.core.model.EnrollmentInvitation
import com.example.x_parentalcontrol.parent.ui.AddDeviceQrScreen
import com.example.x_parentalcontrol.parent.ui.AppBlockingScreen
import com.example.x_parentalcontrol.parent.ui.BedtimeSchoolScheduleScreen
import com.example.x_parentalcontrol.parent.ui.DeviceDetailScreen
import com.example.x_parentalcontrol.parent.ui.NotificationLogsScreen
import com.example.x_parentalcontrol.parent.ui.ParentAuthScreen
import com.example.x_parentalcontrol.parent.ui.ParentDashboardScreen
import com.example.x_parentalcontrol.parent.ui.ParentSettingsScreen
import com.example.x_parentalcontrol.ui.RoleSelectionScreen
import com.example.x_parentalcontrol.parent.ui.ScreenTimeLimitsScreen
import com.example.x_parentalcontrol.service.AppLockService
import com.example.x_parentalcontrol.service.FamilyGuardAccessibilityService
import com.example.x_parentalcontrol.service.FamilyGuardNotificationService
import com.example.x_parentalcontrol.ui.theme.XParentalControlTheme
import com.example.x_parentalcontrol.worker.ScreenTimeEnforcerWorker
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var prefsManager: PreferencesManager
    private lateinit var authRepo: FirebaseAuthRepository
    private lateinit var firestoreRepo: FirestoreRepository
    private lateinit var deviceOwnerManager: DeviceOwnerManager
    private lateinit var usageStatsRepo: UsageStatsRepository
    private lateinit var appInventoryRepo: AppInventoryRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        prefsManager = PreferencesManager(applicationContext)
        authRepo = FirebaseAuthRepository()
        firestoreRepo = FirestoreRepository()
        deviceOwnerManager = DeviceOwnerManager(applicationContext)
        usageStatsRepo = UsageStatsRepository(applicationContext)
        appInventoryRepo = AppInventoryRepository(applicationContext)

        // Schedule periodic screen time enforcer
        ScreenTimeEnforcerWorker.schedule(applicationContext)

        // Start AppLockService foreground overlay monitor
        try {
            AppLockService.start(applicationContext)
        } catch (e: Exception) {
            // Service handles background startup limits
        }

        setContent {
            XParentalControlTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FamilyGuardAppNavHost(
                        prefsManager = prefsManager,
                        authRepo = authRepo,
                        firestoreRepo = firestoreRepo,
                        deviceOwnerManager = deviceOwnerManager,
                        usageStatsRepo = usageStatsRepo,
                        appInventoryRepo = appInventoryRepo,
                        openUsageAccessSettings = { startActivity(Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                        openNotificationAccessSettings = { startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                        openAccessibilitySettings = { startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                        openDisableBatteryOptSettings = { requestDisableBatteryOptimization() },
                        openEmergencyDialer = { openEmergencyDialer() }
                    )
                }
            }
        }
    }

    private fun requestDisableBatteryOptimization() {
        try {
            val intent = Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = android.net.Uri.parse("package:$packageName")
            }
            startActivity(intent)
        } catch (e: Exception) {
            // Fallback to battery saver settings
            val intent = Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            startActivity(intent)
        }
    }

    private fun openEmergencyDialer() {
        val intent = Intent(Intent.ACTION_DIAL)
        startActivity(intent)
    }
}

@Composable
fun FamilyGuardAppNavHost(
    prefsManager: PreferencesManager,
    authRepo: FirebaseAuthRepository,
    firestoreRepo: FirestoreRepository,
    deviceOwnerManager: DeviceOwnerManager,
    usageStatsRepo: UsageStatsRepository,
    appInventoryRepo: AppInventoryRepository,
    openUsageAccessSettings: () -> Unit,
    openNotificationAccessSettings: () -> Unit,
    openAccessibilitySettings: () -> Unit,
    openDisableBatteryOptSettings: () -> Unit,
    openEmergencyDialer: () -> Unit
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val activity = context as? ComponentActivity
    val launchIntent = activity?.intent

    val isLaunchedFromCalculator = remember(launchIntent) {
        val component = launchIntent?.component?.className ?: ""
        component.contains("CalculatorAlias")
    }

    val isUnlockedViaSecretCode = remember(launchIntent) {
        launchIntent?.getBooleanExtra("SECRET_CODE_UNLOCKED", false) == true
    }

    val savedRole by prefsManager.roleFlow.collectAsState(initial = "")
    val savedDeviceId by prefsManager.deviceIdFlow.collectAsState(initial = "")
    val savedFamilyId by prefsManager.familyIdFlow.collectAsState(initial = "")
    val firebaseUser by authRepo.authStateFlow.collectAsState(initial = authRepo.currentUser)

    var familyId by remember { mutableStateOf("") }
    var selectedChildDevice by remember { mutableStateOf<ChildDevice?>(null) }
    var currentPolicy by remember { mutableStateOf<DevicePolicy?>(null) }
    var activeInvitation by remember { mutableStateOf<EnrollmentInvitation?>(null) }
    var authError by remember { mutableStateOf<String?>(null) }
    var isAuthLoading by remember { mutableStateOf(false) }
    var isInitialNavigationDone by remember { mutableStateOf(false) }

    val startDestination = remember(savedRole, firebaseUser, savedDeviceId, savedFamilyId, isLaunchedFromCalculator, isUnlockedViaSecretCode) {
        when {
            isLaunchedFromCalculator && !isUnlockedViaSecretCode -> "calculator"
            savedRole == "PARENT" && firebaseUser != null -> "parent_dashboard"
            savedRole == "PARENT" -> "parent_auth"
            savedRole == "CHILD" && savedDeviceId.isNotBlank() && savedFamilyId.isNotBlank() -> "child_status"
            savedRole == "CHILD" -> "child_welcome"
            else -> "role_selection"
        }
    }

    LaunchedEffect(savedRole, savedDeviceId, savedFamilyId, firebaseUser, isLaunchedFromCalculator, isUnlockedViaSecretCode) {
        if (!isInitialNavigationDone) {
            when {
                isLaunchedFromCalculator && !isUnlockedViaSecretCode -> {
                    isInitialNavigationDone = true
                    navController.navigate("calculator") {
                        popUpTo(0) { inclusive = true }
                    }
                }
                savedRole == "PARENT" && firebaseUser != null -> {
                    isInitialNavigationDone = true
                    navController.navigate("parent_dashboard") {
                        popUpTo(0) { inclusive = true }
                    }
                }
                savedRole == "PARENT" -> {
                    isInitialNavigationDone = true
                    navController.navigate("parent_auth") {
                        popUpTo(0) { inclusive = true }
                    }
                }
                savedRole == "CHILD" && savedDeviceId.isNotBlank() && savedFamilyId.isNotBlank() -> {
                    isInitialNavigationDone = true
                    navController.navigate("child_status") {
                        popUpTo(0) { inclusive = true }
                    }
                }
                savedRole == "CHILD" -> {
                    isInitialNavigationDone = true
                    navController.navigate("child_welcome") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
        }
    }

    val currentFamily by firestoreRepo.getFamilyFlow(familyId).collectAsState(initial = null)

    LaunchedEffect(firebaseUser) {
        if (firebaseUser != null) {
            val fId = firestoreRepo.getParentFamilyId(firebaseUser!!.uid)
            if (fId != null) {
                familyId = fId
                prefsManager.setFamilyId(fId)
            }
        }
    }

    LaunchedEffect(currentFamily, savedRole, firebaseUser) {
        val status = (currentFamily?.accountStatus ?: "APPROVED").uppercase()
        if (savedRole == "PARENT" && firebaseUser != null) {
            when {
                status.contains("PENDING") -> {
                    navController.navigate("account_pending") {
                        popUpTo(0) { inclusive = true }
                    }
                }
                status.contains("SUSPEND") -> {
                    navController.navigate("account_suspended") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
        }
    }

    NavHost(navController = navController, startDestination = startDestination) {
        // --- ACCOUNT APPROVAL STATUS SCREENS ---
        composable("account_pending") {
            com.example.x_parentalcontrol.parent.ui.AccountPendingScreen(
                parentEmail = authRepo.currentUser?.email ?: "",
                familyId = familyId,
                onLogout = {
                    scope.launch {
                        authRepo.logout()
                        prefsManager.clear()
                        navController.navigate("role_selection") {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable("account_suspended") {
            com.example.x_parentalcontrol.parent.ui.AccountSuspendedScreen(
                parentEmail = authRepo.currentUser?.email ?: "",
                onLogout = {
                    scope.launch {
                        authRepo.logout()
                        prefsManager.clear()
                        navController.navigate("role_selection") {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }

        // --- ROLE SELECTION ---
        composable("role_selection") {
            RoleSelectionScreen(
                isFirebaseConfigured = authRepo.isConfigured,
                onSelectParent = {
                    scope.launch {
                        prefsManager.setRole("PARENT")
                        navController.navigate(if (authRepo.currentUser != null) "parent_dashboard" else "parent_auth") {
                            popUpTo("role_selection") { inclusive = true }
                        }
                    }
                },
                onSelectChild = {
                    scope.launch {
                        prefsManager.setRole("CHILD")
                        navController.navigate("child_welcome") {
                            popUpTo("role_selection") { inclusive = true }
                        }
                    }
                }
            )
        }

        // --- PARENT FLOW ---
        composable("parent_auth") {
            ParentAuthScreen(
                isLoading = isAuthLoading,
                errorMessage = authError,
                onLogin = { email, password ->
                    scope.launch {
                        isAuthLoading = true
                        authError = null
                        val result = authRepo.loginParent(email, password)
                        isAuthLoading = false
                        result.onSuccess { user ->
                            val fId = firestoreRepo.getParentFamilyId(user.uid)
                            if (fId != null) {
                                familyId = fId
                                prefsManager.setFamilyId(fId)
                                navController.navigate("parent_dashboard") {
                                    popUpTo("parent_auth") { inclusive = true }
                                }
                            }
                        }.onFailure {
                            authError = it.localizedMessage ?: "Login failed"
                        }
                    }
                },
                onRegister = { email, password, fName ->
                    scope.launch {
                        isAuthLoading = true
                        authError = null
                        val result = authRepo.registerParent(email, password)
                        result.onSuccess { user ->
                            val familyResult = firestoreRepo.createFamily(user.uid, fName, email)
                            isAuthLoading = false
                            familyResult.onSuccess { family ->
                                familyId = family.familyId
                                prefsManager.setFamilyId(family.familyId)
                                navController.navigate("parent_dashboard") {
                                    popUpTo("parent_auth") { inclusive = true }
                                }
                            }.onFailure {
                                authError = it.localizedMessage ?: "Failed creating family"
                            }
                        }.onFailure {
                            isAuthLoading = false
                            authError = it.localizedMessage ?: "Registration failed"
                        }
                    }
                },
                onForgotPassword = { email ->
                    scope.launch {
                        authRepo.sendPasswordResetEmail(email)
                        authError = "Password reset email sent to $email"
                    }
                }
            )
        }

        composable("parent_dashboard") {
            val devices by firestoreRepo.getFamilyDevicesFlow(familyId).collectAsState(initial = emptyList())
            val pendingRequests by firestoreRepo.getPendingPairingRequestsForFamily(familyId).collectAsState(initial = emptyList())
            val lastSelectedDeviceId by prefsManager.lastSelectedChildDeviceIdFlow.collectAsState(initial = "")

            val activeDevice = remember(devices, selectedChildDevice, lastSelectedDeviceId) {
                selectedChildDevice
                    ?: devices.find { it.deviceId == lastSelectedDeviceId }
                    ?: devices.firstOrNull()
            }
            val activeDeviceId = activeDevice?.deviceId ?: ""

            val policyDoc by firestoreRepo.getDevicePolicyFlow(familyId, activeDeviceId).collectAsState(initial = null)
            val todayStr = remember { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date()) }
            val usageReport by firestoreRepo.getUsageReportFlow(familyId, activeDeviceId, todayStr).collectAsState(initial = null)
            val recentMessages by firestoreRepo.getNotificationLogsFlow(familyId, activeDeviceId).collectAsState(initial = emptyList())
            val callLogs by firestoreRepo.getCallLogsFlow(familyId, activeDeviceId).collectAsState(initial = emptyList())
            val photoLogs by firestoreRepo.getPhotoLogsFlow(familyId, activeDeviceId).collectAsState(initial = emptyList())
            val contactsList by firestoreRepo.getContactsFlow(familyId, activeDeviceId).collectAsState(initial = emptyList())
            val websiteLogs by firestoreRepo.getWebsiteLogsFlow(familyId, activeDeviceId).collectAsState(initial = emptyList())
            val commands by firestoreRepo.getRemoteCommandsFlow(familyId, activeDeviceId).collectAsState(initial = emptyList())

            val lastCheckedSms by prefsManager.lastCheckedSmsTimeFlow.collectAsState(initial = 0L)
            val lastCheckedSocial by prefsManager.lastCheckedSocialTimeFlow.collectAsState(initial = 0L)
            val lastCheckedCall by prefsManager.lastCheckedCallTimeFlow.collectAsState(initial = 0L)
            val lastCheckedPhoto by prefsManager.lastCheckedPhotoTimeFlow.collectAsState(initial = 0L)
            val lastCheckedWeb by prefsManager.lastCheckedWebTimeFlow.collectAsState(initial = 0L)
            val lastCheckedContact by prefsManager.lastCheckedContactTimeFlow.collectAsState(initial = 0L)
            val lastCheckedAppTimes by prefsManager.lastCheckedAppTimesFlow.collectAsState(initial = emptyMap())

            ParentDashboardScreen(
                devices = devices,
                selectedDevice = activeDevice,
                currentPolicy = policyDoc,
                usageReport = usageReport,
                recentMessages = recentMessages,
                callLogs = callLogs,
                photos = photoLogs,
                contacts = contactsList,
                websiteLogs = websiteLogs,
                commands = commands,
                pendingPairingRequests = pendingRequests,
                lastCheckedSmsTime = lastCheckedSms,
                lastCheckedSocialTime = lastCheckedSocial,
                lastCheckedCallTime = lastCheckedCall,
                lastCheckedPhotoTime = lastCheckedPhoto,
                lastCheckedWebTime = lastCheckedWeb,
                lastCheckedContactTime = lastCheckedContact,
                lastCheckedAppTimes = lastCheckedAppTimes,
                onSelectDevice = { device ->
                    selectedChildDevice = device
                    scope.launch {
                        prefsManager.setLastSelectedChildDeviceId(device.deviceId)
                    }
                },
                onOpenAppBlocking = {
                    if (activeDevice != null) {
                        selectedChildDevice = activeDevice
                        navController.navigate("app_blocking")
                    } else {
                        navController.navigate("add_device_qr")
                    }
                },
                onOpenScreenTimeLimits = {
                    if (activeDevice != null) {
                        selectedChildDevice = activeDevice
                        navController.navigate("screen_time_limits")
                    } else {
                        navController.navigate("add_device_qr")
                    }
                },
                onOpenBedtimeSchedules = {
                    if (activeDevice != null) {
                        selectedChildDevice = activeDevice
                        navController.navigate("bedtime_schedules")
                    } else {
                        navController.navigate("add_device_qr")
                    }
                },
                onMarkSmsRead = {
                    scope.launch { prefsManager.setLastCheckedSmsTime(System.currentTimeMillis()) }
                },
                onMarkSocialRead = {
                    scope.launch { prefsManager.setLastCheckedSocialTime(System.currentTimeMillis()) }
                },
                onMarkCallRead = {
                    scope.launch { prefsManager.setLastCheckedCallTime(System.currentTimeMillis()) }
                },
                onMarkPhotoRead = {
                    scope.launch { prefsManager.setLastCheckedPhotoTime(System.currentTimeMillis()) }
                },
                onMarkWebRead = {
                    scope.launch { prefsManager.setLastCheckedWebTime(System.currentTimeMillis()) }
                },
                onMarkContactRead = {
                    scope.launch { prefsManager.setLastCheckedContactTime(System.currentTimeMillis()) }
                },
                onOpenSmsLogs = {
                    if (activeDevice != null) {
                        selectedChildDevice = activeDevice
                        scope.launch { prefsManager.setLastCheckedSmsTime(System.currentTimeMillis()) }
                    } else {
                        navController.navigate("add_device_qr")
                    }
                },
                onOpenSocialLogs = { category ->
                    if (activeDevice != null) {
                        selectedChildDevice = activeDevice
                        scope.launch { prefsManager.setLastCheckedSocialTime(System.currentTimeMillis()) }
                    } else {
                        navController.navigate("add_device_qr")
                    }
                },
                onOpenCallLogs = {
                    if (activeDevice != null) {
                        selectedChildDevice = activeDevice
                        scope.launch { prefsManager.setLastCheckedCallTime(System.currentTimeMillis()) }
                    } else {
                        navController.navigate("add_device_qr")
                    }
                },
                onOpenPhotoGallery = {
                    if (activeDevice != null) {
                        selectedChildDevice = activeDevice
                        scope.launch { prefsManager.setLastCheckedPhotoTime(System.currentTimeMillis()) }
                    } else {
                        navController.navigate("add_device_qr")
                    }
                },
                onOpenContacts = {
                    if (activeDevice != null) {
                        selectedChildDevice = activeDevice
                        scope.launch { prefsManager.setLastCheckedContactTime(System.currentTimeMillis()) }
                    } else {
                        navController.navigate("add_device_qr")
                    }
                },
                onOpenWebsiteLogs = {
                    if (activeDevice != null) {
                        selectedChildDevice = activeDevice
                        scope.launch { prefsManager.setLastCheckedWebTime(System.currentTimeMillis()) }
                    } else {
                        navController.navigate("add_device_qr")
                    }
                },
                onOpenRemoteControl = {
                    if (activeDevice != null) {
                        selectedChildDevice = activeDevice
                    } else {
                        navController.navigate("add_device_qr")
                    }
                },
                onSendCommand = { cmd ->
                    scope.launch {
                        firestoreRepo.sendRemoteCommand(familyId, cmd)
                    }
                },
                onCheckApp = { appName ->
                    scope.launch {
                        prefsManager.setLastCheckedAppTime(appName, System.currentTimeMillis())
                    }
                },
                onOpenSettings = {
                    navController.navigate("parent_settings")
                },
                onRefresh = {
                    // Refreshes dashboard state
                }
            )
        }

        composable("call_logs") {
            selectedChildDevice?.let { device ->
                val callLogs by firestoreRepo.getCallLogsFlow(familyId, device.deviceId).collectAsState(initial = emptyList())

                com.example.x_parentalcontrol.parent.ui.CallLogsScreen(
                    callLogs = callLogs,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable("photo_gallery") {
            selectedChildDevice?.let { device ->
                val photos by firestoreRepo.getPhotoLogsFlow(familyId, device.deviceId).collectAsState(initial = emptyList())

                com.example.x_parentalcontrol.parent.ui.PhotoGalleryScreen(
                    photos = photos,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable("contacts_list") {
            selectedChildDevice?.let { device ->
                val contacts by firestoreRepo.getContactsFlow(familyId, device.deviceId).collectAsState(initial = emptyList())

                com.example.x_parentalcontrol.parent.ui.ContactsListScreen(
                    contacts = contacts,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable("website_logs") {
            selectedChildDevice?.let { device ->
                val websiteLogs by firestoreRepo.getWebsiteLogsFlow(familyId, device.deviceId).collectAsState(initial = emptyList())

                com.example.x_parentalcontrol.parent.ui.WebsiteLogsScreen(
                    websiteLogs = websiteLogs,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable("remote_control") {
            selectedChildDevice?.let { device ->
                val commands by firestoreRepo.getRemoteCommandsFlow(familyId, device.deviceId).collectAsState(initial = emptyList())

                com.example.x_parentalcontrol.parent.ui.RemoteControlScreen(
                    device = device,
                    commandHistory = commands,
                    onSendCommand = { cmd ->
                        scope.launch {
                            firestoreRepo.sendRemoteCommand(familyId, cmd)
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable("add_device_qr") {
            val pendingRequests by firestoreRepo.getPendingPairingRequestsForFamily(familyId).collectAsState(initial = emptyList())

            LaunchedEffect(Unit) {
                if (activeInvitation == null) {
                    val fId = familyId.ifBlank { "DEMO_FAMILY" }
                    val pId = authRepo.currentUser?.uid ?: "LOCAL_PARENT"
                    val invResult = firestoreRepo.createEnrollmentInvitation(fId, pId)
                    invResult.onSuccess { activeInvitation = it }
                        .onFailure {
                            activeInvitation = EnrollmentInvitation(
                                invitationId = java.util.UUID.randomUUID().toString().take(8).uppercase(),
                                familyId = fId,
                                createdByParentId = pId,
                                expiresAt = System.currentTimeMillis() + (15 * 60 * 1000)
                            )
                        }
                }
            }

            AddDeviceQrScreen(
                invitation = activeInvitation,
                pendingRequests = pendingRequests,
                isLoading = activeInvitation == null,
                onGenerateNewInvitation = {
                    scope.launch {
                        val fId = familyId.ifBlank { "DEMO_FAMILY" }
                        val pId = authRepo.currentUser?.uid ?: "LOCAL_PARENT"
                        val invResult = firestoreRepo.createEnrollmentInvitation(fId, pId)
                        invResult.onSuccess { activeInvitation = it }
                    }
                },
                onApproveRequest = { req ->
                    scope.launch {
                        firestoreRepo.approvePairingRequest(req)
                        navController.navigate("parent_dashboard") {
                            popUpTo("parent_dashboard") { inclusive = true }
                        }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable("device_detail") {
            selectedChildDevice?.let { device ->
                val policyDoc by firestoreRepo.getDevicePolicyFlow(familyId, device.deviceId).collectAsState(initial = null)
                currentPolicy = policyDoc

                DeviceDetailScreen(
                    device = device,
                    policy = policyDoc,
                    onOpenAppBlocking = { navController.navigate("app_blocking") },
                    onOpenScreenTimeLimits = { navController.navigate("screen_time_limits") },
                    onOpenBedtimeSchedules = { navController.navigate("bedtime_schedules") },
                    onOpenNotificationLogs = { navController.navigate("notification_logs/ALL") },
                    onUnlinkDevice = {
                        scope.launch {
                            firestoreRepo.unlinkDevice(familyId, device.deviceId)
                            navController.popBackStack()
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable("notification_logs/{category}") { backStackEntry ->
            val category = backStackEntry.arguments?.getString("category") ?: "ALL"
            selectedChildDevice?.let { device ->
                val notificationLogs by firestoreRepo.getNotificationLogsFlow(familyId, device.deviceId).collectAsState(initial = emptyList())
                val lastCheckedAppTimes by prefsManager.lastCheckedAppTimesFlow.collectAsState(initial = emptyMap())

                NotificationLogsScreen(
                    notificationLogs = notificationLogs,
                    initialCategory = category,
                    lastCheckedAppTimes = lastCheckedAppTimes,
                    onCheckApp = { appName ->
                        scope.launch {
                            prefsManager.setLastCheckedAppTime(appName, System.currentTimeMillis())
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable("app_blocking") {
            selectedChildDevice?.let { device ->
                val appInventory by firestoreRepo.getAppInventoryFlow(familyId, device.deviceId).collectAsState(initial = emptyList())
                val policyDoc by firestoreRepo.getDevicePolicyFlow(familyId, device.deviceId).collectAsState(initial = currentPolicy)

                AppBlockingScreen(
                    appInventory = appInventory,
                    currentlyBlockedPackages = policyDoc?.blockedPackages ?: currentPolicy?.blockedPackages ?: emptyList(),
                    onSaveBlockedPackages = { newBlocked ->
                        scope.launch {
                            val updatedPolicy = (policyDoc ?: currentPolicy ?: DevicePolicy(deviceId = device.deviceId))
                                .copy(blockedPackages = newBlocked, version = (policyDoc?.version ?: 0L) + 1)
                            firestoreRepo.saveDevicePolicy(updatedPolicy)
                            navController.popBackStack()
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable("screen_time_limits") {
            selectedChildDevice?.let { device ->
                val appInventory by firestoreRepo.getAppInventoryFlow(familyId, device.deviceId).collectAsState(initial = emptyList())

                ScreenTimeLimitsScreen(
                    currentPolicy = currentPolicy,
                    appInventory = appInventory,
                    onSaveLimits = { dailyLimit, perAppLimits ->
                        scope.launch {
                            val updatedPolicy = (currentPolicy ?: DevicePolicy(deviceId = device.deviceId))
                                .copy(dailyLimitMinutes = dailyLimit, perAppLimitsMinutes = perAppLimits, version = (currentPolicy?.version ?: 0L) + 1)
                            firestoreRepo.saveDevicePolicy(updatedPolicy)
                            navController.popBackStack()
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable("bedtime_schedules") {
            selectedChildDevice?.let { device ->
                BedtimeSchoolScheduleScreen(
                    currentPolicy = currentPolicy,
                    onSaveSchedules = { bSchedule, sSchedule ->
                        scope.launch {
                            val updatedPolicy = (currentPolicy ?: DevicePolicy(deviceId = device.deviceId))
                                .copy(bedtimeSchedule = bSchedule, schoolTimeSchedule = sSchedule, version = (currentPolicy?.version ?: 0L) + 1)
                            firestoreRepo.saveDevicePolicy(updatedPolicy)
                            navController.popBackStack()
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable("parent_settings") {
            val devices by firestoreRepo.getFamilyDevicesFlow(familyId).collectAsState(initial = emptyList())

            ParentSettingsScreen(
                parentEmail = authRepo.currentUser?.email ?: "",
                familyId = familyId,
                devices = devices,
                selectedDevice = selectedChildDevice,
                onSelectDevice = { device ->
                    selectedChildDevice = device
                    scope.launch {
                        prefsManager.setLastSelectedChildDeviceId(device.deviceId)
                    }
                },
                onAddDeviceClick = { navController.navigate("add_device_qr") },
                onRemoveDevice = { deviceId ->
                    scope.launch {
                        firestoreRepo.unlinkDevice(familyId, deviceId)
                        if (selectedChildDevice?.deviceId == deviceId) {
                            selectedChildDevice = null
                        }
                    }
                },
                onLogout = {
                    scope.launch {
                        authRepo.logout()
                        prefsManager.clear()
                        familyId = ""
                        selectedChildDevice = null
                        currentPolicy = null
                        navController.navigate("role_selection") {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        // --- CHILD FLOW ---
        composable("calculator") {
            com.example.x_parentalcontrol.child.ui.CalculatorScreen(
                onUnlockSecretPin = {
                    navController.navigate("child_status") {
                        popUpTo("calculator") { inclusive = true }
                    }
                }
            )
        }

        composable("child_welcome") {
            ChildWelcomeScreen(
                onContinueToProvisioning = {
                    navController.navigate("child_provisioning")
                }
            )
        }

        composable("child_provisioning") {
            val appContext = LocalContext.current
            val hasSmsAccess = androidx.core.content.ContextCompat.checkSelfPermission(
                appContext,
                android.Manifest.permission.RECEIVE_SMS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED &&
            androidx.core.content.ContextCompat.checkSelfPermission(
                appContext,
                android.Manifest.permission.SEND_SMS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED

            val smsPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions(),
                onResult = { }
            )

            ChildProvisioningScreen(
                isDeviceOwner = deviceOwnerManager.isDeviceOwner(),
                hasUsageAccess = usageStatsRepo.hasUsageAccess(),
                hasNotificationAccess = FamilyGuardNotificationService.isNotificationListenerEnabled(appContext),
                hasAccessibilityAccess = FamilyGuardAccessibilityService.isAccessibilityServiceEnabled(appContext),
                hasSmsAccess = hasSmsAccess,
                onRequestUsageAccess = openUsageAccessSettings,
                onRequestNotificationAccess = openNotificationAccessSettings,
                onRequestAccessibilityAccess = openAccessibilitySettings,
                onRequestSmsAccess = {
                    smsPermissionLauncher.launch(
                        arrayOf(
                            android.Manifest.permission.RECEIVE_SMS,
                            android.Manifest.permission.READ_SMS,
                            android.Manifest.permission.SEND_SMS
                        )
                    )
                },
                onContinueToPairing = {
                    navController.navigate("child_pairing")
                }
            )
        }

        composable("child_pairing") {
            var pairingLoading by remember { mutableStateOf(false) }
            var pairingError by remember { mutableStateOf<String?>(null) }
            var pairingStatusText by remember { mutableStateOf<String?>(null) }

            ChildPairingScreen(
                isLoading = pairingLoading,
                errorMessage = pairingError,
                pairingStatusText = pairingStatusText,
                onSendPairingRequest = { code, dName, dModel ->
                    scope.launch {
                        pairingLoading = true
                        pairingError = null
                        val childDeviceId = prefsManager.deviceIdFlow.first().ifBlank {
                            java.util.UUID.randomUUID().toString()
                        }
                        val childDevice = ChildDevice(
                            deviceId = childDeviceId,
                            deviceName = dName,
                            model = dModel,
                            isDeviceOwner = deviceOwnerManager.isDeviceOwner()
                        )
                        val result = firestoreRepo.submitPairingRequest(code, childDevice)
                        pairingLoading = false
                        result.onSuccess { req ->
                            pairingStatusText = "Pairing request sent! Waiting for parent approval..."
                            scope.launch {
                                firestoreRepo.getPairingRequestFlow(req.requestId).collect { updatedReq ->
                                    if (updatedReq?.status == "APPROVED") {
                                        prefsManager.setChildDeviceInfo(childDeviceId, dName, updatedReq.familyId)
                                        val inventory = appInventoryRepo.getInstalledAppInventory()
                                        firestoreRepo.uploadAppInventory(updatedReq.familyId, childDeviceId, inventory)

                                        navController.navigate("child_status") {
                                            popUpTo("child_welcome") { inclusive = true }
                                        }
                                    }
                                }
                            }
                        }.onFailure {
                            pairingError = it.localizedMessage ?: "Invalid or expired invitation code"
                        }
                    }
                }
            )
        }

        composable("child_status") {
            val context = LocalContext.current
            var refreshTrigger by remember { mutableStateOf(0) }

            val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
            androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
                val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                    if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                        refreshTrigger++
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            val isIgnoringBatteryOpt = remember(refreshTrigger) { pm.isIgnoringBatteryOptimizations(context.packageName) }

            val hasSmsAccess = remember(refreshTrigger) {
                androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.RECEIVE_SMS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED &&
                androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.SEND_SMS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            }

            val hasCallAccess = remember(refreshTrigger) {
                androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.READ_CALL_LOG
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            }

            val smsPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions(),
                onResult = { refreshTrigger++ }
            )

            val callPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions(),
                onResult = { refreshTrigger++ }
            )

            var childDeviceId by remember { mutableStateOf("") }
            var childFamilyId by remember { mutableStateOf("") }
            var childDeviceName by remember { mutableStateOf("") }

            LaunchedEffect(Unit) {
                childDeviceId = prefsManager.deviceIdFlow.first()
                childFamilyId = prefsManager.familyIdFlow.first()
                childDeviceName = prefsManager.deviceNameFlow.first()
            }

            val currentChildPolicy by firestoreRepo.getDevicePolicyFlow(childFamilyId, childDeviceId).collectAsState(initial = null)
            val todayStr = remember { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date()) }
            val usageReport by firestoreRepo.getUsageReportFlow(childFamilyId, childDeviceId, todayStr).collectAsState(initial = null)

            val photoRepo = remember { com.example.x_parentalcontrol.core.device.PhotoRepository(context) }
            val hasPhotoAccess = remember(refreshTrigger) { photoRepo.hasPhotoPermission() }

            val contactRepo = remember { com.example.x_parentalcontrol.core.device.ContactRepository(context) }
            val hasContactAccess = remember(refreshTrigger) { contactRepo.hasContactPermission() }

            val audioRecorder = remember { com.example.x_parentalcontrol.core.device.RemoteAudioRecorder(context) }
            val hasMicAccess = remember(refreshTrigger) { audioRecorder.hasRecordPermission() }

            val hasNotificationAccess = remember(refreshTrigger) { FamilyGuardNotificationService.isNotificationListenerEnabled(context) }
            val hasAccessibilityAccess = remember(refreshTrigger) { FamilyGuardAccessibilityService.isAccessibilityServiceEnabled(context) }

            val photoPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions(),
                onResult = { refreshTrigger++ }
            )

            val contactPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
                onResult = { refreshTrigger++ }
            )

            val micPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
                onResult = { refreshTrigger++ }
            )

            LaunchedEffect(hasPhotoAccess, childFamilyId, childDeviceId) {
                if (hasPhotoAccess && childFamilyId.isNotBlank() && childDeviceId.isNotBlank()) {
                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        try {
                            val photos = photoRepo.fetchLatestPhotos(10)
                            for (p in photos) {
                                val fullPhoto = p.copy(deviceId = childDeviceId)
                                firestoreRepo.uploadPhotoLog(childFamilyId, fullPhoto)
                            }
                        } catch (e: Exception) {
                            // Media sync fallback
                        }
                    }
                }
            }

            LaunchedEffect(hasContactAccess, childFamilyId, childDeviceId) {
                if (hasContactAccess && childFamilyId.isNotBlank() && childDeviceId.isNotBlank()) {
                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        try {
                            val contacts = contactRepo.fetchDeviceContacts(200)
                            if (contacts.isNotEmpty()) {
                                firestoreRepo.uploadContacts(childFamilyId, childDeviceId, contacts)
                            }
                        } catch (e: Exception) {
                            // Contact sync fallback
                        }
                    }
                }
            }

            ChildStatusScreen(
                deviceName = childDeviceName.ifBlank { "Child Device" },
                isDeviceOwner = deviceOwnerManager.isDeviceOwner(),
                hasUsageAccess = usageStatsRepo.hasUsageAccess(),
                hasNotificationAccess = hasNotificationAccess,
                hasAccessibilityAccess = hasAccessibilityAccess,
                hasSmsAccess = hasSmsAccess,
                hasCallAccess = hasCallAccess,
                hasPhotoAccess = hasPhotoAccess,
                hasContactAccess = hasContactAccess,
                hasMicAccess = hasMicAccess,
                isIgnoringBatteryOpt = isIgnoringBatteryOpt,
                currentPolicy = currentChildPolicy,
                usageReport = usageReport,
                onRequestUsageAccess = openUsageAccessSettings,
                onRequestNotificationAccess = openNotificationAccessSettings,
                onRequestAccessibilityAccess = openAccessibilitySettings,
                onRequestSmsAccess = {
                    smsPermissionLauncher.launch(
                        arrayOf(
                            android.Manifest.permission.RECEIVE_SMS,
                            android.Manifest.permission.READ_SMS,
                            android.Manifest.permission.SEND_SMS
                        )
                    )
                },
                onRequestCallAccess = {
                    callPermissionLauncher.launch(
                        arrayOf(
                            android.Manifest.permission.READ_CALL_LOG,
                            android.Manifest.permission.READ_PHONE_STATE
                        )
                    )
                },
                onRequestPhotoAccess = {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                        photoPermissionLauncher.launch(arrayOf(android.Manifest.permission.READ_MEDIA_IMAGES))
                    } else {
                        photoPermissionLauncher.launch(arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE))
                    }
                },
                onRequestContactAccess = {
                    contactPermissionLauncher.launch(android.Manifest.permission.READ_CONTACTS)
                },
                onRequestMicAccess = {
                    micPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                },
                onRequestDisableBatteryOpt = openDisableBatteryOptSettings,
                onToggleCamouflage = { hide ->
                    val executor = com.example.x_parentalcontrol.core.device.RemoteCommandExecutor(context)
                    executor.toggleAppIcon(hide)
                },
                onEmergencyCall = openEmergencyDialer
            )
        }
    }
}
