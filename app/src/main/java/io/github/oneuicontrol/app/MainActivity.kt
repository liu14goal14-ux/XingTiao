package io.github.oneuicontrol.app

import android.graphics.Color as AColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.oneuicontrol.app.data.DebloatCatalog
import io.github.oneuicontrol.app.data.SetupStep
import io.github.oneuicontrol.app.data.SetupSteps
import io.github.oneuicontrol.app.data.ShakeBlock
import io.github.oneuicontrol.app.data.DebloatTier
import io.github.oneuicontrol.app.data.TweaksCatalog
import io.github.oneuicontrol.app.data.TweakRisk
import io.github.oneuicontrol.app.ui.AppFilter
import io.github.oneuicontrol.app.ui.MainViewModel
import io.github.oneuicontrol.app.data.BackgroundPolicyMode
import io.github.oneuicontrol.app.data.PreCategory
import io.github.oneuicontrol.app.ui.components.AppIcon
import io.github.oneuicontrol.app.ui.components.Tile
import io.github.oneuicontrol.app.ui.components.XIcons
import io.github.oneuicontrol.app.ui.components.tone
import io.github.oneuicontrol.app.ui.screens.AppSheet
import io.github.oneuicontrol.app.ui.screens.BatchItem
import io.github.oneuicontrol.app.ui.screens.BatchSheet
import io.github.oneuicontrol.app.ui.screens.StepsSheet
import io.github.oneuicontrol.app.ui.screens.AppsScreen
import io.github.oneuicontrol.app.ui.screens.HistoryScreen
import io.github.oneuicontrol.app.ui.screens.HomeScreen
import io.github.oneuicontrol.app.ui.screens.PreConfirmSheet
import io.github.oneuicontrol.app.ui.screens.PreLockedSheet
import io.github.oneuicontrol.app.ui.screens.PreinstallScreen
import io.github.oneuicontrol.app.ui.screens.SettingsScreen
import io.github.oneuicontrol.app.ui.screens.TweakSheet
import io.github.oneuicontrol.app.ui.screens.NoticeSheet
import io.github.oneuicontrol.app.ui.screens.UndoAllSheet
import io.github.oneuicontrol.app.ui.screens.progressOf
import io.github.oneuicontrol.app.ui.theme.Ink
import io.github.oneuicontrol.app.ui.theme.OneUICareTheme
import io.github.oneuicontrol.app.ui.theme.Tone
import androidx.compose.material3.SnackbarVisuals
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AColor.TRANSPARENT, AColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AColor.TRANSPARENT, AColor.TRANSPARENT)
        )
        setContent { OneUICareTheme { Root() } }
    }
}

/** A snackbar that also says whether it reports a failure. */
private class Snack(
    override val message: String,
    override val actionLabel: String?,
    val isError: Boolean
) : SnackbarVisuals {
    override val withDismissAction = false
    override val duration = SnackbarDuration.Short
}

private sealed interface SheetReq {
    data class Tweak(val id: String) : SheetReq
    data class App(val pkg: String) : SheetReq
    data class PreConfirm(val pkg: String) : SheetReq
    data class PreLocked(val pkg: String) : SheetReq
    data object UndoAll : SheetReq
    data object BatchApps : SheetReq
    data object BatchTweaks : SheetReq
    data object BatchAds : SheetReq
    data object BatchShake : SheetReq
    data class Steps(val ads: Boolean) : SheetReq
    data class BatchPre(val cat: PreCategory) : SheetReq
    data object Notice : SheetReq
}

