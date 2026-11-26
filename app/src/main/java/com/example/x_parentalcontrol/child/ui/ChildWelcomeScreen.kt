package com.example.x_parentalcontrol.child.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun ChildWelcomeScreen(
    onContinueToProvisioning: () -> Unit
) {
    Scaffold(
        bottomBar = {
            Button(
                onClick = onContinueToProvisioning,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text("Understand & Proceed to Setup")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = null,
                modifier = Modifier.padding(top = 24.dp),
                tint = MaterialTheme.colorScheme.primary
            )

            Text(
                text = "Child Device Transparency Disclosure",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 12.dp)
            )

            Text(
                text = "X-Parental Control manages this phone with explicit parent consent to build healthy digital habits.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(24.dp))

            DisclosureCard(
                title = "What your parents can see:",
                description = "• Installed applications list\n• Total daily screen time\n• Time spent on individual apps\n• Device online/offline status"
            )

            Spacer(modifier = Modifier.height(12.dp))

            DisclosureCard(
                title = "What your parents CANNOT see or do:",
                description = "• NO access to private messages or chat content\n• NO secret camera or microphone recording\n• NO access to passwords or photos\n• NO emergency call blocking"
            )

            Spacer(modifier = Modifier.height(12.dp))

            DisclosureCard(
                title = "What controls can be enabled:",
                description = "• Daily screen-time limits\n• App blocking during bedtime or school hours\n• Per-app minute restrictions"
            )
        }
    }
}

@Composable
fun DisclosureCard(title: String, description: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
