package com.example.x_parentalcontrol

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.os.PowerManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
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
import com.example.x_parentalcontrol.core.firebase.DashboardSummaryCounts
import com.example.x_parentalcontrol.core.firebase.FirebaseAuthRepository
import com.example.x_parentalcontrol.core.firebase.FirestoreRepository
import com.example.x_parentalcontrol.core.model.AppReleaseConfig
import com.example.x_parentalcontrol.core.model.CallLogItem
import com.example.x_parentalcontrol.core.model.ChildDevice
import com.example.x_parentalcontrol.core.model.ContactItem
import com.example.x_parentalcontrol.core.model.DevicePolicy
import com.example.x_parentalcontrol.core.model.EnrollmentInvitation
import com.example.x_parentalcontrol.core.model.PhotoLogItem
import com.example.x_parentalcontrol.core.model.RemoteCommand
import com.example.x_parentalcontrol.core.model.WebsiteLogItem
import com.example.x_parentalcontrol.core.subscription.SubscriptionConfig
import com.example.x_parentalcontrol.core.update.AppUpdateManager
import com.example.x_parentalcontrol.core.update.AppUpdateUrlHelper
import com.example.x_parentalcontrol.core.update.InstallLaunchResult
import com.example.x_parentalcontrol.core.update.UpdateUiState
import com.example.x_parentalcontrol.parent.ui.AddDeviceQrScreen
import com.example.x_parentalcontrol.parent.ui.AppBlockingScreen
import com.example.x_parentalcontrol.parent.ui.BedtimeSchoolScheduleScreen
import com.example.x_parentalcontrol.parent.ui.DeviceDetailScreen
import com.example.x_parentalcontrol.parent.ui.NotificationLogsScreen
import com.example.x_parentalcontrol.parent.ui.ParentAuthScreen
import com.example.x_parentalcontrol.parent.ui.ParentDashboardScreen
import com.example.x_parentalcontrol.parent.ui.ParentSettingsScreen
import com.example.x_parentalcontrol.parent.ui.SubscriptionScreen
import com.example.x_parentalcontrol.ui.RoleSelectionScreen
import com.example.x_parentalcontrol.ui.components.AppUpdateDialog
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

    private val currentIntentState = mutableStateOf<Intent?>(null)

    override fun attachBaseContext(newBase: Context) {
        val fastSaved = com.example.x_parentalcontrol.core.i18n.AppLanguageManager.getSavedLanguageCode(newBase)
        val langCode = fastSaved.ifBlank {
            val prefs = PreferencesManager(newBase)
            kotlinx.coroutines.runBlocking { prefs.appLanguageFlow.first() }
        }
        val wrappedContext = com.example.x_parentalcontrol.core.language.LocaleHelper.wrap(newBase, langCode)
        super.attachBaseContext(wrappedContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        window.isNavigationBarContrastEnforced = false
        currentIntentState.value = intent

        prefsManager = PreferencesManager(applicationContext)
        authRepo = FirebaseAuthRepository()
        firestoreRepo = FirestoreRepository()
        deviceOwnerManager = DeviceOwnerManager(applicationContext)
        usageStatsRepo = UsageStatsRepository(applicationContext)
        appInventoryRepo = AppInventoryRepository(applicationContext)

        val activeLangCode = com.example.x_parentalcontrol.core.i18n.AppLanguageManager.getActiveLanguageCode(this)
        val appLayoutDirection = if (com.example.x_parentalcontrol.core.i18n.AppLanguageManager.isRtl(activeLangCode)) {
            LayoutDirection.Rtl
        } else {
            LayoutDirection.Ltr
        }

        val initialThemeMode = kotlinx.coroutines.runBlocking { prefsManager.themeModeFlow.first() }

        setContent {
            val appThemeMode by prefsManager.themeModeFlow.collectAsState(initial = initialThemeMode)
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (appThemeMode.uppercase()) {
                "LIGHT" -> false
                "DARK" -> true
                else -> systemDark
            }

            androidx.compose.runtime.SideEffect {
                val barStyle = if (isDarkTheme) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            CompositionLocalProvider(LocalLayoutDirection provides appLayoutDirection) {
                XParentalControlTheme(darkTheme = isDarkTheme, edgeToEdge = true) {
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
                            launchIntent = currentIntentState.value,
                            openUsageAccessSettings = { startActivity(Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                            openNotificationAccessSettings = { startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                            openAccessibilitySettings = { startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                            openOverlaySettings = { openOverlaySettings() },
                            openDisableBatteryOptSettings = { requestDisableBatteryOptimization() },
                            openAppNotificationSettings = { openAppNotificationSettings() },
                            openEmergencyDialer = { openEmergencyDialer() }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        currentIntentState.value = intent
    }

    private fun openOverlaySettings() {
        try {
            val intent = Intent(
                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                android.net.Uri.parse("package:$packageName")
            )
            startActivity(intent)
        } catch (e: Exception) {
            try {
                startActivity(Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
            } catch (_: Exception) {
            }
        }
    }

    private fun openAppNotificationSettings() {
        try {
            val intent = Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, packageName)
            }
            startActivity(intent)
        } catch (e: Exception) {
            val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.parse("package:$packageName")
            }
            startActivity(intent)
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
    launchIntent: Intent?,
    openUsageAccessSettings: () -> Unit,
    openNotificationAccessSettings: () -> Unit,
    openAccessibilitySettings: () -> Unit,
    openOverlaySettings: () -> Unit,
    openDisableBatteryOptSettings: () -> Unit,
    openAppNotificationSettings: () -> Unit,
    openEmergencyDialer: () -> Unit
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val isLaunchedFromCalculator = remember(launchIntent) {
        val component = launchIntent?.component?.className ?: ""
        component.contains("CalculatorAlias") || component.contains("SettingsAlias")
    }

    val isUnlockedViaSecretCode = remember(launchIntent) {
        launchIntent?.getBooleanExtra("SECRET_CODE_UNLOCKED", false) == true
    }

    val savedRole by prefsManager.roleFlow.collectAsState(initial = "")
    val savedDeviceId by prefsManager.deviceIdFlow.collectAsState(initial = "")
    val savedFamilyId by prefsManager.familyIdFlow.collectAsState(initial = "")
    val firebaseUser by authRepo.authStateFlow.collectAsState(initial = authRepo.currentUser)
    val isSignedInParent = firebaseUser != null && firebaseUser?.isAnonymous != true

    var familyId by remember { mutableStateOf("") }
    var selectedChildDevice by remember { mutableStateOf<ChildDevice?>(null) }
    var currentPolicy by remember { mutableStateOf<DevicePolicy?>(null) }
    var activeInvitation by remember { mutableStateOf<EnrollmentInvitation?>(null) }
    var authError by remember { mutableStateOf<String?>(null) }
    var isAuthLoading by remember { mutableStateOf(false) }
    var isInitialNavigationDone by remember { mutableStateOf(false) }

    LaunchedEffect(savedFamilyId) {
        if (familyId.isBlank() && savedFamilyId.isNotBlank()) {
            familyId = savedFamilyId
        }
    }

    val initialLangSync = remember { com.example.x_parentalcontrol.core.i18n.AppLanguageManager.getSavedLanguageCode(context) }
    val appLanguageCode by prefsManager.appLanguageFlow.collectAsState(initial = initialLangSync)
    val appThemeMode by prefsManager.themeModeFlow.collectAsState(initial = "DARK")

    val hasExistingSetup = savedRole.isNotBlank() ||
        isSignedInParent ||
        (savedDeviceId.isNotBlank() && savedFamilyId.isNotBlank())
    val needsFirstLaunchLanguage = appLanguageCode.isBlank() &&
        initialLangSync.isBlank() &&
        !hasExistingSetup

    val startDestination = remember(needsFirstLaunchLanguage, savedRole, isSignedInParent, savedDeviceId, savedFamilyId, isLaunchedFromCalculator, isUnlockedViaSecretCode) {
        when {
            isLaunchedFromCalculator && !isUnlockedViaSecretCode -> "calculator"
            needsFirstLaunchLanguage -> "language_selection"
            savedRole == "PARENT" && isSignedInParent -> "parent_dashboard"
            savedRole == "PARENT" -> "parent_auth"
            savedRole == "CHILD" && savedDeviceId.isNotBlank() && savedFamilyId.isNotBlank() -> "child_status"
            savedRole == "CHILD" -> "child_welcome"
            else -> "role_selection"
        }
    }

    LaunchedEffect(needsFirstLaunchLanguage, savedRole, savedDeviceId, savedFamilyId, isSignedInParent, isLaunchedFromCalculator, isUnlockedViaSecretCode) {
        if (!isInitialNavigationDone) {
            when {
                isLaunchedFromCalculator && !isUnlockedViaSecretCode -> {
                    isInitialNavigationDone = true
                    navController.navigate("calculator") {
                        popUpTo(0) { inclusive = true }
                    }
                }
                needsFirstLaunchLanguage -> {
                    isInitialNavigationDone = true
                    navController.navigate("language_selection") {
                        popUpTo(0) { inclusive = true }
                    }
                }
                savedRole == "PARENT" && isSignedInParent -> {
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

    LaunchedEffect(isUnlockedViaSecretCode, savedRole, isSignedInParent, savedDeviceId, savedFamilyId) {
        if (isUnlockedViaSecretCode && navController.currentDestination?.route == "calculator") {
            val target = when {
                savedRole == "PARENT" && isSignedInParent -> "parent_dashboard"
                savedRole == "PARENT" -> "parent_auth"
                savedRole == "CHILD" && savedDeviceId.isNotBlank() && savedFamilyId.isNotBlank() -> "child_status"
                savedRole == "CHILD" -> "child_welcome"
                else -> "role_selection"
            }
            navController.navigate(target) {
                popUpTo("calculator") { inclusive = true }
            }
        }
    }

    val currentFamily by firestoreRepo.getFamilyFlow(
        if (savedRole == "PARENT" && isSignedInParent) familyId else ""
    ).collectAsState(initial = null)

    val remotePlans by firestoreRepo.getSubscriptionPlansFlow()
        .collectAsState(initial = SubscriptionConfig.DEFAULT_PLANS)

    val effectivePolicy = remember(currentFamily, remotePlans) {
        SubscriptionConfig.resolveEffectivePolicy(currentFamily, remotePlans)
    }

    val pruneIntervalMinutes by prefsManager.pruneIntervalMinutesFlow
        .collectAsState(initial = SubscriptionConfig.DEFAULT_FREE_PLAN.defaultSyncIntervalMinutes)

    LaunchedEffect(savedRole, currentFamily?.subscriptionTier, effectivePolicy.allowedSyncIntervalsMinutes, pruneIntervalMinutes) {
        if (savedRole == "PARENT" && currentFamily != null &&
            pruneIntervalMinutes !in effectivePolicy.allowedSyncIntervalsMinutes
        ) {
            val sanitized = SubscriptionConfig.sanitizeSyncInterval(pruneIntervalMinutes, effectivePolicy)
            prefsManager.setPruneIntervalMinutes(sanitized)
            com.example.x_parentalcontrol.worker.LogPruningWorker.schedule(
                context = context,
                intervalMinutes = sanitized,
                replaceExisting = true
            )
        }
    }

    LaunchedEffect(savedRole) {
        val appCtx = context.applicationContext
        if (savedRole == "CHILD") {
            ScreenTimeEnforcerWorker.schedule(appCtx)
            try {
                AppLockService.start(appCtx)
            } catch (_: Exception) {
                // Service handles background startup limits
            }
        } else if (savedRole == "PARENT") {
            ScreenTimeEnforcerWorker.cancel(appCtx)
            AppLockService.stop(appCtx)
        }
    }

    LaunchedEffect(firebaseUser, savedRole) {
        val user = firebaseUser
        if (savedRole == "PARENT" && user != null && !user.isAnonymous) {
            val fId = firestoreRepo.getParentFamilyId(user.uid)
            if (fId != null) {
                familyId = fId
                prefsManager.setFamilyId(fId)
            }
        } else if (savedRole == "CHILD") {
            authRepo.ensureChildAnonymousAuth()
        }
    }

    LaunchedEffect(currentFamily, savedRole, isSignedInParent) {
        val status = (currentFamily?.accountStatus ?: "APPROVED").uppercase()
        if (savedRole == "PARENT" && isSignedInParent) {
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

    // --- IN-APP OTA UPDATE STATE ---
    val releaseConfig by firestoreRepo.getAppReleaseConfigFlow().collectAsState(initial = null)
    var manualReleaseConfig by remember { mutableStateOf<AppReleaseConfig?>(null) }
    val activeReleaseConfig = manualReleaseConfig ?: releaseConfig
    val currentVersionCode = remember { AppUpdateManager.getInstalledVersionCode(context) }
    val currentVersionName = remember { AppUpdateManager.getInstalledVersionName(context) }
    val isUpdateAvailable = remember(activeReleaseConfig, currentVersionCode) {
        AppUpdateUrlHelper.isUpdateAvailable(activeReleaseConfig, currentVersionCode)
    }
    val isUpdateMandatory = remember(activeReleaseConfig, currentVersionCode) {
        AppUpdateUrlHelper.isUpdateMandatory(activeReleaseConfig, currentVersionCode)
    }
    var dismissedVersionCode by rememberSaveable { mutableStateOf<Long?>(null) }
    var forceShowUpdateDialog by remember { mutableStateOf(false) }
    var updateUiState by remember { mutableStateOf<UpdateUiState>(UpdateUiState.Idle) }
    var updateDownloadJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isStealthCalculatorActive = currentRoute == "calculator"

    fun attemptLaunchInstaller(apkFile: java.io.File, apkUrl: String) {
        when (val launchResult = AppUpdateManager.launchInstaller(context, apkFile)) {
            is InstallLaunchResult.Launched -> {
                updateUiState = UpdateUiState.ReadyOrInstalling(apkFile)
            }
            is InstallLaunchResult.NeedsUnknownSourcesPermission -> {
                updateUiState = UpdateUiState.WaitingInstallPermission(apkFile)
                AppUpdateManager.openUnknownAppSourcesSettings(context)
            }
            is InstallLaunchResult.Failed -> {
                updateUiState = UpdateUiState.Error(launchResult.reason, apkUrl)
            }
        }
    }

    fun startApkDownloadAndInstall(config: AppReleaseConfig) {
        updateDownloadJob?.cancel()
        updateDownloadJob = scope.launch {
            updateUiState = UpdateUiState.Downloading(progress = null, downloadedBytes = 0L, totalBytes = -1L)
            val result = AppUpdateManager.downloadApk(context, config.apkUrl) { progress, dl, total ->
                updateUiState = UpdateUiState.Downloading(progress, dl, total)
            }
            result.onSuccess { apkFile ->
                attemptLaunchInstaller(apkFile, config.apkUrl)
            }.onFailure { err ->
                updateUiState = UpdateUiState.Error(
                    message = err.localizedMessage ?: "Failed downloading update.",
                    fallbackUrl = config.apkUrl
                )
            }
        }
    }

    val appLifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(appLifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                val waiting = updateUiState as? UpdateUiState.WaitingInstallPermission
                if (waiting != null && AppUpdateManager.canRequestPackageInstalls(context)) {
                    attemptLaunchInstaller(waiting.apkFile, activeReleaseConfig?.apkUrl.orEmpty())
                }
            }
        }
        appLifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            appLifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    NavHost(navController = navController, startDestination = startDestination) {
        // --- FIRST-OPEN LANGUAGE SELECTION ---
        composable("language_selection") {
            com.example.x_parentalcontrol.ui.LanguageSelectionScreen(
                currentLanguageCode = appLanguageCode.ifBlank { initialLangSync },
                onLanguageSelected = { selectedCode ->
                    val currentActivityLocale = context.resources.configuration.locales[0]?.language.orEmpty()
                    val normalized = com.example.x_parentalcontrol.core.i18n.AppLanguageManager.setLanguage(context, selectedCode)
                    scope.launch {
                        prefsManager.setAppLanguage(normalized)
                        if (!currentActivityLocale.equals(normalized, ignoreCase = true)) {
                            (context as? android.app.Activity)?.recreate()
                        } else {
                            navController.navigate("role_selection") {
                                popUpTo("language_selection") { inclusive = true }
                            }
                        }
                    }
                }
            )
        }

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
                        val parentSignedIn = authRepo.currentUser?.let { !it.isAnonymous } == true
                        navController.navigate(if (parentSignedIn) "parent_dashboard" else "parent_auth") {
                            popUpTo("role_selection") { inclusive = true }
                        }
                    }
                },
                onSelectChild = {
                    scope.launch {
                        prefsManager.setRole("CHILD")
                        authRepo.ensureChildAnonymousAuth()
                        navController.navigate("child_welcome") {
                            popUpTo("role_selection") { inclusive = true }
                        }
                    }
                },
                onBackToLanguage = {
                    navController.navigate("language_selection") {
                        launchSingleTop = true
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
                        result.onSuccess { user ->
                            val fId = firestoreRepo.getParentFamilyId(user.uid)
                            isAuthLoading = false
                            if (fId != null) {
                                familyId = fId
                                prefsManager.setFamilyId(fId)
                                navController.navigate("parent_dashboard") {
                                    popUpTo("parent_auth") { inclusive = true }
                                }
                            } else {
                                authError = "Could not load your family profile. Please check your connection and try again."
                            }
                        }.onFailure {
                            isAuthLoading = false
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
                },
                onSwitchMode = {
                    scope.launch {
                        prefsManager.setRole("")
                        navController.navigate("role_selection") {
                            popUpTo(0) { inclusive = true }
                        }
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
            val recentMessages by firestoreRepo.getNotificationLogsFlow(
                familyId = familyId,
                deviceId = activeDeviceId,
                limit = effectivePolicy.maxSocialNotificationRecords.toLong(),
                retentionDays = effectivePolicy.historyRetentionDays
            ).collectAsState(initial = emptyList())
            val enforcementEvents by firestoreRepo.getEnforcementEventsFlow(familyId, activeDeviceId).collectAsState(initial = emptyList())

            var commandFeedback by remember(activeDeviceId) { mutableStateOf<String?>(null) }

            val lastCheckedSms by prefsManager.lastCheckedSmsTimeFlow.collectAsState(initial = 0L)
            val lastCheckedSocial by prefsManager.lastCheckedSocialTimeFlow.collectAsState(initial = 0L)
            val lastCheckedCall by prefsManager.lastCheckedCallTimeFlow.collectAsState(initial = 0L)
            val lastCheckedPhoto by prefsManager.lastCheckedPhotoTimeFlow.collectAsState(initial = 0L)
            val lastCheckedWeb by prefsManager.lastCheckedWebTimeFlow.collectAsState(initial = 0L)
            val lastCheckedContact by prefsManager.lastCheckedContactTimeFlow.collectAsState(initial = 0L)
            val lastCheckedAppTimes by prefsManager.lastCheckedAppTimesFlow.collectAsState(initial = emptyMap())

            var selectedBottomNav by rememberSaveable { mutableIntStateOf(2) } // 0=Calls, 1=Messages, 2=Dashboard (center), 3=Gallery, 4=Remote
            var activeOverlay by rememberSaveable { mutableStateOf<String?>(null) }

            var cachedCallLogs by remember(activeDeviceId) { mutableStateOf<List<CallLogItem>?>(null) }
            var cachedPhotoLogs by remember(activeDeviceId) { mutableStateOf<List<PhotoLogItem>?>(null) }
            var cachedContacts by remember(activeDeviceId) { mutableStateOf<List<ContactItem>?>(null) }
            var cachedWebsiteLogs by remember(activeDeviceId) { mutableStateOf<List<WebsiteLogItem>?>(null) }
            var cachedCommands by remember(activeDeviceId) { mutableStateOf<List<RemoteCommand>?>(null) }

            var isCallsLoading by remember(activeDeviceId) { mutableStateOf(false) }
            var isPhotosLoading by remember(activeDeviceId) { mutableStateOf(false) }
            var isContactsLoading by remember(activeDeviceId) { mutableStateOf(false) }
            var isWebLoading by remember(activeDeviceId) { mutableStateOf(false) }

            var summaryCounts by remember(activeDeviceId) { mutableStateOf(DashboardSummaryCounts()) }
            var summaryRefreshTrigger by remember { mutableIntStateOf(0) }
            var lastSummaryFetchMs by remember(activeDeviceId) { mutableStateOf(0L) }
            var lastSummaryKey by remember(activeDeviceId) { mutableStateOf("") }

            val isCallsOpen = activeOverlay == null && selectedBottomNav == 0
            val isHomeTabOpen = activeOverlay == null && selectedBottomNav == 2
            val isPhotosOpen = activeOverlay == null && selectedBottomNav == 3
            val isRemoteOpen = activeOverlay == null && selectedBottomNav == 4
            val isWebOpen = activeOverlay == "WEB"
            val isContactsOpen = activeOverlay == "CONTACTS"

            LaunchedEffect(
                isHomeTabOpen,
                familyId,
                activeDeviceId,
                summaryRefreshTrigger,
                lastCheckedCall,
                lastCheckedPhoto,
                lastCheckedWeb,
                lastCheckedContact,
                activeDevice?.lastCallAt,
                activeDevice?.lastPhotoAt,
                activeDevice?.lastWebAt,
                activeDevice?.lastContactAt,
                activeDevice?.lastCommandAt
            ) {
                if (isHomeTabOpen && familyId.isNotBlank() && activeDeviceId.isNotBlank()) {
                    val currentKey = "$familyId|$activeDeviceId|$summaryRefreshTrigger|$lastCheckedCall|$lastCheckedPhoto|$lastCheckedWeb|$lastCheckedContact|${activeDevice?.lastCallAt}|${activeDevice?.lastPhotoAt}|${activeDevice?.lastWebAt}|${activeDevice?.lastContactAt}|${activeDevice?.lastCommandAt}"
                    val now = System.currentTimeMillis()
                    if (currentKey != lastSummaryKey || (now - lastSummaryFetchMs) >= 60_000L) {
                        val fetched = firestoreRepo.fetchDashboardSummaryCounts(
                            familyId = familyId,
                            deviceId = activeDeviceId,
                            lastCheckedCallTime = lastCheckedCall,
                            lastCheckedPhotoTime = lastCheckedPhoto,
                            lastCheckedWebTime = lastCheckedWeb,
                            lastCheckedContactTime = lastCheckedContact
                        )
                        if (fetched.isLoaded) {
                            summaryCounts = fetched
                            lastSummaryKey = currentKey
                            lastSummaryFetchMs = System.currentTimeMillis()
                        }
                    }
                }
            }

            LaunchedEffect(
                isCallsOpen,
                familyId,
                activeDeviceId,
                effectivePolicy.maxCallLogRecords,
                effectivePolicy.historyRetentionDays
            ) {
                if (isCallsOpen && familyId.isNotBlank() && activeDeviceId.isNotBlank()) {
                    if (cachedCallLogs == null) isCallsLoading = true
                    firestoreRepo.getCallLogsFlow(
                        familyId = familyId,
                        deviceId = activeDeviceId,
                        limit = effectivePolicy.maxCallLogRecords.toLong(),
                        retentionDays = effectivePolicy.historyRetentionDays
                    ).collect { list ->
                        cachedCallLogs = list
                        isCallsLoading = false
                    }
                } else {
                    isCallsLoading = false
                }
            }

            LaunchedEffect(
                isPhotosOpen,
                familyId,
                activeDeviceId,
                effectivePolicy.maxPhotosPerDevice
            ) {
                if (isPhotosOpen && familyId.isNotBlank() && activeDeviceId.isNotBlank()) {
                    if (cachedPhotoLogs == null) isPhotosLoading = true
                    firestoreRepo.getPhotoLogsFlow(
                        familyId = familyId,
                        deviceId = activeDeviceId,
                        limit = effectivePolicy.maxPhotosPerDevice.toLong()
                    ).collect { list ->
                        cachedPhotoLogs = list
                        isPhotosLoading = false
                    }
                } else {
                    isPhotosLoading = false
                }
            }

            LaunchedEffect(isContactsOpen, familyId, activeDeviceId) {
                if (isContactsOpen && familyId.isNotBlank() && activeDeviceId.isNotBlank()) {
                    if (cachedContacts == null) isContactsLoading = true
                    firestoreRepo.getContactsFlow(familyId, activeDeviceId).collect { list ->
                        cachedContacts = list
                        isContactsLoading = false
                    }
                } else {
                    isContactsLoading = false
                }
            }

            LaunchedEffect(
                isWebOpen,
                familyId,
                activeDeviceId,
                effectivePolicy.maxBrowserHistoryRecords,
                effectivePolicy.historyRetentionDays
            ) {
                if (isWebOpen && familyId.isNotBlank() && activeDeviceId.isNotBlank()) {
                    if (cachedWebsiteLogs == null) isWebLoading = true
                    firestoreRepo.getWebsiteLogsFlow(
                        familyId = familyId,
                        deviceId = activeDeviceId,
                        limit = effectivePolicy.maxBrowserHistoryRecords.toLong(),
                        retentionDays = effectivePolicy.historyRetentionDays
                    ).collect { list ->
                        cachedWebsiteLogs = list
                        isWebLoading = false
                    }
                } else {
                    isWebLoading = false
                }
            }

            LaunchedEffect(isRemoteOpen, familyId, activeDeviceId) {
                if (isRemoteOpen && familyId.isNotBlank() && activeDeviceId.isNotBlank()) {
                    firestoreRepo.getRemoteCommandsFlow(familyId, activeDeviceId).collect { list ->
                        cachedCommands = list
                    }
                }
            }

            ParentDashboardScreen(
                devices = devices,
                selectedDevice = activeDevice,
                currentPolicy = policyDoc,
                usageReport = usageReport,
                recentMessages = recentMessages,
                callLogs = cachedCallLogs ?: emptyList(),
                onFetchCallAudio = { log ->
                    val targetDeviceId = log.deviceId.ifBlank { activeDevice?.deviceId.orEmpty() }
                    firestoreRepo.getCallRecordingAudioOnce(familyId, targetDeviceId, log.logId)
                },
                photos = cachedPhotoLogs ?: emptyList(),
                contacts = cachedContacts ?: emptyList(),
                websiteLogs = cachedWebsiteLogs ?: emptyList(),
                commands = cachedCommands ?: emptyList(),
                pendingPairingRequests = pendingRequests,
                lastCheckedSmsTime = lastCheckedSms,
                lastCheckedSocialTime = lastCheckedSocial,
                lastCheckedCallTime = lastCheckedCall,
                lastCheckedPhotoTime = lastCheckedPhoto,
                lastCheckedWebTime = lastCheckedWeb,
                lastCheckedContactTime = lastCheckedContact,
                lastCheckedAppTimes = lastCheckedAppTimes,
                family = currentFamily,
                effectivePolicy = effectivePolicy,
                commandFeedback = commandFeedback,
                onDismissCommandFeedback = { commandFeedback = null },
                onOpenSubscription = { navController.navigate("subscription") },
                onOpenNannyAi = {
                    if (activeDevice != null) {
                        selectedChildDevice = activeDevice
                        currentPolicy = policyDoc
                        navController.navigate("nanny_ai")
                    } else {
                        navController.navigate("add_device_qr")
                    }
                },
                enforcementEvents = enforcementEvents,
                onTogglePauseDevice = { pause ->
                    if (activeDevice != null) {
                        scope.launch {
                            val codec = com.example.x_parentalcontrol.core.model.PolicyRuleCodec
                            val base = policyDoc ?: currentPolicy ?: DevicePolicy(deviceId = activeDevice.deviceId)
                            val updated = base.copy(
                                blockedPackages = codec.mergeBlockedPackages(
                                    apps = codec.actualBlockedApps(base.blockedPackages),
                                    domains = codec.blockedDomains(base.blockedPackages),
                                    keywords = codec.blockedKeywords(base.blockedPackages),
                                    devicePaused = pause,
                                    tamperProtected = codec.isTamperProtected(base.blockedPackages)
                                ),
                                version = base.version + 1
                            )
                            val res = firestoreRepo.saveDevicePolicy(updated, familyId)
                            if (res.isSuccess) {
                                currentPolicy = updated
                                android.widget.Toast.makeText(
                                    context,
                                    if (pause) "Child phone paused" else "Child phone resumed",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                android.widget.Toast.makeText(
                                    context,
                                    "Failed updating pause state: ${res.exceptionOrNull()?.localizedMessage ?: "Try again"}",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                },
                onToggleTamperProtection = { enable ->
                    if (activeDevice != null) {
                        scope.launch {
                            val codec = com.example.x_parentalcontrol.core.model.PolicyRuleCodec
                            val base = policyDoc ?: currentPolicy ?: DevicePolicy(deviceId = activeDevice.deviceId)
                            val updated = base.copy(
                                blockedPackages = codec.mergeBlockedPackages(
                                    apps = codec.actualBlockedApps(base.blockedPackages),
                                    domains = codec.blockedDomains(base.blockedPackages),
                                    keywords = codec.blockedKeywords(base.blockedPackages),
                                    devicePaused = codec.isDevicePaused(base.blockedPackages),
                                    tamperProtected = enable
                                ),
                                version = base.version + 1
                            )
                            val res = firestoreRepo.saveDevicePolicy(updated, familyId)
                            if (res.isSuccess) {
                                currentPolicy = updated
                                android.widget.Toast.makeText(
                                    context,
                                    if (enable) "Anti-Tamper Lock enabled" else "Anti-Tamper Lock disabled",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                },
                onGrantBonusMinutes = { addMins ->
                    if (activeDevice != null) {
                        scope.launch {
                            val codec = com.example.x_parentalcontrol.core.model.PolicyRuleCodec
                            val base = policyDoc ?: currentPolicy ?: DevicePolicy(deviceId = activeDevice.deviceId)
                            val newBonus = codec.todayBonusMinutes(base.perAppLimitsMinutes) + addMins
                            val updated = base.copy(
                                perAppLimitsMinutes = codec.mergePerAppLimits(
                                    perAppLimits = base.perAppLimitsMinutes,
                                    bonusMinutes = newBonus
                                ),
                                version = base.version + 1
                            )
                            val res = firestoreRepo.saveDevicePolicy(updated, familyId)
                            if (res.isSuccess) {
                                currentPolicy = updated
                                android.widget.Toast.makeText(
                                    context,
                                    "Granted +${addMins}m bonus time today (total +${newBonus}m)",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                },
                onToggleBlockDomain = { rawDomain ->
                    if (activeDevice != null) {
                        scope.launch {
                            val codec = com.example.x_parentalcontrol.core.model.PolicyRuleCodec
                            val domain = codec.normalizeDomain(rawDomain)
                            if (domain.isBlank()) return@launch
                            val base = policyDoc ?: currentPolicy ?: DevicePolicy(deviceId = activeDevice.deviceId)
                            val existing = codec.blockedDomains(base.blockedPackages).toMutableList()
                            val added = if (existing.contains(domain)) {
                                existing.remove(domain)
                                false
                            } else {
                                existing.add(domain)
                                true
                            }
                            val updated = base.copy(
                                blockedPackages = codec.mergeBlockedPackages(
                                    apps = codec.actualBlockedApps(base.blockedPackages),
                                    domains = existing,
                                    keywords = codec.blockedKeywords(base.blockedPackages),
                                    devicePaused = codec.isDevicePaused(base.blockedPackages),
                                    tamperProtected = codec.isTamperProtected(base.blockedPackages)
                                ),
                                version = base.version + 1
                            )
                            val res = firestoreRepo.saveDevicePolicy(updated, familyId)
                            if (res.isSuccess) {
                                currentPolicy = updated
                                android.widget.Toast.makeText(
                                    context,
                                    if (added) "Blocked $domain" else "Unblocked $domain",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                },
                onAddBlockedWebRule = { rawRule, isKeyword ->
                    if (activeDevice != null) {
                        scope.launch {
                            val codec = com.example.x_parentalcontrol.core.model.PolicyRuleCodec
                            val base = policyDoc ?: currentPolicy ?: DevicePolicy(deviceId = activeDevice.deviceId)
                            val domains = codec.blockedDomains(base.blockedPackages).toMutableList()
                            val keywords = codec.blockedKeywords(base.blockedPackages).toMutableList()
                            if (isKeyword) {
                                val kw = rawRule.trim().lowercase(java.util.Locale.US)
                                if (kw.length >= 2 && !keywords.contains(kw)) keywords.add(kw)
                            } else {
                                val dom = codec.normalizeDomain(rawRule)
                                if (dom.isNotBlank() && !domains.contains(dom)) domains.add(dom)
                            }
                            val updated = base.copy(
                                blockedPackages = codec.mergeBlockedPackages(
                                    apps = codec.actualBlockedApps(base.blockedPackages),
                                    domains = domains,
                                    keywords = keywords,
                                    devicePaused = codec.isDevicePaused(base.blockedPackages),
                                    tamperProtected = codec.isTamperProtected(base.blockedPackages)
                                ),
                                version = base.version + 1
                            )
                            val res = firestoreRepo.saveDevicePolicy(updated, familyId)
                            if (res.isSuccess) {
                                currentPolicy = updated
                            }
                        }
                    }
                },
                onRemoveBlockedKeyword = { kw ->
                    if (activeDevice != null) {
                        scope.launch {
                            val codec = com.example.x_parentalcontrol.core.model.PolicyRuleCodec
                            val base = policyDoc ?: currentPolicy ?: DevicePolicy(deviceId = activeDevice.deviceId)
                            val keywords = codec.blockedKeywords(base.blockedPackages)
                                .filterNot { it.equals(kw, ignoreCase = true) }
                            val updated = base.copy(
                                blockedPackages = codec.mergeBlockedPackages(
                                    apps = codec.actualBlockedApps(base.blockedPackages),
                                    domains = codec.blockedDomains(base.blockedPackages),
                                    keywords = keywords,
                                    devicePaused = codec.isDevicePaused(base.blockedPackages),
                                    tamperProtected = codec.isTamperProtected(base.blockedPackages)
                                ),
                                version = base.version + 1
                            )
                            val res = firestoreRepo.saveDevicePolicy(updated, familyId)
                            if (res.isSuccess) {
                                currentPolicy = updated
                            }
                        }
                    }
                },
                summaryCounts = summaryCounts,
                isCallsLoading = isCallsLoading,
                isPhotosLoading = isPhotosLoading,
                isWebLoading = isWebLoading,
                isContactsLoading = isContactsLoading,
                selectedBottomNav = selectedBottomNav,
                onSelectedBottomNavChange = { selectedBottomNav = it },
                activeOverlay = activeOverlay,
                onActiveOverlayChange = { activeOverlay = it },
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
                    summaryCounts = summaryCounts.copy(unreadCallCount = 0)
                    scope.launch { prefsManager.setLastCheckedCallTime(System.currentTimeMillis()) }
                },
                onMarkPhotoRead = {
                    summaryCounts = summaryCounts.copy(unreadPhotoCount = 0)
                    scope.launch { prefsManager.setLastCheckedPhotoTime(System.currentTimeMillis()) }
                },
                onMarkWebRead = {
                    summaryCounts = summaryCounts.copy(unreadWebsiteCount = 0)
                    scope.launch { prefsManager.setLastCheckedWebTime(System.currentTimeMillis()) }
                },
                onMarkContactRead = {
                    summaryCounts = summaryCounts.copy(unreadContactsCount = 0)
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
                        summaryCounts = summaryCounts.copy(unreadCallCount = 0)
                        scope.launch { prefsManager.setLastCheckedCallTime(System.currentTimeMillis()) }
                    } else {
                        navController.navigate("add_device_qr")
                    }
                },
                onOpenPhotoGallery = {
                    if (activeDevice != null) {
                        selectedChildDevice = activeDevice
                        summaryCounts = summaryCounts.copy(unreadPhotoCount = 0)
                        scope.launch { prefsManager.setLastCheckedPhotoTime(System.currentTimeMillis()) }
                    } else {
                        navController.navigate("add_device_qr")
                    }
                },
                onOpenContacts = {
                    if (activeDevice != null) {
                        selectedChildDevice = activeDevice
                        summaryCounts = summaryCounts.copy(unreadContactsCount = 0)
                        scope.launch { prefsManager.setLastCheckedContactTime(System.currentTimeMillis()) }
                    } else {
                        navController.navigate("add_device_qr")
                    }
                },
                onOpenWebsiteLogs = {
                    if (activeDevice != null) {
                        selectedChildDevice = activeDevice
                        summaryCounts = summaryCounts.copy(unreadWebsiteCount = 0)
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
                        val res = firestoreRepo.sendRemoteCommand(familyId, cmd)
                        res.onSuccess {
                            commandFeedback = null
                        }.onFailure { err ->
                            commandFeedback = err.localizedMessage ?: "Command blocked by subscription quota or rules."
                        }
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
                onOpenPairing = {
                    navController.navigate("add_device_qr")
                },
                onRefresh = {
                    summaryRefreshTrigger++
                }
            )
        }

        composable("subscription") {
            val devices by firestoreRepo.getFamilyDevicesFlow(familyId).collectAsState(initial = emptyList())
            SubscriptionScreen(
                family = currentFamily,
                policy = effectivePolicy,
                remotePlans = remotePlans,
                devices = devices,
                selectedDevice = selectedChildDevice,
                onBack = { navController.popBackStack() }
            )
        }

        composable("call_logs") {
            selectedChildDevice?.let { device ->
                val callLogs by firestoreRepo.getCallLogsFlow(
                    familyId = familyId,
                    deviceId = device.deviceId,
                    limit = effectivePolicy.maxCallLogRecords.toLong(),
                    retentionDays = effectivePolicy.historyRetentionDays
                ).collectAsState(initial = emptyList())

                com.example.x_parentalcontrol.parent.ui.CallLogsScreen(
                    callLogs = callLogs,
                    onFetchCallAudio = { log ->
                        val targetDeviceId = log.deviceId.ifBlank { device.deviceId }
                        firestoreRepo.getCallRecordingAudioOnce(familyId, targetDeviceId, log.logId)
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable("photo_gallery") {
            selectedChildDevice?.let { device ->
                val photos by firestoreRepo.getPhotoLogsFlow(
                    familyId = familyId,
                    deviceId = device.deviceId,
                    limit = effectivePolicy.maxPhotosPerDevice.toLong()
                ).collectAsState(initial = emptyList())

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
                val websiteLogs by firestoreRepo.getWebsiteLogsFlow(
                    familyId = familyId,
                    deviceId = device.deviceId,
                    limit = effectivePolicy.maxBrowserHistoryRecords.toLong(),
                    retentionDays = effectivePolicy.historyRetentionDays
                ).collectAsState(initial = emptyList())

                com.example.x_parentalcontrol.parent.ui.WebsiteLogsScreen(
                    websiteLogs = websiteLogs,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable("remote_control") {
            selectedChildDevice?.let { device ->
                val commands by firestoreRepo.getRemoteCommandsFlow(familyId, device.deviceId).collectAsState(initial = emptyList())
                var remoteFeedback by remember(device.deviceId) { mutableStateOf<String?>(null) }

                com.example.x_parentalcontrol.parent.ui.RemoteControlScreen(
                    device = device,
                    commandHistory = commands,
                    family = currentFamily,
                    policy = effectivePolicy,
                    commandFeedback = remoteFeedback,
                    onDismissFeedback = { remoteFeedback = null },
                    onOpenSubscription = { navController.navigate("subscription") },
                    onSendCommand = { cmd ->
                        scope.launch {
                            val res = firestoreRepo.sendRemoteCommand(familyId, cmd)
                            res.onSuccess {
                                remoteFeedback = null
                            }.onFailure { err ->
                                remoteFeedback = err.localizedMessage ?: "Command blocked by subscription quota or rules."
                            }
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable("add_device_qr") {
            val devices by firestoreRepo.getFamilyDevicesFlow(familyId).collectAsState(initial = emptyList())
            val pendingRequests by firestoreRepo.getPendingPairingRequestsForFamily(familyId).collectAsState(initial = emptyList())
            var qrLimitMessage by remember { mutableStateOf<String?>(null) }
            var isGeneratingInvite by remember { mutableStateOf(false) }

            LaunchedEffect(familyId, devices.size, effectivePolicy.maxChildDevices) {
                if (activeInvitation == null && familyId.isNotBlank() && devices.size < effectivePolicy.maxChildDevices) {
                    val pId = authRepo.currentUser?.uid ?: return@LaunchedEffect
                    isGeneratingInvite = true
                    val invResult = firestoreRepo.createEnrollmentInvitation(familyId, pId)
                    isGeneratingInvite = false
                    invResult.onSuccess {
                        activeInvitation = it
                        qrLimitMessage = null
                    }.onFailure { err ->
                        qrLimitMessage = err.localizedMessage
                    }
                }
            }

            AddDeviceQrScreen(
                invitation = activeInvitation,
                pendingRequests = pendingRequests,
                isLoading = isGeneratingInvite,
                currentDeviceCount = devices.size,
                maxChildDevices = effectivePolicy.maxChildDevices,
                planName = effectivePolicy.planName,
                limitMessage = qrLimitMessage,
                onOpenSubscription = { navController.navigate("subscription") },
                onGenerateNewInvitation = {
                    scope.launch {
                        if (familyId.isNotBlank()) {
                            val pId = authRepo.currentUser?.uid ?: return@launch
                            isGeneratingInvite = true
                            val invResult = firestoreRepo.createEnrollmentInvitation(familyId, pId)
                            isGeneratingInvite = false
                            invResult.onSuccess {
                                activeInvitation = it
                                qrLimitMessage = null
                            }.onFailure { err ->
                                qrLimitMessage = err.localizedMessage
                            }
                        }
                    }
                },
                onApproveRequest = { req ->
                    scope.launch {
                        val res = firestoreRepo.approvePairingRequest(req)
                        res.onSuccess {
                            qrLimitMessage = null
                            navController.navigate("parent_dashboard") {
                                popUpTo("parent_dashboard") { inclusive = true }
                            }
                        }.onFailure { err ->
                            qrLimitMessage = err.localizedMessage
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

        composable("nanny_ai") {
            selectedChildDevice?.let { device ->
                val policyDoc by firestoreRepo.getDevicePolicyFlow(familyId, device.deviceId).collectAsState(initial = currentPolicy)
                val todayStr = remember { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date()) }
                val usageReport by firestoreRepo.getUsageReportFlow(familyId, device.deviceId, todayStr).collectAsState(initial = null)
                val appInventory by firestoreRepo.getAppInventoryFlow(familyId, device.deviceId).collectAsState(initial = emptyList())
                val recentMessages by firestoreRepo.getNotificationLogsFlow(
                    familyId = familyId,
                    deviceId = device.deviceId,
                    limit = effectivePolicy.maxSocialNotificationRecords.toLong(),
                    retentionDays = effectivePolicy.historyRetentionDays
                ).collectAsState(initial = emptyList())
                val websiteLogs by firestoreRepo.getWebsiteLogsFlow(
                    familyId = familyId,
                    deviceId = device.deviceId,
                    limit = effectivePolicy.maxBrowserHistoryRecords.toLong(),
                    retentionDays = effectivePolicy.historyRetentionDays
                ).collectAsState(initial = emptyList())
                val callLogs by firestoreRepo.getCallLogsFlow(
                    familyId = familyId,
                    deviceId = device.deviceId,
                    limit = effectivePolicy.maxCallLogRecords.toLong(),
                    retentionDays = effectivePolicy.historyRetentionDays
                ).collectAsState(initial = emptyList())

                com.example.x_parentalcontrol.parent.ui.NannyAiScreen(
                    device = device,
                    policy = policyDoc ?: currentPolicy,
                    usageReport = usageReport,
                    appInventory = appInventory,
                    recentMessages = recentMessages,
                    websiteLogs = websiteLogs,
                    callLogs = callLogs,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable("notification_logs/{category}") { backStackEntry ->
            val category = backStackEntry.arguments?.getString("category") ?: "ALL"
            selectedChildDevice?.let { device ->
                val notificationLogs by firestoreRepo.getNotificationLogsFlow(
                    familyId = familyId,
                    deviceId = device.deviceId,
                    limit = effectivePolicy.maxSocialNotificationRecords.toLong(),
                    retentionDays = effectivePolicy.historyRetentionDays
                ).collectAsState(initial = emptyList())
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
                val effectiveBase = policyDoc ?: currentPolicy

                AppBlockingScreen(
                    appInventory = appInventory,
                    currentlyBlockedPackages = effectiveBase?.blockedPackages ?: emptyList(),
                    onSaveBlockedPackages = { newBlocked ->
                        scope.launch {
                            val base = effectiveBase ?: DevicePolicy(deviceId = device.deviceId)
                            val updatedPolicy = base.copy(
                                blockedPackages = newBlocked,
                                version = base.version + 1
                            )
                            val res = firestoreRepo.saveDevicePolicy(updatedPolicy, familyId)
                            if (res.isSuccess) {
                                currentPolicy = updatedPolicy
                                navController.popBackStack()
                            } else {
                                android.widget.Toast.makeText(
                                    context,
                                    "Failed saving app blocks: ${res.exceptionOrNull()?.localizedMessage ?: "Try again"}",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable("screen_time_limits") {
            selectedChildDevice?.let { device ->
                val appInventory by firestoreRepo.getAppInventoryFlow(familyId, device.deviceId).collectAsState(initial = emptyList())
                val policyDoc by firestoreRepo.getDevicePolicyFlow(familyId, device.deviceId).collectAsState(initial = currentPolicy)
                val effectiveBase = policyDoc ?: currentPolicy

                ScreenTimeLimitsScreen(
                    currentPolicy = effectiveBase,
                    appInventory = appInventory,
                    onSaveLimits = { dailyLimit, perAppLimits ->
                        scope.launch {
                            val base = effectiveBase ?: DevicePolicy(deviceId = device.deviceId)
                            val updatedPolicy = base.copy(
                                dailyLimitMinutes = dailyLimit,
                                perAppLimitsMinutes = perAppLimits,
                                version = base.version + 1
                            )
                            val res = firestoreRepo.saveDevicePolicy(updatedPolicy, familyId)
                            if (res.isSuccess) {
                                currentPolicy = updatedPolicy
                                navController.popBackStack()
                            } else {
                                android.widget.Toast.makeText(
                                    context,
                                    "Failed saving screen-time limits: ${res.exceptionOrNull()?.localizedMessage ?: "Try again"}",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable("bedtime_schedules") {
            selectedChildDevice?.let { device ->
                val policyDoc by firestoreRepo.getDevicePolicyFlow(familyId, device.deviceId).collectAsState(initial = currentPolicy)
                val effectiveBase = policyDoc ?: currentPolicy

                BedtimeSchoolScheduleScreen(
                    currentPolicy = effectiveBase,
                    onSaveSchedules = { bSchedule, sSchedule ->
                        scope.launch {
                            val base = effectiveBase ?: DevicePolicy(deviceId = device.deviceId)
                            val updatedPolicy = base.copy(
                                bedtimeSchedule = bSchedule,
                                schoolTimeSchedule = sSchedule,
                                version = base.version + 1
                            )
                            val res = firestoreRepo.saveDevicePolicy(updatedPolicy, familyId)
                            if (res.isSuccess) {
                                currentPolicy = updatedPolicy
                                navController.popBackStack()
                            } else {
                                android.widget.Toast.makeText(
                                    context,
                                    "Failed saving schedules: ${res.exceptionOrNull()?.localizedMessage ?: "Try again"}",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable("parent_settings") {
            val context = LocalContext.current
            val devices by firestoreRepo.getFamilyDevicesFlow(familyId).collectAsState(initial = emptyList())
            val settingsPruneInterval by prefsManager.pruneIntervalMinutesFlow
                .collectAsState(initial = SubscriptionConfig.DEFAULT_FREE_PLAN.defaultSyncIntervalMinutes)
            val lastPruneTimestamp by prefsManager.lastPruneTimestampFlow.collectAsState(initial = 0L)
            var pruneStatusMessage by remember { mutableStateOf<String?>(null) }

            ParentSettingsScreen(
                parentEmail = authRepo.currentUser?.email ?: "",
                familyId = familyId,
                family = currentFamily,
                policy = effectivePolicy,
                devices = devices,
                selectedDevice = selectedChildDevice,
                pruneIntervalMinutes = settingsPruneInterval,
                lastPruneTimestamp = lastPruneTimestamp,
                pruneStatusMessage = pruneStatusMessage,
                onOpenSubscription = { navController.navigate("subscription") },
                onPruneIntervalSelected = { selectedMinutes ->
                    scope.launch {
                        val sanitized = SubscriptionConfig.sanitizeSyncInterval(selectedMinutes, effectivePolicy)
                        prefsManager.setPruneIntervalMinutes(sanitized)
                        com.example.x_parentalcontrol.worker.LogPruningWorker.schedule(
                            context = context,
                            intervalMinutes = sanitized,
                            replaceExisting = true
                        )
                        for (device in devices) {
                            val cmd = com.example.x_parentalcontrol.core.model.RemoteCommand(
                                commandId = java.util.UUID.randomUUID().toString(),
                                deviceId = device.deviceId,
                                action = "SET_PRUNE_INTERVAL",
                                params = mapOf("intervalMinutes" to sanitized.toString()),
                                status = "PENDING"
                            )
                            firestoreRepo.sendRemoteCommand(familyId, cmd)
                        }
                        pruneStatusMessage = "Schedule set to every ${
                            com.example.x_parentalcontrol.worker.LogPruningWorker.formatIntervalLabel(sanitized)
                        }."
                    }
                },
                onPruneNow = {
                    scope.launch {
                        pruneStatusMessage = "Pruning old logs..."
                        var deletedTotal = 0
                        for (device in devices) {
                            deletedTotal += firestoreRepo.pruneDeviceLogs(familyId, device.deviceId)
                        }
                        prefsManager.setLastPruneTimestamp(System.currentTimeMillis())
                        pruneStatusMessage = if (deletedTotal > 0) {
                            "Pruned $deletedTotal old log(s) across ${devices.size} device(s)."
                        } else {
                            "All devices are already within log limits."
                        }
                    }
                },
                installedVersionName = currentVersionName,
                installedVersionCode = currentVersionCode,
                latestReleaseConfig = activeReleaseConfig,
                currentLanguageCode = appLanguageCode.ifBlank {
                    com.example.x_parentalcontrol.core.i18n.AppLanguageManager.getActiveLanguageCode(context)
                },
                onChangeLanguage = { newLangCode ->
                    val normalized = com.example.x_parentalcontrol.core.i18n.AppLanguageManager.normalizeCode(newLangCode)
                    val currentActivityLocale = context.resources.configuration.locales[0]?.language.orEmpty()
                    com.example.x_parentalcontrol.core.i18n.AppLanguageManager.setLanguage(context, normalized)
                    scope.launch {
                        prefsManager.setAppLanguage(normalized)
                        if (!currentActivityLocale.equals(normalized, ignoreCase = true)) {
                            (context as? android.app.Activity)?.recreate()
                        }
                    }
                },
                currentThemeMode = appThemeMode,
                onChangeThemeMode = { selectedMode ->
                    scope.launch {
                        prefsManager.setThemeMode(selectedMode)
                    }
                },
                onCheckOrInstallUpdate = {
                    scope.launch {
                        val fetched = firestoreRepo.getAppReleaseConfigOnce()
                        if (fetched != null) {
                            manualReleaseConfig = fetched
                        }
                        val target = fetched ?: activeReleaseConfig
                        if (AppUpdateUrlHelper.isUpdateAvailable(target, currentVersionCode)) {
                            updateUiState = UpdateUiState.Idle
                            forceShowUpdateDialog = true
                        } else {
                            android.widget.Toast.makeText(
                                context,
                                "You're on the latest version (v$currentVersionName).",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                },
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
                    val target = when {
                        savedRole == "PARENT" && isSignedInParent -> "parent_dashboard"
                        savedRole == "PARENT" -> "parent_auth"
                        savedRole == "CHILD" && savedDeviceId.isNotBlank() && savedFamilyId.isNotBlank() -> "child_status"
                        savedRole == "CHILD" -> "child_welcome"
                        else -> "role_selection"
                    }
                    navController.navigate(target) {
                        popUpTo("calculator") { inclusive = true }
                    }
                }
            )
        }

        composable("child_welcome") {
            ChildWelcomeScreen(
                onContinueToPairing = {
                    navController.navigate("child_pairing")
                },
                onSwitchMode = {
                    scope.launch {
                        prefsManager.setRole("")
                        navController.navigate("role_selection") {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable("child_provisioning") {
            val appContext = LocalContext.current
            var provRefresh by remember { mutableIntStateOf(0) }

            val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
            androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
                val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                    if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                        provRefresh++
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            val hasSmsAccess = remember(provRefresh) {
                androidx.core.content.ContextCompat.checkSelfPermission(
                    appContext,
                    android.Manifest.permission.RECEIVE_SMS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED &&
                androidx.core.content.ContextCompat.checkSelfPermission(
                    appContext,
                    android.Manifest.permission.SEND_SMS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            }
            val hasLocationAccess = remember(provRefresh) {
                androidx.core.content.ContextCompat.checkSelfPermission(
                    appContext,
                    android.Manifest.permission.ACCESS_FINE_LOCATION
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
                androidx.core.content.ContextCompat.checkSelfPermission(
                    appContext,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            }
            val hasCameraAccess = remember(provRefresh) {
                androidx.core.content.ContextCompat.checkSelfPermission(
                    appContext,
                    android.Manifest.permission.CAMERA
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            }
            val hasOverlayAccess = remember(provRefresh) {
                android.provider.Settings.canDrawOverlays(appContext)
            }
            val hasUsageAccess = remember(provRefresh) { usageStatsRepo.hasUsageAccess() }
            val hasNotificationAccess = remember(provRefresh) {
                FamilyGuardNotificationService.isNotificationListenerEnabled(appContext)
            }
            val hasAccessibilityAccess = remember(provRefresh) {
                FamilyGuardAccessibilityService.isAccessibilityServiceEnabled(appContext)
            }
            val areAppNotificationsDisabled = remember(provRefresh) {
                !androidx.core.app.NotificationManagerCompat.from(appContext).areNotificationsEnabled()
            }

            val smsPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions(),
                onResult = { provRefresh++ }
            )

            val locationPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions(),
                onResult = { provRefresh++ }
            )

            val cameraPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
                onResult = { provRefresh++ }
            )

            ChildProvisioningScreen(
                isDeviceOwner = deviceOwnerManager.isDeviceOwner(),
                hasUsageAccess = hasUsageAccess,
                hasNotificationAccess = hasNotificationAccess,
                hasAccessibilityAccess = hasAccessibilityAccess,
                hasSmsAccess = hasSmsAccess,
                hasLocationAccess = hasLocationAccess,
                hasCameraAccess = hasCameraAccess,
                hasOverlayAccess = hasOverlayAccess,
                areAppNotificationsDisabled = areAppNotificationsDisabled,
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
                onRequestLocationAccess = {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            android.Manifest.permission.ACCESS_FINE_LOCATION,
                            android.Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                },
                onRequestCameraAccess = {
                    cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
                },
                onRequestOverlayAccess = openOverlaySettings,
                onRequestDisableAppNotifications = openAppNotificationSettings,
                onContinueToPairing = {
                    navController.navigate("child_pairing")
                }
            )
        }

        composable("child_pairing") {
            var pairingLoading by remember { mutableStateOf(false) }
            var pairingError by remember { mutableStateOf<String?>(null) }
            var pairingStatusText by remember { mutableStateOf<String?>(null) }
            var pairingCollectorJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

            androidx.compose.runtime.DisposableEffect(Unit) {
                onDispose {
                    pairingCollectorJob?.cancel()
                }
            }

            ChildPairingScreen(
                isLoading = pairingLoading,
                errorMessage = pairingError,
                pairingStatusText = pairingStatusText,
                onSendPairingRequest = { code, dName, dModel ->
                    scope.launch {
                        pairingCollectorJob?.cancel()
                        pairingLoading = true
                        pairingError = null
                        val authResult = authRepo.ensureChildAnonymousAuth()
                        if (authResult.isFailure) {
                            pairingLoading = false
                            val err = authResult.exceptionOrNull()
                            pairingError = err?.localizedMessage
                                ?: "Failed to authenticate child device. Ensure Anonymous Sign-In is enabled in Firebase Console."
                            return@launch
                        }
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
                            pairingCollectorJob = scope.launch {
                                firestoreRepo.getPairingRequestFlow(req.requestId).collect { updatedReq ->
                                    if (updatedReq?.status == "APPROVED") {
                                        prefsManager.setChildDeviceInfo(childDeviceId, dName, updatedReq.familyId)
                                        val inventory = appInventoryRepo.getInstalledAppInventory()
                                        firestoreRepo.uploadAppInventory(updatedReq.familyId, childDeviceId, inventory)

                                        navController.navigate("child_status") {
                                            popUpTo(0) { inclusive = true }
                                        }
                                        pairingCollectorJob?.cancel()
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
                val audioReadPerm = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    android.Manifest.permission.READ_MEDIA_AUDIO
                } else {
                    android.Manifest.permission.READ_EXTERNAL_STORAGE
                }
                androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.READ_CALL_LOG
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED &&
                    androidx.core.content.ContextCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.READ_PHONE_STATE
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED &&
                    androidx.core.content.ContextCompat.checkSelfPermission(
                        context,
                        audioReadPerm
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
            var isChildAuthReady by remember { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                authRepo.ensureChildAnonymousAuth()
                isChildAuthReady = true
                childDeviceId = prefsManager.deviceIdFlow.first()
                childFamilyId = prefsManager.familyIdFlow.first()
                childDeviceName = prefsManager.deviceNameFlow.first()
            }

            val currentChildPolicy by firestoreRepo.getDevicePolicyFlow(
                if (isChildAuthReady) childFamilyId else "",
                if (isChildAuthReady) childDeviceId else ""
            ).collectAsState(initial = null)
            val todayStr = remember { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date()) }
            val usageReport by firestoreRepo.getUsageReportFlow(
                if (isChildAuthReady) childFamilyId else "",
                if (isChildAuthReady) childDeviceId else "",
                todayStr
            ).collectAsState(initial = null)

            val photoRepo = remember { com.example.x_parentalcontrol.core.device.PhotoRepository(context) }
            val hasPhotoAccess = remember(refreshTrigger) { photoRepo.hasPhotoPermission() }

            val contactRepo = remember { com.example.x_parentalcontrol.core.device.ContactRepository(context) }
            val hasContactAccess = remember(refreshTrigger) { contactRepo.hasContactPermission() }

            val audioRecorder = remember { com.example.x_parentalcontrol.core.device.RemoteAudioRecorder(context) }
            val hasMicAccess = remember(refreshTrigger) { audioRecorder.hasRecordPermission() }
            val hasLocationAccess = remember(refreshTrigger) {
                androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.ACCESS_FINE_LOCATION
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
                androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            }
            val hasCameraAccess = remember(refreshTrigger) {
                androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.CAMERA
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            }
            val hasOverlayAccess = remember(refreshTrigger) {
                android.provider.Settings.canDrawOverlays(context)
            }

            val hasNotificationAccess = remember(refreshTrigger) { FamilyGuardNotificationService.isNotificationListenerEnabled(context) }
            val hasAccessibilityAccess = remember(refreshTrigger) { FamilyGuardAccessibilityService.isAccessibilityServiceEnabled(context) }
            val areAppNotificationsDisabled = remember(refreshTrigger) {
                !androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()
            }

            val isChildDeviceValid by firestoreRepo.observeChildDeviceExistsFlow(
                if (isChildAuthReady) childFamilyId else "",
                if (isChildAuthReady) childDeviceId else ""
            ).collectAsState(initial = true)

            LaunchedEffect(isChildAuthReady, childFamilyId, childDeviceId, isChildDeviceValid) {
                val currentUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                if (isChildAuthReady &&
                    childFamilyId.isNotBlank() &&
                    childDeviceId.isNotBlank() &&
                    !isChildDeviceValid &&
                    currentUser?.isAnonymous == true
                ) {
                    if (deviceOwnerManager.isDeviceOwner()) {
                        val toUnsuspend = (prefsManager.lastSuspendedPackagesFlow.first() + prefsManager.blockedPackagesFlow.first()).toList()
                        if (toUnsuspend.isNotEmpty()) {
                            deviceOwnerManager.unsuspendApplications(toUnsuspend)
                        }
                    }
                    prefsManager.clearChildPairing()
                    android.widget.Toast.makeText(
                        context,
                        "This device was unlinked by the parent.",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                    navController.navigate("child_welcome") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }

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

            val locationPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions(),
                onResult = { refreshTrigger++ }
            )

            val cameraPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
                onResult = { refreshTrigger++ }
            )

            LaunchedEffect(isChildAuthReady, hasPhotoAccess, childFamilyId, childDeviceId) {
                if (isChildAuthReady && hasPhotoAccess && childFamilyId.isNotBlank() && childDeviceId.isNotBlank()) {
                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        try {
                            val photos = photoRepo.fetchLatestPhotos(10).sortedBy { it.timestamp }
                            for (p in photos) {
                                if (com.example.x_parentalcontrol.core.device.ChildSyncCache.tryClaimPhotoForUpload(context, p.photoId)) {
                                    val fullPhoto = p.copy(deviceId = childDeviceId)
                                    val uploadRes = firestoreRepo.uploadPhotoLog(childFamilyId, fullPhoto)
                                    if (uploadRes.isFailure) {
                                        com.example.x_parentalcontrol.core.device.ChildSyncCache.releasePhotoClaim(context, p.photoId)
                                    } else {
                                        com.example.x_parentalcontrol.core.device.ChildSyncCache.markPhotoUploaded(context, p.photoId)
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            // Media sync fallback
                        }
                    }
                }
            }

            LaunchedEffect(isChildAuthReady, hasContactAccess, childFamilyId, childDeviceId) {
                if (isChildAuthReady && hasContactAccess && childFamilyId.isNotBlank() && childDeviceId.isNotBlank()) {
                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        try {
                            val contacts = contactRepo.fetchDeviceContacts(200)
                            val changed = com.example.x_parentalcontrol.core.device.ChildSyncCache
                                .filterChangedContacts(context, contacts)
                            if (changed.isNotEmpty()) {
                                val res = firestoreRepo.uploadContacts(childFamilyId, childDeviceId, changed)
                                if (res.isSuccess) {
                                    com.example.x_parentalcontrol.core.device.ChildSyncCache
                                        .markContactsSynced(context, changed)
                                }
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
                hasLocationAccess = hasLocationAccess,
                hasCameraAccess = hasCameraAccess,
                hasOverlayAccess = hasOverlayAccess,
                areAppNotificationsDisabled = areAppNotificationsDisabled,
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
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                        callPermissionLauncher.launch(
                            arrayOf(
                                android.Manifest.permission.READ_CALL_LOG,
                                android.Manifest.permission.READ_PHONE_STATE,
                                android.Manifest.permission.READ_MEDIA_AUDIO
                            )
                        )
                    } else {
                        callPermissionLauncher.launch(
                            arrayOf(
                                android.Manifest.permission.READ_CALL_LOG,
                                android.Manifest.permission.READ_PHONE_STATE,
                                android.Manifest.permission.READ_EXTERNAL_STORAGE
                            )
                        )
                    }
                },
                onRequestPhotoAccess = {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                        photoPermissionLauncher.launch(
                            arrayOf(
                                android.Manifest.permission.READ_MEDIA_IMAGES,
                                android.Manifest.permission.READ_MEDIA_AUDIO
                            )
                        )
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
                onRequestLocationAccess = {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            android.Manifest.permission.ACCESS_FINE_LOCATION,
                            android.Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                },
                onRequestCameraAccess = {
                    cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
                },
                onRequestOverlayAccess = openOverlaySettings,
                onRequestDisableAppNotifications = openAppNotificationSettings,
                onRequestDisableBatteryOpt = openDisableBatteryOptSettings,
                onToggleCamouflage = { hide ->
                    val executor = com.example.x_parentalcontrol.core.device.RemoteCommandExecutor(context)
                    executor.toggleAppIcon(hide)
                },
                onEmergencyCall = openEmergencyDialer
            )
        }
    }

    val shouldShowUpdateDialog = !isStealthCalculatorActive &&
        activeReleaseConfig != null &&
        isUpdateAvailable &&
        (isUpdateMandatory || forceShowUpdateDialog || dismissedVersionCode != activeReleaseConfig.latestVersionCode)

    if (shouldShowUpdateDialog) {
        val cfg = activeReleaseConfig
        AppUpdateDialog(
            config = cfg,
            currentVersionName = currentVersionName,
            currentVersionCode = currentVersionCode,
            isMandatory = isUpdateMandatory,
            updateState = updateUiState,
            onStartUpdate = { startApkDownloadAndInstall(cfg) },
            onGrantInstallPermission = { AppUpdateManager.openUnknownAppSourcesSettings(context) },
            onRetryInstall = {
                val apkFile = (updateUiState as? UpdateUiState.ReadyOrInstalling)?.apkFile
                if (apkFile != null) {
                    attemptLaunchInstaller(apkFile, cfg.apkUrl)
                } else {
                    startApkDownloadAndInstall(cfg)
                }
            },
            onOpenInBrowser = { url -> AppUpdateManager.openUrlInBrowser(context, url) },
            onDismiss = {
                if (!isUpdateMandatory) {
                    dismissedVersionCode = cfg.latestVersionCode
                    forceShowUpdateDialog = false
                    updateUiState = UpdateUiState.Idle
                }
            }
        )
    }
}
