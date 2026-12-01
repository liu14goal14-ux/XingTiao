package io.github.oneuicontrol.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.oneuicontrol.app.data.DebloatTier
import io.github.oneuicontrol.app.data.DebloatUiState
import io.github.oneuicontrol.app.data.DeviceDiagnostics
import io.github.oneuicontrol.app.data.ManagedAppUi
import io.github.oneuicontrol.app.data.PreCategory
import io.github.oneuicontrol.app.data.SReminderPurifyState
import io.github.oneuicontrol.app.data.TweakCategory
import io.github.oneuicontrol.app.data.TweakRisk
import io.github.oneuicontrol.app.data.TweakUiState
import io.github.oneuicontrol.app.shizuku.ShizukuStatus
import io.github.oneuicontrol.app.ui.components.AppIcon
import io.github.oneuicontrol.app.ui.components.BodyPadding
import io.github.oneuicontrol.app.ui.components.Chevron
import io.github.oneuicontrol.app.ui.components.Fraction
import io.github.oneuicontrol.app.ui.components.Ring
import io.github.oneuicontrol.app.ui.components.RowSub
import io.github.oneuicontrol.app.ui.components.RowTitle
import io.github.oneuicontrol.app.ui.components.ScreenHead
import io.github.oneuicontrol.app.ui.components.SectionLabel
import io.github.oneuicontrol.app.ui.components.Tile
import io.github.oneuicontrol.app.ui.components.XCard
import io.github.oneuicontrol.app.ui.components.XIcons
import io.github.oneuicontrol.app.ui.components.XRow
import io.github.oneuicontrol.app.ui.components.iconColor
import io.github.oneuicontrol.app.ui.theme.Ink
import io.github.oneuicontrol.app.ui.theme.Tone

/** What still differs from the recommendation, per area. Shared by the overview and the tabs. */
data class Progress(
    val tweaksOn: Int, val tweaksTotal: Int, val tweaksPending: Int,
    val appsOk: Int, val appsTotal: Int, val appsPending: Int,
    val preOk: Int, val preTotal: Int, val prePending: Int, val preFirstCategory: PreCategory
) {
    val areasPending get() = listOf(tweaksPending, appsPending, prePending).count { it > 0 }
}

fun progressOf(
    tweaks: List<TweakUiState>,
    apps: List<ManagedAppUi>,
    pre: List<DebloatUiState>,
    sr: SReminderPurifyState?
): Progress {
    val scope = pre.filter { it.isPresent && it.spec.tier == DebloatTier.SAFE_CLEAN }
    val specials = listOfNotNull(sr?.takeIf { it.isInstalledActive }?.isLocked)
    val withRec = apps.filter { it.recommended != null }
    val running = scope.filter { it.isActive }
    return Progress(
        tweaksOn = tweaks.count { it.isOptimized },
        tweaksTotal = tweaks.size,
        tweaksPending = tweaks.count { !it.isOptimized && it.spec.risk == TweakRisk.NONE },
        appsOk = withRec.count { !it.needsChange },
        appsTotal = withRec.size,
        appsPending = apps.count { it.needsChange },
        preOk = scope.count { !it.isActive } + specials.count { it },
        preTotal = scope.size + specials.size,
        prePending = running.size + specials.count { !it },
        preFirstCategory = if (running.any { it.spec.category == PreCategory.REPORT } || specials.any { !it } || running.isEmpty()) PreCategory.REPORT else PreCategory.REDUNDANT
    )
}

