package com.sysguard.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class SafetySnapshot(
    val packageName: String,
    val appName: String,
    val action: String, // "disabled" or "uninstalled_user0"
    val timestampMs: Long
)

object SafetySnapshotStore {
    private const val PREFS = "sysguard_safety_snapshots"
    private const val KEY_LIST = "snapshots_json"

    private val _snapshots = MutableStateFlow<List<SafetySnapshot>>(emptyList())
    val snapshots: StateFlow<List<SafetySnapshot>> = _snapshots.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_LIST, "[]") ?: "[]"
            val list = mutableListOf<SafetySnapshot>()
            try {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    list.add(
                        SafetySnapshot(
                            packageName = obj.getString("pkg"),
                            appName = obj.getString("name"),
                            action = obj.getString("action"),
                            timestampMs = obj.getLong("ts")
                        )
                    )
                }
            } catch (_: Throwable) {
            }
            _snapshots.value = list
            loaded = true
        }
    }

    fun record(context: Context, packageName: String, appName: String, action: String) {
        ensureLoaded(context)
        val filtered = _snapshots.value.filterNot { it.packageName == packageName }
        val updated = listOf(
            SafetySnapshot(packageName, appName, action, System.currentTimeMillis())
        ) + filtered
        save(context, updated.take(100))
    }

    fun remove(context: Context, packageName: String) {
        ensureLoaded(context)
        save(context, _snapshots.value.filterNot { it.packageName == packageName })
    }

    fun clearAll(context: Context) {
        ensureLoaded(context)
        save(context, emptyList())
    }

    private fun save(context: Context, list: List<SafetySnapshot>) {
        _snapshots.value = list
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().apply {
                put("pkg", s.packageName)
                put("name", s.appName)
                put("action", s.action)
                put("ts", s.timestampMs)
            })
        }
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LIST, arr.toString())
            .apply()
    }
}
