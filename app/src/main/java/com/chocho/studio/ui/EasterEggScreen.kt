package com.chocho.studio.ui

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.random.Random

private data class StarSeed(
    val x: Float,
    val y: Float,
    val radius: Float,
    val phase: Float,
    val speed: Float,
    val warm: Boolean
)

private data class TapSpark(
    val id: Long,
    val x: Float,
    val y: Float,
    val bornMs: Long
)

@Composable
fun EasterEggScreen(
    hapticsEnabled: Boolean,
    onClose: () -> Unit
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val eggBackdrop = rememberLayerBackdrop()

    // Exact day calculation from 2026-10-15 to today
    val startDate = remember { LocalDate.of(2026, 10, 15) }
    val startDateTime = remember { startDate.atStartOfDay() }

    var nowTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowTick = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val today = LocalDate.now()
    val exactDays = ChronoUnit.DAYS.between(startDate, today).coerceAtLeast(0L)
    val elapsedDuration = Duration.between(startDateTime, LocalDateTime.now()).let {
        if (it.isNegative) Duration.ZERO else it
    }
    val remHours = (elapsedDuration.toHours() % 24).toInt()
    val remMins = (elapsedDuration.toMinutes() % 60).toInt()
    val remSecs = (elapsedDuration.seconds % 60).toInt()

    // Smooth count-up entrance for the day number
    val animatedDays = remember { Animatable(0f) }
    LaunchedEffect(exactDays) {
        animatedDays.animateTo(
            targetValue = exactDays.toFloat(),
            animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing)
        )
    }

    val infinite = rememberInfiniteTransition(label = "cosmos")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cosmosPhase"
    )
    val meteorProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "meteor"
    )
    val heartPulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heartPulse"
    )

    val stars = remember {
        val rng = Random(20261015)
        List(72) {
            StarSeed(
                x = rng.nextFloat(),
                y = rng.nextFloat() * 0.78f,
                radius = 1.2f + rng.nextFloat() * 2.6f,
                phase = rng.nextFloat() * 6.28f,
                speed = 0.6f + rng.nextFloat() * 1.8f,
                warm = rng.nextFloat() > 0.55f
            )
        }
    }

    val sparks = remember { mutableStateListOf<TapSpark>() }
    LaunchedEffect(Unit) {
        while (true) {
            val cutoff = System.currentTimeMillis() - 1800L
            sparks.removeAll { it.bornMs < cutoff }
            delay(180L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(hapticsEnabled) {
                detectTapGestures { offset ->
                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    sparks.add(TapSpark(System.nanoTime(), offset.x, offset.y, System.currentTimeMillis()))
                }
            }
    ) {
        // LAYER 1: Living Twilight-River & Starlight Cosmos Backdrop (recorded into eggBackdrop for real AGSL Liquid Glass)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(eggBackdrop)
        ) {
            val w = size.width
            val h = size.height

            // 1. "渡川枕晚霁" deep twilight-indigo to rose-gold after-rain sky gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF070B1E),
                        0.32f to Color(0xFF15193D),
                        0.60f to Color(0xFF33204F),
                        0.80f to Color(0xFF70375C),
                        0.92f to Color(0xFFB45E6A),
                        1.00f to Color(0xFF19132E)
                    )
                )
            )

            // 2. Luminous twin aurora clouds ("双影") gently drifting
            val drift1X = w * (0.28f + 0.08f * sin(phase))
            val drift1Y = h * (0.28f + 0.04f * cos(phase))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x55F9A8D4), Color(0x28A78BFA), Color.Transparent),
                    center = Offset(drift1X, drift1Y),
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = Offset(drift1X, drift1Y)
            )

            val drift2X = w * (0.74f - 0.09f * cos(phase * 0.8f))
            val drift2Y = h * (0.58f + 0.05f * sin(phase * 0.8f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x52FCD34D), Color(0x24FB7185), Color.Transparent),
                    center = Offset(drift2X, drift2Y),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(drift2X, drift2Y)
            )

            // 3. Twinkling starfield
            stars.forEach { st ->
                val twinkle = (0.35f + 0.65f * ((sin(phase * st.speed + st.phase) + 1f) * 0.5f))
                val color = if (st.warm) Color(0xFFFFF3C4) else Color(0xFFDCEBFF)
                drawCircle(
                    color = color.copy(alpha = twinkle * 0.9f),
                    radius = st.radius * (0.85f + 0.3f * twinkle),
                    center = Offset(st.x * w, st.y * h)
                )
            }

            // 4. Delicate shooting star streaking across the upper sky
            if (meteorProgress < 0.36f) {
                val mp = meteorProgress / 0.36f
                val mx = w * (0.86f - 0.68f * mp)
                val my = h * (0.10f + 0.22f * mp)
                val tailX = mx + w * 0.14f
                val tailY = my - h * 0.045f
                val alpha = sin(mp * PI).toFloat()
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = alpha), Color(0xFFFDE68A).copy(alpha = alpha * 0.4f), Color.Transparent),
                        start = Offset(mx, my),
                        end = Offset(tailX, tailY)
                    ),
                    start = Offset(mx, my),
                    end = Offset(tailX, tailY),
                    strokeWidth = 3.5f,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = Color.White.copy(alpha = alpha),
                    radius = 4.5f,
                    center = Offset(mx, my)
                )
            }

            // 5. Shimmering evening river ripples at the bottom ("渡川")
            for (row in 0 until 7) {
                val y = h * (0.84f + row * 0.022f)
                val waveLen = w * (0.30f - row * 0.025f)
                val cx = w * 0.5f + sin(phase * 1.4f + row * 0.9f) * 28f
                val alpha = (0.34f - row * 0.035f).coerceAtLeast(0.08f)
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color(0xFFFDE68A).copy(alpha = alpha), Color(0xFFF9A8D4).copy(alpha = alpha * 0.8f), Color.Transparent),
                        startX = cx - waveLen,
                        endX = cx + waveLen
                    ),
                    start = Offset(cx - waveLen, y),
                    end = Offset(cx + waveLen, y),
                    strokeWidth = 3.5f,
                    cap = StrokeCap.Round
                )
            }

            // 6. Twin golden orbital arcs ("双影") framing the centerpiece
            val orbitCenter = Offset(w * 0.5f, h * 0.48f)
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(Color.Transparent, Color(0x66FDE68A), Color(0x55F9A8D4), Color.Transparent),
                    center = orbitCenter
                ),
                radius = w * 0.44f,
                center = orbitCenter,
                style = Stroke(width = 2.2f)
            )

            // 7. Interactive starlight tap bursts
            val now = System.currentTimeMillis()
            sparks.forEach { sp ->
                val age = ((now - sp.bornMs).toFloat() / 1600f).coerceIn(0f, 1f)
                val fade = (1f - age).coerceIn(0f, 1f)
                for (k in 0 until 6) {
                    val ang = (k * 60.0 + age * 45.0) * PI / 180.0
                    val dist = 24f + age * 110f
                    val sx = sp.x + cos(ang).toFloat() * dist
                    val sy = sp.y + sin(ang).toFloat() * dist - age * 55f
                    drawCircle(
                        color = (if (k % 2 == 0) Color(0xFFFDE68A) else Color(0xFFF9A8D4)).copy(alpha = fade * 0.9f),
                        radius = (5.5f * fade).coerceAtLeast(1f),
                        center = Offset(sx, sy)
                    )
                }
            }
        }

        // LAYER 2: Top-Left Liquid Glass Back Button
        val backBlur = with(density) { 14.dp.toPx() }
        val backRefH = with(density) { 10.dp.toPx() }
        val backRefA = with(density) { 18.dp.toPx() }
        val backGlassMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.drawBackdrop(
                backdrop = eggBackdrop,
                shape = { CircleShape },
                effects = {
                    vibrancy()
                    blur(backBlur)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        lens(backRefH, backRefA, depthEffect = true, chromaticAberration = true)
                    }
                },
                highlight = { Highlight.Default },
                onDrawSurface = { drawRect(Color(0x36FFFFFF)) }
            )
        } else {
            Modifier
                .clip(CircleShape)
                .background(Color(0x44FFFFFF))
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 16.dp, top = 12.dp)
                .height(40.dp)
                .then(backGlassMod)
                .clip(CircleShape)
                .clickable(onClick = onClose)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "返回",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "返回",
                color = Color.White,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        // LAYER 3: Centerpiece Sculpted Liquid Glass Keepsake Card
        val cardBlur = with(density) { 26.dp.toPx() }
        val cardRefH = with(density) { 18.dp.toPx() }
        val cardRefA = with(density) { 36.dp.toPx() }
        val cardShape = RoundedCornerShape(34.dp)

        val cardGlassMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.drawBackdrop(
                backdrop = eggBackdrop,
                shape = { cardShape },
                effects = {
                    vibrancy()
                    blur(cardBlur)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        lens(
                            refractionHeight = cardRefH,
                            refractionAmount = cardRefA,
                            depthEffect = true,
                            chromaticAberration = true
                        )
                    }
                },
                highlight = { Highlight.Default },
                innerShadow = {
                    InnerShadow(
                        radius = 12.dp,
                        color = Color(0x55FFF7ED)
                    )
                },
                shadow = {
                    Shadow(
                        radius = 32.dp,
                        color = Color.Black.copy(alpha = 0.45f)
                    )
                },
                onDrawSurface = { drawRect(Color(0x2E1A1635)) }
            )
        } else {
            Modifier
                .clip(cardShape)
                .background(Color(0xAA161433))
        }

        val goldBorderBrush = Brush.linearGradient(
            colors = listOf(
                Color(0xCCFDE68A),
                Color(0x55FFFFFF),
                Color(0xAAF9A8D4),
                Color(0xCCFDE68A)
            )
        )

        val goldTextBrush = Brush.linearGradient(
            colors = listOf(
                Color(0xFFFFFBEB),
                Color(0xFFFDE68A),
                Color(0xFFFBCFE8)
            )
        )

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .then(cardGlassMod)
                .border(1.3.dp, goldBorderBrush, cardShape)
                .padding(horizontal = 26.dp, vertical = 34.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Date badge
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0x26FDE68A))
                        .border(0.8.dp, Color(0x66FDE68A), CircleShape)
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFFFDE68A),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "2026 · 10 · 15  至今",
                        color = Color(0xFFFFF3C4),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.4.sp
                    )
                }

                // Giant Luminous Day Counter
                val displayNum = animatedDays.value.roundToLong()
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "第 ",
                        color = Color(0xFFE2D9F3),
                        fontSize = 20.sp,
                        fontFamily = FontFamily.Serif,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    Text(
                        text = "$displayNum",
                        style = TextStyle(
                            brush = goldTextBrush,
                            fontSize = 68.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Serif,
                            letterSpacing = (-1).sp
                        )
                    )
                    Text(
                        text = " 天",
                        color = Color(0xFFE2D9F3),
                        fontSize = 20.sp,
                        fontFamily = FontFamily.Serif,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                // Heart divider
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(1.dp)
                            .background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0x99FDE68A))))
                    )
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = Color(0xFFF9A8D4),
                        modifier = Modifier.size((18f * heartPulse).dp)
                    )
                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(1.dp)
                            .background(Brush.horizontalGradient(listOf(Color(0x99FDE68A), Color.Transparent)))
                    )
                }

                // Main heartfelt message (exact requested copy)
                Text(
                    text = "今天是我和你的第${exactDays}天，\n愿接下来的时光仍有你相伴。",
                    color = Color(0xFFFFFBF5),
                    fontSize = 18.sp,
                    lineHeight = 30.sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    letterSpacing = 0.8.sp
                )

                // Live ticking time pill
                Text(
                    text = String.format("%d 天 %02d 时 %02d 分 %02d 秒", exactDays, remHours, remMins, remSecs),
                    color = Color(0xCCFDE68A),
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.6.sp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0x22FFFFFF))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        // LAYER 4: Poetic Footer Hint
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "渡川枕晚霁，双影赴千里。",
                color = Color(0xCCFFF3E0),
                fontSize = 13.5.sp,
                fontFamily = FontFamily.Serif,
                letterSpacing = 2.sp
            )
            Text(
                text = "轻触星空，点亮流萤",
                color = Color(0x78FFFFFF),
                fontSize = 11.sp
            )
        }
    }
}
