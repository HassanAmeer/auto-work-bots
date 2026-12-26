package com.sysguard.app.data

import android.content.Context
import android.content.Intent
import com.sysguard.app.shizuku.ShizukuManager
import com.sysguard.app.widget.FreezeFolderWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Stores apps placed in the Freeze Folder (Mini Launcher / Home Screen Widget).
 * Any app frozen via this store is strictly disabled at OS level
 * (`pm disable-user --user 0 <pkg>` + `am force-stop <pkg>`) via Shizuku,
 * so it CANNOT run until explicitly unfrozen.
 */
object FreezeFolderStore {
    private const val PREFS = "sysguard_freeze_folder_prefs"
    private const val KEY_PACKAGES = "folder_packages"
    private const val KEY_WIDGET_SELECTED = "widget_selected_packages"

    private val _folderPackages = MutableStateFlow<Set<String>>(emptySet())
    val folderPackages: StateFlow<Set<String>> = _folderPackages.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val saved = prefs.getStringSet(KEY_PACKAGES, emptySet()) ?: emptySet()
            _folderPackages.value = saved.toSet()
            loaded = true
        }
    }

    fun getFolderPackagesSync(context: Context): Set<String> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val saved = prefs.getStringSet(KEY_PACKAGES, emptySet()) ?: emptySet()
        _folderPackages.value = saved.toSet()
        loaded = true
        return saved.toSet()
    }

    fun getWidgetSelected(context: Context): Set<String> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val folder = getFolderPackagesSync(context)
        val sel = prefs.getStringSet(KEY_WIDGET_SELECTED, emptySet()) ?: emptySet()
        return sel.intersect(folder)
    }

    fun toggleWidgetSelection(context: Context, packageName: String) {
        val current = getWidgetSelected(context).toMutableSet()
        if (!current.add(packageName)) {
            current.remove(packageName)
        }
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_WIDGET_SELECTED, current)
            .apply()
        FreezeFolderWidgetProvider.notifyWidgetChanged(context)
    }

    fun clearWidgetSelection(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_WIDGET_SELECTED, emptySet())
            .apply()
        FreezeFolderWidgetProvider.notifyWidgetChanged(context)
    }

    private fun persist(context: Context, set: Set<String>) {
        _folderPackages.value = set
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val sel = (prefs.getStringSet(KEY_WIDGET_SELECTED, emptySet()) ?: emptySet()).intersect(set)
        prefs.edit()
            .putStringSet(KEY_PACKAGES, set.toSet())
            .putStringSet(KEY_WIDGET_SELECTED, sel.toSet())
            .apply()
        FreezeFolderWidgetProvider.notifyWidgetChanged(context)
    }

    suspend fun addAndFreeze(context: Context, packageName: String): Boolean = withContext(Dispatchers.IO) {
        ensureLoaded(context)
        val ok = freezePackage(packageName)
        persist(context, _folderPackages.value + packageName)
        ok
    }

    /**
     * Multi-select batch freeze & add to folder.
     * Returns pair of (frozenCount, totalAdded).
     */
    suspend fun addAndFreezeBatch(context: Context, packages: Collection<String>): Pair<Int, Int> =
        withContext(Dispatchers.IO) {
            ensureLoaded(context)
            var frozen = 0
            packages.forEach { pkg ->
                if (freezePackage(pkg)) frozen++
            }
            persist(context, _folderPackages.value + packages)
            frozen to packages.size
        }

    suspend fun freezePackage(packageName: String): Boolean = withContext(Dispatchers.IO) {
        if (!ShizukuManager.isReady()) return@withContext false
        try {
            ShizukuManager.runShell("pm disable-user --user 0 $packageName")
            ShizukuManager.runShell("am force-stop $packageName")
            true
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun unfreezePackage(packageName: String): Boolean = withContext(Dispatchers.IO) {
        if (!ShizukuManager.isReady()) return@withContext false
        try {
            ShizukuManager.runShell("pm enable $packageName")
            true
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun unfreezeBatch(context: Context, packages: Collection<String>): Int =
        withContext(Dispatchers.IO) {
            if (!ShizukuManager.isReady()) return@withContext 0
            var count = 0
            packages.forEach { pkg ->
                if (unfreezePackage(pkg)) count++
            }
            clearWidgetSelection(context)
            FreezeFolderWidgetProvider.notifyWidgetChanged(context)
            count
        }

    suspend fun freezeBatch(context: Context, packages: Collection<String>): Int =
        withContext(Dispatchers.IO) {
            if (!ShizukuManager.isReady()) return@withContext 0
            var count = 0
            packages.forEach { pkg ->
                if (freezePackage(pkg)) count++
            }
            clearWidgetSelection(context)
            FreezeFolderWidgetProvider.notifyWidgetChanged(context)
            count
        }

    suspend fun unfreezeAndLaunch(context: Context, packageName: String): Boolean = withContext(Dispatchers.IO) {
        val ok = unfreezePackage(packageName)
        delay(250L)
        FreezeFolderWidgetProvider.notifyWidgetChanged(context)
        withContext(Dispatchers.Main) {
            try {
                val launch = context.packageManager.getLaunchIntentForPackage(packageName)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launch)
                    true
                } else {
                    false
                }
            } catch (_: Throwable) {
                ok
            }
        }
    }

    suspend fun freezeAllInFolder(context: Context): Int = withContext(Dispatchers.IO) {
        val all = getFolderPackagesSync(context)
        if (!ShizukuManager.isReady()) return@withContext 0
        var count = 0
        all.forEach { pkg ->
            if (freezePackage(pkg)) count++
        }
        FreezeFolderWidgetProvider.notifyWidgetChanged(context)
        count
    }

    suspend fun removeAndUnfreeze(context: Context, packageName: String) = withContext(Dispatchers.IO) {
        ensureLoaded(context)
        unfreezePackage(packageName)
        persist(context, _folderPackages.value - packageName)
    }

    suspend fun removeAndUnfreezeBatch(context: Context, packages: Collection<String>) =
        withContext(Dispatchers.IO) {
            ensureLoaded(context)
            packages.forEach { pkg -> unfreezePackage(pkg) }
            persist(context, _folderPackages.value - packages.toSet())
        }
}
