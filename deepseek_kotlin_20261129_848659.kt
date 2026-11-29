package com.piclock.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piclock.data.PiDigits
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun PiClockScreen() {
    // 60 fps ticker for the dial only — never read in composition.
    val frameClock = remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            androidx.compose.runtime.withFrameNanos {
                frameClock.longValue = System.currentTimeMillis()
            }
        }
    }

    // 1 Hz ticker, aligned to the second boundary, for all text.
    var textNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            delay(1000 - System.currentTimeMillis() % 1000)
            textNow = System.currentTimeMillis()
        }
    }

    // Keep the screen awake — it's a clock.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    val zdt = remember(textNow) { Instant.ofEpochMilli(textNow).atZone(ZoneId.systemDefault()) }
    val timeText = remember(zdt) {
        String.format(Locale.US, "%02d:%02d:%02d", zdt.hour, zdt.minute, zdt.second)
    }
    val dateText = remember(zdt) {
        zdt.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()))
    }
    // π-time: the day maps to 2π. Noon == exactly 1π.
    val piUnits = remember(zdt) {
        (zdt.hour * 3600 + zdt.minute * 60 + zdt.second) / 86400.0 * 2.0
    }
    val radians = piUnits * Math.PI
    val digitSlice = remember(zdt) {
        PiDigits.DECIMALS.substring(zdt.second, zdt.second + 6)
    }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Header(dateText)

            BoxWithConstraints(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                val side = min(maxWidth, maxHeight)
                PiDial(now = { frameClock.longValue }, modifier = Modifier.size(side))
            }

            Text(
                text = timeText,
                fontSize = 54.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = 1.sp,
                fontFeatureSettings = "tnum",
                color = MaterialTheme.colorScheme.onBackground,
            )

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatTile("π-TIME", String.format(Locale.US, "%.4fπ", piUnits), Modifier.weight(1f))
                StatTile("RADIANS", String.format(Locale.US, "%.4f", radians), Modifier.weight(1f))
                StatTile("π SLICE", digitSlice, Modifier.weight(1f))
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "3.${PiDigits.DECIMALS}",
                maxLines = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .basicMarquee(iterations = Int.MAX_VALUE),
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            )
        }
    }
}

@Composable
private fun Header(dateText: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "π",
            fontSize = 30.sp,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = "PiClock",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = dateText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.2.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

/* ------------------------------------------------------------------ */
/*  The dial                                                          */
/* ------------------------------------------------------------------ */

private const val RING_DIGITS = 60

@Composable
private fun PiDial(now: () -> Long, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()

    val digitStyle = remember(cs) {
        TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Normal,
            color = cs.onSurfaceVariant.copy(alpha = 0.7f),
        )
    }
    val activeStyle = remember(cs) {
        TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = cs.primary,
        )
    }
    val watermarkStyle = remember(cs) {
        TextStyle(
            fontFamily = FontFamily.Serif,
            fontSize = 92.sp,
            fontWeight = FontWeight.Bold,
            color = cs.primary.copy(alpha = 0.08f),
        )
    }

    Canvas(modifier) {
        // Reading `now()` inside draw scope = draw-phase invalidation only.
        val z = Instant.ofEpochMilli(now()).atZone(ZoneId.systemDefault())
        val h = z.hour % 12
        val m = z.minute
        val secF = z.second + z.nano / 1_000_000_000f

        val c = Offset(size.width / 2f, size.height / 2f)
        val maxR = size.minDimension / 2f
        val outerR = maxR - 2.dp.toPx()
        val digitR = outerR - 14.dp.toPx()
        val tickR = outerR - 34.dp.toPx()
        val dialR = outerR - 52.dp.toPx()

        fun vec(angleDeg: Float, len: Float): Offset {
            val a = Math.toRadians(angleDeg.toDouble())
            return Offset(sin(a).toFloat() * len, -cos(a).toFloat() * len)
        }

        // 1. Ambient glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(cs.primary.copy(alpha = 0.12f), Color.Transparent),
                center = c,
                radius = maxR,
            ),
            radius = maxR,
            center = c,
        )

        // 2. Dial plate
        drawCircle(cs.surfaceVariant.copy(alpha = 0.5f), radius = dialR, center = c)
        drawCircle(
            color = cs.outlineVariant.copy(alpha = 0.55f),
            radius = dialR,
            center = c,
            style = Stroke(1.dp.toPx()),
        )

        // 3. π watermark
        val wm = measurer.measure("π", watermarkStyle)
        drawText(wm, topLeft = Offset(c.x - wm.size.width / 2f, c.y - wm.size.height / 2f))

        // 4. Ticks
        for (i in 0 until 60) {
            val major = i % 5 == 0
            val inner = tickR - if (major) 9.dp.toPx() else 4.dp.toPx()
            drawLine(
                color = if (major) cs.onSurface.copy(alpha = 0.42f)
                else cs.onSurface.copy(alpha = 0.14f),
                start = c + vec(i * 6f, inner),
                end = c + vec(i * 6f, tickR),
                strokeWidth = if (major) 2.5.dp.toPx() else 1.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        // 5. π digit ring — second index selects the digit
        val activeIndex = z.second
        for (i in 0 until RING_DIGITS) {
            val angle = i * (360f / RING_DIGITS)
            val active = i == activeIndex
            val layout = measurer.measure(
                PiDigits.DECIMALS[i].toString(),
                if (active) activeStyle else digitStyle,
            )
            if (active) {
                drawCircle(cs.primary.copy(alpha = 0.16f), 12.dp.toPx(), c + vec(angle, digitR))
                drawCircle(
                    cs.primary.copy(alpha = 0.5f), 12.dp.toPx(), c + vec(angle, digitR),
                    style = Stroke(1.2.dp.toPx()),
                )
            }
            rotate(angle, pivot = c) {
                drawText(
                    layout,
                    topLeft = Offset(
                        c.x - layout.size.width / 2f,
                        c.y - digitR - layout.size.height / 2f,
                    ),
                )
            }
        }

        // 6. Hands
        val hourAngle = (h + m / 60f) * 30f
        val minAngle = (m + secF / 60f) * 6f
        val secAngle = secF * 6f

        drawLine(
            color = cs.onSurface.copy(alpha = 0.9f),
            start = c + vec(hourAngle, -dialR * 0.07f),
            end = c + vec(hourAngle, dialR * 0.50f),
            strokeWidth = 5.5.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = cs.onSurface.copy(alpha = 0.9f),
            start = c + vec(minAngle, -dialR * 0.1f),
            end = c + vec(minAngle, dialR * 0.75f),
            strokeWidth = 3.5.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = cs.primary,
            start = c + vec(secAngle, -dialR * 0.18f),
            end = c + vec(secAngle, dialR * 0.88f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawCircle(cs.primary, 4.5.dp.toPx(), c + vec(secAngle, dialR * 0.88f))

        // 7. Hub
        drawCircle(cs.onSurface, 6.dp.toPx(), c)
        drawCircle(cs.primary, 3.dp.toPx(), c)
    }
}