package com.angelic.client.theme

import android.os.Build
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.angelic.core.ThemeConfig
import org.levimc.launcher.R
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class AngelicPalette(
    val isDark: Boolean,
    val bgDeep: Color,
    val bgCharcoal: Color,
    val glassPanel: Color,
    val glassRow: Color,
    val glassRowActive: Color,
    val silverBorder: Color,
    val purpleBorder: Color,
    val activeBorder: Color,
    val accent: Color,
    val accentBright: Color,
    val accentDeep: Color,
    val accentGlow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val blurEnabled: Boolean,
    val blurIntensity: Float,
    val bloomEnabled: Boolean,
    val bloomIntensity: Float,
    val glowIntensity: Float,
    val animationIntensity: Float,
    val reducedMotion: Boolean,
    val lowPerformanceMode: Boolean,
    val particlesEnabled: Boolean,
    val maxParticles: Int
)

val LocalAngelicPalette = staticCompositionLocalOf {
    AngelicPalette(
        isDark = true,
        bgDeep = Color(0xFF06040D),
        bgCharcoal = Color(0xFF0D0A1A),
        glassPanel = Color(0xB30F0B20),
        glassRow = Color(0xAD151029),
        glassRowActive = Color(0xD62A1B52),
        silverBorder = Color(0x38D4C7FF),
        purpleBorder = Color(0x528B5CF6),
        activeBorder = Color(0xFFE2D4FF),
        accent = Color(0xFF9B5CFF),
        accentBright = Color(0xFFCDB8FF),
        accentDeep = Color(0xFF5B21B6),
        accentGlow = Color(0x669B5CFF),
        textPrimary = Color(0xFFF8F6FF),
        textSecondary = Color(0xFFB8B2D4),
        textMuted = Color(0xFF837BA3),
        success = Color(0xFF4ADE80),
        warning = Color(0xFFFBBF24),
        danger = Color(0xFFF87171),
        blurEnabled = true,
        blurIntensity = 0.62f,
        bloomEnabled = true,
        bloomIntensity = 0.72f,
        glowIntensity = 0.72f,
        animationIntensity = 0.85f,
        reducedMotion = false,
        lowPerformanceMode = false,
        particlesEnabled = true,
        maxParticles = 24
    )
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFF9B5CFF)): Color {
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
    lowPerformanceMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = themeConfig.mode != "light_glass"
    val accent = remember(themeConfig.accentHex) { parseHexColor(themeConfig.accentHex) }
    val accentBright = remember(accent) { lerp(accent, Color.White, 0.36f) }
    val accentDeep = remember(accent) { lerp(accent, Color(0xFF1E103B), 0.55f) }
    val panelAlpha = themeConfig.panelOpacity.coerceIn(0.38f, 0.96f)
    val effectiveReduced = themeConfig.reducedMotion || lowPerformanceMode || !animationsEnabled
    val effectiveBlur = themeConfig.blurEnabled && !lowPerformanceMode
    val blurStrength = if (effectiveBlur) themeConfig.blurIntensity.coerceIn(0f, 1f) else 0f
    val effectiveBloom = themeConfig.bloomEnabled && !lowPerformanceMode
    val bloomStrength = if (effectiveBloom) themeConfig.bloomIntensity.coerceIn(0f, 1f) else 0f
    val anim = if (!effectiveReduced) themeConfig.animationIntensity.coerceIn(0f, 1f) else 0f

    val palette = if (isDark) {
        AngelicPalette(
            isDark = true,
            bgDeep = Color(0xFF06040D),
            bgCharcoal = Color(0xFF0D0A1A),
            glassPanel = Color(0xFF0F0B20).copy(alpha = if (effectiveBlur) panelAlpha else (panelAlpha + 0.14f).coerceAtMost(0.96f)),
            glassRow = Color(0xFF151029).copy(alpha = (panelAlpha + 0.04f).coerceAtMost(0.94f)),
            glassRowActive = lerp(Color(0xFF1C1338), accent, 0.32f).copy(alpha = 0.88f),
            silverBorder = Color(0xFFD4C7FF).copy(alpha = 0.18f),
            purpleBorder = accent.copy(alpha = 0.34f + bloomStrength * 0.22f),
            activeBorder = accentBright.copy(alpha = 0.86f),
            accent = accent,
            accentBright = accentBright,
            accentDeep = accentDeep,
            accentGlow = accent.copy(alpha = 0.48f * bloomStrength),
            textPrimary = Color(0xFFF8F6FF),
            textSecondary = Color(0xFFB8B2D4),
            textMuted = Color(0xFF837BA3),
            success = Color(0xFF4ADE80),
            warning = Color(0xFFFBBF24),
            danger = Color(0xFFF87171),
            blurEnabled = effectiveBlur,
            blurIntensity = blurStrength,
            bloomEnabled = effectiveBloom,
            bloomIntensity = bloomStrength,
            glowIntensity = bloomStrength,
            animationIntensity = anim,
            reducedMotion = effectiveReduced,
            lowPerformanceMode = lowPerformanceMode,
            particlesEnabled = particlesEnabled && !lowPerformanceMode && anim > 0.05f,
            maxParticles = if (lowPerformanceMode) 0 else maxParticles.coerceIn(0, 64)
        )
    } else {
        AngelicPalette(
            isDark = false,
            bgDeep = Color(0xFFEEEAF9),
            bgCharcoal = Color(0xFFE4DEF5),
            glassPanel = Color(0xFFFAF8FF).copy(alpha = (panelAlpha + 0.16f).coerceAtMost(0.95f)),
            glassRow = Color(0xFFFFFFFF).copy(alpha = 0.84f),
            glassRowActive = lerp(Color.White, accent, 0.20f),
            silverBorder = Color(0xFF6D28D9).copy(alpha = 0.18f),
            purpleBorder = accent.copy(alpha = 0.34f),
            activeBorder = accent.copy(alpha = 0.88f),
            accent = accent,
            accentBright = lerp(accent, Color(0xFF3B0764), 0.30f),
            accentDeep = lerp(accent, Color(0xFF2E1065), 0.40f),
            accentGlow = accent.copy(alpha = 0.26f * bloomStrength),
            textPrimary = Color(0xFF140E26),
            textSecondary = Color(0xFF4A4068),
            textMuted = Color(0xFF6D638A),
            success = Color(0xFF16A34A),
            warning = Color(0xFFD97706),
            danger = Color(0xFFDC2626),
            blurEnabled = effectiveBlur,
            blurIntensity = blurStrength,
            bloomEnabled = effectiveBloom,
            bloomIntensity = bloomStrength,
            glowIntensity = bloomStrength,
            animationIntensity = anim,
            reducedMotion = effectiveReduced,
            lowPerformanceMode = lowPerformanceMode,
            particlesEnabled = particlesEnabled && !lowPerformanceMode && anim > 0.05f,
            maxParticles = if (lowPerformanceMode) 0 else maxParticles.coerceIn(0, 64)
        )
    }

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = Color.White,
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

/**
 * Persistent full-window composited backdrop placed OUTSIDE screen navigation/Crossfade
 * so subtle glass blur, ambient neon-violet bloom, and particles never flicker or reset
 * when switching tabs, categories, dialogs, or pressing Back.
 */
@Composable
fun AngelicPersistentBackdrop(modifier: Modifier = Modifier) {
    val p = LocalAngelicPalette.current
    val supportsRenderBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val blurDp = if (p.blurEnabled && supportsRenderBlur) (2f + p.blurIntensity * 14f).dp else 0.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(p.bgDeep)
    ) {
        Image(
            painter = painterResource(R.drawable.angelic_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .then(if (blurDp > 0.dp) Modifier.blur(blurDp) else Modifier)
                .alpha(if (p.isDark) 0.92f else 0.16f)
        )

        // Subtle ambient bloom blobs (lightweight radial drawBehind, zero offscreen passes)
        if (p.bloomEnabled && p.bloomIntensity > 0.04f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val b = p.bloomIntensity
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(p.accent.copy(alpha = 0.22f * b), Color.Transparent),
                                center = Offset(size.width * 0.12f, size.height * 0.88f),
                                radius = size.maxDimension * 0.42f
                            ),
                            radius = size.maxDimension * 0.42f,
                            center = Offset(size.width * 0.12f, size.height * 0.88f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(p.accent.copy(alpha = 0.18f * b), Color.Transparent),
                                center = Offset(size.width * 0.86f, size.height * 0.16f),
                                radius = size.maxDimension * 0.38f
                            ),
                            radius = size.maxDimension * 0.38f,
                            center = Offset(size.width * 0.86f, size.height * 0.16f)
                        )
                    }
            )
        }

        // Frosted scrim ensures crisp text contrast on API 28-30 fallback and API 31+ alike
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (p.isDark) {
                        val scrimExtra = if (p.blurEnabled && !supportsRenderBlur) p.blurIntensity * 0.18f else 0f
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF06040D).copy(alpha = (0.42f + scrimExtra).coerceAtMost(0.75f)),
                                Color(0xFF070511).copy(alpha = (0.56f + scrimExtra).coerceAtMost(0.82f)),
                                Color(0xFF05030B).copy(alpha = (0.72f + scrimExtra).coerceAtMost(0.90f))
                            )
                        )
                    } else {
                        Brush.verticalGradient(listOf(Color(0xD6F4F1FC), Color(0xE8ECE7FA)))
                    }
                )
        )

        FeatherParticleField(
            count = p.maxParticles,
            enabled = p.particlesEnabled,
            tint = if (p.isDark) Color(0xFFE9DDFF) else p.accent
        )
    }
}

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    active: Boolean = false,
    padding: PaddingValues = PaddingValues(14.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val p = LocalAngelicPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = if (active) {
        Brush.linearGradient(listOf(p.activeBorder, p.accent, p.purpleBorder))
    } else {
        Brush.linearGradient(
            listOf(
                p.purpleBorder.copy(alpha = (p.purpleBorder.alpha * 1.15f).coerceAtMost(0.72f)),
                p.silverBorder.copy(alpha = p.silverBorder.alpha * 0.55f),
                p.purpleBorder.copy(alpha = p.purpleBorder.alpha * 0.85f)
            )
        )
    }
    Box(
        modifier = modifier
            .then(
                if (active && p.bloomEnabled && p.bloomIntensity > 0.05f) {
                    Modifier.shadow(
                        elevation = (14f * p.bloomIntensity).dp,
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
                        p.glassPanel.copy(alpha = (p.glassPanel.alpha + 0.06f).coerceAtMost(0.96f)),
                        p.glassPanel
                    )
                )
            )
            .border(width = if (active) 1.3.dp else 0.9.dp, brush = borderBrush, shape = shape)
            .padding(padding),
        content = content
    )
}

