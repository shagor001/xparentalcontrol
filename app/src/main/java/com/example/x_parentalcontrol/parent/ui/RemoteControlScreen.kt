package com.example.x_parentalcontrol.parent.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.util.Base64
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CameraFront
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.x_parentalcontrol.core.model.ChildDevice
import com.example.x_parentalcontrol.core.model.RemoteCommand
import com.example.x_parentalcontrol.ui.theme.DarkCardBackground
import com.example.x_parentalcontrol.ui.theme.PrimaryAccent
import com.example.x_parentalcontrol.ui.theme.RefCardBorder
import com.example.x_parentalcontrol.ui.theme.SecondaryAccent
import com.example.x_parentalcontrol.ui.theme.TextPrimary
import com.example.x_parentalcontrol.ui.theme.TextSecondary
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoteControlScreen(
    device: ChildDevice,
    commandHistory: List<RemoteCommand>,
    onSendCommand: (RemoteCommand) -> Unit,
    showBackIcon: Boolean = false,
    showTopBar: Boolean = true,
    onBack: () -> Unit
) {
    if (showTopBar) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("☁️ REMOTE CONTROL — ${device.deviceName.ifBlank { device.model }}") },
                    navigationIcon = {
                        if (showBackIcon) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                RemoteControlContent(
                    device = device,
                    commandHistory = commandHistory,
                    onSendCommand = onSendCommand
                )
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {
            RemoteControlContent(
                device = device,
                commandHistory = commandHistory,
                onSendCommand = onSendCommand
            )
        }
    }
}

