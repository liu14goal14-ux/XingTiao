package io.github.oneuicontrol.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.oneuicontrol.app.shizuku.ShizukuStatus
import io.github.oneuicontrol.app.ui.components.PrimaryPill
import io.github.oneuicontrol.app.ui.components.Tile
import io.github.oneuicontrol.app.ui.components.XCard
import io.github.oneuicontrol.app.ui.components.XIcons
import io.github.oneuicontrol.app.ui.theme.Ink
import io.github.oneuicontrol.app.ui.theme.LocalAccent
import io.github.oneuicontrol.app.ui.theme.Tone

/** 52dp bar: the wordmark on the overview, elsewhere the page title once the head scrolls away. */
@Composable
fun TopBar(title: String?, scrolled: Boolean, logCount: Int, onLog: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(Ink.paper)
            .padding(start = 22.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f)) {
            if (title == null) {
                Wordmark()
            } else {
                val a by animateFloatAsState(if (scrolled) 1f else 0f, label = "title")
                Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink.ink, modifier = Modifier.alpha(a))
            }
        }
        Row(
            Modifier
                .height(34.dp)
                .clip(CircleShape)
                .background(Ink.surface)
                .clickable(onClick = onLog)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(XIcons.history, null, tint = Ink.ink2, modifier = Modifier.size(17.dp))
            Text(if (logCount > 0) "已修改 $logCount 项" else "修改记录", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Ink.ink)
        }
    }
}

@Composable
private fun Wordmark() {
    val accent = LocalAccent.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(accent.main),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(20.dp)) {
                val w = size.width
                val h = size.height
                val pillW = w * 0.86f
                val pillH = h * 0.52f
                val px = (w - pillW) / 2f
                val py = (h - pillH) / 2f
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.28f),
                    topLeft = Offset(px, py),
                    size = Size(pillW, pillH),
                    cornerRadius = CornerRadius(pillH / 2f, pillH / 2f)
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.45f),
                    topLeft = Offset(px, py),
                    size = Size(pillW, pillH),
                    cornerRadius = CornerRadius(pillH / 2f, pillH / 2f),
                    style = Stroke(width = 0.8.dp.toPx())
                )
                val cx = px + pillW - pillH / 2f
                val cy = py + pillH / 2f
                val r = pillH * 0.37f
                drawCircle(color = Color.White, radius = r, center = Offset(cx, cy))
                val sr = r * 0.62f
                val waist = sr * 0.22f
                val star = Path().apply {
                    moveTo(cx, cy - sr)
                    cubicTo(cx + waist * 0.35f, cy - waist, cx + waist, cy - waist * 0.35f, cx + sr, cy)
                    cubicTo(cx + waist, cy + waist * 0.35f, cx + waist * 0.35f, cy + waist, cx, cy + sr)
                    cubicTo(cx - waist * 0.35f, cy + waist, cx - waist, cy + waist * 0.35f, cx - sr, cy)
                    cubicTo(cx - waist, cy - waist * 0.35f, cx - waist * 0.35f, cy - waist, cx, cy - sr)
                    close()
                }
                drawPath(star, color = accent.main)
            }
        }
        Spacer(Modifier.width(8.dp))
        Text("星调", fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp, color = Ink.ink)
    }
}

// Android 17 is API 37. The last official Shizuku release predates it; the thedjchi fork added support.
private val SHIZUKU_HINT = if (android.os.Build.VERSION.SDK_INT >= 37) "\nAndroid 17 上官方版可能无法启动，可改装 thedjchi 维护的分支版。" else ""

/** Shown in place of the data while Shizuku is not usable. */
@Composable
fun ShizukuCard(status: ShizukuStatus, error: String?, onAction: () -> Unit) {
    val (title, body, action) = when (status) {
        ShizukuStatus.NEED_PERMISSION -> Triple("需要 Shizuku 授权", "授权后星调才能读取和修改系统设置。请在弹窗中选择“始终允许”。", "授权")
        ShizukuStatus.NOT_RUNNING -> Triple("Shizuku 未运行", "请打开 Shizuku，通过无线调试启动后返回此页。$SHIZUKU_HINT", "重新检测")
        ShizukuStatus.NOT_INSTALLED -> Triple("未安装 Shizuku", "星调通过 Shizuku 免 Root 修改系统，请先安装并启动 Shizuku。$SHIZUKU_HINT", "重新检测")
        ShizukuStatus.CONNECTING -> Triple("正在连接 Shizuku", "连接完成后自动读取。", "重试")
        ShizukuStatus.ERROR -> Triple("Shizuku 连接异常", error ?: "请在 Shizuku 中重新启动服务后重试。", "重试")
        ShizukuStatus.READY -> return
    }
    XCard {
        Row(Modifier.padding(18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Tile(XIcons.warning, Tone.WARN)
            androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink.ink)
                Text(body, fontSize = 13.5.sp, lineHeight = 20.sp, color = Ink.ink2, modifier = Modifier.padding(top = 2.dp))
                Spacer(Modifier.height(12.dp))
                PrimaryPill(action, onClick = onAction)
            }
        }
    }
}

fun formatMinutes(min: Int): String = when {
    min <= 0 -> "不足 1 分钟"
    min < 60 -> "$min 分钟"
    min % 60 == 0 -> "${min / 60} 小时"
    else -> "${min / 60} 小时 ${min % 60} 分钟"
}

fun formatMah(v: Double): String = if (v >= 100) "%.0f".format(v) else "%.1f".format(v)
