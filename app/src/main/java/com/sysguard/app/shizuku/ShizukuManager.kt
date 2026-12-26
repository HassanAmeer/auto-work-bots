package com.sysguard.app.shizuku

import android.content.pm.PackageManager
import com.sysguard.app.data.CommandResult
import com.sysguard.app.data.ShizukuState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuRemoteProcess
import java.io.BufferedReader
import java.io.InputStreamReader
import java.lang.reflect.Method

object ShizukuManager {
    const val REQUEST_CODE_SHIZUKU = 4001

    private val _state = MutableStateFlow(ShizukuState.NOT_RUNNING)
    val state: StateFlow<ShizukuState> = _state.asStateFlow()

    private var newProcessMethod: Method? = null

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshState()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        _state.value = ShizukuState.NOT_RUNNING
    }

    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { _, grantResult ->
            _state.value = if (grantResult == PackageManager.PERMISSION_GRANTED) {
                ShizukuState.READY
            } else {
                ShizukuState.PERMISSION_NEEDED
            }
        }

    fun registerListeners() {
        try {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionResultListener)
        } catch (_: Throwable) {
        }
        refreshState()
    }

    fun unregisterListeners() {
        try {
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
            Shizuku.removeRequestPermissionResultListener(permissionResultListener)
        } catch (_: Throwable) {
        }
    }

    fun refreshState(): ShizukuState {
        val next = try {
            when {
                !Shizuku.pingBinder() -> ShizukuState.NOT_RUNNING
                Shizuku.isPreV11() -> ShizukuState.NOT_RUNNING
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> ShizukuState.READY
                else -> ShizukuState.PERMISSION_NEEDED
            }
        } catch (_: Throwable) {
            ShizukuState.NOT_RUNNING
        }
        _state.value = next
        return next
    }

    fun isReady(): Boolean = refreshState() == ShizukuState.READY

    fun requestPermission() {
        try {
            if (!Shizuku.pingBinder()) {
                _state.value = ShizukuState.NOT_RUNNING
                return
            }
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
            } else {
                _state.value = ShizukuState.READY
            }
        } catch (_: Throwable) {
            _state.value = ShizukuState.NOT_RUNNING
        }
    }

    private fun getNewProcessMethod(): Method {
        newProcessMethod?.let { return it }
        val method = Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java
        )
        method.isAccessible = true
        newProcessMethod = method
        return method
    }

    suspend fun runShell(command: String): CommandResult = withContext(Dispatchers.IO) {
        if (!isReady()) {
            return@withContext CommandResult(
                success = false,
                output = "",
                error = "Shizuku is not ready. Open Shizuku and grant permission first."
            )
        }
        var process: ShizukuRemoteProcess? = null
        try {
            val method = getNewProcessMethod()
            process = method.invoke(null, arrayOf("sh", "-c", command), null, null) as ShizukuRemoteProcess
            val stdout = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            val stderr = BufferedReader(InputStreamReader(process.errorStream)).use { it.readText() }
            val exitCode = process.waitFor()
            CommandResult(
                success = exitCode == 0,
                output = stdout.trimEnd(),
                error = stderr.trimEnd()
            )
        } catch (t: Throwable) {
            CommandResult(
                success = false,
                output = "",
                error = t.message ?: "Failed to execute Shizuku command"
            )
        } finally {
            try {
                process?.destroy()
            } catch (_: Throwable) {
            }
        }
    }
}
