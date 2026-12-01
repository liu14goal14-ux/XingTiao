package io.github.oneuicontrol.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.oneuicontrol.app.data.AppAdviceTier
import io.github.oneuicontrol.app.data.BackgroundPolicyMode
import io.github.oneuicontrol.app.data.ManagedAppUi
import io.github.oneuicontrol.app.ui.AppFilter
import io.github.oneuicontrol.app.ui.components.AppIcon
import io.github.oneuicontrol.app.ui.components.BodyPadding
import io.github.oneuicontrol.app.ui.components.Chevron
import io.github.oneuicontrol.app.ui.components.EmptyCard
import io.github.oneuicontrol.app.ui.components.Para
import io.github.oneuicontrol.app.ui.components.ParaText
import io.github.oneuicontrol.app.ui.components.PrimaryPill
import io.github.oneuicontrol.app.ui.components.RowSub
import io.github.oneuicontrol.app.ui.components.RowTitle
import io.github.oneuicontrol.app.ui.components.ScreenHead
import io.github.oneuicontrol.app.ui.components.SegButton
import io.github.oneuicontrol.app.ui.components.SheetHead
import io.github.oneuicontrol.app.ui.components.StatusChip
import io.github.oneuicontrol.app.ui.components.Tile
import io.github.oneuicontrol.app.ui.components.XIcons
import io.github.oneuicontrol.app.ui.components.XRow
import io.github.oneuicontrol.app.ui.components.cardSlice
import io.github.oneuicontrol.app.ui.components.tone
import io.github.oneuicontrol.app.ui.theme.Ink
import io.github.oneuicontrol.app.ui.theme.LocalAccent
import io.github.oneuicontrol.app.ui.theme.Tone

private val CAPS = listOf("后台运行", "后台联网", "免受休眠")
private fun BackgroundPolicyMode.caps() = when (this) {
    BackgroundPolicyMode.KEEP_ALIVE -> listOf(true, true, true)
    BackgroundPolicyMode.DEFAULT -> listOf(true, true, false)
    BackgroundPolicyMode.STRICT_LOCK -> listOf(false, false, false)
}

