package com.example.x_parentalcontrol.child.ui

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.R
import com.example.x_parentalcontrol.core.datastore.PreferencesManager
import com.example.x_parentalcontrol.core.firebase.FirebaseAuthRepository
import com.example.x_parentalcontrol.core.firebase.FirestoreRepository
import com.example.x_parentalcontrol.core.i18n.AppLanguageManager
import com.example.x_parentalcontrol.core.language.LocaleHelper
import com.example.x_parentalcontrol.core.model.EnforcementEvent
import com.example.x_parentalcontrol.ui.components.GuardianStatusPill
import com.example.x_parentalcontrol.ui.theme.CardBorder
import com.example.x_parentalcontrol.ui.theme.DangerContainerDark
import com.example.x_parentalcontrol.ui.theme.DangerRed
import com.example.x_parentalcontrol.ui.theme.DarkBackground
import com.example.x_parentalcontrol.ui.theme.DarkCardBackground
import com.example.x_parentalcontrol.ui.theme.PrimaryAccent
import com.example.x_parentalcontrol.ui.theme.SecondaryAccent
import com.example.x_parentalcontrol.ui.theme.SuccessGreen
import com.example.x_parentalcontrol.ui.theme.TextPrimary
import com.example.x_parentalcontrol.ui.theme.TextSecondary
import com.example.x_parentalcontrol.ui.theme.XParentalControlTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BlockedAppOverlayActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        val fastSaved = AppLanguageManager.getSavedLanguageCode(newBase)
        val langCode = fastSaved.ifBlank {
            val prefs = PreferencesManager(newBase)
            kotlinx.coroutines.runBlocking { prefs.appLanguageFlow.first() }
        }
        super.attachBaseContext(LocaleHelper.wrap(newBase, langCode))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        val blockedAppName = intent.getStringExtra("BLOCKED_APP_NAME") ?: "Application"
        val blockReason = intent.getStringExtra("BLOCK_REASON") ?: "APP"
        val activeLang = AppLanguageManager.getActiveLanguageCode(this)
        val overlayDirection = if (AppLanguageManager.isRtl(activeLang)) LayoutDirection.Rtl else LayoutDirection.Ltr

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    navigateHomeAndFinish()
                }
            }
        )

        setContent {
            val scope = rememberCoroutineScope()
            var requestStatus by remember { mutableStateOf<String?>(null) }
            var isSendingRequest by remember { mutableStateOf(false) }

            CompositionLocalProvider(LocalLayoutDirection provides overlayDirection) {
                XParentalControlTheme(darkTheme = true, edgeToEdge = true) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = DarkBackground
                    ) {
                    BlockedAppLockScreen(
                        appName = blockedAppName,
                        blockReason = blockReason,
                        requestStatus = requestStatus,
                        isSendingRequest = isSendingRequest,
                        onRequestExtraTime = {
                            if (isSendingRequest) return@BlockedAppLockScreen
                            isSendingRequest = true
                            scope.launch {
                                val prefs = PreferencesManager(applicationContext)
                                val now = System.currentTimeMillis()
                                val lastReq = prefs.lastTimeRequestAtFlow.first()
                                if ((now - lastReq) < 300_000L) {
                                    requestStatus = getString(R.string.request_already_sent)
                                    isSendingRequest = false
                                    return@launch
                                }
                                val familyId = prefs.familyIdFlow.first()
                                val deviceId = prefs.deviceIdFlow.first()
                                val deviceName = prefs.deviceNameFlow.first().ifBlank { "Child Device" }
                                if (familyId.isNotBlank() && deviceId.isNotBlank()) {
                                    FirebaseAuthRepository().ensureChildAnonymousAuth()
                                    FirestoreRepository().recordEnforcementEvent(
                                        familyId = familyId,
                                        event = EnforcementEvent(
                                            deviceId = deviceId,
                                            timestamp = now,
                                            action = "TIME_REQUEST",
                                            success = true,
                                            message = "$deviceName asked for +15 mins extra time ($blockedAppName)"
                                        )
                                    )
                                    prefs.setLastTimeRequestAt(now)
                                    requestStatus = getString(R.string.request_sent_15m)
                                } else {
                                    requestStatus = getString(R.string.device_not_paired_yet)
                                }
                                isSendingRequest = false
                            }
                        },
                        onEmergencyCall = {
                            val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                                data = Uri.parse("tel:112")
                            }
                            startActivity(dialIntent)
                        },
                        onGoHome = {
                            navigateHomeAndFinish()
                        }
                    )
                }
            }
            }
        }
    }

    private fun navigateHomeAndFinish() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }
}

@Composable
fun BlockedAppLockScreen(
    appName: String,
    blockReason: String = "APP",
    requestStatus: String? = null,
    isSendingRequest: Boolean = false,
    onRequestExtraTime: () -> Unit = {},
    onEmergencyCall: () -> Unit,
    onGoHome: () -> Unit
) {
    val pillText = when (blockReason) {
        "PAUSED" -> stringResource(id = R.string.device_paused_pill)
        "SCHEDULE" -> stringResource(id = R.string.schedule_lock_pill)
        "TIME_LIMIT" -> stringResource(id = R.string.time_limit_reached_pill)
        "WEBSITE" -> stringResource(id = R.string.site_blocked_pill)
        "TAMPER" -> stringResource(id = R.string.settings_locked_pill)
        else -> stringResource(id = R.string.app_restricted_pill)
    }

    val subtitle = when (blockReason) {
        "PAUSED" -> stringResource(id = R.string.blocked_paused_desc)
        "SCHEDULE" -> stringResource(id = R.string.blocked_schedule_desc)
        "TIME_LIMIT" -> stringResource(id = R.string.blocked_time_limit_desc)
        "WEBSITE" -> stringResource(id = R.string.blocked_website_desc)
        "TAMPER" -> stringResource(id = R.string.blocked_tamper_desc)
        else -> stringResource(id = R.string.blocked_app_desc)
    }

    val canRequestExtraTime = blockReason == "TIME_LIMIT" || blockReason == "PAUSED" || blockReason == "SCHEDULE"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        DangerRed.copy(alpha = 0.16f),
                        DarkBackground,
                        DarkBackground
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(DangerContainerDark),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Block,
                        contentDescription = null,
                        modifier = Modifier.size(44.dp),
                        tint = DangerRed
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                GuardianStatusPill(
                    text = pillText,
                    color = DangerRed
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = if (blockReason == "APP") {
                        stringResource(id = R.string.app_is_blocked_fmt, appName)
                    } else {
                        appName
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                if (!requestStatus.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = requestStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = SuccessGreen,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onGoHome,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                ) {
                    Icon(
                        imageVector = Icons.Default.Home,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(id = R.string.return_to_home),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color.White
                    )
                }

                if (canRequestExtraTime) {
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = onRequestExtraTime,
                        enabled = !isSendingRequest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SecondaryAccent.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SecondaryAccent)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreTime,
                            contentDescription = null,
                            tint = SecondaryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isSendingRequest) {
                                stringResource(id = R.string.sending_dots)
                            } else {
                                stringResource(id = R.string.ask_parent_15m)
                            },
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onEmergencyCall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                ) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = null,
                        tint = DangerRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(id = R.string.emergency_call_parent),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}
