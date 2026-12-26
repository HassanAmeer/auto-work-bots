package com.sysguard.app.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.sysguard.app.MainActivity
import com.sysguard.app.data.AppInfoItem
import com.sysguard.app.data.FreezeFolderStore
import com.sysguard.app.data.ShizukuState
import com.sysguard.app.ui.theme.AccentCyan
import com.sysguard.app.ui.theme.AccentGreen
import com.sysguard.app.ui.theme.AccentPurple
import com.sysguard.app.ui.theme.AccentRed
import com.sysguard.app.ui.theme.BorderDark
import com.sysguard.app.ui.theme.SurfaceDark
import com.sysguard.app.ui.theme.SurfaceVariantDark
import com.sysguard.app.ui.theme.TextPrimary
import com.sysguard.app.ui.theme.TextSecondary
import com.sysguard.app.widget.FreezeFolderWidgetProvider
import kotlinx.coroutines.launch

const val EXTRA_OPEN_FREEZE_FOLDER = "open_freeze_folder"

private fun drawableToBitmap(drawable: Drawable, sizePx: Int = 96): Bitmap {
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bmp
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun FreezeFolderScreen(
    allApps: List<AppInfoItem>,
    shizukuState: ShizukuState,
    onRefreshApps: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val folderPkgs by FreezeFolderStore.folderPackages.collectAsState()

    var showPickerSheet by remember { mutableStateOf(false) }
    var selectedApp by remember { mutableStateOf<AppInfoItem?>(null) }
    var selectedBatch by remember { mutableStateOf<Set<String>>(emptySet()) }
    val selectionMode = selectedBatch.isNotEmpty()

    LaunchedEffect(Unit) {
        FreezeFolderStore.ensureLoaded(context)
    }

    val folderApps = remember(allApps, folderPkgs) {
        allApps.filter { it.packageName in folderPkgs }
            .sortedBy { it.name.lowercase() }
    }
    val frozenCount = remember(folderApps) { folderApps.count { !it.isEnabled } }

    // Multi-Select Bottom Sheet (Add apps to Freeze Folder)
    if (showPickerSheet) {
        val candidates = remember(allApps, folderPkgs) {
            allApps
                .filter { it.packageName !in folderPkgs && it.packageName != context.packageName }
                .sortedWith(compareBy<AppInfoItem> { it.isSystem }.thenBy { it.name.lowercase() })
                .map {
                    PickerAppItem(
                        packageName = it.packageName,
                        name = it.name,
                        isSystem = it.isSystem,
                        isEnabled = it.isEnabled
                    )
                }
        }
        ModalBottomSheet(
            onDismissRequest = { showPickerSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = SurfaceDark,
            dragHandle = null,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
        ) {
            FreezeAppPickerSheetContent(
                candidates = candidates,
                onDismiss = { showPickerSheet = false },
                onConfirmFreeze = { selectedPkgs ->
                    showPickerSheet = false
                    scope.launch {
                        val (frozen, total) = FreezeFolderStore.addAndFreezeBatch(context, selectedPkgs)
                        onRefreshApps()
                        onMessage(
                            if (shizukuState == ShizukuState.READY) "Froze $frozen/$total app(s) strictly"
                            else "Added $total app(s) (start Shizuku to freeze)"
                        )
                    }
                }
            )
        }
    }

    // Selected App Action Bottom Sheet (Unfreeze & Open / Freeze Now / Remove)
    selectedApp?.let { app ->
        val isFrozen = !app.isEnabled
        ModalBottomSheet(
            onDismissRequest = { selectedApp = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = SurfaceDark,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppMiniIcon(packageName = app.packageName, size = 40.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.name, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(
                            if (isFrozen) "FROZEN • cannot run in background or foreground"
                            else "ACTIVE • ready to freeze",
                            color = if (isFrozen) AccentCyan else AccentGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isFrozen) {
                        Button(
                            onClick = {
                                selectedApp = null
                                scope.launch {
                                    FreezeFolderStore.unfreezeAndLaunch(context, app.packageName)
                                    onRefreshApps()
                                    onMessage("Unfrozen & opening ${app.name}")
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Unfreeze & Open", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = {
                                selectedApp = null
                                scope.launch {
                                    FreezeFolderStore.freezePackage(app.packageName)
                                    FreezeFolderWidgetProvider.notifyWidgetChanged(context)
                                    onRefreshApps()
                                    onMessage("${app.name} frozen strictly")
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(Icons.Default.AcUnit, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Freeze Now", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Button(
                        onClick = {
                            selectedApp = null
                            scope.launch {
                                FreezeFolderStore.removeAndUnfreeze(context, app.packageName)
                                onRefreshApps()
                                onMessage("Removed ${app.name} & unfrozen")
                            }
                        },
                        modifier = Modifier
                            .weight(0.55f)
                            .height(38.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentRed.copy(alpha = 0.16f)),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = AccentRed, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Remove", color = AccentRed, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp)
    ) {
        Spacer(Modifier.height(6.dp))

        // Compact Freeze Folder Hero Card
        Surface(
            color = SurfaceDark,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, BorderDark.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Brush.linearGradient(listOf(AccentCyan, AccentPurple))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.AcUnit, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (selectionMode) "${selectedBatch.size} Selected" else "Freeze Folder",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            if (selectionMode) "Batch action without leaving folder"
                            else "$frozenCount / ${folderApps.size} frozen • OS-level disable",
                            fontSize = 9.5.sp,
                            color = if (selectionMode) AccentCyan else TextSecondary
                        )
                    }
                    if (selectionMode) {
                        // Select All in folder
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(SurfaceVariantDark)
                                .clickable {
                                    selectedBatch = if (selectedBatch.size == folderApps.size) emptySet()
                                    else folderApps.map { it.packageName }.toSet()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.SelectAll, contentDescription = "Select All", tint = AccentCyan, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(5.dp))
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(SurfaceVariantDark)
                                .clickable { selectedBatch = emptySet() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Clear Selection", tint = TextPrimary, modifier = Modifier.size(15.dp))
                        }
                    } else {
                        // Pin compact 1x1 Freeze icon shortcut -> opens floating iOS Folder popup (NEVER opens Smoother!)
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(SurfaceVariantDark)
                                .clickable {
                                    if (ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
                                        val popupIntent = Intent(context, com.sysguard.app.widget.FreezeFolderPopupActivity::class.java).apply {
                                            action = Intent.ACTION_VIEW
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS)
                                        }
                                        val shortcut = ShortcutInfoCompat.Builder(context, "freeze_folder_popup_icon_v2")
                                            .setShortLabel("Freeze")
                                            .setLongLabel("Freeze Folder")
                                            .setIcon(IconCompat.createWithResource(context, com.sysguard.app.R.drawable.ic_freeze_shortcut))
                                            .setIntent(popupIntent)
                                            .build()
                                        ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
                                        onMessage("Freeze icon sent to home screen")
                                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        val awm = AppWidgetManager.getInstance(context)
                                        val provider = ComponentName(context, FreezeFolderWidgetProvider::class.java)
                                        if (awm.isRequestPinAppWidgetSupported) {
                                            awm.requestPinAppWidget(provider, null, null)
                                            onMessage("Freeze Folder widget sent to home screen")
                                        }
                                    } else {
                                        onMessage("Launcher does not support pinned icons")
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.PushPin, contentDescription = "Pin Freeze Icon", tint = AccentCyan, modifier = Modifier.size(15.dp))
                        }
                        Spacer(Modifier.width(5.dp))
                        // Outlined Add button (opens Multi-Select Bottom Sheet)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, AccentCyan, RoundedCornerShape(8.dp))
                                .clickable { showPickerSheet = true }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(13.dp))
                            Text("Add", color = AccentCyan, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (selectionMode) {
                    Spacer(Modifier.height(7.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = {
                                val targets = selectedBatch.toList()
                                selectedBatch = emptySet()
                                scope.launch {
                                    val c = FreezeFolderStore.unfreezeBatch(context, targets)
                                    onRefreshApps()
                                    onMessage(
                                        if (shizukuState == ShizukuState.READY) "Unfrozen $c app(s)"
                                        else "Start Shizuku first"
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Unfreeze (${selectedBatch.size})", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                val targets = selectedBatch.toList()
                                selectedBatch = emptySet()
                                scope.launch {
                                    val c = FreezeFolderStore.freezeBatch(context, targets)
                                    onRefreshApps()
                                    onMessage(
                                        if (shizukuState == ShizukuState.READY) "Froze $c app(s)"
                                        else "Start Shizuku first"
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Freeze (${selectedBatch.size})", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                val targets = selectedBatch.toList()
                                selectedBatch = emptySet()
                                scope.launch {
                                    FreezeFolderStore.removeAndUnfreezeBatch(context, targets)
                                    onRefreshApps()
                                    onMessage("Removed ${targets.size} app(s) & unfrozen")
                                }
                            },
                            modifier = Modifier
                                .weight(0.85f)
                                .height(32.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentRed.copy(alpha = 0.2f)),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Remove", color = AccentRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                } else if (folderApps.isNotEmpty()) {
                    Spacer(Modifier.height(7.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                scope.launch {
                                    val count = FreezeFolderStore.freezeAllInFolder(context)
                                    onRefreshApps()
                                    onMessage(
                                        if (shizukuState == ShizukuState.READY) "Froze $count app(s) strictly"
                                        else "Grant Shizuku permission first"
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(Icons.Default.AcUnit, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Freeze All (${folderApps.size})", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        if (folderApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(SurfaceDark)
                            .border(0.6.dp, BorderDark.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.AcUnit, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Freeze Folder is empty", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "Tap + Add to select multiple apps.\nTap 📌 to pin the live Folder Widget on Home Screen.",
                        fontSize = 10.5.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            // iOS-style 4-column Freeze Folder Grid (long-press for multi-select!)
            Surface(
                color = SurfaceDark.copy(alpha = 0.9f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .border(0.5.dp, BorderDark.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(folderApps, key = { it.packageName }) { app ->
                        val isFrozen = !app.isEnabled
                        val isPicked = app.packageName in selectedBatch
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isPicked) AccentCyan.copy(alpha = 0.14f) else Color.Transparent)
                                .border(
                                    if (isPicked) 1.dp else 0.dp,
                                    if (isPicked) AccentCyan else Color.Transparent,
                                    RoundedCornerShape(10.dp)
                                )
                                .combinedClickable(
                                    onClick = {
                                        if (selectionMode) {
                                            selectedBatch = if (isPicked) selectedBatch - app.packageName
                                            else selectedBatch + app.packageName
                                        } else {
                                            selectedApp = app
                                        }
                                    },
                                    onLongClick = {
                                        selectedBatch = if (isPicked) selectedBatch - app.packageName
                                        else selectedBatch + app.packageName
                                    }
                                )
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box {
                                Box(modifier = Modifier.alpha(if (isFrozen) 0.55f else 1f)) {
                                    AppMiniIcon(packageName = app.packageName, size = 48.dp)
                                }
                                // Status dot / snowflake badge
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(if (isFrozen) AccentCyan else AccentGreen)
                                        .border(1.2.dp, SurfaceDark, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        if (isFrozen) Icons.Default.AcUnit else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                                // Selection checkmark badge (top-right)
                                if (isPicked) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(AccentCyan)
                                            .border(1.2.dp, SurfaceDark, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(10.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                app.name,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isFrozen) TextSecondary else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun AppMiniIcon(packageName: String, size: androidx.compose.ui.unit.Dp) {
    val context = LocalContext.current
    val bmp = remember(packageName) {
        try {
            val d = context.packageManager.getApplicationIcon(packageName)
            drawableToBitmap(d, 96)
        } catch (_: Throwable) {
            null
        }
    }
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = null,
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceVariantDark),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.AcUnit, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(size * 0.5f))
        }
    }
}
