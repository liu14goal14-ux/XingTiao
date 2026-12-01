package io.github.oneuicontrol.app.data

import io.github.oneuicontrol.app.shizuku.ShizukuClient

/** Internal risk tier; decides whether stopping needs a confirmation and what may never be stopped. */
enum class DebloatTier { SAFE_CLEAN, OPTIONAL, REDLINE }

/** What the user sees: the nature of the component. */
enum class PreCategory(val title: String) {
    REDUNDANT("冗余预装"),
    REPORT("数据上报"),
    DEPENDS("功能依赖"),
    CORE("系统核心")
}

enum class PackageLiveState(val label: String) {
    ACTIVE_USER("运行中"),
    ACTIVE_SYSTEM("运行中"),
    DISABLED("已停用"),
    UNINSTALLED_RECOVERABLE("已移除"),
    NOT_PRESENT("本机未安装")
}

data class DebloatSpec(
    val packageName: String,
    val title: String,
    val tier: DebloatTier,
    /** What the component is, one line. */
    val shortDesc: String,
    /** SAFE: effect of stopping. OPTIONAL: what to confirm first. REDLINE: why it is locked. */
    val impactDesc: String,
    val isTelemetry: Boolean = false
) {
    val category: PreCategory
        get() = when {
            tier == DebloatTier.REDLINE -> PreCategory.CORE
            isTelemetry -> PreCategory.REPORT
            tier == DebloatTier.SAFE_CLEAN -> PreCategory.REDUNDANT
            else -> PreCategory.DEPENDS
        }
    val needsConfirm: Boolean get() = tier == DebloatTier.OPTIONAL
}

data class DebloatUiState(
    val spec: DebloatSpec,
    val liveState: PackageLiveState
) {
    val isActive: Boolean
        get() = liveState == PackageLiveState.ACTIVE_USER || liveState == PackageLiveState.ACTIVE_SYSTEM
    val isCleaned: Boolean
        get() = liveState == PackageLiveState.DISABLED || liveState == PackageLiveState.UNINSTALLED_RECOVERABLE
    val isPresent: Boolean get() = liveState != PackageLiveState.NOT_PRESENT
}

data class SReminderPurifyState(
    val isInstalledActive: Boolean,
    val appId: Int?,
    val isSharedUid: Boolean,
    val totalOps: Int,
    val lockedOps: Int
) {
    val canLockUid: Boolean get() = isInstalledActive && !isSharedUid && appId != null && appId >= 10000
    val isLocked: Boolean get() = isInstalledActive && totalOps > 0 && lockedOps >= totalOps - 2
}

object DebloatCatalog {

    /** Shown together under 设置 > 广告与推送; each stays in its own preinstall category too. */
    val adPackages = setOf(
        "com.samsung.android.dynamiclock", "com.samsung.android.musewallpaper", "com.samsung.preloadapp",
        "com.samsung.mfcontents", "com.samsung.android.rubin.app", "com.samsung.android.app.spage",
        "com.samsung.android.adservices.api", "com.google.android.adservices.api", "com.google.mainline.adservices",
        "com.google.android.ondevicepersonalization.services",
        "android.autoinstalls.config.samsung", "com.samsung.android.app.omcagent", "com.samsung.android.mapsagent",
        "com.sec.android.preloadinstaller", "com.samsung.discover", "com.aura.oobe.samsung", "com.aura.oobe.samsung.gl",
        "com.dti.samsung", "com.samsung.attribution"
    )

    private fun safe(pkg: String, title: String, desc: String, effect: String, telemetry: Boolean = false) =
        DebloatSpec(pkg, title, DebloatTier.SAFE_CLEAN, desc, effect, telemetry)

    private fun optional(pkg: String, title: String, desc: String, confirm: String, telemetry: Boolean = false) =
        DebloatSpec(pkg, title, DebloatTier.OPTIONAL, desc, confirm, telemetry)

    private fun core(pkg: String, title: String, desc: String, reason: String) =
        DebloatSpec(pkg, title, DebloatTier.REDLINE, desc, reason)

