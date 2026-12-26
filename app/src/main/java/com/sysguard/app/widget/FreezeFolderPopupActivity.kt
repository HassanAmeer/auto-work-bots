package com.sysguard.app.widget

import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.sysguard.app.data.FreezeFolderStore
import com.sysguard.app.shizuku.ShizukuManager
import com.sysguard.app.ui.screens.FreezeAppPickerSheetContent
import com.sysguard.app.ui.screens.PickerAppItem
import com.sysguard.app.ui.theme.AccentCyan
import com.sysguard.app.ui.theme.AccentGreen
import com.sysguard.app.ui.theme.AccentPurple
import com.sysguard.app.ui.theme.AccentRed
import com.sysguard.app.ui.theme.BorderDark
import com.sysguard.app.ui.theme.SurfaceDark
import com.sysguard.app.ui.theme.SurfaceVariantDark
import com.sysguard.app.ui.theme.SysGuardTheme
import com.sysguard.app.ui.theme.TextPrimary
import com.sysguard.app.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Ultra-compact floating iOS Freeze Folder popup launched by the 1x1 Home Screen Freeze icon.
 * NEVER opens Smoother / Cleaner / PIN main app!
 */
class FreezeFolderPopupActivity : ComponentActivity() {
    @OptIn(ExperimentalFoundationApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ShizukuManager.registerListeners()
        FreezeFolderStore.ensureLoaded(this)

        setContent {
            SysGuardTheme {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val folderPkgs by FreezeFolderStore.folderPackages.collectAsState()

                var showPicker by remember { mutableStateOf(false) }
                var selectedBatch by remember { mutableStateOf<Set<String>>(emptySet()) }
                var isExpanded by remember { mutableStateOf(false) }
                var refreshTick by remember { mutableStateOf(0) }
                var allCandidates by remember { mutableStateOf<List<PickerAppItem>>(emptyList()) }
                val selectionMode = selectedBatch.isNotEmpty()

                val folderItems = remember(folderPkgs, refreshTick) {
                    val pm = context.packageManager
                    folderPkgs.mapNotNull { pkg ->
                        try {
                            val ai = pm.getApplicationInfo(pkg, 0)
                            PickerAppItem(
                                packageName = pkg,
                                name = pm.getApplicationLabel(ai)?.toString() ?: pkg,
                                isSystem = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                                isEnabled = ai.enabled
                            )
                        } catch (_: Throwable) {
                            null
                        }
                    }.sortedBy { it.name.lowercase() }
                }

                LaunchedEffect(showPicker, folderPkgs) {
                    if (showPicker) {
                        allCandidates = withContext(Dispatchers.IO) {
                            val pm = context.packageManager
                            pm.getInstalledApplications(0)
                                .filter { it.packageName != context.packageName && it.packageName !in folderPkgs }
                                .map { ai ->
                                    PickerAppItem(
                                        packageName = ai.packageName,
                                        name = pm.getApplicationLabel(ai)?.toString() ?: ai.packageName,
                                        isSystem = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                                        isEnabled = ai.enabled
                                    )
                                }
                                .sortedWith(compareBy<PickerAppItem> { it.isSystem }.thenBy { it.name.lowercase() })
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { finish() },
                    contentAlignment = if (showPicker) Alignment.BottomCenter else Alignment.Center
                ) {
                    if (showPicker) {
                        Surface(
                            color = SurfaceDark,
                            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 360.dp, max = 560.dp)
                                .navigationBarsPadding()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {}
                        ) {
                            FreezeAppPickerSheetContent(
                                candidates = allCandidates,
                                onDismiss = { showPicker = false },
                                onConfirmFreeze = { selectedPkgs ->
                                    showPicker = false
                                    scope.launch {
                                        val (frozen, total) = FreezeFolderStore.addAndFreezeBatch(context, selectedPkgs)
                                        refreshTick++
                                        val msg = if (ShizukuManager.isReady()) {
                                            "Froze $frozen/$total app(s)"
                                        } else {
                                            "Added $total app(s) — start Shizuku to freeze"
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        }
                    } else {
                        val frozenCount = folderItems.count { !it.isEnabled }
                        Surface(
                            color = SurfaceDark.copy(alpha = 0.95f),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth(if (isExpanded) 0.96f else 0.88f)
                                .heightIn(
                                    min = 190.dp,
                                    max = if (isExpanded) 620.dp else 400.dp
                                )
                                .border(0.7.dp, BorderDark.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {}
                        ) {
                            Column(
                                modifier = Modifier.padding(
                                    start = 10.dp,
                                    end = 10.dp,
                                    top = 8.dp,
                                    bottom = 10.dp
                                )
                            ) {
                                // Ultra-compact top header
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // LEFT: Title+Subtitle in normal mode OR compact text action bar in selection mode
                                    if (selectionMode) {
                                        val anyFrozen = folderItems.any { it.packageName in selectedBatch && !it.isEnabled }
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            // Plain count (no background)
                                            Text(
                                                "${selectedBatch.size}",
                                                color = AccentCyan,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 2.dp)
                                            )
                                            // Open text button (only when 1 selected)
                                            if (selectedBatch.size == 1) {
                                                val pkg = selectedBatch.first()
                                                Text(
                                                    "Open",
                                                    color = AccentGreen,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(AccentGreen.copy(alpha = 0.2f))
                                                        .border(0.6.dp, AccentGreen.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                                        .clickable {
                                                            selectedBatch = emptySet()
                                                            scope.launch {
                                                                FreezeFolderStore.unfreezeAndLaunch(context, pkg)
                                                                finish()
                                                            }
                                                        }
                                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                                )
                                            }
                                            // Freeze / Unfreeze text button
                                            Text(
                                                if (anyFrozen) "Unfreeze" else "Freeze",
                                                color = AccentCyan,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(AccentCyan.copy(alpha = 0.2f))
                                                    .border(0.6.dp, AccentCyan.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                                    .clickable {
                                                        val list = selectedBatch.toList()
                                                        selectedBatch = emptySet()
                                                        scope.launch {
                                                            if (anyFrozen) {
                                                                val c = FreezeFolderStore.unfreezeBatch(context, list)
                                                                refreshTick++
                                                                Toast.makeText(context, "Unfrozen $c app(s)", Toast.LENGTH_SHORT).show()
                                                            } else {
                                                                val c = FreezeFolderStore.freezeBatch(context, list)
                                                                refreshTick++
                                                                Toast.makeText(context, "Frozen $c app(s)", Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                    }
                                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                                            )
                                            // Remove text button
                                            Text(
                                                "Remove",
                                                color = AccentRed,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(AccentRed.copy(alpha = 0.2f))
                                                    .border(0.6.dp, AccentRed.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                                    .clickable {
                                                        val list = selectedBatch.toList()
                                                        selectedBatch = emptySet()
                                                        scope.launch {
                                                            FreezeFolderStore.removeAndUnfreezeBatch(context, list)
                                                            refreshTick++
                                                            Toast.makeText(context, "Removed ${list.size} app(s)", Toast.LENGTH_SHORT).show()
                                                        }
                                                    }
                                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                                            )
                                            // Clear selection
                                            Text(
                                                "Clear",
                                                color = TextSecondary,
                                                fontSize = 9.sp,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable { selectedBatch = emptySet() }
                                                    .padding(horizontal = 3.dp, vertical = 3.dp)
                                            )
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(RoundedCornerShape(7.dp))
                                                    .background(Brush.linearGradient(listOf(AccentCyan, AccentPurple))),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.AcUnit, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            }
                                            Spacer(Modifier.width(7.dp))
                                            Column {
                                                Text(
                                                    "Freeze Folder",
                                                    color = TextPrimary,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    lineHeight = 13.sp
                                                )
                                                Text(
                                                    "$frozenCount/${folderItems.size} frozen",
                                                    color = TextSecondary,
                                                    fontSize = 9.sp,
                                                    lineHeight = 10.sp
                                                )
                                            }
                                        }
                                    }

                                    // RIGHT: Single compact row = Freeze All pill | Expand | +
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (folderItems.isNotEmpty() && !selectionMode) {
                                            Row(
                                                modifier = Modifier
                                                    .height(22.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(AccentCyan.copy(alpha = 0.22f))
                                                    .border(0.6.dp, AccentCyan.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                                    .clickable {
                                                        scope.launch {
                                                            val c = FreezeFolderStore.freezeAllInFolder(context)
                                                            refreshTick++
                                                            val msg = if (ShizukuManager.isReady()) "Froze $c app(s)" else "Start Shizuku first"
                                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                        }
                                                    }
                                                    .padding(horizontal = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(Icons.Default.AcUnit, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(9.dp))
                                                Text("Freeze All", color = AccentCyan, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(SurfaceVariantDark)
                                                .clickable { isExpanded = !isExpanded },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                if (isExpanded) Icons.Default.CloseFullscreen else Icons.Default.OpenInFull,
                                                contentDescription = "Resize",
                                                tint = TextSecondary,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(AccentCyan.copy(alpha = 0.2f))
                                                .clickable { showPicker = true },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Add", tint = AccentCyan, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }

                                Spacer(Modifier.height(7.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(0.5.dp)
                                        .background(BorderDark.copy(alpha = 0.55f))
                                )
                                Spacer(Modifier.height(7.dp))

                                // Tight Folder Grid
                                if (folderItems.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(100.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "Empty • Tap + to add & freeze apps",
                                            color = TextSecondary,
                                            fontSize = 10.5.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                } else {
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(if (isExpanded) 5 else 4),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(folderItems, key = { it.packageName }) { app ->
                                            val isFrozen = !app.isEnabled
                                            val isSel = app.packageName in selectedBatch
                                            val bmp = remember(app.packageName) {
                                                try {
                                                    popupDrawableToBitmap(context.packageManager.getApplicationIcon(app.packageName))
                                                } catch (_: Throwable) {
                                                    null
                                                }
                                            }
                                            Column(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(if (isSel) AccentCyan.copy(alpha = 0.16f) else Color.Transparent)
                                                    .border(
                                                        if (isSel) 1.dp else 0.dp,
                                                        if (isSel) AccentCyan else Color.Transparent,
                                                        RoundedCornerShape(9.dp)
                                                    )
                                                    .combinedClickable(
                                                        onClick = {
                                                            selectedBatch = if (isSel) selectedBatch - app.packageName
                                                            else selectedBatch + app.packageName
                                                        },
                                                        onLongClick = {
                                                            selectedBatch = if (isSel) selectedBatch - app.packageName
                                                            else selectedBatch + app.packageName
                                                        }
                                                    )
                                                    .padding(vertical = 3.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Box {
                                                    Box(modifier = Modifier.alpha(if (isFrozen) 0.55f else 1f)) {
                                                        if (bmp != null) {
                                                            Image(
                                                                bitmap = bmp.asImageBitmap(),
                                                                contentDescription = null,
                                                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(11.dp))
                                                            )
                                                        } else {
                                                            Box(
                                                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(11.dp)).background(SurfaceVariantDark),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Icon(Icons.Default.AcUnit, contentDescription = null, tint = AccentCyan)
                                                            }
                                                        }
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.BottomEnd)
                                                            .size(15.dp)
                                                            .clip(CircleShape)
                                                            .background(if (isFrozen) AccentCyan else AccentGreen)
                                                            .border(1.1.dp, SurfaceDark, CircleShape),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            if (isFrozen) Icons.Default.AcUnit else Icons.Default.PlayArrow,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(9.dp)
                                                        )
                                                    }
                                                    if (isSel) {
                                                        Box(
                                                            modifier = Modifier
                                                                .align(Alignment.TopEnd)
                                                                .size(15.dp)
                                                                .clip(CircleShape)
                                                                .background(AccentCyan)
                                                                .border(1.1.dp, SurfaceDark, CircleShape),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(9.dp))
                                                        }
                                                    }
                                                }
                                                Spacer(Modifier.height(2.dp))
                                                Text(
                                                    app.name,
                                                    color = if (isFrozen) TextSecondary else TextPrimary,
                                                    fontSize = 8.5.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun popupDrawableToBitmap(drawable: Drawable, sizePx: Int = 96): Bitmap {
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, sizePx, sizePx)
    drawable.draw(canvas)
    return bmp
}
