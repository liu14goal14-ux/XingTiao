package io.github.oneuicontrol.app.data

import io.github.oneuicontrol.app.shizuku.ShizukuClient

/** What the user gives up. NONE is not labelled in the UI. */
enum class TweakRisk(val badge: String) {
    NONE(""),
    HABIT("影响习惯"),
    TRADEOFF("性能取舍")
}

enum class TweakCategory(val title: String) {
    ADS("广告与推送"),
    DISPLAY("屏幕与手势"),
    NETWORK("网络"),
    SYSTEM("系统")
}

data class SettingTarget(
    val table: String, // global, system, secure
    val key: String,
    val optimizedValue: String,
    val stockDefaultValue: String
)

/** One option of a setting that takes a value rather than on/off; every target is set to [value]. */
data class TweakChoice(val label: String, val value: String)

data class TweakSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: TweakCategory,
    val risk: TweakRisk,
    val whyDesc: String,
    val impactDesc: String,
    val targets: List<SettingTarget>,
    /** Empty for an on/off setting. The switch still writes optimizedValue or stockDefaultValue. */
    val choices: List<TweakChoice> = emptyList()
)

data class TweakUiState(
    val spec: TweakSpec,
    val currentValues: Map<String, String>,
    val isOptimized: Boolean
) {
    fun currentOf(t: SettingTarget): String =
        currentValues["${t.table}/${t.key}"].takeUnless { it.isNullOrBlank() || it == "null" } ?: t.stockDefaultValue

    /** The choice every target holds now; null when they differ or match none. */
    val choice: TweakChoice?
        get() = spec.choices.firstOrNull { c -> spec.targets.all { TweaksCatalog.matchesValue(currentOf(it), c.value) } }
}

sealed interface CompileState {
    data object Idle : CompileState
    data object Running : CompileState
    data class Finished(val ok: Boolean, val detail: String) : CompileState
}

object TweaksCatalog {

