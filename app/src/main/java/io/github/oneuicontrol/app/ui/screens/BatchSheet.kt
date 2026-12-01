package io.github.oneuicontrol.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.oneuicontrol.app.ui.components.PrimaryPill
import io.github.oneuicontrol.app.ui.components.SecondaryPill
import io.github.oneuicontrol.app.ui.components.SheetHead
import io.github.oneuicontrol.app.ui.components.Tile
import io.github.oneuicontrol.app.ui.components.XIcons
import io.github.oneuicontrol.app.ui.theme.Ink
import io.github.oneuicontrol.app.ui.theme.LocalAccent
import io.github.oneuicontrol.app.ui.theme.Tone

/** One line of a batch: [preset] is whether it starts ticked. */
class BatchItem(val id: String, val title: String, val sub: String, val preset: Boolean, val icon: @Composable () -> Unit)

/** Lists what a batch would change, so nothing runs before the user has seen it and can untick lines. */
@Composable
/** [allowEmpty]: confirming with nothing ticked is a choice too, e.g. when the ticks show what is applied now. */
fun BatchSheet(title: String, sub: String, action: String, items: List<BatchItem>, allowEmpty: Boolean = false, onCancel: () -> Unit, onConfirm: (Set<String>) -> Unit) {
    var picked by remember(items) { mutableStateOf(items.filter { it.preset }.map { it.id }.toSet()) }
    val accent = LocalAccent.current
    SheetHead(leading = { Tile(XIcons.check, Tone.INFO, size = 52.dp, iconSize = 26.dp) }, title = title, sub = sub)
    LazyColumn(Modifier.padding(top = 10.dp).heightIn(max = 380.dp)) {
        items(items, key = { it.id }) { item ->
            val on = item.id in picked
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { picked = if (on) picked - item.id else picked + item.id }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item.icon()
                Column(Modifier.weight(1f).padding(start = 12.dp, end = 8.dp)) {
                    Text(item.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink.ink, maxLines = 1)
                    Text(item.sub, fontSize = 13.sp, color = Ink.ink2, maxLines = 2)
                }
                Checkbox(
                    checked = on, onCheckedChange = null,
                    colors = CheckboxDefaults.colors(checkedColor = accent.main, uncheckedColor = Ink.ink3)
                )
            }
        }
    }
    Row(Modifier.padding(top = 14.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SecondaryPill("取消", Modifier.weight(1f), bg = Ink.surface2, onClick = onCancel)
        PrimaryPill(if (picked.isEmpty() && allowEmpty) "全部恢复" else "$action ${picked.size} 项", Modifier.weight(1f)) { if (picked.isEmpty() && !allowEmpty) onCancel() else onConfirm(picked) }
    }
}
