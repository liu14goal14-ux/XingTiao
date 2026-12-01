package io.github.oneuicontrol.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import io.github.oneuicontrol.app.data.SetupStep
import io.github.oneuicontrol.app.ui.components.SecondaryPill
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.oneuicontrol.app.data.CompileState
import io.github.oneuicontrol.app.data.DeviceDiagnostics
import io.github.oneuicontrol.app.data.SnapshotEntry
import io.github.oneuicontrol.app.data.TweakCategory
import io.github.oneuicontrol.app.data.TweakRisk
import io.github.oneuicontrol.app.data.TweakUiState
import io.github.oneuicontrol.app.data.TweaksCatalog
import io.github.oneuicontrol.app.ui.components.BodyPadding
import io.github.oneuicontrol.app.ui.components.Chevron
import io.github.oneuicontrol.app.ui.components.Mono
import io.github.oneuicontrol.app.ui.components.Para
import io.github.oneuicontrol.app.ui.components.ParaText
import io.github.oneuicontrol.app.ui.components.PrimaryPill
import io.github.oneuicontrol.app.ui.components.RowSub
import io.github.oneuicontrol.app.ui.components.RowTitle
import io.github.oneuicontrol.app.ui.components.ScreenHead
import io.github.oneuicontrol.app.ui.components.SectionLabel
import io.github.oneuicontrol.app.ui.components.SheetHead
import io.github.oneuicontrol.app.ui.components.StatusChip
import io.github.oneuicontrol.app.ui.components.TextAction
import io.github.oneuicontrol.app.ui.components.Tile
import io.github.oneuicontrol.app.ui.components.Ticks
import io.github.oneuicontrol.app.ui.components.XCard
import io.github.oneuicontrol.app.ui.components.XIcons
import io.github.oneuicontrol.app.ui.components.XRow
import io.github.oneuicontrol.app.ui.components.XSwitch
import io.github.oneuicontrol.app.ui.theme.Ink
import io.github.oneuicontrol.app.ui.theme.Tone

fun TweakRisk.tone(): Tone? = when (this) {
    TweakRisk.NONE -> null
    TweakRisk.HABIT -> Tone.WARN
    TweakRisk.TRADEOFF -> Tone.RISK
}