@Composable
fun GlassRow(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    cornerRadius: Dp = 14.dp,
    padding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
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
                if (selected && p.bloomEnabled && p.bloomIntensity > 0.05f) {
                    Modifier.shadow(
                        elevation = (12f * p.bloomIntensity).dp,
                        shape = shape,
                        ambientColor = p.accent,
                        spotColor = p.accent
                    )
                } else Modifier
            )
            .clip(shape)
            .background(
                if (selected) {
                    Brush.horizontalGradient(listOf(p.accent.copy(alpha = 0.86f), p.accentDeep.copy(alpha = 0.82f)))
                } else {
                    Brush.horizontalGradient(listOf(bg, bg))
                }
            )
            .border(if (selected) 1.2.dp else 0.85.dp, borderColor, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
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
        animationSpec = if (p.reducedMotion) snap() else spring(stiffness = Spring.StiffnessMediumLow),
        label = "toggleThumb"
    )
    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> p.textMuted.copy(alpha = 0.25f)
            checked -> p.accent.copy(alpha = 0.94f)
            else -> Color(0xFF231C3A).copy(alpha = if (p.isDark) 0.92f else 0.32f)
        },
        label = "toggleTrack"
    )
    Box(
        modifier = modifier
            .size(width = 48.dp, height = 26.dp)
            .then(
                if (checked && enabled && p.bloomEnabled && p.bloomIntensity > 0.05f) {
                    Modifier.shadow(
                        elevation = (10f * p.bloomIntensity).dp,
                        shape = CircleShape,
                        ambientColor = p.accentBright,
                        spotColor = p.accent
                    )
                } else Modifier
            )
            .clip(CircleShape)
            .background(trackColor)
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
                .border(0.9.dp, p.purpleBorder, RoundedCornerShape(10.dp))
                .clickable { expanded = true }
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(selectedLabel, color = p.textPrimary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = p.textSecondary, modifier = Modifier.size(16.dp))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(Color(0xFF150F2B))
                .border(0.8.dp, p.purpleBorder, RoundedCornerShape(8.dp))
        ) {
            options.forEach { (key, label) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            label,
                            color = if (label == selectedLabel) p.accentBright else Color(0xFFF3EEFF),
                            fontWeight = if (label == selectedLabel) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 13.sp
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
    subtext: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalAngelicPalette.current
    val pulse = if (!p.reducedMotion && p.animationIntensity > 0.05f && enabled) {
        val infinite = rememberInfiniteTransition(label = "launchPulse")
        infinite.animateFloat(
            initialValue = 0.70f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(1700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glowPulse"
        ).value
    } else 0.85f

    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .then(
                if (enabled && p.bloomEnabled) {
                    Modifier.shadow(
                        elevation = (18f * pulse * p.bloomIntensity.coerceAtLeast(0.25f)).dp,
                        shape = shape,
                        ambientColor = p.accent,
                        spotColor = p.accentBright
                    )
                } else Modifier
            )
            .clip(shape)
            .background(
                if (enabled) {
                    Brush.horizontalGradient(
                        listOf(
                            lerp(p.accent, Color(0xFF4C1D95), 0.35f),
                            p.accent,
                            lerp(p.accent, p.accentBright, 0.45f)
                        )
                    )
                } else {
                    Brush.horizontalGradient(listOf(Color(0xFF241E36), Color(0xFF1A1529)))
                }
            )
            .border(
                width = 1.1.dp,
                color = if (enabled) Color.White.copy(alpha = 0.52f * pulse) else p.silverBorder,
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = text,
                color = if (enabled) Color.White else p.textMuted,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = 0.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtext.isNullOrBlank()) {
                Text(
                    text = subtext,
                    color = if (enabled) Color.White.copy(alpha = 0.82f) else p.textMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
    count: Int = 20,
    enabled: Boolean = true,
    tint: Color = Color(0xFFE9DDFF)
) {
    if (!enabled || count <= 0) return
    val particles = remember(count) {
        val rng = Random(42)
        List(count) { i ->
            Particle(
                x = rng.nextFloat(),
                y = rng.nextFloat(),
                speedY = 0.011f + rng.nextFloat() * 0.022f,
                drift = 0.008f + rng.nextFloat() * 0.020f,
                size = if (i % 5 == 0) 5f + rng.nextFloat() * 5f else 1.4f + rng.nextFloat() * 2.2f,
                phase = rng.nextFloat() * 6.283f,
                isFeather = i % 5 == 0
            )
        }
    }
    val infinite = rememberInfiniteTransition(label = "particles")
    val t by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(tween(240000, easing = LinearEasing)),
        label = "t"
    )
    Canvas(modifier = modifier.fillMaxSize()) {
        particles.forEach { pt ->
            val py = ((pt.y + t * pt.speedY * 2.0f) % 1.08f) - 0.04f
            val px = (pt.x + sin(t * 1.4f + pt.phase) * pt.drift).coerceIn(0f, 1f)
            val cx = px * size.width
            val cy = py * size.height
            val alpha = (0.16f + 0.30f * (0.5f + 0.5f * cos(t * 2f + pt.phase))).coerceIn(0.10f, 0.48f)
            if (pt.isFeather) {
                val angle = sin(t * 1.5f + pt.phase) * 28f
                rotate(degrees = angle, pivot = Offset(cx, cy)) {
                    drawOval(
                        color = tint.copy(alpha = alpha * 0.72f),
                        topLeft = Offset(cx - pt.size * 1.2f, cy - pt.size * 0.36f),
                        size = androidx.compose.ui.geometry.Size(pt.size * 2.4f, pt.size * 0.72f)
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
            .background(if (selected) p.accent.copy(alpha = 0.30f) else p.glassRow)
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
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AngelicStatusBadge(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .border(0.8.dp, color.copy(alpha = 0.52f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(label, color = color, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
