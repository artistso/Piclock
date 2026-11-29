package com.piclock.ui.dial

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.ZoneId
import kotlin.math.*

// ---------- shared helpers ----------

internal fun vec(angleDeg: Float, len: Float): Offset {
    val a = Math.toRadians(angleDeg.toDouble())
    return Offset(sin(a).toFloat() * len, -cos(a).toFloat() * len)
}

internal fun PointerInputScope.angleOf(pos: Offset): Float {
    val dx = pos.x - size.width / 2f
    val dy = pos.y - size.height / 2f
    val deg = Math.toDegrees(atan2(dx, -dy).toDouble()).toFloat()
    return ((deg % 360f) + 360f) % 360f
}

/** Map a drag angle (0 = 12 o'clock, clockwise) to a millisecond instant, 12h span. */
internal fun scrubInstantMs(angleDeg: Float, baseMs: Long, zone: ZoneId): Long {
    val f = ((angleDeg % 360f) + 360f) % 360f / 360f
    val midnight = Instant.ofEpochMilli(baseMs).atZone(zone).toLocalDate()
        .atStartOfDay(zone).toInstant().toEpochMilli()
    return midnight + (f * 12f * 3600_000L).toLong()
}

internal class DialStyle(
    val digit: TextStyle, val active: TextStyle, val watermark: TextStyle,
    val ringLabel: TextStyle,
)

@Composable
internal fun rememberDialStyle(): DialStyle {
    val cs = MaterialTheme.colorScheme
    return remember(cs) {
        DialStyle(
            digit = TextStyle(FontFamily.Monospace, 10.sp, FontWeight.Normal,
                color = cs.onSurfaceVariant.copy(alpha = 0.7f)),
            active = TextStyle(FontFamily.Monospace, 14.sp, FontWeight.Bold, color = cs.primary),
            watermark = TextStyle(FontFamily.Serif, 92.sp, FontWeight.Bold,
                color = cs.primary.copy(alpha = 0.08f)),
            ringLabel = TextStyle(FontFamily.Serif, 11.sp, FontWeight.Medium,
                color = cs.onSurfaceVariant.copy(alpha = 0.85f)),
        )
    }
}