@Composable
fun SettingsScreen(
    tweaks: List<TweakUiState>,
    diag: DeviceDiagnostics?,
    compile: CompileState,
    busy: Set<String>,
    logCount: Int,
    onLog: () -> Unit,
    onToggle: (TweakUiState, Boolean) -> Unit,
    onOpen: (TweakUiState) -> Unit,
    onRamPlus: () -> Unit,
    onCompile: () -> Unit,
    onApplyAll: () -> Unit,
    adsActive: Int,
    adsPresent: Int,
    onAds: () -> Unit,
    adSteps: Int,
    adStepsLeft: Int,
    onAdSteps: () -> Unit,
    setupSteps: Int,
    setupStepsLeft: Int,
    onSetupSteps: () -> Unit,
    shakeInstalled: Int,
    shakeBlocked: Int,
    onShake: () -> Unit
) {
    val list = rememberLazyListState()
    val scrolled by remember { derivedStateOf { list.firstVisibleItemIndex > 0 } }
    val pending = tweaks.count { !it.isOptimized && it.spec.risk == TweakRisk.NONE }
    Column {
        TopBar("设置调整", scrolled, logCount, onLog)
        LazyColumn(state = list, contentPadding = BodyPadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                ScreenHead("设置调整", "共 ${tweaks.size} 项，已开启 ${tweaks.count { it.isOptimized }} 项") {
                    Ticks(tweaks.map { Tone.OK.graphic to it.isOptimized })
                }
            }
            if (pending > 0) item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(Tone.WARN.soft)
                        .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Tile(XIcons.spark, Tone.WARN, size = 38.dp, bg = Ink.surface)
                    Text("$pending 项建议开启", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink.ink, modifier = Modifier.weight(1f))
                    PrimaryPill("一键开启", onClick = onApplyAll)
                }
            }
            TweakCategory.entries.forEach { cat ->
                // Suggested items first, then the ones that change a habit.
                val group = tweaks.filter { it.spec.category == cat }.sortedBy { it.spec.risk.ordinal }
                if (group.isEmpty()) return@forEach
                item { SectionLabel(cat.title) }
                item {
                    XCard {
                        group.forEachIndexed { i, t ->
                            val key = TweaksCatalog.targetKey(t.spec)
                            XRow(
                                first = i == 0,
                                onClick = { onOpen(t) },
                                leading = { Tile(XIcons.tweak(t.spec.id), if (t.isOptimized) Tone.OK else null) },
                                trailing = { XSwitch(t.isOptimized, enabled = key !in busy) { onToggle(t, it) } }
                            ) {
                                val tone = t.spec.risk.tone()
                                RowTitle(t.spec.title, if (tone != null) { { StatusChip(t.spec.risk.badge, tone, small = true) } } else null)
                                RowSub(t.spec.subtitle)
                            }
                        }
                        if (cat == TweakCategory.ADS && shakeInstalled > 0) {
                            XRow(first = false, onClick = onShake, leading = { Tile(XIcons.shake, if (shakeBlocked > 0) Tone.OK else null) }, trailing = { Chevron() }) {
                                RowTitle("屏蔽摇一摇跳转广告")
                                RowSub(
                                    when {
                                        shakeBlocked == 0 -> "本机 $shakeInstalled 个应用有摇一摇开屏广告"
                                        shakeBlocked < shakeInstalled -> "已屏蔽 $shakeBlocked 个，还有 ${shakeInstalled - shakeBlocked} 个可屏蔽"
                                        else -> "已全部屏蔽 $shakeBlocked 个，点开可调整"
                                    }
                                )
                            }
                        }
                        if (cat == TweakCategory.ADS && adSteps > 0) {
                            XRow(first = false, onClick = onAdSteps, leading = { Tile(XIcons.checklist, if (adStepsLeft == 0) Tone.OK else null) }, trailing = { Chevron() }) {
                                RowTitle("逐个关闭应用里的广告")
                                RowSub(if (adStepsLeft > 0) "应用商店、负一屏、钱包等 $adStepsLeft 处要在应用里手动关" else "$adSteps 处都已关闭")
                            }
                        }
                        if (cat == TweakCategory.ADS && adsPresent > 0) {
                            XRow(first = false, onClick = onAds, leading = { Tile(XIcons.box, if (adsActive == 0) Tone.OK else null) }, trailing = { Chevron() }) {
                                RowTitle("停用推广与广告组件")
                                RowSub(if (adsActive > 0) "锁屏画报、负一屏、应用推广等 $adsActive 项在运行" else "本机的 $adsPresent 项均已停用，点开可调整")
                            }
                        }
                    }
                }
            }
            item { SectionLabel("维护") }
            item {
                XCard {
                    val ram = diag?.ramPlusMb ?: -1
                    XRow(first = true, onClick = onRamPlus, leading = { Tile(XIcons.chip, if (ram == 0) Tone.OK else if (ram > 0) Tone.WARN else null) }, trailing = { Chevron() }) {
                        RowTitle("RAM Plus 虚拟内存")
                        RowSub(
                            when {
                                ram == 0 -> "已关闭。开启后会将应用压入闪存，读写变慢"
                                ram > 0 -> "已开启 ${ram / 1024} GB。建议在设备维护中关闭"
                                else -> "在设备维护中查看"
                            }
                        )
                    }
                    val running = compile == CompileState.Running
                    XRow(first = false, leading = { Tile(XIcons.bolt, if (compile is CompileState.Finished) (if (compile.ok) Tone.OK else Tone.WARN) else null) }, trailing = {
                        TextAction(if (running) "进行中" else "运行", enabled = !running, onClick = onCompile)
                    }) {
                        RowTitle("预编译常用应用")
                        RowSub(
                            when (compile) {
                                CompileState.Idle -> "系统更新后如有卡顿可运行一次，约需数分钟"
                                CompileState.Running -> "正在后台编译，可离开此页"
                                is CompileState.Finished -> "上次运行：${compile.detail}"
                            }
                        )
                    }
                    if (setupSteps > 0) {
                        // ponytail: battery protection is the only step outside the ad list; reword if more join it.
                        XRow(first = false, onClick = onSetupSteps, leading = { Tile(XIcons.checklist, if (setupStepsLeft == 0) Tone.OK else null) }, trailing = { Chevron() }) {
                            RowTitle("电池保护")
                            RowSub(if (setupStepsLeft > 0) "充到 80% 自动停，延缓电池老化。要在系统设置里选一下" else "已设置")
                        }
                    }
                }
            }
        }
    }
}

