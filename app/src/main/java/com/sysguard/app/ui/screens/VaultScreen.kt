package com.sysguard.app.ui.screens

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.media.MediaPlayer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sysguard.app.data.VaultCategory
import com.sysguard.app.data.VaultItem
import com.sysguard.app.data.VaultStore
import com.sysguard.app.ui.theme.AccentAmber
import com.sysguard.app.ui.theme.AccentCyan
import com.sysguard.app.ui.theme.AccentGreen
import com.sysguard.app.ui.theme.AccentPurple
import com.sysguard.app.ui.theme.AccentRed
import com.sysguard.app.ui.theme.BorderDark
import com.sysguard.app.ui.theme.SurfaceDark
import com.sysguard.app.ui.theme.SurfaceVariantDark
import com.sysguard.app.ui.theme.TextPrimary
import com.sysguard.app.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatVaultSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes.toFloat() / 1024f
    return when {
        kb >= 1024f * 1024f -> String.format(Locale.US, "%.2f GB", kb / (1024f * 1024f))
        kb >= 1024f -> String.format(Locale.US, "%.1f MB", kb / 1024f)
        else -> String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1f))
    }
}

private fun formatMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format(Locale.US, "%d:%02d", min, sec)
}

private fun formatAddedDate(ms: Long): String {
    return try {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
        sdf.format(Date(ms))
    } catch (_: Throwable) {
        ""
    }
}

@Composable
private fun safeViewerTopPadding(): androidx.compose.ui.unit.Dp {
    val insetTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    return if (insetTop > 20.dp) insetTop + 4.dp else 28.dp
}

@Composable
private fun safeViewerBottomPadding(): androidx.compose.ui.unit.Dp {
    val insetBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return if (insetBottom > 60.dp) insetBottom + 16.dp else 64.dp
}