@Composable
fun AppsScreen(
    apps: List<ManagedAppUi>,
    filter: AppFilter,
    search: String,
    logCount: Int,
    onLog: () -> Unit,
    onFilter: (AppFilter) -> Unit,
    onSearch: (String) -> Unit,
    onOpen: (ManagedAppUi) -> Unit,
    onApplyAll: () -> Unit
) {
    val list = rememberLazyListState()
    val scrolled by remember { derivedStateOf { list.firstVisibleItemIndex > 0 } }
    val pending = apps.count { it.needsChange }
    val count = { m: BackgroundPolicyMode -> apps.count { it.policyMode == m } }
    val q = search.trim()
    val shown = when {
        q.isNotEmpty() -> apps.filter { it.appLabel.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true) }
        filter == AppFilter.REC -> apps.filter { it.needsChange }
        filter == AppFilter.ALL -> apps
        filter == AppFilter.STRICT -> apps.filter { it.policyMode == BackgroundPolicyMode.STRICT_LOCK }
        filter == AppFilter.KEEP -> apps.filter { it.policyMode == BackgroundPolicyMode.KEEP_ALIVE }
        else -> apps.filter { it.policyMode == BackgroundPolicyMode.DEFAULT }
    }

    Column {
        TopBar("应用后台", scrolled, logCount, onLog)
        LazyColumn(state = list, contentPadding = BodyPadding) {
            item {
                ScreenHead("应用后台", if (pending > 0) "常用应用 ${apps.size} 个，$pending 个建议调整" else "常用应用 ${apps.size} 个，均已按建议设置") {
                    DistBar(listOf(
                        BackgroundPolicyMode.STRICT_LOCK to count(BackgroundPolicyMode.STRICT_LOCK),
                        BackgroundPolicyMode.DEFAULT to count(BackgroundPolicyMode.DEFAULT),
                        BackgroundPolicyMode.KEEP_ALIVE to count(BackgroundPolicyMode.KEEP_ALIVE)
                    ))
                }
            }
            item { SearchField(search, onSearch, Modifier.padding(top = 10.dp)) }
            if (q.isEmpty()) item {
                Row(
                    Modifier
                        .padding(top = 10.dp)
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SegButton(AppFilter.REC.title, pending, XIcons.spark, Tone.WARN, filter == AppFilter.REC) { onFilter(AppFilter.REC) }
                    SegButton(AppFilter.ALL.title, apps.size, XIcons.grid, null, filter == AppFilter.ALL) { onFilter(AppFilter.ALL) }
                    SegButton(AppFilter.STRICT.title, count(BackgroundPolicyMode.STRICT_LOCK), XIcons.mode(BackgroundPolicyMode.STRICT_LOCK), Tone.STRICT, filter == AppFilter.STRICT) { onFilter(AppFilter.STRICT) }
                    SegButton(AppFilter.KEEP.title, count(BackgroundPolicyMode.KEEP_ALIVE), XIcons.mode(BackgroundPolicyMode.KEEP_ALIVE), Tone.INFO, filter == AppFilter.KEEP) { onFilter(AppFilter.KEEP) }
                    SegButton(AppFilter.DEFAULT.title, count(BackgroundPolicyMode.DEFAULT), XIcons.mode(BackgroundPolicyMode.DEFAULT), Tone.IDLE, filter == AppFilter.DEFAULT) { onFilter(AppFilter.DEFAULT) }
                }
            }
            if (q.isEmpty() && filter == AppFilter.REC && pending > 0) item {
                Row(
                    Modifier
                        .padding(top = 10.dp)
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(Tone.WARN.soft)
                        .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Tile(XIcons.spark, Tone.WARN, size = 38.dp, bg = Ink.surface)
                    Text("$pending 个应用建议调整", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink.ink, modifier = Modifier.weight(1f))
                    PrimaryPill("全部应用", onClick = onApplyAll)
                }
            }
            item { Box(Modifier.height(10.dp)) }
            if (shown.isEmpty()) item {
                EmptyCard(
                    if (q.isNotEmpty()) XIcons.search else XIcons.check,
                    when {
                        q.isNotEmpty() -> "未找到“$q”。"
                        filter == AppFilter.REC -> "暂无需要调整的应用。新安装的应用会在此列出。"
                        else -> "此类别暂无应用。"
                    }
                )
            }
            itemsIndexed(shown, key = { _, a -> a.packageName }) { i, app ->
                Box(Modifier.cardSlice(i == 0, i == shown.lastIndex)) {
                    AppRow(app, i == 0) { onOpen(app) }
                }
            }
        }
    }
}

@Composable
private fun AppRow(app: ManagedAppUi, first: Boolean, onClick: () -> Unit) {
    XRow(first = first, onClick = onClick, leading = { AppIcon(app.icon, app.appLabel) }, trailing = {
        StatusChip(app.policyMode.label, app.policyMode.tone(), XIcons.mode(app.policyMode))
        Chevron()
    }) {
        RowTitle(app.appLabel)
        when {
            app.needsChange && app.systemPartialRestricted -> RowSub("系统已设为受限，但后台仍可联网", Tone.WARN.ink, bold = true)
            app.needsChange -> RowSub("建议设为${(app.recommended ?: BackgroundPolicyMode.DEFAULT).label}", Tone.WARN.ink, bold = true)
            app.systemPartialRestricted -> RowSub("系统已设为受限，但后台仍可联网")
            app.recentMah >= 0.5 -> RowSub("拔下电源后 ${formatMah(app.recentMah)} mAh")
            else -> RowSub(app.adviceDesc, maxLines = 2)
        }
    }
}

@Composable
private fun DistBar(parts: List<Pair<BackgroundPolicyMode, Int>>) {
    Row(Modifier.padding(top = 14.dp).fillMaxWidth().height(10.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        parts.filter { it.second > 0 }.forEach { (m, n) ->
            Box(Modifier.weight(n.toFloat()).fillMaxHeight().clip(CircleShape).background(m.tone().graphic))
        }
    }
    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        parts.forEach { (m, n) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(m.tone().graphic))
                Text("${m.label} $n", fontSize = 12.sp, color = Ink.ink2)
            }
        }
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val accent = LocalAccent.current
    Row(
        modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Ink.surface)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(XIcons.search, null, tint = Ink.ink3, modifier = Modifier.size(20.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text("搜索应用", fontSize = 15.sp, color = Ink.ink3)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(fontSize = 15.sp, color = Ink.ink),
                cursorBrush = SolidColor(accent.main),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (value.isNotEmpty()) {
            Icon(XIcons.x, "清除", tint = Ink.ink3, modifier = Modifier.size(20.dp).clickable { onChange("") })
        }
    }
}

