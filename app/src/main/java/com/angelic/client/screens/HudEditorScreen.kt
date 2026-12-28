package com.angelic.client.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.angelic.client.theme.*
import com.angelic.core.EngineSnapshot
import com.angelic.core.HudElementLayout
import kotlin.math.roundToInt

@Composable
fun HudEditorScreen(
    snapshot: EngineSnapshot,
    onSaveLayout: (List<HudElementLayout>, String?) -> Unit,
    onResetLayout: () -> Unit
) {
    val p = LocalAngelicPalette.current
    var items by remember(snapshot.config.hudLayout) { mutableStateOf(snapshot.config.hudLayout) }
    var selectedId by remember { mutableStateOf(items.firstOrNull()?.id) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var hudProfileName by remember { mutableStateOf(snapshot.config.activeHudProfile) }

    val selected = items.firstOrNull { it.id == selectedId }

    fun updateSelected(transform: (HudElementLayout) -> HudElementLayout) {
        val id = selectedId ?: return
        items = items.map { if (it.id == id) transform(it) else it }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("HUD Editor", color = p.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Drag elements directly on preview • Profile: ${snapshot.config.activeHudProfile}", color = p.textSecondary, fontSize = 12.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassChip("Reset", false, { onResetLayout() })
                GlassChip("Save As", false, { showSaveDialog = true })
                GlassChip("Save", true, { onSaveLayout(items, null) })
            }
        }

        // Live Touch Canvas
        GlassPanel(
            cornerRadius = 20.dp,
            padding = PaddingValues(0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .onSizeChanged { canvasSize = it }
        ) {
            // Subtle grid overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 48.dp.toPx()
                var x = step
                while (x < size.width) {
                    drawLine(p.silverBorder.copy(alpha = 0.08f), androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Offset(x, size.height))
                    x += step
                }
                var y = step
                while (y < size.height) {
                    drawLine(p.silverBorder.copy(alpha = 0.08f), androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y))
                    y += step
                }
            }

            items.forEach { el ->
                val pxX = (el.x * canvasSize.width).roundToInt()
                val pxY = (el.y * canvasSize.height).roundToInt()
                val isSelected = el.id == selectedId
                val fgColor = parseHexColor(el.colorHex, Color.White)
                val bgColor = parseHexColor(el.bgColorHex, Color(0xFF0F1426))

                Box(
                    modifier = Modifier
                        .offset { IntOffset(pxX, pxY) }
                        .alpha(if (el.enabled) el.opacity else 0.28f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(bgColor.copy(alpha = 0.72f))
                        .border(
                            width = if (isSelected) 1.6.dp else 0.9.dp,
                            color = if (isSelected) p.activeBorder else p.silverBorder,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { selectedId = el.id }
                        .pointerInput(el.id, el.locked, canvasSize) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                selectedId = el.id
                                if (!el.locked && canvasSize.width > 1 && canvasSize.height > 1) {
                                    items = items.map { cur ->
                                        if (cur.id == el.id) {
                                            cur.copy(
                                                x = (cur.x + dragAmount.x / canvasSize.width).coerceIn(0f, 0.88f),
                                                y = (cur.y + dragAmount.y / canvasSize.height).coerceIn(0f, 0.86f)
                                            )
                                        } else cur
                                    }
                                }
                            }
                        }
                        .padding(horizontal = (10f * el.scale).dp, vertical = (5f * el.scale).dp)
                ) {
                    val sample = when (el.id) {
                        "angelic_watermark" -> "✦ ANGELIC"
                        "fps_display" -> "FPS: 120"
                        "cps_display" -> "CPS: 9 | 7"
                        "custom_crosshair" -> "✛"
                        "session_stats" -> "⏱ 14:32"
                        "device_telemetry" -> "RAM 54%"
                        "keystrokes_hud" -> "[W][A][S][D]"
                        else -> el.label
                    }
                    Text(
                        text = sample,
                        color = fgColor,
                        fontSize = (el.textSizeSp * el.scale).coerceIn(9f, 26f).sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Selected Element Inspector
        if (selected != null) {
            GlassPanel(cornerRadius = 18.dp, padding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(selected.label, color = p.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassChip(if (selected.locked) "Locked" else "Unlocked", selected.locked, {
                                updateSelected { it.copy(locked = !it.locked) }
                            })
                            AngelicToggle(checked = selected.enabled, onCheckedChange = { on ->
                                updateSelected { it.copy(enabled = on) }
                            })
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text("Scale  ${"%.1f".format(selected.scale)}x", color = p.textSecondary, fontSize = 11.sp)
                            AngelicSlider(
                                value = selected.scale,
                                onValueChange = { v -> updateSelected { it.copy(scale = v) } },
                                valueRange = 0.6f..1.9f
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Opacity  ${(selected.opacity * 100).toInt()}%", color = p.textSecondary, fontSize = 11.sp)
                            AngelicSlider(
                                value = selected.opacity,
                                onValueChange = { v -> updateSelected { it.copy(opacity = v) } },
                                valueRange = 0.2f..1.0f
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Text  ${selected.textSizeSp.toInt()}sp", color = p.textSecondary, fontSize = 11.sp)
                            AngelicSlider(
                                value = selected.textSizeSp,
                                onValueChange = { v -> updateSelected { it.copy(textSizeSp = v) } },
                                valueRange = 9f..24f
                            )
                        }
                    }
                    val swatches = listOf("#F8FAFF", "#E9D5FF", "#C4B5FD", "#6EE7B7", "#7DD3FC", "#FCD34D", "#FCA5A5")
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Color:", color = p.textSecondary, fontSize = 12.sp)
                        swatches.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex))
                                    .border(
                                        if (selected.colorHex.equals(hex, true)) 2.2.dp else 1.dp,
                                        if (selected.colorHex.equals(hex, true)) Color.White else p.silverBorder,
                                        CircleShape
                                    )
                                    .clickable { updateSelected { it.copy(colorHex = hex) } }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = Color(0xFF131729),
            title = { Text("Save HUD Profile", color = Color(0xFFF8FAFF)) },
            text = {
                OutlinedTextField(
                    value = hudProfileName,
                    onValueChange = { hudProfileName = it },
                    singleLine = true,
                    label = { Text("Profile name", color = Color(0xFF9AA3BD)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = hudProfileName.trim().ifEmpty { "Default" }
                    onSaveLayout(items, clean)
                    showSaveDialog = false
                }) { Text("Save", color = p.accentBright) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel", color = p.textSecondary) }
            }
        )
    }
}
