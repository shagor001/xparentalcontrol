package com.example.x_parentalcontrol.parent.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.R
import com.example.x_parentalcontrol.core.model.ContactItem
import com.example.x_parentalcontrol.ui.components.GuardianEmptyState
import com.example.x_parentalcontrol.ui.components.GuardianLoadingState
import com.example.x_parentalcontrol.ui.components.GuardianSearchField
import com.example.x_parentalcontrol.ui.components.guardianTopBarColors
import com.example.x_parentalcontrol.ui.theme.CardBorder
import com.example.x_parentalcontrol.ui.theme.DarkBackground
import com.example.x_parentalcontrol.ui.theme.DarkCardBackground
import com.example.x_parentalcontrol.ui.theme.PrimaryAccent
import com.example.x_parentalcontrol.ui.theme.SecondaryAccent
import com.example.x_parentalcontrol.ui.theme.TextPrimary
import com.example.x_parentalcontrol.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsListScreen(
    contacts: List<ContactItem>,
    isLoading: Boolean = false,
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    val filteredContacts = remember(contacts, searchQuery) {
        if (searchQuery.isBlank()) {
            contacts
        } else {
            contacts.filter {
                it.displayName.contains(searchQuery, ignoreCase = true) ||
                    it.phoneNumber.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Scaffold(
        containerColor = DarkBackground,
        topBar = {
            TopAppBar(
                colors = guardianTopBarColors(),
                title = { Text(stringResource(id = R.string.device_contacts_fmt, contacts.size), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(id = R.string.back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GuardianSearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = stringResource(id = R.string.search_contact_phone)
            )

            if (isLoading && filteredContacts.isEmpty()) {
                GuardianLoadingState(
                    title = stringResource(id = R.string.loading_contacts),
                    subtitle = stringResource(id = R.string.loading_contacts_sub),
                    accentColor = Color(0xFF60A5FA),
                    modifier = Modifier.weight(1f)
                )
            } else if (filteredContacts.isEmpty()) {
                GuardianEmptyState(
                    icon = Icons.Default.Contacts,
                    title = stringResource(id = R.string.no_contacts_synced),
                    subtitle = stringResource(id = R.string.no_contacts_synced_sub),
                    accentColor = Color(0xFF60A5FA),
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredContacts, key = { it.contactId }) { contact ->
                        ContactRowItem(contact = contact)
                    }
                }
            }
        }
    }
}

@Composable
fun ContactRowItem(contact: ContactItem) {
    val initialLetter = remember(contact.displayName) {
        contact.displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    }
    val avatarColor = remember(contact.displayName) {
        val palette = listOf(PrimaryAccent, SecondaryAccent, Color(0xFF60A5FA), Color(0xFF10B981), Color(0xFFF59E0B))
        palette[kotlin.math.abs(contact.displayName.hashCode()) % palette.size]
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(avatarColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initialLetter,
                    color = avatarColor,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contact.displayName.ifBlank { stringResource(id = R.string.unnamed_contact) },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = contact.phoneNumber,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}
