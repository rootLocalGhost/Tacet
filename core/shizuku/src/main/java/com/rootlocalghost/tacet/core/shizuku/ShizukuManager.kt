package com.rootlocalghost.tacet.core.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import com.rootlocalghost.tacet.core.shizuku.model.CommandResult
import com.rootlocalghost.tacet.core.shizuku.model.PrivilegeStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ShizukuManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    companion object {
        const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        private const val REQUEST_CODE_SHIZUKU = 10042
        private const val BIND_TIMEOUT_MS = 5_000L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val serviceMutex = Mutex()

    private val _privilegeStatus = MutableStateFlow<PrivilegeStatus>(PrivilegeStatus.Checking)
    val privilegeStatus: StateFlow<PrivilegeStatus> = _privilegeStatus.asStateFlow()

    @Volatile
    private var rootFallbackEnabled: Boolean = false

    @Volatile
    private var shellService: IShellUserService? = null

    @Volatile
    private var pendingConnection: CompletableDeferred<IShellUserService?>? = null

    private val userServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(context.packageName, ShellUserService::class.java.name),
        )
            .daemon(false)
            .processNameSuffix("shizuku_shell")
            .debuggable(BuildConfig.DEBUG)
            .version(1)
    }

    private val userServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val service = binder?.let { IShellUserService.Stub.asInterface(it) }
            shellService = service
            pendingConnection?.complete(service)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            shellService = null
            pendingConnection?.complete(null)
            pendingConnection = null
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        scope.launch { refreshStatus() }
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        shellService = null
        scope.launch { refreshStatus() }
    }

    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == REQUEST_CODE_SHIZUKU) {
                scope.launch {
                    if (grantResult == PackageManager.PERMISSION_GRANTED) {
                        ensureShellServiceBound()
                    }
                    refreshStatus()
                }
            }
        }

    init {
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionResultListener)
        scope.launch { refreshStatus() }
    }

    fun setRootFallbackEnabled(enabled: Boolean) {
        rootFallbackEnabled = enabled
        scope.launch { refreshStatus() }
    }

    suspend fun refreshStatus(): PrivilegeStatus = withContext(Dispatchers.IO) {
        val status = resolveStatus()
        _privilegeStatus.value = status
        status
    }

    private fun resolveStatus(): PrivilegeStatus {
        val binderAlive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        if (binderAlive) {
            if (Shizuku.isPreV11()) {
                return checkRootOrReturn(PrivilegeStatus.ShizukuNotRunning)
            }
            val granted = runCatching {
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)

            return if (granted) {
                val uid = runCatching { Shizuku.getUid() }.getOrDefault(-1)
                val version = runCatching { Shizuku.getVersion() }.getOrDefault(-1)
                PrivilegeStatus.ShizukuReady(
                    uid = uid,
                    version = version,
                    isSui = uid == 0,
                )
            } else {
                val rationale = runCatching {
                    Shizuku.shouldShowRequestPermissionRationale()
                }.getOrDefault(false)
                PrivilegeStatus.PermissionRequired(shouldShowRationale = rationale)
            }
        }

        val shizukuInstalled = isPackageInstalled(SHIZUKU_PACKAGE)
        val fallbackState = if (shizukuInstalled) {
            PrivilegeStatus.ShizukuNotRunning
        } else {
            PrivilegeStatus.ShizukuNotInstalled
        }
        return checkRootOrReturn(fallbackState)
    }

    private fun checkRootOrReturn(defaultStatus: PrivilegeStatus): PrivilegeStatus {
        if (!rootFallbackEnabled) return defaultStatus
        val rootCheck = executeDirectRoot(arrayOf("id"))
        return if (rootCheck.isSuccess && rootCheck.stdout.contains("uid=0")) {
            PrivilegeStatus.RootReady(suBanner = rootCheck.stdout.lineSequence().firstOrNull())
        } else {
            defaultStatus
        }
    }

    fun requestShizukuPermission() {
        val runCatching = runCatching {
            if (Shizuku.pingBinder() && !Shizuku.isPreV11()) {
                Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
            }
        }
    }

    suspend fun executePrivilegedCommand(command: List<String>): CommandResult =
        withContext(Dispatchers.IO) {
            val current = _privilegeStatus.value
            val status = if (current.isOperational) current else refreshStatus()
            when (status) {
                is PrivilegeStatus.ShizukuReady -> {
                    val service = ensureShellServiceBound()
                        ?: run {
                            refreshStatus()
                            return@withContext CommandResult(
                                exitCode = -1,
                                stdout = "",
                                stderr = "Failed to bind Shizuku shell service",
                            )
                        }
                    runCatching {
                        val result = service.exec(command.toTypedArray())
                        CommandResult(
                            exitCode = result.getOrNull(0)?.toIntOrNull() ?: -1,
                            stdout = result.getOrNull(1).orEmpty(),
                            stderr = result.getOrNull(2).orEmpty(),
                        )
                    }.getOrElse { error ->
                        shellService = null
                        refreshStatus()
                        CommandResult(
                            exitCode = -1,
                            stdout = "",
                            stderr = error.message ?: "Shizuku IPC error",
                        )
                    }
                }

                is PrivilegeStatus.RootReady -> {
                    executeDirectRoot(command.toTypedArray())
                }

                else -> {
                    CommandResult(
                        exitCode = -1,
                        stdout = "",
                        stderr = "Privileged backend unavailable ($status)",
                    )
                }
            }
        }

    private suspend fun ensureShellServiceBound(): IShellUserService? = serviceMutex.withLock {
        val current = shellService
        if (current != null && current.asBinder().pingBinder()) {
            return@withLock current
        }
        val deferred = CompletableDeferred<IShellUserService?>()
        pendingConnection = deferred
        try {
            runCatching {
                Shizuku.bindUserService(userServiceArgs, userServiceConnection)
            }.onFailure {
                deferred.complete(null)
            }
            withTimeoutOrNull(BIND_TIMEOUT_MS) { deferred.await() }
        } finally {
            if (pendingConnection === deferred) {
                pendingConnection = null
            }
        }
    }

    private fun executeDirectRoot(command: Array<String>): CommandResult {
        return try {
            val joined = command.joinToString(" ") { arg ->
                "'" + arg.replace("'", "'\\''") + "'"
            }
            val process = ProcessBuilder("su", "-c", joined).start()
            val stdout = StringBuilder()
            val stderr = StringBuilder()

            val outThread = Thread {
                BufferedReader(InputStreamReader(process.inputStream)).use { r ->
                    r.forEachLine { stdout.appendLine(it) }
                }
            }
            val errThread = Thread {
                BufferedReader(InputStreamReader(process.errorStream)).use { r ->
                    r.forEachLine { stderr.appendLine(it) }
                }
            }
            outThread.start()
            errThread.start()

            val finished = process.waitFor(20, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return CommandResult(124, stdout.toString().trim(), "Root command timed out")
            }
            outThread.join(1_500)
            errThread.join(1_500)
            CommandResult(process.exitValue(), stdout.toString().trim(), stderr.toString().trim())
        } catch (t: Throwable) {
            CommandResult(-1, "", t.message ?: "Root su unavailable")
        }
    }

    fun isShizukuInstalled(): Boolean = isPackageInstalled(SHIZUKU_PACKAGE)

    private fun isPackageInstalled(packageName: String): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(0L),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            true
        }.getOrDefault(false)
    }

    fun buildDeveloperOptionsIntent(): Intent {
        return Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildOpenShizukuIntent(): Intent? {
        return context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildInstallShizukuIntent(): Intent {
        return Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://shizuku.rikka.app/download/"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun release() {
        val runCatching = runCatching {
            Shizuku.unbindUserService(userServiceArgs, userServiceConnection, true)
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
            Shizuku.removeRequestPermissionResultListener(permissionResultListener)
        }
    }
}
