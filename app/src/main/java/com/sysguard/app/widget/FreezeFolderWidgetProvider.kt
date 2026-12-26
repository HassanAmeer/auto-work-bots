package com.sysguard.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.RemoteViews
import android.widget.Toast
import com.sysguard.app.R
import com.sysguard.app.data.FreezeFolderStore
import com.sysguard.app.shizuku.ShizukuManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Home Screen Freeze Folder Widget.
 * All actions (Select, Open, Unfreeze, Remove, Freeze All) run directly in the background
 * via BroadcastReceiver — NEVER opening the Smoother/Cleaner/PIN main app!
 */
class FreezeFolderWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (widgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, widgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        when (action) {
            ACTION_ITEM_CLICK -> {
                val pkg = intent.getStringExtra(EXTRA_PACKAGE) ?: return
                FreezeFolderStore.toggleWidgetSelection(context, pkg)
            }
            ACTION_CLEAR_SELECT -> {
                FreezeFolderStore.clearWidgetSelection(context)
            }
            ACTION_FREEZE_ALL -> {
                val pending = goAsync()
                scope.launch {
                    try {
                        ShizukuManager.registerListeners()
                        val count = FreezeFolderStore.freezeAllInFolder(context)
                        val msg = if (ShizukuManager.isReady()) {
                            "Froze $count app(s) strictly"
                        } else {
                            "Start Shizuku first to freeze apps"
                        }
                        showToast(context, msg)
                    } finally {
                        notifyWidgetChanged(context)
                        pending.finish()
                    }
                }
            }
            ACTION_UNFREEZE_SELECTED -> {
                val selected = FreezeFolderStore.getWidgetSelected(context)
                if (selected.isEmpty()) return
                val pending = goAsync()
                scope.launch {
                    try {
                        ShizukuManager.registerListeners()
                        val count = FreezeFolderStore.unfreezeBatch(context, selected)
                        val msg = if (ShizukuManager.isReady()) {
                            "Unfrozen $count app(s)"
                        } else {
                            "Start Shizuku first to unfreeze apps"
                        }
                        showToast(context, msg)
                    } finally {
                        notifyWidgetChanged(context)
                        pending.finish()
                    }
                }
            }
            ACTION_OPEN_SELECTED -> {
                val selected = FreezeFolderStore.getWidgetSelected(context)
                val target = selected.firstOrNull() ?: return
                val pending = goAsync()
                scope.launch {
                    try {
                        ShizukuManager.registerListeners()
                        FreezeFolderStore.clearWidgetSelection(context)
                        val ok = FreezeFolderStore.unfreezeAndLaunch(context, target)
                        if (!ok && !ShizukuManager.isReady()) {
                            showToast(context, "Start Shizuku first to unfreeze & open")
                        }
                    } finally {
                        notifyWidgetChanged(context)
                        pending.finish()
                    }
                }
            }
            ACTION_REMOVE_SELECTED -> {
                val selected = FreezeFolderStore.getWidgetSelected(context)
                if (selected.isEmpty()) return
                val pending = goAsync()
                scope.launch {
                    try {
                        ShizukuManager.registerListeners()
                        FreezeFolderStore.removeAndUnfreezeBatch(context, selected)
                        showToast(context, "Removed ${selected.size} app(s) from Freeze Folder")
                    } finally {
                        notifyWidgetChanged(context)
                        pending.finish()
                    }
                }
            }
        }
    }

    private fun showToast(context: Context, text: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context.applicationContext, text, Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        const val ACTION_ITEM_CLICK = "com.sysguard.app.widget.ACTION_ITEM_CLICK"
        const val ACTION_CLEAR_SELECT = "com.sysguard.app.widget.ACTION_CLEAR_SELECT"
        const val ACTION_FREEZE_ALL = "com.sysguard.app.widget.ACTION_FREEZE_ALL"
        const val ACTION_UNFREEZE_SELECTED = "com.sysguard.app.widget.ACTION_UNFREEZE_SELECTED"
        const val ACTION_OPEN_SELECTED = "com.sysguard.app.widget.ACTION_OPEN_SELECTED"
        const val ACTION_REMOVE_SELECTED = "com.sysguard.app.widget.ACTION_REMOVE_SELECTED"
        const val EXTRA_PACKAGE = "extra_package"

        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun notifyWidgetChanged(context: Context) {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val component = ComponentName(appCtx, FreezeFolderWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            for (id in ids) {
                updateWidget(appCtx, manager, id)
            }
            @Suppress("DEPRECATION")
            manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_grid)
        }

        fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, widgetId: Int) {
            val folder = FreezeFolderStore.getFolderPackagesSync(context)
            val selected = FreezeFolderStore.getWidgetSelected(context)
            val views = RemoteViews(context.packageName, R.layout.widget_freeze_folder)

            // Header state
            if (selected.isNotEmpty()) {
                views.setTextViewText(R.id.widget_title, "${selected.size} selected")
                views.setViewVisibility(R.id.widget_normal_actions, View.GONE)
                views.setViewVisibility(R.id.widget_selection_actions, View.VISIBLE)
                views.setViewVisibility(
                    R.id.btn_widget_open,
                    if (selected.size == 1) View.VISIBLE else View.GONE
                )
            } else {
                val frozenCount = folder.count { pkg ->
                    try {
                        !context.packageManager.getApplicationInfo(pkg, 0).enabled
                    } catch (_: Throwable) {
                        false
                    }
                }
                views.setTextViewText(
                    R.id.widget_title,
                    if (folder.isEmpty()) "Freeze Folder" else "Freeze ($frozenCount/${folder.size})"
                )
                views.setViewVisibility(R.id.widget_normal_actions, View.VISIBLE)
                views.setViewVisibility(R.id.widget_selection_actions, View.GONE)
            }

            // Wire Freeze All button (broadcast — no app open!)
            views.setOnClickPendingIntent(
                R.id.btn_widget_freeze_all,
                broadcastPendingIntent(context, ACTION_FREEZE_ALL, 101)
            )

            // Wire + Add button (opens standalone translucent bottom-sheet picker — NOT Smoother app!)
            val pickerIntent = Intent(context, FreezeWidgetPickerActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            }
            val pickerPending = PendingIntent.getActivity(
                context,
                102,
                pickerIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_widget_add, pickerPending)

            // Selection mode buttons (all broadcast — no app open!)
            views.setOnClickPendingIntent(
                R.id.btn_widget_open,
                broadcastPendingIntent(context, ACTION_OPEN_SELECTED, 103)
            )
            views.setOnClickPendingIntent(
                R.id.btn_widget_unfreeze,
                broadcastPendingIntent(context, ACTION_UNFREEZE_SELECTED, 104)
            )
            views.setOnClickPendingIntent(
                R.id.btn_widget_remove,
                broadcastPendingIntent(context, ACTION_REMOVE_SELECTED, 105)
            )
            views.setOnClickPendingIntent(
                R.id.btn_widget_clear,
                broadcastPendingIntent(context, ACTION_CLEAR_SELECT, 106)
            )

            // Bind GridView adapter
            val serviceIntent = Intent(context, FreezeFolderWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            @Suppress("DEPRECATION")
            views.setRemoteAdapter(R.id.widget_grid, serviceIntent)
            views.setEmptyView(R.id.widget_grid, R.id.widget_empty)

            // Item click template (toggles selection right inside widget!)
            val itemIntent = Intent(context, FreezeFolderWidgetProvider::class.java).apply {
                action = ACTION_ITEM_CLICK
            }
            val itemPending = PendingIntent.getBroadcast(
                context,
                200 + widgetId,
                itemIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            views.setPendingIntentTemplate(R.id.widget_grid, itemPending)

            appWidgetManager.updateAppWidget(widgetId, views)
        }

        private fun broadcastPendingIntent(context: Context, action: String, reqCode: Int): PendingIntent {
            val intent = Intent(context, FreezeFolderWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
