package com.sysguard.app.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sysguard.app.data.AppInfoItem
import com.sysguard.app.data.LogEntry
import com.sysguard.app.data.LogLevel
import com.sysguard.app.data.LogRetention
import com.sysguard.app.data.RiskLevel
import com.sysguard.app.data.ThreatSummary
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
fun LogsScreen(
    logs: List<LogEntry>,
    targetPackage: String?,
    targetApp: AppInfoItem?,
    pinnedApps: List<AppInfoItem>,
    levelFilter: LogLevel,
    searchQuery: String,
    note: String?,
    isLoading: Boolean,
    retention: LogRetention,
    threatSummary: ThreatSummary,
    onRetentionChange: (LogRetention) -> Unit,
    onExportLogs: (String) -> Unit,
    onSelectAppLogs: (String?) -> Unit,
    onRemovePinnedApp: (String) -> Unit,
    onLevelChange: (LogLevel) -> Unit,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onClearBuffer: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showMoreMenu by remember { mutableStateOf(false) }
    var expandRetention by remember { mutableStateOf(false) }
    var expandExport by remember { mutableStateOf(false) }

    val shareLogsAction = {
        val text = logs.joinToString("\n") { it.raw }.ifBlank { "No logs available." }
        val subject = if (targetPackage == null) {
            "Smoother Global Logs (${retention.label})"
        } else {
            "Smoother Logs - ${targetApp?.name ?: targetPackage} (${retention.label})"
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text.take(180_000))
        }
        context.startActivity(Intent.createChooser(intent, "Share Logs"))
    }

    val copyLogsAction = {
        clipboard.setText(AnnotatedString(logs.joinToString("\n") { it.raw }))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp)
    ) {
        Spacer(Modifier.height(4.dp))

        // Clean, slim header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(SurfaceDark)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (targetPackage != null) {
                AppIconImage(drawable = targetApp?.icon, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(6.dp))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = targetApp?.name ?: if (targetPackage == null) "All Apps Logs" else targetPackage.substringAfterLast('.'),
                        fontSize = 11.5.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (targetPackage == null) AccentCyan else TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    // Small retention badge (e.g. "7 Days")
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(AccentCyan.copy(alpha = 0.16f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = retention.label,
                            color = AccentCyan,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = targetPackage ?: note ?: "${logs.size} lines",
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(4.dp))
            CupertinoIconPill(Icons.Default.ContentCopy, TextSecondary, copyLogsAction, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(3.dp))
            CupertinoIconPill(Icons.Default.Share, AccentCyan, shareLogsAction, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(3.dp))
            CupertinoIconPill(Icons.Default.Refresh, AccentCyan, onRefresh, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(3.dp))
            Box {
                CupertinoIconPill(
                    Icons.Default.MoreVert,
                    TextSecondary,
                    {
                        showMoreMenu = true
                        expandRetention = false
                        expandExport = false
                    },
                    modifier = Modifier.size(24.dp)
                )
                DropdownMenu(
                    expanded = showMoreMenu,
                    onDismissRequest = { showMoreMenu = false },
                    containerColor = SurfaceDark
                ) {
                    // Collapsible "Save Logs For" section
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Save Logs For: ${retention.label}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                        },
                        trailingIcon = {
                            Icon(
                                if (expandRetention) Icons.Default.KeyboardArrowDown
                                else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        onClick = { expandRetention = !expandRetention }
                    )
                    if (expandRetention) {
                        LogRetention.entries.forEach { option ->
                            val selected = option == retention
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "   ${option.label}",
                                        fontSize = 11.5.sp,
                                        color = if (selected) AccentCyan else TextSecondary,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                trailingIcon = if (selected) {
                                    {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            tint = AccentCyan,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    onRetentionChange(option)
                                    expandRetention = false
                                }
                            )
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = BorderDark)

                    // Collapsible "Export / Download" section
                    DropdownMenuItem(
                        text = {
                            Text("Export / Download", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Download, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(16.dp))
                        },
                        trailingIcon = {
                            Icon(
                                if (expandExport) Icons.Default.KeyboardArrowDown
                                else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        onClick = { expandExport = !expandExport }
                    )
                    if (expandExport) {
                        listOf(
                            "json" to "   JSON (.json)",
                            "csv" to "   CSV (.csv)",
                            "log" to "   Plain Text (.log)"
                        ).forEach { (fmt, label) ->
                            DropdownMenuItem(
                                text = { Text(label, fontSize = 11.5.sp, color = TextSecondary) },
                                onClick = {
                                    onExportLogs(fmt)
                                    showMoreMenu = false
                                }
                            )
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = BorderDark)

                    DropdownMenuItem(
                        text = { Text("Share Current Logs", fontSize = 12.sp, color = TextPrimary) },
                        leadingIcon = {
                            Icon(Icons.Default.Share, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(16.dp))
                        },
                        onClick = {
                            shareLogsAction()
                            showMoreMenu = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Copy Current Logs", fontSize = 12.sp, color = TextPrimary) },
                        leadingIcon = {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                        },
                        onClick = {
                            copyLogsAction()
                            showMoreMenu = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Clear Logcat Buffer", fontSize = 12.sp, color = AccentRed) },
                        leadingIcon = {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = AccentRed, modifier = Modifier.size(16.dp))
                        },
                        onClick = {
                            onClearBuffer()
                            showMoreMenu = false
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(5.dp))

        // Search bar
        CupertinoSearchField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = "Filter tag or message",
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(4.dp))

        // Offline Local AI Threat Summary strip
        val aiTint = when (threatSummary.level) {
            RiskLevel.HIGH -> AccentRed
            RiskLevel.MEDIUM -> AccentAmber
            RiskLevel.LOW -> AccentGreen
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(aiTint.copy(alpha = 0.13f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "AI",
                color = aiTint,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(aiTint.copy(alpha = 0.22f))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "${threatSummary.headline} — ${threatSummary.bullets.firstOrNull().orEmpty()}",
                color = aiTint,
                fontSize = 9.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(4.dp))

        // Logs list fills the middle space
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (isLoading && logs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AccentCyan, strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
                }
            } else if (logs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(note ?: "No logs to display", color = TextSecondary, fontSize = 12.sp)
                }
            } else {
                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(contentPadding = PaddingValues(vertical = 2.dp)) {
                        itemsIndexed(logs) { index, entry ->
                            LogRow(entry)
                            if (index < logs.lastIndex) {
                                HorizontalDivider(thickness = 0.5.dp, color = BorderDark)
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(5.dp))

        // Bottom Bar 1: Horizontal scrollable App Log Tabs (All Apps + selected apps)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            contentPadding = PaddingValues(vertical = 1.dp)
        ) {
            item {
                CupertinoPill(
                    label = "All Apps",
                    selected = targetPackage == null,
                    onClick = { onSelectAppLogs(null) }
                )
            }
            items(pinnedApps, key = { it.packageName }) { app ->
                val selected = targetPackage == app.packageName
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) AccentCyan else SurfaceDark)
                        .clickable { onSelectAppLogs(app.packageName) }
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AppIconImage(drawable = app.icon, modifier = Modifier.size(14.dp))
                    Text(
                        text = app.name.take(14),
                        color = if (selected) Color.White else TextSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1
                    )
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Remove tab",
                        tint = if (selected) Color.White.copy(alpha = 0.85f) else TextSecondary,
                        modifier = Modifier
                            .size(12.dp)
                            .clickable { onRemovePinnedApp(app.packageName) }
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // Bottom Bar 2: Horizontal scrollable Log Level Tabs (All / Verbose / Debug / Info / Warn / Error)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            contentPadding = PaddingValues(bottom = 4.dp)
        ) {
            items(LogLevel.entries) { lvl ->
                CupertinoPill(
                    label = lvl.label,
                    selected = lvl == levelFilter,
                    onClick = { onLevelChange(lvl) }
                )
            }
        }
    }
}

@Composable
private fun LogRow(entry: LogEntry) {
    val levelColor = when (entry.level) {
        LogLevel.ERROR -> AccentRed
        LogLevel.WARN -> AccentAmber
        LogLevel.INFO -> AccentGreen
        LogLevel.DEBUG -> AccentCyan
        else -> TextSecondary
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = entry.level.code,
            color = levelColor,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            modifier = Modifier.width(13.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (entry.timestamp.isNotEmpty()) {
                    Text(
                        text = entry.timestamp,
                        color = TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp
                    )
                }
                Text(
                    text = entry.tag,
                    color = levelColor,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = entry.message,
                color = TextPrimary,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                lineHeight = 13.sp
            )
        }
    }
}
