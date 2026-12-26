package com.sysguard.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.sysguard.app.data.FreezeFolderStore
import com.sysguard.app.data.RiskLevel
import com.sysguard.app.data.VaultStore
import com.sysguard.app.service.MonitorService
import com.sysguard.app.shizuku.ShizukuManager
import com.sysguard.app.ui.MainViewModel
import com.sysguard.app.ui.screens.AppDetailSheet
import com.sysguard.app.ui.screens.AppsScreen
import com.sysguard.app.ui.screens.CleanerScreen
import com.sysguard.app.ui.screens.DecoyVaultScreen
import com.sysguard.app.ui.screens.EXTRA_OPEN_FREEZE_FOLDER
import com.sysguard.app.ui.screens.FreezeFolderScreen
import com.sysguard.app.ui.screens.LandingScreen
import com.sysguard.app.ui.screens.LogsScreen
import com.sysguard.app.ui.screens.MonitorScreen
import com.sysguard.app.ui.screens.PinLockScreen
import com.sysguard.app.ui.screens.SettingsScreen
import com.sysguard.app.ui.screens.VaultScreen
import com.sysguard.app.ui.theme.AccentCyan
import com.sysguard.app.ui.theme.BarBackground
import com.sysguard.app.ui.theme.BgDark
import com.sysguard.app.ui.theme.BorderDark
import com.sysguard.app.ui.theme.SysGuardTheme
import com.sysguard.app.ui.theme.TextPrimary
import com.sysguard.app.ui.theme.TextSecondary

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            MonitorService.start(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ShizukuManager.registerListeners()
        VaultStore.ensureLoaded(this)
        FreezeFolderStore.ensureLoaded(this)
        val launchedFromNotif = (intent?.getIntExtra(MonitorService.EXTRA_TAB, -1) ?: -1) in 0..3
        val launchedFreeze = intent?.getBooleanExtra(EXTRA_OPEN_FREEZE_FOLDER, false) == true
        handleIntentTab(intent)
        ensureNotificationPermissionAndStartMonitor()

        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            var appSection by rememberSaveable {
                mutableStateOf(
                    when {
                        launchedFreeze -> "freeze"
                        launchedFromNotif -> "security"
                        else -> "cleaner"
                    }
                )
            }

            // Block screenshots & screen recording on PIN / real Vault / Security screens
            LaunchedEffect(appSection) {
                if (appSection == "pin" || appSection == "vault") {
                    window.setFlags(
                        WindowManager.LayoutParams.FLAG_SECURE,
                        WindowManager.LayoutParams.FLAG_SECURE
                    )
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            SysGuardTheme(themeMode = themeMode) {
                val snackbarHostState = remember { SnackbarHostState() }
                val selectedTab by viewModel.selectedTab.collectAsState()
                val shizukuState by viewModel.shizukuState.collectAsState()
                val allApps by viewModel.allApps.collectAsState()
                val vaultItems by VaultStore.items.collectAsState()
                val freezePkgs by FreezeFolderStore.folderPackages.collectAsState()
                val filteredApps by viewModel.filteredApps.collectAsState()
                val runningApps by viewModel.runningApps.collectAsState()
                val selectedCategory by viewModel.selectedCategory.collectAsState()
                val searchQuery by viewModel.searchQuery.collectAsState()
                val selectedPackages by viewModel.selectedPackages.collectAsState()
                val isLoadingApps by viewModel.isLoadingApps.collectAsState()
                val isMonitorRunning by viewModel.isMonitorServiceRunning.collectAsState()

                val logs by viewModel.filteredLogs.collectAsState()
                val logTarget by viewModel.logTargetPackage.collectAsState()
                val logTargetApp by viewModel.logTargetApp.collectAsState()
                val pinnedLogApps by viewModel.pinnedLogApps.collectAsState()
                val logLevel by viewModel.logLevelFilter.collectAsState()
                val logSearch by viewModel.logSearchQuery.collectAsState()
                val logNote by viewModel.logNote.collectAsState()
                val isLoadingLogs by viewModel.isLoadingLogs.collectAsState()
                val logRetention by viewModel.logRetention.collectAsState()
                val logThreatSummary by viewModel.logThreatSummary.collectAsState()
                val isLockdownActive by viewModel.isLockdownActive.collectAsState()
                val safetySnapshots by viewModel.safetySnapshots.collectAsState()
                val idleTimeoutMinutes by viewModel.idleTimeoutMinutes.collectAsState()

                val inspectedApp by viewModel.inspectedApp.collectAsState()
                val inspectedPerms by viewModel.inspectedPermissions.collectAsState()
                val inspectedOps by viewModel.inspectedAppOps.collectAsState()
                val inspectedHistory by viewModel.inspectedHistory.collectAsState()
                val isLoadingDetails by viewModel.isLoadingDetails.collectAsState()

                val message by viewModel.message.collectAsState()

                LaunchedEffect(message) {
                    message?.let {
                        snackbarHostState.showSnackbar(it)
                        viewModel.clearMessage()
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BgDark)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                when (appSection) {
                    "cleaner" -> CleanerScreen(
                        onOpenHiddenLogin = { appSection = "pin" }
                    )
                    "pin" -> PinLockScreen(
                        onRealUnlock = { appSection = "home" },
                        onDecoyUnlock = { appSection = "decoy" },
                        onCancel = { appSection = "cleaner" }
                    )
                    "decoy" -> DecoyVaultScreen(
                        onBack = { appSection = "cleaner" }
                    )
                    "home" -> LandingScreen(
                        totalApps = allApps.size,
                        runningCount = runningApps.size,
                        riskyCount = allApps.count { it.riskLevel == RiskLevel.HIGH || it.riskLevel == RiskLevel.MEDIUM },
                        vaultCount = vaultItems.size,
                        frozenCount = allApps.count { it.packageName in freezePkgs && !it.isEnabled },
                        shizukuState = shizukuState,
                        onOpenSecurity = { appSection = "security" },
                        onOpenVault = { appSection = "vault" },
                        onOpenFreeze = { appSection = "freeze" }
                    )
                    else -> {
                Scaffold(
                    containerColor = BgDark,
                    topBar = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(BarBackground)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .padding(horizontal = 10.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back to Hub",
                                    tint = AccentCyan,
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .size(20.dp)
                                        .clickable { appSection = "home" }
                                )
                                Text(
                                    text = when (appSection) {
                                        "vault" -> "Private Vault"
                                        "freeze" -> "Freeze Folder"
                                        else -> when (selectedTab) {
                                            MonitorService.TAB_RUNNING -> "Running"
                                            MonitorService.TAB_LOGS -> "Logs"
                                            MonitorService.TAB_SETTINGS -> "Settings"
                                            else -> "Security Guard"
                                        }
                                    },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = BorderDark)
                        }
                    },
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (appSection == "security") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(BarBackground)
                        ) {
                            HorizontalDivider(thickness = 0.5.dp, color = BorderDark)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                CupertinoTabItem(
                                    icon = Icons.Default.Apps,
                                    label = "Apps",
                                    selected = selectedTab == MonitorService.TAB_APPS,
                                    onClick = { viewModel.selectTab(MonitorService.TAB_APPS) },
                                    modifier = Modifier.weight(1f)
                                )
                                CupertinoTabItem(
                                    icon = Icons.Default.Memory,
                                    label = "Run (${runningApps.size})",
                                    selected = selectedTab == MonitorService.TAB_RUNNING,
                                    onClick = { viewModel.selectTab(MonitorService.TAB_RUNNING) },
                                    modifier = Modifier.weight(1f)
                                )
                                CupertinoTabItem(
                                    icon = Icons.Default.Description,
                                    label = "Logs",
                                    selected = selectedTab == MonitorService.TAB_LOGS,
                                    onClick = { viewModel.selectTab(MonitorService.TAB_LOGS) },
                                    modifier = Modifier.weight(1f)
                                )
                                CupertinoTabItem(
                                    icon = Icons.Default.Settings,
                                    label = "Settings",
                                    selected = selectedTab == MonitorService.TAB_SETTINGS,
                                    onClick = { viewModel.selectTab(MonitorService.TAB_SETTINGS) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        }
                    }
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        when (appSection) {
                            "vault" -> VaultScreen(
                                onMessage = { msg -> viewModel.showToastMessage(msg) }
                            )
                            "freeze" -> FreezeFolderScreen(
                                allApps = allApps,
                                shizukuState = shizukuState,
                                onRefreshApps = viewModel::refreshAllApps,
                                onMessage = { msg -> viewModel.showToastMessage(msg) }
                            )
                            else -> when (selectedTab) {
                            MonitorService.TAB_APPS -> AppsScreen(
                                apps = filteredApps,
                                selectedCategory = selectedCategory,
                                searchQuery = searchQuery,
                                selectedPackages = selectedPackages,
                                isLoading = isLoadingApps,
                                shizukuState = shizukuState,
                                onCategoryChange = viewModel::setCategory,
                                onSearchChange = viewModel::setSearchQuery,
                                onRefresh = viewModel::refreshAllApps,
                                onRequestShizuku = viewModel::requestShizukuPermission,
                                onToggleSelect = viewModel::toggleSelect,
                                onSelectAll = { viewModel.selectAll(filteredApps.map { it.packageName }) },
                                onClearSelection = viewModel::clearSelection,
                                onStopSelected = viewModel::stopSelectedApps,
                                onAutoBlockSelected = viewModel::autoBlockSelectedApps,
                                onIdleBlockSelected = viewModel::idleBlockSelectedApps,
                                onOpenDetails = viewModel::openAppDetails,
                                onOpenLogs = { viewModel.openLogsForApp(it.packageName) },
                                onStopApp = viewModel::stopApp,
                                onToggleDisable = viewModel::toggleDisableStrictly
                            )

                            MonitorService.TAB_RUNNING -> MonitorScreen(
                                runningApps = runningApps,
                                selectedPackages = selectedPackages,
                                isMonitorServiceRunning = isMonitorRunning,
                                isLockdownActive = isLockdownActive,
                                safetySnapshots = safetySnapshots,
                                shizukuState = shizukuState,
                                onToggleMonitorService = { enable ->
                                    if (enable) ensureNotificationPermissionAndStartMonitor()
                                    else viewModel.toggleMonitorService(false)
                                },
                                onToggleLockdown = viewModel::toggleLockdownMode,
                                onRestoreSnapshot = viewModel::restoreSnapshot,
                                onRefresh = viewModel::refreshAllApps,
                                onRequestShizuku = viewModel::requestShizukuPermission,
                                onToggleSelect = viewModel::toggleSelect,
                                onSelectAllRunning = { viewModel.selectAll(runningApps.map { it.packageName }) },
                                onClearSelection = viewModel::clearSelection,
                                onStopSelected = viewModel::stopSelectedApps,
                                onAutoBlockSelected = viewModel::autoBlockSelectedApps,
                                onIdleBlockSelected = viewModel::idleBlockSelectedApps,
                                onStopApp = viewModel::stopApp,
                                onToggleDisable = viewModel::toggleDisableStrictly,
                                onOpenDetails = viewModel::openAppDetails,
                                onOpenLogs = { viewModel.openLogsForApp(it.packageName) }
                            )

                            MonitorService.TAB_LOGS -> LogsScreen(
                                logs = logs,
                                targetPackage = logTarget,
                                targetApp = logTargetApp,
                                pinnedApps = pinnedLogApps,
                                levelFilter = logLevel,
                                searchQuery = logSearch,
                                note = logNote,
                                isLoading = isLoadingLogs,
                                retention = logRetention,
                                threatSummary = logThreatSummary,
                                onRetentionChange = viewModel::setLogRetention,
                                onExportLogs = viewModel::exportLogs,
                                onSelectAppLogs = { viewModel.openLogsForApp(it) },
                                onRemovePinnedApp = viewModel::removePinnedLogApp,
                                onLevelChange = viewModel::setLogLevelFilter,
                                onSearchChange = viewModel::setLogSearchQuery,
                                onRefresh = viewModel::refreshLogs,
                                onClearBuffer = viewModel::clearDeviceLogs
                            )

                            MonitorService.TAB_SETTINGS -> SettingsScreen(
                                themeMode = themeMode,
                                isMonitorRunning = isMonitorRunning,
                                idleTimeoutMinutes = idleTimeoutMinutes,
                                shizukuState = shizukuState,
                                snapshots = safetySnapshots,
                                onThemeModeChange = viewModel::setThemeMode,
                                onIdleTimeoutChange = viewModel::setIdleTimeoutMinutes,
                                onToggleMonitor = { enable ->
                                    if (enable) ensureNotificationPermissionAndStartMonitor()
                                    else viewModel.toggleMonitorService(false)
                                },
                                onRequestShizuku = viewModel::requestShizukuPermission,
                                onRestoreSnapshot = viewModel::restoreSnapshot
                            )
                        }
                    }
                }

                inspectedApp?.let { app ->
                    AppDetailSheet(
                        app = app,
                        permissions = inspectedPerms,
                        appOps = inspectedOps,
                        resourceHistory = inspectedHistory,
                        isLoading = isLoadingDetails,
                        idleTimeoutMinutes = idleTimeoutMinutes,
                        onDismiss = viewModel::closeAppDetails,
                        onStop = { viewModel.stopApp(app) },
                        onToggleAutoBlock = { viewModel.toggleAutoBlock(app) },
                        onToggleIdleBlock = { viewModel.toggleIdleBlock(app) },
                        onToggleBackgroundData = { viewModel.toggleBackgroundData(app) },
                        onToggleDisableStrictly = { viewModel.toggleDisableStrictly(app) },
                        onUninstallForUser = { viewModel.uninstallForUser(app) },
                        onOpenLogs = { viewModel.openLogsForApp(app.packageName) },
                        onTogglePermission = { perm -> viewModel.togglePermission(app.packageName, perm) },
                        onSetAppOp = { op, mode -> viewModel.setAppOpMode(app.packageName, op, mode) }
                    )
                }
                }
                }
                }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntentTab(intent)
    }

    private fun handleIntentTab(intent: Intent?) {
        val tab = intent?.getIntExtra(MonitorService.EXTRA_TAB, -1) ?: -1
        if (tab in 0..3) {
            viewModel.selectTab(tab)
        }
    }

    private fun ensureNotificationPermissionAndStartMonitor() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                viewModel.toggleMonitorService(true)
            } else {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            viewModel.toggleMonitorService(true)
        }
    }

    override fun onResume() {
        super.onResume()
        ShizukuManager.refreshState()
        viewModel.refreshAllApps()
    }

    override fun onDestroy() {
        ShizukuManager.unregisterListeners()
        super.onDestroy()
    }
}

@androidx.compose.runtime.Composable
private fun CupertinoTabItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (selected) AccentCyan else TextSecondary
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}
