package com.nguyenminhson.yoheoha.ui.screens.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nguyenminhson.yoheoha.R
import com.nguyenminhson.yoheoha.ui.theme.HealthyGreenAccent
import com.nguyenminhson.yoheoha.ui.theme.HealthyGreenDark
import com.nguyenminhson.yoheoha.ui.theme.ScreenBackground
import com.nguyenminhson.yoheoha.ui.theme.TextSecondary
import com.nguyenminhson.yoheoha.ui.theme.VaultGold
import com.nguyenminhson.yoheoha.ui.theme.WaterBlue
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AnimatedSplashScreen(
    isLoadingData: Boolean,
    onSplashFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestIsLoading by rememberUpdatedState(isLoadingData)
    val latestOnFinished by rememberUpdatedState(onSplashFinished)

    val density = LocalDensity.current
    val waveStartOffsetPx = with(density) { 52.dp.toPx() }
    val leafOffsetXPx = with(density) { 26.dp.toPx() }
    val leafOffsetYPx = with(density) { 12.dp.toPx() }
    val dropletDropPx = with(density) { 24.dp.toPx() }
    val titleOffsetPx = with(density) { 14.dp.toPx() }

    // Layer 1 & 2: Sky halo & bottom botanical waves
    val skyScale = remember { Animatable(0.94f) }
    val wavesAlpha = remember { Animatable(0f) }
    val wavesTranslationY = remember { Animatable(waveStartOffsetPx) }

    // Layer 3-7: Logo pieces
    val leftLeafProgress = remember { Animatable(0f) }
    val rightLeafProgress = remember { Animatable(0f) }
    val smileAlpha = remember { Animatable(0f) }
    val smileScale = remember { Animatable(0.35f) }
    val dropletAlpha = remember { Animatable(0f) }
    val dropletOffsetY = remember { Animatable(-dropletDropPx) }
    val dropletScale = remember { Animatable(0.55f) }
    val sunAlpha = remember { Animatable(0f) }
    val sunScale = remember { Animatable(0.25f) }

    // Typography & Loading indicator
    val titleProgress = remember { Animatable(0f) }
    val loaderAlpha = remember { Animatable(0f) }
    var hasNavigated by remember { mutableStateOf(false) }

    // Ambient breathing / sunrise glow loop while screen is visible
    val infiniteTransition = rememberInfiniteTransition(label = "splash_ambient")
    val ambientBreath by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.028f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_breath"
    )
    val haloPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_pulse"
    )

    LaunchedEffect(Unit) {
        coroutineScope {
            // 1. Sky halo & bottom waves
            launch {
                skyScale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing)
                )
            }
            launch {
                wavesAlpha.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
            }
            launch {
                wavesTranslationY.animateTo(0f, tween(durationMillis = 680, easing = FastOutSlowInEasing))
            }

            // 2. Left & Right leaves glide together into heart silhouette
            launch {
                delay(120)
                leftLeafProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(180)
                rightLeafProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                )
            }

            // 3. Smile blooms inside the heart
            launch {
                delay(460)
                launch { smileAlpha.animateTo(1f, tween(240)) }
                smileScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }

            // 4. Water droplet lands gently
            launch {
                delay(580)
                launch { dropletAlpha.animateTo(1f, tween(220)) }
                launch {
                    dropletScale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
                dropletOffsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }

            // 5. Golden sun rises behind the droplet
            launch {
                delay(700)
                launch { sunAlpha.animateTo(1f, tween(260)) }
                sunScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }

            // 6. Brand title & dynamic loading dots
            launch {
                delay(780)
                titleProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(920)
                loaderAlpha.animateTo(1f, tween(durationMillis = 320))
            }
        }

        // Minimum showcase duration once all elements finish landing (~1.45s + 0.25s settle)
        delay(250)
        val maxWaitMillis = 3200L
        var elapsed = 1700L
        while (latestIsLoading && elapsed < maxWaitMillis) {
            delay(100)
            elapsed += 100
        }
        if (!hasNavigated) {
            hasNavigated = true
            latestOnFinished()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenBackground)
    ) {
        // Layer 1: Sky & sunrise halo background
        Image(
            painter = painterResource(id = R.drawable.splash_sky_halo),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = skyScale.value
                    scaleY = skyScale.value
                }
        )

        // Subtle dynamic radial sunrise pulse behind the emblem
        Canvas(modifier = Modifier.fillMaxSize()) {
            val haloCenter = Offset(x = size.width * 0.5f, y = size.height * 0.37f)
            val baseRadius = size.minDimension * 0.42f * haloPulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        VaultGold.copy(alpha = 0.14f),
                        VaultGold.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = haloCenter,
                    radius = baseRadius
                ),
                radius = baseRadius,
                center = haloCenter
            )
        }

        // Layer 2: Cropped bottom botanical waves
        Image(
            painter = painterResource(id = R.drawable.splash_waves_bottom_cropped),
            contentDescription = null,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = wavesAlpha.value
                    translationY = wavesTranslationY.value
                }
        )

        // Center content: Layered 5-piece Logo + Title + Dynamic Loading Dots
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-52).dp)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(210.dp)
                    .graphicsLayer {
                        val b = if (sunAlpha.value > 0.9f) ambientBreath else 1f
                        scaleX = b
                        scaleY = b
                    }
            ) {
                val leftT = leftLeafProgress.value
                val leftScale = 0.74f + 0.26f * leftT
                Image(
                    painter = painterResource(id = R.drawable.splash_logo_leaf_left),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = leftT
                            translationX = -leafOffsetXPx * (1f - leftT)
                            translationY = leafOffsetYPx * (1f - leftT)
                            rotationZ = -10f * (1f - leftT)
                            scaleX = leftScale
                            scaleY = leftScale
                            transformOrigin = TransformOrigin(0.3784f, 0.5400f)
                        }
                )

                val rightT = rightLeafProgress.value
                val rightScale = 0.74f + 0.26f * rightT
                Image(
                    painter = painterResource(id = R.drawable.splash_logo_leaf_right),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = rightT
                            translationX = leafOffsetXPx * (1f - rightT)
                            translationY = leafOffsetYPx * (1f - rightT)
                            rotationZ = 10f * (1f - rightT)
                            scaleX = rightScale
                            scaleY = rightScale
                            transformOrigin = TransformOrigin(0.6167f, 0.5405f)
                        }
                )

                Image(
                    painter = painterResource(id = R.drawable.splash_logo_smile),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = smileAlpha.value
                            scaleX = smileScale.value
                            scaleY = smileScale.value
                            transformOrigin = TransformOrigin(0.4995f, 0.5454f)
                        }
                )

                Image(
                    painter = painterResource(id = R.drawable.splash_logo_droplet),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = dropletAlpha.value
                            translationY = dropletOffsetY.value
                            scaleX = dropletScale.value
                            scaleY = dropletScale.value
                            transformOrigin = TransformOrigin(0.4995f, 0.3271f)
                        }
                )

                Image(
                    painter = painterResource(id = R.drawable.splash_logo_sun),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = sunAlpha.value
                            scaleX = sunScale.value
                            scaleY = sunScale.value
                            transformOrigin = TransformOrigin(0.5498f, 0.2974f)
                        }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    val t = titleProgress.value
                    alpha = t
                    translationY = titleOffsetPx * (1f - t)
                }
            ) {
                Text(
                    text = "YoHe - OHa",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = HealthyGreenDark,
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Lối sống khỏe mỗi ngày",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            WellnessLoadingDots(
                isLoadingData = isLoadingData,
                modifier = Modifier
                    .navigationBarsPadding()
                    .alpha(loaderAlpha.value)
            )
        }
    }
}

@Composable
private fun WellnessLoadingDots(
    isLoadingData: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "wellness_dots")
    val dot1 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot1"
    )
    val dot2 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, delayMillis = 150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot2"
    )
    val dot3 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, delayMillis = 300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot3"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LoadingDot(color = HealthyGreenAccent, phase = dot1)
            LoadingDot(color = WaterBlue, phase = dot2)
            LoadingDot(color = VaultGold, phase = dot3)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = if (isLoadingData) "Đang đồng bộ nhịp sống khỏe..." else "Sẵn sàng cho ngày mới",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary.copy(alpha = 0.85f)
        )
    }
}

@Composable
private fun LoadingDot(
    color: Color,
    phase: Float
) {
    val density = LocalDensity.current
    val liftPx = with(density) { 5.dp.toPx() }
    Box(
        modifier = Modifier
            .size(9.dp)
            .graphicsLayer {
                translationY = -liftPx * phase
                val s = 0.85f + 0.25f * phase
                scaleX = s
                scaleY = s
                alpha = 0.55f + 0.45f * phase
            }
            .background(color = color, shape = CircleShape)
    )
}
