package com.sysguard.app.data

import android.graphics.drawable.Drawable

enum class RiskLevel(val label: String) {
    LOW("LOW"),
    MEDIUM("MED"),
    HIGH("HIGH")
}

enum class AppCategory(val label: String) {
    ALL("All"),
    RISKY("Risky"),
    INSTALLED("Installed"),
    SYSTEM("System"),
    RUNNING("Running"),
    BLOCKED("Blocked"),
    DISABLED("Disabled"),
    UPDATED_SYSTEM("Updated Sys"),
    GAMES("Games"),
    SOCIAL("Social"),
    MEDIA("Media"),
    PRODUCTIVITY("Productivity")
}

data class AppInfoItem(
    val name: String,
    val packageName: String,
    val versionName: String,
    val uid: Int,
    val isSystem: Boolean,
    val isUpdatedSystem: Boolean,
    val isEnabled: Boolean,
    val isRunning: Boolean,
    val isAutoBlocked: Boolean = false,
    val isIdleBlocked: Boolean = false,
    val isDataRestricted: Boolean = false,
    val isCritical: Boolean,
    val riskScore: Int = 0,
    val riskLevel: RiskLevel = RiskLevel.LOW,
    val riskReasons: List<String> = emptyList(),
    val androidCategory: Int,
    val icon: Drawable? = null
)

enum class LogLevel(val code: String, val label: String) {
    ALL("ALL", "All"),
    VERBOSE("V", "Verbose"),
    DEBUG("D", "Debug"),
    INFO("I", "Info"),
    WARN("W", "Warn"),
    ERROR("E", "Error")
}

data class LogEntry(
    val raw: String,
    val timestamp: String,
    val pid: String,
    val level: LogLevel,
    val tag: String,
    val message: String
)

data class PermissionItem(
    val name: String,
    val shortName: String,
    val isGranted: Boolean,
    val isRuntime: Boolean,
    val isProtectedOrSystem: Boolean
)

data class AppOpItem(
    val op: String,
    val label: String,
    val mode: String // allow, ignore, deny, default
)

data class ResourceAccessItem(
    val op: String,
    val mode: String,
    val state: String,       // TOP, FG, BG, FGS, CACHED
    val lastAccess: String,  // e.g. "2m15s ago"
    val lastReject: String,  // e.g. "10s ago" or ""
    val duration: String     // e.g. "3s" or ""
)

data class CommandResult(
    val success: Boolean,
    val output: String,
    val error: String = ""
)

enum class ShizukuState {
    NOT_RUNNING,
    PERMISSION_NEEDED,
    READY
}