@Composable
fun VaultScreen(
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val allItems by VaultStore.items.collectAsState()
    var selectedCategory by remember { mutableStateOf(VaultCategory.ALL) }
    var saveOriginalPath by remember { mutableStateOf(true) }
    var isGridView by remember { mutableStateOf(true) }

    // Strict in-app viewer states
    var openImageItem by remember { mutableStateOf<VaultItem?>(null) }
    var openVideoItem by remember { mutableStateOf<VaultItem?>(null) }
    var activeAudioItem by remember { mutableStateOf<VaultItem?>(null) } // Docked bottom audio player!
    var openPdfItem by remember { mutableStateOf<VaultItem?>(null) }
    var openTextItem by remember { mutableStateOf<VaultItem?>(null) }
    var openOtherFileItem by remember { mutableStateOf<VaultItem?>(null) }
    var pendingDeleteItem by remember { mutableStateOf<VaultItem?>(null) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmBatchUnhide by remember { mutableStateOf(false) }
    var confirmBatchDelete by remember { mutableStateOf(false) }
    var showCustomExportDialog by remember { mutableStateOf(false) }
    val selectionMode = selectedIds.isNotEmpty()

    val imageCount = remember(allItems) { allItems.count { it.category == VaultCategory.IMAGE } }
    val videoCount = remember(allItems) { allItems.count { it.category == VaultCategory.VIDEO } }
    val fileCount = remember(allItems) { allItems.count { it.category == VaultCategory.FILE } }
    val totalSizeLabel = remember(allItems) { formatVaultSize(allItems.sumOf { it.sizeBytes }) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val (count, note) = VaultStore.hideFromUris(context, uris, saveOriginalPath)
                onMessage("Hidden $count item(s) — $note")
            }
        }
    }

    val filtered = remember(allItems, selectedCategory) {
        val list = if (selectedCategory == VaultCategory.ALL) allItems
        else allItems.filter { it.category == selectedCategory }
        list.sortedByDescending { it.hiddenAtMs }
    }

    val doUnhide: (VaultItem) -> Unit = { item ->
        scope.launch {
            val res = VaultStore.unhideItem(context, item)
            res.onSuccess { loc ->
                if (openImageItem?.id == item.id) openImageItem = null
                if (openVideoItem?.id == item.id) openVideoItem = null
                if (activeAudioItem?.id == item.id) activeAudioItem = null
                if (openPdfItem?.id == item.id) openPdfItem = null
                if (openTextItem?.id == item.id) openTextItem = null
                if (openOtherFileItem?.id == item.id) openOtherFileItem = null
                onMessage("Unhidden → $loc")
            }.onFailure { err -> onMessage("Unhide failed: ${err.message}") }
        }
    }

    val doDeleteConfirmed: (VaultItem) -> Unit = { item ->
        VaultStore.deleteItem(context, item)
        if (openImageItem?.id == item.id) openImageItem = null
        if (openVideoItem?.id == item.id) openVideoItem = null
        if (activeAudioItem?.id == item.id) activeAudioItem = null
        if (openPdfItem?.id == item.id) openPdfItem = null
        if (openTextItem?.id == item.id) openTextItem = null
        if (openOtherFileItem?.id == item.id) openOtherFileItem = null
        onMessage("Deleted ${item.displayName}")
    }

    // Strict in-app routing — files stay inside SysGuard!
    val openItem: (VaultItem) -> Unit = { item ->
        when {
            item.category == VaultCategory.IMAGE -> openImageItem = item
            item.category == VaultCategory.VIDEO -> {
                activeAudioItem = null // pause audio when opening video
                openVideoItem = item
            }
            item.isAudio -> activeAudioItem = item
            item.isPdf -> openPdfItem = item
            item.isTextLike -> openTextItem = item
            else -> openOtherFileItem = item
        }
    }

    // Confirm Delete Dialog
    pendingDeleteItem?.let { target ->
        AlertDialog(
            containerColor = SurfaceDark,
            shape = RoundedCornerShape(16.dp),
            onDismissRequest = { pendingDeleteItem = null },
            title = {
                Text("Delete Permanently?", color = TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "\"${target.displayName}\" will be permanently erased from the encrypted vault.",
                    color = TextSecondary,
                    fontSize = 11.5.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        doDeleteConfirmed(target)
                        pendingDeleteItem = null
                    },
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed)
                ) { Text("Delete", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteItem = null }) {
                    Text("Cancel", color = AccentCyan, fontSize = 11.5.sp)
                }
            }
        )
    }

    // Batch Unhide Confirmation Dialog
    if (confirmBatchUnhide && selectedIds.isNotEmpty()) {
        val targets = allItems.filter { it.id in selectedIds }
        AlertDialog(
            containerColor = SurfaceDark,
            shape = RoundedCornerShape(16.dp),
            onDismissRequest = { confirmBatchUnhide = false },
            title = {
                Text("Unhide ${targets.size} item(s)?", color = TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Selected files will be decrypted and restored to their original folders (or App/.zerocache if Restore path is OFF).",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmBatchUnhide = false
                        selectedIds = emptySet()
                        scope.launch {
                            var okCount = 0
                            targets.forEach { item ->
                                val res = VaultStore.unhideItem(context, item)
                                if (res.isSuccess) okCount++
                            }
                            onMessage("Unhidden $okCount / ${targets.size} item(s)")
                        }
                    },
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text("Unhide (${targets.size})", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmBatchUnhide = false }) {
                    Text("Cancel", color = TextSecondary, fontSize = 11.5.sp)
                }
            }
        )
    }

    // Custom Format Archive Export Dialog (.zip / .pdf / .txt / .html / custom)
    if (showCustomExportDialog && selectedIds.isNotEmpty()) {
        val targets = allItems.filter { it.id in selectedIds }
        var fileName by remember { mutableStateOf("cache_backup") }
        var ext by remember { mutableStateOf("zip") }
        var customTreeUri by remember { mutableStateOf<Uri?>(null) }
        val folderPicker = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocumentTree()
        ) { uri ->
            if (uri != null) {
                customTreeUri = uri
            }
        }
        val selectedFolderLabel = remember(customTreeUri) {
            customTreeUri?.let { uri ->
                val raw = uri.lastPathSegment?.substringAfter(':', "") ?: ""
                raw.trim('/').ifBlank { "Selected folder" }
            } ?: "App/.zerocache"
        }
        val quickExts = listOf("zip", "pdf", "txt", "html", "bin")
        val cleanBase = fileName.trim().ifBlank { "cache_backup" }
        val cleanExt = ext.trim().trimStart('.').ifBlank { "zip" }

        AlertDialog(
            containerColor = SurfaceDark,
            shape = RoundedCornerShape(16.dp),
            onDismissRequest = { showCustomExportDialog = false },
            title = {
                Text(
                    "Export ${targets.size} item(s) as Archive",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Decrypts & packs into a real ZIP archive with any extension you choose. Rename back to .zip anytime to extract.",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                    OutlinedTextField(
                        value = fileName,
                        onValueChange = { fileName = it },
                        label = { Text("File name", fontSize = 10.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentCyan,
                            unfocusedBorderColor = BorderDark,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    OutlinedTextField(
                        value = ext,
                        onValueChange = { ext = it.trimStart('.') },
                        label = { Text("Custom extension (e.g. pdf, txt, html)", fontSize = 10.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentCyan,
                            unfocusedBorderColor = BorderDark,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        quickExts.forEach { q ->
                            val active = cleanExt.equals(q, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) AccentCyan else SurfaceVariantDark)
                                    .clickable { ext = q }
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    ".$q",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else TextSecondary
                                )
                            }
                        }
                    }
                    // Custom output folder picker row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(SurfaceVariantDark.copy(alpha = 0.7f))
                            .border(0.6.dp, BorderDark.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .clickable { folderPicker.launch(null) }
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.FolderOpen,
                            contentDescription = "Choose Folder",
                            tint = AccentCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Output Folder",
                                color = TextSecondary,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                selectedFolderLabel,
                                color = TextPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                        if (customTreeUri != null) {
                            Text(
                                "Reset",
                                color = TextSecondary,
                                fontSize = 9.sp,
                                modifier = Modifier
                                    .clickable { customTreeUri = null }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        } else {
                            Text(
                                "Choose",
                                color = AccentCyan,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        "Output: $selectedFolderLabel/$cleanBase.$cleanExt",
                        color = AccentCyan,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val chosenUri = customTreeUri
                        showCustomExportDialog = false
                        selectedIds = emptySet()
                        scope.launch {
                            val res = VaultStore.exportItemsAsCustomArchive(context, targets, cleanBase, cleanExt, chosenUri)
                            res.onSuccess { path -> onMessage("Saved archive → $path") }
                                .onFailure { err -> onMessage("Export failed: ${err.message}") }
                        }
                    },
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text("Export", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomExportDialog = false }) {
                    Text("Cancel", color = TextSecondary, fontSize = 11.5.sp)
                }
            }
        )
    }

    // Batch Delete Confirmation Dialog
    if (confirmBatchDelete && selectedIds.isNotEmpty()) {
        val targets = allItems.filter { it.id in selectedIds }
        AlertDialog(
            containerColor = SurfaceDark,
            shape = RoundedCornerShape(16.dp),
            onDismissRequest = { confirmBatchDelete = false },
            title = {
                Text("Delete ${targets.size} item(s)?", color = TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Selected encrypted files will be permanently erased from the vault. This cannot be undone.",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmBatchDelete = false
                        selectedIds = emptySet()
                        targets.forEach { item -> doDeleteConfirmed(item) }
                        onMessage("Deleted ${targets.size} item(s)")
                    },
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text("Delete (${targets.size})", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmBatchDelete = false }) {
                    Text("Cancel", color = TextSecondary, fontSize = 11.5.sp)
                }
            }
        )
    }

    // Full-screen Swipeable Media Pager (Horizontal swipe across ALL hidden Images & Videos!)
    val mediaItems = remember(filtered) {
        filtered.filter { it.category == VaultCategory.IMAGE || it.category == VaultCategory.VIDEO }
    }
    val activeMediaItem = openImageItem ?: openVideoItem
    if (activeMediaItem != null && mediaItems.isNotEmpty()) {
        val startIdx = remember(activeMediaItem.id, mediaItems) {
            mediaItems.indexOfFirst { it.id == activeMediaItem.id }.coerceAtLeast(0)
        }
        VaultMediaPagerDialog(
            items = mediaItems,
            initialIndex = startIdx,
            onClose = {
                openImageItem = null
                openVideoItem = null
            },
            onUnhide = { item -> doUnhide(item) },
            onDelete = { item -> pendingDeleteItem = item }
        )
    }

    // In-app PDF Viewer (PdfRenderer)
    openPdfItem?.let { pdf ->
        VaultPdfViewerDialog(
            item = pdf,
            onClose = { openPdfItem = null },
            onUnhide = { doUnhide(pdf) },
            onDelete = { pendingDeleteItem = pdf }
        )
    }

    // In-app Text / Code / JSON / CSV / Log Viewer (pure RAM, never written to disk)
    openTextItem?.let { txt ->
        VaultTextViewerDialog(
            item = txt,
            onClose = { openTextItem = null },
            onUnhide = { doUnhide(txt) },
            onDelete = { pendingDeleteItem = txt }
        )
    }

    // Other binary files info dialog (kept strictly inside app)
    openOtherFileItem?.let { fileItem ->
        VaultGenericFileDialog(
            item = fileItem,
            onClose = { openOtherFileItem = null },
            onUnhide = { doUnhide(fileItem) },
            onDelete = { pendingDeleteItem = fileItem }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp)
        ) {
            Spacer(Modifier.height(4.dp))

            // ULTRA-COMPACT Cupertino Vault Header Card
            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.5.dp, BorderDark.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(Brush.linearGradient(listOf(AccentPurple, AccentCyan))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Lock,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(Modifier.width(7.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    "Private Vault",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    lineHeight = 14.sp
                                )
                                Text(
                                    "AES-256",
                                    fontSize = 7.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AccentGreen,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(AccentGreen.copy(alpha = 0.14f))
                                        .padding(horizontal = 4.dp, vertical = 0.5.dp)
                                )
                            }
                            Text(
                                "$totalSizeLabel • ${allItems.size} item(s) • $imageCount Pic • $videoCount Vid • $fileCount File",
                                fontSize = 9.sp,
                                color = TextSecondary,
                                lineHeight = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        // Outlined Hide button (per request)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, AccentCyan, RoundedCornerShape(8.dp))
                                .background(AccentCyan.copy(alpha = 0.08f))
                                .clickable { picker.launch(arrayOf("*/*")) }
                                .padding(horizontal = 9.dp, vertical = 4.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(13.dp))
                            Text("Hide", color = AccentCyan, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = BorderDark.copy(alpha = 0.45f))

                    // Ultra-slim Restore Path toggle row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Route,
                            contentDescription = null,
                            tint = if (saveOriginalPath) AccentCyan else AccentAmber,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (saveOriginalPath) {
                                "Restore path: Original folder"
                            } else {
                                "Restore path: App/.zerocache"
                            },
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (saveOriginalPath) AccentCyan else AccentAmber,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Switch(
                            checked = saveOriginalPath,
                            onCheckedChange = { saveOriginalPath = it },
                            modifier = Modifier.scale(0.58f),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = AccentCyan,
                                uncheckedTrackColor = SurfaceVariantDark
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // Compact Segmented Filter Bar + Grid/List Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceDark)
                        .border(0.5.dp, BorderDark.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .padding(2.dp)
                ) {
                    VaultCategory.entries.forEach { cat ->
                        val selected = cat == selectedCategory
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selected) SurfaceVariantDark else Color.Transparent)
                                .clickable { selectedCategory = cat }
                                .padding(vertical = 3.5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cat.label,
                                color = if (selected) TextPrimary else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(SurfaceDark)
                        .border(0.5.dp, BorderDark.copy(alpha = 0.4f), RoundedCornerShape(7.dp))
                        .clickable { isGridView = !isGridView },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isGridView) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                        contentDescription = "Toggle grid/list",
                        tint = AccentCyan,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Spacer(Modifier.height(3.dp))

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(SurfaceDark)
                                .border(0.5.dp, BorderDark.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = AccentCyan.copy(alpha = 0.8f), modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "No hidden ${selectedCategory.label.lowercase(Locale.US)} items",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text("Tap + Hide to encrypt locally inside app", fontSize = 10.sp, color = TextSecondary)
                    }
                }
            } else {
                // Selection Action Bar OR Ultra-slim caption bar
                if (selectionMode) {
                    val allFilteredSelected = filtered.isNotEmpty() && filtered.all { it.id in selectedIds }
                    Surface(
                        color = SurfaceDark,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.6.dp, AccentCyan.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "${selectedIds.size} selected",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = AccentCyan,
                                modifier = Modifier.weight(1f)
                            )
                            // Select All / Clear
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(SurfaceVariantDark)
                                    .clickable {
                                        selectedIds = if (allFilteredSelected) emptySet()
                                        else filtered.map { it.id }.toSet()
                                    }
                                    .padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Default.SelectAll, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(12.dp))
                                Text(
                                    if (allFilteredSelected) "Clear" else "All",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary
                                )
                            }
                            // Export as ZIP / Custom Format
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .border(0.8.dp, AccentCyan, RoundedCornerShape(7.dp))
                                    .clickable { showCustomExportDialog = true }
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Text("ZIP+", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = AccentCyan)
                            }
                            // Batch Unhide
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(AccentCyan)
                                    .clickable { confirmBatchUnhide = true }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("Unhide", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                            // Batch Delete
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(AccentRed.copy(alpha = 0.2f))
                                    .clickable { confirmBatchDelete = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete selected", tint = AccentRed, modifier = Modifier.size(13.dp))
                            }
                            // Cancel selection
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(SurfaceVariantDark)
                                    .clickable { selectedIds = emptySet() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Cancel", tint = TextSecondary, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 3.dp, vertical = 1.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${filtered.size} item(s) • hold to select",
                            fontSize = 9.sp,
                            color = TextSecondary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(9.5.dp))
                            Text("In-app isolated", fontSize = 8.5.sp, color = TextSecondary)
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))

                val bottomPad = if (activeAudioItem != null) 86.dp else 10.dp
                if (isGridView && selectedCategory != VaultCategory.FILE) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                        verticalArrangement = Arrangement.spacedBy(2.5.dp),
                        contentPadding = PaddingValues(bottom = bottomPad)
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            val isSel = item.id in selectedIds
                            VaultGridTile(
                                item = item,
                                isPlayingAudio = activeAudioItem?.id == item.id,
                                isSelected = isSel,
                                selectionMode = selectionMode,
                                onClick = {
                                    if (selectionMode) {
                                        selectedIds = if (isSel) selectedIds - item.id else selectedIds + item.id
                                    } else {
                                        openItem(item)
                                    }
                                },
                                onLongClick = {
                                    selectedIds = if (isSel) selectedIds - item.id else selectedIds + item.id
                                }
                            )
                        }
                    }
                } else {
                    Surface(
                        color = SurfaceDark,
                        shape = RoundedCornerShape(11.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.5.dp, BorderDark.copy(alpha = 0.45f), RoundedCornerShape(11.dp))
                    ) {
                        LazyColumn(contentPadding = PaddingValues(bottom = bottomPad)) {
                            itemsIndexed(filtered, key = { _, it -> it.id }) { idx, item ->
                                val isSel = item.id in selectedIds
                                VaultListRow(
                                    item = item,
                                    isPlayingAudio = activeAudioItem?.id == item.id,
                                    isSelected = isSel,
                                    selectionMode = selectionMode,
                                    onOpen = {
                                        if (selectionMode) {
                                            selectedIds = if (isSel) selectedIds - item.id else selectedIds + item.id
                                        } else {
                                            openItem(item)
                                        }
                                    },
                                    onLongClick = {
                                        selectedIds = if (isSel) selectedIds - item.id else selectedIds + item.id
                                    },
                                    onUnhide = { doUnhide(item) },
                                    onDelete = { pendingDeleteItem = item }
                                )
                                if (idx < filtered.lastIndex) {
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = BorderDark.copy(alpha = 0.45f),
                                        modifier = Modifier.padding(start = 50.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Custom Docked Bottom Audio Player (plays strictly inside the Vault!)
        activeAudioItem?.let { audio ->
            DockedAudioPlayerBar(
                item = audio,
                onUnhide = { doUnhide(audio) },
                onDelete = { pendingDeleteItem = audio },
                onClose = { activeAudioItem = null },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VaultGridTile(
    item: VaultItem,
    isPlayingAudio: Boolean,
    isSelected: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val context = LocalContext.current
    var thumb by remember(item.id) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(item.id) {
        if (item.category == VaultCategory.IMAGE || item.category == VaultCategory.VIDEO) {
            thumb = VaultStore.loadThumbnail(context, item, 300)
        }
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(7.dp))
            .background(SurfaceDark)
            .border(
                width = if (isSelected || isPlayingAudio) 2.dp else 0.4.dp,
                color = when {
                    isSelected -> AccentCyan
                    isPlayingAudio -> AccentCyan
                    else -> BorderDark.copy(alpha = 0.35f)
                },
                shape = RoundedCornerShape(7.dp)
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center
    ) {
        if (thumb != null) {
            Image(
                bitmap = thumb!!.asImageBitmap(),
                contentDescription = item.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val (icon, tint) = vaultFileIconAndColor(item)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(5.dp)
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
                Spacer(Modifier.height(3.dp))
                Text(
                    text = item.displayName,
                    fontSize = 8.sp,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 10.sp
                )
            }
        }

        if (item.category == VaultCategory.VIDEO) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.6f))
                    .border(0.7.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }

        if (item.category == VaultCategory.FILE) {
            val ext = item.displayName.substringAfterLast('.', "FILE").uppercase(Locale.US).take(4)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(AccentCyan.copy(alpha = 0.18f))
                    .padding(horizontal = 3.5.dp, vertical = 1.dp)
            ) {
                Text(ext, color = AccentCyan, fontSize = 7.sp, fontWeight = FontWeight.Bold)
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(3.5.dp)
                .size(14.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(8.dp))
        }

        // Multi-select checkmark badge (top-left)
        if (selectionMode || isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) AccentCyan else Color.Black.copy(alpha = 0.5f))
                    .border(1.4.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(Icons.Default.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(12.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VaultListRow(
    item: VaultItem,
    isPlayingAudio: Boolean,
    isSelected: Boolean,
    selectionMode: Boolean,
    onOpen: () -> Unit,
    onLongClick: () -> Unit,
    onUnhide: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var thumb by remember(item.id) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(item.id) {
        if (item.category == VaultCategory.IMAGE || item.category == VaultCategory.VIDEO) {
            thumb = VaultStore.loadThumbnail(context, item, 120)
        }
    }

    val sizeLabel = formatVaultSize(item.sizeBytes)
    val (icon, tint) = vaultFileIconAndColor(item)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                when {
                    isSelected -> AccentCyan.copy(alpha = 0.14f)
                    isPlayingAudio -> AccentCyan.copy(alpha = 0.08f)
                    else -> Color.Transparent
                }
            )
            .combinedClickable(onClick = onOpen, onLongClick = onLongClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectionMode || isSelected) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) AccentCyan else Color.Transparent)
                    .border(1.5.dp, if (isSelected) AccentCyan else TextSecondary.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(Icons.Default.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(12.dp))
                }
            }
            Spacer(Modifier.width(7.dp))
        }
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(SurfaceVariantDark),
            contentAlignment = Alignment.Center
        ) {
            if (thumb != null) {
                Image(
                    bitmap = thumb!!.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }
            if (item.category == VaultCategory.VIDEO) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                item.displayName,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isPlayingAudio) AccentCyan else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 13.sp
            )
            Text(
                text = if (item.savedWithPath && item.originalFolder.isNotBlank()) {
                    "$sizeLabel • ${item.originalFolder}"
                } else {
                    "$sizeLabel • App/.zerocache"
                },
                fontSize = 9.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(5.dp))
        // Outlined Unhide pill
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .border(0.8.dp, AccentCyan.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                .clickable(onClick = onUnhide)
                .padding(horizontal = 6.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Unhide", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = AccentCyan)
        }
        Spacer(Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(AccentRed.copy(alpha = 0.13f))
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = AccentRed, modifier = Modifier.size(13.dp))
        }
    }
}

private fun vaultFileIconAndColor(item: VaultItem) = when {
    item.category == VaultCategory.IMAGE -> Icons.Default.Image to AccentGreen
    item.category == VaultCategory.VIDEO -> Icons.Default.Videocam to AccentPurple
    item.isAudio -> Icons.Default.AudioFile to AccentAmber
    item.isPdf -> Icons.Default.PictureAsPdf to AccentRed
    else -> Icons.Default.Description to AccentCyan
}

/**
 * Custom Docked Bottom Audio Player Bar
 */
@Composable
private fun DockedAudioPlayerBar(
    item: VaultItem,
    onUnhide: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var player by remember(item.id) { mutableStateOf<MediaPlayer?>(null) }
    var tempFile by remember(item.id) { mutableStateOf<File?>(null) }
    var isPlaying by remember(item.id) { mutableStateOf(false) }
    var durationMs by remember(item.id) { mutableIntStateOf(1) }
    var positionMs by remember(item.id) { mutableIntStateOf(0) }
    var loading by remember(item.id) { mutableStateOf(true) }

    LaunchedEffect(item.id) {
        loading = true
        val file = VaultStore.decryptToTempFile(context, item)
        tempFile = file
        if (file != null && file.exists()) {
            try {
                val mp = MediaPlayer().apply {
                    setDataSource(file.absolutePath)
                    prepare()
                    setOnCompletionListener {
                        isPlaying = false
                        positionMs = 0
                    }
                    start()
                }
                player = mp
                durationMs = mp.duration.coerceAtLeast(1)
                isPlaying = true
            } catch (_: Throwable) {
            }
        }
        loading = false
    }

    LaunchedEffect(player, isPlaying) {
        while (player != null && isPlaying) {
            try {
                positionMs = player?.currentPosition ?: 0
            } catch (_: Throwable) {
                break
            }
            delay(250L)
        }
    }

    DisposableEffect(item.id) {
        onDispose {
            try { player?.stop(); player?.release() } catch (_: Throwable) {}
            try { tempFile?.delete() } catch (_: Throwable) {}
            VaultStore.cleanupTempFiles(context)
        }
    }

    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(14.dp),
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(0.8.dp, AccentCyan.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(AccentCyan)
                        .clickable {
                            val mp = player ?: return@clickable
                            if (mp.isPlaying) {
                                mp.pause()
                                isPlaying = false
                            } else {
                                mp.start()
                                isPlaying = true
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (loading) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Icon(
                            if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        item.displayName,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${formatMs(positionMs)} / ${formatMs(durationMs)} • Encrypted Audio",
                        fontSize = 9.sp,
                        color = TextSecondary
                    )
                }
                Icon(
                    Icons.Default.FolderOpen,
                    contentDescription = "Unhide",
                    tint = AccentCyan,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onUnhide)
                        .padding(5.dp)
                )
                Icon(
                    Icons.Default.DeleteOutline,
                    contentDescription = "Delete",
                    tint = AccentRed,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDelete)
                        .padding(5.dp)
                )
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Close",
                    tint = TextSecondary,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClose)
                        .padding(5.dp)
                )
            }
            Slider(
                value = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f),
                onValueChange = { frac ->
                    val target = (frac * durationMs).toInt()
                    positionMs = target
                    try { player?.seekTo(target) } catch (_: Throwable) {}
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp),
                colors = SliderDefaults.colors(
                    thumbColor = AccentCyan,
                    activeTrackColor = AccentCyan,
                    inactiveTrackColor = SurfaceVariantDark
                )
            )
        }
    }
}

