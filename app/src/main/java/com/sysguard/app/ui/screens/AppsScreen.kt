package com.sysguard.app.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sysguard.app.data.AppCategory
import com.sysguard.app.data.AppInfoItem
import com.sysguard.app.data.RiskLevel
import com.sysguard.app.data.ShizukuState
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

@Composable
fun AppsScreen(
    apps: List<AppInfoItem>,
    selectedCategory: AppCategory,
    searchQuery: String,
    selectedPackages: Set<String>,
    isLoading: Boolean,
    shizukuState: ShizukuState,
    onCategoryChange: (AppCategory) -> Unit,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onRequestShizuku: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onStopSelected: () -> Unit,
    onAutoBlockSelected: () -> Unit,
    onIdleBlockSelected: () -> Unit,
    onOpenDetails: (AppInfoItem) -> Unit,
    onOpenLogs: (AppInfoItem) -> Unit,
    onStopApp: (AppInfoItem) -> Unit,
    onToggleDisable: (AppInfoItem) -> Unit
) {
    var showShizukuBanner by rememberSaveable { mutableStateOf(true) }
    var confirmIdleBlock by remember { mutableStateOf(false) }

    if (confirmIdleBlock && selectedPackages.isNotEmpty()) {
        AlertDialog(
            containerColor = SurfaceDark,
            shape = RoundedCornerShape(16.dp),
            onDismissRequest = { confirmIdleBlock = false },
            title = {
                Text(
                    "Enable Idle Block?",
                    color = TextPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    "If the selected ${selectedPackages.size} app(s) stay idle in the background for more than 1 minute, they will be automatically stopped.",
                    color = TextSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmIdleBlock = false
                        onIdleBlockSelected()
                    }
                ) {
                    Text("Enable", color = AccentCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmIdleBlock = false }) {
                    Text("Cancel", color = TextSecondary, fontSize = 12.sp)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp)
    ) {
        Spacer(Modifier.height(4.dp))
        if (showShizukuBanner) {
            ShizukuStatusBanner(
                state = shizukuState,
                onRequestPermission = onRequestShizuku,
                onRefresh = onRefresh,
                onDismiss = { showShizukuBanner = false }
            )
            Spacer(Modifier.height(5.dp))
        }

        // Compact iOS Search Bar + optional Shizuku status icon + Refresh
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            CupertinoSearchField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = "Search apps or package",
                modifier = Modifier.weight(1f)
            )
            CupertinoIconPill(
                icon = Icons.Default.Refresh,
                tint = AccentCyan,
                onClick = onRefresh
            )
            if (!showShizukuBanner) {
                val tint = when (shizukuState) {
                    ShizukuState.READY -> AccentGreen
                    ShizukuState.PERMISSION_NEEDED -> AccentAmber
                    ShizukuState.NOT_RUNNING -> AccentRed
                }
                val statusIcon = when (shizukuState) {
                    ShizukuState.READY -> Icons.Default.DownloadDone
                    ShizukuState.PERMISSION_NEEDED -> Icons.Default.Security
                    ShizukuState.NOT_RUNNING -> Icons.Default.Warning
                }
                CupertinoIconPill(
                    icon = statusIcon,
                    tint = tint,
                    onClick = { showShizukuBanner = true }
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Compact iOS Pill Category Bar
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            contentPadding = PaddingValues(vertical = 1.dp)
        ) {
            items(AppCategory.entries) { category ->
                CupertinoPill(
                    label = category.label,
                    selected = category == selectedCategory,
                    onClick = { onCategoryChange(category) }
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        // Compact Count + Select All + Batch Stop row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (selectedPackages.isEmpty()) "${apps.size} APPS" else "${selectedPackages.size} SELECTED",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
                color = TextSecondary
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (selectedPackages.size == apps.size && apps.isNotEmpty()) "Clear" else "Select All",
                    color = AccentCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            if (selectedPackages.size == apps.size && apps.isNotEmpty()) onClearSelection()
                            else onSelectAll()
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )

                if (selectedPackages.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(AccentCyan)
                            .clickable { confirmIdleBlock = true }
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            "Idle Block",
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(AccentAmber)
                            .clickable(onClick = onAutoBlockSelected)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            "Auto-Block",
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(AccentRed)
                            .clickable(onClick = onStopSelected)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            "Stop (${selectedPackages.size})",
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(2.dp))

        if (isLoading && apps.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AccentCyan, strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
            }
        } else if (apps.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No apps match this filter", color = TextSecondary, fontSize = 13.sp)
            }
        } else {
            // iOS Inset Grouped List
            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 0.dp)
                ) {
                    itemsIndexed(apps, key = { _, it -> it.packageName }) { index, app ->
                        AppRow(
                            app = app,
                            isSelected = selectedPackages.contains(app.packageName),
                            onToggleSelect = { onToggleSelect(app.packageName) },
                            onClick = { onOpenDetails(app) },
                            onLogs = { onOpenLogs(app) },
                            onStop = { onStopApp(app) },
                            onToggleDisable = { onToggleDisable(app) }
                        )
                        if (index < apps.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = BorderDark,
                                modifier = Modifier.padding(start = 74.dp)
                            )
                        }
                    }
                    item { Spacer(Modifier.height(10.dp)) }
                }
            }
        }
    }
}

