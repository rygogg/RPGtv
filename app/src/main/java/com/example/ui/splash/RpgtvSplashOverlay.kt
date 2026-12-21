package com.example.ui.splash

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SplashCanvasBg = Color(0xFF101115)
private val SplashCyan = Color(0xFF00E5FF)

/**
 * Animated broadcast-style splash screen built around the RPGtv icon:
 * - Seamless #101115 canvas matching cold-start windowBackground
 * - Expanding concentric cyan broadcast signal rings & ambient halo glow
 * - Spring entrance of the RPGtv logo with a diagonal specular light sweep
 * - Smooth fade-out reveal into the app (tap anywhere to skip immediately)
 */
@Composable
fun RpgtvSplashOverlay(
    visible: Boolean,
    onFinished: () -> Unit
) {
    val logoScale = remember { Animatable(0.76f) }
    val logoAlpha = remember { Animatable(0f) }
    val glowAlpha = remember { Animatable(0f) }
    val ring1Progress = remember { Animatable(0f) }
    val ring2Progress = remember { Animatable(0f) }
    val sweepProgress = remember { Animatable(-0.5f) }
    val taglineAlpha = remember { Animatable(0f) }
    val barProgress = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        launch {
            logoAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            glowAlpha.animateTo(0.85f, tween(520, easing = FastOutSlowInEasing))
        }
        launch {
            delay(120L)
            ring1Progress.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
        }
        launch {
            delay(320L)
            ring2Progress.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
        }
        launch {
            delay(360L)
            sweepProgress.animateTo(1.5f, tween(700, easing = FastOutSlowInEasing))
        }
        launch {
            delay(420L)
            taglineAlpha.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        }
        launch {
            delay(200L)
            barProgress.animateTo(1f, tween(1250, easing = LinearEasing))
        }
        delay(1650L)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(tween(340)) + scaleOut(targetScale = 1.06f, animationSpec = tween(340)),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SplashCanvasBg)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onFinished
                )
                .testTag("rpgtv_animated_splash"),
            contentAlignment = Alignment.Center
        ) {
            // Ambient cyan broadcast glow + expanding signal rings
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f - 24.dp.toPx())
                val maxRadius = minOf(size.width, size.height) * 0.44f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            SplashCyan.copy(alpha = 0.24f * glowAlpha.value),
                            SplashCyan.copy(alpha = 0.06f * glowAlpha.value),
                            Color.Transparent
                        ),
                        center = center,
                        radius = maxRadius * 1.15f
                    ),
                    radius = maxRadius * 1.15f,
                    center = center
                )

                val r1 = ring1Progress.value
                if (r1 > 0f && r1 < 1f) {
                    drawCircle(
                        color = SplashCyan.copy(alpha = (1f - r1) * 0.42f),
                        radius = maxRadius * (0.28f + 0.72f * r1),
                        center = center,
                        style = Stroke(width = 2.5.dp.toPx() * (1f - r1 * 0.5f))
                    )
                }

                val r2 = ring2Progress.value
                if (r2 > 0f && r2 < 1f) {
                    drawCircle(
                        color = SplashCyan.copy(alpha = (1f - r2) * 0.30f),
                        radius = maxRadius * (0.24f + 0.76f * r2),
                        center = center,
                        style = Stroke(width = 2.dp.toPx() * (1f - r2 * 0.5f))
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // RPGtv Logo with spring entrance + diagonal broadcast sheen sweep
                Box(
                    modifier = Modifier
                        .size(216.dp)
                        .scale(logoScale.value)
                        .alpha(logoAlpha.value)
                        .clip(RoundedCornerShape(36.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_rpgtv_icon_foreground),
                        contentDescription = stringResource(R.string.cd_app_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val s = sweepProgress.value
                        if (s > -0.45f && s < 1.45f) {
                            val startX = size.width * (s - 0.35f)
                            val endX = size.width * (s + 0.35f)
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        SplashCyan.copy(alpha = 0.22f),
                                        Color.White.copy(alpha = 0.28f),
                                        Color.Transparent
                                    ),
                                    start = Offset(startX, 0f),
                                    end = Offset(endX, size.height)
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "LIVE TV  •  SPORTS  •  TRAKT",
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 2.4.sp,
                    color = Color(0xFFB8E8F8),
                    modifier = Modifier.alpha(taglineAlpha.value)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Sleek cyan broadcast tuning progress bar
                Box(
                    modifier = Modifier
                        .width(136.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .alpha(taglineAlpha.value)
                ) {
                    Box(
                        modifier = Modifier
                            .width(136.dp * barProgress.value)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(SplashCyan.copy(alpha = 0.5f), SplashCyan)
                                )
                            )
                    )
                }
            }
        }
    }
}
