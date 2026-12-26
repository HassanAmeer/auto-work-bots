package com.sysguard.app.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sysguard.app.data.AppInfoItem
import com.sysguard.app.data.SafetySnapshot
import com.sysguard.app.data.ShizukuState
import com.sysguard.app.ui.theme.AccentAmber
import com.sysguard.app.ui.theme.AccentCyan
import com.sysguard.app.ui.theme.AccentGreen
import com.sysguard.app.ui.theme.AccentRed
import com.sysguard.app.ui.theme.BorderDark
import com.sysguard.app.ui.theme.SurfaceDark
import com.sysguard.app.ui.theme.SurfaceVariantDark
import com.sysguard.app.ui.theme.TextPrimary
import com.sysguard.app.ui.theme.TextSecondary

@Composable
fun MonitorScreen(
    runningApps: List<AppInfoItem>,
    selectedPackages: Set<String>,
    isMonitorServiceRunning: Boolean,
    isLockdownActive: Boolean,
    safetySnapshots: List<SafetySnapshot>,
    shizukuState: ShizukuState,
    onToggleMonitorService: (Boolean) -> Unit,
    onToggleLockdown: () -> Unit,
    onRestoreSnapshot: (SafetySnapshot) -> Unit,
    onRefresh: () -> Unit,
    onRequestShizuku: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onSelectAllRunning: () -> Unit,
    onClearSelection: () -> Unit,
    onStopSelected: () -> Unit,
    onAutoBlockSelected: () -> Unit,
    onIdleBlockSelected: () -> Unit,
    onStopApp: (AppInfoItem) -> Unit,
    onToggleDisable: (AppInfoItem) -> Unit,
    onOpenDetails: (AppInfoItem) -> Unit,
    onOpenLogs: (AppInfoItem) -> Unit
) {
    val runningSet = runningApps.map { it.packageName }.toSet()
    val selectedRunningCount = selectedPackages.count { runningSet.contains(it) }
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

        // Extra-slim iOS Toggle Row for Live Notification Monitor
        Surface(
            color = SurfaceDark,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background((if (isMonitorServiceRunning) AccentGreen else TextSecondary).copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = if (isMonitorServiceRunning) AccentGreen else TextSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    "Notification Monitor",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    if (isMonitorServiceRunning) "LIVE" else "OFF",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isMonitorServiceRunning) AccentGreen else TextSecondary
                )
                Spacer(Modifier.width(4.dp))
                Switch(
                    checked = isMonitorServiceRunning,
                    onCheckedChange = onToggleMonitorService,
                    modifier = Modifier.scale(0.68f),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = AccentGreen,
                        uncheckedTrackColor = SurfaceVariantDark
                    )
                )
            }
        }

        Spacer(Modifier.height(5.dp))

        // 1-Tap Panic / Lockdown Mode Card
        Surface(
            color = if (isLockdownActive) AccentRed.copy(alpha = 0.16f) else SurfaceDark,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (isLockdownActive) AccentRed else AccentAmber,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    if (isLockdownActive) "Lockdown Active (Mic/Cam/Loc OFF)" else "Lockdown Mode",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isLockdownActive) AccentRed else TextPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isLockdownActive) AccentGreen else AccentRed)
                        .clickable(onClick = onToggleLockdown)
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        if (isLockdownActive) "Restore" else "Activate",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Safety Snapshots (1-Tap Restore disabled/removed apps)
        if (safetySnapshots.isNotEmpty()) {
            Spacer(Modifier.height(5.dp))
            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Restore,
                        contentDescription = null,
                        tint = AccentCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        "Last removed: ${safetySnapshots.first().appName}",
                        fontSize = 10.5.sp,
                        color = TextSecondary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1
                    )
                    Text(
                        "Restore (${safetySnapshots.size})",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AccentCyan,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(AccentCyan.copy(alpha = 0.16f))
                            .clickable { onRestoreSnapshot(safetySnapshots.first()) }
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(5.dp))

        // Compact Running Header + Select All + Stop
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "${runningApps.size} RUNNING",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp,
                    color = AccentCyan
                )
                Icon(
                    Icons.Default.Refresh,
                    contentDescription = "Refresh",
                    tint = AccentCyan,
                    modifier = Modifier
                        .size(15.dp)
                        .clickable(onClick = onRefresh)
                )
                if (!showShizukuBanner) {
                    val sTint = when (shizukuState) {
                        ShizukuState.READY -> AccentGreen
                        ShizukuState.PERMISSION_NEEDED -> AccentAmber
                        ShizukuState.NOT_RUNNING -> AccentRed
                    }
                    val sIcon = when (shizukuState) {
                        ShizukuState.READY -> Icons.Default.DownloadDone
                        ShizukuState.PERMISSION_NEEDED -> Icons.Default.Security
                        ShizukuState.NOT_RUNNING -> Icons.Default.Warning
                    }
                    Icon(
                        sIcon,
                        contentDescription = "Show Shizuku status",
                        tint = sTint,
                        modifier = Modifier
                            .size(15.dp)
                            .clickable { showShizukuBanner = true }
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (selectedRunningCount == runningApps.size && runningApps.isNotEmpty()) "Clear" else "Select All",
                    color = AccentCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            if (selectedRunningCount == runningApps.size && runningApps.isNotEmpty()) onClearSelection()
                            else onSelectAllRunning()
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

        if (runningApps.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (shizukuState == ShizukuState.READY) {
                        "No active processes detected"
                    } else {
                        "Grant Shizuku permission to monitor apps"
                    },
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
        } else {
            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LazyColumn(contentPadding = PaddingValues(vertical = 0.dp)) {
                    itemsIndexed(runningApps, key = { _, it -> it.packageName }) { index, app ->
                        AppRow(
                            app = app,
                            isSelected = selectedPackages.contains(app.packageName),
                            onToggleSelect = { onToggleSelect(app.packageName) },
                            onClick = { onOpenDetails(app) },
                            onLogs = { onOpenLogs(app) },
                            onStop = { onStopApp(app) },
                            onToggleDisable = { onToggleDisable(app) }
                        )
                        if (index < runningApps.lastIndex) {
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
