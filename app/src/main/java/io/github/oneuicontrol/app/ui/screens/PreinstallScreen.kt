package io.github.oneuicontrol.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.oneuicontrol.app.data.DebloatCatalog
import io.github.oneuicontrol.app.data.DebloatTier
import io.github.oneuicontrol.app.data.DebloatUiState
import io.github.oneuicontrol.app.data.PackageLiveState
import io.github.oneuicontrol.app.data.PreCategory
import io.github.oneuicontrol.app.data.SReminderPurifyState
import io.github.oneuicontrol.app.ui.components.BodyPadding
import io.github.oneuicontrol.app.ui.components.Para
import io.github.oneuicontrol.app.ui.components.ParaText
import io.github.oneuicontrol.app.ui.components.PrimaryPill
import io.github.oneuicontrol.app.ui.components.RowSub
import io.github.oneuicontrol.app.ui.components.RowTitle
import io.github.oneuicontrol.app.ui.components.ScreenHead
import io.github.oneuicontrol.app.ui.components.SecondaryPill
import io.github.oneuicontrol.app.ui.components.SectionLabel
import io.github.oneuicontrol.app.ui.components.SegButton
import io.github.oneuicontrol.app.ui.components.SheetHead
import io.github.oneuicontrol.app.ui.components.TextAction
import io.github.oneuicontrol.app.ui.components.Ticks
import io.github.oneuicontrol.app.ui.components.Tile
import io.github.oneuicontrol.app.ui.components.XCard
import io.github.oneuicontrol.app.ui.components.XIcons
import io.github.oneuicontrol.app.ui.components.XRow
import io.github.oneuicontrol.app.ui.components.cardSlice
import io.github.oneuicontrol.app.ui.components.tone
import io.github.oneuicontrol.app.ui.theme.Ink
import io.github.oneuicontrol.app.ui.theme.Tone

@Composable
fun PreinstallScreen(
    items: List<DebloatUiState>,
    filter: PreCategory,
    sr: SReminderPurifyState?,
    busy: Set<String>,
    logCount: Int,
    onLog: () -> Unit,
    onFilter: (PreCategory) -> Unit,
    onStop: (DebloatUiState) -> Unit,
    onConfirmStop: (DebloatUiState) -> Unit,
    onRestore: (DebloatUiState) -> Unit,
    onLocked: (DebloatUiState) -> Unit,
    onStopAll: (PreCategory) -> Unit,
    onSReminder: (Boolean) -> Unit
) {
    val list = rememberLazyListState()
    val scrolled by remember { derivedStateOf { list.firstVisibleItemIndex > 0 } }
    val present = items.filter { it.isPresent }
    val shown = present.filter { it.spec.category == filter }
    val running = shown.filter { it.isActive }
    val safeRunning = running.count { it.spec.tier == DebloatTier.SAFE_CLEAN }
    val safeShown = shown.any { it.spec.tier == DebloatTier.SAFE_CLEAN }

    Column {
        TopBar("预装组件", scrolled, logCount, onLog)
        LazyColumn(state = list, contentPadding = BodyPadding) {
            item {
                ScreenHead("预装组件", "共 ${present.size} 项，已停用 ${present.count { it.isCleaned }} 项") {
                    Ticks(present.sortedBy { it.spec.category.ordinal }.map { it.spec.category.tone().graphic to it.isCleaned })
                }
            }
            item {
                Row(
                    Modifier.padding(top = 10.dp).fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PreCategory.entries.forEach { c ->
                        SegButton(c.title, present.count { it.spec.category == c }, XIcons.category(c), c.tone(), filter == c) { onFilter(c) }
                    }
                }
            }
            if (filter == PreCategory.REPORT) {
                if (sr?.isInstalledActive == true) {
                    item { SectionLabel("专项处理") }
                    item {
                        XCard {
                            run {
                                val on = sr.isLocked
                                SpecialRow(
                                    first = true, icon = XIcons.mic, on = on, title = "生活助手仅保留通话录音",
                                    sub = if (on) "定位、剪贴板等 ${sr.totalOps} 项权限已收回，通话录音不受影响" else "定位、剪贴板、短信等 ${sr.totalOps} 项权限处于开启状态",
                                    action = if (on) "恢复" else "收回", enabled = DebloatCatalog.SREMINDER_KEY !in busy
                                ) { onSReminder(!on) }
                            }
                        }
                    }
                }
            }
            item {
                when (filter) {
                    PreCategory.CORE -> SectionLabel("停用后会导致系统功能异常，已锁定")
                    PreCategory.DEPENDS -> SectionLabel("停用前需确认未使用相关功能")
                    else -> SectionLabel(if (running.isEmpty()) "此类组件均已停用" else "${running.size} 项运行中") {
                        if (safeShown) TextAction(if (safeRunning > 0) "全部停用" else "调整") { onStopAll(filter) }
                    }
                }
            }
            item { Box(Modifier.height(6.dp)) }
            itemsIndexed(shown, key = { _, it -> it.spec.packageName }) { i, item ->
                Box(Modifier.cardSlice(i == 0, i == shown.lastIndex)) {
                    PreRow(item, i == 0, DebloatCatalog.targetKey(item.spec.packageName) !in busy, onStop, onConfirmStop, onRestore, onLocked)
                }
            }
        }
    }
}