    val allSpecs: List<DebloatSpec> = listOf(
        safe("com.samsung.android.minormode", "未成年人模式", "青少年防沉迷框架", "停用后无功能影响。"),
        safe("com.samsung.android.app.parentalcare", "家长控制", "配合未成年人模式的家长监管服务", "本人使用的设备无需此功能。"),
        safe("com.samsung.hongbaoassistant", "红包助手", "持续监听通知以提示抢红包", "停用后减少通知监听带来的耗电。"),
        optional("com.samsung.android.game.gos", "游戏优化服务", "三星游戏性能调度服务，会限制游戏帧率", "停用后不再限制帧率，运行大型游戏时机身温度会升高"),
        safe("com.samsung.android.dynamiclock", "锁屏画报", "在锁屏推送壁纸与资讯，后台联网更换图片", "停用后锁屏不再自动更换图片。"),
        safe("com.samsung.android.musewallpaper", "精选壁纸推广", "系统内置的商业动态壁纸推荐", "不影响使用相册照片作为壁纸。"),
        safe("com.samsung.preloadapp", "应用推广预装引擎", "用于静默推送安装合作应用", "停用后不再出现推荐安装。"),
        safe("com.samsung.mfcontents", "官方内容推广", "在锁屏和系统入口推送图文内容", "停用后无功能影响。"),
        safe("com.samsung.petservice", "锁屏宠物小组件", "锁屏互动装饰插件，常驻内存", "不使用桌面宠物时可停用。"),
        safe("com.samsung.android.rubin.app", "用户行为画像", "记录位置与应用使用情况，用于推送画像", "停用后减少后台数据采集与唤醒。", telemetry = true),
        optional("com.samsung.android.smartsuggestions", "三星智能建议", "在日历、提醒、信息等处根据使用习惯给出建议", "不使用系统各处的智能建议"),
        safe("com.samsung.android.app.spage", "负一屏", "桌面左滑的信息流页面，常驻内存并推送资讯", "已关闭桌面左滑页面时可停用。"),
        safe("com.samsung.android.aremoji", "AR 表情", "AR 卡通形象自拍功能", "不使用 AR 表情时可停用。"),
        safe("com.samsung.android.aremojieditor", "AR 表情编辑器", "AR 表情的形象编辑组件", "不使用 AR 表情时可停用。"),
        safe("com.samsung.android.stickercenter", "表情贴纸中心", "相机与输入法的贴纸商店", "不使用贴纸时可停用。"),
        safe("com.samsung.android.kidsinstaller", "儿童模式安装器", "儿童模式的入口与下载组件", "不使用儿童模式时可停用。"),
        safe("com.sec.android.diagmonagent", "三星诊断日志上报", "收集系统与应用日志并上传", "停用后不影响本机功能。", telemetry = true),
        safe("com.samsung.android.dqagent", "三星设备质量上报", "统计硬件异常并上传", "停用后减少后台联网唤醒。", telemetry = true),
        core("com.samsung.android.da.daagent", "应用分身", "双开微信、QQ 等应用的分身服务", "停用后已创建的应用分身无法使用。"),
        safe("com.samsung.android.knox.analytics.uploader", "Knox 统计上报", "上传 Knox 使用统计，不属于 Knox 核心", "不影响安全文件夹与支付安全。", telemetry = true),
        safe("com.google.android.adservices.api", "谷歌广告服务", "Google 框架内的广告归因接口", "不影响 Play 商店与谷歌账号。", telemetry = true),
        safe("com.google.mainline.adservices", "谷歌广告主线组件", "谷歌广告归因的配套组件", "不影响 Play 商店与谷歌账号。", telemetry = true),
        safe("com.google.mainline.telemetry", "谷歌遥测组件", "向 Google 上传匿名崩溃与统计数据", "停用后无功能影响。", telemetry = true),
        safe("com.google.android.ondevicepersonalization.services", "谷歌端侧广告个性化", "在本地计算个性化广告推荐", "停用后无功能影响。", telemetry = true),
        safe("com.samsung.chn.apps.devicemanagement", "电信与移动设备上报", "中国电信与中国移动的终端注册及信息上报", "实测停用后双卡 5G、通话与短信正常。", telemetry = true),
        safe("com.mobiletools.systemhelper", "联通设备上报", "联通终端后台上报工具，读取位置与设备信息", "主空间停用后不影响信号与通话；安全文件夹内的副本另行限制。", telemetry = true),
        safe("com.samsung.android.tencentwifisecurity", "腾讯 Wi-Fi 安全检测", "连接 Wi-Fi 时调用腾讯接口扫描热点并上报", "停用后连接 Wi-Fi 与网页认证不受影响。", telemetry = true),
        safe("com.samsung.android.dsms", "三星安全监控上报", "收集设备安全状态与系统事件并上传", "不影响解锁与生物识别。", telemetry = true),
        safe("com.samsung.android.svcagent", "三星服务代理上报", "定期向三星同步设备服务状态与诊断信息", "停用后减少后台联网唤醒。", telemetry = true),
        safe("com.samsung.android.wifinetworkdiagnostics", "三星 Wi-Fi 诊断上报", "记录无线网络波动并上传质量统计", "不影响上网与 Wi-Fi 切换。", telemetry = true),
        safe("com.samsung.android.vdc", "三星设备数据采集", "汇总设备运行事件供统计上传", "停用后无功能影响。", telemetry = true),
        safe("com.sec.bcservice", "三星基站信息服务", "采集基站切换与系统广播信息", "不影响信号、通话与短信。", telemetry = true),
        safe("com.samsung.android.mocca", "三星情境感知", "持续收集位置、蓝牙与应用使用情境", "不使用自动场景推荐时可停用。", telemetry = true),
        safe("com.samsung.android.adservices.api", "三星广告归因接口", "统计系统推广内容的曝光与点击", "停用后无功能影响。", telemetry = true),
        safe("com.samsung.android.bixby.agent", "Bixby 语音", "语音助手本体，不含底部长按即圈即搜", "不使用 Bixby 语音时可停用。"),
        safe("com.samsung.android.bixby.wakeup", "Bixby 语音唤醒", "持续监听麦克风等待唤醒词", "停用后降低待机耗电。"),
        safe("com.samsung.android.bixbyhelper", "Bixby 辅助组件", "Bixby 语音的辅助卡片组件", "不使用 Bixby 语音时可停用。"),
        safe("com.samsung.android.bixby.ondevice.zhcn", "Bixby 中文离线模型", "离线语音模型，占用较多存储", "不使用 Bixby 时可停用。"),
        safe("com.samsung.android.bixby.ondevice.enus", "Bixby 英文离线模型", "离线语音模型，占用较多存储", "不使用 Bixby 时可停用。"),
        safe("com.samsung.android.bixby.ondevice.jajp", "Bixby 日语离线模型", "离线语音模型，占用较多存储", "不使用 Bixby 时可停用。"),
        safe("com.samsung.SMT.lang_ja_jp_f00", "日语离线朗读（女声）", "文字转语音的外语语音包", "不需要日语朗读时可停用。"),
        safe("com.samsung.SMT.lang_ja_jp_m00", "日语离线朗读（男声）", "文字转语音的外语语音包", "不需要日语朗读时可停用。"),
        safe("com.samsung.SMT.lang_ru_ru_f00", "俄语离线朗读（女声）", "文字转语音的外语语音包", "不需要俄语朗读时可停用。"),
        safe("com.samsung.SMT.lang_ru_ru_m00", "俄语离线朗读（男声）", "文字转语音的外语语音包", "不需要俄语朗读时可停用。"),
        safe("com.samsung.SMT.lang_zh_hk_f00", "粤语离线朗读", "文字转语音的粤语语音包", "不影响普通话朗读。"),
        safe("com.samsung.SMT.lang_zh_tw_f00", "台湾国语离线朗读", "文字转语音的台湾国语语音包", "不影响普通话朗读。"),
        safe("com.samsung.android.nmt.apps.t2t.languagepack.enru", "离线翻译语言包（英俄）", "本地离线翻译数据", "中英语言包不受影响。"),
        safe("com.samsung.android.nmt.apps.t2t.languagepack.enja", "离线翻译语言包（英日）", "本地离线翻译数据", "中英语言包不受影响。"),

        optional("com.samsung.android.voc", "盖乐世社区", "官方论坛、售后与硬件检测入口", "不使用社区与售后入口"),
        optional("com.sec.android.app.sbrowser", "三星浏览器", "系统自带浏览器", "已有其他常用浏览器"),
        optional("com.samsung.android.scloud", "三星云", "三星笔记与系统设置的云同步依赖此组件", "不依赖三星云同步笔记和设置"),
        optional("com.samsung.android.game.gamehome", "游戏中心", "游戏图标收纳在其中", "游戏图标已移回桌面"),
        optional("com.samsung.android.forest", "数字健康", "统计应用使用时长与就寝提醒", "不需要屏幕使用时间统计"),
        optional("com.samsung.android.app.sreminder", "三星生活助手", "微信、QQ 通话录音依赖此组件，同时会调用定位与剪贴板", "本机未使用微信、QQ 通话录音；如需保留录音，改用数据上报中的“生活助手仅保留通话录音”"),
        optional("com.sec.android.easyMover", "三星换机助手", "换机迁移与电脑整机备份工具", "近期不换机，也不使用电脑整机备份"),
        optional("com.samsung.android.samsungpass", "三星 Pass", "系统指纹自动填充账号密码", "不使用三星 Pass 填充密码"),
        optional("com.samsung.android.carlink", "三星车联", "车机无线投屏依赖此组件", "本机不使用车机投屏"),
        optional("com.baidu.carlife.samsung", "百度 CarLife+", "部分车型的中控屏互联依赖此组件", "本机不使用 CarLife 车机互联"),
        optional("com.samsung.android.globalroaming", "三星畅联", "三星官方的境外流量购买服务", "不通过畅联购买境外流量"),
        optional("com.hiya.star", "来电识别（Hiya）", "海外与陌生来电标注服务", "不需要海外来电标注"),
        optional("com.samsung.android.mdecservice", "跨设备通话与短信", "在电脑或平板上接听电话、收发短信", "不在其他设备上接听电话或收发短信"),
        optional("com.samsung.android.service.peoplestripe", "侧边栏联系人面板", "侧边栏中的快捷联系人", "不使用侧边栏联系人面板"),
        optional("com.samsung.android.app.taskedge", "侧边栏任务面板", "侧边栏中的快捷任务", "不使用侧边栏任务面板"),
        optional("com.samsung.android.photoremasterservice", "相册画质重制", "后台为照片推荐画质增强", "不需要相册自动推荐画质增强"),
        optional("com.sec.android.app.vepreload", "相册视频编辑素材", "相册视频剪辑的扩展素材", "不在系统相册中剪辑视频"),
        optional("com.android.dreams.basic", "基础屏保", "充电时的屏保动画", "不使用充电屏保"),
        optional("com.android.dreams.phototable", "照片屏保", "充电时轮播相册照片", "不使用充电屏保"),
        optional("com.google.android.printservice.recommendation", "打印服务推荐", "搜索附近的无线打印机", "手机不连接无线打印机"),
        optional("com.samsung.android.accessibility.talkback", "语音旁白（TalkBack）", "视障辅助的屏幕朗读", "不需要屏幕朗读辅助"),
        optional("com.google.audio.hearing.visualization.accessibility.scribe", "实时转写", "无障碍实时字幕转写", "不使用实时字幕转写"),
        optional("com.samsung.android.vdcservice", "三星数据采集服务", "系统层常驻的设备运行数据采集服务", "此项位于系统层，停用影响尚未在本机充分验证", telemetry = true),
        optional("com.android.devicediagnostics", "系统硬件诊断", "存储与屏幕健康诊断及硬件测试", "近期不进行硬件自检或售后检测", telemetry = true),
        core("com.samsung.android.knox.er", "Knox 企业组件", "Knox 安全框架的组成部分", "Knox 是安全文件夹的底层，停用可能影响安全文件夹。"),

        core("com.samsung.android.bixbytouch", "即圈即搜入口", "底部长按唤起即圈即搜", "名称含 Bixby，实为国行底部长按唤起即圈即搜的入口。停用后该功能失效。"),
        core("com.samsung.android.widget.pictureframe", "桌面相册小组件", "主屏幕上的相册与视频小组件", "停用后桌面相册小组件消失。"),
        core("com.sec.android.iaft", "智能管理器底座", "设备维护与电池设置的启动依赖", "停用后，设备维护与电池设置打开即闪退。"),
        core("com.samsung.android.sm.devicesecurity.tcm", "智能管理器安全引擎", "设备维护的启动依赖", "停用后设备维护闪退。"),
        core("com.google.android.wearable.app.cn", "国行 Wear OS 同步", "国行 Galaxy Watch 的数据同步依赖", "停用后手表可能无法同步。"),
        core("com.sec.android.mimage.photoretouching", "相册编辑", "相册内的裁剪、打码与旋转", "停用后相册无法直接编辑图片。"),
        core("com.tencent.soter.soterserver", "微信指纹支付", "微信指纹付款的底层服务", "停用后，微信指纹支付失效。"),
        core("org.ifaa.aidl.manager", "支付宝指纹支付", "支付宝与银行应用的指纹认证", "停用后指纹支付失效。"),
        core("com.unionpay.tsmservice", "银联 NFC 安全服务", "三星钱包交通卡、门禁卡与闪付", "停用后 NFC 刷卡失效。"),
        core("com.sec.clocationservice", "网络定位", "室内与地铁中依靠 Wi-Fi、基站定位", "停用后，室内发送位置与打车定位均会失效。"),
        core("com.samsung.android.deviceidservice", "设备匿名标识（OAID）", "部分国内应用启动校验所需的标识", "停用后部分应用可能无法启动。"),
        core("com.sec.spp.push", "三星推送服务", "三星账号验证与跨设备通知通道", "停用后账号验证与手表通知受影响。"),
        // ---- added 2026-12-01 from the UAD-NG Samsung list and China ROM packages ----
        safe("com.samsung.android.app.tips", "使用技巧", "推送新功能介绍和使用提示通知", "停用后不再弹出技巧提示。"),
        safe("android.autoinstalls.config.samsung", "开机自动安装配置", "首次开机或恢复出厂后自动安装推广应用", "停用后无功能影响。"),
        safe("com.samsung.android.app.omcagent", "推荐应用安装代理", "按地区推送并安装推荐应用", "停用后不再推荐安装应用。"),
        safe("com.samsung.android.mapsagent", "推荐应用服务", "在后台下载安装推荐应用", "停用后无功能影响。"),
        safe("com.sec.android.preloadinstaller", "预装应用安装器", "开机后安装第三方预装应用", "已装好的应用不受影响。"),
        safe("com.samsung.discover", "应用发现页", "桌面上推荐下载应用的页面", "停用后无功能影响。"),
        safe("com.aura.oobe.samsung", "开机推荐安装", "首次开机时推荐安装合作应用", "停用后无功能影响。"),
        safe("com.aura.oobe.samsung.gl", "开机推荐安装（国际版）", "首次开机时推荐安装合作应用", "停用后无功能影响。"),
        safe("com.dti.samsung", "预装推广服务", "广告公司提供的静默安装推广应用服务", "停用后无功能影响。"),
        safe("com.samsung.attribution", "三星推广归因", "统计推广活动带来的安装和点击", "停用后无功能影响。", telemetry = true),
        safe("com.sec.imslogger", "通话底层日志", "记录 VoLTE 通话的底层日志，供售后排查", "停用后不影响通话和 VoLTE。", telemetry = true),
        safe("com.sec.modem.settings", "基带静默日志", "开机自启，在后台记录基带运行日志", "停用后不影响信号与通话。", telemetry = true),
        safe("com.samsung.slsi.telephony.silentlogging", "基带静默日志（Exynos）", "Exynos 机型在后台记录网络底层日志", "停用后不影响信号与通话。", telemetry = true),
        safe("com.samsung.slsi.audiologging", "音频调试日志（Exynos）", "Exynos 机型的音频底层日志", "停用后不影响通话与外放。", telemetry = true),
        safe("com.samsung.android.networkdiagnostic", "网络诊断记录", "开机自启，记录网络状态供三星分析", "停用后不影响上网。", telemetry = true),
        safe("com.samsung.carrier.logcollector", "运营商日志收集", "收集系统日志供运营商排查", "停用后无功能影响。", telemetry = true),
        safe("com.samsung.logwriter", "系统日志写入", "开机自启，把系统事件写进日志库", "停用后无功能影响。", telemetry = true),
        safe("com.sec.android.CcInfo", "三星统计组件", "收集设备使用统计", "停用后无功能影响。", telemetry = true),
        safe("com.samsung.locationhistory", "位置记录", "在后台记录位置历史", "不影响地图、打车等应用定位。", telemetry = true),
        safe("com.samsung.fresco.logging", "图片加载日志", "三星应用的图片加载日志上报", "停用后无功能影响。", telemetry = true),
        safe("com.samsung.qosindicator", "网络质量统计", "统计网络服务质量供诊断", "不影响上网。", telemetry = true),
        safe("com.sec.android.app.volumemonitorprovider", "耳机音量统计", "统计耳机播放音量，供数字健康显示", "停用后数字健康不再显示耳机音量，播放不受影响。"),
        safe("com.samsung.android.bixby.service", "Bixby 服务", "Bixby 语音的后台服务", "不使用 Bixby 语音时可停用。"),
        safe("com.samsung.android.bixby.es.globalaction", "Bixby 全局操作", "Bixby 语音操控系统的组件", "不使用 Bixby 语音时可停用。"),
        safe("com.samsung.android.bixby.plmsync", "Bixby 数据同步", "同步 Bixby 个性化数据", "不使用 Bixby 语音时可停用。"),
        safe("com.samsung.android.app.settings.bixby", "Bixby 设置", "Bixby 的设置页面", "不使用 Bixby 语音时可停用。"),
        safe("com.samsung.android.bixby.agent.dummy", "Bixby 占位组件", "Bixby 语音的占位安装包", "不使用 Bixby 语音时可停用。"),
        safe("com.samsung.android.app.camera.sticker.facear.preload", "相机人脸贴纸", "相机里的人脸贴纸素材", "不使用相机贴纸时可停用。"),
        safe("com.samsung.android.app.camera.sticker.facear3d.preload", "相机 3D 贴纸", "相机里的 3D 贴纸素材", "不使用相机贴纸时可停用。"),
        safe("com.samsung.android.app.camera.sticker.facearavatar.preload", "相机形象贴纸", "相机里的卡通形象贴纸素材", "不使用相机贴纸时可停用。"),
        safe("com.samsung.android.app.camera.sticker.facearframe.preload", "相机相框贴纸", "相机里的相框贴纸素材", "不使用相机贴纸时可停用。"),
        safe("com.samsung.android.app.camera.sticker.stamp.preload", "相机印章贴纸", "相机里的印章贴纸素材", "不使用相机贴纸时可停用。"),
        safe("com.sec.android.app.camera.sticker", "相机贴纸", "相机里的动态贴纸和面具", "不使用相机贴纸时可停用。"),
        safe("com.samsung.android.livestickers", "贴纸相机", "AR 空间里的贴纸拍照", "不使用贴纸拍照时可停用。"),
        safe("com.samsung.android.arzone", "AR 空间", "AR 表情、涂鸦等功能的入口", "不使用 AR 功能时可停用。"),
        safe("com.samsung.android.ardrawing", "AR 涂鸦", "在相机画面上画画", "不使用 AR 涂鸦时可停用。"),
        safe("com.samsung.android.emojiupdater", "AR 表情更新", "AR 表情的更新组件", "不使用 AR 表情时可停用。"),
        safe("com.sec.android.mimage.avatarstickers", "AR 表情贴纸", "用 AR 表情生成聊天贴纸", "不使用 AR 表情时可停用。"),
        safe("com.samsung.android.visionarapps", "AR 试妆与家居", "用相机试妆、摆家具的 AR 应用", "不使用 AR 试妆时可停用。"),
        safe("com.samsung.android.service.livedrawing", "动态消息", "手写动画消息", "不使用动态消息时可停用。"),

        optional("com.wsomacp", "运营商配置短信", "接收运营商推送的上网与彩信配置", "国内三大运营商已内置配置，一般用不到"),
        optional("com.samsung.android.easysetup", "附近设备弹窗", "后台扫描附近的三星耳机、手表等设备并弹窗提示连接", "不需要耳机、手表靠近时自动弹窗配对"),
        optional("com.samsung.android.beaconmanager", "附近设备信标", "配合附近设备弹窗，持续接收蓝牙信标", "不需要耳机、手表靠近时自动弹窗配对"),
        optional("com.samsung.android.inputshare", "多屏联动", "与三星平板、电脑共用键盘鼠标", "不和三星平板、电脑共用键盘鼠标"),
        optional("com.samsung.android.mcfds", "跨设备接续", "在三星平板、电脑上接着使用手机里的应用", "不在其他三星设备上接续使用应用"),
        optional("com.samsung.android.app.sharelive", "快速分享", "三星设备之间传照片和文件", "不使用快速分享传文件"),
        optional("com.samsung.android.aware.service", "快速分享传输服务", "快速分享近距离传输依赖此组件", "不使用快速分享传文件"),
        optional("com.samsung.android.mdx.kit", "跨设备连接框架", "快速分享、多屏联动等跨设备功能的底层", "不使用快速分享和跨设备功能"),
        optional("com.samsung.android.chnfileshare.kit", "互传", "与小米、OPPO、vivo 等手机互传文件", "不与其他品牌手机互传文件"),
        optional("com.samsung.android.service.stplatform", "SmartThings 框架", "SmartThings 智能家居的后台框架", "不使用 SmartThings 控制智能家居"),
        optional("com.samsung.android.oneconnect", "SmartThings", "三星智能家居控制应用", "不使用 SmartThings 控制智能家居"),
        optional("com.samsung.android.ststub", "SmartThings 入口", "SmartThings 的安装入口", "不使用 SmartThings 控制智能家居"),
        optional("com.samsung.android.hwresourceshare.storage", "跨设备存储共享", "在其他三星设备上浏览本机文件", "不在其他三星设备上访问本机文件"),
        optional("com.samsung.android.mydevice", "通知栏设备面板", "下拉通知栏里显示附近的三星设备", "不需要通知栏里的设备面板"),
        optional("com.samsung.android.smartmirroring", "Smart View 投屏", "把手机画面投到电视", "不把手机投屏到电视"),
        optional("com.samsung.android.allshare.service.mediashare", "媒体共享", "向电视等设备推送照片和视频", "不往电视推送照片和视频"),
        optional("com.samsung.android.galaxycontinuity", "Samsung Flow", "手机与三星平板、电脑互传通知和文件", "不使用 Samsung Flow"),
        optional("com.samsung.android.mdx", "连接至 Windows", "与 Windows 电脑同步通知、短信和照片", "不与 Windows 电脑连接"),
        optional("com.samsung.android.app.clipboardedge", "侧边栏剪贴板面板", "侧边栏中的剪贴板", "不使用侧边栏剪贴板面板"),
        optional("com.sec.android.app.quicktool", "侧边栏工具面板", "侧边栏中的尺子、指南针等工具", "不使用侧边栏工具面板"),
        optional("com.samsung.android.app.appsedge", "侧边栏应用面板", "侧边栏中的常用应用", "不使用侧边栏应用面板"),
        optional("com.samsung.faceservice", "相册人物识别", "在后台分析相册照片识别人脸", "不需要相册按人物分类照片"),
        optional("com.samsung.android.service.tagservice", "相册内容标签", "在后台分析照片内容，支持按内容搜索", "不在相册里按内容搜索照片"),
        optional("com.samsung.storyservice", "相册故事", "在后台分析照片自动生成故事相册", "不需要相册自动生成故事"),
        optional("com.samsung.android.app.moments", "精彩瞬间", "相册自动挑选照片生成精彩瞬间", "不需要相册自动生成精彩瞬间"),
        optional("com.samsung.app.highlightplayer", "故事视频编辑", "相册故事的视频播放与编辑", "不使用相册故事视频"),
        optional("com.samsung.android.visionintelligence", "Bixby 识物", "相机中识别物品、文字与取景翻译", "不使用相机里的识物和取景翻译"),
        optional("com.samsung.android.app.interpreter", "同声传译", "Galaxy AI 面对面实时翻译", "不使用 AI 同声传译"),
        optional("com.samsung.android.smartcopywriting", "智能文案帮写", "Galaxy AI 帮写社交文案", "不使用 AI 文案帮写"),
        optional("com.samsung.android.aicore.chn.model.llm", "AI 语言大模型", "Galaxy AI 文字助手、摘要等功能的本地模型，占用较多存储", "不使用 Galaxy AI 的文字助手、摘要和翻译"),
        optional("com.samsung.android.smartmeeting", "智能会议", "会议录音与转写", "不使用智能会议"),
        optional("com.samsung.android.subtitles", "字幕助手", "为正在播放的语音生成实时字幕", "不使用实时字幕"),
        optional("com.samsung.android.onetouch", "智能收藏", "一键收藏屏幕上的内容", "不使用智能收藏"),
        optional("com.newcall", "新通话", "运营商 5G 新通话：通话中共享屏幕、实时翻译等", "不使用通话中的共享屏幕、实时翻译等功能"),
        optional("com.samsung.android.vtcamerasettings", "视频通话效果", "视频通话时虚化或替换背景", "不使用视频通话背景效果"),
        optional("com.samsung.android.wallpaper.live", "AI 动态壁纸", "动态壁纸与 AI 生成壁纸", "当前壁纸不是动态壁纸或 AI 壁纸"),
        optional("com.samsung.android.app.watchmanagerstub", "手表管理入口", "Galaxy Wearable 的安装入口", "不使用三星手表"),
        optional("com.samsung.android.samsungpassautofill", "三星 Pass 自动填充", "用指纹自动填充账号密码", "不使用三星 Pass 填充密码"),
        optional("com.samsung.android.smartswitchassistant", "换机助手辅助", "换机助手的后台组件", "近期不换机"),
        optional("com.samsung.android.app.galaxyfinder", "桌面搜索", "桌面和应用列表里的搜索", "不在桌面和应用列表里搜索"),
        optional("com.samsung.android.app.reminder", "三星提醒", "提醒事项应用", "不使用三星提醒"),
        optional("com.samsung.android.intelligenceservice2", "三星智能服务", "收集使用习惯，供系统各处给出建议", "不使用系统各处的智能建议", telemetry = true),

        core("com.osp.app.signin", "三星账户", "登录三星账户，三星云、查找手机、主题等都依赖它", "停用后所有三星账户服务失效。"),
        core("com.samsung.android.fmm", "查找我的手机", "丢失后远程定位、锁定与擦除", "停用后丢机无法远程找回。"),
        core("com.samsung.android.activation", "国行激活", "开机激活与防盗校验", "停用可能导致开机激活异常。"),
        core("com.sec.android.app.firewall", "骚扰拦截", "拦截骚扰电话与垃圾短信", "停用后骚扰拦截失效。"),
        core("com.samsung.android.smartcallprovider", "来电识别", "陌生来电的号码标记", "停用后来电不再显示标记。"),
        core("com.samsung.android.sskds", "微信指纹支付配套", "配合微信指纹支付的安全服务", "停用后微信指纹支付失效。"),
        core("com.samsung.android.spayfw", "三星钱包支付框架", "三星钱包刷卡与交通卡依赖", "停用后三星钱包支付失效。"),
        core("com.skms.android.agent", "安全芯片服务", "NFC 支付与数字钥匙的安全芯片管理", "停用后 NFC 支付与数字钥匙失效。"),
        core("com.samsung.android.carkey", "数字车钥匙", "用手机开关车门", "停用后数字车钥匙失效。"),
        core("com.samsung.android.dkey", "钱包数字钥匙", "三星钱包中的车钥匙", "停用后钱包里的车钥匙失效。"),
        core("com.samsung.android.rampart", "自动拦截", "拦截未知来源安装与 USB 恶意指令", "停用后这一层防护失效。")
    )