/**
 * Full-screen Swipeable Media Pager (HorizontalPager across Images & Videos)
 * Swipe left/right smoothly without returning to the grid.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VaultMediaPagerDialog(
    items: List<VaultItem>,
    initialIndex: Int,
    onClose: () -> Unit,
    onUnhide: (VaultItem) -> Unit,
    onDelete: (VaultItem) -> Unit
) {
    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { items.size })
    var showChrome by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = true)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1
            ) { page ->
                val item = items[page]
                val isCurrent = pagerState.currentPage == page
                if (item.category == VaultCategory.IMAGE) {
                    VaultPagerImagePage(
                        item = item,
                        showChrome = showChrome,
                        onToggleChrome = { showChrome = !showChrome },
                        onClose = onClose,
                        onUnhide = { onUnhide(item) },
                        onDelete = { onDelete(item) },
                        pageLabel = "${page + 1}/${items.size}"
                    )
                } else {
                    VaultPagerVideoPage(
                        item = item,
                        isCurrentPage = isCurrent,
                        showChrome = showChrome,
                        onToggleChrome = { showChrome = !showChrome },
                        onClose = onClose,
                        onUnhide = { onUnhide(item) },
                        onDelete = { onDelete(item) },
                        pageLabel = "${page + 1}/${items.size}"
                    )
                }
            }
        }
    }
}

@Composable
private fun VaultPagerImagePage(
    item: VaultItem,
    showChrome: Boolean,
    onToggleChrome: () -> Unit,
    onClose: () -> Unit,
    onUnhide: () -> Unit,
    onDelete: () -> Unit,
    pageLabel: String
) {
    val context = LocalContext.current
    var bitmap by remember(item.id) { mutableStateOf<Bitmap?>(null) }
    var loading by remember { mutableStateOf(true) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(item.id) {
        loading = true
        bitmap = VaultStore.loadFullBitmap(context, item)
        loading = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(item.id) {
                detectTapGestures(
                    onTap = { onToggleChrome() },
                    onDoubleTap = {
                        if (scale > 1.2f) {
                            scale = 1f; offsetX = 0f; offsetY = 0f
                        } else {
                            scale = 2.5f
                        }
                    }
                )
            }
    ) {
        if (loading) {
            CircularProgressIndicator(color = AccentCyan, modifier = Modifier.align(Alignment.Center))
        } else if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = item.displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (scale > 1.05f) {
                            Modifier.pointerInput(item.id) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    scale = (scale * zoom).coerceIn(1f, 5f)
                                    if (scale > 1f) {
                                        offsetX += pan.x
                                        offsetY += pan.y
                                    } else {
                                        offsetX = 0f; offsetY = 0f
                                    }
                                }
                            }
                        } else Modifier
                    )
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offsetX,
                        translationY = offsetY
                    )
            )
        } else {
            Text("Could not decrypt image", color = Color.White, modifier = Modifier.align(Alignment.Center))
        }

        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            ViewerTopBar(
                title = item.displayName,
                badge = buildString {
                    append("$pageLabel • ")
                    if (bitmap != null) append("${bitmap!!.width}×${bitmap!!.height} • ")
                    append(formatVaultSize(item.sizeBytes))
                    val dt = formatAddedDate(item.hiddenAtMs)
                    if (dt.isNotBlank()) append(" • Added $dt")
                },
                onClose = onClose,
                onUnhide = onUnhide,
                restorePathLabel = if (item.savedWithPath && item.originalFolder.isNotBlank()) {
                    item.originalFolder
                } else {
                    "App/.zerocache"
                }
            )
        }

        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            ViewerBottomBar(
                subtitle = if (item.savedWithPath && item.originalFolder.isNotBlank()) {
                    "Restore path: ${item.originalFolder}"
                } else {
                    "Restore path: App/.zerocache"
                },
                onDelete = onDelete
            )
        }
    }
}

@Composable
private fun VaultPagerVideoPage(
    item: VaultItem,
    isCurrentPage: Boolean,
    showChrome: Boolean,
    onToggleChrome: () -> Unit,
    onClose: () -> Unit,
    onUnhide: () -> Unit,
    onDelete: () -> Unit,
    pageLabel: String
) {
    val context = LocalContext.current
    var tempFile by remember(item.id) { mutableStateOf<File?>(null) }
    var loading by remember { mutableStateOf(true) }
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var speedIdx by remember { mutableIntStateOf(1) }
    val speeds = remember { listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f) }
    val speedLabels = remember { listOf("0.5×", "1×", "1.25×", "1.5×", "2×") }
    var durationMs by remember { mutableIntStateOf(1) }
    var positionMs by remember { mutableIntStateOf(0) }

    LaunchedEffect(item.id) {
        loading = true
        tempFile = VaultStore.decryptToTempFile(context, item)
        loading = false
    }

    LaunchedEffect(isCurrentPage, videoViewRef) {
        if (!isCurrentPage) {
            try {
                if (videoViewRef?.isPlaying == true) {
                    videoViewRef?.pause()
                    isPlaying = false
                }
            } catch (_: Throwable) {}
        }
    }

    LaunchedEffect(isPlaying, videoViewRef) {
        while (isPlaying && videoViewRef != null) {
            try {
                positionMs = videoViewRef?.currentPosition ?: 0
            } catch (_: Throwable) {
                break
            }
            delay(250L)
        }
    }

    DisposableEffect(item.id) {
        onDispose {
            try { videoViewRef?.stopPlayback() } catch (_: Throwable) {}
            try { tempFile?.delete() } catch (_: Throwable) {}
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(item.id) {
                detectTapGestures(onTap = { onToggleChrome() })
            }
    ) {
        if (loading) {
            CircularProgressIndicator(color = AccentCyan, modifier = Modifier.align(Alignment.Center))
        } else if (tempFile != null && tempFile!!.exists()) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setVideoPath(tempFile!!.absolutePath)
                        setOnPreparedListener { mp ->
                            mediaPlayerRef = mp
                            durationMs = mp.duration.coerceAtLeast(1)
                            mp.isLooping = false
                            if (isCurrentPage) {
                                start()
                                isPlaying = true
                            }
                        }
                        setOnCompletionListener {
                            isPlaying = false
                            positionMs = durationMs
                        }
                        videoViewRef = this
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
                    .clickable { onToggleChrome() }
            )
        } else {
            Text("Could not decrypt video", color = Color.White, modifier = Modifier.align(Alignment.Center))
        }

        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            ViewerTopBar(
                title = item.displayName,
                badge = buildString {
                    append("$pageLabel • ")
                    append(formatVaultSize(item.sizeBytes))
                    val dt = formatAddedDate(item.hiddenAtMs)
                    if (dt.isNotBlank()) append(" • Added $dt")
                },
                onClose = onClose,
                onUnhide = onUnhide,
                restorePathLabel = if (item.savedWithPath && item.originalFolder.isNotBlank()) {
                    item.originalFolder
                } else {
                    "App/.zerocache"
                }
            )
        }

        val videoBottomPad = safeViewerBottomPadding()
        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 12.dp, end = 12.dp, bottom = videoBottomPad)
        ) {
            Surface(
                color = Color(0xE6141416),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.6.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(formatMs(positionMs), color = Color.White.copy(alpha = 0.85f), fontSize = 9.5.sp, fontWeight = FontWeight.Medium)
                        Slider(
                            value = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f),
                            onValueChange = { frac ->
                                val target = (frac * durationMs).toInt()
                                positionMs = target
                                try { videoViewRef?.seekTo(target) } catch (_: Throwable) {}
                            },
                            modifier = Modifier.weight(1f).height(22.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = AccentCyan,
                                activeTrackColor = AccentCyan,
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                            )
                        )
                        Text(formatMs(durationMs), color = Color.White.copy(alpha = 0.85f), fontSize = 9.5.sp, fontWeight = FontWeight.Medium)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(AccentCyan)
                                    .clickable {
                                        val vv = videoViewRef ?: return@clickable
                                        if (vv.isPlaying) { vv.pause(); isPlaying = false }
                                        else { vv.start(); isPlaying = true }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Play/Pause",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .clickable {
                                        isMuted = !isMuted
                                        val vol = if (isMuted) 0f else 1f
                                        try { mediaPlayerRef?.setVolume(vol, vol) } catch (_: Throwable) {}
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                    contentDescription = "Mute",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (speedIdx == 1) Color.White.copy(alpha = 0.12f) else AccentCyan.copy(alpha = 0.28f))
                                    .clickable {
                                        speedIdx = (speedIdx + 1) % speeds.size
                                        try {
                                            mediaPlayerRef?.let { mp ->
                                                mp.playbackParams = mp.playbackParams.setSpeed(speeds[speedIdx])
                                            }
                                        } catch (_: Throwable) {}
                                    }
                                    .padding(horizontal = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    speedLabels[speedIdx],
                                    color = if (speedIdx == 1) Color.White else AccentCyan,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(AccentRed.copy(alpha = 0.22f))
                                .border(0.7.dp, AccentRed.copy(alpha = 0.7f), CircleShape)
                                .clickable(onClick = onDelete),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = AccentRed, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-screen Accurate Fit Image Viewer (edge-to-edge fit + pinch/zoom + double-tap zoom)
 */
