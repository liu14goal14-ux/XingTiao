package io.github.oneuicontrol.app.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import io.github.oneuicontrol.app.BuildConfig
import io.github.oneuicontrol.app.IShellService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import kotlin.coroutines.resume

class ShellFailure(val command: String, val output: String) :
    RuntimeException("$command\n${output.lines().take(3).joinToString("\n")}")

enum class ShizukuStatus {
    NOT_INSTALLED,
    NOT_RUNNING,
    NEED_PERMISSION,
    CONNECTING,
    READY,
    ERROR
}

object ShizukuClient {

    private const val REQ_CODE = 1001

    private val _status = MutableStateFlow(ShizukuStatus.NOT_RUNNING)
    val status: StateFlow<ShizukuStatus> = _status.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    @Volatile
    private var shellService: IShellService? = null

    private var appContext: Context? = null
    private var listenersRegistered = false
    private val bindMutex = Mutex()
    private val execMutex = Mutex()

    private val userServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(
                BuildConfig.APPLICATION_ID,
                PrivilegedShellService::class.java.name
            )
        )
            .daemon(false)
            .processNameSuffix("shizuku_shell")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshStatus()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        shellService = null
        _status.value = ShizukuStatus.NOT_RUNNING
    }

    private val permissionResultListener = Shizuku.OnRequestPermissionResultListener { reqCode, grantResult ->
        if (reqCode == REQ_CODE) {
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                refreshStatus()
            } else {
                _status.value = ShizukuStatus.NEED_PERMISSION
            }
        }
    }

    fun init(context: Context) {
        appContext = context.applicationContext
        if (!listenersRegistered) {
            listenersRegistered = true
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionResultListener)
        }
        refreshStatus()
    }

    fun refreshStatus(): ShizukuStatus {
        val ctx = appContext
        if (ctx != null && !isShizukuInstalled(ctx)) {
            shellService = null
            _status.value = ShizukuStatus.NOT_INSTALLED
            return _status.value
        }
        if (!Shizuku.pingBinder()) {
            shellService = null
            _status.value = ShizukuStatus.NOT_RUNNING
            return _status.value
        }
        val granted = try {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }
        if (!granted) {
            shellService = null
            _status.value = ShizukuStatus.NEED_PERMISSION
            return _status.value
        }
        _status.value = if (shellService?.asBinder()?.isBinderAlive == true) {
            ShizukuStatus.READY
        } else {
            ShizukuStatus.CONNECTING
        }
        return _status.value
    }

    fun requestPermission() {
        try {
            if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(REQ_CODE)
            } else {
                refreshStatus()
            }
        } catch (t: Throwable) {
            _errorMessage.value = t.message
            _status.value = ShizukuStatus.ERROR
        }
    }

    suspend fun ensureBound(): Boolean = bindMutex.withLock {
        val st = refreshStatus()
        if (st == ShizukuStatus.READY) return@withLock true
        if (st != ShizukuStatus.CONNECTING) return@withLock false

        val bound = withTimeoutOrNull(8000L) {
            suspendCancellableCoroutine<Boolean> { cont ->
                val conn = object : ServiceConnection {
                    override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                        shellService = IShellService.Stub.asInterface(service)
                        _errorMessage.value = null
                        _status.value = ShizukuStatus.READY
                        if (cont.isActive) cont.resume(true)
                    }

                    override fun onServiceDisconnected(name: ComponentName?) {
                        shellService = null
                        if (_status.value == ShizukuStatus.READY) {
                            _status.value = ShizukuStatus.CONNECTING
                        }
                    }
                }
                try {
                    Shizuku.bindUserService(userServiceArgs, conn)
                } catch (t: Throwable) {
                    _errorMessage.value = t.message
                    _status.value = ShizukuStatus.ERROR
                    if (cont.isActive) cont.resume(false)
                }
            }
        } ?: false

        if (!bound && _status.value == ShizukuStatus.CONNECTING) {
            _status.value = ShizukuStatus.ERROR
            _errorMessage.value = "Shizuku 服务绑定超时，请确认 Shizuku 运行正常后重试"
        }
        bound
    }

    /** Lenient: for reads. Fails only when the shell could not run the command at all. */
    suspend fun runShell(command: String): Result<String> = call { svc ->
        val out = svc.exec(command)
        if (out.startsWith("[ERROR]")) Result.failure(RuntimeException(out)) else Result.success(out)
    }

    /**
     * Strict: for changes. Fails on a non-zero exit code, a timeout, or the error text that
     * pm / cmd / appops print while still exiting 0.
     */
    suspend fun runChecked(command: String, timeoutSec: Int = 30): Result<String> = call { svc ->
        val raw = svc.execChecked(command, timeoutSec)
        val code = EXIT_TRAILER.find(raw)?.groupValues?.get(1)?.toIntOrNull() ?: -1
        val out = raw.substringBeforeLast("@@EXIT=").trimEnd()
        when {
            code == -2 -> Result.failure(ShellFailure(command, "执行超过 $timeoutSec 秒未结束"))
            code != 0 -> Result.failure(ShellFailure(command, out.ifBlank { "退出码 $code" }))
            FAILURE_TEXT.containsMatchIn(out) -> Result.failure(ShellFailure(command, out))
            else -> Result.success(out)
        }
    }

    /**
     * Several commands in one shell call, so one change costs one round trip instead of one per
     * command. Stops at the first non-zero exit; each command is braced so its own `|| true` stays local.
     */
    suspend fun runAllChecked(commands: List<String>, timeoutSec: Int = 30): Result<String> =
        runChecked(commands.joinToString(" && ") { "{ $it; }" }, timeoutSec)

    private suspend fun call(block: (IShellService) -> Result<String>): Result<String> = withContext(Dispatchers.IO) {
        if (!ensureBound()) {
            return@withContext Result.failure(
                IllegalStateException(_errorMessage.value ?: "Shizuku 未就绪 (${_status.value})")
            )
        }
        execMutex.withLock {
            val svc = shellService
                ?: return@withContext Result.failure(IllegalStateException("Shell 服务未连接"))
            try {
                block(svc)
            } catch (t: Throwable) {
                shellService = null
                refreshStatus()
                Result.failure(t)
            }
        }
    }

    private val EXIT_TRAILER = Regex("@@EXIT=(-?\\d+)@@\\s*$")
    private val FAILURE_TEXT = Regex("Exception|Failure \\[|^Error:|Unknown package", RegexOption.MULTILINE)

    private fun isShizukuInstalled(context: Context): Boolean {
        return try {
            context.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)
            true
        } catch (_: Throwable) {
            false
        }
    }
}