    fun targetKey(pkg: String) = "debloat:$pkg"

    suspend fun loadStates(): Result<List<DebloatUiState>> {
        // --user 0 keeps pm away from the Secure Folder user, which shell may not read.
        val cmd = "echo '@@E@@'; pm list packages -e --user 0; echo '@@D@@'; pm list packages -d --user 0; " +
            "echo '@@U@@'; pm list packages -u --user 0; echo '@@3@@'; pm list packages -3 --user 0"
        val res = ShizukuClient.runShell(cmd)
        if (res.isFailure) return Result.failure(res.exceptionOrNull() ?: RuntimeException("读取预装组件失败"))

        val sections = mutableMapOf<String, MutableSet<String>>()
        var cur = "ROOT"
        for (line in res.getOrThrow().lines()) {
            if (line.startsWith("@@") && line.endsWith("@@")) {
                cur = line.removeSurrounding("@@")
                sections.putIfAbsent(cur, mutableSetOf())
            } else if (line.startsWith("package:")) {
                sections.getOrPut(cur) { mutableSetOf() }.add(line.removePrefix("package:").trim())
            }
        }
        val enabled = sections["E"].orEmpty()
        val disabled = sections["D"].orEmpty()
        val all = sections["U"].orEmpty()
        val thirdParty = sections["3"].orEmpty()
        return Result.success(allSpecs.map { spec ->
            val pkg = spec.packageName
            DebloatUiState(
                spec = spec,
                liveState = when {
                    pkg in disabled -> PackageLiveState.DISABLED
                    pkg in enabled && pkg in thirdParty -> PackageLiveState.ACTIVE_USER
                    pkg in enabled -> PackageLiveState.ACTIVE_SYSTEM
                    pkg in all -> PackageLiveState.UNINSTALLED_RECOVERABLE
                    else -> PackageLiveState.NOT_PRESENT
                }
            )
        })
    }

