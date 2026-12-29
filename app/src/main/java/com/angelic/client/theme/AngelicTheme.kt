package com.angelic.client.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.angelic.core.ThemeConfig
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class AngelicPalette(
    val isDark: Boolean,
    val bgDeep: Color,
    val glassPanel: Color,
    val glassRow: Color,
    val glassRowActive: Color,
    val silverBorder: Color,
    val activeBorder: Color,
    val accent: Color,
    val accentBright: Color,
    val accentGlow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val glowIntensity: Float,
    val animationIntensity: Float,
    val particlesEnabled: Boolean,
    val maxParticles: Int
)

val LocalAngelicPalette = staticCompositionLocalOf {
    AngelicPalette(
        isDark = true,
        bgDeep = Color(0xFF09070F),
        glassPanel = Color(0xDB100B1C),
        glassRow = Color(0xCC171126),
        glassRowActive = Color(0xE0211638),
        silverBorder = Color(0x9940305C),
        activeBorder = Color(0xFFB58AFF),
        accent = Color(0xFF803BFF),
        accentBright = Color(0xFFB58AFF),
        accentGlow = Color(0x70803BFF),
        textPrimary = Color(0xFFF7F2FF),
        textSecondary = Color(0xFFAAA0BE),
        textMuted = Color(0xFF7D7294),
        success = Color(0xFF6EE7B7),
        warning = Color(0xFFFCD34D),
        danger = Color(0xFFFCA5A5),
        glowIntensity = 0.78f,
        animationIntensity = 0.85f,
        particlesEnabled = true,
        maxParticles = 28
    )
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFF803BFF)): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        val value = clean.toLong(16)
        when (clean.length) {
            6 -> Color((0xFF000000L or value).toInt())
            8 -> Color(value.toInt())
            else -> fallback
        }
    } catch (_: Throwable) {
        fallback
    }
}

