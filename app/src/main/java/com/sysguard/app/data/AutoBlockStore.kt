package com.sysguard.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AutoBlockStore {
    private const val PREFS_NAME = "sysguard_autoblock"
    private const val KEY_BLOCKED = "blocked_packages"
    private const val KEY_IDLE_BLOCKED = "idle_blocked_packages"
    private const val KEY_IDLE_MINUTES = "idle_timeout_minutes"

    private val _blockedPackages = MutableStateFlow<Set<String>>(emptySet())
    val blockedPackages: StateFlow<Set<String>> = _blockedPackages.asStateFlow()

    private val _idleBlockedPackages = MutableStateFlow<Set<String>>(emptySet())
    val idleBlockedPackages: StateFlow<Set<String>> = _idleBlockedPackages.asStateFlow()

    private val _idleTimeoutMinutes = MutableStateFlow(1)
    val idleTimeoutMinutes: StateFlow<Int> = _idleTimeoutMinutes.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            _blockedPackages.value = prefs.getStringSet(KEY_BLOCKED, emptySet())?.toSet() ?: emptySet()
            _idleBlockedPackages.value = prefs.getStringSet(KEY_IDLE_BLOCKED, emptySet())?.toSet() ?: emptySet()
            _idleTimeoutMinutes.value = prefs.getInt(KEY_IDLE_MINUTES, 1).coerceIn(1, 60)
            loaded = true
        }
    }

    fun getBlocked(context: Context): Set<String> {
        ensureLoaded(context)
        return _blockedPackages.value
    }

    fun getIdleBlocked(context: Context): Set<String> {
        ensureLoaded(context)
        return _idleBlockedPackages.value
    }

    fun getIdleTimeoutMinutes(context: Context): Int {
        ensureLoaded(context)
        return _idleTimeoutMinutes.value
    }

    fun setIdleTimeoutMinutes(context: Context, minutes: Int) {
        ensureLoaded(context)
        val clamped = minutes.coerceIn(1, 60)
        _idleTimeoutMinutes.value = clamped
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_IDLE_MINUTES, clamped)
            .apply()
    }

    fun addAll(context: Context, packages: Collection<String>) {
        ensureLoaded(context)
        saveBlocked(context, _blockedPackages.value + packages)
    }

    fun remove(context: Context, packageName: String) {
        ensureLoaded(context)
        saveBlocked(context, _blockedPackages.value - packageName)
    }

    fun toggleIdleBlock(context: Context, packageName: String): Boolean {
        ensureLoaded(context)
        val nowEnabled = !_idleBlockedPackages.value.contains(packageName)
        val updated = if (nowEnabled) {
            _idleBlockedPackages.value + packageName
        } else {
            _idleBlockedPackages.value - packageName
        }
        _idleBlockedPackages.value = updated
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_IDLE_BLOCKED, updated)
            .apply()
        return nowEnabled
    }

    fun addIdleBlockedBatch(context: Context, packages: Collection<String>): Int {
        ensureLoaded(context)
        val updated = _idleBlockedPackages.value + packages
        _idleBlockedPackages.value = updated
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_IDLE_BLOCKED, updated)
            .apply()
        return packages.size
    }

    private fun saveBlocked(context: Context, updated: Set<String>) {
        _blockedPackages.value = updated
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_BLOCKED, updated)
            .apply()
    }
}
