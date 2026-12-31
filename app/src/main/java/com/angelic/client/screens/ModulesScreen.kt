package com.angelic.client.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.angelic.client.theme.*
import com.angelic.core.EngineSnapshot
import com.angelic.core.ModuleCategoryLabels
import com.angelic.core.ModuleSettingSpec
import com.angelic.core.ModuleView

@Composable
fun ModulesScreen(
    snapshot: EngineSnapshot,
    onToggleModule: (String, Boolean) -> Unit,
    onFavoriteModule: (String, Boolean) -> Unit,
    onSetSetting: (String, String, String, Any) -> Unit,
    onResetModule: (String) -> Unit,
    onOpenContent: () -> Unit,
    onOpenModsManager: () -> Unit
) {
    val p = LocalAngelicPalette.current
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("all") }
    var favoritesOnly by remember { mutableStateOf(false) }
    var expandedId by remember { mutableStateOf<String?>(null) }

    val filtered = remember(snapshot.modules, search, selectedCategory, favoritesOnly) {
        val q = search.trim().lowercase()
        snapshot.modules.filter { mv ->
            val catMatch = selectedCategory == "all" || mv.definition.category == selectedCategory
            val favMatch = !favoritesOnly || mv.state.favorite
            val queryMatch = q.isEmpty() ||
                mv.definition.name.lowercase().contains(q) ||
                mv.definition.description.lowercase().contains(q) ||
                mv.definition.id.lowercase().contains(q)
            catMatch && favMatch && queryMatch
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Modules", color = p.textPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(
                    "${snapshot.activeModulesCount} active  •  ${snapshot.totalModulesCount} registered",
                    color = p.textSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1
                )
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GlassChip(label = "Native Mods", selected = false, onClick = onOpenModsManager)
                GlassChip(label = "Packs", selected = false, onClick = onOpenContent)
            }
        }

        // Search input
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            singleLine = true,
            placeholder = { Text("Search modules (e.g. FPS, Crosshair, Zoom)...", color = p.textMuted, fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = p.accentBright) },
            trailingIcon = {
                if (search.isNotEmpty()) {
                    IconButton(onClick = { search = "" }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Clear", tint = p.textSecondary)
                    }
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = p.textPrimary,
                unfocusedTextColor = p.textPrimary,
                focusedContainerColor = p.glassRow,
                unfocusedContainerColor = p.glassRow,
                focusedBorderColor = p.activeBorder,
                unfocusedBorderColor = p.silverBorder
            ),
            modifier = Modifier.fillMaxWidth()
        )

        // Category filter chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                GlassChip("All", selectedCategory == "all" && !favoritesOnly, {
                    selectedCategory = "all"; favoritesOnly = false
                })
            }
            item {
                GlassChip("★ Favorites", favoritesOnly, { favoritesOnly = !favoritesOnly })
            }
            items(ModuleCategoryLabels.all) { (id, label) ->
                GlassChip(label, selectedCategory == id && !favoritesOnly, {
                    selectedCategory = id; favoritesOnly = false
                })
            }
        }

        // Module List
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    GlassPanel(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                        Text("No modules match your search.", color = p.textSecondary, fontSize = 13.sp)
                    }
                }
            }
            items(filtered, key = { it.definition.id }) { mv ->
                val isExpanded = expandedId == mv.definition.id
                ModuleCard(
                    mv = mv,
                    expanded = isExpanded,
                    onExpandToggle = { expandedId = if (isExpanded) null else mv.definition.id },
                    onToggle = { onToggleModule(mv.definition.id, it) },
                    onFavorite = { onFavoriteModule(mv.definition.id, it) },
                    onSetSetting = { key, type, value -> onSetSetting(mv.definition.id, key, type, value) },
                    onReset = { onResetModule(mv.definition.id) }
                )
            }
        }
    }
}