@Composable
fun AngelicTheme(
    themeConfig: ThemeConfig,
    animationsEnabled: Boolean,
    particlesEnabled: Boolean,
    maxParticles: Int,
    content: @Composable () -> Unit
) {
    val isDark = themeConfig.mode != "light_glass"
    val accent = remember(themeConfig.accentHex, themeConfig.mode) {
        when (themeConfig.mode) {
            "electric_blue" -> parseHexColor(themeConfig.accentHex, Color(0xFF287BFF))
            "magenta_eclipse" -> parseHexColor(themeConfig.accentHex, Color(0xFFE044FF))
            else -> parseHexColor(themeConfig.accentHex, Color(0xFF803BFF))
        }
    }
    val accentBright = remember(accent) { lerp(accent, Color.White, 0.36f) }
    val panelAlpha = themeConfig.panelOpacity.coerceIn(0.38f, 0.96f)
    val borderAlpha = themeConfig.borderIntensity.coerceIn(0.1f, 1f)
    val glow = themeConfig.glowIntensity.coerceIn(0f, 1f)
    val anim = if (animationsEnabled) themeConfig.animationIntensity.coerceIn(0f, 1f) else 0f

    val (bgColor, secondaryBg, cardBg, elevatedBg, borderHex) = when (themeConfig.mode) {
        "midnight_purple" -> listOf(Color(0xFF070511), Color(0xFF0D0820), Color(0xFF140E2E), Color(0xFF1F1644), Color(0xFF3E2E6E))
        "electric_blue" -> listOf(Color(0xFF060912), Color(0xFF0B1120), Color(0xFF111A30), Color(0xFF1A2848), Color(0xFF2F4774))
        "magenta_eclipse" -> listOf(Color(0xFF0E0510), Color(0xFF17091B), Color(0xFF210F27), Color(0xFF301739), Color(0xFF5B2F68))
        "original_angelic", "heavenly_dark_glass" -> listOf(Color(0xFF05060C), Color(0xFF0D1120), Color(0xFF141828), Color(0xFF1B1F38), Color(0xFF444E73))
        else -> listOf(Color(0xFF09070F), Color(0xFF100B1C), Color(0xFF171126), Color(0xFF211638), Color(0xFF40305C))
    }

    val palette = if (isDark) {
        AngelicPalette(
            isDark = true,
            bgDeep = bgColor,
            glassPanel = secondaryBg.copy(alpha = panelAlpha),
            glassRow = cardBg.copy(alpha = (panelAlpha + 0.04f).coerceAtMost(0.96f)),
            glassRowActive = lerp(elevatedBg, accent, 0.24f).copy(alpha = 0.90f),
            silverBorder = borderHex.copy(alpha = (0.35f + 0.55f * borderAlpha).coerceAtMost(0.92f)),
            activeBorder = accentBright.copy(alpha = (0.5f + 0.45f * borderAlpha).coerceAtMost(0.95f)),
            accent = accent,
            accentBright = accentBright,
            accentGlow = accent.copy(alpha = 0.5f * glow),
            textPrimary = Color(0xFFF7F2FF),
            textSecondary = Color(0xFFAAA0BE),
            textMuted = Color(0xFF7D7294),
            success = Color(0xFF6EE7B7),
            warning = Color(0xFFFCD34D),
            danger = Color(0xFFFCA5A5),
            glowIntensity = glow,
            animationIntensity = anim,
            particlesEnabled = particlesEnabled && anim > 0.05f,
            maxParticles = maxParticles.coerceIn(0, 64)
        )
    } else {
        AngelicPalette(
            isDark = false,
            bgDeep = Color(0xFFF2EDFC),
            glassPanel = Color(0xFFF9F6FF).copy(alpha = (panelAlpha + 0.14f).coerceAtMost(0.94f)),
            glassRow = Color(0xFFFFFFFF).copy(alpha = 0.86f),
            glassRowActive = lerp(Color.White, accent, 0.16f),
            silverBorder = Color(0xFF7E68A6).copy(alpha = 0.30f),
            activeBorder = accent.copy(alpha = 0.85f),
            accent = accent,
            accentBright = lerp(accent, Color(0xFF3B1285), 0.25f),
            accentGlow = accent.copy(alpha = 0.28f * glow),
            textPrimary = Color(0xFF1A1230),
            textSecondary = Color(0xFF534570),
            textMuted = Color(0xFF736591),
            success = Color(0xFF059669),
            warning = Color(0xFFB45309),
            danger = Color(0xFFDC2626),
            glowIntensity = glow,
            animationIntensity = anim,
            particlesEnabled = particlesEnabled && anim > 0.05f,
            maxParticles = maxParticles.coerceIn(0, 64)
        )
    }

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = Color(0xFF0A0C16),
            secondary = accentBright,
            background = palette.bgDeep,
            surface = palette.glassPanel,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            secondary = accentBright,
            background = palette.bgDeep,
            surface = palette.glassPanel,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    }

    CompositionLocalProvider(LocalAngelicPalette provides palette) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    active: Boolean = false,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val p = LocalAngelicPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = if (active) {
        Brush.linearGradient(listOf(p.activeBorder, p.accent, p.activeBorder))
    } else {
        Brush.linearGradient(
            listOf(
                p.silverBorder.copy(alpha = (p.silverBorder.alpha * 1.45f).coerceAtMost(0.65f)),
                p.silverBorder.copy(alpha = p.silverBorder.alpha * 0.55f),
                p.silverBorder.copy(alpha = p.silverBorder.alpha * 1.0f)
            )
        )
    }
    Box(
        modifier = modifier
            .then(
                if (active && p.glowIntensity > 0.05f) {
                    Modifier.shadow(
                        elevation = (14f * p.glowIntensity).dp,
                        shape = shape,
                        ambientColor = p.accent,
                        spotColor = p.accent
                    )
                } else Modifier
            )
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    listOf(
                        p.glassPanel.copy(alpha = (p.glassPanel.alpha + 0.05f).coerceAtMost(0.98f)),
                        p.glassPanel
                    )
                )
            )
            .border(width = if (active) 1.4.dp else 1.dp, brush = borderBrush, shape = shape)
            .padding(padding),
        content = content
    )
}

