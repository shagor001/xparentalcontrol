package com.example.x_parentalcontrol.parent.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.core.model.Family
import com.example.x_parentalcontrol.ui.theme.DarkBackground
import com.example.x_parentalcontrol.ui.theme.DarkCardBackground
import com.example.x_parentalcontrol.ui.theme.PrimaryAccent
import com.example.x_parentalcontrol.ui.theme.RefCardBorder
import com.example.x_parentalcontrol.ui.theme.SecondaryAccent
import com.example.x_parentalcontrol.ui.theme.SuccessGreen
import com.example.x_parentalcontrol.ui.theme.TextPrimary
import com.example.x_parentalcontrol.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemOwnerAdminScreen(
    families: List<Family>,
    onUpdateStatus: (familyId: String, status: String, tier: String) -> Unit,
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") }

    val filteredFamilies = remember(families, searchQuery, selectedFilter) {
        families.filter { fam ->
            val matchesSearch = searchQuery.isBlank() ||
                    fam.ownerParentEmail.contains(searchQuery, ignoreCase = true) ||
                    fam.familyId.contains(searchQuery, ignoreCase = true)

            val matchesFilter = when (selectedFilter) {
                "PENDING" -> fam.accountStatus.contains("PENDING", ignoreCase = true)
                "APPROVED" -> fam.accountStatus.contains("APPROV", ignoreCase = true)
                "SUSPENDED" -> fam.accountStatus.contains("SUSPEND", ignoreCase = true)
                else -> true
            }

            matchesSearch && matchesFilter
        }
    }

    val pendingCount = remember(families) { families.count { it.accountStatus.contains("PENDING", ignoreCase = true) } }
    val approvedCount = remember(families) { families.count { it.accountStatus.contains("APPROV", ignoreCase = true) } }

    Scaffold(
        containerColor = DarkBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkBackground,
                    titleContentColor = TextPrimary
                ),
                title = { Text("👑 System Owner Admin Portal", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            // Metrics Summary Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminStatCard("Total Families", "${families.size}", PrimaryAccent, Modifier.weight(1f))
                AdminStatCard("Pending", "$pendingCount", Color(0xFFFFB74D), Modifier.weight(1f))
                AdminStatCard("Approved", "$approvedCount", SuccessGreen, Modifier.weight(1f))
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search parent email or family ID...", color = TextSecondary) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                shape = RoundedCornerShape(16.dp),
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

            // Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == "ALL",
                    onClick = { selectedFilter = "ALL" },
                    label = { Text("All (${families.size})") }
                )
                FilterChip(
                    selected = selectedFilter == "PENDING",
                    onClick = { selectedFilter = "PENDING" },
                    label = { Text("Pending ($pendingCount)") }
                )
                FilterChip(
                    selected = selectedFilter == "APPROVED",
                    onClick = { selectedFilter = "APPROVED" },
                    label = { Text("Approved ($approvedCount)") }
                )
            }

            if (filteredFamilies.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No parent accounts match the filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredFamilies, key = { it.familyId }) { fam ->
                        ParentAccountAdminRow(
                            family = fam,
                            onApprovePro = { onUpdateStatus(fam.familyId, "APPROVED", "PRO") },
                            onApproveFree = { onUpdateStatus(fam.familyId, "APPROVED", "FREE") },
                            onSuspend = { onUpdateStatus(fam.familyId, "SUSPENDED", fam.subscriptionTier) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ParentAccountAdminRow(
    family: Family,
    onApprovePro: () -> Unit,
    onApproveFree: () -> Unit,
    onSuspend: () -> Unit
) {
    val isApproved = family.accountStatus.contains("APPROV", ignoreCase = true)
    val isPending = family.accountStatus.contains("PENDING", ignoreCase = true)

    val cleanStatus = when {
        isApproved -> "APPROVED"
        isPending -> "PENDING"
        else -> "SUSPENDED"
    }

    val cleanTier = when {
        family.subscriptionTier.contains("FREE", ignoreCase = true) -> "FREE"
        family.subscriptionTier.contains("VIP", ignoreCase = true) -> "VIP"
        else -> "PRO"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
        border = BorderStroke(1.dp, RefCardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Full Width Email & Family ID
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = family.ownerParentEmail.ifBlank { "Parent Account" },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Family ID: ${family.familyId}",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Status & Tier Badges Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Badge(
                    containerColor = when {
                        isApproved -> SuccessGreen.copy(alpha = 0.2f)
                        isPending -> Color(0xFFFFB74D).copy(alpha = 0.2f)
                        else -> Color(0xFFFF5252).copy(alpha = 0.2f)
                    },
                    contentColor = when {
                        isApproved -> SuccessGreen
                        isPending -> Color(0xFFFFB74D)
                        else -> Color(0xFFFF5252)
                    }
                ) {
                    Text(
                        text = "● $cleanStatus",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Badge(
                    containerColor = SecondaryAccent.copy(alpha = 0.2f),
                    contentColor = SecondaryAccent
                ) {
                    Text(
                        text = "👑 $cleanTier TIER",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // One-Tap Action Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onApprovePro,
                    modifier = Modifier.weight(1.2f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                ) {
                    Text("Approve (PRO)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }

                OutlinedButton(
                    onClick = onApproveFree,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Free Tier", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                if (isApproved) {
                    OutlinedButton(
                        onClick = onSuspend,
                        modifier = Modifier.weight(0.9f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF5252))
                    ) {
                        Text("Suspend", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminStatCard(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(64.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
        border = BorderStroke(1.dp, RefCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = color)
            Text(text = title, fontSize = 10.sp, color = TextSecondary)
        }
    }
}
