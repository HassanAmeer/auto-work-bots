package com.sysguard.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.widget.Toast
import com.sysguard.app.data.AppRepository
import com.sysguard.app.shizuku.ShizukuManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MonitorActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    MonitorService.ACTION_STOP_ALL -> {
                        if (!ShizukuManager.isReady()) {
                            launch(Dispatchers.Main) {
                                Toast.makeText(
                                    appContext,
                                    "Shizuku permission required to stop apps",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            return@launch
                        }
                        val repo = AppRepository(appContext)
                        val pm = appContext.packageManager
                        val userRunning = repo.getRunningPackages().filter { pkg ->
                            if (pkg == appContext.packageName || pkg == "moe.shizuku.privileged.api") {
                                false
                            } else {
                                try {
                                    val info = pm.getApplicationInfo(pkg, 0)
                                    (info.flags and ApplicationInfo.FLAG_SYSTEM) == 0
                                } catch (_: Throwable) {
                                    false
                                }
                            }
                        }
                        val (ok, _) = repo.forceStopBatch(userRunning)
                        launch(Dispatchers.Main) {
                            Toast.makeText(
                                appContext,
                                "Force-stopped $ok background user apps",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        MonitorService.start(appContext)
                    }

                    MonitorService.ACTION_REFRESH -> {
                        val refreshIntent = Intent(appContext, MonitorService::class.java).apply {
                            this.action = MonitorService.ACTION_REFRESH
                        }
                        appContext.startService(refreshIntent)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
