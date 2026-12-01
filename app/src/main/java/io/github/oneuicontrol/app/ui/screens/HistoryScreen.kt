package io.github.oneuicontrol.app.ui.screens

import android.graphics.drawable.Drawable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.oneuicontrol.app.data.DebloatCatalog
import io.github.oneuicontrol.app.data.SnapshotEntry
import io.github.oneuicontrol.app.ui.components.PrimaryPill
import io.github.oneuicontrol.app.ui.components.AppIcon
import io.github.oneuicontrol.app.ui.components.BodyPadding
import io.github.oneuicontrol.app.ui.components.EmptyCard
import io.github.oneuicontrol.app.ui.components.Mono
import io.github.oneuicontrol.app.ui.components.Para
import io.github.oneuicontrol.app.ui.components.ParaText
import io.github.oneuicontrol.app.ui.components.ScreenHead
import io.github.oneuicontrol.app.ui.components.SecondaryPill
import io.github.oneuicontrol.app.ui.components.SectionLabel
import io.github.oneuicontrol.app.ui.components.SheetHead
import io.github.oneuicontrol.app.ui.components.Tile
import io.github.oneuicontrol.app.ui.components.XCard
import io.github.oneuicontrol.app.ui.components.XIcons
import io.github.oneuicontrol.app.ui.components.tone
import io.github.oneuicontrol.app.ui.theme.Ink
import io.github.oneuicontrol.app.ui.theme.LocalAccent
import io.github.oneuicontrol.app.ui.theme.Tone