private val TABS = listOf("概览", "设置", "应用", "预装")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Root(vm: MainViewModel = viewModel()) {
    val status by vm.shizukuStatus.collectAsState()
    val error by vm.shizukuError.collectAsState()
    val loading by vm.isLoading.collectAsState()
    val busy by vm.busyKeys.collectAsState()
    val diag by vm.diagnostics.collectAsState()
    val tweaks by vm.tweaks.collectAsState()
    val apps by vm.apps.collectAsState()
    val pre by vm.pre.collectAsState()
    val sr by vm.sReminder.collectAsState()
    val snapshots by vm.snapshots.collectAsState()
    val compile by vm.compile.collectAsState()
    val tab by vm.tab.collectAsState()
    val showLog by vm.showLog.collectAsState()
    val appFilter by vm.appFilter.collectAsState()
    val appSearch by vm.appSearch.collectAsState()
    val preFilter by vm.preFilter.collectAsState()

    val progress = remember(tweaks, apps, pre, sr) { progressOf(tweaks, apps, pre, sr) }
    val prefs = LocalContext.current.getSharedPreferences("oneui_care_ui", android.content.Context.MODE_PRIVATE)
    var sheet by remember { mutableStateOf<SheetReq?>(if (prefs.getBoolean("notice_seen", false)) null else SheetReq.Notice) }
    val ctx = LocalContext.current
    var stepsDone by remember { mutableStateOf(prefs.getStringSet("steps_done", emptySet())!!.toSet()) }
    val steps = remember(pre) { SetupSteps.visible(ctx, pre) }
    val (adSteps, setupSteps) = steps.partition { it.ads }
    val shakeApps = remember(apps) { ShakeBlock.installed(ctx) }
    val shakeBlocked = snapshots.filter { it.kind == "sensor" }.map { it.targetKey.substringAfter(':') }.toSet()
    val markStep = { s: SetupStep, on: Boolean ->
        stepsDone = if (on) stepsDone + s.id else stepsDone - s.id
        prefs.edit().putStringSet("steps_done", stepsDone).apply()
    }
    val host = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val pm = LocalContext.current.packageManager

    LaunchedEffect(Unit) {
        vm.messages.collect { m ->
            scope.launch {
                host.currentSnackbarData?.dismiss()
                val r = host.showSnackbar(Snack(m.text, if (m.undo != null) "撤回" else null, m.isError))
                if (r == SnackbarResult.ActionPerformed) m.undo?.invoke()
            }
        }
    }
    BackHandler(showLog) { vm.closeLog() }

    Box(Modifier.fillMaxSize().background(Ink.paper)) {
        Column(Modifier.fillMaxSize()) {
            PullToRefreshBox(isRefreshing = loading, onRefresh = vm::refreshAll, modifier = Modifier.weight(1f).statusBarsPadding()) {
                when (tab) {
                    0 -> HomeScreen(
                        status, error, diag, tweaks, apps, progress, snapshots.size,
                        onAuthorize = vm::requestShizukuOrRefresh,
                        onLog = vm::openLog,
                        onGoSettings = { vm.selectTab(1) },
                        onGoApps = { vm.goApps(AppFilter.REC) },
                        onGoPre = vm::goPre,
                        onOpenApp = { sheet = SheetReq.App(it.packageName) }
                    )
                    1 -> SettingsScreen(
                        tweaks, diag, compile, busy, snapshots.size,
                        onLog = vm::openLog,
                        onToggle = vm::setTweak,
                        onOpen = { sheet = SheetReq.Tweak(it.spec.id) },
                        onRamPlus = vm::openDeviceCare,
                        onCompile = vm::startCompile,
                        onApplyAll = { sheet = SheetReq.BatchTweaks },
                        adsActive = pre.count { it.spec.packageName in DebloatCatalog.adPackages && it.isActive && it.spec.tier == DebloatTier.SAFE_CLEAN },
                        adsPresent = pre.count { it.spec.packageName in DebloatCatalog.adPackages && it.isPresent },
                        onAds = { sheet = SheetReq.BatchAds },
                        adSteps = adSteps.size,
                        adStepsLeft = adSteps.count { it.id !in stepsDone },
                        onAdSteps = { sheet = SheetReq.Steps(true) },
                        setupSteps = setupSteps.size,
                        setupStepsLeft = setupSteps.count { it.id !in stepsDone },
                        onSetupSteps = { sheet = SheetReq.Steps(false) },
                        shakeInstalled = shakeApps.size,
                        shakeBlocked = shakeApps.count { it.pkg in shakeBlocked },
                        onShake = { sheet = SheetReq.BatchShake }
                    )
                    2 -> AppsScreen(
                        apps, appFilter, appSearch, snapshots.size,
                        onLog = vm::openLog,
                        onFilter = vm::setAppFilter,
                        onSearch = vm::setAppSearch,
                        onOpen = { sheet = SheetReq.App(it.packageName) },
                        onApplyAll = { sheet = SheetReq.BatchApps }
                    )
                    else -> PreinstallScreen(
                        pre, preFilter, sr, busy, snapshots.size,
                        onLog = vm::openLog,
                        onFilter = vm::setPreFilter,
                        onStop = vm::stopPre,
                        onConfirmStop = { sheet = SheetReq.PreConfirm(it.spec.packageName) },
                        onRestore = vm::restorePre,
                        onLocked = { sheet = SheetReq.PreLocked(it.spec.packageName) },
                        onStopAll = { sheet = SheetReq.BatchPre(it) },
                        onSReminder = vm::setSReminderLock
                    )
                }
            }
            TabBar(tab, vm::selectTab)
        }

        AnimatedVisibility(showLog, enter = slideInHorizontally { it }, exit = slideOutHorizontally { it }) {
            Box(Modifier.fillMaxSize().background(Ink.paper).statusBarsPadding().navigationBarsPadding()) {
                HistoryScreen(
                    entries = snapshots,
                    iconOf = { pkg -> apps.firstOrNull { it.packageName == pkg }?.icon ?: runCatching { pm.getApplicationIcon(pkg) }.getOrNull() },
                    onBack = vm::closeLog,
                    onUndo = vm::undoEntry,
                    onUndoAll = { sheet = SheetReq.UndoAll },
                    onExport = vm::exportBackup
                )
            }
        }

        SnackbarHost(
            host,
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = if (showLog) 16.dp else 76.dp)
        ) { data ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Ink.snack)
                    .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isError = (data.visuals as? Snack)?.isError == true
                Icon(
                    if (isError) XIcons.warning else XIcons.check, null,
                    tint = if (isError) Tone.WARN.graphic else Ink.okOnDark, modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(data.visuals.message, fontSize = 15.sp, color = Ink.snackInk, modifier = Modifier.weight(1f))
                data.visuals.actionLabel?.let { label ->
                    Text(
                        label, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink.okOnDark,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { data.performAction() }.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }

    sheet?.let { req ->
        val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val close = {
            if (req == SheetReq.Notice) prefs.edit().putBoolean("notice_seen", true).apply()
            sheet = null
        }
        ModalBottomSheet(
            onDismissRequest = close,
            sheetState = state,
            containerColor = Ink.surface,
            shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
            dragHandle = { Box(Modifier.padding(top = 10.dp, bottom = 14.dp).size(width = 36.dp, height = 4.dp).clip(CircleShape).background(Ink.line)) }
        ) {
            Column(Modifier.padding(start = 22.dp, end = 22.dp, bottom = 18.dp).navigationBarsPadding()) {
                when (req) {
                    is SheetReq.Tweak -> tweaks.firstOrNull { it.spec.id == req.id }?.let { t ->
                        val key = TweaksCatalog.targetKey(t.spec)
                        TweakSheet(
                            t, snapshots.firstOrNull { it.targetKey == key }, key in busy,
                            onToggle = { on -> vm.setTweak(t, on); close() },
                            onChoice = { v -> vm.setTweakChoice(t, v); close() }
                        )
                    }
                    is SheetReq.App -> apps.firstOrNull { it.packageName == req.pkg }?.let { a ->
                        AppSheet(a, "bg:${a.packageName}" in busy) { m -> vm.setAppMode(a, m); close() }
                    }
                    is SheetReq.PreConfirm -> pre.firstOrNull { it.spec.packageName == req.pkg }?.let { p ->
                        PreConfirmSheet(p, onCancel = close) { vm.stopPre(p); close() }
                    }
                    is SheetReq.PreLocked -> pre.firstOrNull { it.spec.packageName == req.pkg }?.let { p ->
                        PreLockedSheet(p, onClose = close)
                    }
                    SheetReq.Notice -> NoticeSheet(onClose = close)
                    is SheetReq.Steps -> StepsSheet(
                        title = if (req.ads) "逐个关闭应用里的广告" else "电池保护",
                        sub = if (req.ads) "这些开关在各应用自己的设置里，星调改不到。点“打开”跳过去，关好后回来勾上" else "星调改不到这一项，点“打开”按路径设置，设好后回来勾上",
                        steps = if (req.ads) adSteps else setupSteps,
                        done = stepsDone,
                        onOpen = { SetupSteps.open(ctx, it) },
                        onDone = markStep,
                        onClose = close
                    )
                    SheetReq.UndoAll -> UndoAllSheet(snapshots.size, onCancel = close) { vm.undoAll(); close() }
                    SheetReq.BatchApps -> BatchSheet(
                        title = "按建议调整", sub = "取消勾选的应用保持不变；你自己设定过的默认不改", action = "调整",
                        items = remember(apps) {
                            vm.batchApps().map { (a, preset) ->
                                BatchItem(
                                    a.packageName, a.appLabel,
                                    "${a.policyMode.label} → ${(a.recommended ?: BackgroundPolicyMode.DEFAULT).label}" + if (preset) "" else "，你设定过，默认不改",
                                    preset
                                ) { AppIcon(a.icon, a.appLabel, 36.dp) }
                            }
                        },
                        onCancel = close
                    ) { vm.applyAllRecommended(it); close() }
                    SheetReq.BatchTweaks -> BatchSheet(
                        title = "按建议开启", sub = "已勾选的不影响使用习惯；未勾选的会改变操作手感，按需勾选", action = "开启",
                        items = remember(tweaks) {
                            vm.batchTweaks().map { t ->
                                BatchItem(t.spec.id, t.spec.title, if (t.spec.risk == TweakRisk.NONE) t.spec.subtitle else "${t.spec.risk.badge}：${t.spec.subtitle}", t.spec.risk == TweakRisk.NONE) {
                                    Tile(XIcons.tweak(t.spec.id), null, size = 36.dp, iconSize = 18.dp)
                                }
                            }
                        },
                        onCancel = close
                    ) { vm.applyTweaks(it); close() }
                    SheetReq.BatchAds -> BatchSheet(
                        title = "停用推广与广告组件", sub = "勾选的组件停用，取消勾选即恢复运行；都可在修改记录中撤回", action = "停用",
                        items = remember(pre) {
                            vm.batchAds().map { p ->
                                BatchItem(p.spec.packageName, p.spec.title, p.spec.shortDesc, true) {
                                    Tile(XIcons.category(p.spec.category), p.spec.category.tone(), size = 36.dp, iconSize = 18.dp)
                                }
                            }
                        },
                        allowEmpty = pre.any { it.spec.packageName in DebloatCatalog.adPackages && it.isCleaned },
                        onCancel = close
                    ) { vm.setAds(it); close() }
                    // Ticks show what is blocked now; the first time, every app but the video ones.
                    SheetReq.BatchShake -> BatchSheet(
                        title = "屏蔽摇一摇跳转广告", sub = "勾选的应用读不到手机晃动，开屏广告就摇不动；取消勾选即恢复。重启手机后打开一次星调即重新生效", action = "屏蔽",
                        items = remember(shakeApps, shakeBlocked) {
                            shakeApps.map { a ->
                                BatchItem(a.pkg, a.label, if (a.video) "应用内横过手机不再自动全屏，需要时手动点全屏" else "不影响正常使用", if (shakeBlocked.isEmpty()) !a.video else a.pkg in shakeBlocked) {
                                    AppIcon(runCatching { pm.getApplicationIcon(a.pkg) }.getOrNull(), a.label, 36.dp)
                                }
                            }
                        },
                        allowEmpty = shakeBlocked.isNotEmpty(),
                        onCancel = close
                    ) { ids -> vm.setShake(shakeApps, ids); close() }
                    is SheetReq.BatchPre -> BatchSheet(
                        title = "停用${req.cat.title}", sub = "勾选的组件停用，取消勾选即恢复运行；都可在修改记录中撤回", action = "停用",
                        items = remember(pre) {
                            vm.batchPre(req.cat).map { p ->
                                BatchItem(p.spec.packageName, p.spec.title, p.spec.shortDesc, true) {
                                    Tile(XIcons.category(p.spec.category), p.spec.category.tone(), size = 36.dp, iconSize = 18.dp)
                                }
                            }
                        },
                        allowEmpty = pre.any { it.spec.category == req.cat && it.isCleaned && it.spec.tier == DebloatTier.SAFE_CLEAN },
                        onCancel = close
                    ) { vm.setPre(req.cat, it); close() }
                }
            }
        }
    }
}

@Composable
private fun TabBar(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Ink.paper)
            .navigationBarsPadding()
            .height(64.dp)
            .padding(start = 18.dp, end = 18.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TABS.forEachIndexed { i, label ->
            val sel = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 5.dp)
                    .height(38.dp)
                    .clip(CircleShape)
                    .background(if (sel) Ink.surface else Ink.paper)
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label, fontSize = 15.sp, textAlign = TextAlign.Center,
                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                    color = if (sel) Ink.ink else Ink.ink2
                )
            }
        }
    }
}
