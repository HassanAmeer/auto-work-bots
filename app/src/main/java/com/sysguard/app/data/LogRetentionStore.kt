package com.sysguard.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class LogRetention(val label: String, val days: Int?) {
    ONE_DAY("1 Day", 1),
    SEVEN_DAYS("7 Days", 7),
    FIFTEEN_DAYS("15 Days", 15),
    ONE_MONTH("1 Month", 30),
    THREE_MONTHS("3 Months", 90),
    SIX_MONTHS("6 Months", 180),
    ONE_YEAR("1 Year", 365),
    ALL_TIME("All Time", null)
}

object LogRetentionStore {
    private const val PREFS = "sysguard_log_prefs"
    private const val KEY_RETENTION = "log_retention_name"

    private val _retention = MutableStateFlow(LogRetention.SEVEN_DAYS)
    val retention: StateFlow<LogRetention> = _retention.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val name = prefs.getString(KEY_RETENTION, LogRetention.SEVEN_DAYS.name)
            _retention.value = LogRetention.entries.find { it.name == name } ?: LogRetention.SEVEN_DAYS
            loaded = true
        }
    }

    fun setRetention(context: Context, value: LogRetention) {
        ensureLoaded(context)
        _retention.value = value
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RETENTION, value.name)
            .apply()
    }
}
