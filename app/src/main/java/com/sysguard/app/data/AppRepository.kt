package com.sysguard.app.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.os.Build
import com.sysguard.app.shizuku.ShizukuManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppRepository(private val context: Context) {
    private val pm: PackageManager = context.packageManager

    companion object {
        // Safety list to prevent accidental bootloop
        val CRITICAL_PACKAGES = setOf(
            "android",
            "com.android.systemui",
            "com.android.settings",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.android.phone",
            "com.android.server.telecom",
            "com.android.providers.settings",
            "com.android.shell",
            "com.mediatek.ims",
            "com.google.android.gms",
            "moe.shizuku.privileged.api",
            "com.sysguard.app",
            "com.smoother.app"
        )

        private val LOGCAT_REGEX = Regex(
            """^(\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}\.\d{3})\s+(\d+)\s+\d+\s+([VDIWEF])\s+([^:]+):\s*(.*)$"""
        )

        val STRICT_APP_OPS = listOf(
            "RUN_IN_BACKGROUND" to "Run in background",
            "RUN_ANY_IN_BACKGROUND" to "Run any in background",
            "WAKE_LOCK" to "Keep device awake",
            "POST_NOTIFICATION" to "Post notifications",
            "SYSTEM_ALERT_WINDOW" to "Display over other apps",
            "WRITE_SETTINGS" to "Modify system settings",
            "READ_CLIPBOARD" to "Read clipboard",
            "WRITE_CLIPBOARD" to "Write clipboard",
            "CAMERA" to "Camera access",
            "RECORD_AUDIO" to "Microphone access",
            "FINE_LOCATION" to "Precise location",
            "READ_LOGS" to "Read system logs"
        )

        val RISKY_PERMISSIONS = listOf(
            "android.permission.CAMERA" to (25 to "Camera"),
            "android.permission.RECORD_AUDIO" to (25 to "Mic"),
            "android.permission.ACCESS_FINE_LOCATION" to (20 to "Location"),
            "android.permission.READ_CALL_LOG" to (25 to "Call Logs"),
            "android.permission.READ_SMS" to (25 to "SMS"),
            "android.permission.READ_CONTACTS" to (15 to "Contacts"),
            "android.permission.SYSTEM_ALERT_WINDOW" to (15 to "Overlay"),
            "android.permission.READ_LOGS" to (20 to "Sys Logs"),
            "android.permission.READ_EXTERNAL_STORAGE" to (10 to "Storage"),
            "android.permission.MANAGE_EXTERNAL_STORAGE" to (25 to "All Files")
        )

        fun matchesCategory(item: AppInfoItem, category: AppCategory): Boolean {
            return when (category) {
                AppCategory.ALL -> true
                AppCategory.RISKY -> item.riskLevel == RiskLevel.HIGH || item.riskLevel == RiskLevel.MEDIUM
                AppCategory.INSTALLED -> !item.isSystem
                AppCategory.SYSTEM -> item.isSystem
                AppCategory.RUNNING -> item.isRunning
                AppCategory.BLOCKED -> item.isAutoBlocked
                AppCategory.DISABLED -> !item.isEnabled
                AppCategory.UPDATED_SYSTEM -> item.isUpdatedSystem
                AppCategory.GAMES -> item.androidCategory == ApplicationInfo.CATEGORY_GAME
                AppCategory.SOCIAL -> item.androidCategory == ApplicationInfo.CATEGORY_SOCIAL
                AppCategory.MEDIA -> item.androidCategory in listOf(
                    ApplicationInfo.CATEGORY_AUDIO,
                    ApplicationInfo.CATEGORY_VIDEO,
                    ApplicationInfo.CATEGORY_IMAGE
                )
                AppCategory.PRODUCTIVITY -> item.androidCategory == ApplicationInfo.CATEGORY_PRODUCTIVITY
            }
        }
    }

    suspend fun getRunningPackages(): Set<String> = withContext(Dispatchers.IO) {
        if (!ShizukuManager.isReady()) return@withContext emptySet()
        // Use ps -A to get active process package names accurately and fast
        val result = ShizukuManager.runShell("ps -A -o NAME 2>/dev/null || ps -o NAME")
        if (!result.success) return@withContext emptySet()

        val pkgs = mutableSetOf<String>()
        result.output.lineSequence().forEach { rawLine ->
            val name = rawLine.trim()
            if (name.contains(".") && !name.startsWith("[") && !name.startsWith("/")) {
                val basePkg = name.substringBefore(":")
                pkgs.add(basePkg)
            }
        }
        pkgs
    }

    suspend fun getAllApps(runningPackages: Set<String> = emptySet()): List<AppInfoItem> =
        withContext(Dispatchers.IO) {
            val blockedPackages = AutoBlockStore.getBlocked(context)
            val idleBlockedPackages = AutoBlockStore.getIdleBlocked(context)
            val restrictedUids = getRestrictedBackgroundUids()
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                PackageManager.MATCH_DISABLED_COMPONENTS or
                    PackageManager.MATCH_UNINSTALLED_PACKAGES or
                    PackageManager.GET_PERMISSIONS
            } else {
                PackageManager.GET_PERMISSIONS
            }

            val packages: List<PackageInfo> = try {
                pm.getInstalledPackages(flags)
            } catch (_: Throwable) {
                pm.getInstalledPackages(0)
            }

            packages.mapNotNull { pkgInfo ->
                val appInfo = pkgInfo.applicationInfo ?: return@mapNotNull null
                val label = try {
                    pm.getApplicationLabel(appInfo).toString()
                } catch (_: Throwable) {
                    appInfo.packageName
                }
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val isUpdatedSystem = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                val icon = try {
                    pm.getApplicationIcon(appInfo)
                } catch (_: Throwable) {
                    null
                }
                val androidCategory = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    appInfo.category
                } else {
                    ApplicationInfo.CATEGORY_UNDEFINED
                }

                // Compute real local Risk Score from granted dangerous permissions
                val (riskScore, riskReasons) = computeRisk(pkgInfo, isSystem)
                val riskLevel = when {
                    riskScore >= 50 -> RiskLevel.HIGH
                    riskScore >= 25 -> RiskLevel.MEDIUM
                    else -> RiskLevel.LOW
                }

                AppInfoItem(
                    name = label,
                    packageName = appInfo.packageName,
                    versionName = pkgInfo.versionName ?: "—",
                    uid = appInfo.uid,
                    isSystem = isSystem,
                    isUpdatedSystem = isUpdatedSystem,
                    isEnabled = appInfo.enabled,
                    isRunning = runningPackages.contains(appInfo.packageName),
                    isAutoBlocked = blockedPackages.contains(appInfo.packageName),
                    isIdleBlocked = idleBlockedPackages.contains(appInfo.packageName),
                    isDataRestricted = restrictedUids.contains(appInfo.uid),
                    isCritical = CRITICAL_PACKAGES.contains(appInfo.packageName),
                    riskScore = riskScore,
                    riskLevel = riskLevel,
                    riskReasons = riskReasons,
                    androidCategory = androidCategory,
                    icon = icon
                )
            }.sortedWith(compareByDescending<AppInfoItem> { it.isRunning }.thenBy { it.name.lowercase() })
        }

    private fun computeRisk(pkgInfo: PackageInfo, isSystem: Boolean): Pair<Int, List<String>> {
        val requested = pkgInfo.requestedPermissions ?: return 0 to emptyList()
        val permFlags = pkgInfo.requestedPermissionsFlags ?: IntArray(requested.size)
        var score = 0
        val reasons = mutableListOf<String>()
        val grantedSet = mutableSetOf<String>()
        requested.forEachIndexed { idx, perm ->
            val granted = (permFlags.getOrNull(idx) ?: 0) and PackageInfo.REQUESTED_PERMISSION_GRANTED != 0
            if (granted) grantedSet.add(perm)
        }
        RISKY_PERMISSIONS.forEach { (perm, weightLabel) ->
            if (grantedSet.contains(perm)) {
                score += weightLabel.first
                reasons.add(weightLabel.second)
            }
        }
        // System apps naturally hold core perms, weight slightly lower so user bloat stands out
        val adjusted = (if (isSystem) (score * 0.65).toInt() else score).coerceIn(0, 100)
        return adjusted to reasons
    }

    suspend fun getRestrictedBackgroundUids(): Set<Int> = withContext(Dispatchers.IO) {
        if (!ShizukuManager.isReady()) return@withContext emptySet()
        val res = ShizukuManager.runShell("cmd netpolicy list restrict-background-blacklist 2>/dev/null")
        if (!res.success || res.output.isBlank()) return@withContext emptySet()
        res.output.split(Regex("\\s+")).mapNotNull { it.toIntOrNull() }.toSet()
    }

    suspend fun setBackgroundDataRestricted(uid: Int, restrict: Boolean): CommandResult {
        val verb = if (restrict) "add" else "remove"
        return ShizukuManager.runShell("cmd netpolicy $verb restrict-background-blacklist $uid")
    }

    suspend fun restoreFromSnapshot(snapshot: SafetySnapshot): CommandResult {
        val safePkg = sanitizePackage(snapshot.packageName)
        val cmd = if (snapshot.action == "uninstalled_user0") {
            "cmd package install-existing $safePkg"
        } else {
            "pm enable --user 0 $safePkg"
        }
        val res = ShizukuManager.runShell(cmd)
        if (res.success) {
            SafetySnapshotStore.remove(context, snapshot.packageName)
        }
        return res
    }

    suspend fun setLockdownMode(enable: Boolean, targetPackages: List<String>): CommandResult =
        withContext(Dispatchers.IO) {
            val mode = if (enable) "ignore" else "allow"
            val filtered = targetPackages.filter {
                it != context.packageName && it != "moe.shizuku.privileged.api" && !CRITICAL_PACKAGES.contains(it)
            }
            if (filtered.isEmpty()) return@withContext CommandResult(true, "No target apps")
            val sb = StringBuilder()
            filtered.forEach { pkg ->
                val p = sanitizePackage(pkg)
                sb.append("appops set $p CAMERA $mode; ")
                sb.append("appops set $p RECORD_AUDIO $mode; ")
                sb.append("appops set $p FINE_LOCATION $mode; ")
                if (enable) sb.append("am force-stop $p; ")
            }
            ShizukuManager.runShell(sb.toString())
        }

    suspend fun getForegroundPackage(): String? = withContext(Dispatchers.IO) {
        if (!ShizukuManager.isReady()) return@withContext null
        // Android 15 compatible: check topResumedActivity, fallback to mCurrentFocus
        val res = ShizukuManager.runShell(
            "dumpsys activity activities | grep -E 'topResumedActivity|mResumedActivity' | head -n 2; " +
                "dumpsys window | grep -E 'mCurrentFocus|mFocusedApp' | head -n 2"
        )
        if (!res.success || res.output.isBlank()) return@withContext null
        Regex("""([a-zA-Z0-9_]+(?:\.[a-zA-Z0-9_]+)+)/""").find(res.output)?.groupValues?.get(1)
    }

    suspend fun applyAutoBlock(packageName: String): CommandResult {
        if (packageName == context.packageName) {
            return CommandResult(false, "", "Cannot auto-block Smoother itself.")
        }
        val safePkg = sanitizePackage(packageName)
        AutoBlockStore.addAll(context, listOf(safePkg))
        // Strict multi-layer background block (AppOps + WakeLock + Standby Bucket + Force-Stop)
        val cmd = "appops set $safePkg RUN_IN_BACKGROUND ignore; " +
            "appops set $safePkg RUN_ANY_IN_BACKGROUND ignore; " +
            "appops set $safePkg START_FOREGROUND ignore 2>/dev/null || true; " +
            "appops set $safePkg WAKE_LOCK ignore 2>/dev/null || true; " +
            "appops set $safePkg SCHEDULE_EXACT_ALARM ignore 2>/dev/null || true; " +
            "am set-standby-bucket $safePkg restricted 2>/dev/null || true; " +
            "am force-stop $safePkg"
        return ShizukuManager.runShell(cmd)
    }

    suspend fun applyAutoBlockBatch(packageNames: List<String>): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val filtered = packageNames.filter { it != context.packageName && it != "moe.shizuku.privileged.api" }
        var ok = 0
        var fail = 0
        for (pkg in filtered) {
            val res = applyAutoBlock(pkg)
            if (res.success) ok++ else fail++
        }
        ok to fail
    }

    suspend fun removeAutoBlock(packageName: String): CommandResult {
        val safePkg = sanitizePackage(packageName)
        AutoBlockStore.remove(context, safePkg)
        val cmd = "appops set $safePkg RUN_IN_BACKGROUND allow; " +
            "appops set $safePkg RUN_ANY_IN_BACKGROUND allow; " +
            "appops set $safePkg START_FOREGROUND allow 2>/dev/null || true; " +
            "appops set $safePkg WAKE_LOCK allow 2>/dev/null || true; " +
            "appops set $safePkg SCHEDULE_EXACT_ALARM default 2>/dev/null || true; " +
            "am set-standby-bucket $safePkg active 2>/dev/null || true"
        return ShizukuManager.runShell(cmd)
    }

    suspend fun forceStop(packageName: String): CommandResult {
        if (packageName == context.packageName) {
            return CommandResult(false, "", "Cannot force-stop Smoother itself.")
        }
        val safePkg = sanitizePackage(packageName)
        return ShizukuManager.runShell("am force-stop $safePkg")
    }

    suspend fun forceStopBatch(packageNames: List<String>): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val filtered = packageNames.filter { it != context.packageName }
        var ok = 0
        var fail = 0
        for (pkg in filtered) {
            val res = forceStop(pkg)
            if (res.success) ok++ else fail++
        }
        ok to fail
    }

    suspend fun disableAppStrictly(packageName: String): CommandResult {
        val safePkg = sanitizePackage(packageName)
        return ShizukuManager.runShell("pm disable-user --user 0 $safePkg")
    }

    suspend fun enableApp(packageName: String): CommandResult {
        val safePkg = sanitizePackage(packageName)
        return ShizukuManager.runShell("pm enable --user 0 $safePkg")
    }

    suspend fun uninstallForUser(packageName: String): CommandResult {
        val safePkg = sanitizePackage(packageName)
        return ShizukuManager.runShell("pm uninstall -k --user 0 $safePkg")
    }

    suspend fun getGlobalLogs(lineCount: Int = 300): List<LogEntry> = withContext(Dispatchers.IO) {
        val res = ShizukuManager.runShell("logcat -d -t $lineCount -v threadtime")
        if (!res.success || res.output.isBlank()) return@withContext emptyList()
        parseLogcat(res.output)
    }

    suspend fun getAppLogs(packageName: String, lineCount: Int = 300): Pair<List<LogEntry>, String?> =
        withContext(Dispatchers.IO) {
            val safePkg = sanitizePackage(packageName)
            val pidRes = ShizukuManager.runShell("pidof $safePkg")
            val pids = pidRes.output.trim().split(Regex("\\s+")).filter { it.all(Char::isDigit) && it.isNotEmpty() }

            if (pids.isNotEmpty()) {
                val pidArgs = pids.joinToString(" ") { "--pid=$it" }
                val res = ShizukuManager.runShell("logcat -d -t $lineCount -v threadtime $pidArgs")
                if (res.success) {
                    return@withContext parseLogcat(res.output) to null
                }
            }

            // Fallback: search recent global logs mentioning package name
            val fallback = ShizukuManager.runShell(
                "logcat -d -t 800 -v threadtime | grep -i '$safePkg' | tail -n $lineCount"
            )
            if (fallback.output.isNotBlank()) {
                parseLogcat(fallback.output) to "App is not currently running (showing matching recent logs)"
            } else {
                emptyList<LogEntry>() to "No logs found for $safePkg (app may not be running)"
            }
        }

    suspend fun clearLogs(): CommandResult {
        return ShizukuManager.runShell("logcat -c")
    }

    suspend fun getAppPermissions(packageName: String): List<PermissionItem> =
        withContext(Dispatchers.IO) {
            val pkgInfo = try {
                pm.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
            } catch (_: Throwable) {
                return@withContext emptyList()
            }
            val requested = pkgInfo.requestedPermissions ?: return@withContext emptyList()
            val flags = pkgInfo.requestedPermissionsFlags ?: IntArray(requested.size)

            requested.mapIndexed { index, permName ->
                val granted = (flags.getOrNull(index) ?: 0) and
                    PackageInfo.REQUESTED_PERMISSION_GRANTED != 0
                val info = try {
                    pm.getPermissionInfo(permName, 0)
                } catch (_: Throwable) {
                    null
                }
                val protection = if (info != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        info.protection
                    } else {
                        @Suppress("DEPRECATION")
                        info.protectionLevel and PermissionInfo.PROTECTION_MASK_BASE
                    }
                } else {
                    PermissionInfo.PROTECTION_NORMAL
                }
                val isRuntime = protection == PermissionInfo.PROTECTION_DANGEROUS
                val isProtected = protection == PermissionInfo.PROTECTION_SIGNATURE ||
                    (info != null && (
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            (info.protectionFlags and PermissionInfo.PROTECTION_FLAG_PRIVILEGED) != 0
                        } else false
                    ))

                PermissionItem(
                    name = permName,
                    shortName = permName.substringAfterLast('.'),
                    isGranted = granted,
                    isRuntime = isRuntime,
                    isProtectedOrSystem = isProtected
                )
            }.sortedWith(
                compareByDescending<PermissionItem> { it.isRuntime }
                    .thenByDescending { it.isGranted }
                    .thenBy { it.shortName }
            )
        }

    suspend fun grantPermission(packageName: String, permission: String): CommandResult {
        val safePkg = sanitizePackage(packageName)
        val safePerm = sanitizePackage(permission)
        return ShizukuManager.runShell("pm grant $safePkg $safePerm")
    }

    suspend fun revokePermission(packageName: String, permission: String): CommandResult {
        val safePkg = sanitizePackage(packageName)
        val safePerm = sanitizePackage(permission)
        return ShizukuManager.runShell("pm revoke $safePkg $safePerm")
    }

    suspend fun getAppOps(packageName: String): List<AppOpItem> = withContext(Dispatchers.IO) {
        if (!ShizukuManager.isReady()) {
            return@withContext STRICT_APP_OPS.map { (op, label) -> AppOpItem(op, label, "unknown") }
        }
        val safePkg = sanitizePackage(packageName)
        val res = ShizukuManager.runShell("appops get $safePkg")
        val modeMap = mutableMapOf<String, String>()
        res.output.lineSequence().forEach { line ->
            val trimmed = line.trim()
            val match = Regex("""^([A-Z0-9_]+):\s*(allow|ignore|deny|default|foreground)""").find(trimmed)
            if (match != null) {
                modeMap[match.groupValues[1]] = match.groupValues[2]
            }
        }
        STRICT_APP_OPS.map { (op, label) ->
            AppOpItem(op = op, label = label, mode = modeMap[op] ?: "default")
        }
    }

    suspend fun setAppOp(packageName: String, op: String, mode: String): CommandResult {
        val safePkg = sanitizePackage(packageName)
        val safeOp = op.replace(Regex("[^A-Z0-9_]"), "")
        val safeMode = when (mode) {
            "allow", "ignore", "deny", "default" -> mode
            else -> "default"
        }
        return ShizukuManager.runShell("appops set $safePkg $safeOp $safeMode")
    }

    /**
     * Parses real Android AppOps history (`appops get <pkg>`) showing exact
     * resource access (Camera, Mic, Media/Files, Location, Clipboard),
     * state (TOP / FG / BG / FGS / CACHED), access/reject timestamps, and duration.
     */
    suspend fun getAppResourceHistory(packageName: String): List<ResourceAccessItem> =
        withContext(Dispatchers.IO) {
            if (!ShizukuManager.isReady()) return@withContext emptyList()
            val safePkg = sanitizePackage(packageName)
            val res = ShizukuManager.runShell("appops get $safePkg")
            if (!res.success || res.output.isBlank()) return@withContext emptyList()

            val items = mutableListOf<ResourceAccessItem>()
            var currentOp = ""
            var currentMode = "default"

            res.output.lineSequence().forEach { rawLine ->
                val line = rawLine.trim()
                val header = Regex("""^([A-Z0-9_]+):\s*(allow|ignore|deny|default|foreground)(.*)$""").find(line)
                if (header != null) {
                    currentOp = header.groupValues[1]
                    currentMode = header.groupValues[2]
                    val rest = header.groupValues[3]
                    if (rest.contains("time=") || rest.contains("rejectTime=")) {
                        parseAccessDetail(currentOp, currentMode, rest)?.let { items.add(it) }
                    }
                } else if (currentOp.isNotEmpty() && (line.contains("time=") || line.contains("rejectTime="))) {
                    parseAccessDetail(currentOp, currentMode, line)?.let { items.add(it) }
                }
            }
            items.distinctBy { "${it.op}-${it.state}-${it.lastAccess}-${it.lastReject}" }
                .take(120)
        }

    private fun parseAccessDetail(op: String, mode: String, detail: String): ResourceAccessItem? {
        val state = Regex("""\b(top|fgsvc|fg|bg|cch|pers)\b""").find(detail)?.value?.uppercase() ?: "APP"
        val time = Regex("""time=([+-]?\d+[dhms0-9]+)\s*ago""").find(detail)?.groupValues?.get(1) ?: ""
        val reject = Regex("""rejectTime=([+-]?\d+[dhms0-9]+)\s*ago""").find(detail)?.groupValues?.get(1) ?: ""
        val dur = Regex("""duration=([+-]?\d+[dhms0-9]+)""").find(detail)?.groupValues?.get(1) ?: ""
        if (time.isEmpty() && reject.isEmpty()) return null
        return ResourceAccessItem(
            op = op,
            mode = mode,
            state = when (state) {
                "FGSVC" -> "FGS"
                "CCH" -> "CACHED"
                else -> state
            },
            lastAccess = if (time.isNotEmpty()) "${time.removePrefix("+").removePrefix("-")} ago" else "",
            lastReject = if (reject.isNotEmpty()) "${reject.removePrefix("+").removePrefix("-")} ago" else "",
            duration = dur.removePrefix("+").removePrefix("-")
        )
    }

    private fun parseLogcat(rawOutput: String): List<LogEntry> {
        return rawOutput.lineSequence()
            .filter { it.isNotBlank() && !it.startsWith("--------- beginning") }
            .map { line ->
                val m = LOGCAT_REGEX.find(line)
                if (m != null) {
                    val level = when (m.groupValues[3]) {
                        "V" -> LogLevel.VERBOSE
                        "D" -> LogLevel.DEBUG
                        "I" -> LogLevel.INFO
                        "W" -> LogLevel.WARN
                        "E", "F" -> LogLevel.ERROR
                        else -> LogLevel.DEBUG
                    }
                    LogEntry(
                        raw = line,
                        timestamp = m.groupValues[1].substringAfter(' '),
                        pid = m.groupValues[2],
                        level = level,
                        tag = m.groupValues[4].trim(),
                        message = m.groupValues[5]
                    )
                } else {
                    LogEntry(
                        raw = line,
                        timestamp = "",
                        pid = "",
                        level = LogLevel.INFO,
                        tag = "SYS",
                        message = line
                    )
                }
            }
            .toList()
            .asReversed()
    }

    private fun sanitizePackage(input: String): String {
        return input.replace(Regex("[^a-zA-Z0-9._:]"), "")
    }
}
