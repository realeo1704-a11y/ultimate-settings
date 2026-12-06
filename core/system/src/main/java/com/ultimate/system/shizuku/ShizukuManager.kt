package com.ultimate.system.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import rikka.shizuku.Shizuku
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong

/**
 * Single owner of the Shizuku binder and the privileged user service.
 *
 * UI code never talks to a Binder directly. It asks this manager to execute a command
 * and receives a verifiable [ShellResult].
 */
class ShizukuManager(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val _status = MutableStateFlow(ShizukuStatus())
    val status: StateFlow<ShizukuStatus> = _status.asStateFlow()

    private val _operations = MutableStateFlow<List<OperationLog>>(emptyList())
    val operations: StateFlow<List<OperationLog>> = _operations.asStateFlow()

    private val bindMutex = Mutex()
    @Volatile private var shell: IShizukuShellService? = null
    @Volatile private var bindInFlight = false
    private val operationSequence = AtomicLong(0)

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refresh()
        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            connectUserService()
        }
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        shell = null
        refresh()
    }

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
        refresh()
        if (grantResult == PackageManager.PERMISSION_GRANTED) {
            connectUserService()
        }
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            shell = service?.let { IShizukuShellService.Stub.asInterface(it) }
            bindInFlight = false
            _status.value = _status.value.copy(
                serviceConnected = shell != null,
                lastConnectedAt = System.currentTimeMillis(),
                lastError = if (shell == null) "Shizuku returned an empty shell binder" else null
            )
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            shell = null
            bindInFlight = false
            _status.value = _status.value.copy(serviceConnected = false)
        }

        override fun onBindingDied(name: ComponentName?) {
            shell = null
            bindInFlight = false
            _status.value = _status.value.copy(serviceConnected = false)
        }
    }

    init {
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionListener)
        refresh()
    }

    fun refresh() {
        val packageManager = appContext.packageManager
        var managerVersion: String? = null
        var installed = false
        for (managerPackage in MANAGER_PACKAGES) {
            try {
                val info = packageManager.getPackageInfo(managerPackage, 0)
                installed = true
                managerVersion = info.versionName
                break
            } catch (_: PackageManager.NameNotFoundException) {
            }
        }

        val binderAvailable = try {
            Shizuku.pingBinder()
        } catch (_: Throwable) {
            false
        }

        var permission = false
        var version: Int? = null
        var patch: Int? = null
        var uid: Int? = null
        var preV11 = false
        var error: String? = null

        if (binderAvailable) {
            try {
                permission = Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
                version = Shizuku.getVersion()
                patch = Shizuku.getServerPatchVersion()
                uid = Shizuku.getUid()
                preV11 = Shizuku.isPreV11()
                if (permission) connectUserService()
            } catch (t: Throwable) {
                error = t.message ?: t.javaClass.simpleName
            }
        }

        _status.value = _status.value.copy(
            managerInstalled = installed,
            managerVersion = managerVersion,
            binderAvailable = binderAvailable,
            permissionGranted = permission,
            version = version,
            patchVersion = patch,
            serverUid = uid,
            preV11 = preV11,
            lastCheckedAt = System.currentTimeMillis(),
            lastError = error ?: _status.value.lastError
        )
    }

    fun requestPermission() {
        try {
            if (!Shizuku.pingBinder()) {
                _status.value = _status.value.copy(lastError = "Start Shizuku before requesting access")
                return
            }
            Shizuku.requestPermission(PERMISSION_REQUEST_CODE)
        } catch (t: Throwable) {
            _status.value = _status.value.copy(lastError = t.message ?: "Permission request failed")
        }
    }

    fun connectUserService() {
        if (bindInFlight || shell != null) return
        try {
            if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) return
            bindInFlight = true
            Shizuku.bindUserService(userServiceArgs(), serviceConnection)
            mainHandler.postDelayed({
                if (bindInFlight && shell == null) {
                    bindInFlight = false
                    _status.value = _status.value.copy(
                        serviceConnected = false,
                        lastError = "Shizuku did not start this app\u2019s user service. Keep Shizuku running and authorized, then retry."
                    )
                }
            }, 12_000L)
        } catch (t: Throwable) {
            bindInFlight = false
            _status.value = _status.value.copy(
                serviceConnected = false,
                lastError = t.message ?: "Unable to bind Shizuku shell"
            )
        }
    }

    fun disconnect() {
        try {
            if (shell != null) {
                Shizuku.unbindUserService(userServiceArgs(), serviceConnection, false)
            }
        } catch (_: Throwable) {
        } finally {
            shell = null
            bindInFlight = false
            _status.value = _status.value.copy(serviceConnected = false)
        }
    }

    private fun userServiceArgs(): Shizuku.UserServiceArgs =
        Shizuku.UserServiceArgs(ComponentName(appContext, ShizukuShellService::class.java))
            .daemon(false)
            .processNameSuffix("privileged_shell")
            .version(1)
            .debuggable(false)

    suspend fun execute(
        command: String,
        verifyVerification: Boolean = false
    ): ShellResult = withContext(Dispatchers.IO) {
        val safeCommand = command.trim()
        if (safeCommand.isEmpty()) {
            return@withContext recordFailure(safeCommand, "Empty command")
        }
        val started = SystemClock.elapsedRealtime()
        val running = ensureShell()
        if (running == null) {
            return@withContext recordFailure(
                safeCommand,
                _status.value.lastError ?: "Shizuku is not ready. Start Shizuku and grant access.",
                SystemClock.elapsedRealtime() - started
            )
        }
        try {
            val raw = running.execute(safeCommand)
            val parsed = parse(raw)
            val duration = SystemClock.elapsedRealtime() - started
            val result = ShellResult(
                command = safeCommand,
                stdout = parsed.first,
                stderr = "",
                exitCode = parsed.second,
                durationMs = duration
            )
            logOperation(result)
            result
        } catch (t: Throwable) {
            recordFailure(
                safeCommand,
                t.message ?: t.javaClass.simpleName,
                SystemClock.elapsedRealtime() - started
            )
        }
    }

    private suspend fun ensureShell(): IShizukuShellService? {
        shell?.let { return it }
        refresh()
        if (!_status.value.binderAvailable || !_status.value.permissionGranted) return null
        bindMutex.withLock {
            shell?.let { return it }
            connectUserService()
            var waited = 0L
            while (waited < 8_000L) {
                shell?.let { return it }
                delay(100L)
                waited += 100L
            }
            return null
        }
    }

    private fun parse(raw: String?): Pair<String, Int> {
        if (raw == null) return "No output from Shizuku" to 1
        val marker = raw.lineSequence().firstOrNull().orEmpty()
        val exit = marker.removePrefix("EXIT:").toIntOrNull() ?: 1
        val body = raw.removePrefix(marker).trimStart('\n')
        return body to exit
    }

    private fun recordFailure(command: String, message: String, duration: Long = 0L): ShellResult {
        val result = ShellResult(
            command = command,
            stdout = "",
            stderr = message,
            exitCode = 1,
            durationMs = duration,
            verifiedEngine = false
        )
        logOperation(result)
        return result
    }

    private fun logOperation(result: ShellResult) {
        val log = OperationLog(
            id = operationSequence.incrementAndGet(),
            command = result.command,
            success = result.success,
            exitCode = result.exitCode,
            durationMs = result.durationMs,
            timestamp = System.currentTimeMillis(),
            message = if (result.success) null else result.output.take(500)
        )
        _operations.value = (listOf(log) + _operations.value).take(MAX_LOG_ENTRIES)
    }

    companion object {
        private const val PERMISSION_REQUEST_CODE = 5701
        private const val MAX_LOG_ENTRIES = 100
        private val MANAGER_PACKAGES = listOf(
            "moe.shizuku.privileged.api",
            "rikka.sui"
        )
    }
}
