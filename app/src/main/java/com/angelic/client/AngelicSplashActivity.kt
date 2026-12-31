package com.angelic.client

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.angelic.core.AngelicBridge
import com.angelic.core.AngelicCrashLogger
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.levimc.launcher.BuildConfig
import org.levimc.launcher.R
import org.levimc.launcher.preloader.PreloaderSignatureRulesManager
import org.levimc.launcher.util.LauncherStorage

/**
 * ANGELIC v2.1.0 6-Stage Startup Animation:
 * 1. Midnight-black screen (#04030A).
 * 2. Subtle radial neon-violet glow blooms outward.
 * 3. New winged-A halo emblem gradually materializes.
 * 4. Soft lavender diagonal light sweeps smoothly across the emblem.
 * 5. Crisp "ANGELIC" + "BEDROCK CLIENT" branding fades in.
 * 6. Smooth transition into AngelicMainActivity (runs once per launch, never restarts on tab changes).
 *
 * Tap anywhere to skip. Respects opening_animation_enabled, reduced_motion, and low_performance_mode.
 */
@SuppressLint("CustomSplashScreen")
class AngelicSplashActivity : ComponentActivity() {

    private var navigated = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            AngelicCrashLogger.breadcrumb("AngelicSplashActivity.onCreate start")
            try {
                WindowCompat.setDecorFitsSystemWindows(window, false)
            } catch (_: Throwable) {
            }

            val app = applicationContext
            Thread {
                try {
                    LauncherStorage.ensureNoMedia(app)
                } catch (t: Throwable) {
                    AngelicCrashLogger.recordNonFatal(app, "LauncherStorage.ensureNoMedia", t)
                }
                try {
                    PreloaderSignatureRulesManager.refreshOnLauncherStart(app)
                } catch (t: Throwable) {
                    AngelicCrashLogger.recordNonFatal(app, "PreloaderSignatureRulesManager.refresh", t)
                }
            }.apply {
                name = "angelic-storage-warmup"
                isDaemon = true
                start()
            }

            val snapshot = AngelicBridge.ensureInitialized(app)
            val skipAnim = !snapshot.config.general.openingAnimationEnabled ||
                !snapshot.config.performance.uiAnimationsEnabled ||
                snapshot.config.theme.reducedMotion ||
                snapshot.config.performance.lowPerformanceMode

            if (skipAnim) {
                openMain()
                return
            }

            val bloomOn = snapshot.config.theme.bloomEnabled
            val bloomStrength = snapshot.config.theme.bloomIntensity.coerceIn(0f, 1f)

            setContent {
                AngelicV21StartupSequence(
                    bloomEnabled = bloomOn,
                    bloomIntensity = bloomStrength,
                    version = BuildConfig.VERSION_NAME,
                    onFinished = { openMain() }
                )
            }
        } catch (t: Throwable) {
            AngelicCrashLogger.handleFatalAndShow(this, "AngelicSplashActivity.onCreate", t)
            finish()
        }
    }

    private fun openMain() {
        if (navigated || isFinishing || isDestroyed) return
        navigated = true
        try {
            startActivity(Intent(this, AngelicMainActivity::class.java))
            finish()
            @Suppress("DEPRECATION")
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        } catch (t: Throwable) {
            AngelicCrashLogger.handleFatalAndShow(this, "AngelicSplashActivity.openMain", t)
            finish()
        }
    }
}

@Composable
private fun AngelicV21StartupSequence(
    bloomEnabled: Boolean,
    bloomIntensity: Float,
    version: String,
    onFinished: () -> Unit
) {
    // Stage 1..6 animatables (lightweight, GPU-friendly, fast ~1.9s total)
    val glowAlpha = remember { Animatable(0f) }       // Stage 2: Purple glow
    val emblemAlpha = remember { Animatable(0f) }     // Stage 3: Emblem materialize
    val emblemScale = remember { Animatable(0.86f) }
    val sweepX = remember { Animatable(-0.8f) }       // Stage 4: Lavender light pass
    val brandAlpha = remember { Animatable(0f) }      // Stage 5: ANGELIC / BEDROCK CLIENT
    val brandOffsetY = remember { Animatable(12f) }
    val exitAlpha = remember { Animatable(1f) }       // Stage 6: Smooth fade out

    LaunchedEffect(Unit) {
        // Stage 1: brief pure midnight-black beat
        delay(120)
        // Stage 2: subtle violet glow rises
        glowAlpha.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        // Stage 3: winged-A emblem materializes smoothly in parallel
        launch { emblemAlpha.animateTo(1f, tween(480, easing = FastOutSlowInEasing)) }
        emblemScale.animateTo(1.0f, tween(520, easing = FastOutSlowInEasing))
        // Stage 4 & 5: lavender sheen sweeps across while branding fades in
        launch {
            sweepX.animateTo(1.8f, tween(620, easing = FastOutSlowInEasing))
        }
        delay(140)
        launch { brandOffsetY.animateTo(0f, tween(360, easing = FastOutSlowInEasing)) }
        brandAlpha.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        delay(280)
        // Stage 6: seamless fade into launcher
        exitAlpha.animateTo(0f, tween(240, easing = LinearEasing))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF04030A))
            .alpha(exitAlpha.value)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onFinished() },
        contentAlignment = Alignment.Center
    ) {
        // Stage 2: Controlled neon-violet radial glow
        if (bloomEnabled && bloomIntensity > 0.02f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strength = glowAlpha.value * bloomIntensity
                val radius = size.minDimension * 0.62f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF8B5CF6).copy(alpha = 0.28f * strength),
                            Color(0xFF4C1D95).copy(alpha = 0.12f * strength),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Stage 3 & 4: Emblem materialization + diagonal lavender light sweep
            Box(
                modifier = Modifier
                    .size(138.dp)
                    .scale(emblemScale.value)
                    .alpha(emblemAlpha.value),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.angelic_emblem),
                    contentDescription = "ANGELIC Emblem",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = 0.99f }
                ) {
                    val sx = sweepX.value * size.width
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFFE9DDFF).copy(alpha = 0.28f),
                                Color.Transparent
                            ),
                            start = Offset(sx - size.width * 0.26f, 0f),
                            end = Offset(sx + size.width * 0.26f, size.height)
                        ),
                        blendMode = BlendMode.Plus
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Stage 5: Crisp branding typography
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset(y = brandOffsetY.value.dp)
                    .alpha(brandAlpha.value)
            ) {
                Text(
                    text = "ANGELIC",
                    color = Color(0xFFF8F6FF),
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 6.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "BEDROCK CLIENT",
                    color = Color(0xFFCDB8FF).copy(alpha = 0.85f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 3.8.sp
                )
            }
        }

        Text(
            text = "v$version  •  Tap to skip",
            color = Color(0xFF9E94C4).copy(alpha = 0.45f * brandAlpha.value),
            fontSize = 10.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 22.dp)
        )
    }
}
