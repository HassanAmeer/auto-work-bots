package com.sysguard.app.data

data class ThreatSummary(
    val level: RiskLevel,
    val headline: String,
    val bullets: List<String>
)

/**
 * 100% offline, on-device rule-based "AI Threat Summary" analyzer.
 * Zero data leaves the phone.
 */
object LocalThreatAnalyzer {

    private val SENSITIVE_OPS = setOf(
        "CAMERA", "RECORD_AUDIO", "FINE_LOCATION", "COARSE_LOCATION",
        "READ_CLIPBOARD", "READ_CONTACTS", "READ_SMS", "READ_CALL_LOG",
        "READ_MEDIA_IMAGES", "READ_MEDIA_VIDEO", "READ_EXTERNAL_STORAGE"
    )

    fun analyzeLogs(logs: List<LogEntry>): ThreatSummary {
        if (logs.isEmpty()) {
            return ThreatSummary(
                level = RiskLevel.LOW,
                headline = "No logs to analyze yet",
                bullets = listOf("Refresh logs to scan for crashes, denials, or suspicious activity.")
            )
        }

        val errorCount = logs.count { it.level == LogLevel.ERROR }
        val warnCount = logs.count { it.level == LogLevel.WARN }
        val crashHits = logs.count {
            val m = it.message.lowercase()
            m.contains("fatal exception") || m.contains("anr in") || m.contains("androidruntime")
        }
        val deniedHits = logs.count {
            val m = it.message.lowercase()
            m.contains("permission denied") || m.contains("securityexception") || m.contains("appop") && m.contains("denied")
        }
        val networkHits = logs.count {
            val m = it.message.lowercase()
            m.contains("socket") || m.contains("okhttp") || m.contains("ssl") || m.contains("http")
        }
        val bgHits = logs.count {
            val m = it.message.lowercase()
            m.contains("background") || m.contains("wakelock") || m.contains("jobscheduler")
        }

        val bullets = mutableListOf<String>()
        if (crashHits > 0) bullets.add("Detected $crashHits crash/ANR events — check Error tab.")
        if (deniedHits > 0) bullets.add("$deniedHits permission/security denials caught.")
        if (errorCount > 0) bullets.add("$errorCount errors & $warnCount warnings in current view.")
        if (networkHits > 0) bullets.add("$networkHits network/HTTP-related log lines spotted.")
        if (bgHits > 0) bullets.add("$bgHits background wake/job events detected.")
        if (bullets.isEmpty()) bullets.add("No crashes, permission denials, or suspicious spikes found.")

        val level = when {
            crashHits >= 2 || deniedHits >= 5 -> RiskLevel.HIGH
            crashHits > 0 || deniedHits > 0 || errorCount >= 10 -> RiskLevel.MEDIUM
            else -> RiskLevel.LOW
        }

        val headline = when (level) {
            RiskLevel.HIGH -> "High Activity — Needs Review"
            RiskLevel.MEDIUM -> "Moderate Warnings Detected"
            RiskLevel.LOW -> "Logs Look Clean"
        }

        return ThreatSummary(level, headline, bullets)
    }

    fun analyzeAppActivity(app: AppInfoItem, history: List<ResourceAccessItem>): ThreatSummary {
        val bgSensitive = history.filter {
            (it.state == "BG" || it.state == "FGS") && SENSITIVE_OPS.contains(it.op)
        }
        val blockedCount = history.count { it.lastReject.isNotEmpty() }

        val bullets = mutableListOf<String>()
        if (app.riskReasons.isNotEmpty()) {
            bullets.add("Permissions: ${app.riskReasons.joinToString(", ")}")
        }
        if (bgSensitive.isNotEmpty()) {
            val ops = bgSensitive.map { it.op }.distinct().take(4).joinToString(", ")
            bullets.add("BG sensitive access: $ops")
        }
        if (blockedCount > 0) {
            bullets.add("$blockedCount access attempts were blocked by AppOps.")
        }
        if (app.isAutoBlocked) {
            bullets.add("Auto-Block is active (killed automatically in background).")
        }
        if (bullets.isEmpty()) {
            bullets.add("No high-risk background access recorded.")
        }

        val level = when {
            bgSensitive.isNotEmpty() || app.riskLevel == RiskLevel.HIGH -> RiskLevel.HIGH
            blockedCount > 0 || app.riskLevel == RiskLevel.MEDIUM -> RiskLevel.MEDIUM
            else -> RiskLevel.LOW
        }
        val headline = when (level) {
            RiskLevel.HIGH -> "High Risk (${app.riskScore}/100)"
            RiskLevel.MEDIUM -> "Medium Risk (${app.riskScore}/100)"
            RiskLevel.LOW -> "Low Risk (${app.riskScore}/100)"
        }
        return ThreatSummary(level, headline, bullets)
    }
}