@Composable
private fun ModuleCard(
    mv: ModuleView,
    expanded: Boolean,
    onExpandToggle: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onFavorite: (Boolean) -> Unit,
    onSetSetting: (String, String, Any) -> Unit,
    onReset: () -> Unit
) {
    val p = LocalAngelicPalette.current
    val def = mv.definition
    val canEnable = def.compatibility != "unsupported" && def.compatibility != "pack_or_script_required"
    val (compatLabel, compatColor) = when (def.compatibility) {
        "supported" -> "Supported" to p.success
        "native_hook_version_sensitive" -> "Native Hook" to p.warning
        "hardware_key_only" -> "Keyboard / Virtual" to p.accentBright
        "pack_or_script_required" -> "Pack / Script Req." to Color(0xFF93C5FD)
        else -> "Unsupported" to p.danger
    }

    GlassPanel(
        active = mv.state.enabled && canEnable,
        cornerRadius = 16.dp,
        padding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onExpandToggle)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(def.name, color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        AngelicStatusBadge(compatLabel, compatColor)
                    }
                    Text(def.description, color = p.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                }
                IconButton(onClick = { onFavorite(!mv.state.favorite) }, modifier = Modifier.size(34.dp)) {
                    Icon(
                        if (mv.state.favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = "Favorite",
                        tint = if (mv.state.favorite) Color(0xFFFCD34D) else p.textMuted
                    )
                }
                AngelicToggle(
                    checked = mv.state.enabled,
                    onCheckedChange = onToggle,
                    enabled = canEnable
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = p.silverBorder.copy(alpha = 0.25f))
                    Text(
                        "Category: ${ModuleCategoryLabels.display(def.category)}  •  ${def.compatibilityNote}",
                        color = p.textMuted,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                    def.settings.forEach { spec ->
                        ModuleSettingRow(
                            spec = spec,
                            current = mv.state.settings[spec.key]?.value ?: spec.defaultValue.value,
                            onChange = { type, value -> onSetSetting(spec.key, type, value) }
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onReset) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = p.accentBright, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reset Module", color = p.accentBright, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModuleSettingRow(
    spec: ModuleSettingSpec,
    current: Any?,
    onChange: (String, Any) -> Unit
) {
    val p = LocalAngelicPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        when (spec.defaultValue.type) {
            "bool" -> {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(spec.label, color = p.textPrimary, fontSize = 13.sp)
                        Text(spec.description, color = p.textMuted, fontSize = 11.sp)
                    }
                    AngelicToggle(checked = (current as? Boolean) ?: false, onCheckedChange = { onChange("bool", it) })
                }
            }
            "int" -> {
                val minV = (spec.min ?: 0.0).toFloat()
                val maxV = (spec.max ?: 100.0).toFloat()
                var sliderVal by remember(current) { mutableFloatStateOf(((current as? Number)?.toFloat() ?: minV).coerceIn(minV, maxV)) }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(spec.label, color = p.textPrimary, fontSize = 13.sp)
                    Text("${sliderVal.toInt()}", color = p.accentBright, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                AngelicSlider(
                    value = sliderVal,
                    onValueChange = { sliderVal = it },
                    onValueChangeFinished = { onChange("int", sliderVal.toInt()) },
                    valueRange = minV..maxV
                )
            }
            "choice" -> {
                val sel = (current as? String) ?: spec.choices.firstOrNull().orEmpty()
                Text(spec.label, color = p.textPrimary, fontSize = 13.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    spec.choices.forEach { choice ->
                        GlassChip(
                            label = choice.replaceFirstChar { it.uppercase() },
                            selected = choice == sel,
                            onClick = { onChange("choice", choice) }
                        )
                    }
                }
            }
            "color" -> {
                val swatches = listOf("#E9D5FF", "#A78BFA", "#FFFFFF", "#6EE7B7", "#7DD3FC", "#FCD34D", "#FCA5A5")
                val curHex = (current as? String) ?: "#E9D5FF"
                Text(spec.label, color = p.textPrimary, fontSize = 13.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    swatches.forEach { hex ->
                        val col = parseHexColor(hex)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(
                                    width = if (curHex.equals(hex, true)) 2.4.dp else 1.dp,
                                    color = if (curHex.equals(hex, true)) Color.White else p.silverBorder,
                                    shape = CircleShape
                                )
                                .clickable { onChange("color", hex) }
                        )
                    }
                }
            }
        }
    }
}
