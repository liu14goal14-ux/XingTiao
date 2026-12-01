package io.github.oneuicontrol.app.ui.components

import android.graphics.drawable.Drawable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import io.github.oneuicontrol.app.ui.theme.Ink
import io.github.oneuicontrol.app.ui.theme.LocalAccent
import io.github.oneuicontrol.app.ui.theme.Tone

val CardShape = RoundedCornerShape(26.dp)
val Mono = FontFamily.Monospace

@Composable
fun XCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(Ink.surface),
        content = content
    )
}

@Composable
fun ScreenHead(title: String, sub: String, extra: @Composable ColumnScope.() -> Unit = {}) {
    // Sits inside a list padded 14dp, so 8dp more lines it up 22dp from the screen edge.
    Column(Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 6.dp)) {
        Text(title, fontSize = 30.sp, fontWeight = FontWeight.Bold, lineHeight = 36.sp, letterSpacing = (-0.4).sp, color = Ink.ink)
        Text(sub, fontSize = 13.5.sp, color = Ink.ink2, modifier = Modifier.padding(top = 6.dp))
        extra()
    }
}

@Composable
fun SectionLabel(text: String, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 30.dp)
            .padding(start = 12.dp, end = 12.dp, top = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text, fontSize = 13.5.sp, color = Ink.ink2, modifier = Modifier.weight(1f))
        trailing()
    }
}

/** A list row; [first] rows draw no divider. The divider starts after the 40dp leading slot. */
@Composable
fun XRow(
    first: Boolean,
    onClick: (() -> Unit)? = null,
    leading: @Composable () -> Unit = {},
    dividerInset: Dp = 72.dp,
    trailing: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .drawBehind {
                if (!first) drawLine(Ink.line, Offset(dividerInset.toPx(), 0f), Offset(size.width - 18.dp.toPx(), 0f), 1.dp.toPx())
            }
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        leading()
        Column(Modifier.weight(1f), content = content)
        trailing()
    }
}

@Composable
fun RowTitle(text: String, chip: (@Composable () -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 21.sp, color = Ink.ink, modifier = Modifier.weight(1f, fill = false))
        if (chip != null) {
            Spacer(Modifier.width(8.dp))
            chip()
        }
    }
}

@Composable
fun RowSub(text: String, color: Color = Ink.ink2, bold: Boolean = false, maxLines: Int = 3) {
    Text(
        text,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        color = color,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 2.dp)
    )
}

@Composable
fun Chevron() {
    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Ink.ink3, modifier = Modifier.size(20.dp))
}

/** Icon tile: neutral grey, or [tone] when the item carries a status. */
@Composable
fun Tile(icon: ImageVector, tone: Tone? = null, size: Dp = 40.dp, iconSize: Dp = 20.dp, bg: Color? = null) {
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(if (size > 44.dp) 16.dp else 12.dp))
            .background(bg ?: tone?.soft ?: Ink.surface2),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = tone?.ink ?: Ink.ink2, modifier = Modifier.size(iconSize))
    }
}

@Composable
fun StatusChip(text: String, tone: Tone?, icon: ImageVector? = null, small: Boolean = false) {
    Row(
        Modifier
            .height(if (small) 20.dp else 26.dp)
            .clip(RoundedCornerShape(if (small) 6.dp else 9.dp))
            .background(tone?.soft ?: Ink.surface2)
            .padding(start = if (small) 7.dp else 8.dp, end = if (small) 7.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) Icon(icon, null, tint = tone?.ink ?: Ink.ink2, modifier = Modifier.size(15.dp))
        Text(text, fontSize = if (small) 12.sp else 13.5.sp, fontWeight = FontWeight.SemiBold, color = tone?.ink ?: Ink.ink2, maxLines = 1)
    }
}

/** Completion ring: amber while anything is left, green when done. */
@Composable
fun Ring(done: Int, total: Int, icon: ImageVector) {
    val p = if (total > 0) done.toFloat() / total else 1f
    val tone = if (p >= 1f) Tone.OK else Tone.WARN
    val sweep by animateFloatAsState(p, tween(900), label = "ring")
    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(44.dp)) {
            val w = 4.dp.toPx()
            val inset = w / 2 + 2.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            drawArc(Ink.surface2, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(w))
            drawArc(tone.graphic, -90f, 360f * sweep, false, Offset(inset, inset), arcSize, style = Stroke(w, cap = StrokeCap.Round))
        }
        Icon(icon, null, tint = tone.ink, modifier = Modifier.size(18.dp))
    }
}

@Composable
fun Fraction(done: Int, total: Int) {
    Text(
        AnnotatedString.Builder().apply {
            append("$done")
            pushStyle(androidx.compose.ui.text.SpanStyle(color = Ink.ink3, fontWeight = FontWeight.Normal))
            append("/$total")
            pop()
        }.toAnnotatedString(),
        fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink.ink
    )
}

/** One tick per item: solid when done, faint when not. */
@Composable
fun Ticks(items: List<Pair<Color, Boolean>>) {
    val gap = when { items.size > 48 -> 1.dp; items.size > 20 -> 2.dp; else -> 4.dp }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(gap)) {
        items.forEach { (c, on) ->
            Box(
                Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(if (on) c else c.copy(alpha = 0.28f).compositeOverPaper())
            )
        }
    }
}

private fun Color.compositeOverPaper(): Color {
    val a = alpha
    return Color(
        red = red * a + Ink.paper.red * (1 - a),
        green = green * a + Ink.paper.green * (1 - a),
        blue = blue * a + Ink.paper.blue * (1 - a)
    )
}