/** Sheet body for one app: advice, the three modes as cards, and what each one allows. */
@Composable
fun AppSheet(app: ManagedAppUi, busy: Boolean, onMode: (BackgroundPolicyMode) -> Unit) {
    SheetHead(
        leading = { AppIcon(app.icon, app.appLabel, 52.dp) },
        title = app.appLabel,
        sub = if (app.recentMah >= 0.5) "拔下电源后耗电 ${formatMah(app.recentMah)} mAh" else "拔下电源后耗电不足 1 mAh"
    )
    Para(null) {
        val rec = app.recommended
        if (app.needsChange && rec != null) {
            Text("建议设为${rec.label}。", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Tone.WARN.ink)
        }
        ParaText(app.adviceDesc)
        if (app.inSystemWhitelist) {
            Text("系统固定保留后台的应用，限制后会被系统自动恢复，档位不能更改。", fontSize = 13.5.sp, lineHeight = 20.sp, color = Ink.ink2, modifier = Modifier.padding(top = 4.dp))
        }
        if (app.systemPartialRestricted) {
            Text("系统电池设置中已设为“受限”：后台运行已关闭，后台联网仍开启。", fontSize = 13.5.sp, lineHeight = 20.sp, color = Ink.ink2, modifier = Modifier.padding(top = 4.dp))
        }
    }
    val modes = BackgroundPolicyMode.entries
    Row(Modifier.padding(top = 16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        modes.forEach { m ->
            val sel = app.policyMode == m && !app.systemPartialRestricted
            val tone = m.tone()
            Column(
                Modifier
                    .weight(1f)
                    .heightIn(min = 96.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (sel) tone.soft else Ink.surface2)
                    .then(if (sel) Modifier.border(2.dp, tone.graphic, RoundedCornerShape(18.dp)) else Modifier)
                    .clickable(enabled = !busy && !app.inSystemWhitelist) { onMode(m) }
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Icon(XIcons.mode(m), null, tint = tone.ink, modifier = Modifier.size(22.dp))
                    Box(Modifier.weight(1f))
                    if (app.recommended == m && app.adviceTier != AppAdviceTier.CAUTION) {
                        Text("建议", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Tone.OK.ink)
                    }
                }
                Text(m.label, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (sel) tone.ink else Ink.ink)
            }
        }
    }
    val selIdx = if (app.systemPartialRestricted) -1 else modes.indexOf(app.policyMode)
    Column(
        Modifier
            .padding(top = 14.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Ink.surface2)
            .padding(horizontal = 14.dp, vertical = 4.dp)
    ) {
        MatrixRow("效果对照", modes.map { it.label }, selIdx, header = true, first = true)
        CAPS.forEachIndexed { r, cap -> MatrixRow(cap, modes.map { if (it.caps()[r]) "y" else "n" }, selIdx, header = false, first = false) }
    }
    val desc = if (app.systemPartialRestricted) "当前为系统“受限”状态，选择任一方式后由星调接管。" else app.policyMode.desc
    Text(desc, fontSize = 13.5.sp, lineHeight = 20.sp, color = Ink.ink2, modifier = Modifier.padding(top = 14.dp))
}

@Composable
private fun MatrixRow(label: String, cells: List<String>, sel: Int, header: Boolean, first: Boolean) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 38.dp)
            .drawBehind { if (!first) drawLine(Ink.line, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = if (header) 12.sp else 13.5.sp, color = if (header) Ink.ink2 else Ink.ink, modifier = Modifier.weight(1f))
        cells.forEachIndexed { i, c ->
            Box(Modifier.size(width = 60.dp, height = 38.dp).alpha(if (header || i == sel) 1f else 0.35f), contentAlignment = Alignment.Center) {
                if (header) {
                    Text(c, fontSize = 11.5.sp, textAlign = TextAlign.Center, color = if (i == sel) Ink.ink else Ink.ink3, fontWeight = if (i == sel) FontWeight.Bold else FontWeight.Normal)
                } else {
                    val yes = c == "y"
                    Icon(if (yes) XIcons.check else XIcons.x, null, tint = if (yes) Tone.OK.ink else Tone.RISK.ink, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