    /** After a change to one component, re-reads that package only. */
    suspend fun loadOne(item: DebloatUiState): DebloatUiState? {
        val pkg = item.spec.packageName
        val out = ShizukuClient.runShell(
            "echo '@@E@@'; pm list packages -e --user 0 $pkg; echo '@@D@@'; pm list packages -d --user 0 $pkg; " +
                "echo '@@U@@'; pm list packages -u --user 0 $pkg; echo '@@3@@'; pm list packages -3 --user 0 $pkg"
        ).getOrNull() ?: return null
        // pm filters by substring, so compare whole names.
        val s = splitSections(out).mapValues { (_, lines) -> lines.map { it.trim().removePrefix("package:") }.toSet() }
        val state = when {
            pkg in s["D"].orEmpty() -> PackageLiveState.DISABLED
            pkg in s["E"].orEmpty() && pkg in s["3"].orEmpty() -> PackageLiveState.ACTIVE_USER
            pkg in s["E"].orEmpty() -> PackageLiveState.ACTIVE_SYSTEM
            pkg in s["U"].orEmpty() -> PackageLiveState.UNINSTALLED_RECOVERABLE
            else -> PackageLiveState.NOT_PRESENT
        }
        return item.copy(liveState = state)
    }

    /**
     * Stops a component by disabling it for user 0. Never uninstalls: on this phone several
     * components live on the data partition, where an uninstall deletes the APK for good.
     */
    suspend fun cleanItem(item: DebloatUiState, snapshotStore: SnapshotStore): Result<String> {
        if (item.spec.tier == DebloatTier.REDLINE) {
            return Result.failure(IllegalStateException("「${item.spec.title}」属于系统核心组件，已锁定"))
        }
        if (!item.isActive) return Result.success("「${item.spec.title}」已处于停用状态")
        val pkg = item.spec.packageName
        val res = ShizukuClient.runChecked("am force-stop --user 0 $pkg >/dev/null 2>&1; pm disable-user --user 0 $pkg")
        if (res.isFailure) {
            return Result.failure(RuntimeException("系统拒绝停用「${item.spec.title}」，建议保留"))
        }
        snapshotStore.recordIfFirstOrUpdate(
            targetKey = targetKey(pkg),
            title = item.spec.title,
            category = "预装组件",
            originalSummary = "运行中",
            appliedSummary = "已停用",
            restoreCommands = listOf("pm enable --user 0 $pkg"),
            origin = "running"
        )
        return Result.success("已停用：${item.spec.title}")
    }