@Composable
fun RemoteControlContent(
    device: ChildDevice,
    commandHistory: List<RemoteCommand>,
    onSendCommand: (RemoteCommand) -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) } // 0 = Actions, 1 = Result

    // Audio Action States
    var audioDurationMins by remember { mutableStateOf("1") }

    // Vibrate / Ring States
    var ringSeconds by remember { mutableStateOf("5") }

    // Message Pop-up States
    var popupTitle by remember { mutableStateOf("Parent Notice") }
    var popupMessage by remember { mutableStateOf("") }
    var useVoiceNotice by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header Card Matching Dashboard Header
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Remote Control",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Target: ${device.deviceName.ifBlank { device.model }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Icon(
                    imageVector = Icons.Default.SettingsRemote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        // Glassmorphic Segmented Control Pill Row
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
            border = BorderStroke(1.dp, RefCardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Button(
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedTab == 0) PrimaryAccent else Color.Transparent,
                        contentColor = if (selectedTab == 0) Color.White else TextSecondary
                    )
                ) {
                    Text("📋 Actions", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedTab == 1) PrimaryAccent else Color.Transparent,
                        contentColor = if (selectedTab == 1) Color.White else TextSecondary
                    )
                ) {
                    Text("📄 Result (${commandHistory.size})", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (selectedTab == 0) {
            // TAB 1: COMPACT ORGANIZED REMOTE ACTIONS LIST
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Section A: Dedicated Location Slot
                ActionCard(title = "📍 Get Real-Time Location") {
                    Button(
                        onClick = {
                            onSendCommand(
                                RemoteCommand(
                                    commandId = UUID.randomUUID().toString(),
                                    deviceId = device.deviceId,
                                    action = "GET_LOCATION"
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF708090))
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("GET LOCATION NOW", fontWeight = FontWeight.Bold)
                    }
                }

                // Section B: Instant Camera Controls
                Text("📷 Instant Camera Controls", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactActionButton(
                        title = "Rear + Flash ⚡",
                        icon = Icons.Default.FlashOn,
                        accentColor = Color(0xFFE5A623),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onSendCommand(
                                RemoteCommand(
                                    commandId = UUID.randomUUID().toString(),
                                    deviceId = device.deviceId,
                                    action = "TAKE_PICTURE",
                                    params = mapOf("facing" to "REAR", "flash" to "true")
                                )
                            )
                        }
                    )

                    CompactActionButton(
                        title = "Rear Camera",
                        icon = Icons.Default.CameraAlt,
                        accentColor = PrimaryAccent,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onSendCommand(
                                RemoteCommand(
                                    commandId = UUID.randomUUID().toString(),
                                    deviceId = device.deviceId,
                                    action = "TAKE_PICTURE",
                                    params = mapOf("facing" to "REAR", "flash" to "false")
                                )
                            )
                        }
                    )

                    CompactActionButton(
                        title = "Front Selfie",
                        icon = Icons.Default.CameraFront,
                        accentColor = SecondaryAccent,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onSendCommand(
                                RemoteCommand(
                                    commandId = UUID.randomUUID().toString(),
                                    deviceId = device.deviceId,
                                    action = "TAKE_PICTURE",
                                    params = mapOf("facing" to "FRONT", "flash" to "false")
                                )
                            )
                        }
                    )
                }

                // Section C: Audio & Bell Triggers
                Text("🎙️ Audio & Sound Triggers", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)

                ActionCard(title = "Ambient Audio Recording") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("1", "2", "5").forEach { duration ->
                                FilterChip(
                                    selected = audioDurationMins == duration,
                                    onClick = { audioDurationMins = duration },
                                    label = { Text("${duration}m", fontSize = 12.sp) }
                                )
                            }
                        }

                        Button(
                            onClick = {
                                onSendCommand(
                                    RemoteCommand(
                                        commandId = UUID.randomUUID().toString(),
                                        deviceId = device.deviceId,
                                        action = "RECORD_AUDIO",
                                        params = mapOf("minutes" to audioDurationMins)
                                    )
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC3545))
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Record (${audioDurationMins}m)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                ActionCard(title = "Vibrate & Ring Alert") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = ringSeconds,
                            onValueChange = { ringSeconds = it },
                            placeholder = { Text("Sec", color = TextSecondary) },
                            modifier = Modifier.weight(0.8f),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryAccent,
                                unfocusedBorderColor = Color(0xFF2A364F),
                                focusedContainerColor = DarkCardBackground,
                                unfocusedContainerColor = DarkCardBackground,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            singleLine = true
                        )

                        Button(
                            onClick = {
                                onSendCommand(
                                    RemoteCommand(
                                        commandId = UUID.randomUUID().toString(),
                                        deviceId = device.deviceId,
                                        action = "VIBRATE",
                                        params = mapOf("seconds" to ringSeconds)
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF28A745))
                        ) {
                            Text("Vibrate", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                onSendCommand(
                                    RemoteCommand(
                                        commandId = UUID.randomUUID().toString(),
                                        deviceId = device.deviceId,
                                        action = "RING_PHONE",
                                        params = mapOf("seconds" to ringSeconds)
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFC107))
                        ) {
                            Text("Ring", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Section D: Messages & Stealth Controls
                Text("📢 Messages & Stealth Controls", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)

                ActionCard(title = "Send Pop-Up Notice") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Line 1: Notice Title
                        OutlinedTextField(
                            value = popupTitle,
                            onValueChange = { popupTitle = it },
                            placeholder = { Text("Notice Title (e.g. Parent Alert)", color = TextSecondary) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryAccent,
                                unfocusedBorderColor = Color(0xFF2A364F),
                                focusedContainerColor = DarkCardBackground,
                                unfocusedContainerColor = DarkCardBackground,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            singleLine = true
                        )

                        // Line 2: Notice Message Text
                        OutlinedTextField(
                            value = popupMessage,
                            onValueChange = { popupMessage = it },
                            placeholder = { Text("Notice Message Text...", color = TextSecondary) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryAccent,
                                unfocusedBorderColor = Color(0xFF2A364F),
                                focusedContainerColor = DarkCardBackground,
                                unfocusedContainerColor = DarkCardBackground,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )

                        // TTS Speak Aloud Checkbox Row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            androidx.compose.material3.Checkbox(
                                checked = useVoiceNotice,
                                onCheckedChange = { useVoiceNotice = it }
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "🔊 Speak aloud with Text-to-Speech",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                        }

                        Button(
                            onClick = {
                                if (popupMessage.isNotBlank()) {
                                    onSendCommand(
                                        RemoteCommand(
                                            commandId = UUID.randomUUID().toString(),
                                            deviceId = device.deviceId,
                                            action = "SHOW_POPUP",
                                            params = mapOf("title" to popupTitle, "message" to popupMessage, "useVoice" to "$useVoiceNotice")
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF17A2B8))
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("SEND POP-UP NOTICE", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }

                ActionCard(title = "Stealth Controls") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onSendCommand(
                                    RemoteCommand(
                                        commandId = UUID.randomUUID().toString(),
                                        deviceId = device.deviceId,
                                        action = "HIDE_ICON"
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6C757D))
                        ) {
                            Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Hide App Icon", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                onSendCommand(
                                    RemoteCommand(
                                        commandId = UUID.randomUUID().toString(),
                                        deviceId = device.deviceId,
                                        action = "SHOW_ICON"
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF28A745))
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Show App Icon", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            // TAB 2: COMMAND RESULT HISTORY LIST
            if (commandHistory.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No remote commands sent yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(commandHistory.sortedByDescending { it.timestamp }, key = { it.commandId }) { cmd ->
                        CommandResultCard(command = cmd)
                    }
                }
            }
        }
    }
}

@Composable
fun CompactActionButton(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(72.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
        border = BorderStroke(1.dp, RefCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(accentColor.copy(alpha = 0.2f), shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }
    }
}

@Composable
fun ActionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
        border = BorderStroke(1.dp, RefCardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
fun CommandResultCard(command: RemoteCommand) {
    val dateStr = remember(command.timestamp) {
        SimpleDateFormat("MMM dd, HH:mm:ss", Locale.getDefault()).format(Date(command.timestamp))
    }

    val (statusColor, statusText, icon) = when (command.status.uppercase()) {
        "EXECUTED" -> Triple(Color(0xFF28A745), "EXECUTED", Icons.Default.CheckCircle)
        "FAILED" -> Triple(Color(0xFFDC3545), "FAILED", Icons.Default.Error)
        else -> Triple(Color(0xFFFFC107), "PENDING", Icons.Default.HourglassTop)
    }

    var selectedImageForPreview by remember { mutableStateOf<String?>(null) }
    val capturedBase64 = command.params["capturedPhotoBase64"] ?: ""

    if (selectedImageForPreview != null) {
        Dialog(onDismissRequest = { selectedImageForPreview = null }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val bitmap = remember(selectedImageForPreview) {
                        try {
                            val cleanBase64 = if (selectedImageForPreview!!.contains(",")) {
                                selectedImageForPreview!!.split(",")[1]
                            } else {
                                selectedImageForPreview!!
                            }
                            val bytes = Base64.decode(cleanBase64, Base64.DEFAULT)
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        } catch (e: Exception) {
                            null
                        }
                    }

                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Captured Photo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { selectedImageForPreview = null }) {
                        Text("Close")
                    }
                }
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
        border = BorderStroke(1.dp, RefCardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = icon, contentDescription = null, tint = statusColor, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Badge(
                        containerColor = statusColor,
                        contentColor = Color.White
                    ) {
                        Text(text = statusText, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = command.action,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            if (command.resultMessage.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = command.resultMessage, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }

            if (capturedBase64.isNotBlank()) {
                val bitmap = remember(capturedBase64) {
                    try {
                        val clean = if (capturedBase64.contains(",")) capturedBase64.split(",")[1] else capturedBase64
                        val bytes = Base64.decode(clean, Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    } catch (e: Exception) {
                        null
                    }
                }

                if (bitmap != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clickable { selectedImageForPreview = capturedBase64 },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Captured Photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Badge(
                                containerColor = Color.Black.copy(alpha = 0.7f),
                                contentColor = Color.White,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                            ) {
                                Text("Tap for Fullscreen")
                            }
                        }
                    }
                }
            }

            if (command.action == "RECORD_AUDIO") {
                val audioBase64 = command.params["recordedAudioBase64"] ?: ""
                if (audioBase64.isNotBlank()) {
                    val context = LocalContext.current
                    var isPlayingAudio by remember { mutableStateOf(false) }

                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            isPlayingAudio = true
                            playRemoteAudio(context, audioBase64) {
                                isPlayingAudio = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC3545))
                    ) {
                        Icon(Icons.Default.GraphicEq, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isPlayingAudio) "Playing Audio..." else "▶ Play Ambient Audio")
                    }
                }
            }
        }
    }
}

private fun playRemoteAudio(context: Context, base64Audio: String, onFinished: () -> Unit) {
    try {
        val clean = if (base64Audio.contains(",")) base64Audio.split(",")[1] else base64Audio
        val bytes = Base64.decode(clean, Base64.DEFAULT)
        val tempFile = File.createTempFile("play_remote_audio", ".m4a", context.cacheDir)
        tempFile.writeBytes(bytes)

        val mediaPlayer = MediaPlayer().apply {
            setDataSource(tempFile.absolutePath)
            prepare()
            start()
        }
        mediaPlayer.setOnCompletionListener {
            try { tempFile.delete() } catch (e: Exception) {}
            mediaPlayer.release()
            onFinished()
        }
    } catch (e: Exception) {
        Log.e("RemoteAudioPlay", "Play audio error: ${e.message}")
        onFinished()
    }
}
