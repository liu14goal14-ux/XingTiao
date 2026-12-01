package io.github.oneuicontrol.app.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.oneuicontrol.app.data.AppAdviceTier
import io.github.oneuicontrol.app.data.BackgroundManagerRepository
import io.github.oneuicontrol.app.data.BackgroundPolicyMode
import io.github.oneuicontrol.app.data.CompileState
import io.github.oneuicontrol.app.data.DebloatCatalog
import io.github.oneuicontrol.app.data.DebloatTier
import io.github.oneuicontrol.app.data.DebloatUiState
import io.github.oneuicontrol.app.data.DeviceDiagnostics
import io.github.oneuicontrol.app.data.DiagnosticsRepository
import io.github.oneuicontrol.app.data.ManagedAppUi
import io.github.oneuicontrol.app.data.PreCategory
import io.github.oneuicontrol.app.data.SReminderPurifyState
import io.github.oneuicontrol.app.data.SnapshotEntry
import io.github.oneuicontrol.app.data.SnapshotStore
import io.github.oneuicontrol.app.data.TweakUiState
import io.github.oneuicontrol.app.data.TweaksCatalog
import io.github.oneuicontrol.app.data.ShakeApp
import io.github.oneuicontrol.app.data.ShakeBlock
import io.github.oneuicontrol.app.shizuku.ShellFailure
import io.github.oneuicontrol.app.shizuku.ShizukuClient
import io.github.oneuicontrol.app.shizuku.ShizukuStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

enum class AppFilter(val title: String) {
    REC("建议调整"),
    ALL("全部"),
    STRICT("禁止后台"),
    KEEP("后台常驻"),
    DEFAULT("系统托管")
}

