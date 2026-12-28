package com.angelic.client

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.angelic.client.theme.FeatherParticleField
import com.angelic.core.AngelicBridge
import com.angelic.core.AngelicCrashLogger
import kotlinx.coroutines.delay
import org.levimc.launcher.BuildConfig
import org.levimc.launcher.R
import org.levimc.launcher.preloader.PreloaderSignatureRulesManager
import org.levimc.launcher.util.LauncherStorage

/**
 * Opening animation splash screen for ANGELIC.
 * Sequence:
 * 1. Midnight obsidian sky fades in with subtle moonlit vignette & floating feathers.
 * 2. Expanding lavender halo ring bursts gently behind the winged emblem.
 * 3. Metallic winged ANGELIC wordmark emerges with a luminous sheen sweep.
 * 4. "Minecraft Bedrock Client" subtitle appears, then transitions into AngelicMainActivity.
 * Tap anywhere to skip. Respects `opening_animation_enabled` & reduced animations.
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

            AngelicCrashLogger.breadcrumb("AngelicSplashActivity: AngelicBridge.ensureInitialized")
            val snapshot = AngelicBridge.ensureInitialized(app)
            val animateOpening = snapshot.config.general.openingAnimationEnabled &&
                snapshot.config.performance.uiAnimationsEnabled

            if (!animateOpening) {
                AngelicCrashLogger.breadcrumb("AngelicSplashActivity: animation disabled, opening main")
                openMain()
                return
            }

            val particlesOn = snapshot.config.performance.backgroundParticles
            val maxParticles = snapshot.config.performance.maxParticleCount.coerceIn(10, 32)

            AngelicCrashLogger.breadcrumb("AngelicSplashActivity: setContent")
            setContent {
                AngelicOpeningAnimation(
                    particlesEnabled = particlesOn,
                    maxParticles = maxParticles,
                    version = BuildConfig.VERSION_NAME,
                    onFinished = { openMain() }
                )
            }
            AngelicCrashLogger.breadcrumb("AngelicSplashActivity.onCreate complete")
        } catch (t: Throwable) {
            AngelicCrashLogger.handleFatalAndShow(this, "AngelicSplashActivity.onCreate", t)
            finish()
        }
    }

    private fun openMain() {
        if (navigated || isFinishing || isDestroyed) return
        navigated = true
        try {
            AngelicCrashLogger.breadcrumb("AngelicSplashActivity.openMain")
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
private fun AngelicOpeningAnimation(
    particlesEnabled: Boolean,
    maxParticles: Int,
    version: String,
    onFinished: () -> Unit
) {
    val bgAlpha = remember { Animatable(0f) }
    val ringProgress = remember { Animatable(0f) }
    val emblemScale = remember { Animatable(0.68f) }
    val emblemAlpha = remember { Animatable(0f) }
    val wordmarkAlpha = remember { Animatable(0f) }
    val wordmarkOffsetY = remember { Animatable(24f) }
    val shimmerX = remember { Animatable(-0.6f) }
    val subtitleAlpha = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        bgAlpha.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
        emblemAlpha.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        emblemScale.animateTo(1.0f, spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessLow))
        ringProgress.animateTo(1f, tween(780, easing = FastOutSlowInEasing))
        wordmarkAlpha.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
        wordmarkOffsetY.animateTo(0f, tween(480, easing = FastOutSlowInEasing))
        subtitleAlpha.animateTo(1f, tween(350))
        shimmerX.animateTo(1.6f, tween(750, easing = LinearEasing))
        delay(260)
        exitAlpha.animateTo(0f, tween(300))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF04050B))
            .alpha(exitAlpha.value)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onFinished() },
        contentAlignment = Alignment.Center
    ) {
        // Subtle moonlit backdrop fade-in
        Image(
            painter = painterResource(R.drawable.angelic_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.32f * bgAlpha.value)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0x337C5CFF), Color(0xCC060812), Color(0xFF04050B)),
                        radius = 1200f
                    )
                )
        )

        // Drifting angelic feathers & starlight
        FeatherParticleField(count = maxParticles, enabled = particlesEnabled)

        // Expanding luminous halo ring
        Canvas(modifier = Modifier.size(340.dp)) {
            val p = ringProgress.value
            if (p > 0f) {
                val radius = (size.minDimension * 0.22f) + (size.minDimension * 0.36f * p)
                drawCircle(
                    color = Color(0xFFC4B5FD).copy(alpha = (1f - p) * 0.55f),
                    radius = radius,
                    style = Stroke(width = 3.dp.toPx() * (1f - p * 0.6f))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0x66A78BFA).copy(alpha = (1f - p) * 0.5f), Color.Transparent),
                        center = center,
                        radius = radius * 1.15f
                    ),
                    radius = radius * 1.15f
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(R.drawable.angelic_emblem),
                contentDescription = "ANGELIC Emblem",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(124.dp)
                    .scale(emblemScale.value)
                    .alpha(emblemAlpha.value)
            )
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .offset(y = wordmarkOffsetY.value.dp)
                    .alpha(wordmarkAlpha.value)
                    .widthIn(max = 320.dp)
                    .height(92.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.angelic_wordmark),
                    contentDescription = "ANGELIC",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                // Diagonal light gleam sweep
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sx = shimmerX.value * size.width
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.22f), Color.Transparent),
                            start = Offset(sx - 90f, 0f),
                            end = Offset(sx + 90f, size.height)
                        ),
                        blendMode = BlendMode.Plus
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "MINECRAFT BEDROCK CLIENT",
                color = Color(0xFFC4B5FD).copy(alpha = 0.86f * subtitleAlpha.value),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 3.2.sp
            )
        }

        Text(
            text = "v$version  •  Tap to skip",
            color = Color(0xFF9AA3BD).copy(alpha = 0.55f * subtitleAlpha.value),
            fontSize = 11.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 26.dp)
        )
    }
}
