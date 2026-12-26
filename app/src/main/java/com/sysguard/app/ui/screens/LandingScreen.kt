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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sysguard.app.data.ShizukuState
import com.sysguard.app.ui.theme.AccentAmber
import com.sysguard.app.ui.theme.AccentCyan
import com.sysguard.app.ui.theme.AccentGreen
import com.sysguard.app.ui.theme.AccentPurple
import com.sysguard.app.ui.theme.AccentRed
import com.sysguard.app.ui.theme.BgDark
import com.sysguard.app.ui.theme.SurfaceDark
import com.sysguard.app.ui.theme.TextPrimary
import com.sysguard.app.ui.theme.TextSecondary

@Composable
fun LandingScreen(
    totalApps: Int,
    runningCount: Int,
    riskyCount: Int,
    vaultCount: Int,
    frozenCount: Int,
    shizukuState: ShizukuState,
    onOpenSecurity: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenFreeze: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .padding(horizontal = 14.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(8.dp))

        // Compact Cupertino Hero Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AccentCyan.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Shield,
                    contentDescription = null,
                    tint = AccentCyan,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    "Smoother",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    "App Security & Private Encrypted Vault",
                    fontSize = 11.5.sp,
                    color = TextSecondary
                )
            }
        }

        // Live Status Pill
        val (statusText, statusColor) = when (shizukuState) {
            ShizukuState.READY -> "Shizuku Active  •  $runningCount Running  •  $riskyCount Risky" to AccentGreen
            ShizukuState.PERMISSION_NEEDED -> "Shizuku Ready — Tap Security to Grant" to AccentAmber
            ShizukuState.NOT_RUNNING -> "Shizuku Offline — Vault Works Fully Offline" to AccentRed
        }
        Surface(
            color = statusColor.copy(alpha = 0.14f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = statusText,
                color = statusColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }

        Spacer(Modifier.height(4.dp))

        // Card 1: Security Application
        HubModuleCard(
            icon = Icons.Default.Security,
            tint = AccentCyan,
            title = "Security Guard",
            subtitle = "Apps, Auto-Block, Idle Stop, Logs, AppOps, Risk Audit & Lockdown",
            badge = "$totalApps APPS",
            stats = listOf(
                "$runningCount Live" to AccentGreen,
                "$riskyCount Risky" to AccentRed
            ),
            onClick = onOpenSecurity
        )

        // Card 2: Private Vault (Gallery / Files Hider)
        HubModuleCard(
            icon = Icons.Default.FolderOff,
            tint = AccentPurple,
            title = "Private Vault",
            subtitle = "Hide & AES-256 encrypt Photos, Videos & Files with optional path restore",
            badge = "$vaultCount HIDDEN",
            stats = listOf(
                "AES-256" to AccentPurple,
                "Path / .Dot" to AccentCyan
            ),
            onClick = onOpenVault
        )

        // Card 3: Freeze Folder (OS-Level App Freezer & Mini Launcher)
        HubModuleCard(
            icon = Icons.Default.AcUnit,
            tint = AccentGreen,
            title = "Freeze Folder",
            subtitle = "Drop apps inside to strictly freeze via OS until you unfreeze & open",
            badge = "$frozenCount FROZEN",
            stats = listOf(
                "Strict Disable" to AccentCyan,
                "Pin Shortcut" to AccentGreen
            ),
            onClick = onOpenFreeze
        )

        Spacer(Modifier.weight(1f))

        Text(
            "100% On-Device  •  Zero Cloud Uploads  •  Cupertino UI",
            fontSize = 10.sp,
            color = TextSecondary,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

@Composable
private fun HubModuleCard(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    badge: String,
    stats: List<Pair<String, Color>>,
    onClick: () -> Unit
) {
    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(tint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        StatusBadge(badge, tint)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(subtitle, fontSize = 11.sp, lineHeight = 14.sp, color = TextSecondary)
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                stats.forEach { (label, color) ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(color.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = color)
                    }
                }
            }
        }
    }
}
