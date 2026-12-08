package com.example.x_parentalcontrol.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.SecurityUpdateWarning
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.x_parentalcontrol.R
import com.example.x_parentalcontrol.core.model.AppReleaseConfig
import com.example.x_parentalcontrol.core.update.UpdateUiState
import com.example.x_parentalcontrol.ui.theme.CardBorder
import com.example.x_parentalcontrol.ui.theme.DangerRed
import com.example.x_parentalcontrol.ui.theme.DarkCardBackground
import com.example.x_parentalcontrol.ui.theme.PrimaryAccent
import com.example.x_parentalcontrol.ui.theme.SecondaryAccent
import com.example.x_parentalcontrol.ui.theme.SuccessGreen
import com.example.x_parentalcontrol.ui.theme.SurfaceElevated
import com.example.x_parentalcontrol.ui.theme.TextMuted
import com.example.x_parentalcontrol.ui.theme.TextPrimary
import com.example.x_parentalcontrol.ui.theme.TextSecondary
import com.example.x_parentalcontrol.ui.theme.WarningAmber
import java.util.Locale

@Composable
fun AppUpdateDialog(
    config: AppReleaseConfig,
    currentVersionName: String,
    currentVersionCode: Long,
    isMandatory: Boolean,
    updateState: UpdateUiState,
    onStartUpdate: () -> Unit,
    onGrantInstallPermission: () -> Unit,
    onRetryInstall: () -> Unit,
    onOpenInBrowser: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val accentColor = when {
        updateState is UpdateUiState.Error -> DangerRed
        isMandatory -> WarningAmber
        else -> PrimaryAccent
    }

    Dialog(
        onDismissRequest = {
            if (!isMandatory && updateState !is UpdateUiState.Downloading) {
                onDismiss()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = !isMandatory && updateState !is UpdateUiState.Downloading,
            dismissOnClickOutside = !isMandatory && updateState !is UpdateUiState.Downloading
        )
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = DarkCardBackground,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accentColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (updateState) {
                                is UpdateUiState.Downloading -> Icons.Default.CloudDownload
                                is UpdateUiState.WaitingInstallPermission -> Icons.Default.SecurityUpdateWarning
                                is UpdateUiState.ReadyOrInstalling -> Icons.Default.InstallMobile
                                else -> Icons.Default.SystemUpdate
                            },
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isMandatory) stringResource(R.string.required_app_update) else stringResource(R.string.update_available),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "v$currentVersionName (build $currentVersionCode) -> v${config.latestVersionName} (build ${config.latestVersionCode})",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }

                if (config.releaseNotes.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.whats_new),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SecondaryAccent
                            )
                            Text(
                                text = config.releaseNotes,
                                fontSize = 13.sp,
                                color = TextPrimary,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }

                when (updateState) {
                    is UpdateUiState.Idle -> {
                        Text(
                            text = if (isMandatory) {
                                stringResource(R.string.update_mandatory_desc)
                            } else {
                                stringResource(R.string.update_optional_desc)
                            },
                            fontSize = 12.sp,
                            color = TextSecondary,
                            lineHeight = 17.sp
                        )

                        Button(
                            onClick = onStartUpdate,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = if (isMandatory) Color(0xFF11192C) else Color.White
                            )
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.update_now), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }

                        if (!isMandatory) {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.later), color = TextSecondary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    is UpdateUiState.Downloading -> {
                        val downloadedMb = updateState.downloadedBytes / (1024.0 * 1024.0)
                        val totalMb = if (updateState.totalBytes > 0L) updateState.totalBytes / (1024.0 * 1024.0) else 0.0
                        val pctText = updateState.progress?.let { "${(it * 100).toInt()}%" } ?: stringResource(R.string.downloading_dots)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.downloading_update),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = pctText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryAccent
                                )
                            }

                            if (updateState.progress != null) {
                                LinearProgressIndicator(
                                    progress = { updateState.progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = PrimaryAccent,
                                    trackColor = SurfaceElevated,
                                    strokeCap = StrokeCap.Round
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = PrimaryAccent,
                                    trackColor = SurfaceElevated,
                                    strokeCap = StrokeCap.Round
                                )
                            }

                            Text(
                                text = if (totalMb > 0.0) {
                                    String.format(Locale.US, "%.1f MB / %.1f MB", downloadedMb, totalMb)
                                } else {
                                    String.format(Locale.US, "%.1f MB downloaded", downloadedMb)
                                },
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }
                    }

                    is UpdateUiState.WaitingInstallPermission -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WarningAmber.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.update_permission_desc),
                                fontSize = 12.sp,
                                color = WarningAmber,
                                lineHeight = 17.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        Button(
                            onClick = onGrantInstallPermission,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WarningAmber,
                                contentColor = Color(0xFF11192C)
                            )
                        ) {
                            Icon(Icons.Default.SecurityUpdateWarning, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.allow_app_installs), fontWeight = FontWeight.Bold)
                        }
                    }

                    is UpdateUiState.ReadyOrInstalling -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SuccessGreen.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.update_ready_desc),
                                fontSize = 12.sp,
                                color = SuccessGreen,
                                lineHeight = 17.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        Button(
                            onClick = onRetryInstall,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color(0xFF0A1612))
                        ) {
                            Icon(Icons.Default.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.launch_installer_again), fontWeight = FontWeight.Bold)
                        }

                        if (!isMandatory) {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.close), color = TextSecondary)
                            }
                        }
                    }

                    is UpdateUiState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = DangerRed.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = updateState.message,
                                fontSize = 12.sp,
                                color = DangerRed,
                                lineHeight = 17.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        Button(
                            onClick = onStartUpdate,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent, contentColor = Color.White)
                        ) {
                            Text(stringResource(R.string.retry_download), fontWeight = FontWeight.Bold)
                        }

                        if (updateState.fallbackUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = { onOpenInBrowser(updateState.fallbackUrl) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SecondaryAccent.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = SecondaryAccent)
                            ) {
                                Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.open_link_in_browser), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }

                        if (!isMandatory) {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.later), color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}