    /** Back to running: replays the snapshot when there is one, so the record line goes too. */
    suspend fun restoreItem(item: DebloatUiState, snapshotStore: SnapshotStore): Result<String> {
        val pkg = item.spec.packageName
        snapshotStore.find(targetKey(pkg))?.let { snap ->
            return snapshotStore.restoreOne(snap).map { "已恢复：${item.spec.title}" }
        }
        // Stopped before Xingtiao (often removed for user 0 by another tool): record it, so this
        // restore can itself be undone.
        val wasRemoved = item.liveState == PackageLiveState.UNINSTALLED_RECOVERABLE
        if (wasRemoved) {
            val r = ShizukuClient.runChecked("cmd package install-existing --user 0 $pkg")
            if (r.isFailure) return Result.failure(RuntimeException("「${item.spec.title}」的安装包已不在系统中，无法恢复"))
        }
        val res = ShizukuClient.runChecked("pm enable --user 0 $pkg")
        if (res.isFailure) return Result.failure(RuntimeException("恢复「${item.spec.title}」失败"))
        snapshotStore.recordIfFirstOrUpdate(
            targetKey = targetKey(pkg),
            title = item.spec.title,
            category = "预装组件",
            originalSummary = item.liveState.label,
            appliedSummary = "运行中",
            restoreCommands = listOf("am force-stop --user 0 $pkg >/dev/null 2>&1; pm disable-user --user 0 $pkg"),
            origin = "stopped"
        )
        return Result.success("已恢复：${item.spec.title}")
    }

