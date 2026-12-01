package io.github.oneuicontrol.app.data

/** The recommendation a tier implies; GENERAL carries none. */
enum class AppAdviceTier(val badge: String, val sortOrder: Int, val recommended: BackgroundPolicyMode?) {
    RECOMMEND_SLEEP("建议禁止后台", 0, BackgroundPolicyMode.STRICT_LOCK),
    CAUTION("依使用场景设置", 1, BackgroundPolicyMode.DEFAULT),
    KEEP_ALIVE("建议后台常驻", 2, BackgroundPolicyMode.KEEP_ALIVE),
    GENERAL("无建议", 3, null)
}

data class AppAdvice(
    val tier: AppAdviceTier,
    val description: String
)

object AppKnowledgeBase {

    private fun sleep(d: String) = AppAdvice(AppAdviceTier.RECOMMEND_SLEEP, d)
    private fun caution(d: String) = AppAdvice(AppAdviceTier.CAUTION, d)
    private fun keep(d: String) = AppAdvice(AppAdviceTier.KEEP_ALIVE, d)

    private val knowledge: Map<String, AppAdvice> = mapOf(
        "com.xingin.xhs" to sleep("离开后停止后台预加载，息屏期间不再消耗流量。"),
        "com.ss.android.ugc.aweme" to sleep("缓存期间容易继续拉取视频流量与定位。"),
        "com.smile.gifmaker" to sleep("短视频应用，离开后停止运行不影响下次打开播放。"),
        "com.hexin.plat.android" to sleep("非看盘时段息屏仍会持续拉取行情数据。"),
        "com.eastmoney.android.berlin" to sleep("行情资讯应用，非看盘时段限制后台可明显省电。"),
        "com.taobao.taobao" to sleep("后台驻留频繁，并会读取剪贴板。"),
        "com.jingdong.app.mall" to sleep("购物比价类应用，使用时再打开即可。"),
        "com.xunmeng.pinduoduo" to sleep("后台保活行为较重。"),
        "com.taobao.idlefish" to sleep("无需即时回复消息时可禁止后台。"),
        "com.taobao.etao" to sleep("返利工具，无需后台运行。"),
        "com.smzdm.client.android" to sleep("比价资讯应用，离开后即可停止运行。"),
        "com.sina.weibo" to sleep("热搜推送与广告加载频繁。"),
        "com.zhihu.android" to sleep("图文问答类应用，用完即可关闭。"),
        "tv.danmaku.bili" to sleep("不在锁屏状态下收听时，禁止后台可减少大量唤醒。"),
        "tv.danmaku.bilibilihd" to sleep("观看时打开即可，平时无需后台运行。"),
        "android.zhibo8" to sleep("赛事资讯在后台持续刷新图片与推送。"),
        "com.uqiu.app" to sleep("不观看赛事时无需后台运行。"),
        "com.tianyancha.skyeye" to sleep("企业查询工具，查询完毕即可关闭。"),
        "com.jd.jxj" to sleep("使用时再打开即可。"),
        "com.dianping.v1" to sleep("查找店铺时再打开，平时无需后台定位。"),
        "com.sankuai.meituan" to sleep("下单后打开查看即可，无需常驻后台。"),
        "ctrip.android.view" to sleep("出行当天可临时改为系统托管，以免错过行程通知。"),
        "com.tongcheng.android" to sleep("购票工具，非出行期间无需后台运行。"),
        "com.umetrip.android.msky.app" to sleep("航班动态在出发前打开查看即可。"),
        "com.hpbr.bosszhipin" to sleep("非求职期间无需保持后台。"),
        "com.taou.maimai" to sleep("职场社区，使用时打开即可。"),
        "com.zhaopin.social" to sleep("非求职期间无需保持后台。"),
        "com.lietou.mishu" to sleep("无需即时接收消息时可禁止后台。"),
        "com.ideal.flyerteacafes" to sleep("论坛类应用，用完即可关闭。"),
        "com.youku.phone" to sleep("视频客户端，后台流量消耗较多。"),
        "com.cmcc.cmvideo" to sleep("观看赛事时打开即可。"),
        "com.google.android.youtube" to sleep("不使用后台播放时，禁止后台不影响前台观看。"),
        "com.larus.nova" to sleep("AI 对话应用，提问时打开即可。"),
        "com.deepseek.chat" to sleep("AI 对话应用，提问时打开即可。"),
        "com.openai.chatgpt" to sleep("不使用后台语音对话时可禁止后台。"),
        "com.anthropic.claude" to sleep("AI 对话应用，提问时打开即可。"),
        "com.google.android.apps.bard" to sleep("不使用语音唤醒时，提问时打开即可。"),
        "com.baidu.netdisk.samsung" to sleep("不进行后台上传或备份时可禁止后台。"),
        "cn.wps.moffice_eng" to sleep("文档编辑应用，用完即可关闭。"),
        "com.cmbchina.ccd.pluto.cmbActivity" to sleep("账单查询应用，无需后台运行。"),
        "cmb.pb" to sleep("银行应用，使用时打开即可。"),
        "com.icbc" to sleep("银行应用，使用时打开即可。"),
        "com.bankcomm.maidanba" to sleep("信用卡应用，无需后台运行。"),
        "com.citiccard.mobilebank" to sleep("信用卡应用，无需后台运行。"),
        "com.eg.android.AlipayGphone" to caution("收款语音播报和部分付款验证依赖后台运行，按使用情况设置。"),
        "com.unionpay" to sleep("不常使用时可禁止后台；常用快捷支付时建议系统托管。"),
        "cn.gov.tax.its" to sleep("使用频率很低，可禁止后台。"),
        "com.tmri.app.main" to sleep("查询违章时打开即可。"),
        "com.xiaomi.smarthome" to sleep("控制家电时打开即可。"),
        "com.ugreen.pro" to sleep("未开启相册自动备份时可禁止后台。"),
        "cn.soulapp.android" to sleep("唤醒频繁，无需即时提醒时可禁止后台。"),

        "com.tencent.qqmusic" to caution("息屏播放依赖后台运行，不宜限制。"),
        "com.autonavi.minimap" to caution("锁屏导航播报依赖后台运行，驾驶时不宜限制。"),
        "com.samsung.android.carlink" to caution("车机无线投屏依赖此应用，建议系统托管。"),
        "com.baidu.carlife.samsung" to caution("车机投屏组件，使用车机时建议系统托管。"),
        "com.samsung.android.game.gamehome" to caution("游戏图标收纳在其中，建议系统托管并关闭通知。"),
        "com.sec.android.app.sbrowser.beta" to caution("作为主力浏览器时建议系统托管。"),
        "com.quark.browser" to caution("下载文件或上传网盘时需要后台运行。"),
        "com.github.metacubex.clash.meta" to caution("代理服务需要后台运行，使用期间不宜限制。"),
        "com.tailscale.ipn" to caution("远程访问家庭网络时需要后台运行。"),
        "md.obsidian" to caution("使用后台同步插件时建议系统托管。"),
        "com.samsung.android.app.notes" to caution("依赖自动云同步时建议系统托管。"),
        "com.samsung.android.app.sreminder" to caution("使用行程、快递卡片或通话录音时建议系统托管。"),
        "com.samsung.android.email.provider" to caution("需要及时接收邮件时建议系统托管。"),
        "com.netease.mobimail" to caution("需要及时接收邮件时建议系统托管。"),

        "com.tencent.mm" to keep("日常通讯核心，限制后息屏期间会漏收消息。"),
        "com.alibaba.android.rimet" to keep("审批与打卡提醒依赖后台在线。"),
        "com.tencent.wework" to keep("工作沟通依赖后台在线。"),
        "com.whatsapp" to keep("即时通讯，限制后会延迟收到消息。"),
        "org.telegram.messenger" to keep("即时通讯，限制后会延迟收到消息。"),
        "moe.shizuku.privileged.api" to keep("星调依赖其运行，需保持后台常驻。"),
        "li.songe.gkd" to keep("依赖无障碍服务常驻运行。"),
        "com.samsung.android.app.watchmanager" to keep("手表连接与同步依赖此应用。"),
        "com.samsung.wearable.watch6plugin" to keep("手表蓝牙联动依赖此插件。"),
        "com.samsung.wearable.watchuniteplugin" to keep("手表联动依赖此插件。"),
        "com.google.android.wearable.app.cn" to keep("国行 Wear OS 手表的数据同步依赖此应用。"),
        "com.sec.android.app.shealth" to keep("计步、心率与睡眠同步依赖后台运行。"),
        "com.samsung.android.spay" to keep("NFC 交通卡与门禁卡依赖此应用。"),
        "com.samsung.android.sidegesturepad" to keep("边缘手势依赖常驻运行，限制后手势失效。"),
        "com.samsung.systemui.lockstar" to keep("锁屏自定义插件，限制后设置可能失效。")
    )

    fun getAdvice(pkg: String, label: String): AppAdvice {
        knowledge[pkg]?.let { return it }
        val lower = pkg.lowercase()
        return when {
            lower.contains("bank") || lower.contains("pay") || label.contains("银行") ->
                caution("金融类应用，需要交易提醒或收款通知时不宜限制后台。")
            lower.contains("esim") || lower.contains("roamless") || lower.contains("jetpac") || lower.contains("saily") ->
                sleep("eSIM 管理应用，购买套餐或查询流量时打开即可。")
            lower.contains("downloader") || lower.contains("saver") ->
                sleep("下载类应用，不下载时无需后台运行。")
            lower.contains("vpn") || lower.contains("proxy") || label.lowercase().contains("clash") ->
                caution("网络代理工具，使用期间不宜限制后台。")
            lower.contains("goodlock") || lower.contains("navillera") || lower.contains("homestar") || lower.contains("clockface") ->
                caution("Good Lock 美化模块，建议系统托管。")
            lower.contains("samsung") ->
                caution("三星系统组件，用途不明确时建议系统托管。")
            else -> AppAdvice(AppAdviceTier.GENERAL, "不需要锁屏接收推送时，禁止后台不影响前台使用。")
        }
    }
}
