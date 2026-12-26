package com.sysguard.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sysguard.app.data.AppInfoItem
import com.sysguard.app.data.AppOpItem
import com.sysguard.app.data.LocalThreatAnalyzer
import com.sysguard.app.data.PermissionItem
import com.sysguard.app.data.ResourceAccessItem
import com.sysguard.app.data.RiskLevel
import com.sysguard.app.ui.theme.AccentAmber
import com.sysguard.app.ui.theme.AccentCyan
import com.sysguard.app.ui.theme.AccentGreen
import com.sysguard.app.ui.theme.AccentPurple
import com.sysguard.app.ui.theme.AccentRed
import com.sysguard.app.ui.theme.BgDark
import com.sysguard.app.ui.theme.BorderDark
import com.sysguard.app.ui.theme.SurfaceDark
import com.sysguard.app.ui.theme.SurfaceVariantDark
import com.sysguard.app.ui.theme.TextPrimary
import com.sysguard.app.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailSheet(
    app: AppInfoItem,
    permissions: List<PermissionItem>,
    appOps: List<AppOpItem>,
    resourceHistory: List<ResourceAccessItem>,
    isLoading: Boolean,
    idleTimeoutMinutes: Int,
    onDismiss: () -> Unit,
    onStop: () -> Unit,
    onToggleAutoBlock: () -> Unit,
    onToggleIdleBlock: () -> Unit,
    onToggleBackgroundData: () -> Unit,
    onToggleDisableStrictly: () -> Unit,
    onUninstallForUser: () -> Unit,
    onOpenLogs: () -> Unit,
    onTogglePermission: (PermissionItem) -> Unit,
    onSetAppOp: (String, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCriticalWarning by remember { mutableStateOf(false) }
    var showUninstallConfirm by remember { mutableStateOf(false) }
    var section by remember { mutableStateOf(0) } // 0 = Strict AppOps, 1 = Permissions

    if (showCriticalWarning) {
        AlertDialog(
            containerColor = SurfaceDark,
            onDismissRequest = { showCriticalWarning = false },
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = AccentAmber) },
            title = { Text("Critical Package", color = TextPrimary) },
            text = {
                Text(
                    "${app.name} is a core OS component. Disabling it may cause crashes or bootloop.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCriticalWarning = false
                        onToggleDisableStrictly()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed)
                ) { Text("Disable") }
            },
            dismissButton = {
                TextButton(onClick = { showCriticalWarning = false }) { Text("Cancel", color = AccentCyan) }
            }
        )
    }

    if (showUninstallConfirm) {
        AlertDialog(
            containerColor = SurfaceDark,
            onDismissRequest = { showUninstallConfirm = false },
            title = { Text("Remove for User 0?", color = TextPrimary) },
            text = {
                Text(
                    "Runs pm uninstall -k --user 0 ${app.packageName}. Reversible via ADB.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUninstallConfirm = false
                        onUninstallForUser()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed)
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { showUninstallConfirm = false }) { Text("Cancel", color = AccentCyan) }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BgDark
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .padding(horizontal = 12.dp)
        ) {
            // Ultra-compact App Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIconImage(drawable = app.icon, modifier = Modifier.size(34.dp))
                Spacer(Modifier.width(8.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            app.name,
                            fontSize = 13.5.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        StatusBadge(if (app.isSystem) "SYS" else "APP", if (app.isSystem) AccentPurple else AccentCyan)
                        StatusBadge(if (app.isEnabled) "ON" else "OFF", if (app.isEnabled) AccentGreen else AccentRed)
                        StatusBadge(
                            "${app.riskLevel.label} ${app.riskScore}",
                            when (app.riskLevel) {
                                RiskLevel.HIGH -> AccentRed
                                RiskLevel.MEDIUM -> AccentAmber
                                RiskLevel.LOW -> AccentGreen
                            }
                        )
                    }
                    Text(
                        app.packageName,
                        fontSize = 9.5.sp,
                        lineHeight = 11.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // 4-button ultra-compact iOS action grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                CupertinoActionTile(
                    icon = Icons.Default.Stop,
                    label = "Stop",
                    tint = AccentRed,
                    onClick = onStop,
                    modifier = Modifier.weight(1f)
                )
                CupertinoActionTile(
                    icon = if (app.isEnabled) Icons.Default.Block else Icons.Default.CheckCircle,
                    label = if (app.isEnabled) "Disable" else "Enable",
                    tint = if (app.isEnabled) AccentAmber else AccentGreen,
                    onClick = {
                        if (app.isEnabled && app.isCritical) showCriticalWarning = true
                        else onToggleDisableStrictly()
                    },
                    modifier = Modifier.weight(1f)
                )
                CupertinoActionTile(
                    icon = Icons.Default.Description,
                    label = "Logs",
                    tint = AccentCyan,
                    onClick = onOpenLogs,
                    modifier = Modifier.weight(1f)
                )
                CupertinoActionTile(
                    icon = Icons.Default.DeleteForever,
                    label = "Remove",
                    tint = AccentRed,
                    onClick = { showUninstallConfirm = true },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(6.dp))

            // Ultra-slim Auto-Block Background Switch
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
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            "Auto-Block Background",
                            fontSize = 11.sp,
                            lineHeight = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (app.isAutoBlocked) AccentAmber else TextPrimary
                        )
                        Text(
                            "Stops app automatically unless you open it",
                            fontSize = 8.5.sp,
                            lineHeight = 10.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Switch(
                        checked = app.isAutoBlocked,
                        onCheckedChange = { onToggleAutoBlock() },
                        modifier = Modifier.scale(0.68f),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = AccentAmber,
                            uncheckedTrackColor = SurfaceVariantDark
                        )
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // Per-App Idle Auto-Stop Toggle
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
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            "Idle Auto-Stop (${idleTimeoutMinutes}m)",
                            fontSize = 11.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (app.isIdleBlocked) AccentCyan else TextPrimary
                        )
                        Text(
                            "Force-stops if idle in background for ${idleTimeoutMinutes} min",
                            fontSize = 8.5.sp,
                            lineHeight = 10.sp,
                            color = TextSecondary,
                            maxLines = 1
                        )
                    }
                    Switch(
                        checked = app.isIdleBlocked,
                        onCheckedChange = { onToggleIdleBlock() },
                        modifier = Modifier.scale(0.68f),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = AccentCyan,
                            uncheckedTrackColor = SurfaceVariantDark
                        )
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // Per-App Background Data Firewall Toggle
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
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            "Block Background Data",
                            fontSize = 11.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (app.isDataRestricted) AccentPurple else TextPrimary
                        )
                        Text(
                            "Stops silent network uploads via netpolicy",
                            fontSize = 8.5.sp,
                            lineHeight = 10.sp,
                            color = TextSecondary,
                            maxLines = 1
                        )
                    }
                    Switch(
                        checked = app.isDataRestricted,
                        onCheckedChange = { onToggleBackgroundData() },
                        modifier = Modifier.scale(0.68f),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = AccentPurple,
                            uncheckedTrackColor = SurfaceVariantDark
                        )
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Authentic iOS Segmented Control (AppOps | Perms | Activity Proof)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(SurfaceDark)
                    .padding(2.dp)
            ) {
                listOf(
                    "AppOps (${appOps.size})" to "Applications Operations",
                    "Perms (${permissions.size})" to "Permissions",
                    "Activity (${resourceHistory.size})" to "Resource Proof"
                ).forEachIndexed { idx, (label, sublabel) ->
                    val selected = section == idx
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (selected) SurfaceVariantDark else Color.Transparent)
                            .clickable { section = idx }
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            label,
                            color = if (selected) TextPrimary else TextSecondary,
                            fontSize = 10.5.sp,
                            lineHeight = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1
                        )
                        Text(
                            sublabel,
                            color = if (selected) AccentCyan else TextSecondary.copy(alpha = 0.7f),
                            fontSize = 7.5.sp,
                            lineHeight = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = AccentCyan, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                }
            } else if (section == 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Showing deeply permissions",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary
                    )
                    Text(
                        text = "A=Allow  I=Ignore  D=Deny",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary
                    )
                }
                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    LazyColumn(contentPadding = PaddingValues(vertical = 0.dp)) {
                        itemsIndexed(appOps, key = { _, it -> it.op }) { idx, item ->
                            AppOpRow(item = item, onSetMode = { mode -> onSetAppOp(item.op, mode) })
                            if (idx < appOps.lastIndex) {
                                HorizontalDivider(thickness = 0.5.dp, color = BorderDark, modifier = Modifier.padding(start = 10.dp))
                            }
                        }
                    }
                }
            } else if (section == 1) {
                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    LazyColumn(contentPadding = PaddingValues(vertical = 0.dp)) {
                        itemsIndexed(permissions, key = { _, it -> it.name }) { idx, perm ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        perm.shortName,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        when {
                                            perm.isProtectedOrSystem -> "System"
                                            perm.isRuntime -> "Runtime"
                                            else -> "Special"
                                        },
                                        fontSize = 9.sp,
                                        color = if (perm.isProtectedOrSystem) AccentAmber else TextSecondary
                                    )
                                }
                                Switch(
                                    checked = perm.isGranted,
                                    onCheckedChange = { onTogglePermission(perm) },
                                    modifier = Modifier.scale(0.78f),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = AccentGreen,
                                        uncheckedTrackColor = SurfaceVariantDark
                                    )
                                )
                            }
                            if (idx < permissions.lastIndex) {
                                HorizontalDivider(thickness = 0.5.dp, color = BorderDark, modifier = Modifier.padding(start = 10.dp))
                            }
                        }
                    }
                }
            } else {
                val aiAudit = remember(app, resourceHistory) {
                    LocalThreatAnalyzer.analyzeAppActivity(app, resourceHistory)
                }
                val auditTint = when (aiAudit.level) {
                    RiskLevel.HIGH -> AccentRed
                    RiskLevel.MEDIUM -> AccentAmber
                    RiskLevel.LOW -> AccentGreen
                }
                Surface(
                    color = auditTint.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 5.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                        Text(
                            "AI Audit • ${aiAudit.headline}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = auditTint
                        )
                        aiAudit.bullets.take(2).forEach { b ->
                            Text("• $b", fontSize = 9.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (resourceHistory.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No recorded resource access yet (ensure Shizuku is active)",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                } else {
                    Surface(
                        color = SurfaceDark,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        LazyColumn(contentPadding = PaddingValues(vertical = 0.dp)) {
                            itemsIndexed(resourceHistory) { idx, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                item.op,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            StatusBadge(
                                                item.state,
                                                if (item.state == "BG" || item.state == "FGS") AccentAmber else AccentCyan
                                            )
                                        }
                                        val detailText = buildString {
                                            if (item.lastAccess.isNotEmpty()) append("Used: ${item.lastAccess}")
                                            if (item.duration.isNotEmpty()) append(" (${item.duration})")
                                            if (item.lastReject.isNotEmpty()) {
                                                if (isNotEmpty()) append("  •  ")
                                                append("Blocked: ${item.lastReject}")
                                            }
                                        }
                                        Text(
                                            detailText,
                                            fontSize = 9.5.sp,
                                            color = TextSecondary
                                        )
                                    }
                                    StatusBadge(
                                        item.mode.uppercase(),
                                        when (item.mode) {
                                            "allow", "foreground" -> AccentGreen
                                            "ignore", "deny" -> AccentRed
                                            else -> TextSecondary
                                        }
                                    )
                                }
                                if (idx < resourceHistory.lastIndex) {
                                    HorizontalDivider(thickness = 0.5.dp, color = BorderDark, modifier = Modifier.padding(start = 10.dp))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun CupertinoActionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(SurfaceDark)
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(15.dp))
        Spacer(Modifier.height(1.dp))
        Text(label, fontSize = 9.sp, lineHeight = 10.sp, fontWeight = FontWeight.Medium, color = tint)
    }
}

@Composable
private fun AppOpRow(item: AppOpItem, onSetMode: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(item.label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
            Text(item.op, fontSize = 9.sp, color = TextSecondary)
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(7.dp))
                .background(SurfaceVariantDark)
                .padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            listOf("allow" to "A", "ignore" to "I", "deny" to "D").forEach { (mode, short) ->
                val selected = item.mode == mode
                val color = when (mode) {
                    "allow" -> AccentGreen
                    "ignore" -> AccentAmber
                    else -> AccentRed
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (selected) color else Color.Transparent)
                        .clickable { onSetMode(mode) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        short,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color.White else TextSecondary
                    )
                }
            }
        }
    }
}
