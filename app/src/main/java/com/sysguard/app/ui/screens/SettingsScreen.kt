package com.sysguard.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sysguard.app.data.AppThemeMode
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
fun SettingsScreen(
    themeMode: AppThemeMode,
    isMonitorRunning: Boolean,
    idleTimeoutMinutes: Int,
    shizukuState: ShizukuState,
    snapshots: List<SafetySnapshot>,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onIdleTimeoutChange: (Int) -> Unit,
    onToggleMonitor: (Boolean) -> Unit,
    onRequestShizuku: () -> Unit,
    onRestoreSnapshot: (SafetySnapshot) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp)
    ) {
        Spacer(Modifier.height(6.dp))

        Text(
            "APPEARANCE",
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextSecondary,
            modifier = Modifier.padding(start = 6.dp, bottom = 4.dp)
        )

        // Compact iOS Appearance Row with System / Light / Dark 3-button selector
        Surface(
            color = SurfaceDark,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = when (themeMode) {
                        AppThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                        AppThemeMode.LIGHT -> Icons.Default.LightMode
                        AppThemeMode.DARK -> Icons.Default.DarkMode
                    },
                    contentDescription = null,
                    tint = AccentCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Theme",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceVariantDark)
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        val selected = mode == themeMode
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selected) AccentCyan else Color.Transparent)
                                .clickable { onThemeModeChange(mode) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = mode.label,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else TextSecondary
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Text(
            "PROTECTION",
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextSecondary,
            modifier = Modifier.padding(start = 6.dp, bottom = 4.dp)
        )

        Surface(
            color = SurfaceDark,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = if (isMonitorRunning) AccentGreen else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Active in Background",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        Text(
                            "Live monitor, auto-block & alerts",
                            fontSize = 9.5.sp,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = isMonitorRunning,
                        onCheckedChange = onToggleMonitor,
                        modifier = Modifier.scale(0.72f),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = AccentGreen,
                            uncheckedTrackColor = SurfaceVariantDark
                        )
                    )
                }

                HorizontalDivider(thickness = 0.5.dp, color = BorderDark, modifier = Modifier.padding(start = 36.dp))

                // Idle Auto-Stop Timeout Selector (1m / 2m / 5m / 15m)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Idle Auto-Stop", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Text("Stop idle BG apps after", fontSize = 9.5.sp, color = TextSecondary)
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(SurfaceVariantDark)
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        listOf(1, 2, 5, 15).forEach { mins ->
                            val selected = mins == idleTimeoutMinutes
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (selected) AccentCyan else Color.Transparent)
                                    .clickable { onIdleTimeoutChange(mins) }
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    "${mins}m",
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else TextSecondary
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = BorderDark, modifier = Modifier.padding(start = 36.dp))

                val (sLabel, sColor) = when (shizukuState) {
                    ShizukuState.READY -> "Connected & Ready" to AccentGreen
                    ShizukuState.PERMISSION_NEEDED -> "Tap to Grant Permission" to AccentAmber
                    ShizukuState.NOT_RUNNING -> "Service Not Running" to AccentRed
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clickable { if (shizukuState != ShizukuState.READY) onRequestShizuku() }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = sColor, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Shizuku Bridge", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Text(sLabel, fontSize = 9.5.sp, color = sColor)
                    }
                }
            }
        }

        if (snapshots.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                "SAFETY SNAPSHOTS (${snapshots.size})",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextSecondary,
                modifier = Modifier.padding(start = 6.dp, bottom = 4.dp)
            )
            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    snapshots.take(5).forEachIndexed { idx, snap ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(snap.appName, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                                Text(snap.action, fontSize = 9.sp, color = TextSecondary)
                            }
                            Text(
                                "Restore",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AccentCyan,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(AccentCyan.copy(alpha = 0.16f))
                                    .clickable { onRestoreSnapshot(snap) }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (idx < snapshots.take(5).lastIndex) {
                            HorizontalDivider(thickness = 0.5.dp, color = BorderDark, modifier = Modifier.padding(start = 34.dp))
                        }
                    }
                }
            }
        }
    }
}