@Composable
fun HomeScreen(
    status: ShizukuStatus,
    error: String?,
    diag: DeviceDiagnostics?,
    tweaks: List<TweakUiState>,
    apps: List<ManagedAppUi>,
    progress: Progress,
    logCount: Int,
    onAuthorize: () -> Unit,
    onLog: () -> Unit,
    onGoSettings: () -> Unit,
    onGoApps: () -> Unit,
    onGoPre: (PreCategory) -> Unit,
    onOpenApp: (ManagedAppUi) -> Unit
) {
    val list = rememberLazyListState()
    val scrolled by remember { derivedStateOf { list.firstVisibleItemIndex > 0 } }
    Column {
        TopBar(null, scrolled, logCount, onLog)
        LazyColumn(state = list, contentPadding = BodyPadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                val model = diag?.model ?: "Galaxy"
                val sub = if (diag == null) model else "$model　One UI ${diag.oneUiVersion}　Android ${diag.androidVersion}"
                val title = when {
                    status != ShizukuStatus.READY -> "尚未连接"
                    tweaks.isEmpty() -> "正在读取"
                    progress.areasPending > 0 -> "${progress.areasPending} 项待优化"
                    else -> "已全部优化"
                }
                ScreenHead(title, sub)
            }
            if (status != ShizukuStatus.READY) item { ShizukuCard(status, error, onAuthorize) }
            if (diag?.hasStaleDeviceOwnerWarning == true) item {
                XCard {
                    XRow(first = true, leading = { Tile(XIcons.warning, Tone.RISK) }) {
                        RowTitle("系统残留管理员标记")
                        RowSub("设备已无活跃管理员，但系统仍保留锁定标记，打开安全文件夹会提示被安全策略拦截。重启一次即可恢复。", maxLines = 5)
                    }
                }
            }
            if (status == ShizukuStatus.READY && tweaks.isNotEmpty()) {
                item { AreaCard(progress, onGoSettings, onGoApps, onGoPre) }
                item { SectionLabel("电量去向") }
                item { BatteryCard(diag, apps, tweaks, onGoSettings, onOpenApp) }
            }
        }
    }
}

@Composable
private fun AreaCard(p: Progress, onGoSettings: () -> Unit, onGoApps: () -> Unit, onGoPre: (PreCategory) -> Unit) {
    XCard {
        AreaRow(true, p.tweaksOn, p.tweaksTotal, XIcons.sliders, "设置调整",
            if (p.tweaksPending > 0) "${p.tweaksPending} 项建议开启" else "建议项均已开启", p.tweaksPending > 0, onGoSettings)
        AreaRow(false, p.appsOk, p.appsTotal, XIcons.grid, "应用后台",
            if (p.appsPending > 0) "${p.appsPending} 个应用建议调整" else "均已按建议设置", p.appsPending > 0, onGoApps)
        AreaRow(false, p.preOk, p.preTotal, XIcons.box, "预装组件",
            if (p.prePending > 0) "${p.prePending} 项建议停用" else "冗余与上报组件均已处理", p.prePending > 0) { onGoPre(p.preFirstCategory) }
    }
}

@Composable
private fun AreaRow(first: Boolean, done: Int, total: Int, icon: ImageVector, title: String, sub: String, pending: Boolean, onClick: () -> Unit) {
    XRow(first = first, onClick = onClick, leading = { Ring(done, total, icon) }, trailing = {
        Fraction(done, total)
        Chevron()
    }) {
        RowTitle(title)
        RowSub(sub, color = if (pending) Tone.WARN.ink else Tone.OK.ink, bold = true)
    }
}

private data class Seg(val label: String, val mah: Double, val color: Color, val app: ManagedAppUi?, val pkg: String?)

