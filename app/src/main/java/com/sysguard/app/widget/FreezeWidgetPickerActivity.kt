package com.sysguard.app.widget

import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sysguard.app.data.FreezeFolderStore
import com.sysguard.app.shizuku.ShizukuManager
import com.sysguard.app.ui.screens.FreezeAppPickerSheetContent
import com.sysguard.app.ui.screens.PickerAppItem
import com.sysguard.app.ui.theme.SurfaceDark
import com.sysguard.app.ui.theme.SysGuardTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Standalone translucent bottom-sheet picker launched from the Home Screen Widget's `+` button.
 * Has its own taskAffinity and excludeFromRecents=true so it NEVER opens Smoother / Cleaner / PIN!
 */
class FreezeWidgetPickerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ShizukuManager.registerListeners()
        FreezeFolderStore.ensureLoaded(this)

        setContent {
            SysGuardTheme {
                val scope = rememberCoroutineScope()
                var candidates by remember { mutableStateOf<List<PickerAppItem>>(emptyList()) }
                var loading by remember { mutableStateOf(true) }

                LaunchedEffect(Unit) {
                    candidates = withContext(Dispatchers.IO) {
                        val pm = packageManager
                        val existing = FreezeFolderStore.getFolderPackagesSync(this@FreezeWidgetPickerActivity)
                        pm.getInstalledApplications(0)
                            .filter { it.packageName != packageName && it.packageName !in existing }
                            .map { ai ->
                                val isSys = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                                PickerAppItem(
                                    packageName = ai.packageName,
                                    name = pm.getApplicationLabel(ai)?.toString() ?: ai.packageName,
                                    isSystem = isSys,
                                    isEnabled = ai.enabled
                                )
                            }
                            .sortedWith(compareBy<PickerAppItem> { it.isSystem }.thenBy { it.name.lowercase() })
                    }
                    loading = false
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { finish() },
                    contentAlignment = Alignment.BottomCenter
                ) {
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
                            ) { /* consume click */ }
                    ) {
                        FreezeAppPickerSheetContent(
                            candidates = candidates,
                            isLoading = loading,
                            onDismiss = { finish() },
                            onConfirmFreeze = { selectedPkgs ->
                                scope.launch {
                                    val (frozen, total) = FreezeFolderStore.addAndFreezeBatch(
                                        this@FreezeWidgetPickerActivity,
                                        selectedPkgs
                                    )
                                    val msg = if (ShizukuManager.isReady()) {
                                        "Froze $frozen/$total app(s) strictly"
                                    } else {
                                        "Added $total app(s) — start Shizuku to freeze"
                                    }
                                    Toast.makeText(this@FreezeWidgetPickerActivity, msg, Toast.LENGTH_SHORT).show()
                                    finish()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
