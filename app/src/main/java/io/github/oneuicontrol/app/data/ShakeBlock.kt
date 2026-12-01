package io.github.oneuicontrol.app.data

import android.content.Context
import io.github.oneuicontrol.app.shizuku.ShizukuClient

/** [video]: blocking also stops the app's own rotate-to-fullscreen, so it starts unticked. */
data class ShakeApp(val pkg: String, val label: String, val video: Boolean = false)

/**
 * "摇一摇" splash ads jump when the app sees the phone move. Putting the app's uid in the sensor
 * service's idle state stops motion events reaching it. The system forgets this on reboot, so every
 * block lives in the change record and is put back each time Xingtiao refreshes.
 */
object ShakeBlock {

    // Maps, payment, chat and fitness apps are left out: they read motion on purpose.
    val known = listOf(
        ShakeApp("com.taobao.taobao", "淘宝"),
        ShakeApp("com.tmall.wireless", "天猫"),
        ShakeApp("com.jingdong.app.mall", "京东"),
        ShakeApp("com.xunmeng.pinduoduo", "拼多多"),
        ShakeApp("com.sankuai.meituan", "美团"),
        ShakeApp("com.dianping.v1", "大众点评"),
        ShakeApp("me.ele", "饿了么"),
        ShakeApp("com.taobao.idlefish", "闲鱼"),
        ShakeApp("com.shizhuang.duapp", "得物"),
        ShakeApp("com.achievo.vipshop", "唯品会"),
        ShakeApp("ctrip.android.view", "携程"),
        ShakeApp("com.cainiao.wireless", "菜鸟"),
        ShakeApp("com.sina.weibo", "微博"),
        ShakeApp("com.zhihu.android", "知乎"),
        ShakeApp("com.xingin.xhs", "小红书"),
        ShakeApp("com.ss.android.article.news", "今日头条"),
        ShakeApp("com.baidu.searchbox", "百度"),
        ShakeApp("com.UCMobile", "UC 浏览器"),
        ShakeApp("com.quark.browser", "夸克"),
        ShakeApp("cn.wps.moffice_eng", "WPS"),
        ShakeApp("com.dragon.read", "番茄小说"),
        ShakeApp("com.ximalaya.ting.android", "喜马拉雅"),
        ShakeApp("com.netease.cloudmusic", "网易云音乐"),
        ShakeApp("com.tencent.qqmusic", "QQ 音乐"),
        ShakeApp("com.kugou.android", "酷狗音乐"),
        ShakeApp("com.mt.mtxx.mtxx", "美图秀秀"),
        ShakeApp("com.qiyi.video", "爱奇艺", video = true),
        ShakeApp("com.youku.phone", "优酷", video = true),
        ShakeApp("com.tencent.qqlive", "腾讯视频", video = true),
        ShakeApp("com.hunantv.imgo.activity", "芒果 TV", video = true),
        ShakeApp("tv.danmaku.bili", "哔哩哔哩", video = true),
        ShakeApp("com.ss.android.ugc.aweme", "抖音", video = true),
        ShakeApp("com.smile.gifmaker", "快手", video = true)
    )

    fun targetKey(pkg: String) = "sensor:$pkg"

    fun installed(ctx: Context): List<ShakeApp> =
        known.filter { runCatching { ctx.packageManager.getPackageInfo(it.pkg, 0) }.isSuccess }

    suspend fun block(app: ShakeApp, store: SnapshotStore): Result<Unit> {
        store.recordIfFirstOrUpdate(
            targetKey = targetKey(app.pkg),
            title = "屏蔽摇一摇：${app.label}",
            category = "摇一摇",
            originalSummary = "可读取动作传感器",
            appliedSummary = "已屏蔽",
            restoreCommands = listOf("cmd sensorservice reset-uid-state ${app.pkg} --user 0"),
            origin = "open"
        )
        return ShizukuClient.runChecked(idle(app.pkg)).map { }
    }

    /** Puts back every block in the record; a reboot clears them in the system. */
    suspend fun reapply(store: SnapshotStore) {
        val pkgs = store.listSnapshots().filter { it.kind == "sensor" }.map { it.targetKey.substringAfter(':') }
        if (pkgs.isNotEmpty()) ShizukuClient.runShell(pkgs.joinToString("; ") { idle(it) })
    }

    private fun idle(pkg: String) = "cmd sensorservice set-uid-state $pkg idle --user 0"
}
