package dev.tacet.debloater.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.FrameRateCategory
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.preferredFrameRate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tacet.debloater.ui.theme.TacetMotion
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI

/**
 * Choreographed Material 3 Expressive launch animation (~2.15s) seamlessly taking over
 * from the Android SplashScreen with live dynamic system colors and tap-to-skip.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TacetLaunchOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val animationsDisabled = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }

    val spatialSpring = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val fastSpatialSpring = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val effectsSpring = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val slowEffectsSpring = MaterialTheme.motionScheme.slowEffectsSpec<Float>()

    var skipRequested by remember { mutableStateOf(false) }

    val logoScale = remember { Animatable(0.84f) }
    val badgeMorph = remember { Animatable(0.95f) }
    val badgeRotation = remember { Animatable(-28f) }
    val arcProgress = remember { Animatable(0.18f) }
    val slashProgress = remember { Animatable(0f) }
    val wavePhase = remember { Animatable(0f) }
    val waveEnergy = remember { Animatable(0.95f) }
    val rippleProgress = remember { Animatable(0f) }
    val rippleAlpha = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(26f) }
    val badgeAlpha = remember { Animatable(0f) }
    val badgeOffsetY = remember { Animatable(18f) }
    val emblemShiftY = remember { Animatable(0f) }
    val auraAlpha = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(1f) }
    val overlayScale = remember { Animatable(1f) }

    LaunchedEffect(animationsDisabled) {
        if (animationsDisabled) {
            logoScale.snapTo(1f)
            badgeMorph.snapTo(0.42f)
            badgeRotation.snapTo(0f)
            arcProgress.snapTo(1f)
            slashProgress.snapTo(1f)
            waveEnergy.snapTo(0f)
            titleAlpha.snapTo(1f)
            titleOffsetY.snapTo(0f)
            badgeAlpha.snapTo(1f)
            badgeOffsetY.snapTo(0f)
            delay(180L)
            onFinished()
            return@LaunchedEffect
        }

        coroutineScope {
            // Ambient tonal aura & initial harmonic oscillation
            launch {
                auraAlpha.animateTo(1f, animationSpec = tween(650, easing = FastOutSlowInEasing))
            }
            launch {
                wavePhase.animateTo(
                    targetValue = 4.5f * PI.toFloat(),
                    animationSpec = tween(durationMillis = 980, easing = LinearEasing),
                )
            }

            // Stage 1: Expressive M3 badge morph + orbital arcs sweep
            launch {
                logoScale.animateTo(1.04f, animationSpec = spatialSpring)
                logoScale.animateTo(1f, animationSpec = effectsSpring)
            }
            launch {
                badgeRotation.animateTo(0f, animationSpec = spatialSpring)
            }
            launch {
                badgeMorph.animateTo(0.42f, animationSpec = spatialSpring)
            }
            launch {
                arcProgress.animateTo(1f, animationSpec = tween(720, easing = FastOutSlowInEasing))
            }

            // Stage 2: Precision silence slash sweeps across & silences wave energy
            launch {
                delay(460L)
                slashProgress.animateTo(1f, animationSpec = tween(540, easing = FastOutSlowInEasing))
            }
            launch {
                delay(650L)
                waveEnergy.animateTo(0f, animationSpec = effectsSpring)
            }
            launch {
                delay(620L)
                rippleAlpha.snapTo(0.45f)
                launch {
                    rippleProgress.animateTo(1f, animationSpec = tween(780, easing = FastOutSlowInEasing))
                }
                launch {
                    rippleAlpha.animateTo(0f, animationSpec = tween(760, easing = FastOutSlowInEasing))
                }
            }

            // Stage 3: Emblem lifts slightly as "Tacet" + "SILENCE THE BLOAT" lockup springs in
            launch {
                delay(920L)
                launch {
                    emblemShiftY.animateTo(-14f, animationSpec = spatialSpring)
                }
                launch {
                    titleAlpha.animateTo(1f, animationSpec = effectsSpring)
                }
                launch {
                    titleOffsetY.animateTo(0f, animationSpec = spatialSpring)
                }
            }
            launch {
                delay(1100L)
                launch {
                    badgeAlpha.animateTo(1f, animationSpec = effectsSpring)
                }
                launch {
                    badgeOffsetY.animateTo(0f, animationSpec = fastSpatialSpring)
                }
            }
        }

        // Hold final hero lockup briefly before smoothly revealing the app
        delay(560L)
        coroutineScope {
            launch {
                overlayScale.animateTo(1.04f, animationSpec = slowEffectsSpring)
            }
            launch {
                overlayAlpha.animateTo(0f, animationSpec = slowEffectsSpring)
            }
        }
        onFinished()
    }

    LaunchedEffect(skipRequested) {
        if (skipRequested) {
            coroutineScope {
                launch {
                    overlayScale.animateTo(1.03f, animationSpec = tween(180, easing = FastOutSlowInEasing))
                }
                launch {
                    overlayAlpha.animateTo(0f, animationSpec = tween(180, easing = FastOutSlowInEasing))
                }
            }
            onFinished()
        }
    }

    val surfaceColor = MaterialTheme.colorScheme.surface
    val primaryGlow = MaterialTheme.colorScheme.primaryContainer
    val tertiaryGlow = MaterialTheme.colorScheme.tertiaryContainer
    val ringPulseColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxSize()
            .preferredFrameRate(FrameRateCategory.High)
            .semantics { contentDescription = "Tacet launch animation" }
            .graphicsLayer {
                alpha = overlayAlpha.value
                scaleX = overlayScale.value
                scaleY = overlayScale.value
            }
            .background(surfaceColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                skipRequested = true
            },
        contentAlignment = Alignment.Center,
    ) {
        // Dynamic tonal radial aura & expanding silence ripple
        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxDim = size.maxDimension
            val aura = auraAlpha.value
            if (aura > 0.01f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryGlow.copy(alpha = 0.42f * aura),
                            tertiaryGlow.copy(alpha = 0.16f * aura),
                            surfaceColor.copy(alpha = 0f),
                        ),
                        center = center,
                        radius = maxDim * 0.46f,
                    ),
                    radius = maxDim * 0.46f,
                    center = center,
                )
            }

            val rAlpha = rippleAlpha.value
            if (rAlpha > 0.01f) {
                val radius = (58.dp.toPx()) + (maxDim * 0.24f * rippleProgress.value)
                drawCircle(
                    color = ringPulseColor.copy(alpha = rAlpha),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2.5.dp.toPx()),
                )
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            TacetLogoMark(
                modifier = Modifier
                    .size(132.dp)
                    .offset { IntOffset(0, emblemShiftY.value.dp.roundToPx()) }
                    .graphicsLayer {
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                    },
                showBadge = true,
                arcProgress = arcProgress.value,
                slashProgress = slashProgress.value,
                wavePhase = wavePhase.value,
                waveEnergy = waveEnergy.value,
                badgeMorph = badgeMorph.value,
                badgeRotationDeg = badgeRotation.value,
            )

            Spacer(Modifier.height(14.dp))

            Text(
                text = "Tacet",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 42.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .offset { IntOffset(0, titleOffsetY.value.dp.roundToPx()) }
                    .graphicsLayer { alpha = titleAlpha.value },
            )

            Spacer(Modifier.height(10.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .offset { IntOffset(0, badgeOffsetY.value.dp.roundToPx()) }
                    .graphicsLayer { alpha = badgeAlpha.value },
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Text(
                        text = "SILENCE THE BLOAT",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp,
                        ),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp),
                    )
                }

                Text(
                    text = "Rootless • Shizuku • Offline-First",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
