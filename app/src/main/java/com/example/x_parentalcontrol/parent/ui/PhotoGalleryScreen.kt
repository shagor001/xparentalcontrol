package com.example.x_parentalcontrol.parent.ui

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.x_parentalcontrol.core.model.PhotoLogItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoGalleryScreen(
    photos: List<PhotoLogItem>,
    showBackIcon: Boolean = false,
    showTopBar: Boolean = true,
    onBack: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf("ALL") }
    var selectedPhotoForPreview by remember { mutableStateOf<PhotoLogItem?>(null) }

    val filteredPhotos = remember(photos, selectedFilter) {
        when (selectedFilter.uppercase()) {
            "CAMERA" -> photos.filter { it.source.equals("CAMERA", ignoreCase = true) }
            "SCREENSHOT" -> photos.filter { it.source.equals("SCREENSHOT", ignoreCase = true) }
            "DOWNLOAD" -> photos.filter { it.source.equals("DOWNLOAD", ignoreCase = true) }
            else -> photos
        }
    }

    // Full-screen photo preview dialog
    if (selectedPhotoForPreview != null) {
        val photo = selectedPhotoForPreview!!
        val dateStr = SimpleDateFormat("yyyy/MM/dd HH:mm:ss", Locale.getDefault()).format(Date(photo.timestamp))
        val sizeKb = photo.sizeBytes / 1024

        Dialog(onDismissRequest = { selectedPhotoForPreview = null }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val bitmap = remember(photo.photoBase64) {
                        try {
                            val cleanBase64 = if (photo.photoBase64.contains(",")) {
                                photo.photoBase64.split(",")[1]
                            } else {
                                photo.photoBase64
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
                            contentDescription = photo.fileName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(64.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(text = "Source: ${photo.source}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text(text = "Captured: $dateStr", style = MaterialTheme.typography.bodySmall)
                    if (sizeKb > 0) {
                        Text(text = "File Size: ${sizeKb} KB", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    if (showTopBar) {
        Scaffold(
            topBar = {
                TopAppBar(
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                PhotoGalleryBody(
                    photos = photos,
                    selectedFilter = selectedFilter,
                    onFilterChange = { selectedFilter = it },
                    filteredPhotos = filteredPhotos,
                    onSelectPhoto = { selectedPhotoForPreview = it }
                )
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            PhotoGalleryBody(
                photos = photos,
                selectedFilter = selectedFilter,
                onFilterChange = { selectedFilter = it },
                filteredPhotos = filteredPhotos,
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
    onSelectPhoto: (PhotoLogItem) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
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
                        text = "Photo Gallery & Media",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${photos.size} Total Photos & Screenshots",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Icon(
                    imageVector = Icons.Default.Image,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        // Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedFilter == "ALL",
                onClick = { onFilterChange("ALL") },
                label = { Text("All Photos") }
            )
            FilterChip(
                selected = selectedFilter == "CAMERA",
                onClick = { onFilterChange("CAMERA") },
                label = { Text("Camera") }
            )
            FilterChip(
                selected = selectedFilter == "SCREENSHOT",
                onClick = { onFilterChange("SCREENSHOT") },
                label = { Text("Screenshots") }
            )
            FilterChip(
                selected = selectedFilter == "DOWNLOAD",
                onClick = { onFilterChange("DOWNLOAD") },
                label = { Text("Downloads") }
            )
        }

        if (filteredPhotos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No photos or media logs found.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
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
                        } catch (e: Exception) {
                            null
                        }
                    }

                    val dateStr = remember(photo.timestamp) {
                        SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(Date(photo.timestamp))
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectPhoto(photo) },
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                                        .aspectRatio(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(36.dp))
                                }
                            }

                            // Source Badge Overlay
                            Badge(
                                containerColor = Color.Black.copy(alpha = 0.7f),
                                contentColor = Color.White,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                            ) {
                                Text(text = photo.source, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }

                            // Date Badge Overlay
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomStart)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = photo.fileName.ifBlank { dateStr },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