@Composable
fun GlassRow(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    cornerRadius: Dp = 14.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit
) {
    val p = LocalAngelicPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val bg by animateColorAsState(if (selected) p.glassRowActive else p.glassRow, label = "rowBg")
    val borderColor by animateColorAsState(
        if (selected) p.activeBorder else p.silverBorder,
        label = "rowBorder"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (selected && p.glowIntensity > 0.05f) {
                    Modifier.shadow(
                        elevation = (12f * p.glowIntensity).dp,
                        shape = shape,
                        ambientColor = p.accent,
                        spotColor = p.accent
                    )
                } else Modifier
            )
            .clip(shape)
            .background(bg)
            .border(if (selected) 1.3.dp else 0.85.dp, borderColor, shape)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
fun AngelicToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val p = LocalAngelicPalette.current
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "toggleThumb"
    )
    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> p.textMuted.copy(alpha = 0.25f)
            checked -> p.accent.copy(alpha = 0.92f)
            else -> Color(0xFF282E46).copy(alpha = if (p.isDark) 0.9f else 0.35f)
        },
        label = "toggleTrack"
    )
    val activeBrush = Brush.horizontalGradient(
        listOf(p.accent, lerp(p.accentBright, Color(0xFFE044FF), 0.35f))
    )
    Box(
        modifier = modifier
            .size(width = 48.dp, height = 26.dp)
            .then(
                if (checked && enabled && p.glowIntensity > 0.05f) {
                    Modifier.shadow(
                        elevation = (10f * p.glowIntensity).dp,
                        shape = CircleShape,
                        ambientColor = p.accentBright,
                        spotColor = p.accent
                    )
                } else Modifier
            )
            .clip(CircleShape)
            .then(
                if (checked && enabled) Modifier.background(activeBrush) else Modifier.background(trackColor)
            )
            .border(
                width = 1.dp,
                color = if (checked && enabled) p.activeBorder else p.silverBorder,
                shape = CircleShape
            )
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(if (enabled) Color.White else Color.LightGray.copy(alpha = 0.5f))
        )
    }
}

@Composable
fun AngelicSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    modifier: Modifier = Modifier
) {
    val p = LocalAngelicPalette.current
    Slider(
        value = value.coerceIn(valueRange.start, valueRange.endInclusive),
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        valueRange = valueRange,
        modifier = modifier,
        colors = SliderDefaults.colors(
            thumbColor = Color.White,
            activeTrackColor = p.accent,
            inactiveTrackColor = p.silverBorder.copy(alpha = 0.35f)
        )
    )
}

@Composable
fun AngelicDropdown(
    selectedLabel: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalAngelicPalette.current
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(p.glassRow)
                .border(0.9.dp, p.silverBorder, RoundedCornerShape(10.dp))
                .clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(selectedLabel, color = p.textPrimary, fontSize = 13.sp, maxLines = 1)
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = p.textSecondary, modifier = Modifier.size(18.dp))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(Color(0xFF14182B))
        ) {
            options.forEach { (key, label) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            label,
                            color = if (label == selectedLabel) p.accentBright else Color(0xFFF0F4FF),
                            fontWeight = if (label == selectedLabel) FontWeight.SemiBold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(key)
                    }
                )
            }
        }
    }
}