@Composable
private fun VaultImageViewerDialog(
    item: VaultItem,
    onClose: () -> Unit,
    onUnhide: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var bitmap by remember(item.id) { mutableStateOf<Bitmap?>(null) }
    var loading by remember { mutableStateOf(true) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var showChrome by remember { mutableStateOf(false) }

    LaunchedEffect(item.id) {
        loading = true
        bitmap = VaultStore.loadFullBitmap(context, item)
        loading = false
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = true)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { showChrome = !showChrome },
                        onDoubleTap = {
                            if (scale > 1.2f) {
                                scale = 1f
                                offsetX = 0f
                                offsetY = 0f
                            } else {
                                scale = 2.5f
                            }
                        }
                    )
                }
        ) {
            if (loading) {
                CircularProgressIndicator(color = AccentCyan, modifier = Modifier.align(Alignment.Center))
            } else if (bitmap != null) {
                Image(
                    bitmap = bitmap!!.asImageBitmap(),
                    contentDescription = item.displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 5f)
                                if (scale > 1f) {
                                    offsetX += pan.x
                                    offsetY += pan.y
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            }
                        }
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offsetX,
                            translationY = offsetY
                        )
                )
            } else {
                Text("Could not decrypt image", color = Color.White, modifier = Modifier.align(Alignment.Center))
            }

            AnimatedVisibility(
                visible = showChrome,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                ViewerTopBar(
                    title = item.displayName,
                    badge = buildString {
                        if (bitmap != null) append("${bitmap!!.width}×${bitmap!!.height} • ")
                        append(formatVaultSize(item.sizeBytes))
                        val dt = formatAddedDate(item.hiddenAtMs)
                        if (dt.isNotBlank()) append(" • Added $dt")
                    },
                    onClose = onClose,
                    onUnhide = onUnhide,
                    restorePathLabel = if (item.savedWithPath && item.originalFolder.isNotBlank()) {
                        item.originalFolder
                    } else {
                        "App/.zerocache"
                    }
                )
            }

            AnimatedVisibility(
                visible = showChrome,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                ViewerBottomBar(
                    subtitle = if (item.savedWithPath && item.originalFolder.isNotBlank()) {
                        "Restore path: ${item.originalFolder}"
                    } else {
                        "Restore path: App/.zerocache"
                    },
                    onDelete = onDelete
                )
            }
        }
    }
}