    // ---------- Samsung Reminder: keep call recording, take back the rest ----------

    const val SREMINDER_KEY = "purify:sreminder"
    private const val SREMINDER_PKG = "com.samsung.android.app.sreminder"

    val sReminderUidOps = listOf(
        "COARSE_LOCATION", "FINE_LOCATION", "READ_CONTACTS", "READ_CALENDAR", "WRITE_CALENDAR",
        "READ_SMS", "RECEIVE_SMS", "SEND_SMS", "CAMERA", "BLUETOOTH_SCAN", "READ_CELL_INFO"
    )
    val sReminderPkgOps = listOf("READ_CLIPBOARD", "GET_USAGE_STATS", "REQUEST_INSTALL_PACKAGES", "SCHEDULE_EXACT_ALARM")

    private fun sReminderCommands(appId: Int?, lock: Boolean): List<String> {
        val m = if (lock) "ignore" else "default"
        val cmds = mutableListOf<String>()
        if (appId != null && appId >= 10000) sReminderUidOps.forEach { cmds += "cmd appops set --uid $appId $it $m" }
        sReminderPkgOps.forEach { cmds += "cmd appops set --user 0 $SREMINDER_PKG $it $m" }
        return cmds
    }

    suspend fun loadSReminderPurifyState(): Result<SReminderPurifyState> {
        val cmd = "echo '@@E@@'; pm list packages -e --user 0 $SREMINDER_PKG; " +
            "echo '@@PKG@@'; dumpsys package $SREMINDER_PKG | grep -E 'appId=|userId=|sharedUser' | head -n 8; " +
            "echo '@@OPS@@'; cmd appops get --user 0 $SREMINDER_PKG"
        val res = ShizukuClient.runShell(cmd)
        if (res.isFailure) return Result.failure(res.exceptionOrNull() ?: RuntimeException("读取生活助手权限失败"))
        val sections = splitSections(res.getOrThrow())

        val isInstalledActive = sections["E"].orEmpty().any { it.trim() == "package:$SREMINDER_PKG" }
        val pkgText = sections["PKG"].orEmpty().joinToString("\n")
        val isSharedUid = pkgText.contains("sharedUser", ignoreCase = true)
        val appId = Regex("(?:appId|userId)=(\\d+)").find(pkgText)?.groupValues?.getOrNull(1)?.toIntOrNull()

        val uidLocked = mutableSetOf<String>()
        val pkgLocked = mutableSetOf<String>()
        val seenUidOps = mutableSetOf<String>()
        var inUidSection = false
        for (rawLine in sections["OPS"].orEmpty()) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) continue
            val clean = if (trimmed.startsWith("Uid mode:")) {
                inUidSection = true
                trimmed.removePrefix("Uid mode:").trim()
            } else {
                trimmed
            }
            val colon = clean.indexOf(':')
            if (colon <= 0) continue
            val op = clean.substring(0, colon).trim()
            val rest = clean.substring(colon + 1).trim()
            if (inUidSection) {
                if (op in seenUidOps || clean.contains(';')) {
                    inUidSection = false
                } else {
                    seenUidOps += op
                    if (op in sReminderUidOps && rest.startsWith("ignore", ignoreCase = true)) uidLocked += op
                    continue
                }
            }
            if (op in sReminderPkgOps && rest.startsWith("ignore", ignoreCase = true)) pkgLocked += op
        }
        val canUseUid = !isSharedUid && appId != null && appId >= 10000
        return Result.success(
            SReminderPurifyState(
                isInstalledActive = isInstalledActive,
                appId = appId,
                isSharedUid = isSharedUid,
                totalOps = (if (canUseUid) sReminderUidOps.size else 0) + sReminderPkgOps.size,
                lockedOps = (if (canUseUid) uidLocked.size else 0) + pkgLocked.size
            )
        )
    }

    suspend fun applySReminderPrivacyLock(state: SReminderPurifyState, snapshotStore: SnapshotStore): Result<String> {
        if (!state.isInstalledActive) return Result.failure(IllegalStateException("本机未启用三星生活助手"))
        val appId = if (state.canLockUid) state.appId else null
        val cmds = sReminderCommands(appId, lock = true)
        snapshotStore.recordIfFirstOrUpdate(
            targetKey = SREMINDER_KEY,
            title = "生活助手仅保留通话录音",
            category = "专项处理",
            originalSummary = "${cmds.size} 项权限开启",
            appliedSummary = "已收回",
            restoreCommands = sReminderCommands(appId, lock = false),
            origin = "off"
        )
        for (c in cmds) {
            val r = ShizukuClient.runChecked(c)
            if (r.isFailure) return Result.failure(RuntimeException("收回未完成：${r.exceptionOrNull()?.message?.lines()?.firstOrNull()}"))
        }
        return Result.success("已收回生活助手 ${cmds.size} 项权限，通话录音不受影响")
    }

    /** Undo for the call-recording item when no snapshot exists (changed before v0.5). */
    fun sReminderRestoreCommands(sr: SReminderPurifyState): List<String> =
        sReminderCommands(if (sr.canLockUid) sr.appId else null, lock = false)

    private fun splitSections(raw: String): Map<String, List<String>> {
        val map = mutableMapOf<String, MutableList<String>>()
        var cur = "ROOT"
        for (line in raw.lines()) {
            if (line.startsWith("@@") && line.endsWith("@@")) {
                cur = line.removeSurrounding("@@")
                map.putIfAbsent(cur, mutableListOf())
            } else {
                map.getOrPut(cur) { mutableListOf() }.add(line)
            }
        }
        return map
    }
}
