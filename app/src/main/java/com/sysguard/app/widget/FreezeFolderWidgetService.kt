package com.sysguard.app.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.sysguard.app.R
import com.sysguard.app.data.FreezeFolderStore

class FreezeFolderWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return FreezeFolderRemoteFactory(applicationContext)
    }
}

private data class WidgetAppEntry(
    val packageName: String,
    val label: String,
    val isFrozen: Boolean,
    val isSelected: Boolean
)

private class FreezeFolderRemoteFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {
    private var entries: List<WidgetAppEntry> = emptyList()

    override fun onCreate() {
        loadData()
    }

    override fun onDataSetChanged() {
        loadData()
    }

    private fun loadData() {
        val pm = context.packageManager
        val folder = FreezeFolderStore.getFolderPackagesSync(context)
        val selected = FreezeFolderStore.getWidgetSelected(context)
        entries = folder.mapNotNull { pkg ->
            try {
                val ai = pm.getApplicationInfo(pkg, 0)
                val label = pm.getApplicationLabel(ai)?.toString() ?: pkg
                WidgetAppEntry(
                    packageName = pkg,
                    label = label,
                    isFrozen = !ai.enabled,
                    isSelected = pkg in selected
                )
            } catch (_: Throwable) {
                null
            }
        }.sortedBy { it.label.lowercase() }
    }

    override fun onDestroy() {
        entries = emptyList()
    }

    override fun getCount(): Int = entries.size

    override fun getViewAt(position: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_freeze_item)
        if (position !in entries.indices) return views
        val entry = entries[position]

        views.setTextViewText(R.id.widget_item_name, entry.label)

        // Highlight background when selected
        views.setInt(
            R.id.widget_item_root,
            "setBackgroundResource",
            if (entry.isSelected) R.drawable.widget_item_selected_bg else android.R.color.transparent
        )

        // Selection checkmark
        views.setViewVisibility(R.id.widget_item_check, if (entry.isSelected) View.VISIBLE else View.GONE)

        // Status dot (blue = frozen, green = active)
        views.setInt(
            R.id.widget_item_badge,
            "setBackgroundResource",
            if (entry.isFrozen) R.drawable.widget_badge_blue else R.drawable.widget_badge_green
        )

        // App icon (slightly faded & desaturated if frozen)
        try {
            val d = context.packageManager.getApplicationIcon(entry.packageName)
            val bmp = renderIconBitmap(d, 96, dimmed = entry.isFrozen)
            views.setImageViewBitmap(R.id.widget_item_icon, bmp)
        } catch (_: Throwable) {
            views.setImageViewResource(R.id.widget_item_icon, android.R.drawable.sym_def_app_icon)
        }

        // Fill-in click toggles selection directly in widget
        val fillIn = Intent().apply {
            putExtra(FreezeFolderWidgetProvider.EXTRA_PACKAGE, entry.packageName)
        }
        views.setOnClickFillInIntent(R.id.widget_item_root, fillIn)

        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = entries.getOrNull(position)?.packageName.hashCode().toLong()

    override fun hasStableIds(): Boolean = true

    private fun renderIconBitmap(drawable: Drawable, sizePx: Int, dimmed: Boolean): Bitmap {
        val raw = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val rawCanvas = Canvas(raw)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(rawCanvas)
        if (!dimmed) return raw

        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val cm = ColorMatrix().apply { setSaturation(0.35f) }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
            alpha = 165
        }
        canvas.drawBitmap(raw, 0f, 0f, paint)
        raw.recycle()
        return out
    }
}
