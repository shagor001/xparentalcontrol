package com.example.x_parentalcontrol.parent.ui

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.x_parentalcontrol.R
import com.example.x_parentalcontrol.core.model.Family
import com.example.x_parentalcontrol.core.model.PhotoLogItem
import com.example.x_parentalcontrol.core.subscription.EffectiveSubscriptionPolicy
import com.example.x_parentalcontrol.core.subscription.SubscriptionConfig
import com.example.x_parentalcontrol.core.subscription.WhatsAppOrderHelper
import com.example.x_parentalcontrol.core.utils.MediaDownloadHelper
import com.example.x_parentalcontrol.ui.components.GuardianEmptyState
import com.example.x_parentalcontrol.ui.components.GuardianLoadingState
import com.example.x_parentalcontrol.ui.components.guardianTopBarColors
import com.example.x_parentalcontrol.ui.theme.AppDesignTokens
import com.example.x_parentalcontrol.ui.theme.SlateCard
import com.example.x_parentalcontrol.ui.theme.SlateFilterChip
import com.example.x_parentalcontrol.ui.theme.SlateStatusBadge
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
        val dateStr = SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault()).format(Date(photo.timestamp))
        val sizeKb = photo.sizeBytes / 1024
        val sourceLabel = formatPhotoSourceLabel(photo.source)

        Dialog(onDismissRequest = { selectedPhotoForPreview = null }) {
            SlateCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                cornerRadius = 20.dp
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
                        SlateStatusBadge(
                            text = sourceLabel,
                            textColor = AppDesignTokens.Primary,
                            backgroundColor = AppDesignTokens.PrimaryBg
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                if (policy.canDownloadHighResPhotos) {
                                    MediaDownloadHelper.downloadImage(
                                        context = context,
                                        base64Data = photo.photoBase64,
                                        suggestedFileName = photo.fileName.ifBlank { "Photo_${photo.timestamp}.jpg" }
                                    )
                                } else {
                                    showDownloadLockedDialog = true
                                }
                            }) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Download Photo",
                                    tint = AppDesignTokens.Primary
                                )
                            }
                            IconButton(onClick = { selectedPhotoForPreview = null }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close",
                                    tint = AppDesignTokens.TextSecondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val bitmap = remember(photo.photoBase64) {
                        decodePhotoBitmap(photo.photoBase64)
                    }

                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = sourceLabel,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(290.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AppDesignTokens.PageBg)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AppDesignTokens.MutedSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = null,
                                modifier = Modifier.size(56.dp),
                                tint = AppDesignTokens.TextMuted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = sourceLabel,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppDesignTokens.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (sizeKb > 0) "$dateStr • $sizeKb KB" else dateStr,
                        fontSize = 12.sp,
                        color = AppDesignTokens.TextSecondary
                    )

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
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppDesignTokens.Primary,
                            contentColor = AppDesignTokens.OnPrimary
                        )
                    ) {
                        Icon(
                            imageVector = if (policy.canDownloadHighResPhotos) Icons.Rounded.Download else Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (policy.canDownloadHighResPhotos) {
                                "Download Photo"
                            } else {
                                "Download Photo (Upgrade Required)"
                            },
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }

    if (showDownloadLockedDialog) {
        AlertDialog(
            onDismissRequest = { showDownloadLockedDialog = false },
            containerColor = AppDesignTokens.CardSurface,
            titleContentColor = AppDesignTokens.TextPrimary,
            textContentColor = AppDesignTokens.TextSecondary,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = AppDesignTokens.Warning,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "High-Res Photo Download",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                }
            },
            text = {
                Text(
                    text = "Full-resolution photo downloads require a Pro or VIP subscription. Upgrade now to save high-resolution photos to your gallery.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDownloadLockedDialog = false
                        WhatsAppOrderHelper.openWhatsAppOrder(
                            context = context,
                            familyId = family?.familyId ?: "DEMO_FAMILY",
                            parentEmail = family?.ownerParentEmail ?: "",
                            planName = "PRO PLAN"
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppDesignTokens.Primary,
                        contentColor = AppDesignTokens.OnPrimary
                    )
                ) {
                    Text("Upgrade Plan", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDownloadLockedDialog = false }) {
                    Text(stringResource(id = R.string.cancel), color = AppDesignTokens.TextSecondary)
                }
            }
        )
    }

    if (showTopBar) {
        Scaffold(
            containerColor = AppDesignTokens.PageBg,
            topBar = {
                TopAppBar(
                    colors = guardianTopBarColors(),
                    title = {
                        Text(
                            text = stringResource(id = R.string.photo_gallery_header),
                            fontWeight = FontWeight.Bold,
                            color = AppDesignTokens.TextPrimary
                        )
                    },
                    navigationIcon = {
                        if (showBackIcon) {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(id = R.string.back),
                                    tint = AppDesignTokens.TextPrimary
                                )
                            }
                        }
                    }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AppDesignTokens.PageBg)
                    .padding(padding)
                    .padding(horizontal = 16.dp)
            ) {
                PhotoGalleryBody(
                    photos = photos,
                    selectedFilter = selectedFilter,
                    onFilterChange = { selectedFilter = it },
                    filteredPhotos = filteredPhotos,
                    isLoading = isLoading,
                    onSelectPhoto = { selectedPhotoForPreview = it },
                    showHeader = false,
                    bottomScrollPadding = 24.dp
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AppDesignTokens.PageBg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            PhotoGalleryBody(
                photos = photos,
                selectedFilter = selectedFilter,
                onFilterChange = { selectedFilter = it },
                filteredPhotos = filteredPhotos,
                isLoading = isLoading,
                onSelectPhoto = { selectedPhotoForPreview = it },
                showHeader = true,
                bottomScrollPadding = AppDesignTokens.BottomNavScrollClearance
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
    onSelectPhoto: (PhotoLogItem) -> Unit,
    showHeader: Boolean = true,
    bottomScrollPadding: Dp = AppDesignTokens.BottomNavScrollClearance
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showHeader) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = R.string.photo_gallery_header),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppDesignTokens.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(id = R.string.photos_synced_fmt, photos.size),
                        fontSize = 13.sp,
                        color = AppDesignTokens.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))
                SlateStatusBadge(
                    text = stringResource(id = R.string.items_fmt, filteredPhotos.size),
                    textColor = AppDesignTokens.Primary,
                    backgroundColor = AppDesignTokens.PrimaryBg
                )
            }
        }

        // Unified Dark Filter Pills (#3B82F6 active, #1A2234 inactive)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SlateFilterChip(
                selected = selectedFilter == "ALL",
                onClick = { onFilterChange("ALL") },
                label = stringResource(id = R.string.filter_all_photos)
            )
            SlateFilterChip(
                selected = selectedFilter == "CAMERA",
                onClick = { onFilterChange("CAMERA") },
                label = stringResource(id = R.string.filter_camera)
            )
            SlateFilterChip(
                selected = selectedFilter == "SCREENSHOT",
                onClick = { onFilterChange("SCREENSHOT") },
                label = stringResource(id = R.string.filter_screenshots)
            )
            SlateFilterChip(
                selected = selectedFilter == "DOWNLOAD",
                onClick = { onFilterChange("DOWNLOAD") },
                label = stringResource(id = R.string.filter_downloads)
            )
        }

        if (isLoading && filteredPhotos.isEmpty()) {
            GuardianLoadingState(
                title = stringResource(id = R.string.loading_gallery),
                subtitle = stringResource(id = R.string.loading_gallery_sub),
                accentColor = AppDesignTokens.Primary,
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = bottomScrollPadding)
            )
        } else if (filteredPhotos.isEmpty()) {
            GuardianEmptyState(
                icon = Icons.Rounded.Image,
                title = stringResource(id = R.string.no_photos_synced),
                subtitle = stringResource(id = R.string.no_photos_synced_sub),
                accentColor = AppDesignTokens.Primary,
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = bottomScrollPadding)
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = bottomScrollPadding),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredPhotos, key = { it.photoId }) { photo ->
                    val bitmap = remember(photo.photoBase64) {
                        decodePhotoBitmap(photo.photoBase64)
                    }
                    val shortDate = remember(photo.timestamp) {
                        SimpleDateFormat("MMM dd", Locale.getDefault()).format(Date(photo.timestamp))
                    }
                    val sourceLabel = remember(photo.source) {
                        formatPhotoSourceLabel(photo.source)
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectPhoto(photo) },
                        shape = RoundedCornerShape(12.dp),
                        color = AppDesignTokens.CardSurface,
                        border = BorderStroke(1.dp, AppDesignTokens.CardBorder)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = sourceLabel,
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
                                        .background(AppDesignTokens.MutedSurface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Image,
                                        contentDescription = null,
                                        modifier = Modifier.size(34.dp),
                                        tint = AppDesignTokens.TextMuted
                                    )
                                }
                            }

                            // Translucent top-right download action
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x99090E1A))
                                    .border(1.dp, Color(0x33F8FAFC), CircleShape)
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
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Download Photo",
                                    tint = AppDesignTokens.TextPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            // Subtle bottom dark gradient scrim with human-readable label & short date
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, Color(0xD9090E1A))
                                        )
                                    )
                                    .padding(horizontal = 10.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = "$sourceLabel • $shortDate",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppDesignTokens.TextPrimary,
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

private fun formatPhotoSourceLabel(rawSource: String): String {
    return when (rawSource.trim().uppercase()) {
        "REAR_CAMERA", "BACK_CAMERA" -> "Rear Camera"
        "FRONT_CAMERA" -> "Front Camera"
        "CAMERA" -> "Camera"
        "SCREENSHOT" -> "Screenshot"
        "DOWNLOAD" -> "Download"
        "" -> "Photo"
        else -> rawSource
            .replace('_', ' ')
            .lowercase()
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                word.replaceFirstChar { it.titlecase(Locale.getDefault()) }
            }
    }
}

private fun decodePhotoBitmap(photoBase64: String): android.graphics.Bitmap? {
    return try {
        val cleanBase64 = if (photoBase64.contains(",")) {
            photoBase64.substringAfter(",")
        } else {
            photoBase64
        }
        val bytes = Base64.decode(cleanBase64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}