@Composable
fun SegButton(label: String, count: Int, icon: ImageVector, tone: Tone?, selected: Boolean, onClick: () -> Unit) {
    val fg = if (selected) tone?.ink ?: Ink.paper else Ink.ink2
    Row(
        Modifier
            .height(38.dp)
            .clip(CircleShape)
            .background(if (selected) tone?.soft ?: Ink.ink else Ink.surface)
            .then(if (selected) Modifier.border(1.5.dp, tone?.graphic ?: Ink.ink, CircleShape) else Modifier)
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, null, tint = tone?.ink ?: fg, modifier = Modifier.size(16.dp))
        Text(label, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = fg)
        Text("$count", fontSize = 13.5.sp, color = fg.copy(alpha = 0.7f))
    }
}

@Composable
fun XSwitch(checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val accent = LocalAccent.current
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedTrackColor = accent.main,
            checkedThumbColor = Color.White,
            checkedBorderColor = accent.main,
            uncheckedTrackColor = Ink.surface2,
            uncheckedThumbColor = Color.White,
            uncheckedBorderColor = Ink.line,
            // While a change is running the switch is disabled; it keeps its look so it does not flash grey.
            disabledCheckedTrackColor = accent.main,
            disabledCheckedThumbColor = Color.White,
            disabledCheckedBorderColor = accent.main,
            disabledUncheckedTrackColor = Ink.surface2,
            disabledUncheckedThumbColor = Color.White,
            disabledUncheckedBorderColor = Ink.line
        )
    )
}

@Composable
fun TextAction(text: String, quiet: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    val accent = LocalAccent.current
    Text(
        text,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = (if (quiet) Ink.ink2 else accent.ink).copy(alpha = if (enabled) 1f else 0.5f),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp)
    )
}

@Composable
fun PrimaryPill(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val accent = LocalAccent.current
    Box(
        modifier
            .height(42.dp)
            .clip(CircleShape)
            .background(accent.main)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
    }
}

@Composable
fun SecondaryPill(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, danger: Boolean = false, bg: Color = Ink.surface, onClick: () -> Unit) {
    val fg = if (danger) Tone.RISK.ink else Ink.ink
    Row(
        modifier
            .height(44.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = fg)
    }
}

/** Real app icon from the package manager; a letter tile when there is none. */
@Composable
fun AppIcon(drawable: Drawable?, label: String, size: Dp = 40.dp) {
    val bmp = remember(drawable) { drawable?.let { runCatching { it.toBitmap(128, 128).asImageBitmap() }.getOrNull() } }
    if (bmp != null) {
        Image(bmp, null, Modifier.size(size))
    } else {
        Box(
            Modifier.size(size).clip(RoundedCornerShape(size * 0.3f)).background(Ink.surface2),
            contentAlignment = Alignment.Center
        ) {
            Text(label.take(1), fontSize = (size.value * 0.4f).sp, fontWeight = FontWeight.Bold, color = Ink.ink2)
        }
    }
}

/** Average colour of an icon's opaque pixels, for the battery bar segments. */
fun iconColor(drawable: Drawable?): Color {
    val bmp = drawable?.let { runCatching { it.toBitmap(12, 12) }.getOrNull() } ?: return Color(0xFFD9D6D3)
    var r = 0L; var g = 0L; var b = 0L; var n = 0L
    for (x in 0 until bmp.width) for (y in 0 until bmp.height) {
        val p = bmp.getPixel(x, y)
        if ((p ushr 24) < 200) continue
        val pr = (p shr 16) and 0xFF; val pg = (p shr 8) and 0xFF; val pb = p and 0xFF
        if (pr > 235 && pg > 235 && pb > 235) continue // skip white backgrounds
        r += pr; g += pg; b += pb; n++
    }
    return if (n == 0L) Color(0xFFD9D6D3) else Color((r / n).toInt(), (g / n).toInt(), (b / n).toInt())
}

@Composable
fun SheetHead(leading: @Composable () -> Unit, title: String, sub: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        leading()
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 27.sp, color = Ink.ink)
            Text(sub, fontSize = 13.5.sp, color = Ink.ink2, modifier = Modifier.padding(top = 3.dp))
        }
    }
}

@Composable
fun Para(heading: String?, body: @Composable () -> Unit) {
    Column(Modifier.padding(top = 14.dp)) {
        if (heading != null) Text(heading, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Ink.ink2)
        Spacer(Modifier.height(3.dp))
        body()
    }
}

@Composable
fun ParaText(text: String, color: Color = Ink.ink) {
    Text(text, fontSize = 15.sp, lineHeight = 24.sp, color = color)
}

@Composable
fun EmptyCard(icon: ImageVector, text: String) {
    XCard {
        Row(Modifier.padding(horizontal = 22.dp, vertical = 26.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon(icon, null, tint = Ink.ink3, modifier = Modifier.size(22.dp).padding(top = 2.dp))
            Text(text, fontSize = 15.sp, lineHeight = 24.sp, color = Ink.ink2)
        }
    }
}

val BodyPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 24.dp)

/** One row of a card that is split across lazy items: rounded only at the card's ends. */
fun Modifier.cardSlice(first: Boolean, last: Boolean): Modifier = this
    .fillMaxWidth()
    .clip(
        RoundedCornerShape(
            topStart = if (first) 26.dp else 0.dp, topEnd = if (first) 26.dp else 0.dp,
            bottomStart = if (last) 26.dp else 0.dp, bottomEnd = if (last) 26.dp else 0.dp
        )
    )
    .background(Ink.surface)
