package com.example.x_parentalcontrol.parent.ui

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.R
import com.example.x_parentalcontrol.core.i18n.SubscriptionUiFormatter
import com.example.x_parentalcontrol.core.model.AppReleaseConfig
import com.example.x_parentalcontrol.core.model.ChildDevice
import com.example.x_parentalcontrol.core.model.Family
import com.example.x_parentalcontrol.core.subscription.EffectiveSubscriptionPolicy
import com.example.x_parentalcontrol.core.subscription.SubscriptionConfig
import com.example.x_parentalcontrol.core.update.AppUpdateUrlHelper
import com.example.x_parentalcontrol.ui.theme.DangerRed
import com.example.x_parentalcontrol.ui.theme.AppDesignTokens
import com.example.x_parentalcontrol.ui.theme.SlateCard
import com.example.x_parentalcontrol.ui.theme.SlateSectionHeader
import com.example.x_parentalcontrol.ui.theme.SlateStatusBadge

private fun truncateAccountId(rawId: String): String {
    val clean = rawId.trim()
    return if (clean.length > 12) {
        "${clean.take(4)}...${clean.takeLast(4)}"
    } else {
        clean
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentSettingsScreen(
    parentEmail: String,
    familyId: String,
    family: Family? = null,
    policy: EffectiveSubscriptionPolicy = SubscriptionConfig.resolveEffectivePolicy(family),
    devices: List<ChildDevice>,
    selectedDevice: ChildDevice?,
    pruneIntervalMinutes: Int = 240,
    lastPruneTimestamp: Long = 0L,
    pruneStatusMessage: String? = null,
    onPruneIntervalSelected: (Int) -> Unit = {},
    onPruneNow: () -> Unit = {},
    onOpenSubscription: () -> Unit = {},
    installedVersionName: String = "1.0",
    installedVersionCode: Long = 1L,
    latestReleaseConfig: AppReleaseConfig? = null,
    currentLanguageCode: String = "en",
    onChangeLanguage: (String) -> Unit = {},
    currentThemeMode: String = "LIGHT",
    onChangeThemeMode: (String) -> Unit = {},
    onCheckOrInstallUpdate: () -> Unit = {},
    onSelectDevice: (ChildDevice) -> Unit = {},
    onAddDeviceClick: () -> Unit,
    onRemoveDevice: (String) -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var deviceToRemove by remember { mutableStateOf<ChildDevice?>(null) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showPruneSheet by remember { mutableStateOf(false) }
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showConfirmPruneDialog by remember { mutableStateOf(false) }

    val activeDevice = selectedDevice ?: devices.firstOrNull()
    val dailyRemaining = SubscriptionConfig.effectiveDailyActionsRemaining(family, policy)
    val dailyQuota = policy.dailyRemoteActionQuota.coerceAtLeast(1)
    val usageProgress = (dailyRemaining.toFloat() / dailyQuota.toFloat()).coerceIn(0f, 1f)
    val allowedIntervals = policy.allowedSyncIntervalsMinutes
    val localizedPlanName = SubscriptionUiFormatter.localizedPlanName(context, policy.planId, policy.planName)
    val localizedSubStatus = SubscriptionUiFormatter.localizedSubscriptionStatus(context, policy.subscriptionStatus)
    val effectiveFamilyId = familyId.ifBlank { "DEMO_FAMILY" }
    val canAddMore = devices.size < policy.maxChildDevices && policy.isActive

    val isUpdateAvailable = remember(latestReleaseConfig, installedVersionCode) {
        AppUpdateUrlHelper.isUpdateAvailable(latestReleaseConfig, installedVersionCode)
    }

    val currentLanguageDisplay = when (currentLanguageCode) {
        "bn" -> "বাংলা"
        "hi" -> "हिन्दी"
        "ur" -> "اردو"
        "ar" -> "العربية"
        "es" -> "Español"
        else -> "English"
    }

    val currentThemeDisplay = when (currentThemeMode.uppercase()) {
        "DARK" -> stringResource(id = R.string.theme_dark)
        "SYSTEM" -> stringResource(id = R.string.theme_system)
        else -> stringResource(id = R.string.theme_light)
    }

    // Remove / Unpair Confirmation Dialog
    if (deviceToRemove != null) {
        AlertDialog(
            onDismissRequest = { deviceToRemove = null },
            containerColor = AppDesignTokens.CardSurface,
            titleContentColor = AppDesignTokens.TextPrimary,
            textContentColor = AppDesignTokens.TextSecondary,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = stringResource(id = R.string.remove_child_device_title),
                    fontWeight = FontWeight.Bold,
                    color = AppDesignTokens.TextPrimary
                )
            },
            text = {
                Text(
                    text = stringResource(
                        id = R.string.remove_child_device_body_fmt,
                        deviceToRemove?.deviceName?.ifBlank { deviceToRemove?.model } ?: ""
                    ),
                    color = AppDesignTokens.TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        deviceToRemove?.let { onRemoveDevice(it.deviceId) }
                        deviceToRemove = null
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppDesignTokens.Destructive,
                        contentColor = AppDesignTokens.OnPrimary
                    )
                ) {
                    Text(stringResource(id = R.string.remove_device), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deviceToRemove = null }) {
                    Text(stringResource(id = R.string.cancel), color = AppDesignTokens.TextSecondary)
                }
            }
        )
    }

    if (showConfirmPruneDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmPruneDialog = false },
            containerColor = AppDesignTokens.CardSurface,
            titleContentColor = AppDesignTokens.TextPrimary,
            textContentColor = AppDesignTokens.TextSecondary,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = "Prune Old Logs & Media?",
                    fontWeight = FontWeight.Bold,
                    color = AppDesignTokens.TextPrimary
                )
            },
            text = {
                Text(
                    text = "This will delete historical activity logs and photos exceeding your ${policy.planName} plan's retention limits from cloud storage to free up database space. Continue?",
                    color = AppDesignTokens.TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmPruneDialog = false
                        onPruneNow()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DangerRed,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Prune Logs Now", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmPruneDialog = false }) {
                    Text("Cancel", color = AppDesignTokens.TextSecondary)
                }
            }
        )
    }

    // Dark ModalBottomSheet: App Language
    if (showLanguageSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showLanguageSheet = false },
            sheetState = sheetState,
            containerColor = AppDesignTokens.CardSurface,
            contentColor = AppDesignTokens.TextPrimary,
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(vertical = 12.dp)
                        .size(width = 36.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(AppDesignTokens.CardBorder)
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.app_language),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppDesignTokens.TextPrimary
                )
                Spacer(modifier = Modifier.height(14.dp))

                val languages = listOf(
                    Triple("en", "English", "English"),
                    Triple("bn", "বাংলা", "Bangla"),
                    Triple("hi", "हिन्दी", "Hindi"),
                    Triple("ur", "اردو", "Urdu"),
                    Triple("ar", "العربية", "Arabic"),
                    Triple("es", "Español", "Spanish")
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AppDesignTokens.PageBg,
                    border = BorderStroke(1.dp, AppDesignTokens.CardBorder)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        languages.forEachIndexed { index, (code, nativeName, subtitle) ->
                            val isSelected = currentLanguageCode.equals(code, ignoreCase = true)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showLanguageSheet = false
                                        onChangeLanguage(code)
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = nativeName,
                                        fontSize = 15.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelected) AppDesignTokens.Primary else AppDesignTokens.TextPrimary
                                    )
                                    if (nativeName != subtitle) {
                                        Text(
                                            text = subtitle,
                                            fontSize = 12.sp,
                                            color = AppDesignTokens.TextMuted
                                        )
                                    }
                                }

                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = AppDesignTokens.Primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (index < languages.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = AppDesignTokens.SubtleDivider)
                            }
                        }
                    }
                }
            }
        }
    }

    // ModalBottomSheet: Appearance (Light / Dark / System)
    if (showAppearanceSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAppearanceSheet = false },
            sheetState = sheetState,
            containerColor = AppDesignTokens.CardSurface,
            contentColor = AppDesignTokens.TextPrimary,
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(vertical = 12.dp)
                        .size(width = 36.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(AppDesignTokens.CardBorder)
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.appearance),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppDesignTokens.TextPrimary
                )
                Spacer(modifier = Modifier.height(14.dp))

                val themeOptions = listOf(
                    Triple("LIGHT", stringResource(id = R.string.theme_light), Icons.Rounded.LightMode),
                    Triple("DARK", stringResource(id = R.string.theme_dark), Icons.Rounded.DarkMode),
                    Triple("SYSTEM", stringResource(id = R.string.theme_system), Icons.Rounded.BrightnessAuto)
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AppDesignTokens.PageBg,
                    border = BorderStroke(1.dp, AppDesignTokens.CardBorder)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        themeOptions.forEachIndexed { index, (modeKey, label, modeIcon) ->
                            val isSelected = currentThemeMode.equals(modeKey, ignoreCase = true)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showAppearanceSheet = false
                                        onChangeThemeMode(modeKey)
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isSelected) AppDesignTokens.PrimaryBg else AppDesignTokens.MutedSurface
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = modeIcon,
                                            contentDescription = null,
                                            tint = if (isSelected) AppDesignTokens.Primary else AppDesignTokens.TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = label,
                                        fontSize = 15.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelected) AppDesignTokens.Primary else AppDesignTokens.TextPrimary
                                    )
                                }

                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = AppDesignTokens.Primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (index < themeOptions.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = AppDesignTokens.SubtleDivider)
                            }
                        }
                    }
                }
            }
        }
    }

    // Dark ModalBottomSheet: Log Auto-Pruning
    if (showPruneSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPruneSheet = false },
            sheetState = sheetState,
            containerColor = AppDesignTokens.CardSurface,
            contentColor = AppDesignTokens.TextPrimary,
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(vertical = 12.dp)
                        .size(width = 36.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(AppDesignTokens.CardBorder)
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.log_auto_pruning),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppDesignTokens.TextPrimary
                )
                Spacer(modifier = Modifier.height(14.dp))

                val intervals = listOf(5, 15, 30, 60, 120, 240, 480, 720)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AppDesignTokens.PageBg,
                    border = BorderStroke(1.dp, AppDesignTokens.CardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        intervals.forEachIndexed { index, minutes ->
                            val isAllowed = allowedIntervals.contains(minutes)
                            val isSelected = pruneIntervalMinutes == minutes
                            val intervalText = SubscriptionUiFormatter.formatIntervalLabel(context, minutes)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showPruneSheet = false
                                        if (isAllowed) {
                                            onPruneIntervalSelected(minutes)
                                        } else {
                                            onOpenSubscription()
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(id = R.string.every_interval_fmt, intervalText),
                                    fontSize = 15.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = when {
                                        !isAllowed -> AppDesignTokens.TextMuted
                                        isSelected -> AppDesignTokens.Primary
                                        else -> AppDesignTokens.TextPrimary
                                    }
                                )

                                if (!isAllowed) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(AppDesignTokens.WarningBg)
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = AppDesignTokens.Warning,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "PRO",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppDesignTokens.Warning,
                                            letterSpacing = 0.5.sp
                                        )
                                    }
                                } else if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = AppDesignTokens.Primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            if (index < intervals.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = AppDesignTokens.SubtleDivider)
                            }
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = AppDesignTokens.PageBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppDesignTokens.PageBg,
                    scrolledContainerColor = AppDesignTokens.PageBg,
                    navigationIconContentColor = AppDesignTokens.TextPrimary,
                    titleContentColor = AppDesignTokens.TextPrimary,
                    actionIconContentColor = AppDesignTokens.TextPrimary
                ),
                title = {
                    Text(
                        text = stringResource(id = R.string.account_and_settings),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppDesignTokens.TextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(id = R.string.back),
                            tint = AppDesignTokens.TextPrimary
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AppDesignTokens.PageBg)
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // 1. ACCOUNT
            SlateSectionHeader(title = "ACCOUNT")
            Spacer(modifier = Modifier.height(8.dp))

            SlateCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(AppDesignTokens.MutedSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = AppDesignTokens.TextSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = parentEmail.ifBlank { stringResource(id = R.string.parent_account_profile) },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppDesignTokens.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                val familyIdCopiedStr = stringResource(id = R.string.family_id_copied)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                            val clip = android.content.ClipData.newPlainText("Family ID", effectiveFamilyId)
                                            clipboard.setPrimaryClip(clip)
                                            android.widget.Toast.makeText(context, familyIdCopiedStr, android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                        .padding(vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "ID: ${truncateAccountId(effectiveFamilyId)}",
                                        fontSize = 12.sp,
                                        color = AppDesignTokens.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy Account ID",
                                        tint = AppDesignTokens.TextMuted,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        val isStatusHealthy = policy.isActive && !policy.isExpired && !policy.isSuspended
                        SlateStatusBadge(
                            text = "$localizedPlanName • $localizedSubStatus",
                            textColor = if (isStatusHealthy) AppDesignTokens.Success else AppDesignTokens.Destructive,
                            backgroundColor = if (isStatusHealthy) AppDesignTokens.SuccessBg else AppDesignTokens.DestructiveBg,
                            leadingDot = true
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(thickness = 1.dp, color = AppDesignTokens.SubtleDivider)
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "৳${policy.monthlyPriceBdt}/mo",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppDesignTokens.TextPrimary
                        )
                        Text(
                            text = "$dailyRemaining / ${policy.dailyRemoteActionQuota} actions left today",
                            fontSize = 12.sp,
                            color = AppDesignTokens.TextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LinearProgressIndicator(
                        progress = { usageProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = if (dailyRemaining == 0) AppDesignTokens.Warning else AppDesignTokens.Primary,
                        trackColor = AppDesignTokens.MutedSurface,
                        strokeCap = StrokeCap.Round,
                        drawStopIndicator = {}
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    val ctaLabel = (if (policy.isExpired) {
                        stringResource(id = R.string.renew_subscription)
                    } else {
                        stringResource(id = R.string.manage_plan_upgrades)
                    }).replace("➔", "").trim()

                    Button(
                        onClick = onOpenSubscription,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppDesignTokens.Primary,
                            contentColor = AppDesignTokens.OnPrimary
                        )
                    ) {
                        Text(
                            text = ctaLabel,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 2. PAIRED DEVICES
            SlateSectionHeader(
                title = "PAIRED DEVICES",
                trailingText = "${devices.size} / ${policy.maxChildDevices}"
            )
            Spacer(modifier = Modifier.height(8.dp))

            SlateCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (devices.isEmpty()) {
                        Text(
                            text = stringResource(id = R.string.no_child_devices),
                            fontSize = 13.sp,
                            color = AppDesignTokens.TextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        devices.forEachIndexed { index, device ->
                            val isSelected = device.deviceId == activeDevice?.deviceId
                            var menuExpanded by remember(device.deviceId) { mutableStateOf(false) }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (!isSelected) {
                                            Modifier.clickable { onSelectDevice(device) }
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(AppDesignTokens.MutedSurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Smartphone,
                                            contentDescription = null,
                                            tint = AppDesignTokens.TextSecondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = device.deviceName.ifBlank { device.model },
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AppDesignTokens.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isSelected) AppDesignTokens.Success else AppDesignTokens.TextMuted)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            val statusLabel = if (isSelected) {
                                                stringResource(id = R.string.active)
                                            } else {
                                                stringResource(id = R.string.select)
                                            }
                                            Text(
                                                text = "$statusLabel • ${device.batteryLevel}% battery",
                                                fontSize = 12.sp,
                                                color = AppDesignTokens.TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                Box {
                                    IconButton(
                                        onClick = { menuExpanded = true },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = "Device options",
                                            tint = AppDesignTokens.TextSecondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = menuExpanded,
                                        onDismissRequest = { menuExpanded = false },
                                        containerColor = AppDesignTokens.MutedSurface,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, AppDesignTokens.CardBorder)
                                    ) {
                                        if (!isSelected) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = stringResource(id = R.string.select),
                                                        color = AppDesignTokens.TextPrimary,
                                                        fontSize = 14.sp
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = AppDesignTokens.Primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    onSelectDevice(device)
                                                }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "Unpair Device",
                                                    color = AppDesignTokens.Destructive,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.LinkOff,
                                                    contentDescription = null,
                                                    tint = AppDesignTokens.Destructive,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                deviceToRemove = device
                                            }
                                        )
                                    }
                                }
                            }

                            if (index < devices.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    thickness = 1.dp,
                                    color = AppDesignTokens.SubtleDivider
                                )
                            }
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = AppDesignTokens.SubtleDivider)

                    Box(modifier = Modifier.padding(14.dp)) {
                        if (!canAddMore) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(AppDesignTokens.WarningBg)
                                    .clickable(onClick = onOpenSubscription)
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = AppDesignTokens.Warning,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Device limit reached (${devices.size}/${policy.maxChildDevices}) · Upgrade",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = AppDesignTokens.Warning,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = AppDesignTokens.Warning,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = onAddDeviceClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AppDesignTokens.CardBorder),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color.Transparent,
                                    contentColor = AppDesignTokens.Primary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Pair New Device",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 3. PREFERENCES
            SlateSectionHeader(title = "PREFERENCES")
            Spacer(modifier = Modifier.height(8.dp))

            SlateCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SlatePreferenceRow(
                        icon = Icons.Rounded.Language,
                        title = stringResource(id = R.string.app_language),
                        trailingValue = currentLanguageDisplay,
                        onClick = { showLanguageSheet = true }
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 1.dp,
                        color = AppDesignTokens.SubtleDivider
                    )

                    SlatePreferenceRow(
                        icon = Icons.Rounded.Schedule,
                        title = stringResource(id = R.string.log_auto_pruning),
                        trailingValue = stringResource(
                            id = R.string.every_interval_fmt,
                            SubscriptionUiFormatter.formatIntervalLabel(context, pruneIntervalMinutes)
                        ),
                        onClick = { showPruneSheet = true }
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 1.dp,
                        color = AppDesignTokens.SubtleDivider
                    )

                    SlatePreferenceRow(
                        icon = Icons.Rounded.Palette,
                        title = stringResource(id = R.string.appearance),
                        trailingValue = currentThemeDisplay,
                        onClick = { showAppearanceSheet = true }
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 1.dp,
                        color = AppDesignTokens.SubtleDivider
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showConfirmPruneDialog = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(AppDesignTokens.MutedSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CleaningServices,
                                contentDescription = null,
                                tint = AppDesignTokens.Primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(id = R.string.prune_old_logs_now),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppDesignTokens.Primary
                            )
                            if (!pruneStatusMessage.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = pruneStatusMessage,
                                    fontSize = 12.sp,
                                    color = AppDesignTokens.Success
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 4. APP
            SlateSectionHeader(title = "APP")
            Spacer(modifier = Modifier.height(8.dp))

            SlateCard(modifier = Modifier.fillMaxWidth()) {
                SlatePreferenceRow(
                    icon = Icons.Rounded.SystemUpdate,
                    iconTint = if (isUpdateAvailable) AppDesignTokens.Warning else AppDesignTokens.TextSecondary,
                    title = if (isUpdateAvailable) {
                        stringResource(id = R.string.install_latest_update)
                    } else {
                        stringResource(id = R.string.check_for_updates)
                    },
                    trailingValue = if (isUpdateAvailable) {
                        stringResource(id = R.string.update_available)
                    } else {
                        "v$installedVersionName ($installedVersionCode)"
                    },
                    trailingValueColor = if (isUpdateAvailable) AppDesignTokens.Warning else AppDesignTokens.TextSecondary,
                    onClick = onCheckOrInstallUpdate
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 5. Log Out & Footer
            Surface(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                color = AppDesignTokens.DestructiveBg,
                border = BorderStroke(1.dp, AppDesignTokens.DestructiveBorder)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = AppDesignTokens.Destructive,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(id = R.string.log_out_parent_account),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppDesignTokens.Destructive
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = stringResource(id = R.string.privacy_disclosure_note),
                fontSize = 12.sp,
                color = AppDesignTokens.TextMuted,
                textAlign = TextAlign.Center,
                lineHeight = 17.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun SlatePreferenceRow(
    icon: ImageVector,
    title: String,
    trailingValue: String,
    onClick: () -> Unit,
    iconTint: Color = AppDesignTokens.TextSecondary,
    trailingValueColor: Color = AppDesignTokens.TextSecondary
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(AppDesignTokens.MutedSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = AppDesignTokens.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = trailingValue,
                fontSize = 13.sp,
                color = trailingValueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = AppDesignTokens.TextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