@Composable
fun GlowingLaunchButton(
    text: String,
    subtext: String?,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalAngelicPalette.current
    val infinite = rememberInfiniteTransition(label = "launchPulse")
    val pulse by if (p.animationIntensity > 0.05f) {
        infinite.animateFloat(
            initialValue = 0.65f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glowPulse"
        )
    } else {
        remember { mutableFloatStateOf(0.8f) }
    }
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .shadow(
                elevation = if (enabled) (18f * pulse * p.glowIntensity.coerceAtLeast(0.3f)).dp else 2.dp,
                shape = shape,
                ambientColor = p.accent,
                spotColor = p.accentBright
            )
            .clip(shape)
            .background(
                if (enabled) {
                    Brush.horizontalGradient(listOf(lerp(p.accent, Color(0xFF4F46E5), 0.35f), p.accent, p.accentBright))
                } else {
                    Brush.horizontalGradient(listOf(Color(0xFF282D42), Color(0xFF212639)))
                }
            )
            .border(
                width = 1.2.dp,
                color = if (enabled) Color.White.copy(alpha = 0.7f * pulse) else p.silverBorder,
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = text,
                color = if (enabled) Color(0xFF0A0B14) else p.textMuted,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                letterSpacing = 1.2.sp
            )
            if (!subtext.isNullOrBlank()) {
                Text(
                    text = subtext,
                    color = if (enabled) Color(0xFF141528).copy(alpha = 0.8f) else p.textMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

private data class Particle(
    val x: Float,
    val y: Float,
    val speedY: Float,
    val drift: Float,
    val size: Float,
    val phase: Float,
    val isFeather: Boolean
)

@Composable
fun FeatherParticleField(
    modifier: Modifier = Modifier,
    count: Int = 24,
    enabled: Boolean = true,
    tint: Color = Color(0xFFE9E3FF)
) {
    if (!enabled || count <= 0) return
    val particles = remember(count) {
        val rng = Random(42)
        List(count) { i ->
            Particle(
                x = rng.nextFloat(),
                y = rng.nextFloat(),
                speedY = 0.012f + rng.nextFloat() * 0.024f,
                drift = 0.01f + rng.nextFloat() * 0.025f,
                size = if (i % 4 == 0) 6f + rng.nextFloat() * 6f else 1.5f + rng.nextFloat() * 2.5f,
                phase = rng.nextFloat() * 6.283f,
                isFeather = i % 4 == 0
            )
        }
    }
    val infinite = rememberInfiniteTransition(label = "particles")
    val t by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(tween(220000, easing = LinearEasing)),
        label = "t"
    )
    Canvas(modifier = modifier.fillMaxSize()) {
        particles.forEach { pt ->
            val py = ((pt.y + t * pt.speedY * 2.2f) % 1.08f) - 0.04f
            val px = (pt.x + sin(t * 1.4f + pt.phase) * pt.drift).coerceIn(0f, 1f)
            val cx = px * size.width
            val cy = py * size.height
            val alpha = (0.2f + 0.35f * (0.5f + 0.5f * cos(t * 2f + pt.phase))).coerceIn(0.12f, 0.58f)
            if (pt.isFeather) {
                val angle = sin(t * 1.5f + pt.phase) * 28f
                rotate(degrees = angle, pivot = Offset(cx, cy)) {
                    drawOval(
                        color = tint.copy(alpha = alpha * 0.85f),
                        topLeft = Offset(cx - pt.size * 1.2f, cy - pt.size * 0.38f),
                        size = androidx.compose.ui.geometry.Size(pt.size * 2.4f, pt.size * 0.76f)
                    )
                }
            } else {
                drawCircle(color = tint.copy(alpha = alpha), radius = pt.size, center = Offset(cx, cy))
            }
        }
    }
}

@Composable
fun GlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalAngelicPalette.current
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) p.accent.copy(alpha = 0.28f) else p.glassRow)
            .border(1.dp, if (selected) p.activeBorder else p.silverBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) p.textPrimary else p.textSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
fun AngelicStatusBadge(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .border(0.8.dp, color.copy(alpha = 0.5f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(label, color = color, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