@Composable
private fun BatteryCard(
    diag: DeviceDiagnostics?,
    apps: List<ManagedAppUi>,
    tweaks: List<TweakUiState>,
    onGoSettings: () -> Unit,
    onOpenApp: (ManagedAppUi) -> Unit
) {
    if (diag == null) return
    val pm = LocalContext.current.packageManager
    val byPkg = remember(apps) { apps.associateBy { it.packageName } }
    val segs = remember(diag) {
        diag.topDrainers.take(5).map { d ->
            val icon = runCatching { pm.getApplicationIcon(d.packageName) }.getOrNull()
            Seg(d.appLabel, d.totalMah, iconColor(icon), null, d.packageName)
        }
    }
    val total = maxOf(diag.totalDischargeMah.toDouble(), segs.sumOf { it.mah })
    val other = (total - segs.sumOf { it.mah }).coerceAtLeast(0.0)

    XCard {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("${total.toInt()}", fontSize = 46.sp, fontWeight = FontWeight.Light, letterSpacing = (-1).sp, lineHeight = 46.sp, color = Ink.ink)
                        Spacer(Modifier.width(6.dp))
                        Text("mAh", fontSize = 15.sp, color = Ink.ink2, modifier = Modifier.padding(bottom = 6.dp))
                    }
                    Text(
                        if (diag.onBatteryMinutes > 0) "拔下电源后 ${formatMinutes(diag.onBatteryMinutes)}" else "自上次充满电以来",
                        fontSize = 13.5.sp, color = Ink.ink2, modifier = Modifier.padding(top = 6.dp)
                    )
                }
                BatteryLevel(diag.batteryLevel)
            }
            if (total <= 0.0) {
                Text("刚充满电或刚开机，统计时间较短。使用一段时间后下拉刷新。", fontSize = 13.5.sp, color = Ink.ink2, modifier = Modifier.padding(top = 14.dp))
            } else {
                StackBar(segs.map { it.mah to it.color } + (other to Color(0xFFD9D6D3)))
                Column(Modifier.padding(top = 12.dp)) {
                    val legend = segs + Seg("系统与其他", other, Color(0xFFD9D6D3), null, null)
                    legend.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            pair.forEach { s ->
                                val app = s.pkg?.let { byPkg[it] }
                                LegendItem(s, app, Modifier.weight(1f)) { app?.let(onOpenApp) }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = Ink.line)
        val netPending = tweaks.any { it.spec.category == TweakCategory.NETWORK && !it.isOptimized && it.spec.risk == TweakRisk.NONE }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Fact(XIcons.moon, "${diag.screenOffMah}", "mAh", "息屏耗电，占 ${diag.screenOffRatioPercent}%", null, Modifier.weight(1f))
            FactDivider()
            Fact(
                XIcons.swap, "${diag.connectivityChanges}", "次",
                if (netPending) "网络切换，查看设置" else "网络切换",
                if (netPending) Tone.WARN else null, Modifier.weight(1f),
                onClick = onGoSettings
            )
            FactDivider()
            val healthy = diag.batteryHealthAsoc >= 80
            Fact(
                XIcons.heart,
                if (diag.batteryHealthAsoc > 0) "${diag.batteryHealthAsoc}" else "—", if (diag.batteryHealthAsoc > 0) "%" else "",
                "电池健康，${diag.protectBatteryText}",
                if (diag.batteryHealthAsoc > 0) (if (healthy) Tone.OK else Tone.WARN) else null,
                Modifier.weight(1f), iconOnly = healthy
            )
        }
    }
}

@Composable
private fun BatteryLevel(level: Int) {
    if (level < 0) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(width = 30.dp, height = 15.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Ink.ink3)
                .padding(1.5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Ink.surface)
                .padding(1.dp)
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(level / 100f)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (level <= 20) Tone.RISK.graphic else Tone.OK.graphic)
            )
        }
        Spacer(Modifier.width(6.dp))
        Text("$level%", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Ink.ink2)
    }
}

@Composable
private fun StackBar(parts: List<Pair<Double, Color>>) {
    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, tween(900)) }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .height(14.dp)
            .clip(CircleShape)
            .graphicsLayer { scaleX = grow.value; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f) },
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        parts.filter { it.first > 0.0 }.forEach { (w, c) ->
            Box(Modifier.weight(w.toFloat()).fillMaxHeight().background(c))
        }
    }
}

@Composable
private fun LegendItem(s: Seg, app: ManagedAppUi?, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = app != null, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (s.pkg != null) {
            AppIcon(app?.icon, s.label, 22.dp)
        } else {
            Box(Modifier.size(22.dp).clip(RoundedCornerShape(7.dp)).background(s.color), contentAlignment = Alignment.Center) {
                Icon(XIcons.chip, null, tint = Ink.ink2, modifier = Modifier.size(14.dp))
            }
        }
        Text(s.label, fontSize = 13.5.sp, color = Ink.ink2, maxLines = 1, modifier = Modifier.weight(1f))
        Text(formatMah(s.mah), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Ink.ink)
    }
}

@Composable
private fun FactDivider() {
    Box(Modifier.padding(vertical = 14.dp).width(1.dp).fillMaxHeight().background(Ink.line))
}

@Composable
private fun Fact(
    icon: ImageVector, value: String, unit: String, caption: String, tone: Tone?, modifier: Modifier,
    onClick: (() -> Unit)? = null, iconOnly: Boolean = false
) {
    val valueColor = if (tone != null && !iconOnly) tone.ink else Ink.ink
    Column(
        modifier
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, null, tint = tone?.ink ?: Ink.ink3, modifier = Modifier.size(18.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp, color = valueColor)
            if (unit.isNotEmpty()) Text(unit, fontSize = 12.sp, color = Ink.ink2, modifier = Modifier.padding(start = 3.dp, bottom = 3.dp))
        }
        Text(
            caption, fontSize = 12.sp, lineHeight = 16.sp,
            color = if (onClick != null && tone != null) tone.ink else Ink.ink2,
            fontWeight = if (onClick != null) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}
