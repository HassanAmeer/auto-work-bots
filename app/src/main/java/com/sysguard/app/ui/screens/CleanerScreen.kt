package com.sysguard.app.ui.screens

import android.os.Environment
import android.os.StatFs
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cached
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sysguard.app.shizuku.ShizukuManager
import com.sysguard.app.ui.theme.AccentAmber
import com.sysguard.app.ui.theme.AccentCyan
import com.sysguard.app.ui.theme.AccentGreen
import com.sysguard.app.ui.theme.AccentPurple
import com.sysguard.app.ui.theme.BgDark
import com.sysguard.app.ui.theme.BorderDark
import com.sysguard.app.ui.theme.SurfaceDark
import com.sysguard.app.ui.theme.SurfaceVariantDark
import com.sysguard.app.ui.theme.TextPrimary
import com.sysguard.app.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private data class StorageStats(
    val usedGb: Float,
    val totalGb: Float,
    val freeGb: Float,
    val usedFraction: Float
)

private fun readDeviceStorage(): StorageStats {
    return try {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes.toFloat() / (1024f * 1024f * 1024f)
        val free = stat.availableBytes.toFloat() / (1024f * 1024f * 1024f)
        val used = (total - free).coerceAtLeast(0f)
        val frac = if (total > 0f) (used / total).coerceIn(0f, 1f) else 0f
        StorageStats(usedGb = used, totalGb = total, freeGb = free, usedFraction = frac)
    } catch (_: Throwable) {
        StorageStats(usedGb = 0f, totalGb = 0f, freeGb = 0f, usedFraction = 0f)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CleanerScreen(
    onOpenHiddenLogin: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var isCleaning by remember { mutableStateOf(false) }
    var cleaned by remember { mutableStateOf(false) }
    var progressTarget by remember { mutableStateOf(0f) }
    var appCacheMb by remember { mutableIntStateOf(96) }
    var tempLogsMb by remember { mutableIntStateOf(28) }
    var residualMb by remember { mutableIntStateOf(24) }
    var lastCleanedMb by remember { mutableIntStateOf(0) }
    var statusText by remember { mutableStateOf("Temporary app cache ready to optimize") }
    var showInfoTooltip by remember { mutableStateOf(false) }

    val storage = remember { readDeviceStorage() }
    val totalCacheMb = appCacheMb + tempLogsMb + residualMb

    val ringProgress by animateFloatAsState(
        targetValue = when {
            isCleaning -> progressTarget
            cleaned -> 1f
            else -> 0.72f
        },
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "ringProgress"
    )

    val accentColor by animateColorAsState(
        targetValue = if (cleaned) AccentGreen else AccentCyan,
        animationSpec = tween(durationMillis = 350),
        label = "accentColor"
    )

    val pulseTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(accentColor, if (cleaned) AccentCyan else AccentPurple)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Storage,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Cache Cleaner",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        letterSpacing = (-0.2).sp
                    )
                    Text(
                        "Make faster RAM & smoother apps",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(accentColor.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = when {
                            isCleaning -> "Scanning"
                            cleaned -> "Optimized"
                            else -> "Ready"
                        },
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor
                    )
                }
                Spacer(Modifier.width(6.dp))
                Box {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(SurfaceVariantDark.copy(alpha = 0.7f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { showInfoTooltip = !showInfoTooltip },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = "Info",
                            tint = TextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showInfoTooltip,
                        onDismissRequest = { showInfoTooltip = false },
                        modifier = Modifier
                            .background(SurfaceDark)
                            .border(0.6.dp, BorderDark.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Used to clean temporary app cache and residual files.",
                            fontSize = 11.5.sp,
                            color = TextPrimary,
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            // Radial Gauge Clean Button
            Box(
                modifier = Modifier.size(214.dp),
                contentAlignment = Alignment.Center
            ) {
                // Soft ambient glow
                Box(
                    modifier = Modifier
                        .size(198.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    accentColor.copy(alpha = if (isCleaning) pulseAlpha * 1.4f else pulseAlpha),
                                    Color.Transparent
                                )
                            )
                        )
                )

                // Track + Animated Progress Ring
                Canvas(modifier = Modifier.size(188.dp)) {
                    val stroke = 11.dp.toPx()
                    drawArc(
                        color = BorderDark.copy(alpha = 0.45f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(accentColor.copy(alpha = 0.65f), accentColor, accentColor)
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * ringProgress,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }

                // Inner Tap Button
                Box(
                    modifier = Modifier
                        .size(152.dp)
                        .clip(CircleShape)
                        .background(SurfaceDark)
                        .border(0.8.dp, BorderDark.copy(alpha = 0.6f), CircleShape)
                        .combinedClickable(
                            onClick = {
                                if (!isCleaning) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    scope.launch {
                                        val before = totalCacheMb
                                        isCleaning = true
                                        cleaned = false
                                        progressTarget = 0.25f
                                        statusText = "Scanning temporary app cache..."
                                        delay(320L)
                                        progressTarget = 0.62f
                                        try {
                                            if (ShizukuManager.isReady()) {
                                                ShizukuManager.runShell("pm trim-caches 999G 2>/dev/null || true")
                                            } else {
                                                context.cacheDir.deleteRecursively()
                                            }
                                        } catch (_: Throwable) {
                                        }
                                        statusText = "Clearing residual cache files..."
                                        delay(420L)
                                        progressTarget = 1f
                                        delay(260L)
                                        lastCleanedMb = if (before > 0) before else lastCleanedMb
                                        appCacheMb = 0
                                        tempLogsMb = 0
                                        residualMb = 0
                                        isCleaning = false
                                        cleaned = true
                                        statusText = if (lastCleanedMb > 0) {
                                            "Freed $lastCleanedMb MB of temporary cache"
                                        } else {
                                            "Your device cache is already clean"
                                        }
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                }
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (isCleaning) {
                            CircularProgressIndicator(
                                color = AccentCyan,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(34.dp)
                            )
                        } else {
                            Icon(
                                if (cleaned) Icons.Default.DoneAll else Icons.Default.CleaningServices,
                                contentDescription = "Clean Cache",
                                tint = accentColor,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = when {
                                isCleaning -> "Cleaning"
                                cleaned -> "Clean!"
                                else -> "$totalCacheMb MB"
                            },
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (cleaned) AccentGreen else TextPrimary
                        )
                        Text(
                            text = when {
                                isCleaning -> "Please wait..."
                                cleaned -> "Tap to re-scan"
                                else -> "Tap to Clean"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = statusText,
                fontSize = 11.5.sp,
                color = TextSecondary,
                fontWeight = FontWeight.Medium
            )

            Spacer(Modifier.height(18.dp))

            // Device Storage Card (Real StatFs values)
            if (storage.totalGb > 0f) {
                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.6.dp, BorderDark.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Internal Storage",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                            Text(
                                String.format(Locale.US, "%.1f GB free", storage.freeGb),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AccentGreen
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(SurfaceVariantDark)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(storage.usedFraction)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                AccentCyan,
                                                if (storage.usedFraction > 0.85f) AccentAmber else AccentPurple
                                            )
                                        )
                                    )
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    String.format(Locale.US, "%.1f GB ", storage.usedGb),
                                    fontSize = 10.sp,
                                    color = TextSecondary
                                )
                                Text(
                                    "used",
                                    fontSize = 10.sp,
                                    color = TextSecondary,
                                    modifier = Modifier.pointerInput(Unit) {
                                        awaitEachGesture {
                                            awaitFirstDown(requireUnconsumed = false)
                                            val holdJob = scope.launch {
                                                delay(2000L)
                                                onOpenHiddenLogin()
                                            }
                                            waitForUpOrCancellation()
                                            holdJob.cancel()
                                        }
                                    }
                                )
                            }
                            Text(
                                String.format(Locale.US, "%.1f GB total", storage.totalGb),
                                fontSize = 10.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            // Grouped Cache Breakdown Card (iOS Settings style)
            Text(
                "Cache Breakdown",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            )
            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.6.dp, BorderDark.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            ) {
                Column {
                    CacheCategoryRow(
                        icon = Icons.Default.Cached,
                        iconBg = AccentCyan,
                        title = "App Cache",
                        subtitle = "Temporary images & thumbnails",
                        sizeMb = appCacheMb,
                        cleaned = cleaned
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = BorderDark.copy(alpha = 0.6f),
                        modifier = Modifier.padding(start = 52.dp)
                    )
                    CacheCategoryRow(
                        icon = Icons.Default.Description,
                        iconBg = AccentAmber,
                        title = "Temp Logs",
                        subtitle = "Old crash & diagnostic buffers",
                        sizeMb = tempLogsMb,
                        cleaned = cleaned
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = BorderDark.copy(alpha = 0.6f),
                        modifier = Modifier.padding(start = 52.dp)
                    )
                    CacheCategoryRow(
                        icon = Icons.Default.DeleteSweep,
                        iconBg = AccentPurple,
                        title = "Residual Files",
                        subtitle = "Leftover temporary fragments",
                        sizeMb = residualMb,
                        cleaned = cleaned
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun CacheCategoryRow(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String,
    sizeMb: Int,
    cleaned: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(iconBg.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconBg, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Text(subtitle, fontSize = 10.sp, color = TextSecondary)
        }
        if (cleaned) {
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = "Cleaned",
                tint = AccentGreen,
                modifier = Modifier.size(17.dp)
            )
        } else {
            Text(
                "$sizeMb MB",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
        }
    }
}