private val KINDS = listOf(
    Triple(setOf("tweak"), XIcons.sliders, "设置"),
    Triple(setOf("bg", "sensor"), XIcons.grid, "应用"),
    Triple(setOf("debloat"), XIcons.box, "预装"),
    Triple(setOf("purify", "secure_folder"), XIcons.shield, "专项")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(
    entries: List<SnapshotEntry>,
    iconOf: (String) -> Drawable?,
    onBack: () -> Unit,
    onUndo: (SnapshotEntry) -> Unit,
    onUndoAll: () -> Unit,
    onExport: () -> Unit
) {
    val list = rememberLazyListState()
    val scrolled by remember { derivedStateOf { list.firstVisibleItemIndex > 0 } }
    Column(Modifier.fillMaxSize().background(Ink.paper)) {
        Row(Modifier.fillMaxWidth().height(52.dp).padding(start = 6.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                Icon(XIcons.back, "返回", tint = Ink.ink, modifier = Modifier.size(22.dp))
            }
            val a by animateFloatAsState(if (scrolled) 1f else 0f, label = "title")
            Text("修改记录", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink.ink, modifier = Modifier.padding(start = 4.dp).alpha(a))
        }
        LazyColumn(state = list, contentPadding = BodyPadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                ScreenHead("修改记录", if (entries.isEmpty()) "设备保持原始状态" else "共 ${entries.size} 项，均可撤回") {
                    val tally = KINDS.map { (kinds, icon, label) -> Triple(icon, label, entries.count { it.kind in kinds }) }.filter { it.third > 0 }
                    if (tally.isNotEmpty()) {
                        FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            tally.forEach { (icon, label, n) ->
                                Row(
                                    Modifier.height(30.dp).clip(CircleShape).background(Ink.surface).padding(start = 9.dp, end = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(icon, null, tint = Ink.ink2, modifier = Modifier.size(16.dp))
                                    Text("$label $n", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Ink.ink)
                                }
                            }
                        }
                    }
                }
            }
            if (entries.isEmpty()) {
                item { EmptyCard(XIcons.history, "暂无修改。在隐藏设置、应用后台与预装组件中的每一项修改都会记录于此，并可随时撤回。") }
            } else {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryPill("复制备份", Modifier.weight(1f), icon = XIcons.export, onClick = onExport)
                        SecondaryPill("全部撤回", Modifier.weight(1f), icon = XIcons.undo, danger = true, onClick = onUndoAll)
                    }
                }
                entries.groupBy { dayLabel(it.timestamp) }.forEach { (day, group) ->
                    item(key = "d-$day") { SectionLabel(day) }
                    item(key = "c-$day") {
                        XCard {
                            Column(
                                Modifier
                                    .padding(vertical = 6.dp)
                                    .drawBehind {
                                        if (group.size > 1) {
                                            val x = 38.dp.toPx()
                                            drawLine(Ink.line, Offset(x, 30.dp.toPx()), Offset(x, size.height - 30.dp.toPx()), 2.dp.toPx())
                                        }
                                    }
                            ) {
                                group.forEach { e -> Entry(e, iconOf) { onUndo(e) } }
                            }
                        }
                    }
                }
                item {
                    Text(
                        "撤回将恢复至修改前的状态，不一定是出厂值。同一项多次修改仅保留一条记录；恢复原值后，该记录自动移除。",
                        fontSize = 13.5.sp, lineHeight = 21.sp, color = Ink.ink2, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun Entry(e: SnapshotEntry, iconOf: (String) -> Drawable?, onUndo: () -> Unit) {
    val accent = LocalAccent.current
    val mono = e.kind == "tweak"
    Row(
        Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(Modifier.border(4.dp, Ink.surface, RoundedCornerShape(14.dp)).padding(0.dp)) { Node(e, iconOf) }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(e.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink.ink, modifier = Modifier.weight(1f, fill = false))
                Text(formatWhen(e.timestamp).substringAfterLast(' '), fontSize = 12.sp, color = Ink.ink3, modifier = Modifier.padding(start = 6.dp, bottom = 1.dp))
            }
            Row(Modifier.padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(e.originalSummary, fontSize = if (mono) 12.sp else 13.5.sp, fontFamily = if (mono) Mono else null, color = Ink.ink3, textDecoration = TextDecoration.LineThrough, modifier = Modifier.weight(1f, fill = false))
                Icon(XIcons.arrow, null, tint = Ink.ink3, modifier = Modifier.padding(horizontal = 6.dp).size(14.dp))
                Text(e.appliedSummary, fontSize = if (mono) 12.sp else 13.5.sp, fontFamily = if (mono) Mono else null, fontWeight = FontWeight.SemiBold, color = Ink.ink, modifier = Modifier.weight(1f, fill = false))
            }
            if (e.lastError.isNotBlank()) {
                Text("上次撤回未完成：${e.lastError}", fontSize = 12.sp, lineHeight = 17.sp, color = Tone.RISK.ink, modifier = Modifier.padding(top = 4.dp))
            }
        }
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(accent.soft).clickable(onClick = onUndo),
            contentAlignment = Alignment.Center
        ) {
            Icon(XIcons.undo, "撤回${e.title}", tint = accent.ink, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun Node(e: SnapshotEntry, iconOf: (String) -> Drawable?) {
    val id = e.targetKey.substringAfter(':')
    when (e.kind) {
        "bg", "sensor" -> AppIcon(iconOf(id), e.title)
        "tweak" -> Tile(XIcons.tweak(id), Tone.OK)
        "debloat" -> {
            val spec = DebloatCatalog.allSpecs.firstOrNull { it.packageName == id }
            if (spec != null) Tile(XIcons.category(spec.category), spec.category.tone()) else Tile(XIcons.box, Tone.OK)
        }
        "purify" -> Tile(XIcons.mic, Tone.OK)
        "secure_folder" -> Tile(XIcons.folder, Tone.OK)
        else -> Tile(XIcons.sliders, Tone.OK)
    }
}

@Composable
fun UndoAllSheet(count: Int, onCancel: () -> Unit, onConfirm: () -> Unit) {
    SheetHead(leading = { Tile(XIcons.undo, Tone.RISK, size = 52.dp, iconSize = 26.dp) }, title = "撤回全部 $count 项", sub = "此操作会清空修改记录")
    Para(null) { ParaText("隐藏设置、应用后台与预装组件将恢复至修改前的状态。") }
    Row(Modifier.padding(top = 18.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SecondaryPill("取消", Modifier.weight(1f), bg = Ink.surface2, onClick = onCancel)
        SecondaryPill("全部撤回", Modifier.weight(1f), danger = true, bg = Ink.surface2, onClick = onConfirm)
    }
}

/** Shown once on first launch: what the app never touches, and the one step from other guides that wipes Secure Folder. */
@Composable
fun NoticeSheet(onClose: () -> Unit) {
    SheetHead(leading = { Tile(XIcons.shield, Tone.OK, size = 52.dp, iconSize = 26.dp) }, title = "使用前请看", sub = "只显示这一次")
    NoticeLine(XIcons.lock, "不 Root、不解锁，不会熔断 Knox。")
    NoticeLine(XIcons.undo, "预装组件只停用、不卸载。每项修改都记在修改记录里，随时可以撤回。")
    NoticeLine(XIcons.folder, "不碰安全文件夹和应用分身。星调只调整主空间，安全文件夹和 Knox 的核心组件不在可停用范围。")
    NoticeLine(XIcons.warning, "不要按其他教程激活 Dhizuku 或“设备所有者”。在三星手机上，这一步要先删除安全文件夹，里面的内容会全部丢失。星调用不到这类权限。", Tone.RISK)
    NoticeLine(XIcons.history, "系统大版本更新前，建议先在修改记录里全部撤回，更新后再重新调整。")
    PrimaryPill("知道了", Modifier.padding(top = 20.dp).fillMaxWidth(), onClick = onClose)
}

@Composable
private fun NoticeLine(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, tone: Tone? = null) {
    Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Tile(icon, tone, size = 32.dp, iconSize = 16.dp)
        Text(text, fontSize = 14.5.sp, lineHeight = 22.sp, color = if (tone == Tone.RISK) Tone.RISK.ink else Ink.ink, modifier = Modifier.weight(1f))
    }
}