@Composable
private fun PreRow(
    item: DebloatUiState,
    first: Boolean,
    enabled: Boolean,
    onStop: (DebloatUiState) -> Unit,
    onConfirmStop: (DebloatUiState) -> Unit,
    onRestore: (DebloatUiState) -> Unit,
    onLocked: (DebloatUiState) -> Unit
) {
    val spec = item.spec
    val locked = spec.tier == DebloatTier.REDLINE && item.isActive
    XRow(
        first = first,
        onClick = if (locked) ({ onLocked(item) }) else null,
        leading = { Tile(XIcons.category(spec.category), if (item.isActive) spec.category.tone() else null) },
        trailing = {
            when {
                locked -> Icon(XIcons.lock, "已锁定", tint = Tone.RISK.ink, modifier = Modifier.size(20.dp))
                item.isActive -> TextAction("停用", enabled = enabled) { if (spec.needsConfirm) onConfirmStop(item) else onStop(item) }
                else -> TextAction("恢复", quiet = true, enabled = enabled) { onRestore(item) }
            }
        }
    ) {
        RowTitle(spec.title)
        if (item.isCleaned) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                Icon(XIcons.check, null, tint = Tone.OK.ink, modifier = Modifier.size(14.dp))
                Text(
                    if (item.liveState == PackageLiveState.UNINSTALLED_RECOVERABLE) "已移除" else "已停用",
                    fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Tone.OK.ink,
                    modifier = Modifier.padding(start = 3.dp, end = 6.dp)
                )
                Text(spec.shortDesc, fontSize = 13.5.sp, color = Ink.ink2, maxLines = 1)
            }
        } else {
            RowSub(spec.shortDesc, maxLines = 2)
        }
    }
}

@Composable
private fun SpecialRow(first: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector, on: Boolean, title: String, sub: String, action: String, enabled: Boolean, onClick: () -> Unit) {
    XRow(first = first, leading = { Tile(icon, if (on) Tone.OK else Tone.WARN) }, trailing = {
        TextAction(action, quiet = on, enabled = enabled, onClick = onClick)
    }) {
        RowTitle(title)
        RowSub(sub, maxLines = 3)
    }
}

@Composable
fun PreConfirmSheet(item: DebloatUiState, onCancel: () -> Unit, onStop: () -> Unit) {
    SheetHead(leading = { Tile(XIcons.category(item.spec.category), item.spec.category.tone(), size = 52.dp, iconSize = 26.dp) }, title = "停用${item.spec.title}", sub = item.spec.shortDesc)
    Para("停用前请确认") { ParaText("${item.spec.impactDesc}。如不确定，建议暂不停用；停用后也可在修改记录中撤回。") }
    Row(Modifier.padding(top = 18.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SecondaryPill("暂不停用", Modifier.weight(1f), bg = Ink.surface2, onClick = onCancel)
        PrimaryPill("停用", Modifier.weight(1f), onClick = onStop)
    }
}

@Composable
fun PreLockedSheet(item: DebloatUiState, onClose: () -> Unit) {
    SheetHead(leading = { Tile(XIcons.lock, Tone.RISK, size = 52.dp, iconSize = 26.dp) }, title = item.spec.title, sub = "系统核心，已锁定")
    Para("锁定原因") { ParaText(item.spec.impactDesc) }
    Row(Modifier.padding(top = 18.dp).fillMaxWidth()) {
        SecondaryPill("关闭", Modifier.weight(1f), bg = Ink.surface2, onClick = onClose)
    }
}