/** A snackbar line; [undo] puts the change back; [isError] shows a warning mark instead of a tick. */
data class UiMessage(val text: String, val undo: (() -> Unit)? = null, val isError: Boolean = false)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val store = SnapshotStore(application)
    private val diagRepo = DiagnosticsRepository(application)
    private val bgRepo = BackgroundManagerRepository(application)

    val shizukuStatus: StateFlow<ShizukuStatus> = ShizukuClient.status
    val shizukuError: StateFlow<String?> = ShizukuClient.errorMessage

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()
    private val _busy = MutableStateFlow<Set<String>>(emptySet())
    val busyKeys = _busy.asStateFlow()

    private val _diagnostics = MutableStateFlow<DeviceDiagnostics?>(null)
    val diagnostics = _diagnostics.asStateFlow()
    private val _tweaks = MutableStateFlow<List<TweakUiState>>(emptyList())
    val tweaks = _tweaks.asStateFlow()
    private val _apps = MutableStateFlow<List<ManagedAppUi>>(emptyList())
    val apps = _apps.asStateFlow()
    private val _pre = MutableStateFlow<List<DebloatUiState>>(emptyList())
    val pre = _pre.asStateFlow()
    private val _sReminder = MutableStateFlow<SReminderPurifyState?>(null)
    val sReminder = _sReminder.asStateFlow()
    private val _snapshots = MutableStateFlow<List<SnapshotEntry>>(emptyList())
    val snapshots = _snapshots.asStateFlow()
    private val _compile = MutableStateFlow<CompileState>(CompileState.Idle)
    val compile = _compile.asStateFlow()

    private val _tab = MutableStateFlow(0)
    val tab = _tab.asStateFlow()
    private val _showLog = MutableStateFlow(false)
    val showLog = _showLog.asStateFlow()
    private val _appFilter = MutableStateFlow(AppFilter.REC)
    val appFilter = _appFilter.asStateFlow()
    private val _appSearch = MutableStateFlow("")
    val appSearch = _appSearch.asStateFlow()
    private val _preFilter = MutableStateFlow(PreCategory.REPORT)
    val preFilter = _preFilter.asStateFlow()

    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    init {
        ShizukuClient.init(application)
        _snapshots.value = store.listSnapshots()
        viewModelScope.launch {
            ShizukuClient.status.collect { st ->
                if (st == ShizukuStatus.CONNECTING || (st == ShizukuStatus.READY && _diagnostics.value == null)) refreshAll()
            }
        }
    }

    // ---------- navigation ----------

    fun selectTab(i: Int) { _tab.value = i }
    fun openLog() { _showLog.value = true }
    fun closeLog() { _showLog.value = false }
    fun setAppFilter(f: AppFilter) { _appFilter.value = f }
    fun setAppSearch(q: String) { _appSearch.value = q }
    fun setPreFilter(c: PreCategory) { _preFilter.value = c }
    fun goApps(f: AppFilter) { _appFilter.value = f; _appSearch.value = ""; _tab.value = 2 }
    fun goPre(c: PreCategory) { _preFilter.value = c; _tab.value = 3 }

    // ---------- loading ----------

    fun requestShizukuOrRefresh() {
        when (ShizukuClient.refreshStatus()) {
            ShizukuStatus.NEED_PERMISSION -> ShizukuClient.requestPermission()
            ShizukuStatus.NOT_INSTALLED -> fail("未检测到 Shizuku，请先安装并启动 Shizuku")
            ShizukuStatus.NOT_RUNNING -> fail("Shizuku 尚未启动，请在 Shizuku 中通过无线调试启动")
            else -> refreshAll()
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _snapshots.value = store.listSnapshots()
            if (ShizukuClient.refreshStatus() == ShizukuStatus.NEED_PERMISSION) return@launch
            if (!ShizukuClient.ensureBound()) return@launch
            _isLoading.value = true
            try {
                diagRepo.collect()
                    .onSuccess { _diagnostics.value = it }
                    .onFailure { fail("读取电量数据失败：${it.reason()}") }
                ShakeBlock.reapply(store)
                reloadState()
            } finally {
                _isLoading.value = false
            }
        }
    }

    /** Everything except the battery statistics. */
    private suspend fun reloadState() {
        reloadTweaks()
        reloadApps()
        reloadPre()
        reloadSpecials()
    }

    // A change reloads only its own area, so one tap costs one or two shell reads.
    private suspend fun reloadTweaks() {
        TweaksCatalog.loadStates().onSuccess { _tweaks.value = it }
        _snapshots.value = store.listSnapshots()
    }

    private suspend fun reloadTweak(id: String) {
        val cur = current(id) ?: return
        TweaksCatalog.loadOne(cur)?.let { fresh -> _tweaks.value = _tweaks.value.map { if (it.spec.id == id) fresh else it } }
        _snapshots.value = store.listSnapshots()
    }

    private suspend fun reloadApps() {
        bgRepo.loadApps(_diagnostics.value?.allAppMahByUid.orEmpty()).onSuccess { _apps.value = it }
        _snapshots.value = store.listSnapshots()
    }

    private suspend fun reloadApp(pkg: String) {
        val cur = appOf(pkg) ?: return
        bgRepo.reloadOne(cur)?.let { fresh -> _apps.value = _apps.value.map { if (it.packageName == pkg) fresh else it } }
        _snapshots.value = store.listSnapshots()
    }

    private suspend fun reloadPreItem(pkg: String) {
        val cur = preOf(pkg) ?: return
        DebloatCatalog.loadOne(cur)?.let { fresh -> _pre.value = _pre.value.map { if (it.spec.packageName == pkg) fresh else it } }
        _snapshots.value = store.listSnapshots()
    }

    private suspend fun reloadPre() {
        DebloatCatalog.loadStates().onSuccess { _pre.value = it }
        _snapshots.value = store.listSnapshots()
    }

    private suspend fun reloadSpecials() {
        DebloatCatalog.loadSReminderPurifyState().onSuccess { _sReminder.value = it }
        _snapshots.value = store.listSnapshots()
    }

    // ---------- the shared change path ----------

    /**
     * Runs one change. When [key] already has a record whose origin is [targetOrigin], the
     * change is a return to the first-seen state, so the record is replayed and removed instead
     * of writing new values. The snackbar's undo replays the record this change created, or
     * else runs [inverse].
     */
    private fun change(
        key: String,
        targetOrigin: String,
        doneText: String,
        apply: suspend () -> Result<*>,
        inverse: suspend () -> Result<*>?,
        reload: suspend () -> Unit
    ) {
        if (key in _busy.value) return
        _busy.value = _busy.value + key
        viewModelScope.launch {
            try {
                val rec = store.find(key)
                val res = if (rec != null && rec.origin.isNotEmpty() && rec.origin == targetOrigin) store.restoreOne(rec) else apply()
                if (rec == null) res.exceptionOrNull()?.let { rollBack(key, it) }
                reload()
                res.onSuccess {
                    _messages.tryEmit(UiMessage(doneText, undoFor(key, rec != null, inverse, reload)))
                }.onFailure { fail("未完成：${it.reason()}") }
            } finally {
                _busy.value = _busy.value - key
            }
        }
    }

    /**
     * A change that created its record and then failed: when nothing ran (Shizuku not ready) the record
     * is dropped; when a command ran, the record is replayed so a half-done change is put back.
     */
    private suspend fun rollBack(key: String, error: Throwable) {
        val created = store.find(key) ?: return
        if (error is ShellFailure) store.restoreOne(created) else store.removeById(created.id)
    }

    private fun undoFor(key: String, hadRecord: Boolean, inverse: suspend () -> Result<*>?, reload: suspend () -> Unit): () -> Unit = {
        viewModelScope.launch {
            if (key in _busy.value) return@launch
            _busy.value = _busy.value + key
            try {
                val created = if (hadRecord) null else store.find(key)
                val res = if (created != null) store.restoreOne(created) else inverse() ?: Result.failure(IllegalStateException("该项已不在列表中"))
                reload()
                res.onSuccess { say("已撤回") }.onFailure { fail("撤回未完成：${it.reason()}") }
            } finally {
                _busy.value = _busy.value - key
            }
        }
    }

    // ---------- hidden settings ----------

    fun setTweak(t: TweakUiState, on: Boolean) {
        if (t.spec.choices.isNotEmpty()) return setTweakChoice(t, t.spec.targets.first().let { if (on) it.optimizedValue else it.stockDefaultValue })
        _tweaks.value = _tweaks.value.map { if (it.spec.id == t.spec.id) it.copy(isOptimized = on) else it }
        change(
            key = TweaksCatalog.targetKey(t.spec),
            targetOrigin = if (on) "on" else "off",
            doneText = (if (on) "已开启：" else "已恢复：") + t.spec.title,
            apply = { TweaksCatalog.setOptimized(t, on, store) },
            inverse = { current(t.spec.id)?.let { TweaksCatalog.setOptimized(it, !on, store) } },
            reload = { reloadTweak(t.spec.id) }
        )
    }

    fun setTweakChoice(t: TweakUiState, value: String) {
        val label = t.spec.choices.firstOrNull { TweaksCatalog.matchesValue(it.value, value) }?.label ?: value
        _tweaks.value = _tweaks.value.map {
            if (it.spec.id != t.spec.id) it
            else it.copy(currentValues = t.spec.targets.associate { k -> "${k.table}/${k.key}" to value }, isOptimized = t.spec.targets.any { k -> !TweaksCatalog.matchesValue(value, k.stockDefaultValue) })
        }
        change(
            key = TweaksCatalog.targetKey(t.spec),
            targetOrigin = TweaksCatalog.valueOrigin(t.spec) { value },
            doneText = "${t.spec.title}：$label",
            apply = { TweaksCatalog.write(t, store) { value } },
            inverse = { current(t.spec.id)?.let { cur -> TweaksCatalog.write(cur, store) { k -> t.currentOf(k) } } },
            reload = { reloadTweak(t.spec.id) }
        )
    }

    private fun current(tweakId: String) = _tweaks.value.firstOrNull { it.spec.id == tweakId }

    /** Blocks the apps in [picked] and frees the rest of [apps] that are blocked now. */
    fun setShake(apps: List<ShakeApp>, picked: Set<String>) {
        viewModelScope.launch {
            _isLoading.value = true
            val undo = mutableListOf<suspend () -> Result<*>?>()
            var blocked = 0
            var freed = 0
            var failed = 0
            for (a in apps) {
                val key = ShakeBlock.targetKey(a.pkg)
                val rec = store.find(key)
                if (a.pkg in picked && rec == null) {
                    val res = ShakeBlock.block(a, store)
                    if (res.isSuccess) { blocked++; undo.add { store.find(key)?.let { store.restoreOne(it) } } }
                    else { failed++; res.exceptionOrNull()?.let { rollBack(key, it) } }
                } else if (a.pkg !in picked && rec != null) {
                    if (store.restoreOne(rec).isSuccess) { freed++; undo.add { ShakeBlock.block(a, store) } } else failed++
                }
            }
            _snapshots.value = store.listSnapshots()
            _isLoading.value = false
            if (blocked + freed + failed == 0) return@launch
            val text = listOfNotNull(
                "已屏蔽 $blocked 个".takeIf { blocked > 0 },
                "已恢复 $freed 个".takeIf { freed > 0 },
                "$failed 个未成功".takeIf { failed > 0 }
            ).joinToString("，")
            _messages.tryEmit(UiMessage(text, batchUndo(undo), isError = failed > 0))
        }
    }

    /** Settings not yet at the suggested value; the batch sheet ticks the ones that cost no habit. */
    fun batchTweaks(): List<TweakUiState> = _tweaks.value.filter { !it.isOptimized }

    fun applyTweaks(ids: Set<String>) {
        val targets = batchTweaks().filter { it.spec.id in ids }
        if (targets.isEmpty()) return
        viewModelScope.launch {
            _isLoading.value = true
            val undo = mutableListOf<suspend () -> Result<*>?>()
            var ok = 0
            var failed = 0
            for (t in targets) {
                val key = TweaksCatalog.targetKey(t.spec)
                val rec = store.find(key)
                val origin = if (t.spec.choices.isEmpty()) "on" else TweaksCatalog.valueOrigin(t.spec) { it.optimizedValue }
                val res = if (rec != null && rec.origin == origin) store.restoreOne(rec) else TweaksCatalog.setOptimized(t, true, store)
                if (res.isSuccess) {
                    ok++
                    undo.add(if (rec == null) ({ store.find(key)?.let { store.restoreOne(it) } }) else ({ current(t.spec.id)?.let { cur -> TweaksCatalog.write(cur, store) { k -> t.currentOf(k) } } }))
                } else {
                    failed++
                    if (rec == null) res.exceptionOrNull()?.let { rollBack(key, it) }
                }
            }
            reloadTweaks()
            _isLoading.value = false
            val text = if (failed == 0) "已开启 $ok 项设置" else "已开启 $ok 项，$failed 项未成功"
            _messages.tryEmit(UiMessage(text, batchUndo(undo), isError = failed > 0))
        }
    }

    fun startCompile() {
        if (_compile.value == CompileState.Running) return
        viewModelScope.launch {
            TweaksCatalog.startCompile().onFailure {
                fail("无法启动预编译：${it.reason()}")
                return@launch
            }
            _compile.value = CompileState.Running
            val done = withTimeoutOrNull(30 * 60_000L) {
                var r: CompileState.Finished? = null
                while (r == null) {
                    delay(5000)
                    r = TweaksCatalog.compileResult()
                }
                r
            } ?: CompileState.Finished(ok = false, detail = "超过 30 分钟未结束，已停止等待")
            _compile.value = done
            if (done.ok) say("预编译${done.detail}") else fail("预编译${done.detail}")
        }
    }

    fun openDeviceCare() {
        val ctx = getApplication<Application>()
        // sm_cn is the China build's device care, lool the global one.
        val intent = listOf("com.samsung.android.sm_cn", "com.samsung.android.lool").firstNotNullOfOrNull { ctx.packageManager.getLaunchIntentForPackage(it) }
            ?: Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(intent) }.onFailure { say("请前往 设置 > 设备维护 > 内存 > RAM Plus") }
    }

    // ---------- app background ----------

    fun setAppMode(app: ManagedAppUi, mode: BackgroundPolicyMode) {
        if (app.policyMode == mode && !app.systemPartialRestricted) return
        _apps.value = _apps.value.map { if (it.packageName == app.packageName) it.copy(policyMode = mode, systemPartialRestricted = false) else it }
        val prev = app.policyMode
        change(
            key = bgRepo.targetKey(app),
            targetOrigin = mode.name,
            doneText = "${app.appLabel} 已设为${mode.label}",
            apply = { bgRepo.applyPolicy(app, mode, store) },
            inverse = { appOf(app.packageName)?.let { bgRepo.applyPolicy(it, prev, store) } },
            reload = { reloadApp(app.packageName) }
        )
    }

    private fun appOf(pkg: String) = _apps.value.firstOrNull { it.packageName == pkg }

    /**
     * What "按建议调整" would change. An app the user already set by hand (in Xingtiao, or a
     * "依使用场景" app put on 禁止后台) starts unticked, so a batch does not undo their choice.
     */
    fun batchApps(): List<Pair<ManagedAppUi, Boolean>> = _apps.value.filter { it.needsChange }.map { app ->
        app to (app.adviceTier != AppAdviceTier.CAUTION && store.find(bgRepo.targetKey(app)) == null)
    }

    fun applyAllRecommended(pkgs: Set<String>) {
        val targets = _apps.value.filter { it.needsChange && it.packageName in pkgs }
        if (targets.isEmpty()) return
        viewModelScope.launch {
            _isLoading.value = true
            val undo = mutableListOf<suspend () -> Result<*>?>()
            var ok = 0
            var failed = 0
            for (app in targets) {
                val mode = app.recommended ?: BackgroundPolicyMode.DEFAULT
                val key = bgRepo.targetKey(app)
                val rec = store.find(key)
                val res = if (rec != null && rec.origin == mode.name) store.restoreOne(rec) else bgRepo.applyPolicy(app, mode, store)
                if (res.isSuccess) {
                    ok++
                    val prev = app.policyMode
                    val step: suspend () -> Result<*>? = if (rec == null) {
                        { store.find(key)?.let { store.restoreOne(it) } }
                    } else {
                        { appOf(app.packageName)?.let { bgRepo.applyPolicy(it, prev, store) } }
                    }
                    undo.add(step)
                } else {
                    failed++
                    if (rec == null) res.exceptionOrNull()?.let { rollBack(key, it) }
                }
            }
            reloadApps()
            _isLoading.value = false
            val text = if (failed == 0) "已按建议调整 $ok 个应用" else "已调整 $ok 个应用，$failed 个未成功"
            _messages.tryEmit(UiMessage(text, batchUndo(undo), isError = failed > 0))
        }
    }

    private fun batchUndo(steps: List<suspend () -> Result<*>?>): (() -> Unit)? = if (steps.isEmpty()) null else {
        {
            viewModelScope.launch {
                _isLoading.value = true
                val failed = steps.asReversed().count { it()?.isSuccess != true }
                reloadState()
                _isLoading.value = false
                if (failed == 0) say("已撤回") else fail("已撤回 ${steps.size - failed} 项，$failed 项未完成，原因已记在修改记录中")
            }
        }
    }

    // ---------- preinstalled components ----------

    fun stopPre(item: DebloatUiState) = change(
        key = DebloatCatalog.targetKey(item.spec.packageName),
        targetOrigin = "stopped",
        doneText = "已停用：${item.spec.title}",
        apply = { DebloatCatalog.cleanItem(item, store) },
        inverse = { preOf(item.spec.packageName)?.let { DebloatCatalog.restoreItem(it, store) } },
        reload = { reloadPreItem(item.spec.packageName) }
    )

    fun restorePre(item: DebloatUiState) = change(
        key = DebloatCatalog.targetKey(item.spec.packageName),
        targetOrigin = "running",
        doneText = "已恢复：${item.spec.title}",
        apply = { DebloatCatalog.restoreItem(item, store) },
        inverse = { preOf(item.spec.packageName)?.let { DebloatCatalog.cleanItem(it, store) } },
        reload = { reloadPreItem(item.spec.packageName) }
    )

    private fun preOf(pkg: String) = _pre.value.firstOrNull { it.spec.packageName == pkg }

    /** The SAFE items of a category on this phone; items that need a confirmation are left to their own rows. */
    fun batchPre(cat: PreCategory): List<DebloatUiState> =
        _pre.value.filter { it.spec.category == cat && it.isPresent && it.spec.tier == DebloatTier.SAFE_CLEAN }

    /** Components on this phone that only push promotions or serve ads, wherever they sit in the preinstall tab. */
    fun batchAds(): List<DebloatUiState> =
        _pre.value.filter { it.spec.packageName in DebloatCatalog.adPackages && it.isPresent && it.spec.tier == DebloatTier.SAFE_CLEAN }

    /** Stops the picked items of [cat] that run and starts again the unpicked ones that are stopped. */
    fun setPre(cat: PreCategory, picked: Set<String>) {
        val items = batchPre(cat)
        stopAll(items.filter { it.isActive && it.spec.packageName in picked }, items.filter { it.isCleaned && it.spec.packageName !in picked })
    }

    /** Stops the picked ad components that run and starts again the unpicked ones that are stopped. */
    fun setAds(picked: Set<String>) {
        val items = batchAds()
        stopAll(items.filter { it.isActive && it.spec.packageName in picked }, items.filter { it.isCleaned && it.spec.packageName !in picked })
    }

    /** A change that has a record is undone through it, so the record keeps the state before Xingtiao. */
    private fun stopAll(targets: List<DebloatUiState>, starts: List<DebloatUiState> = emptyList()) {
        if (targets.isEmpty() && starts.isEmpty()) return
        viewModelScope.launch {
            _isLoading.value = true
            val undo = mutableListOf<suspend () -> Result<*>?>()
            var stopped = 0
            var started = 0
            var failed = 0
            for (item in targets + starts) {
                val stop = item in targets
                val key = DebloatCatalog.targetKey(item.spec.packageName)
                val rec = store.find(key)
                val res = if (rec != null && rec.origin == (if (stop) "stopped" else "running")) store.restoreOne(rec)
                    else if (stop) DebloatCatalog.cleanItem(item, store) else DebloatCatalog.restoreItem(item, store)
                if (res.isSuccess) {
                    if (stop) stopped++ else started++
                    val step: suspend () -> Result<*>? = if (rec == null) {
                        { store.find(key)?.let { store.restoreOne(it) } }
                    } else {
                        { preOf(item.spec.packageName)?.let { if (stop) DebloatCatalog.restoreItem(it, store) else DebloatCatalog.cleanItem(it, store) } }
                    }
                    undo.add(step)
                } else {
                    failed++
                    if (rec == null) res.exceptionOrNull()?.let { rollBack(key, it) }
                }
            }
            reloadPre()
            _isLoading.value = false
            val text = listOfNotNull(
                "已停用 $stopped 项".takeIf { stopped > 0 || targets.isNotEmpty() },
                "已恢复 $started 项".takeIf { started > 0 },
                "$failed 项被系统拒绝，建议保留".takeIf { failed > 0 }
            ).joinToString("，")
            _messages.tryEmit(UiMessage(text, batchUndo(undo), isError = failed > 0))
        }
    }

    fun setSReminderLock(lock: Boolean) {
        val st = _sReminder.value ?: return fail("尚未读取到生活助手状态，请下拉刷新")
        change(
            key = DebloatCatalog.SREMINDER_KEY,
            targetOrigin = if (lock) "on" else "off",
            doneText = (if (lock) "已收回：" else "已恢复：") + "生活助手权限",
            apply = {
                if (lock) DebloatCatalog.applySReminderPrivacyLock(st, store)
                else runAll(DebloatCatalog.sReminderRestoreCommands(st))
            },
            inverse = { _sReminder.value?.let { if (lock) runAll(DebloatCatalog.sReminderRestoreCommands(it)) else DebloatCatalog.applySReminderPrivacyLock(it, store) } },
            reload = { reloadSpecials() }
        )
    }

    /** For the two special items changed before v0.5, which have no record to replay. */
    private suspend fun runAll(cmds: List<String>): Result<Unit> {
        for (c in cmds) ShizukuClient.runChecked(c).onFailure { return Result.failure(it) }
        return Result.success(Unit)
    }

    // ---------- the record ----------

    fun undoEntry(entry: SnapshotEntry) {
        viewModelScope.launch {
            _isLoading.value = true
            val res = store.restoreOne(entry)
            reloadState()
            _isLoading.value = false
            res.onSuccess { say("已撤回：${entry.title}") }.onFailure { fail("撤回未完成，原因已记在该条下方") }
        }
    }

    fun undoAll() {
        viewModelScope.launch {
            _isLoading.value = true
            val (ok, failed) = store.restoreAll()
            reloadState()
            _isLoading.value = false
            if (failed == 0) say("已撤回全部 $ok 项，恢复至修改前状态") else fail("已撤回 $ok 项，$failed 项未完成，原因已记在各条下方")
        }
    }

    fun exportBackup() {
        val ctx = getApplication<Application>()
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("星调修改记录", store.exportJson()))
        say("修改记录已复制到剪贴板，可粘贴保存")
    }

    private fun say(text: String) {
        _messages.tryEmit(UiMessage(text))
    }

    private fun fail(text: String) {
        _messages.tryEmit(UiMessage(text, isError = true))
    }

    /** What the system said, not the command line that was sent. */
    private fun Throwable.reason(): String =
        ((this as? ShellFailure)?.output ?: message)?.lineSequence()?.firstOrNull { it.isNotBlank() }?.trim() ?: "操作失败"
}
