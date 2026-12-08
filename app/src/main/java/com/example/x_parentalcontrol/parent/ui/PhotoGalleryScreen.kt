package com.example.x_parentalcontrol.parent.ui

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.res.stringResource
import com.example.x_parentalcontrol.R
import com.example.x_parentalcontrol.core.model.Family
import com.example.x_parentalcontrol.core.model.PhotoLogItem
import com.example.x_parentalcontrol.core.subscription.EffectiveSubscriptionPolicy
import com.example.x_parentalcontrol.core.subscription.SubscriptionConfig
import com.example.x_parentalcontrol.core.utils.MediaDownloadHelper
import com.example.x_parentalcontrol.ui.components.GuardianEmptyState
import com.example.x_parentalcontrol.ui.components.GuardianFilterChip
import com.example.x_parentalcontrol.ui.components.GuardianLoadingState
import com.example.x_parentalcontrol.ui.components.GuardianScreenHeaderCard
import com.example.x_parentalcontrol.ui.components.GuardianStatusPill
import com.example.x_parentalcontrol.ui.components.guardianTopBarColors
import com.example.x_parentalcontrol.ui.theme.CardBorder
import com.example.x_parentalcontrol.ui.theme.DarkBackground
import com.example.x_parentalcontrol.ui.theme.DarkCardBackground
import com.example.x_parentalcontrol.ui.theme.PrimaryAccent
import com.example.x_parentalcontrol.ui.theme.SurfaceElevated
import com.example.x_parentalcontrol.ui.theme.TextPrimary
import com.example.x_parentalcontrol.ui.theme.TextSecondary
import com.example.x_parentalcontrol.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoGalleryScreen(
    photos: List<PhotoLogItem>,
    isLoading: Boolean = false,
    showBackIcon: Boolean = false,
    showTopBar: Boolean = true,
    family: Family? = null,
    policy: EffectiveSubscriptionPolicy = SubscriptionConfig.resolveEffectivePolicy(family),
    onOpenSubscription: () -> Unit = {},
    onBack: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf("ALL") }
    var selectedPhotoForPreview by remember { mutableStateOf<PhotoLogItem?>(null) }
    var showDownloadLockedDialog by remember { mutableStateOf(false) }

    val filteredPhotos = remember(photos, selectedFilter) {
        when (selectedFilter.uppercase()) {
            "CAMERA" -> photos.filter { it.source.contains("CAMERA", ignoreCase = true) }
            "SCREENSHOT" -> photos.filter { it.source.equals("SCREENSHOT", ignoreCase = true) }
            "DOWNLOAD" -> photos.filter { it.source.equals("DOWNLOAD", ignoreCase = true) }
            else -> photos
        }
    }

    val context = LocalContext.current

    if (selectedPhotoForPreview != null) {
        val photo = selectedPhotoForPreview!!
        val dateStr = SimpleDateFormat("MMM dd, yyyy • HH:mm:ss", Locale.getDefault()).format(Date(photo.timestamp))
        val sizeKb = photo.sizeBytes / 1024

        Dialog(onDismissRequest = { selectedPhotoForPreview = null }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GuardianStatusPill(text = photo.source, color = WarningAmber)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                MediaDownloadHelper.downloadImage(
                                    context = context,
                                    base64Data = photo.photoBase64,
                                    suggestedFileName = photo.fileName.ifBlank { "Photo_${photo.timestamp}.jpg" }
                                )
                            }) {
                                Icon(Icons.Default.Download, contentDescription = "Download Photo", tint = PrimaryAccent)
                            }
                            IconButton(onClick = { selectedPhotoForPreview = null }) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val bitmap = remember(photo.photoBase64) {
                        try {
                            val cleanBase64 = if (photo.photoBase64.contains(",")) {
                                photo.photoBase64.split(",")[1]
                            } else {
                                photo.photoBase64
                            }
                            val bytes = Base64.decode(cleanBase64, Base64.DEFAULT)
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        } catch (_: Exception) {
                            null
                        }
                    }

                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = photo.fileName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(290.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(64.dp), tint = TextSecondary)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (photo.fileName.isNotBlank()) {
                        Text(
                            text = photo.fileName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    if (sizeKb > 0) {
                        Text(
                            text = "$sizeKb KB",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            if (policy.canDownloadHighResPhotos) {
                                MediaDownloadHelper.downloadImage(
                                    context = context,
                                    base64Data = photo.photoBase64,
                                    suggestedFileName = photo.fileName.ifBlank { "Photo_${photo.timestamp}.jpg" }
                                )
                            } else {
                                showDownloadLockedDialog = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (policy.canDownloadHighResPhotos) PrimaryAccent else Color(0xFF25D366),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = if (policy.canDownloadHighResPhotos) Icons.Default.Download else Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (policy.canDownloadHighResPhotos) "Download Photo" else "Download Photo (Upgrade Required) 🔒",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showDownloadLockedDialog) {
        AlertDialog(
            onDismissRequest = { showDownloadLockedDialog = false },
            containerColor = DarkCardBackground,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("High-Res Photo Download Locked 🔒", fontWeight = FontWeight.Bold) },
            text = {
                Text("Full-resolution photo downloads require a Pro or VIP subscription. Upgrade now to download and save unlimited high-res photos to your phone gallery!")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDownloadLockedDialog = false
                        com.example.x_parentalcontrol.core.subscription.WhatsAppOrderHelper.openWhatsAppOrder(
                            context = context,
                            familyId = family?.familyId ?: "DEMO_FAMILY",
                            parentEmail = family?.ownerParentEmail ?: "",
                            planName = "PRO PLAN"
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366), contentColor = Color.White)
                ) {
                    Text("Upgrade via WhatsApp 💬", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDownloadLockedDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showTopBar) {
        Scaffold(
            containerColor = DarkBackground,
            topBar = {
                TopAppBar(
                    colors = guardianTopBarColors(),
                    title = { Text("Photo Gallery & Media", fontWeight = FontWeight.Bold) },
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp)
            ) {
                PhotoGalleryBody(
                    photos = photos,
                    selectedFilter = selectedFilter,
                    onFilterChange = { selectedFilter = it },
                    filteredPhotos = filteredPhotos,
                    isLoading = isLoading,
                    onSelectPhoto = { selectedPhotoForPreview = it }
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            PhotoGalleryBody(
                photos = photos,
                selectedFilter = selectedFilter,
                onFilterChange = { selectedFilter = it },
                filteredPhotos = filteredPhotos,
                isLoading = isLoading,
                onSelectPhoto = { selectedPhotoForPreview = it }
            )
        }
    }
}

@Composable
fun PhotoGalleryBody(
    photos: List<PhotoLogItem>,
    selectedFilter: String,
    onFilterChange: (String) -> Unit,
    filteredPhotos: List<PhotoLogItem>,
    isLoading: Boolean = false,
    onSelectPhoto: (PhotoLogItem) -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GuardianScreenHeaderCard(
            title = stringResource(id = R.string.photo_gallery_header),
            subtitle = "${photos.size} photos & screenshots synced",
            icon = Icons.Default.Image,
            accentColor = WarningAmber,
            trailingBadge = "${filteredPhotos.size} items"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GuardianFilterChip(
                selected = selectedFilter == "ALL",
                onClick = { onFilterChange("ALL") },
                label = stringResource(id = R.string.filter_all_photos),
                accentColor = WarningAmber
            )
            GuardianFilterChip(
                selected = selectedFilter == "CAMERA",
                onClick = { onFilterChange("CAMERA") },
                label = stringResource(id = R.string.filter_camera),
                accentColor = WarningAmber
            )
            GuardianFilterChip(
                selected = selectedFilter == "SCREENSHOT",
                onClick = { onFilterChange("SCREENSHOT") },
                label = stringResource(id = R.string.filter_screenshots),
                accentColor = WarningAmber
            )
            GuardianFilterChip(
                selected = selectedFilter == "DOWNLOAD",
                onClick = { onFilterChange("DOWNLOAD") },
                label = stringResource(id = R.string.filter_downloads),
                accentColor = WarningAmber
            )
        }

        if (isLoading && filteredPhotos.isEmpty()) {
            GuardianLoadingState(
                title = "Loading gallery...",
                subtitle = "Fetching recent photos and screenshots.",
                accentColor = WarningAmber,
                modifier = Modifier.weight(1f)
            )
        } else if (filteredPhotos.isEmpty()) {
            GuardianEmptyState(
                icon = Icons.Default.Image,
                title = "No photos synced",
                subtitle = "Captured photos and screenshots will appear here automatically.",
                accentColor = WarningAmber,
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredPhotos, key = { it.photoId }) { photo ->
                    val bitmap = remember(photo.photoBase64) {
                        try {
                            val cleanBase64 = if (photo.photoBase64.contains(",")) {
                                photo.photoBase64.split(",")[1]
                            } else {
                                photo.photoBase64
                            }
                            val bytes = Base64.decode(cleanBase64, Base64.DEFAULT)
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        } catch (_: Exception) {
                            null
                        }
                    }

                    val dateStr = remember(photo.timestamp) {
                        SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(Date(photo.timestamp))
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectPhoto(photo) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = photo.fileName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .background(SurfaceElevated),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(36.dp), tint = TextSecondary)
                                }
                            }

                            // Top download button
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.65f))
                                    .clickable {
                                        MediaDownloadHelper.downloadImage(
                                            context = context,
                                            base64Data = photo.photoBase64,
                                            suggestedFileName = photo.fileName.ifBlank { "Photo_${photo.timestamp}.jpg" }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = "Download Photo",
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            // Top source pill
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.Black.copy(alpha = 0.65f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = photo.source,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }

                            // Bottom gradient scrim for clear filename/date legibility
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                                        )
                                    )
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = photo.fileName.ifBlank { dateStr },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
