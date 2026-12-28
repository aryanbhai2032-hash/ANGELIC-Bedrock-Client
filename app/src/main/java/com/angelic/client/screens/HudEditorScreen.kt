package com.angelic.client.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.angelic.client.theme.*
import com.angelic.core.EngineSnapshot
import com.angelic.core.HudElementLayout

/**
 * In-world HUD Editor companion screen.
 * Positioning, scaling, opacity, and colors are customized live directly over the
 * Minecraft world (Flarial-style Edit Mode) inside AngelicInGameOverlays.
 */
@Composable
fun HudEditorScreen(
    snapshot: EngineSnapshot,
    onSaveLayout: (List<HudElementLayout>, String?) -> Unit,
    onResetLayout: () -> Unit,
    onLaunchMinecraft: () -> Unit
) {
    val p = LocalAngelicPalette.current
    val items = snapshot.config.hudLayout

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("In-World HUD", color = p.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Customize live inside your Minecraft world  •  Profile: ${snapshot.config.activeHudProfile}",
                    color = p.textSecondary,
                    fontSize = 12.sp
                )
            }
            GlassChip("Reset Positions", false, onResetLayout)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassPanel(
                active = true,
                cornerRadius = 20.dp,
                padding = PaddingValues(18.dp),
                modifier = Modifier.weight(1.05f)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.GpsFixed, contentDescription = null, tint = p.accentBright, modifier = Modifier.size(20.dp))
                        Text("Flarial-Style Edit Mode", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        "HUD layout editing runs directly inside your Minecraft world so every overlay lines up accurately with your real game HUD.",
                        color = p.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                    StepLine("1", "Launch Minecraft and join any world.")
                    StepLine("2", "Tap the ANGELIC mod button → HUD Editor (or the floating EDIT HUD pill).")
                    StepLine("3", "Drag overlays directly on screen, adjust scale, opacity, and color, then tap Done.")
                    Spacer(Modifier.height(4.dp))
                    GlowingLaunchButton(
                        text = "LAUNCH TO EDIT HUD",
                        subtext = "Opens Minecraft in landscape",
                        onClick = onLaunchMinecraft,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            GlassPanel(
                cornerRadius = 20.dp,
                padding = PaddingValues(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Visible In-World Overlays", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Toggle elements here or inside the game",
                        color = p.textMuted,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(2.dp))
                    items.forEach { el ->
                        GlassRow(
                            selected = el.enabled,
                            cornerRadius = 12.dp
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(el.label, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    "Scale ${"%.1f".format(el.scale)}x  •  Opacity ${(el.opacity * 100).toInt()}%",
                                    color = p.textMuted,
                                    fontSize = 10.sp
                                )
                            }
                            AngelicToggle(
                                checked = el.enabled,
                                onCheckedChange = { on ->
                                    val updated = items.map { if (it.id == el.id) it.copy(enabled = on) else it }
                                    onSaveLayout(updated, null)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepLine(num: String, text: String) {
    val p = LocalAngelicPalette.current
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(num, color = p.accentBright, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(text, color = p.textPrimary, fontSize = 12.sp, lineHeight = 16.sp)
    }
}
