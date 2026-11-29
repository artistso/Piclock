package com.piclock.ui

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.piclock.data.DialMode
import com.piclock.data.PiDigits
import com.piclock.data.PiSettings
import com.piclock.data.PresetCodec
import com.piclock.ui.dial.ClassicDial
import com.piclock.ui.dial.UnitCircleDial
import com.piclock.ui.dial.scrubInstantMs
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.min

@Composable
fun PiClockScreen(vm: PiClockViewModel = viewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val digits by vm.digits.collectAsStateWithLifecycle()
    var showExplorer by remember { mutableStateOf(false) }

    if (showExplorer) {
        PiExplorerScreen(
            digits = digits,
            currentSecond = Instant.now().atZone(ZoneId.systemDefault()).second,
            onGenerateMore = vm::generateMore,
            onBack = { showExplorer = false },
        )
        return
    }

    val frameClock = remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            androidx.compose.runtime.withFrameNanos { frameClock.longValue = System.currentTimeMillis() }
        }
    }

    var textNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            delay(1000 - System.currentTimeMillis() % 1000)
            textNow = System.currentTimeMillis()
        }
    }

    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    var scrubbedMs by remember { mutableStateOf<Long?>(null) }
    val dialNow: () -> Long = { scrubbedMs ?: frameClock.longValue }

    val zone = remember { ZoneId.systemDefault() }
    val zdt = remember(textNow, scrubbedMs) {
        Instant.ofEpochMilli(scrubbedMs ?: textNow).atZone(zone)
    }
    val timeText = remember(zdt) {
        String.format(Locale.US, "%02d:%02d:%02d", zdt.hour, zdt.minute, zdt.second)
    }
    val dateText = remember(zdt) {
        zdt.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()))
    }
    val piUnits = remember(zdt) {
        (zdt.hour * 3600 + zdt.minute * 60 + zdt.second) / 86_400.0 * 2.0
    }
    val radians = piUnits * Math.PI
    val digitSlice = remember(zdt, digits, settings.digitSliceLength) {
        val sec = zdt.second
        val len = settings.digitSliceLength
        if (digits.length >= sec + len) digits.substring(sec, sec + len)
        else digits.takeLast(len).padEnd(len, '·')
    }

    val hhmm = remember(zdt) { String.format(Locale.US, "%02d%02d", zdt.hour, zdt.minute) }
    val timeInPi = remember(hhmm, digits) { PiDigits.search(hhmm, digits) }

    val clip = LocalClipboardManager.current
    var toast by remember { mutableStateOf<String?>(null) }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Header(dateText)

            DialModePills(settings.dialMode) { vm.setDialMode(it) }

            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                val side = min(maxWidth, maxHeight)
                val onScrub: (Float) -> Unit = {
                    scrubbedMs = scrubInstantMs(it, textNow, zone)
                }
                val onEnd: () -> Unit = { scrubbedMs = null }
                if (settings.dialMode == DialMode.Classic)
                    ClassicDial(dialNow, digits, Modifier.size(side), onScrub, onEnd)
                else
                    UnitCircleDial(dialNow, digits, Modifier.size(side), onScrub, onEnd)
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

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("π-TIME", String.format(Locale.US, "%.4fπ", piUnits), Modifier.weight(1f))
                StatTile("RADIANS", String.format(Locale.US, "%.4f", radians), Modifier.weight(1f))
                StatTile("π SLICE", digitSlice, Modifier.weight(1f))
            }

            Spacer(Modifier.height(10.dp))

            StatTile(
                label = "TIME IN π  ·  $hhmm",
                value = timeInPi?.let { "#${it.offset} (${it.matched})" } ?: "not in first ${digits.length}",
                modifier = Modifier.fillMaxWidth().clickable {
                    showExplorer = true
                },
            )

            Spacer(Modifier.height(12.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(onClick = { showExplorer = true }) { Text("π Explorer") }
                TextButton(onClick = {
                    clip.setText(AnnotatedString(PresetCodec.encode(settings)))
                    toast = "Preset copied"
                }) { Text("Share preset") }
                TextButton(onClick = {
                    val text = clip.getText()?.text ?: return@TextButton
                    vm.applyPresetJson(text) { ok -> toast = if (ok) "Preset applied" else "Invalid preset" }
                }) { Text("Paste preset") }
            }

            toast?.let { msg ->
                LaunchedEffect(msg) { delay(1600); toast = null }
                Text(msg, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary)
            }

            Spacer(Modifier.weight(0.001f))

            Text(
                text = "3.$digits",
                maxLines = 1,
                modifier = Modifier.fillMaxWidth().basicMarquee(iterations = Int.MAX_VALUE),
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            )
        }
    }
}

@Composable
private fun DialModePills(selected: DialMode, onChange: (DialMode) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        FilterChip(
            selected = selected == DialMode.Classic,
            onClick = { onChange(DialMode.Classic) },
            label = { Text("π Ring") },
        )
        Spacer(Modifier.width(8.dp))
        FilterChip(
            selected = selected == DialMode.UnitCircle,
            onClick = { onChange(DialMode.UnitCircle) },
            label = { Text("Unit Circle") },
        )
    }
}

@Composable
private fun Header(dateText: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("π", fontSize = 30.sp, fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(10.dp))
        Column {
            Text("PiClock", style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold)
            Text(dateText, style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            Text(label, style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.2.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
            Spacer(Modifier.height(5.dp))
            Text(value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}