/** Sheet body for one hidden setting: why, effect, and the system keys before and after. */
@Composable
fun TweakSheet(t: TweakUiState, record: SnapshotEntry?, busy: Boolean, onToggle: (Boolean) -> Unit, onChoice: (String) -> Unit) {
    val spec = t.spec
    SheetHead(
        leading = { Tile(XIcons.tweak(spec.id), if (t.isOptimized) Tone.OK else null, size = 52.dp, iconSize = 26.dp) },
        title = spec.title,
        sub = when {
            record != null -> "${formatWhen(record.timestamp)} 修改"
            t.isOptimized -> "使用星调前已是此状态"
            else -> "系统原始状态"
        }
    )
    Para("原因") { ParaText(spec.whyDesc) }
    Para("效果") {
        Row(verticalAlignment = Alignment.Top) {
            spec.risk.tone()?.let {
                StatusChip(spec.risk.badge, it, small = true)
                androidx.compose.foundation.layout.Spacer(Modifier.padding(end = 6.dp))
            }
            ParaText(spec.impactDesc)
        }
    }
    Column(
        Modifier
            .padding(top = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Ink.surface2)
            .padding(horizontal = 14.dp, vertical = 2.dp)
    ) {
        if (spec.choices.isEmpty()) {
            DiffRow("系统键", "当前值", "调整值", header = true, first = true)
            spec.targets.forEach { k ->
                DiffRow(k.key, t.currentOf(k), k.optimizedValue, first = false, matched = TweaksCatalog.matchesValue(t.currentOf(k), k.optimizedValue))
            }
        } else {
            DiffRow("系统键", "当前值", "系统默认", header = true, first = true)
            spec.targets.forEach { k -> DiffRow(k.key, t.currentOf(k), k.stockDefaultValue, first = false) }
        }
    }
    if (spec.choices.isNotEmpty()) return ChoiceRow(t, busy, onChoice)
    Row(
        Modifier
            .padding(top = 14.dp)
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = !busy) { onToggle(!t.isOptimized) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(if (t.isOptimized) "已生效" else "开启此项", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink.ink, modifier = Modifier.weight(1f))
        XSwitch(t.isOptimized, enabled = !busy) { onToggle(it) }
    }
}

