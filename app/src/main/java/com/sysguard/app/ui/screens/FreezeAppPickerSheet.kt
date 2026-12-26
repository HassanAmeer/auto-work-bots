package com.sysguard.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import com.sysguard.app.ui.theme.AccentCyan
import com.sysguard.app.ui.theme.BorderDark
import com.sysguard.app.ui.theme.SurfaceVariantDark
import com.sysguard.app.ui.theme.TextPrimary
import com.sysguard.app.ui.theme.TextSecondary

data class PickerAppItem(
    val packageName: String,
    val name: String,
    val isSystem: Boolean,
    val isEnabled: Boolean = true
)

private enum class PickerFilter(val label: String) {
    ALL("All"),
    USER("User"),
    SYSTEM("System")
}

private fun pickerDrawableToBitmap(drawable: Drawable, sizePx: Int = 96): Bitmap {
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bmp
}

/**
 * Shared Cupertino Multi-Select Bottom Sheet content used by BOTH:
 *  - FreezeFolderScreen (inside ModalBottomSheet)
 *  - FreezeWidgetPickerActivity (directly on top of Home Screen wallpaper when tapping `+` on widget)
 */
@Composable
fun FreezeAppPickerSheetContent(
    candidates: List<PickerAppItem>,
    isLoading: Boolean = false,
    onDismiss: () -> Unit,
    onConfirmFreeze: (List<String>) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(PickerFilter.ALL) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }

    val filtered = remember(candidates, searchQuery, filter) {
        candidates.filter { app ->
            val matchFilter = when (filter) {
                PickerFilter.ALL -> true
                PickerFilter.USER -> !app.isSystem
                PickerFilter.SYSTEM -> app.isSystem
            }
            val matchSearch = searchQuery.isBlank() ||
                app.name.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true)
            matchFilter && matchSearch
        }
    }

    val allFilteredSelected = remember(filtered, selected) {
        filtered.isNotEmpty() && filtered.all { it.packageName in selected }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        // Grabber Handle
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(36.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(TextSecondary.copy(alpha = 0.4f))
        )
        Spacer(Modifier.height(10.dp))

        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(AccentCyan.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.AcUnit, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Add Apps to Freeze Folder",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    if (selected.isEmpty()) "Select one or more apps to freeze strictly"
                    else "${selected.size} app(s) selected",
                    fontSize = 10.sp,
                    color = if (selected.isEmpty()) TextSecondary else AccentCyan
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(SurfaceVariantDark)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary, modifier = Modifier.size(15.dp))
            }
        }

        Spacer(Modifier.height(10.dp))

        // Search Field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search apps...", fontSize = 11.5.sp, color = TextSecondary) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextSecondary) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Clear",
                        modifier = Modifier
                            .size(15.dp)
                            .clickable { searchQuery = "" },
                        tint = TextSecondary
                    )
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(11.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentCyan,
                unfocusedBorderColor = BorderDark,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            )
        )

        Spacer(Modifier.height(8.dp))

        // Filter Chips + Select All Toggle Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PickerFilter.values().forEach { pf ->
                val active = filter == pf
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) AccentCyan else SurfaceVariantDark)
                        .clickable { filter = pf }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        pf.label,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) Color.White else TextSecondary
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            // Select All / Clear button
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .border(
                        0.8.dp,
                        if (allFilteredSelected) AccentCyan else BorderDark,
                        RoundedCornerShape(8.dp)
                    )
                    .background(if (allFilteredSelected) AccentCyan.copy(alpha = 0.14f) else Color.Transparent)
                    .clickable(enabled = filtered.isNotEmpty()) {
                        selected = if (allFilteredSelected) {
                            selected - filtered.map { it.packageName }.toSet()
                        } else {
                            selected + filtered.map { it.packageName }
                        }
                    }
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(if (allFilteredSelected) AccentCyan else Color.Transparent)
                        .border(
                            1.dp,
                            if (allFilteredSelected) AccentCyan else TextSecondary.copy(alpha = 0.7f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (allFilteredSelected) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(9.dp))
                    }
                }
                Text(
                    if (allFilteredSelected) "Clear" else "Select All",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (allFilteredSelected) AccentCyan else TextPrimary
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Scrollable App List
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = AccentCyan, modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
            }
        } else if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("No matching apps found", fontSize = 11.5.sp, color = TextSecondary)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .height(320.dp)
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    val isSelected = app.packageName in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) AccentCyan.copy(alpha = 0.11f) else Color.Transparent)
                            .clickable {
                                selected = if (isSelected) selected - app.packageName else selected + app.packageName
                            }
                            .padding(vertical = 7.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PickerAppIcon(packageName = app.packageName, size = 34.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    app.name,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (app.isSystem) {
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        "SYS",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextSecondary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(SurfaceVariantDark)
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                app.packageName,
                                fontSize = 9.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        // Radio/Checkmark Selection Circle
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) AccentCyan else Color.Transparent)
                                .border(
                                    1.6.dp,
                                    if (isSelected) AccentCyan else TextSecondary.copy(alpha = 0.5f),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.4.dp, color = BorderDark.copy(alpha = 0.35f))
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Sticky Bottom Action Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .weight(0.4f)
                    .height(40.dp),
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SurfaceVariantDark),
                contentPadding = PaddingValues(0.dp)
            ) {
                Text("Cancel", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            Button(
                onClick = { onConfirmFreeze(selected.toList()) },
                enabled = selected.isNotEmpty(),
                modifier = Modifier
                    .weight(0.6f)
                    .height(40.dp),
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentCyan,
                    disabledContainerColor = SurfaceVariantDark
                ),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(Icons.Default.AcUnit, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    if (selected.isEmpty()) "Select Apps" else "Freeze Selected (${selected.size})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun PickerAppIcon(packageName: String, size: androidx.compose.ui.unit.Dp) {
    val context = LocalContext.current
    val bmp = remember(packageName) {
        try {
            val d = context.packageManager.getApplicationIcon(packageName)
            pickerDrawableToBitmap(d, 96)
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
                .clip(RoundedCornerShape(10.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
                .background(SurfaceVariantDark),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.AcUnit, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(size * 0.5f))
        }
    }
}