/**
 * Custom-Designed Video Player with Docked Bottom Playback Bar
 */
@Composable
private fun VaultVideoPlayerDialog(
    item: VaultItem,
    onClose: () -> Unit,
    onUnhide: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var tempFile by remember(item.id) { mutableStateOf<File?>(null) }
    var loading by remember { mutableStateOf(true) }
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var speedIdx by remember { mutableIntStateOf(1) } // 1 -> 1.0x
    val speeds = remember { listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f) }
    val speedLabels = remember { listOf("0.5×", "1×", "1.25×", "1.5×", "2×") }
    var durationMs by remember { mutableIntStateOf(1) }
    var positionMs by remember { mutableIntStateOf(0) }
    var showChrome by remember { mutableStateOf(false) }

    LaunchedEffect(item.id) {
        loading = true
        tempFile = VaultStore.decryptToTempFile(context, item)
        loading = false
    }

    LaunchedEffect(isPlaying, videoViewRef) {
        while (isPlaying && videoViewRef != null) {
            try {
                positionMs = videoViewRef?.currentPosition ?: 0
            } catch (_: Throwable) {
                break
            }
            delay(250L)
        }
    }

    DisposableEffect(item.id) {
        onDispose {
            try { videoViewRef?.stopPlayback() } catch (_: Throwable) {}
            try { tempFile?.delete() } catch (_: Throwable) {}
            VaultStore.cleanupTempFiles(context)
        }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = true)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { showChrome = !showChrome })
                }
        ) {
            if (loading) {
                CircularProgressIndicator(color = AccentCyan, modifier = Modifier.align(Alignment.Center))
            } else if (tempFile != null && tempFile!!.exists()) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setVideoPath(tempFile!!.absolutePath)
                            setOnPreparedListener { mp ->
                                mediaPlayerRef = mp
                                durationMs = mp.duration.coerceAtLeast(1)
                                mp.isLooping = false
                                start()
                                isPlaying = true
                            }
                            setOnCompletionListener {
                                isPlaying = false
                                positionMs = durationMs
                                showChrome = true
                            }
                            videoViewRef = this
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center)
                        .clickable { showChrome = !showChrome }
                )
            } else {
                Text("Could not decrypt video", color = Color.White, modifier = Modifier.align(Alignment.Center))
            }

            AnimatedVisibility(
                visible = showChrome,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                ViewerTopBar(
                    title = item.displayName,
                    badge = buildString {
                        append(formatVaultSize(item.sizeBytes))
                        val dt = formatAddedDate(item.hiddenAtMs)
                        if (dt.isNotBlank()) append(" • Added $dt")
                    },
                    onClose = onClose,
                    onUnhide = onUnhide,
                    restorePathLabel = if (item.savedWithPath && item.originalFolder.isNotBlank()) {
                        item.originalFolder
                    } else {
                        "App/.zerocache"
                    }
                )
            }

            // Custom Floating Bottom Controller Card (guaranteed above nav bar on Android 15 Dialog)
            val videoBottomPad = safeViewerBottomPadding()
            AnimatedVisibility(
                visible = showChrome,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 12.dp, end = 12.dp, bottom = videoBottomPad)
            ) {
                Surface(
                    color = Color(0xE6141416),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.6.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        // Slim Scrubber + Times
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                formatMs(positionMs),
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Slider(
                                value = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f),
                                onValueChange = { frac ->
                                    val target = (frac * durationMs).toInt()
                                    positionMs = target
                                    try { videoViewRef?.seekTo(target) } catch (_: Throwable) {}
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(22.dp),
                                colors = SliderDefaults.colors(
                                    thumbColor = AccentCyan,
                                    activeTrackColor = AccentCyan,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                                )
                            )
                            Text(
                                formatMs(durationMs),
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(Modifier.height(6.dp))

                        // Compact single-row controller: Mute | Play/Pause | Speed | Unhide icon | Delete icon
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(AccentCyan)
                                        .clickable {
                                            val vv = videoViewRef ?: return@clickable
                                            if (vv.isPlaying) {
                                                vv.pause()
                                                isPlaying = false
                                            } else {
                                                vv.start()
                                                isPlaying = true
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Play/Pause",
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .clickable {
                                            isMuted = !isMuted
                                            val vol = if (isMuted) 0f else 1f
                                            try { mediaPlayerRef?.setVolume(vol, vol) } catch (_: Throwable) {}
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                        contentDescription = "Mute",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                // Speed cycle chip (0.5x / 1x / 1.25x / 1.5x / 2x)
                                Box(
                                    modifier = Modifier
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (speedIdx == 1) Color.White.copy(alpha = 0.12f)
                                            else AccentCyan.copy(alpha = 0.28f)
                                        )
                                        .clickable {
                                            speedIdx = (speedIdx + 1) % speeds.size
                                            val targetSpeed = speeds[speedIdx]
                                            try {
                                                mediaPlayerRef?.let { mp ->
                                                    mp.playbackParams = mp.playbackParams.setSpeed(targetSpeed)
                                                }
                                            } catch (_: Throwable) {}
                                        }
                                        .padding(horizontal = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        speedLabels[speedIdx],
                                        color = if (speedIdx == 1) Color.White else AccentCyan,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Delete icon only (Unhide moved to top More menu with confirmation)
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(AccentRed.copy(alpha = 0.22f))
                                    .border(0.7.dp, AccentRed.copy(alpha = 0.7f), CircleShape)
                                    .clickable(onClick = onDelete),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = "Delete",
                                    tint = AccentRed,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Strict In-App PDF Viewer using Android PdfRenderer (auto-wipes temp file on close)
 */
@Composable
private fun VaultPdfViewerDialog(
    item: VaultItem,
    onClose: () -> Unit,
    onUnhide: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var tempFile by remember(item.id) { mutableStateOf<File?>(null) }
    var pfd by remember(item.id) { mutableStateOf<ParcelFileDescriptor?>(null) }
    var renderer by remember(item.id) { mutableStateOf<PdfRenderer?>(null) }
    var pageCount by remember(item.id) { mutableIntStateOf(0) }
    var pageIndex by remember(item.id) { mutableIntStateOf(0) }
    var pageBitmap by remember(item.id) { mutableStateOf<Bitmap?>(null) }
    var loading by remember { mutableStateOf(true) }
    var scale by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(item.id) {
        loading = true
        val file = VaultStore.decryptToTempFile(context, item)
        tempFile = file
        if (file != null && file.exists()) {
            try {
                val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                val r = PdfRenderer(fd)
                pfd = fd
                renderer = r
                pageCount = r.pageCount
                pageIndex = 0
            } catch (_: Throwable) {
            }
        }
        loading = false
    }

    LaunchedEffect(renderer, pageIndex) {
        val r = renderer ?: return@LaunchedEffect
        if (pageCount <= 0) return@LaunchedEffect
        pageBitmap = withContext(Dispatchers.IO) {
            try {
                r.openPage(pageIndex).use { page ->
                    val targetW = (page.width * 2).coerceIn(600, 1800)
                    val targetH = (page.height * (targetW.toFloat() / page.width)).toInt().coerceAtLeast(1)
                    val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                }
            } catch (_: Throwable) {
                null
            }
        }
    }

    DisposableEffect(item.id) {
        onDispose {
            try { renderer?.close() } catch (_: Throwable) {}
            try { pfd?.close() } catch (_: Throwable) {}
            try { tempFile?.delete() } catch (_: Throwable) {}
            VaultStore.cleanupTempFiles(context)
        }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = true)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF141416))
        ) {
            if (loading) {
                CircularProgressIndicator(color = AccentCyan, modifier = Modifier.align(Alignment.Center))
            } else if (pageBitmap != null) {
                Image(
                    bitmap = pageBitmap!!.asImageBitmap(),
                    contentDescription = "PDF page ${pageIndex + 1}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 56.dp, bottom = 112.dp, start = 8.dp, end = 8.dp)
                        .pointerInput(Unit) {
                            detectTransformGestures { _, _, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 4f)
                            }
                        }
                        .graphicsLayer(scaleX = scale, scaleY = scale)
                )
            } else {
                Text("Could not render PDF", color = Color.White, modifier = Modifier.align(Alignment.Center))
            }

            ViewerTopBar(
                title = item.displayName,
                badge = buildString {
                    if (pageCount > 0) append("Page ${pageIndex + 1}/$pageCount • ")
                    val dt = formatAddedDate(item.hiddenAtMs)
                    if (dt.isNotBlank()) append("Added $dt") else append("PDF Document")
                },
                onClose = onClose,
                modifier = Modifier.align(Alignment.TopCenter)
            )

            // Bottom PDF navigation + Unhide/Delete bar
            val pdfBottomPad = safeViewerBottomPadding()
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.88f))
                    .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = pdfBottomPad)
            ) {
                if (pageCount > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = if (pageIndex > 0) 0.16f else 0.05f))
                                .clickable(enabled = pageIndex > 0) {
                                    scale = 1f
                                    pageIndex--
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Filled.NavigateBefore, contentDescription = "Prev", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(16.dp))
                        Text("${pageIndex + 1} / $pageCount", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(16.dp))
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = if (pageIndex < pageCount - 1) 0.16f else 0.05f))
                                .clickable(enabled = pageIndex < pageCount - 1) {
                                    scale = 1f
                                    pageIndex++
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onUnhide,
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp),
                        shape = RoundedCornerShape(9.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Unhide", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onDelete,
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp),
                        shape = RoundedCornerShape(9.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Delete", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/**
 * Pure In-RAM Text / Code / JSON / CSV / Log Viewer (never written to disk!)
 */
@Composable
private fun VaultTextViewerDialog(
    item: VaultItem,
    onClose: () -> Unit,
    onUnhide: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var text by remember(item.id) { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(item.id) {
        loading = true
        text = VaultStore.readTextContent(context, item)
        loading = false
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(SurfaceDark)
        ) {
            ViewerTopBar(
                title = item.displayName,
                badge = buildString {
                    append(formatVaultSize(item.sizeBytes))
                    val dt = formatAddedDate(item.hiddenAtMs)
                    if (dt.isNotBlank()) append(" • Added $dt")
                },
                onClose = onClose,
                onUnhide = onUnhide,
                restorePathLabel = if (item.savedWithPath && item.originalFolder.isNotBlank()) {
                    item.originalFolder
                } else {
                    "App/.zerocache"
                }
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                if (loading) {
                    CircularProgressIndicator(color = AccentCyan, modifier = Modifier.align(Alignment.Center))
                } else {
                    Text(
                        text = text ?: "Unable to decrypt text content.",
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 16.sp,
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    )
                }
            }
            ViewerBottomBar(
                subtitle = if (item.savedWithPath && item.originalFolder.isNotBlank()) {
                    "Restore path: ${item.originalFolder}"
                } else {
                    "Restore path: App/.zerocache"
                },
                onDelete = onDelete
            )
        }
    }
}

@Composable
private fun VaultGenericFileDialog(
    item: VaultItem,
    onClose: () -> Unit,
    onUnhide: () -> Unit,
    onDelete: () -> Unit
) {
    val sizeLabel = formatVaultSize(item.sizeBytes)
    AlertDialog(
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(16.dp),
        onDismissRequest = onClose,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(AccentCyan.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Description, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(item.displayName, color = TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 2)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Size: $sizeLabel  •  ${item.mimeType}", color = TextSecondary, fontSize = 10.5.sp)
                Text(
                    "Encrypted inside Smoother Vault. Binary format cannot be previewed inline — use Unhide to restore.",
                    color = TextSecondary,
                    fontSize = 10.5.sp
                )
                Text(
                    if (item.savedWithPath && item.originalFolder.isNotBlank()) "Restore path: ${item.originalFolder}"
                    else "Restore path: App/.zerocache",
                    color = AccentCyan,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onDelete) { Text("Delete", color = AccentRed, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) }
                Button(
                    onClick = onUnhide,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Unhide", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onClose) { Text("Close", color = TextSecondary, fontSize = 11.5.sp) }
        }
    )
}

@Composable
private fun ViewerTopBar(
    title: String,
    badge: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onUnhide: (() -> Unit)? = null,
    restorePathLabel: String = ""
) {
    val topSafe = safeViewerTopPadding()
    var showMenu by remember { mutableStateOf(false) }
    var confirmUnhide by remember { mutableStateOf(false) }

    if (confirmUnhide && onUnhide != null) {
        AlertDialog(
            containerColor = SurfaceDark,
            shape = RoundedCornerShape(16.dp),
            onDismissRequest = { confirmUnhide = false },
            title = {
                Text("Unhide this file?", color = TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
                    Text(
                        if (restorePathLabel.isNotBlank()) "It will be decrypted and restored to:\n$restorePathLabel"
                        else "It will be decrypted and restored outside the vault.",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmUnhide = false
                        onUnhide()
                    },
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text("Unhide", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmUnhide = false }) {
                    Text("Cancel", color = TextSecondary, fontSize = 11.5.sp)
                }
            }
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.88f), Color.Transparent))
            )
            .padding(start = 14.dp, end = 14.dp, top = topSafe, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                color = Color.White,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(badge, color = Color.White.copy(alpha = 0.72f), fontSize = 9.5.sp, maxLines = 1)
        }
        Spacer(Modifier.width(8.dp))
        if (onUnhide != null) {
            Box {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .clickable { showMenu = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More", tint = Color.White, modifier = Modifier.size(16.dp))
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    modifier = Modifier.background(SurfaceDark)
                ) {
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(16.dp))
                        },
                        text = {
                            Text("Unhide", color = TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        },
                        onClick = {
                            showMenu = false
                            confirmUnhide = true
                        }
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
        }
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.18f))
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun ViewerBottomBar(
    subtitle: String,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bottomSafe = safeViewerBottomPadding()
    Surface(
        color = Color(0xE6141416),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = bottomSafe)
            .border(0.6.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                subtitle,
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(AccentRed.copy(alpha = 0.22f))
                    .border(0.7.dp, AccentRed.copy(alpha = 0.7f), CircleShape)
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.DeleteOutline,
                    contentDescription = "Delete",
                    tint = AccentRed,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}
