package com.example.x_parentalcontrol.parent.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.core.model.ChildDevice
import com.example.x_parentalcontrol.core.model.UsageReport
import com.example.x_parentalcontrol.parent.ui.components.WeeklyScreenTimeBarChart
import com.example.x_parentalcontrol.ui.theme.RefBackground
import com.example.x_parentalcontrol.ui.theme.RefCardBackground
import com.example.x_parentalcontrol.ui.theme.RefCardBorder
import com.example.x_parentalcontrol.ui.theme.RefNeonCyan
import com.example.x_parentalcontrol.ui.theme.RefNeonGreen
import com.example.x_parentalcontrol.ui.theme.RefNeonPurple
import com.example.x_parentalcontrol.ui.theme.RefTextPrimary
import com.example.x_parentalcontrol.ui.theme.RefTextSecondary

data class ChatMessage(
    val id: String,
    val text: String,
    val isUser: Boolean,
    val timestamp: String = "2:18 PM",
    val showChart: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NannyAiScreen(
    device: ChildDevice?,
    usageReport: UsageReport?,
    onBack: () -> Unit
) {
    var userPrompt by remember { mutableStateOf("") }
    val messages = remember {
        mutableStateListOf(
            ChatMessage("1", "How much time is my child spending on social apps?", isUser = true, timestamp = "2:18 PM"),
            ChatMessage("2", "She's spent approx 2 to 3 hours on social media apps today (YouTube & WhatsApp).", isUser = false, timestamp = "2:18 PM", showChart = true),
            ChatMessage("3", "What time should I set a limit for a child's phone use?", isUser = true, timestamp = "2:20 PM"),
            ChatMessage("4", "✨ AI Recommendation: A daily screen time limit of 2 hours with Bedtime Schedule active from 9:00 PM to 7:00 AM helps build healthy digital habits.", isUser = false, timestamp = "2:20 PM")
        )
    }

    Scaffold(
        containerColor = RefBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = RefBackground,
                    titleContentColor = RefTextPrimary
                ),
                title = { Text("🤖 NannyAI Assistant", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = RefTextPrimary)
                    }
                }
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RefBackground)
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = userPrompt,
                        onValueChange = { userPrompt = it },
                        placeholder = { Text("Ask NannyAI anything...", color = RefTextSecondary) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RefNeonCyan,
                            unfocusedBorderColor = RefCardBorder,
                            focusedContainerColor = RefCardBackground,
                            unfocusedContainerColor = RefCardBackground,
                            focusedTextColor = RefTextPrimary,
                            unfocusedTextColor = RefTextPrimary
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = {
                            if (userPrompt.isNotBlank()) {
                                val prompt = userPrompt
                                messages.add(ChatMessage("${System.currentTimeMillis()}", prompt, isUser = true))
                                userPrompt = ""

                                val aiResponse = generateNannyAiResponse(prompt, usageReport)
                                messages.add(ChatMessage("${System.currentTimeMillis() + 1}", aiResponse, isUser = false))
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .background(RefNeonGreen, shape = CircleShape)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White)
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                if (msg.isUser) {
                    UserChatBubble(msg = msg)
                } else {
                    AiChatBubble(msg = msg)
                }
            }
        }
    }
}

@Composable
fun UserChatBubble(msg: ChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Card(
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
            colors = CardDefaults.cardColors(containerColor = RefNeonPurple.copy(alpha = 0.8f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(text = msg.text, fontSize = 14.sp, color = Color.White)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = msg.timestamp, fontSize = 10.sp, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.align(Alignment.End))
            }
        }
    }
}

@Composable
fun AiChatBubble(msg: ChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(RefNeonCyan.copy(alpha = 0.2f), shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RefNeonCyan, modifier = Modifier.size(18.dp))
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Card(
                shape = RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
                colors = CardDefaults.cardColors(containerColor = RefCardBackground),
                border = androidx.compose.foundation.BorderStroke(1.dp, RefCardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(text = msg.text, fontSize = 14.sp, color = RefTextPrimary)

                    if (msg.showChart) {
                        Spacer(modifier = Modifier.height(12.dp))
                        WeeklyScreenTimeBarChart(modifier = Modifier.fillMaxWidth())
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = msg.timestamp, fontSize = 10.sp, color = RefTextSecondary, modifier = Modifier.align(Alignment.End))
                }
            }
        }
    }
}

private fun generateNannyAiResponse(prompt: String, usageReport: UsageReport?): String {
    val lower = prompt.lowercase()
    val usedMins = usageReport?.totalForegroundMinutes ?: 105
    return when {
        lower.contains("social") || lower.contains("instagram") || lower.contains("whatsapp") -> {
            "She has spent approximately ${usedMins / 60}h ${usedMins % 60}m on phone activities today."
        }
        lower.contains("limit") || lower.contains("time") -> {
            "✨ Recommendation: Setting a 2-hour daily screen time limit is optimal for healthy habits."
        }
        lower.contains("bedtime") || lower.contains("sleep") || lower.contains("night") -> {
            "✨ Bedtime Recommendation: Enable Bedtime Schedule from 9:00 PM to 7:00 AM to restrict night phone use."
        }
        else -> {
            "✨ NannyAI Insight: Total screen time recorded today is ${usedMins / 60}h ${usedMins % 60}m. All protection services are active."
        }
    }
}