private fun DrawScope.clockTicks(c: Offset, r: Float, fg: Color, major: Color) {
    for (i in 0 until 60) {
        val big = i % 5 == 0
        val inner = r - if (big) 9.dp.toPx() else 4.dp.toPx()
        drawLine(
            color = if (big) major else fg,
            start = c + vec(i * 6f, inner),
            end = c + vec(i * 6f, r),
            strokeWidth = if (big) 2.5.dp.toPx() else 1.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.hands(
    c: Offset, dialR: Float, h: Int, m: Int, secF: Float,
    onColor: Color, primary: Color,
) {
    val ha = (h % 12 + m / 60f) * 30f
    val ma = (m + secF / 60f) * 6f
    val sa = secF * 6f
    drawLine(onColor.copy(alpha = 0.9f), c + vec(ha, -dialR * 0.07f), c + vec(ha, dialR * 0.50f),
        5.5.dp.toPx(), StrokeCap.Round)
    drawLine(onColor.copy(alpha = 0.9f), c + vec(ma, -dialR * 0.10f), c + vec(ma, dialR * 0.75f),
        3.5.dp.toPx(), StrokeCap.Round)
    drawLine(primary, c + vec(sa, -dialR * 0.18f), c + vec(sa, dialR * 0.88f),
        1.6.dp.toPx(), StrokeCap.Round)
    drawCircle(primary, 4.5.dp.toPx(), c + vec(sa, dialR * 0.88f))
    drawCircle(onColor, 6.dp.toPx(), c)
    drawCircle(primary, 3.dp.toPx(), c)
}

private fun DrawScope.ringDigits(
    c: Offset, radius: Float, digits: String, activeIndex: Int,
    measurer: TextMeasurer, style: DialStyle, primary: Color, n: Int,
) {
    for (i in 0 until n) {
        val angle = i * (360f / n)
        val active = i == activeIndex
        val ch = if (i < digits.length) digits[i].toString() else "·"
        val layout: TextLayoutResult = measurer.measure(ch, if (active) style.active else style.digit)
        if (active) {
            drawCircle(primary.copy(alpha = 0.16f), 12.dp.toPx(), c + vec(angle, radius))
            drawCircle(primary.copy(alpha = 0.5f), 12.dp.toPx(), c + vec(angle, radius),
                style = Stroke(1.2.dp.toPx()))
        }
        rotate(angle, pivot = c) {
            drawText(layout, topLeft = Offset(
                c.x - layout.size.width / 2f,
                c.y - radius - layout.size.height / 2f,
            ))
        }
    }
}

/** Compose surface shared by both dials: canvas + drag handler. */
@Composable
private fun DialCanvas(
    modifier: Modifier,
    onScrub: (Float) -> Unit,
    onScrubEnd: () -> Unit,
    draw: DrawScope.() -> Unit,
) {
    Canvas(
        modifier.pointerInput(Unit) {
            detectDragGestures(
                onDragStart = { onScrub(angleOf(it)) },
                onDrag = { ch, _ -> onScrub(angleOf(ch.position)) },
                onDragEnd = { onScrubEnd() },
                onDragCancel = { onScrubEnd() },
            )
        }
    ) { draw() }
}

// ---------- Classic dial ----------

private const val RING_DIGITS = 60

@Composable
fun ClassicDial(
    now: () -> Long, digits: String, modifier: Modifier = Modifier,
    onScrub: (Float) -> Unit, onScrubEnd: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val style = rememberDialStyle()
    val measurer = rememberTextMeasurer()

    DialCanvas(modifier, onScrub, onScrubEnd) {
        val z = Instant.ofEpochMilli(now()).atZone(ZoneId.systemDefault())
        val secF = z.second + z.nano / 1_000_000_000f
        val c = Offset(size.width / 2f, size.height / 2f)
        val maxR = size.minDimension / 2f
        val outerR = maxR - 2.dp.toPx()
        val digitR = outerR - 14.dp.toPx()
        val tickR = outerR - 34.dp.toPx()
        val dialR = outerR - 52.dp.toPx()

        drawCircle(Brush.radialGradient(
            listOf(cs.primary.copy(alpha = 0.12f), Color.Transparent),
            center = c, radius = maxR), maxR, c)
        drawCircle(cs.surfaceVariant.copy(alpha = 0.5f), dialR, c)
        drawCircle(cs.outlineVariant.copy(alpha = 0.55f), dialR, c,
            style = Stroke(1.dp.toPx()))

        val wm = measurer.measure("π", style.watermark)
        drawText(wm, topLeft = Offset(c.x - wm.size.width / 2f, c.y - wm.size.height / 2f))

        clockTicks(c, tickR, cs.onSurface.copy(alpha = 0.14f), cs.onSurface.copy(alpha = 0.42f))
        ringDigits(c, digitR, digits, z.second, measurer, style, cs.primary, RING_DIGITS)
        hands(c, dialR, z.hour, z.minute, secF, cs.onSurface, cs.primary)
    }
}

// ---------- Unit Circle dial ----------

private val PI_LABELS = listOf(
    "0", "π/6", "π/3", "π/2", "2π/3", "5π/6",
    "π", "7π/6", "4π/3", "3π/2", "5π/3", "11π/6",
)

@Composable
fun UnitCircleDial(
    now: () -> Long, digits: String, modifier: Modifier = Modifier,
    onScrub: (Float) -> Unit, onScrubEnd: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val style = rememberDialStyle()
    val measurer = rememberTextMeasurer()

    DialCanvas(modifier, onScrub, onScrubEnd) {
        val z = Instant.ofEpochMilli(now()).atZone(ZoneId.systemDefault())
        val secF = z.second + z.nano / 1_000_000_000f
        val dayFrac = (z.hour * 3600 + z.minute * 60 + z.second) / 86_400f
        val theta = dayFrac * 2f * PI.toFloat()          // 0 .. 2π

        val c = Offset(size.width / 2f, size.height / 2f)
        val maxR = size.minDimension / 2f
        val outerR = maxR - 2.dp.toPx()
        val labelR = outerR - 16.dp.toPx()
        val tickR  = outerR - 38.dp.toPx()
        val dialR  = outerR - 62.dp.toPx()
        val unitR  = dialR * 0.62f

        drawCircle(Brush.radialGradient(
            listOf(cs.tertiary.copy(alpha = 0.12f), Color.Transparent),
            center = c, radius = maxR), maxR, c)
        drawCircle(cs.surfaceVariant.copy(alpha = 0.45f), dialR, c)
        drawCircle(cs.outlineVariant.copy(alpha = 0.55f), dialR, c,
            style = Stroke(1.dp.toPx()))

        // 12 π/6 labels, 0 at top, clockwise (clock-style unit circle).
        for (i in 0 until 12) {
            val angle = i * 30f
            val layout = measurer.measure(PI_LABELS[i], style.ringLabel)
            rotate(angle, pivot = c) {
                drawText(layout, topLeft = Offset(
                    c.x - layout.size.width / 2f,
                    c.y - labelR - layout.size.height / 2f,
                ))
            }
        }
        clockTicks(c, tickR, cs.onSurface.copy(alpha = 0.10f), cs.onSurface.copy(alpha = 0.32f))

        // Arc from top to current θ
        val arcRadius = unitR
        drawArc(
            color = cs.tertiary.copy(alpha = 0.55f),
            startAngle = -90f, sweepAngle = Math.toDegrees(theta.toDouble()).toFloat(),
            useCenter = false,
            topLeft = Offset(c.x - arcRadius, c.y - arcRadius),
            size = Size(arcRadius * 2, arcRadius * 2),
            style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round),
        )
        drawCircle(cs.outlineVariant.copy(alpha = 0.4f), unitR, c,
            style = Stroke(1.dp.toPx()))
        // Axes
        drawLine(cs.outlineVariant.copy(alpha = 0.35f),
            c + vec(90f, unitR), c + vec(270f, unitR), 1.dp.toPx())
        drawLine(cs.outlineVariant.copy(alpha = 0.35f),
            c + vec(0f, unitR), c + vec(180f, unitR), 1.dp.toPx())

        // θ point
        val thetaDeg = Math.toDegrees(theta.toDouble()).toFloat()
        val pt = c + vec(thetaDeg, unitR)
        drawLine(cs.tertiary, c, pt, 2.dp.toPx(), StrokeCap.Round)
        drawCircle(cs.tertiary, 7.dp.toPx(), pt)
        drawCircle(cs.background, 3.dp.toPx(), pt)

        // The π watermark, dimmed further
        val wm = measurer.measure("π", style.watermark.copy(alpha = 0.05f))
        drawText(wm, topLeft = Offset(c.x - wm.size.width / 2f, c.y - wm.size.height / 2f))

        // Hands stay — they're still the fastest way to read the time.
        hands(c, dialR, z.hour, z.minute, secF, cs.onSurface, cs.primary)
    }
}