    // Keys below were read on a One UI 9 phone: written by the Settings app when toggled by hand,
    // stock values taken from the untouched copy in another user profile.
    val allTweaks: List<TweakSpec> = listOf(
        TweakSpec(
            id = "notif_category",
            title = "按类别管理应用通知",
            subtitle = "只关促销推送，订单和聊天消息照常",
            category = TweakCategory.ADS,
            risk = TweakRisk.NONE,
            whyDesc = "购物、外卖、视频类应用把促销活动和订单、聊天消息分在不同的通知类别里，系统默认只给每个应用一个总开关，要么全收，要么全关。",
            impactDesc = "开启后，应用的通知设置里会列出各个类别，可以只关掉促销、活动类。星调不会替你关掉任何通知。",
            targets = listOf(SettingTarget("secure", "show_notification_category_setting", "1", "0"))
        ),
        TweakSpec(
            id = "app_jump_block",
            title = "拦截应用跳转",
            subtitle = "应用要打开别的应用时先问你，挡住广告跳到购物应用",
            category = TweakCategory.ADS,
            risk = TweakRisk.HABIT,
            whyDesc = "刷视频、看资讯时误触广告，会直接跳进淘宝、京东、拼多多。国行系统自带跳转拦截，但手机开着 USB 调试时它会自动失效，而星调正是靠调试模式运行的。",
            impactDesc = "开启后，一个应用要打开另一个应用时，系统会弹窗问你允许还是拒绝，选“始终允许”的组合以后不再询问。微信、支付宝、QQ、钉钉、企业微信之间的跳转和系统应用不受影响。",
            // ponytail: unset (-100) is skipped while USB debugging is on; 1 forces it on. Read from AppJumpBlockTool on One UI 9.
            targets = listOf(SettingTarget("global", "appJumpBlock", "1", "-100"))
        ),
        TweakSpec(
            id = "lift_to_wake_off",
            title = "关闭拿起时亮屏",
            subtitle = "拿起手机时屏幕不再自动亮起",
            category = TweakCategory.DISPLAY,
            risk = TweakRisk.HABIT,
            whyDesc = "拿起手机屏幕就会亮，放在口袋或包里晃动时也常被误点亮，白白耗电。",
            impactDesc = "亮屏改为按电源键或双击屏幕。",
            targets = listOf(SettingTarget("system", "lift_to_wake", "0", "1"))
        ),
        TweakSpec(
            id = "nearby_scan_off",
            title = "关闭附近设备扫描",
            subtitle = "不再自动弹出耳机、手表的连接窗口",
            category = TweakCategory.NETWORK,
            risk = TweakRisk.NONE,
            whyDesc = "系统在后台持续用蓝牙扫描附近的耳机、手表等设备，发现后弹窗提示连接，持续扫描也耗电。",
            impactDesc = "已配对的设备照常自动连接，新设备在蓝牙设置里手动添加。",
            targets = listOf(SettingTarget("system", "nearby_scanning_enabled", "0", "1"))
        ),
        TweakSpec(
            id = "cross_device_off",
            title = "关闭跨设备功能",
            subtitle = "没有三星平板或电脑时，不必一直等待连接",
            category = TweakCategory.NETWORK,
            risk = TweakRisk.HABIT,
            whyDesc = "跨设备继续使用、多重控制、存储分享默认开启，手机持续通过蓝牙和 Wi-Fi 等待同账号的平板、电脑连接，没有这些设备时白白耗电。",
            impactDesc = "关闭后不能在三星平板、电脑上接着用手机里的应用、共用键鼠或浏览手机文件。快速分享不受影响。",
            targets = listOf(
                SettingTarget("system", "mcf_continuity", "0", "1"),
                SettingTarget("system", "multi_control_enabled", "0", "1"),
                SettingTarget("system", "hwrs_storageshare_setting", "0", "1"),
                SettingTarget("system", "hwrs_service", "0", "1")
            )
        ),
        TweakSpec(
            id = "wifi_switch_better",
            title = "停用自动切换“更佳 Wi-Fi”",
            subtitle = "减少在多台路由器之间反复切换",
            category = TweakCategory.NETWORK,
            risk = TweakRisk.NONE,
            whyDesc = "桌面设置中关闭“切换到更佳 Wi-Fi”后，隐藏设置中的子开关可能仍处于开启状态，后台会持续探测附近网络。",
            impactDesc = "日常使用无感知，双频路由器之间的反复切换明显减少。",
            targets = listOf(SettingTarget("global", "sem_wifi_switch_to_better_wifi_enabled", "0", "1"))
        ),
        TweakSpec(
            id = "wifi_ai_handover",
            title = "关闭 AI 预测切网",
            subtitle = "信号波动时不再自动启用移动数据",
            category = TweakCategory.NETWORK,
            risk = TweakRisk.NONE,
            whyDesc = "系统隐藏设置中另有两项 AI 切网判断，桌面设置关闭后仍然生效。信号轻微波动即启用移动数据，单日切换可达数百次。",
            impactDesc = "Wi-Fi 与移动数据照常切换，待机期间基带功耗下降。",
            targets = listOf(
                SettingTarget("global", "wifi_handover_ai_mode", "0", "1"),
                SettingTarget("global", "wifi_switch_to_mobile_data_ai_mode_2", "0", "1")
            )
        ),
        TweakSpec(
            id = "bg_wifi_ble_scan",
            title = "关闭后台 Wi-Fi 与蓝牙扫描",
            subtitle = "不影响耳机、手表连接与导航",
            category = TweakCategory.NETWORK,
            risk = TweakRisk.NONE,
            whyDesc = "即使关闭 Wi-Fi 和蓝牙，系统仍允许应用在后台借助两者扫描定位。",
            impactDesc = "耳机、手表连接与导航不受影响；室内未开启 Wi-Fi 时，粗略定位稍慢。",
            targets = listOf(
                SettingTarget("global", "wifi_scan_always_enabled", "0", "1"),
                SettingTarget("global", "ble_scan_always_enabled", "0", "1")
            )
        ),
        TweakSpec(
            id = "mobile_data_always_on",
            title = "连接 Wi-Fi 时断开移动数据",
            subtitle = "离开 Wi-Fi 后切回 5G 延迟不足 0.5 秒",
            category = TweakCategory.NETWORK,
            risk = TweakRisk.NONE,
            whyDesc = "默认设置下，连接 Wi-Fi 后移动数据仍保持待命，射频持续耗电。",
            impactDesc = "有 Wi-Fi 的场景更省电，离开 Wi-Fi 后切回 5G 的延迟不足 0.5 秒。",
            targets = listOf(SettingTarget("global", "mobile_data_always_on", "0", "1"))
        ),
        TweakSpec(
            id = "anim_scale_05",
            title = "动画速度",
            subtitle = "调至 0.5 倍或关闭，打开与返回更跟手",
            category = TweakCategory.DISPLAY,
            risk = TweakRisk.NONE,
            whyDesc = "One UI 默认动画时长偏长，打开应用、返回桌面时有拖滞感，动画放完之前点击常常不响应。",
            impactDesc = "0.5 倍：动画时长减半，观感仍连贯，建议选这一档。关闭：界面直接切换，最跟手；部分应用的加载转圈会静止不动。",
            targets = listOf(
                SettingTarget("global", "window_animation_scale", "0.5", "1.0"),
                SettingTarget("global", "transition_animation_scale", "0.5", "1.0"),
                SettingTarget("global", "animator_duration_scale", "0.5", "1.0")
            ),
            choices = listOf(TweakChoice("系统默认", "1.0"), TweakChoice("0.5 倍", "0.5"), TweakChoice("关闭", "0"))
        ),
        TweakSpec(
            id = "aod_tap_only",
            title = "息屏显示改为轻触显示",
            subtitle = "息屏时钟改为轻触后显示 10 秒",
            category = TweakCategory.DISPLAY,
            risk = TweakRisk.HABIT,
            whyDesc = "息屏显示常亮时，屏幕在息屏期间持续耗电。",
            impactDesc = "息屏时不再常亮显示时钟，轻触屏幕后显示 10 秒。",
            targets = listOf(
                SettingTarget("system", "aod_tap_to_show_mode", "1", "0"),
                SettingTarget("system", "aod_display_mode_auto", "0", "1")
            )
        ),
        TweakSpec(
            id = "edge_lighting_off",
            title = "关闭侧屏闪光",
            subtitle = "收到消息时不再点亮屏幕边缘",
            category = TweakCategory.DISPLAY,
            risk = TweakRisk.HABIT,
            whyDesc = "息屏状态下每收到一条消息，屏幕边缘即点亮一次，系统被反复唤醒。",
            impactDesc = "收到消息时不再点亮屏幕边缘，提示音与振动不受影响。",
            targets = listOf(SettingTarget("system", "edge_lighting", "0", "1"))
        ),
        TweakSpec(
            id = "low_heat_mode",
            title = "低发热模式",
            subtitle = "大型游戏帧率可能略有下降",
            category = TweakCategory.SYSTEM,
            risk = TweakRisk.TRADEOFF,
            whyDesc = "日常使用场景下采用低发热调度，抑制处理器不必要的高频运行。",
            impactDesc = "日常发热与耗电降低；运行大型游戏时帧率可能略有下降。",
            targets = listOf(SettingTarget("global", "sem_low_heat_mode", "1", "0"))
        ),
        TweakSpec(
            id = "diag_upload_off",
            title = "不发送诊断数据",
            subtitle = "停止向三星上传错误报告和使用统计",
            category = TweakCategory.SYSTEM,
            risk = TweakRisk.NONE,
            whyDesc = "系统默认把应用崩溃、耗电异常等诊断信息定期上传给三星。",
            impactDesc = "不影响任何功能。和预装页里停用诊断上报组件作用互补。",
            targets = listOf(SettingTarget("system", "samsung_errorlog_agree", "0", "1"))
        ),
        TweakSpec(
            id = "shizuku_no_adb_timeout",
            title = "ADB 授权永不过期",
            subtitle = "避免 Shizuku 在 7 天后断开",
            category = TweakCategory.SYSTEM,
            risk = TweakRisk.HABIT,
            whyDesc = "系统默认 7 天后撤销无线调试授权，Shizuku 随之断开。",
            impactDesc = "Shizuku 连接更稳定，但授权过调试的电脑也会一直有效，在别人或公用电脑上授权过的不要开。",
            targets = listOf(SettingTarget("global", "adb_allowed_connection_time", "0", "604800000"))
        )
    )

