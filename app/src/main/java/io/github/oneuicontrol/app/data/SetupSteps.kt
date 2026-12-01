package io.github.oneuicontrol.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/**
 * A setting that lives inside another app's own preferences, so Shizuku cannot write it.
 * Xingtiao opens the place and says where to tap; the user ticks it off.
 * Paths follow the 2024–2026 tutorials (One UI 6–8, China models); menu names shift between versions.
 */
data class SetupStep(
    val id: String,
    val ads: Boolean,
    val title: String,
    val why: String,
    val path: String,
    /** Opened with its launcher intent; null opens the system Settings app. Hidden when not installed. */
    val pkg: String? = null,
    /** Opened instead of [pkg] when it resolves. */
    val action: String? = null,
    /** Shown only while this component is installed and enabled. */
    val needs: String? = null
)

object SetupSteps {

    val all = listOf(
        SetupStep(
            "acct_news", true, "三星账户：关闭获取新闻与特惠",
            "登录三星账户后默认同意接收营销信息，系统通知里会不定期出现活动推送。",
            "设置 > 最上方的三星账户 > 安全与隐私 > 获取新闻与特惠，关闭"
        ),
        SetupStep(
            "store", true, "应用商店：关闭推送和个性化推荐",
            "Galaxy 应用商店默认推送优惠活动，首页按使用习惯推荐应用。",
            "左上角三横 > 右上角设置 > 关闭获取新闻与特惠、个性化推荐；侧栏里关闭“我的礼包”“优惠和活动”。还在推送的话，先在星调开启“按类别管理应用通知”，再到应用商店的通知设置里关掉推广类别",
            pkg = "com.sec.android.app.samsungapps"
        ),
        SetupStep(
            "ad_privacy", true, "关闭广告主题和广告衡量",
            "系统会根据你用过的应用推断兴趣主题，提供给应用投放广告。",
            "设置 > 安全与隐私 > 其他隐私设置 > 广告 > 广告隐私权，关闭广告主题、应用建议的广告、广告衡量",
            action = "android.adservices.ui.SETTINGS"
        ),
        SetupStep(
            "spage", true, "负一屏：关闭资讯和个性化广告",
            "桌面最左边一页是资讯信息流，含广告推荐。",
            "桌面向右滑到负一屏 > 右上角三个点 > 设置 > 关闭资讯和新闻、个性化内容与广告。完全不用的话，长按桌面右滑到负一屏，把它关掉",
            needs = "com.samsung.android.app.spage"
        ),
        SetupStep(
            "lock_wallpaper", true, "智能锁屏：关闭个性化广告",
            "锁屏画报会在锁屏换图时夹带推广内容。",
            "设置 > 壁纸与风格 > 更换壁纸 > 壁纸服务 > 智能锁屏旁边的设置 > 关闭个性化广告",
            needs = "com.samsung.android.dynamiclock"
        ),
        SetupStep(
            "finder", true, "桌面搜索：关闭热门搜索",
            "桌面搜索页默认展示热搜榜单。",
            "桌面下滑或打开搜索 > 右上角三个点 > 设置 > 关闭显示热门搜索",
            pkg = "com.samsung.android.app.galaxyfinder"
        ),
        SetupStep(
            "sbrowser", true, "三星浏览器：主页改为快速访问",
            "浏览器主页默认是新闻信息流和推荐内容。",
            "右下角三横 > 设置 > 主页 > 选“快速访问”",
            pkg = "com.sec.android.app.sbrowser"
        ),
        SetupStep(
            "bixby", true, "Bixby：关闭获取新闻与特惠",
            "Bixby 单独有一份营销推送授权。",
            "设置 > 高级功能 > Bixby > 关闭获取新闻与特惠",
            needs = "com.samsung.android.bixby.agent"
        ),
        SetupStep(
            "themes", true, "主题商店：关闭获取新闻与特惠",
            "主题商店会推送付费主题和活动。",
            "右下角菜单 > 右上角设置 > 关闭获取新闻与特惠",
            pkg = "com.samsung.android.themestore"
        ),
        SetupStep(
            "wallet", true, "三星钱包：关闭营销信息",
            "钱包会推送银行卡和交通卡的优惠活动。",
            "右下角菜单 > 右上角设置 > 关闭营销信息",
            pkg = "com.samsung.android.spay"
        ),
        SetupStep(
            "health", true, "三星健康：关闭营销通知",
            "健康应用会推送课程和合作活动。",
            "右上角三个点 > 设置 > 关闭营销通知、个性化三星健康",
            pkg = "com.sec.android.app.shealth"
        ),
        SetupStep(
            "voc", true, "盖乐世社区：关闭市场营销",
            "社区应用会推送新品和活动消息。",
            "右上角三个点 > 设置 > 关闭市场营销",
            pkg = "com.samsung.android.voc"
        ),
        SetupStep(
            "roaming", true, "三星畅联：关闭营销信息",
            "畅联会推送境外流量套餐优惠。",
            "我的 > 设置 > 关闭营销信息",
            pkg = "com.samsung.android.globalroaming"
        ),
        SetupStep(
            "gamehome", true, "游戏中心：关闭个性化推荐",
            "游戏中心按使用习惯推荐游戏。",
            "我的 > 设置 > 关闭个性化推荐、提供服务统计信息",
            pkg = "com.samsung.android.game.gamehome"
        ),
        SetupStep(
            "google_ad_id", true, "删除谷歌广告 ID",
            "装了谷歌服务的手机有一个广告标识，应用用它跨应用追踪你。",
            "在打开的页面里点“删除广告 ID”",
            pkg = "com.google.android.gms", action = "com.google.android.gms.settings.ADS_PRIVACY"
        ),
        SetupStep(
            "battery_protect", false, "开启电池保护",
            "长期充到 100% 会加快电池老化。各地教程几乎都把这一项列为新机必改。",
            "设置 > 电池 > 电池保护 > 选“自适应”（夜里充电时停在 80%）或“最大”（一直停在 80%）"
        )    )

    /** Steps for apps on this phone; one whose component is stopped has nothing left to switch off. */
    fun visible(ctx: Context, pre: List<DebloatUiState>): List<SetupStep> = all.filter { s ->
        val needOk = s.needs == null || pre.firstOrNull { it.spec.packageName == s.needs }?.isActive == true
        val pkgOk = s.pkg == null || runCatching { ctx.packageManager.getPackageInfo(s.pkg, 0) }.isSuccess
        // A system page reached only by its action is gone once its service is stopped, e.g. ad privacy after the ad services are off.
        val pageOk = s.action == null || s.pkg != null || Intent(s.action).resolveActivity(ctx.packageManager) != null
        needOk && pkgOk && pageOk
    }

    fun open(ctx: Context, s: SetupStep) {
        val pm = ctx.packageManager
        val intent = s.action?.let { Intent(it).apply { s.pkg?.let(::setPackage) } }?.takeIf { it.resolveActivity(pm) != null }
            ?: s.pkg?.let { pm.getLaunchIntentForPackage(it) }
            ?: s.pkg?.let { Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$it")) }
            ?: Intent(Settings.ACTION_SETTINGS)
        ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
