package com.example.x_parentalcontrol.child.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.core.datastore.PreferencesManager
import com.example.x_parentalcontrol.core.firebase.FirebaseAuthRepository
import com.example.x_parentalcontrol.core.firebase.FirestoreRepository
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val blockedAppName = intent.getStringExtra("BLOCKED_APP_NAME") ?: "Application"
        val blockReason = intent.getStringExtra("BLOCK_REASON") ?: "APP"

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

            XParentalControlTheme {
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
                                    requestStatus = "Request already sent recently. Ask your parent directly or wait a few minutes."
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
                                    requestStatus = "Sent +15 min request to parent!"
                                } else {
                                    requestStatus = "Device not paired yet."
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
        "PAUSED" -> "DEVICE PAUSED"
        "SCHEDULE" -> "SCHEDULE LOCK"
        "TIME_LIMIT" -> "TIME LIMIT REACHED"
        "WEBSITE" -> "SITE BLOCKED"
        "TAMPER" -> "SETTINGS LOCKED"
        else -> "APP RESTRICTED"
    }

    val subtitle = when (blockReason) {
        "PAUSED" -> "This phone is currently paused by your parent. Only emergency calls and parent-approved tools are available."
        "SCHEDULE" -> "Bedtime or School Time schedule is active right now."
        "TIME_LIMIT" -> "Today's screen-time allowance has been used up. You can ask your parent for +15 minutes."
        "WEBSITE" -> "Access to this website or keyword is blocked by Safe Browsing."
        "TAMPER" -> "Changing parental control permissions or uninstalling this app is protected by your parent."
        else -> "Access to this application is currently restricted by X-Parental Control."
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
                    text = if (blockReason == "APP") "$appName is Blocked" else appName,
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
                        text = "Return to Home Screen",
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
                            text = if (isSendingRequest) "Sending..." else "Ask Parent for +15m Time",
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
                        text = "Emergency Call / Parent Contact",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}