@Composable
fun CupertinoSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceDark)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.Search,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(placeholder, color = TextSecondary, fontSize = 13.sp, maxLines = 1)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = TextPrimary, fontSize = 13.sp),
                cursorBrush = SolidColor(AccentCyan),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (value.isNotEmpty()) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Clear",
                tint = TextSecondary,
                modifier = Modifier
                    .size(16.dp)
                    .clickable { onValueChange("") }
            )
        }
    }
}

@Composable
fun CupertinoIconPill(
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceDark)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
    }
}

@Composable
fun CupertinoPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) AccentCyan else SurfaceDark)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else TextSecondary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
fun ShizukuStatusBanner(
    state: ShizukuState,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    onDismiss: (() -> Unit)? = null
) {
    val (tint, icon, text, actionLabel, onAction) = when (state) {
        ShizukuState.READY -> BannerData(
            AccentGreen,
            Icons.Default.CheckCircle,
            "Shizuku Active",
            "Refresh",
            onRefresh
        )
        ShizukuState.PERMISSION_NEEDED -> BannerData(
            AccentAmber,
            Icons.Default.Security,
            "Grant Shizuku permission",
            "Grant",
            onRequestPermission
        )
        ShizukuState.NOT_RUNNING -> BannerData(
            AccentRed,
            Icons.Default.Warning,
            "Start Shizuku service",
            "Retry",
            onRefresh
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(tint.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            text = text,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            color = tint,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(tint.copy(alpha = 0.22f))
                .clickable(onClick = onAction)
                .padding(horizontal = 7.dp, vertical = 2.dp)
        ) {
            Text(actionLabel, color = tint, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
        }
        if (onDismiss != null) {
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Default.Close,
                contentDescription = "Hide status",
                tint = tint.copy(alpha = 0.85f),
                modifier = Modifier
                    .size(15.dp)
                    .clickable(onClick = onDismiss)
            )
        }
    }
}

private data class BannerData(
    val tint: Color,
    val icon: ImageVector,
    val text: String,
    val actionLabel: String,
    val onAction: () -> Unit
)

@Composable
fun AppRow(
    app: AppInfoItem,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onClick: () -> Unit,
    onLogs: () -> Unit,
    onStop: () -> Unit,
    onToggleDisable: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) AccentCyan.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // iOS Circular Checkmark
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(if (isSelected) AccentCyan else SurfaceVariantDark)
                .clickable(onClick = onToggleSelect),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
            }
        }

        Spacer(Modifier.width(7.dp))
        AppIconImage(drawable = app.icon, modifier = Modifier.size(34.dp))
        Spacer(Modifier.width(8.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = app.name,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                StatusBadge(
                    label = if (app.isSystem) "SYS" else "APP",
                    color = if (app.isSystem) AccentPurple else AccentCyan
                )
                if (app.isRunning) StatusBadge("RUN", AccentGreen)
                if (app.riskLevel == RiskLevel.HIGH) StatusBadge("HIGH", AccentRed)
                else if (app.riskLevel == RiskLevel.MEDIUM) StatusBadge("MED", AccentAmber)
                if (app.isDataRestricted) StatusBadge("NO-DATA", AccentPurple)
                if (app.isAutoBlocked) StatusBadge("BLOCK", AccentAmber)
                if (app.isIdleBlocked) StatusBadge("IDLE", AccentCyan)
                if (!app.isEnabled) StatusBadge("OFF", AccentRed)
                if (app.isCritical) StatusBadge("CORE", AccentAmber)
            }
            Text(
                text = app.packageName,
                fontSize = 9.5.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.width(6.dp))

        // Compact 2x2 Indicator + Quick-Action Grid
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                MiniGridIcon(
                    icon = Icons.Default.Description,
                    tint = AccentCyan,
                    bg = AccentCyan.copy(alpha = 0.16f),
                    contentDescription = "Logs",
                    onClick = onLogs
                )
                MiniGridIcon(
                    icon = when {
                        !app.isEnabled -> Icons.Default.CheckCircle
                        app.isCritical -> Icons.Default.Lock
                        else -> Icons.Default.Block
                    },
                    tint = when {
                        !app.isEnabled -> AccentGreen
                        app.isCritical -> AccentAmber
                        else -> AccentAmber
                    },
                    bg = when {
                        !app.isEnabled -> AccentGreen.copy(alpha = 0.18f)
                        app.isCritical -> AccentAmber.copy(alpha = 0.12f)
                        else -> AccentAmber.copy(alpha = 0.18f)
                    },
                    contentDescription = if (!app.isEnabled) "Enable" else if (app.isCritical) "Protected Core" else "Disable",
                    onClick = {
                        if (app.isCritical && app.isEnabled) onClick() else onToggleDisable()
                    }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                MiniGridIcon(
                    icon = Icons.Default.Tune,
                    tint = AccentPurple,
                    bg = AccentPurple.copy(alpha = 0.16f),
                    contentDescription = "Permissions & AppOps",
                    onClick = onClick
                )
                MiniGridIcon(
                    icon = Icons.Default.DeleteOutline,
                    tint = if (app.isCritical) TextSecondary else AccentRed,
                    bg = if (app.isCritical) SurfaceVariantDark else AccentRed.copy(alpha = 0.14f),
                    contentDescription = "Remove / Details",
                    onClick = onClick
                )
            }
        }

        // Compact Stop button when running (~30% narrower)
        if (app.isRunning) {
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(41.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(AccentRed.copy(alpha = 0.22f))
                    .clickable(onClick = onStop),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Stop,
                    contentDescription = "Force Stop",
                    tint = AccentRed,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun MiniGridIcon(
    icon: ImageVector,
    tint: Color,
    bg: Color,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(19.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(11.dp)
        )
    }
}

@Composable
fun StatusBadge(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.18f))
            .padding(horizontal = 4.dp, vertical = 1.dp)
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 10.sp
        )
    }
}

@Composable
fun AppIconImage(drawable: Drawable?, modifier: Modifier = Modifier) {
    val bitmap = remember(drawable) {
        drawable?.let { drawableToBitmap(it, 72, 72) }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            modifier = modifier.clip(RoundedCornerShape(8.dp))
        )
    } else {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(8.dp))
                .background(SurfaceVariantDark),
            contentAlignment = Alignment.Center
        ) {
            Text("?", color = TextSecondary, fontSize = 12.sp)
        }
    }
}

private fun drawableToBitmap(drawable: Drawable, width: Int, height: Int): Bitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
        return drawable.bitmap
    }
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bmp
}
