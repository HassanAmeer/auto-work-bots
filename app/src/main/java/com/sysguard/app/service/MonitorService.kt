package com.sysguard.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.sysguard.app.MainActivity
import com.sysguard.app.R
import com.sysguard.app.data.AppRepository
import com.sysguard.app.data.AutoBlockStore
import com.sysguard.app.data.ThemeStore
import com.sysguard.app.shizuku.ShizukuManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MonitorService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null
    private lateinit var repository: AppRepository

    companion object {
        const val CHANNEL_ID = "sysguard_live_monitor"
        const val ALERT_CHANNEL_ID = "sysguard_privacy_alerts"
        const val NOTIFICATION_ID = 1001
        const val ALERT_NOTIFICATION_ID = 1002
        const val ACTION_STOP_ALL = "com.sysguard.app.ACTION_STOP_ALL"
        const val ACTION_REFRESH = "com.sysguard.app.ACTION_REFRESH"
        const val ACTION_OPEN_TAB = "com.sysguard.app.ACTION_OPEN_TAB"
        const val EXTRA_TAB = "target_tab"
        const val TAB_APPS = 0
        const val TAB_RUNNING = 1
        const val TAB_LOGS = 2
        const val TAB_SETTINGS = 3

        private val SENSITIVE_BG_OPS = listOf("CAMERA", "RECORD_AUDIO", "FINE_LOCATION", "READ_CLIPBOARD")
        private val alertedKeys = mutableSetOf<String>()
        private val idleFirstSeenBgMs = mutableMapOf<String, Long>()

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val _lastRunningApps = MutableStateFlow<List<String>>(emptyList())
        val lastRunningApps: StateFlow<List<String>> = _lastRunningApps.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, MonitorService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, MonitorService::class.java))
        }
    }

    override fun onCreate() {
        super.onCreate()
        repository = AppRepository(this)
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        _isRunning.value = true
        val initialNotification = buildNotification(
            runningLabels = emptyList(),
            statusNote = if (ShizukuManager.isReady()) "Scanning background apps..." else "Waiting for Shizuku permission"
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, initialNotification)
        }

        if (intent?.action == ACTION_REFRESH) {
            scope.launch { refreshOnce() }
        }

        if (monitorJob == null || monitorJob?.isActive != true) {
            monitorJob = scope.launch {
                while (isActive) {
                    refreshOnce()
                    delay(4000L) // Faster 4s enforcement loop
                }
            }
        }
        return START_STICKY
    }

    private suspend fun refreshOnce() {
        if (!ShizukuManager.isReady()) {
            updateNotification(emptyList(), "Grant Shizuku permission to monitor & stop apps")
            return
        }
        val runningPkgs = repository.getRunningPackages()
            .filter { it != packageName && it != "moe.shizuku.privileged.api" }

        // Auto-stop blocked apps running in background (never kill foreground or core persistent telephony/GMS)
        val blocked = AutoBlockStore.getBlocked(this)
        val idleBlocked = AutoBlockStore.getIdleBlocked(this)
        val foregroundPkg = if (blocked.isNotEmpty() || idleBlocked.isNotEmpty()) {
            repository.getForegroundPackage()
        } else null

        if (blocked.isNotEmpty()) {
            val runningBlocked = runningPkgs.filter {
                blocked.contains(it) &&
                    it != foregroundPkg &&
                    !AppRepository.CRITICAL_PACKAGES.contains(it)
            }
            if (runningBlocked.isNotEmpty()) {
                repository.forceStopBatch(runningBlocked)
            }
        }

        // Idle Auto-Stop: kill idle-blocked apps after configured timeout (default 1 min) in background
        if (idleBlocked.isNotEmpty()) {
            val now = System.currentTimeMillis()
            val timeoutMs = AutoBlockStore.getIdleTimeoutMinutes(this) * 60_000L
            val toKillIdle = mutableListOf<String>()
            idleBlocked.forEach { pkg ->
                if (pkg == foregroundPkg || !runningPkgs.contains(pkg)) {
                    idleFirstSeenBgMs.remove(pkg)
                } else {
                    val since = idleFirstSeenBgMs.getOrPut(pkg) { now }
                    if ((now - since) >= timeoutMs && !AppRepository.CRITICAL_PACKAGES.contains(pkg)) {
                        toKillIdle.add(pkg)
                        idleFirstSeenBgMs.remove(pkg)
                    }
                }
            }
            if (toKillIdle.isNotEmpty()) {
                repository.forceStopBatch(toKillIdle)
            }
        }

        // Privacy Access Alert: check if any blocked/watched app touched Camera/Mic/Location/Clipboard in BG
        if (blocked.isNotEmpty()) {
            blocked.take(5).forEach { pkg ->
                if (pkg != foregroundPkg) {
                    val hist = repository.getAppResourceHistory(pkg)
                    val hit = hist.firstOrNull {
                        (it.state == "BG" || it.state == "FGS") &&
                            SENSITIVE_BG_OPS.contains(it.op) &&
                            it.lastAccess.contains("s ago")
                    }
                    if (hit != null) {
                        val key = "$pkg:${hit.op}:${hit.lastAccess}"
                        if (alertedKeys.add(key)) {
                            postPrivacyAlert(pkg, hit.op, hit.state)
                        }
                    }
                }
            }
        }

        val pm = packageManager
        val labels = runningPkgs.mapNotNull { pkg ->
            try {
                val info = pm.getApplicationInfo(pkg, 0)
                val isUser = (info.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) == 0
                val label = pm.getApplicationLabel(info).toString()
                Triple(isUser, label, pkg)
            } catch (_: Throwable) {
                null
            }
        }.sortedWith(compareByDescending<Triple<Boolean, String, String>> { it.first }.thenBy { it.second })

        _lastRunningApps.value = labels.map { it.third }
        updateNotification(
            runningLabels = labels.map { if (it.first) "• ${it.second}" else "• ${it.second} (sys)" },
            statusNote = if (labels.isEmpty()) "No active background apps detected" else "${labels.size} background apps running"
        )
    }

    private fun updateNotification(runningLabels: List<String>, statusNote: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(runningLabels, statusNote))
    }

    private fun buildNotification(runningLabels: List<String>, statusNote: String): Notification {
        val openRunningIntent = PendingIntent.getActivity(
            this,
            10,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_TAB, TAB_RUNNING)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openLogsIntent = PendingIntent.getActivity(
            this,
            11,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_TAB, TAB_LOGS)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopAllIntent = PendingIntent.getBroadcast(
            this,
            12,
            Intent(this, MonitorActionReceiver::class.java).apply {
                action = ACTION_STOP_ALL
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val refreshIntent = PendingIntent.getBroadcast(
            this,
            13,
            Intent(this, MonitorActionReceiver::class.java).apply {
                action = ACTION_REFRESH
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val shizukuReady = ShizukuManager.isReady()
        val dotRes = if (shizukuReady) R.drawable.notif_dot_green else R.drawable.notif_dot_amber
        val countLabel = if (runningLabels.isEmpty()) "0" else "${runningLabels.size}"
        val titleText = "Smoother • $statusNote"
        val summaryText = if (runningLabels.isEmpty()) {
            statusNote
        } else {
            runningLabels.take(3).joinToString(", ") { it.removePrefix("• ") }
        }
        val expandedBody = if (runningLabels.isEmpty()) {
            statusNote
        } else {
            val shown = runningLabels.take(5).joinToString("\n")
            if (runningLabels.size > 5) {
                "$shown\n+${runningLabels.size - 5} more — tap to manage"
            } else {
                shown
            }
        }

        val isDark = ThemeStore.isDarkResolved(this)
        val cardBgRes = if (isDark) R.drawable.notif_bg_card else R.drawable.notif_bg_card_light
        val grayPillRes = if (isDark) R.drawable.notif_pill_gray else R.drawable.notif_pill_gray_light
        val titleColor = if (isDark) android.graphics.Color.WHITE else android.graphics.Color.BLACK
        val subColor = if (isDark) android.graphics.Color.parseColor("#8E8E93") else android.graphics.Color.parseColor("#6E6E73")
        val bodyColor = if (isDark) android.graphics.Color.parseColor("#E5E5EA") else android.graphics.Color.parseColor("#1C1C1E")

        // Compact iOS Cupertino Collapsed Notification (Light & Dark adaptive)
        val collapsedView = RemoteViews(packageName, R.layout.notification_monitor_collapsed).apply {
            setInt(R.id.notif_root_collapsed, "setBackgroundResource", cardBgRes)
            setImageViewResource(R.id.notif_dot, dotRes)
            setTextViewText(R.id.notif_title, if (shizukuReady) "Smoother • $countLabel running" else "Smoother • Setup")
            setTextColor(R.id.notif_title, titleColor)
            setTextViewText(R.id.notif_subtitle, summaryText)
            setTextColor(R.id.notif_subtitle, subColor)
            setOnClickPendingIntent(R.id.btn_logs_collapsed, openLogsIntent)
            setOnClickPendingIntent(R.id.btn_stop_collapsed, stopAllIntent)
            setOnClickPendingIntent(R.id.notif_root_collapsed, openRunningIntent)
        }

        // Compact iOS Cupertino Expanded Notification (Light & Dark adaptive)
        val expandedView = RemoteViews(packageName, R.layout.notification_monitor_expanded).apply {
            setInt(R.id.notif_root_expanded, "setBackgroundResource", cardBgRes)
            setImageViewResource(R.id.notif_exp_dot, dotRes)
            setTextViewText(R.id.notif_exp_title, titleText)
            setTextColor(R.id.notif_exp_title, titleColor)
            setTextViewText(R.id.notif_exp_badge, if (shizukuReady) "$countLabel RUN" else "GRANT")
            setInt(R.id.notif_exp_badge, "setBackgroundResource", grayPillRes)
            setTextViewText(R.id.notif_exp_lines, expandedBody)
            setTextColor(R.id.notif_exp_lines, bodyColor)
            setInt(R.id.btn_exp_refresh, "setBackgroundResource", grayPillRes)
            setTextColor(R.id.btn_exp_refresh, titleColor)
            setOnClickPendingIntent(R.id.btn_exp_logs, openLogsIntent)
            setOnClickPendingIntent(R.id.btn_exp_stop, stopAllIntent)
            setOnClickPendingIntent(R.id.btn_exp_refresh, refreshIntent)
            setOnClickPendingIntent(R.id.notif_root_expanded, openRunningIntent)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle(titleText)
            .setContentText(summaryText)
            .setCustomContentView(collapsedView)
            .setCustomBigContentView(expandedView)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openRunningIntent)
            .build()
    }

    private fun postPrivacyAlert(pkg: String, op: String, state: String) {
        val label = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (_: Throwable) {
            pkg
        }
        val openIntent = PendingIntent.getActivity(
            this,
            20,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_TAB, TAB_LOGS)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Privacy Alert • $label")
            .setContentText("Accessed $op in $state — tap to inspect logs")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(ALERT_NOTIFICATION_ID, notif)
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Smoother Background Monitor",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows live background running apps with quick Logs and Stop actions"
                setShowBadge(false)
            }
            val alertChannel = NotificationChannel(
                ALERT_CHANNEL_ID,
                "Smoother Privacy Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when an app accesses Camera, Mic, Location, or Clipboard in background"
            }
            nm.createNotificationChannel(channel)
            nm.createNotificationChannel(alertChannel)
        }
    }

    override fun onDestroy() {
        _isRunning.value = false
        monitorJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