    fun targetKey(spec: TweakSpec) = "tweak:${spec.id}"

    suspend fun loadStates(): Result<List<TweakUiState>> = read(allTweaks)

    /** After a change to one setting, re-reads that setting's keys only. */
    suspend fun loadOne(state: TweakUiState): TweakUiState? = read(listOf(state.spec)).getOrNull()?.firstOrNull()

    private suspend fun read(specs: List<TweakSpec>): Result<List<TweakUiState>> {
        val script = buildString {
            for (t in specs) for (target in t.targets) {
                append("echo \"${target.table}/${target.key}=$(settings get ${target.table} ${target.key})\"; ")
            }
        }
        val res = ShizukuClient.runShell(script)
        if (res.isFailure) return Result.failure(res.exceptionOrNull() ?: RuntimeException("读取设置失败"))

        val valuesMap = mutableMapOf<String, String>()
        for (line in res.getOrThrow().lines()) {
            val idx = line.indexOf('=')
            if (idx > 0) valuesMap[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
        }
        return Result.success(specs.map { spec ->
            val state = TweakUiState(spec, spec.targets.associate { t -> "${t.table}/${t.key}" to (valuesMap["${t.table}/${t.key}"] ?: "null") }, false)
            // A choice setting counts as done once it is off the system default, whichever option was picked.
            state.copy(isOptimized = if (spec.choices.isEmpty()) spec.targets.all { t -> matchesValue(state.currentOf(t), t.optimizedValue) }
            else spec.targets.any { t -> !matchesValue(state.currentOf(t), t.stockDefaultValue) })
        })
    }

    suspend fun setOptimized(uiState: TweakUiState, enableOptimized: Boolean, snapshotStore: SnapshotStore): Result<Unit> =
        write(uiState, snapshotStore) { if (enableOptimized) it.optimizedValue else it.stockDefaultValue }

    /** Writes [valueOf] for each key and records the values found before the first change. */
    suspend fun write(uiState: TweakUiState, snapshotStore: SnapshotStore, valueOf: (SettingTarget) -> String): Result<Unit> {
        val spec = uiState.spec
        // Recorded before the first write, so a run that stops halfway can still be undone.
        snapshotStore.recordIfFirstOrUpdate(
            targetKey = targetKey(spec),
            title = spec.title,
            category = "隐藏设置",
            originalSummary = spec.targets.joinToString(", ") { uiState.currentOf(it) },
            appliedSummary = spec.targets.joinToString(", ") { valueOf(it) },
            restoreCommands = spec.targets.map { "settings put ${it.table} ${it.key} ${uiState.currentOf(it)}" },
            origin = if (spec.choices.isEmpty()) (if (uiState.isOptimized) "on" else "off") else valueOrigin(spec) { uiState.currentOf(it) }
        )
        return ShizukuClient.runAllChecked(spec.targets.map { "settings put ${it.table} ${it.key} ${valueOf(it)}" }).map { }
    }

    /** A choice setting's origin is its values, so picking the first-seen values again counts as a return. */
    fun valueOrigin(spec: TweakSpec, valueOf: (SettingTarget) -> String): String =
        spec.targets.joinToString("/", prefix = "v:") { valueOf(it).let { v -> v.toDoubleOrNull()?.toString() ?: v } }

    // Compilation of every package takes minutes, far past a binder call. It runs detached in
    // the shell user's tmp dir and the app polls its log for the trailer line.
    private const val COMPILE_LOG = "/data/local/tmp/xingtiao_compile.log"

    suspend fun startCompile(): Result<String> = ShizukuClient.runChecked(
        "rm -f $COMPILE_LOG; nohup sh -c 'cmd package compile -m speed-profile -a > $COMPILE_LOG 2>&1; echo \"@@DONE=\$?\" >> $COMPILE_LOG' >/dev/null 2>&1 &"
    )

    /** null while still running. */
    suspend fun compileResult(): CompileState.Finished? {
        val out = ShizukuClient.runShell("tail -n 3 $COMPILE_LOG 2>/dev/null").getOrNull().orEmpty()
        val code = Regex("@@DONE=(\\d+)").find(out)?.groupValues?.get(1)?.toIntOrNull() ?: return null
        val failures = ShizukuClient.runShell("grep -c -i 'fail' $COMPILE_LOG 2>/dev/null").getOrNull()?.trim()?.toIntOrNull() ?: 0
        return CompileState.Finished(
            ok = code == 0,
            detail = if (code == 0 && failures == 0) "已完成" else "已结束，$failures 个应用未编译成功"
        )
    }

    /** "0.50" and "0.5" count as the same value. */
    fun matchesValue(actual: String, expected: String): Boolean {
        if (actual == expected) return true
        val a = actual.toDoubleOrNull()
        val e = expected.toDoubleOrNull()
        return a != null && e != null && kotlin.math.abs(a - e) < 0.001
    }
}