/** One card per option; the recommended one is the option equal to the switch's optimized value. */
@Composable
private fun ChoiceRow(t: TweakUiState, busy: Boolean, onChoice: (String) -> Unit) {
    val picked = t.choice
    val recommended = t.spec.targets.first().optimizedValue
    Row(Modifier.padding(top = 16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        t.spec.choices.forEach { c ->
            val sel = c == picked
            Column(
                Modifier
                    .weight(1f)
                    .heightIn(min = 64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (sel) Tone.OK.soft else Ink.surface2)
                    .then(if (sel) Modifier.border(2.dp, Tone.OK.graphic, RoundedCornerShape(16.dp)) else Modifier)
                    .clickable(enabled = !busy && !sel) { onChoice(c.value) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(c.label, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (sel) Tone.OK.ink else Ink.ink)
                Text(
                    if (TweaksCatalog.matchesValue(c.value, recommended)) "建议" else " ",
                    fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Tone.OK.ink
                )
            }
        }
    }
}

/** Settings inside other apps: what it is for, where to tap, a jump there, and a tick the user sets. */
@Composable
fun StepsSheet(title: String, sub: String, steps: List<SetupStep>, done: Set<String>, onOpen: (SetupStep) -> Unit, onDone: (SetupStep, Boolean) -> Unit, onClose: () -> Unit) {
    SheetHead(leading = { Tile(XIcons.checklist, Tone.INFO, size = 52.dp, iconSize = 26.dp) }, title = title, sub = sub)
    LazyColumn(Modifier.padding(top = 6.dp).heightIn(max = 460.dp)) {
        items(steps, key = { it.id }) { s ->
            val ok = s.id in done
            Column(
                Modifier
                    .fillMaxWidth()
                    .drawBehind { drawLine(Ink.line, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) }
                    .padding(vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(s.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = if (ok) Ink.ink3 else Ink.ink, modifier = Modifier.weight(1f))
                    Checkbox(checked = ok, onCheckedChange = { onDone(s, it) }, colors = CheckboxDefaults.colors(checkedColor = Tone.OK.graphic, uncheckedColor = Ink.ink3))
                }
                if (!ok) {
                    Text(s.why, fontSize = 13.sp, color = Ink.ink2, modifier = Modifier.padding(end = 8.dp))
                    Text(s.path, fontSize = 13.sp, color = Ink.ink, modifier = Modifier.padding(top = 6.dp, end = 8.dp))
                    Row(Modifier.padding(top = 8.dp)) { SecondaryPill("打开", bg = Ink.surface2) { onOpen(s) } }
                }
            }
        }
    }
    PrimaryPill("完成", Modifier.padding(top = 14.dp).fillMaxWidth(), onClick = onClose)
}

@Composable
private fun DiffRow(key: String, now: String, target: String, header: Boolean = false, first: Boolean, matched: Boolean = false) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .drawBehind { if (!first) drawLine(Ink.line, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(key, fontSize = if (header) 13.5.sp else 12.sp, fontFamily = if (header) null else Mono, color = if (header) Ink.ink2 else Ink.ink, modifier = Modifier.weight(1f))
        Text(
            now, fontSize = 13.sp, fontFamily = if (header) null else Mono, textAlign = TextAlign.End,
            color = when { header -> Ink.ink2; matched -> Tone.OK.ink; else -> Ink.ink3 },
            fontWeight = if (matched) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.weight(0.32f)
        )
        Text(
            target, fontSize = 13.sp, fontFamily = if (header) null else Mono, textAlign = TextAlign.End,
            color = if (header) Ink.ink2 else Ink.ink,
            modifier = Modifier.weight(0.32f)
        )
    }
}

fun formatWhen(ts: Long): String {
    val c = java.util.Calendar.getInstance().apply { timeInMillis = ts }
    val today = java.util.Calendar.getInstance()
    val time = "%02d:%02d".format(c.get(java.util.Calendar.HOUR_OF_DAY), c.get(java.util.Calendar.MINUTE))
    return "${dayLabel(ts, today)} $time"
}

fun dayLabel(ts: Long, today: java.util.Calendar = java.util.Calendar.getInstance()): String {
    val c = java.util.Calendar.getInstance().apply { timeInMillis = ts }
    return when {
        c.get(java.util.Calendar.YEAR) == today.get(java.util.Calendar.YEAR) && c.get(java.util.Calendar.DAY_OF_YEAR) == today.get(java.util.Calendar.DAY_OF_YEAR) -> "今天"
        c.get(java.util.Calendar.YEAR) == today.get(java.util.Calendar.YEAR) -> "${c.get(java.util.Calendar.MONTH) + 1} 月 ${c.get(java.util.Calendar.DAY_OF_MONTH)} 日"
        else -> "${c.get(java.util.Calendar.YEAR)} 年 ${c.get(java.util.Calendar.MONTH) + 1} 月 ${c.get(java.util.Calendar.DAY_OF_MONTH)} 日"
    }
}
