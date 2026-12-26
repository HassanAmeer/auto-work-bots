package com.sysguard.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import kotlin.math.roundToInt

/**
 * Hidden Dual-PIN Login:
 * - "786"  -> Real Security Hub & Encrypted Vault
 * - "0000" -> Decoy / Fake empty Vault
 */
@Composable
fun PinLockScreen(
    onRealUnlock: () -> Unit,
    onDecoyUnlock: () -> Unit,
    onCancel: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var shakeTrigger by remember { mutableIntStateOf(0) }
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            val sequence = listOf(-18f, 18f, -12f, 12f, -6f, 6f, 0f)
            for (target in sequence) {
                shakeOffset.animateTo(target, tween(45))
            }
        }
    }

    fun submit() {
        when (pin) {
            "786" -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onRealUnlock()
            }
            "0000" -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onDecoyUnlock()
            }
            else -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                error = "Target out of range. Enter a valid MB limit."
                pin = ""
                shakeTrigger++
            }
        }
    }

    fun appendDigit(d: String) {
        if (pin.length >= 6) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        error = null
        pin += d
        if (pin == "0000") {
            onDecoyUnlock()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        // Subtle ambient top glow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            AccentCyan.copy(alpha = 0.12f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Top close pill
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 18.dp, end = 18.dp)
                .size(34.dp)
                .clip(CircleShape)
                .background(SurfaceDark.copy(alpha = 0.9f))
                .border(0.6.dp, BorderDark.copy(alpha = 0.6f), CircleShape)
                .clickable(onClick = onCancel),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Close",
                tint = TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Gradient RAM/Cache Badge
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            if (error != null) listOf(AccentRed, AccentRed.copy(alpha = 0.7f))
                            else listOf(AccentCyan, AccentPurple)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Memory,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(
                "Custom Cache Limit",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                letterSpacing = (-0.3).sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = error ?: "Enter target MB to free from RAM",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (error != null) AccentRed else TextSecondary
            )

            Spacer(Modifier.height(18.dp))

            // Disguised MB input display (with shake feedback on mismatch)
            val borderColor by animateColorAsState(
                targetValue = when {
                    error != null -> AccentRed
                    pin.isNotEmpty() -> AccentCyan
                    else -> BorderDark.copy(alpha = 0.7f)
                },
                animationSpec = tween(140),
                label = "mbBorder"
            )
            Box(
                modifier = Modifier
                    .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                    .fillMaxWidth(0.76f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceDark)
                    .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = pin.ifEmpty { "0" },
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (pin.isEmpty()) TextSecondary.copy(alpha = 0.45f) else TextPrimary,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "MB",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (pin.isEmpty()) TextSecondary.copy(alpha = 0.45f) else AccentCyan,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(26.dp))

            // iOS Cupertino Passcode Keypad
            val rows = listOf(
                listOf("1" to "", "2" to "ABC", "3" to "DEF"),
                listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
                listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ")
            )
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                rows.forEach { r ->
                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        r.forEach { (digit, letters) ->
                            KeypadCircle(
                                digit = digit,
                                letters = letters,
                                onClick = { appendDigit(digit) }
                            )
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Backspace
                    ActionKeypadButton(
                        backgroundColor = SurfaceDark,
                        onClick = {
                            if (pin.isNotEmpty()) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                pin = pin.dropLast(1)
                            }
                            error = null
                        }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Delete",
                            tint = if (pin.isNotEmpty()) TextPrimary else TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    KeypadCircle(
                        digit = "0",
                        letters = "+",
                        onClick = { appendDigit("0") }
                    )

                    // Confirm / Unlock button (needed for 3-digit PIN 786)
                    val ready = pin.isNotEmpty()
                    val confirmBg by animateColorAsState(
                        targetValue = if (ready) AccentGreen else SurfaceDark,
                        animationSpec = tween(180),
                        label = "confirmBg"
                    )
                    ActionKeypadButton(
                        backgroundColor = confirmBg,
                        onClick = { if (ready) submit() }
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "Unlock",
                            tint = if (ready) Color.White else TextSecondary.copy(alpha = 0.7f),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    Icons.Default.Speed,
                    contentDescription = null,
                    tint = TextSecondary.copy(alpha = 0.7f),
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    "Custom memory threshold • Safe trim",
                    fontSize = 10.5.sp,
                    color = TextSecondary.copy(alpha = 0.75f)
                )
            }
        }
    }
}

@Composable
private fun KeypadCircle(
    digit: String,
    letters: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "keyScale"
    )
    val bg by animateColorAsState(
        targetValue = if (pressed) SurfaceVariantDark else SurfaceDark,
        animationSpec = tween(80),
        label = "keyBg"
    )

    Box(
        modifier = Modifier
            .size(72.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(bg)
            .border(0.7.dp, BorderDark.copy(alpha = 0.6f), CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                digit,
                fontSize = 27.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary,
                lineHeight = 28.sp
            )
            if (letters.isNotEmpty()) {
                Text(
                    letters,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary,
                    letterSpacing = 1.4.sp
                )
            }
        }
    }
}

@Composable
private fun ActionKeypadButton(
    backgroundColor: Color,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "actionScale"
    )

    Box(
        modifier = Modifier
            .size(72.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(backgroundColor)
            .border(0.7.dp, BorderDark.copy(alpha = 0.45f), CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * Convincing Decoy Vault matching the real Private Vault layout.
 */
@Composable
fun DecoyVaultScreen(onBack: () -> Unit) {
    val categories = listOf("All", "Images", "Videos", "Files")
    var selectedTab by remember { mutableStateOf("All") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        // Header Summary Card mirroring the real VaultScreen
        Surface(
            color = SurfaceDark,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(0.6.dp, BorderDark.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.linearGradient(listOf(AccentPurple, AccentCyan))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Private Vault", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("0 Photos  •  0 Videos  •  0 Files", fontSize = 10.5.sp, color = TextSecondary)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(AccentCyan.copy(alpha = 0.14f))
                        .clickable(onClick = onBack)
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Text("Lock", color = AccentCyan, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Segmented Filter Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(SurfaceDark)
                .border(0.5.dp, BorderDark.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                .padding(3.dp)
        ) {
            categories.forEach { cat ->
                val selected = cat == selectedTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) SurfaceVariantDark else Color.Transparent)
                        .clickable { selectedTab = cat }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        cat,
                        color = if (selected) TextPrimary else TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(SurfaceDark)
                    .border(0.6.dp, BorderDark.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text("No hidden items", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Spacer(Modifier.height(4.dp))
            Text("Your encrypted gallery is currently empty.", fontSize = 11.5.sp, color = TextSecondary)
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(AccentCyan.copy(alpha = 0.14f))
                    .clickable(onClick = onBack)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(14.dp))
                Text("Return to Cleaner", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = AccentCyan)
            }
        }

        Spacer(Modifier.weight(1f))
    }
}
