package com.example.x_parentalcontrol.admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.core.firebase.AdminFamilyUsageSummary
import com.example.x_parentalcontrol.core.firebase.FirebaseAuthRepository
import com.example.x_parentalcontrol.core.firebase.FirestoreRepository
import com.example.x_parentalcontrol.core.subscription.SubscriptionConfig
import com.example.x_parentalcontrol.parent.ui.SystemOwnerAdminScreen
import com.example.x_parentalcontrol.ui.components.guardianTextFieldColors
import com.example.x_parentalcontrol.ui.theme.CardBorder
import com.example.x_parentalcontrol.ui.theme.DangerRed
import com.example.x_parentalcontrol.ui.theme.DarkBackground
import com.example.x_parentalcontrol.ui.theme.DarkCardBackground
import com.example.x_parentalcontrol.ui.theme.PrimaryAccent
import com.example.x_parentalcontrol.ui.theme.TextPrimary
import com.example.x_parentalcontrol.ui.theme.TextSecondary
import com.example.x_parentalcontrol.ui.theme.XParentalControlTheme
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class SystemAdminActivity : ComponentActivity() {

    private val authRepo = FirebaseAuthRepository()
    private val firestoreRepo = FirestoreRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            XParentalControlTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val scope = rememberCoroutineScope()
                    val currentUser by authRepo.authStateFlow.collectAsState(initial = authRepo.currentUser)

                    var isCheckingClaim by remember { mutableStateOf(false) }
                    var hasAdminClaim by remember { mutableStateOf(false) }
                    var authError by remember { mutableStateOf<String?>(null) }

                    LaunchedEffect(currentUser?.uid) {
                        val user = currentUser
                        if (user == null || user.isAnonymous) {
                            hasAdminClaim = false
                            isCheckingClaim = false
                        } else {
                            isCheckingClaim = true
                            try {
                                val tokenResult = user.getIdToken(true).await()
                                hasAdminClaim = tokenResult.claims["admin"] == true
                                if (!hasAdminClaim) {
                                    authError = "Access denied for ${user.email}. This account does not have administrator privileges."
                                } else {
                                    authError = null
                                }
                            } catch (e: Exception) {
                                hasAdminClaim = false
                                authError = e.localizedMessage ?: "Failed to verify admin token."
                            } finally {
                                isCheckingClaim = false
                            }
                        }
                    }

                    if (!hasAdminClaim) {
                        AdminSignInScreen(
                            signedInEmail = currentUser?.takeUnless { it.isAnonymous }?.email,
                            isLoading = isCheckingClaim,
                            errorMessage = authError,
                            onSignIn = { email, password ->
                                scope.launch {
                                    isCheckingClaim = true
                                    authError = null
                                    val res = authRepo.loginParent(email.trim(), password)
                                    res.onSuccess { user ->
                                        try {
                                            val token = user.getIdToken(true).await()
                                            hasAdminClaim = token.claims["admin"] == true
                                            if (!hasAdminClaim) {
                                                authError = "Access denied. This account does not have administrator privileges."
                                            }
                                        } catch (e: Exception) {
                                            authError = e.localizedMessage
                                        }
                                    }.onFailure { err ->
                                        authError = err.localizedMessage ?: "Admin sign-in failed"
                                    }
                                    isCheckingClaim = false
                                }
                            },
                            onSignOut = {
                                authRepo.logout()
                                hasAdminClaim = false
                                authError = null
                            }
                        )
                    } else {
                        val allFamilies by firestoreRepo.getAllFamiliesFlow().collectAsState(initial = emptyList())
                        val remotePlans by firestoreRepo.getSubscriptionPlansFlow()
                            .collectAsState(initial = SubscriptionConfig.DEFAULT_PLANS)
                        val appReleaseConfig by firestoreRepo.getAppReleaseConfigFlow()
                            .collectAsState(initial = null)
                        var usageByFamily by remember { mutableStateOf<Map<String, AdminFamilyUsageSummary>>(emptyMap()) }
                        var loadingUsageIds by remember { mutableStateOf<Set<String>>(emptySet()) }
                        var deletingFamilyIds by remember { mutableStateOf<Set<String>>(emptySet()) }
                        var statusFeedback by remember { mutableStateOf<String?>(null) }

                        SystemOwnerAdminScreen(
                            families = allFamilies,
                            remotePlans = remotePlans,
                            appReleaseConfig = appReleaseConfig,
                            usageByFamily = usageByFamily,
                            loadingUsageIds = loadingUsageIds,
                            deletingFamilyIds = deletingFamilyIds,
                            adminEmail = currentUser?.email ?: "",
                            statusFeedback = statusFeedback,
                            onDismissFeedback = { statusFeedback = null },
                            onUpdateStatus = { famId, status, tier ->
                                scope.launch {
                                    val res = firestoreRepo.updateFamilyAccountStatus(famId, status, tier)
                                    statusFeedback = res.fold(
                                        onSuccess = { "Updated family $famId -> $status ($tier)." },
                                        onFailure = { "Update failed: ${it.localizedMessage}" }
                                    )
                                }
                            },
                            onUpdateFamilySubscription = { famId, accountStatus, tier, subStatus, startAt, expiresAt, maxDevices, tzId, overrides, resetQuota ->
                                scope.launch {
                                    val res = firestoreRepo.updateFamilySubscription(
                                        familyId = famId,
                                        accountStatus = accountStatus,
                                        subscriptionTier = tier,
                                        subscriptionStatus = subStatus,
                                        subscriptionStartAt = startAt,
                                        subscriptionExpiresAt = expiresAt,
                                        maxChildDevices = maxDevices,
                                        timezoneId = tzId,
                                        customOverrides = overrides,
                                        resetDailyActionCount = resetQuota
                                    )
                                    statusFeedback = res.fold(
                                        onSuccess = { "Saved subscription & overrides for $famId." },
                                        onFailure = { "Failed saving subscription: ${it.localizedMessage}" }
                                    )
                                }
                            },
                            onLoadFamilyUsage = { famId ->
                                scope.launch {
                                    loadingUsageIds = loadingUsageIds + famId
                                    val summary = firestoreRepo.getAdminFamilyUsageSummary(famId)
                                    usageByFamily = usageByFamily + (famId to summary)
                                    loadingUsageIds = loadingUsageIds - famId
                                }
                            },
                            onDeleteFamily = { famId ->
                                scope.launch {
                                    deletingFamilyIds = deletingFamilyIds + famId
                                    val res = firestoreRepo.deleteFamily(famId)
                                    deletingFamilyIds = deletingFamilyIds - famId
                                    res.onSuccess { count ->
                                        usageByFamily = usageByFamily - famId
                                        statusFeedback = "Deleted family $famId ($count Firestore doc(s) removed)."
                                    }.onFailure { err ->
                                        statusFeedback = "Delete failed: ${err.localizedMessage}"
                                    }
                                }
                            },
                            onSavePlanTemplate = { plan ->
                                scope.launch {
                                    val res = firestoreRepo.saveSubscriptionPlan(plan)
                                    statusFeedback = res.fold(
                                        onSuccess = { "Published ${plan.planId} plan changes live to Firestore." },
                                        onFailure = { "Failed saving plan ${plan.planId}: ${it.localizedMessage}" }
                                    )
                                }
                            },
                            onSeedDefaultPlans = {
                                scope.launch {
                                    val res = firestoreRepo.seedDefaultSubscriptionPlans()
                                    statusFeedback = res.fold(
                                        onSuccess = { "Seeded default FREE / PRO / VIP plans in Firestore." },
                                        onFailure = { "Seeding failed: ${it.localizedMessage}" }
                                    )
                                }
                            },
                            onSaveAppReleaseConfig = { config ->
                                scope.launch {
                                    val res = firestoreRepo.saveAppReleaseConfig(config)
                                    statusFeedback = res.fold(
                                        onSuccess = {
                                            if (config.apkUrl.isBlank()) {
                                                "Cleared active app update link."
                                            } else {
                                                "Published v${config.latestVersionName} (build ${config.latestVersionCode}) live!"
                                            }
                                        },
                                        onFailure = { "Failed publishing update: ${it.localizedMessage}" }
                                    )
                                }
                            },
                            onSignOut = {
                                authRepo.logout()
                                hasAdminClaim = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSignInScreen(
    signedInEmail: String?,
    isLoading: Boolean,
    errorMessage: String?,
    onSignIn: (email: String, password: String) -> Unit,
    onSignOut: () -> Unit
) {
    var email by remember { mutableStateOf(signedInEmail ?: "") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    Scaffold(
        containerColor = DarkBackground
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(PrimaryAccent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = null,
                            tint = PrimaryAccent,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "X-Admin Portal",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Authorized administrators only. Sign in with your administrator credentials.",
                            fontSize = 13.sp,
                            color = TextSecondary
                        )
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = DangerRed.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = errorMessage,
                                fontSize = 12.sp,
                                color = DangerRed,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Admin Email") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        colors = guardianTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) {
                                        Icons.Default.VisibilityOff
                                    } else {
                                        Icons.Default.Visibility
                                    },
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                    tint = TextSecondary
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                if (!isLoading && email.isNotBlank() && password.isNotBlank()) {
                                    onSignIn(email, password)
                                }
                            }
                        ),
                        colors = guardianTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            onSignIn(email, password)
                        },
                        enabled = !isLoading && email.isNotBlank() && password.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        } else {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("Sign In", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }

                    if (!signedInEmail.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Text("Sign out ($signedInEmail)", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
