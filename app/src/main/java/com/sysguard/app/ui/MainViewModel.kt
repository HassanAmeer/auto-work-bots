package com.sysguard.app.ui

import android.app.Application
import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.sysguard.app.data.AppCategory
import com.sysguard.app.data.AppInfoItem
import com.sysguard.app.data.AppOpItem
import com.sysguard.app.data.AppRepository
import com.sysguard.app.data.AppThemeMode
import com.sysguard.app.data.AutoBlockStore
import com.sysguard.app.data.LocalThreatAnalyzer
import com.sysguard.app.data.LogEntry
import com.sysguard.app.data.LogLevel
import com.sysguard.app.data.LogRetention
import com.sysguard.app.data.LogRetentionStore
import com.sysguard.app.data.PermissionItem
import com.sysguard.app.data.ResourceAccessItem
import com.sysguard.app.data.RiskLevel
import com.sysguard.app.data.SafetySnapshot
import com.sysguard.app.data.SafetySnapshotStore
import com.sysguard.app.data.ShizukuState
import com.sysguard.app.data.ThemeStore
import com.sysguard.app.data.ThreatSummary
import com.sysguard.app.service.MonitorService
import com.sysguard.app.shizuku.ShizukuManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AppRepository(application)

    val shizukuState: StateFlow<ShizukuState> = ShizukuManager.state
    val isMonitorServiceRunning: StateFlow<Boolean> = MonitorService.isRunning
    val logRetention: StateFlow<LogRetention> = LogRetentionStore.retention
    val safetySnapshots: StateFlow<List<SafetySnapshot>> = SafetySnapshotStore.snapshots
    val themeMode: StateFlow<AppThemeMode> = ThemeStore.mode
    val idleTimeoutMinutes: StateFlow<Int> = AutoBlockStore.idleTimeoutMinutes

    private val _isLockdownActive = MutableStateFlow(false)
    val isLockdownActive: StateFlow<Boolean> = _isLockdownActive.asStateFlow()

    private val _selectedTab = MutableStateFlow(MonitorService.TAB_APPS)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _allApps = MutableStateFlow<List<AppInfoItem>>(emptyList())
    val allApps: StateFlow<List<AppInfoItem>> = _allApps.asStateFlow()

    private val _isLoadingApps = MutableStateFlow(false)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    private val _selectedCategory = MutableStateFlow(AppCategory.ALL)
    val selectedCategory: StateFlow<AppCategory> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedPackages = MutableStateFlow<Set<String>>(emptySet())
    val selectedPackages: StateFlow<Set<String>> = _selectedPackages.asStateFlow()

    // Logs
    private val _logTargetPackage = MutableStateFlow<String?>(null)
    val logTargetPackage: StateFlow<String?> = _logTargetPackage.asStateFlow()

    // Recent / pinned apps shown as horizontal tabs in Logs screen
    private val _pinnedLogPackages = MutableStateFlow<List<String>>(emptyList())
    val pinnedLogPackages: StateFlow<List<String>> = _pinnedLogPackages.asStateFlow()

    private val _logLevelFilter = MutableStateFlow(LogLevel.ALL)
    val logLevelFilter: StateFlow<LogLevel> = _logLevelFilter.asStateFlow()

    private val _logSearchQuery = MutableStateFlow("")
    val logSearchQuery: StateFlow<String> = _logSearchQuery.asStateFlow()

    private val _rawLogs = MutableStateFlow<List<LogEntry>>(emptyList())
    private val _logNote = MutableStateFlow<String?>(null)
    val logNote: StateFlow<String?> = _logNote.asStateFlow()

    private val _isLoadingLogs = MutableStateFlow(false)
    val isLoadingLogs: StateFlow<Boolean> = _isLoadingLogs.asStateFlow()

    // App Detail / Permissions sheet
    private val _inspectedApp = MutableStateFlow<AppInfoItem?>(null)
    val inspectedApp: StateFlow<AppInfoItem?> = _inspectedApp.asStateFlow()

    private val _inspectedPermissions = MutableStateFlow<List<PermissionItem>>(emptyList())
    val inspectedPermissions: StateFlow<List<PermissionItem>> = _inspectedPermissions.asStateFlow()

    private val _inspectedAppOps = MutableStateFlow<List<AppOpItem>>(emptyList())
    val inspectedAppOps: StateFlow<List<AppOpItem>> = _inspectedAppOps.asStateFlow()

    private val _inspectedHistory = MutableStateFlow<List<ResourceAccessItem>>(emptyList())
    val inspectedHistory: StateFlow<List<ResourceAccessItem>> = _inspectedHistory.asStateFlow()

    private val _isLoadingDetails = MutableStateFlow(false)
    val isLoadingDetails: StateFlow<Boolean> = _isLoadingDetails.asStateFlow()

    // Status message
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val filteredApps: StateFlow<List<AppInfoItem>> = combine(
        _allApps,
        _selectedCategory,
        _searchQuery
    ) { apps, category, query ->
        val q = query.trim().lowercase()
        apps.filter { app ->
            AppRepository.matchesCategory(app, category) &&
                (q.isEmpty() || app.name.lowercase().contains(q) || app.packageName.lowercase().contains(q))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val runningApps: StateFlow<List<AppInfoItem>> = combine(_allApps, _searchQuery) { apps, _ ->
        apps.filter { it.isRunning }
            .sortedWith(compareBy<AppInfoItem> { it.isSystem }.thenBy { it.name.lowercase() })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val logTargetApp: StateFlow<AppInfoItem?> = combine(
        _allApps,
        _logTargetPackage
    ) { apps, targetPkg ->
        if (targetPkg == null) null else apps.find { it.packageName == targetPkg }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val pinnedLogApps: StateFlow<List<AppInfoItem>> = combine(
        _allApps,
        _pinnedLogPackages
    ) { apps, pinned ->
        val map = apps.associateBy { it.packageName }
        pinned.mapNotNull { map[it] }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredLogs: StateFlow<List<LogEntry>> = combine(
        _rawLogs,
        _logLevelFilter,
        _logSearchQuery
    ) { logs, level, query ->
        val q = query.trim().lowercase()
        logs.filter { entry ->
            (level == LogLevel.ALL || entry.level == level) &&
                (q.isEmpty() ||
                    entry.tag.lowercase().contains(q) ||
                    entry.message.lowercase().contains(q) ||
                    entry.raw.lowercase().contains(q))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val logThreatSummary: StateFlow<ThreatSummary> = filteredLogs.combine(_logTargetPackage) { logs, _ ->
        LocalThreatAnalyzer.analyzeLogs(logs)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        ThreatSummary(RiskLevel.LOW, "No logs yet", emptyList())
    )

    init {
        LogRetentionStore.ensureLoaded(application)
        SafetySnapshotStore.ensureLoaded(application)
        ThemeStore.ensureLoaded(application)
        AutoBlockStore.ensureLoaded(application)
        refreshAllApps()
    }

    fun setIdleTimeoutMinutes(minutes: Int) {
        AutoBlockStore.setIdleTimeoutMinutes(getApplication(), minutes)
        _message.value = "Idle Auto-Stop timeout set to ${minutes}m"
    }

    fun toggleIdleBlock(app: AppInfoItem) {
        val nowOn = AutoBlockStore.toggleIdleBlock(getApplication(), app.packageName)
        val mins = AutoBlockStore.getIdleTimeoutMinutes(getApplication())
        _message.value = if (nowOn) {
            "${app.name}: Idle Auto-Stop ON (${mins}m)"
        } else {
            "${app.name}: Idle Auto-Stop OFF"
        }
        refreshAllApps()
    }

    fun setThemeMode(mode: AppThemeMode) {
        val ctx = getApplication<Application>()
        ThemeStore.setMode(ctx, mode)
        if (MonitorService.isRunning.value) {
            ctx.startService(android.content.Intent(ctx, MonitorService::class.java).apply {
                action = MonitorService.ACTION_REFRESH
            })
        }
        _message.value = "Theme: ${mode.label}"
    }

    fun cycleThemeMode() {
        val ctx = getApplication<Application>()
        val next = ThemeStore.cycle(ctx)
        if (MonitorService.isRunning.value) {
            ctx.startService(android.content.Intent(ctx, MonitorService::class.java).apply {
                action = MonitorService.ACTION_REFRESH
            })
        }
        _message.value = "Theme: ${next.label}"
    }

    fun setLogRetention(retention: LogRetention) {
        LogRetentionStore.setRetention(getApplication(), retention)
        _message.value = "Logs retention set to ${retention.label}"
    }

    fun exportLogs(format: String) {
        viewModelScope.launch {
            val entries = filteredLogs.value
            if (entries.isEmpty()) {
                _message.value = "No logs to export"
                return@launch
            }
            val target = _logTargetPackage.value ?: "global"
            val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val (ext, mime, content) = when (format.lowercase()) {
                "json" -> {
                    val arr = JSONArray()
                    entries.forEach { e ->
                        arr.put(JSONObject().apply {
                            put("timestamp", e.timestamp)
                            put("pid", e.pid)
                            put("level", e.level.label)
                            put("tag", e.tag)
                            put("message", e.message)
                        })
                    }
                    Triple("json", "application/json", arr.toString(2))
                }
                "csv" -> {
                    val sb = StringBuilder("timestamp,pid,level,tag,message\n")
                    entries.forEach { e ->
                        val msg = e.message.replace("\"", "\"\"")
                        val tag = e.tag.replace("\"", "\"\"")
                        sb.append("\"${e.timestamp}\",\"${e.pid}\",\"${e.level.label}\",\"$tag\",\"$msg\"\n")
                    }
                    Triple("csv", "text/csv", sb.toString())
                }
                else -> Triple("log", "text/plain", entries.joinToString("\n") { it.raw })
            }

            val fileName = "sysguard_${target.replace(".", "_")}_$ts.$ext"
            val app = getApplication<Application>()
            val saved = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, mime)
                        put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Smoother")
                    }
                    val uri = app.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    if (uri != null) {
                        app.contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray()) }
                        true
                    } else false
                } else {
                    val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Smoother")
                    dir.mkdirs()
                    File(dir, fileName).writeText(content)
                    true
                }
            } catch (_: Throwable) {
                false
            }
            _message.value = if (saved) {
                "Saved ${entries.size} logs to Downloads/Smoother/$fileName"
            } else {
                "Failed to save log file"
            }
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    fun showToastMessage(msg: String) {
        _message.value = msg
    }

    fun selectTab(tab: Int) {
        _selectedTab.value = tab
        if (tab == MonitorService.TAB_LOGS && _rawLogs.value.isEmpty()) {
            refreshLogs()
        }
    }

    fun setCategory(category: AppCategory) {
        _selectedCategory.value = category
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleSelect(packageName: String) {
        val current = _selectedPackages.value
        _selectedPackages.value = if (current.contains(packageName)) {
            current - packageName
        } else {
            current + packageName
        }
    }

    fun selectAll(packages: Collection<String>) {
        _selectedPackages.value = _selectedPackages.value + packages
    }

    fun clearSelection() {
        _selectedPackages.value = emptySet()
    }

    fun requestShizukuPermission() {
        ShizukuManager.requestPermission()
    }

    fun refreshAllApps() {
        viewModelScope.launch {
            _isLoadingApps.value = true
            ShizukuManager.refreshState()
            val running = if (ShizukuManager.isReady()) {
                repository.getRunningPackages()
            } else {
                emptySet()
            }
            val apps = repository.getAllApps(running)
            _allApps.value = apps
            _inspectedApp.value?.let { current ->
                _inspectedApp.value = apps.find { it.packageName == current.packageName }
            }
            _isLoadingApps.value = false
        }
    }

    fun stopApp(app: AppInfoItem) {
        viewModelScope.launch {
            val res = repository.forceStop(app.packageName)
            _message.value = if (res.success) {
                "Stopped ${app.name}"
            } else {
                res.error.ifBlank { "Failed to stop ${app.name}" }
            }
            refreshAllApps()
        }
    }

    fun stopSelectedApps() {
        val targets = _selectedPackages.value.toList()
        if (targets.isEmpty()) return
        viewModelScope.launch {
            val (ok, fail) = repository.forceStopBatch(targets)
            _message.value = if (fail == 0) {
                "Force-stopped $ok apps"
            } else {
                "Force-stopped $ok apps ($fail failed)"
            }
            _selectedPackages.value = emptySet()
            refreshAllApps()
        }
    }

    fun autoBlockSelectedApps() {
        val targets = _selectedPackages.value.toList()
        if (targets.isEmpty()) return
        viewModelScope.launch {
            val (ok, fail) = repository.applyAutoBlockBatch(targets)
            _message.value = if (fail == 0) {
                "Auto-blocked $ok apps from background"
            } else {
                "Auto-blocked $ok apps ($fail failed — check Shizuku)"
            }
            _selectedPackages.value = emptySet()
            refreshAllApps()
        }
    }

    fun idleBlockSelectedApps() {
        val targets = _selectedPackages.value.toList()
        if (targets.isEmpty()) return
        val count = AutoBlockStore.addIdleBlockedBatch(getApplication(), targets)
        val mins = AutoBlockStore.getIdleTimeoutMinutes(getApplication())
        _message.value = "Idle Block enabled for $count app(s) — auto-stops after ${mins}m idle"
        _selectedPackages.value = emptySet()
        refreshAllApps()
    }

    fun toggleAutoBlock(app: AppInfoItem) {
        viewModelScope.launch {
            val res = if (app.isAutoBlocked) {
                repository.removeAutoBlock(app.packageName)
            } else {
                repository.applyAutoBlock(app.packageName)
            }
            _message.value = if (res.success) {
                if (app.isAutoBlocked) "Removed ${app.name} from Auto-Block"
                else "${app.name} blocked from background"
            } else {
                res.error.ifBlank { "Updated Auto-Block list (check Shizuku)" }
            }
            refreshAllApps()
        }
    }

    fun toggleDisableStrictly(app: AppInfoItem) {
        viewModelScope.launch {
            val res = if (app.isEnabled) {
                repository.disableAppStrictly(app.packageName)
            } else {
                repository.enableApp(app.packageName)
            }
            if (res.success && app.isEnabled) {
                SafetySnapshotStore.record(getApplication(), app.packageName, app.name, "disabled")
            } else if (res.success && !app.isEnabled) {
                SafetySnapshotStore.remove(getApplication(), app.packageName)
            }
            _message.value = if (res.success) {
                if (app.isEnabled) "Strictly disabled ${app.name} (snapshot saved)" else "Re-enabled ${app.name}"
            } else {
                res.error.ifBlank { res.output.ifBlank { "Action failed (check Shizuku)" } }
            }
            refreshAllApps()
        }
    }

    fun uninstallForUser(app: AppInfoItem) {
        viewModelScope.launch {
            val res = repository.uninstallForUser(app.packageName)
            if (res.success) {
                SafetySnapshotStore.record(getApplication(), app.packageName, app.name, "uninstalled_user0")
            }
            _message.value = if (res.success) {
                "Removed ${app.name} for user 0 (snapshot saved)"
            } else {
                res.error.ifBlank { res.output.ifBlank { "Uninstall failed" } }
            }
            _inspectedApp.value = null
            refreshAllApps()
        }
    }

    fun toggleBackgroundData(app: AppInfoItem) {
        viewModelScope.launch {
            val next = !app.isDataRestricted
            val res = repository.setBackgroundDataRestricted(app.uid, next)
            _message.value = if (res.success) {
                if (next) "Background data blocked for ${app.name}"
                else "Background data allowed for ${app.name}"
            } else {
                res.error.ifBlank { "Network policy update failed (check Shizuku)" }
            }
            refreshAllApps()
        }
    }

    fun restoreSnapshot(snapshot: SafetySnapshot) {
        viewModelScope.launch {
            val res = repository.restoreFromSnapshot(snapshot)
            _message.value = if (res.success) {
                "Restored ${snapshot.appName}"
            } else {
                res.error.ifBlank { "Failed to restore ${snapshot.appName}" }
            }
            refreshAllApps()
        }
    }

    fun toggleLockdownMode() {
        viewModelScope.launch {
            val enable = !_isLockdownActive.value
            val targets = _allApps.value
                .filter { !it.isSystem || it.riskLevel == RiskLevel.HIGH }
                .map { it.packageName }
            val res = repository.setLockdownMode(enable, targets)
            if (res.success) {
                _isLockdownActive.value = enable
                _message.value = if (enable) {
                    "LOCKDOWN ON: stopped user apps & blocked Mic/Cam/Location"
                } else {
                    "Lockdown OFF: restored Mic/Cam/Location access"
                }
            } else {
                _message.value = res.error.ifBlank { "Lockdown failed (check Shizuku)" }
            }
            refreshAllApps()
        }
    }

    fun openAppDetails(app: AppInfoItem) {
        _inspectedApp.value = app
        loadAppDetails(app.packageName)
    }

    fun closeAppDetails() {
        _inspectedApp.value = null
        _inspectedPermissions.value = emptyList()
        _inspectedAppOps.value = emptyList()
        _inspectedHistory.value = emptyList()
    }

    private fun loadAppDetails(packageName: String) {
        viewModelScope.launch {
            _isLoadingDetails.value = true
            _inspectedPermissions.value = repository.getAppPermissions(packageName)
            _inspectedAppOps.value = repository.getAppOps(packageName)
            _inspectedHistory.value = repository.getAppResourceHistory(packageName)
            _isLoadingDetails.value = false
        }
    }

    fun togglePermission(packageName: String, item: PermissionItem) {
        viewModelScope.launch {
            val res = if (item.isGranted) {
                repository.revokePermission(packageName, item.name)
            } else {
                repository.grantPermission(packageName, item.name)
            }
            _message.value = if (res.success) {
                "${if (item.isGranted) "Revoked" else "Granted"} ${item.shortName}"
            } else {
                res.error.ifBlank { "Android blocked changing ${item.shortName} (try AppOps below)" }
            }
            loadAppDetails(packageName)
        }
    }

    fun setAppOpMode(packageName: String, op: String, mode: String) {
        viewModelScope.launch {
            val res = repository.setAppOp(packageName, op, mode)
            _message.value = if (res.success) {
                "Set $op -> $mode"
            } else {
                res.error.ifBlank { "Failed to update $op" }
            }
            loadAppDetails(packageName)
        }
    }

    // Logs
    fun openLogsForApp(packageName: String?) {
        _logTargetPackage.value = packageName
        if (packageName != null && !_pinnedLogPackages.value.contains(packageName)) {
            _pinnedLogPackages.value = listOf(packageName) + _pinnedLogPackages.value
        }
        _selectedTab.value = MonitorService.TAB_LOGS
        _inspectedApp.value = null
        refreshLogs()
    }

    fun removePinnedLogApp(packageName: String) {
        _pinnedLogPackages.value = _pinnedLogPackages.value - packageName
        if (_logTargetPackage.value == packageName) {
            _logTargetPackage.value = null
            refreshLogs()
        }
    }

    fun setLogLevelFilter(level: LogLevel) {
        _logLevelFilter.value = level
    }

    fun setLogSearchQuery(query: String) {
        _logSearchQuery.value = query
    }

    fun refreshLogs() {
        viewModelScope.launch {
            _isLoadingLogs.value = true
            if (!ShizukuManager.isReady()) {
                _rawLogs.value = emptyList()
                _logNote.value = "Shizuku is not ready. Open Shizuku and grant permission to read live logs."
                _isLoadingLogs.value = false
                return@launch
            }
            val target = _logTargetPackage.value
            if (target == null) {
                _rawLogs.value = repository.getGlobalLogs(400)
                _logNote.value = "Global live logcat (latest 400 lines)"
            } else {
                val (entries, note) = repository.getAppLogs(target, 400)
                _rawLogs.value = entries
                _logNote.value = note ?: "Logs for $target"
            }
            _isLoadingLogs.value = false
        }
    }

    fun clearDeviceLogs() {
        viewModelScope.launch {
            val res = repository.clearLogs()
            if (res.success) {
                _rawLogs.value = emptyList()
                _message.value = "Cleared logcat buffer"
            } else {
                _message.value = res.error.ifBlank { "Failed to clear logs" }
            }
        }
    }

    fun toggleMonitorService(enable: Boolean) {
        val ctx = getApplication<Application>()
        if (enable) {
            MonitorService.start(ctx)
            _message.value = "Live notification monitor started"
        } else {
            MonitorService.stop(ctx)
            _message.value = "Live notification monitor stopped"
        }
    }
}
