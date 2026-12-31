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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.angelic.client.theme.*
import com.angelic.core.EngineSnapshot
import com.angelic.core.HudElementLayout
import java.util.Locale

@Composable
fun HudEditorScreen(
    snapshot: EngineSnapshot,
    onSaveLayout: (List<HudElementLayout>, String?) -> Unit,
    onResetLayout: () -> Unit,
    onLaunchMinecraft: () -> Unit
) {
    val p = LocalAngelicPalette.current
    val items = snapshot.config.hudLayout
    val profiles = snapshot.config.hudProfiles

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compact = maxWidth < 580.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("HUD Editor", color = p.textPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Edit live inside Minecraft  •  Layout: ${snapshot.config.activeHudProfile}",
                        color = p.textSecondary,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                GlassChip("Reset All", false, onResetLayout)
            }

            if (profiles.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Layouts:", color = p.textMuted, fontSize = 11.sp)
                    profiles.keys.forEach { name ->
                        GlassChip(
                            label = name,
                            selected = name == snapshot.config.activeHudProfile,
                            onClick = {
                                profiles[name]?.let { onSaveLayout(it, name) }
                            }
                        )
                    }
                }
            }

            val launchCard: @Composable (Modifier) -> Unit = { mod ->
                GlassPanel(
                    active = true,
                    cornerRadius = 18.dp,
                    padding = PaddingValues(16.dp),
                    modifier = mod
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.GpsFixed, contentDescription = null, tint = p.accentBright, modifier = Modifier.size(20.dp))
                            Text("In-World Edit Mode", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Text(
                            "HUD elements are edited directly over your real Minecraft world with accurate coordinates, Save, Cancel, Undo, Redo, and Reset controls.",
                            color = p.textSecondary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                        StepLine("1", "Launch Minecraft and enter a world.")
                        StepLine("2", "Tap the ANGELIC floating button → Edit HUD (or the EDIT HUD pill).")
                        StepLine("3", "Select any element, drag/resize/adjust opacity, then tap Save or Done.")
                        Spacer(Modifier.height(2.dp))
                        GlowingLaunchButton(
                            text = "LAUNCH TO EDIT HUD",
                            subtext = "Opens Minecraft in landscape",
                            onClick = onLaunchMinecraft,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            val elementsCard: @Composable (Modifier) -> Unit = { mod ->
                GlassPanel(
                    cornerRadius = 18.dp,
                    padding = PaddingValues(14.dp),
                    modifier = mod
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Overlay Visibility", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Saved instantly to your active Rust HUD layout", color = p.textMuted, fontSize = 11.sp)
                        items.forEach { el ->
                            GlassRow(selected = el.enabled, cornerRadius = 12.dp) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        el.label,
                                        color = p.textPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        String.format(Locale.US, "Scale %.1fx  •  Alpha %d%%", el.scale, (el.opacity * 100).toInt()),
                                        color = if (el.enabled) ColorWhiteSoft else p.textMuted,
                                        fontSize = 10.sp
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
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

            if (compact) {
                launchCard(Modifier.fillMaxWidth())
                elementsCard(Modifier.fillMaxWidth())
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    launchCard(Modifier.weight(1.05f))
                    elementsCard(Modifier.weight(1f))
                }
            }
        }
    }
}

private val ColorWhiteSoft = androidx.compose.ui.graphics.Color(0xFFE6DCFF)

@Composable
private fun StepLine(num: String, text: String) {
    val p = LocalAngelicPalette.current
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(num, color = p.accentBright, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(text, color = p.textPrimary, fontSize = 11.5.sp, lineHeight = 15.sp)
    }
}
