package com.piclock.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piclock.data.PiDigits

private const val CHUNK = 60
private const val EXTRA = 25_000

@Composable
fun PiExplorerScreen(
    digits: String,
    currentSecond: Int,
    onGenerateMore: (Int) -> Unit,
    onBack: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var applied by remember { mutableStateOf("") }
    val match = remember(applied, digits) {
        if (applied.isBlank()) null else PiDigits.search(applied, digits)
    }
    val canExpand = digits.length < EXTRA

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("← Back") }
                Text("π Explorer", style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold)
                Text("${digits.length} digits",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.filter(Char::isDigit).take(20) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("Digits to find") },
                    placeholder = { Text("e.g. 3141") },
                )
                Spacer(Modifier.width(8.dp))
                Button(onClick = { applied = query }, enabled = query.isNotBlank()) { Text("Find") }
            }

            Spacer(Modifier.height(10.dp))

            if (applied.isNotBlank()) {
                Text(
                    text = match?.let {
                        "Found \"${it.matched}\" at decimal #${it.offset} (query: $applied)"
                    } ?: "\"$applied\" not in first ${digits.length} decimals",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (match != null) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
            }

            if (canExpand) {
                OutlinedButton(
                    onClick = { onGenerateMore(EXTRA) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Compute up to ${"%,d".format(EXTRA)} digits") }
                Spacer(Modifier.height(10.dp))
            }

            Text(
                text = "Highlighted digit = current second ($currentSecond)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))

            val chunks = remember(digits) { digits.chunked(CHUNK) }
            LazyColumn(Modifier.weight(1f)) {
                itemsIndexed(chunks) { idx, chunk ->
                    val start = idx * CHUNK
                    Row {
                        Text(
                            "${(start + 1).toString().padStart(6)}  ",
                            fontFamily = FontFamily.Monospace, fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        )
                        SelectionContainer {
                            Text(
                                chunk,
                                fontFamily = FontFamily.Monospace, fontSize = 12.sp,
                                fontWeight = if (currentSecond in start until start + CHUNK) FontWeight.Bold
                                             else FontWeight.Normal,
                                color = if (currentSecond in start until start + CHUNK)
                                            MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}