package com.chocho.studio.ui.glass

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chocho.studio.model.DockTab
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Real Liquid Glass container powered by io.github.kyant0:backdrop (AGSL RuntimeShader refraction + blur + vibrancy + specular rim).
 * Automatically adapts tint & fallback translucency on Android < 13.
 */
@Composable
fun LiquidGlassSurface(
    backdrop: Backdrop,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    blurRadius: Dp = 18.dp,
    refractionHeight: Dp = 14.dp,
    refractionAmount: Dp = 26.dp,
    chromaticAberration: Boolean = true,
    tintColor: Color = if (isDark) Color(0x5210192B) else Color(0x68FFFFFF),
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val density = LocalDensity.current
    val blurPx = with(density) { blurRadius.toPx() }
    val refH = with(density) { refractionHeight.toPx() }
    val refA = with(density) { refractionAmount.toPx() }
    val animatedTint by animateColorAsState(
        targetValue = tintColor,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "glassSurfaceTint"
    )

    val glassModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(blurPx)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    lens(
                        refractionHeight = refH,
                        refractionAmount = refA,
                        depthEffect = true,
                        chromaticAberration = chromaticAberration
                    )
                }
            },
            highlight = { Highlight.Default },
            shadow = {
                Shadow(
                    radius = 20.dp,
                    color = if (isDark) Color.Black.copy(alpha = 0.35f) else Color(0xFF0F172A).copy(alpha = 0.10f)
                )
            },
            onDrawSurface = {
                drawRect(animatedTint)
            }
        )
    } else {
        Modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    if (isDark) listOf(Color(0xCC162033), Color(0xB80F172A))
                    else listOf(Color(0xDDF8FBFF), Color(0xCCEAF2FA))
                )
            )
            .border(
                width = 1.dp,
                color = if (isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.85f),
                shape = shape
            )
    }

    Box(
        modifier = modifier.then(glassModifier),
        contentAlignment = contentAlignment,
        content = content
    )
}

@Composable
fun LiquidGlassPillButton(
    backdrop: Backdrop,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
    content: @Composable RowScope.() -> Unit
) {
    val tint = when {
        accent -> MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.78f else 0.88f)
        isDark -> Color(0x5A1E293B)
        else -> Color(0x78FFFFFF)
    }

    LiquidGlassSurface(
        backdrop = backdrop,
        isDark = isDark,
        shape = CircleShape,
        blurRadius = 14.dp,
        refractionHeight = 10.dp,
        refractionAmount = 18.dp,
        chromaticAberration = false,
        tintColor = if (enabled) tint else tint.copy(alpha = 0.35f),
        modifier = modifier
            .height(38.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content
        )
    }
}

@Composable
fun LiquidGlassIconButton(
    backdrop: Backdrop,
    isDark: Boolean,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = if (isDark) Color.White else Color(0xFF0F172A),
    size: Dp = 36.dp
) {
    LiquidGlassSurface(
        backdrop = backdrop,
        isDark = isDark,
        shape = CircleShape,
        blurRadius = 12.dp,
        refractionHeight = 9.dp,
        refractionAmount = 16.dp,
        chromaticAberration = false,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.32f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun LiquidGlassChip(
    label: String,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.85f else 0.90f)
            isDark -> Color.White.copy(alpha = 0.10f)
            else -> Color.White.copy(alpha = 0.65f)
        },
        label = "chipBg"
    )
    val fg by animateColorAsState(
        targetValue = when {
            selected -> Color.White
            isDark -> Color(0xFFE2E8F0)
            else -> Color(0xFF1E293B)
        },
        label = "chipFg"
    )
    val borderColor = if (selected) Color.White.copy(alpha = 0.45f)
    else if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.85f)

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, borderColor, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Apple iOS 26-style Sliding Liquid Glass Bottom Dock Bar:
 * - Drag your finger horizontally across tabs OR tap any tab.
 * - A real AGSL refracting Liquid Glass droplet lens glides with spring physics & velocity-based elastic stretch,
 *   genuinely magnifying & refracting the tab icons and labels underneath it via CombinedBackdrop!
 */
@Composable
fun LiquidGlassDockBar(
    backdrop: Backdrop,
    isDark: Boolean,
    activeTab: DockTab,
    sheetExpanded: Boolean,
    tabs: List<Pair<DockTab, ImageVector>>,
    onSelectTab: (DockTab) -> Unit,
    hapticsEnabled: Boolean = true,
    glassMultiplier: Float = 1.0f,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val tabCount = tabs.size.coerceAtLeast(1)
    val selectedIndex = tabs.indexOfFirst { it.first == activeTab }.coerceAtLeast(0)

    // Always read freshest state inside pointerInput gesture closures (fixes stale activeTab bounce-back!)
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val currentSheetExpanded by rememberUpdatedState(sheetExpanded)
    val currentOnSelectTab by rememberUpdatedState(onSelectTab)
    val currentTabs by rememberUpdatedState(tabs)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)

    // Separate exported backdrop of the dock background + recorded backdrop of the tab icons
    val dockSurfaceBackdrop = rememberLayerBackdrop()
    val tabsContentBackdrop = rememberLayerBackdrop()
    val dropletBackdrop = rememberCombinedBackdrop(dockSurfaceBackdrop, tabsContentBackdrop)

    var isDragging by remember { mutableStateOf(false) }
    var dragVelocityStretch by remember { mutableFloatStateOf(0f) }
    var lastHapticIdx by remember { mutableIntStateOf(selectedIndex) }

    // Continuous fractional tab index (0f .. tabCount - 1)
    val indicatorPos = remember { Animatable(selectedIndex.toFloat()) }

    // Only animate from external selectedIndex changes when not dragging
    LaunchedEffect(selectedIndex) {
        if (!isDragging) {
            indicatorPos.animateTo(
                targetValue = selectedIndex.toFloat(),
                animationSpec = spring(
                    dampingRatio = 0.68f,
                    stiffness = 380f
                )
            )
        }
    }

    val dragScale by animateFloatAsState(
        targetValue = if (isDragging) 1.14f else 1.0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
        label = "dropletScale"
    )
    val stretchX by animateFloatAsState(
        targetValue = if (isDragging) (1f + dragVelocityStretch.coerceIn(0f, 0.16f)) else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 400f),
        label = "dropletStretchX"
    )
    val squashY by animateFloatAsState(
        targetValue = if (isDragging) (1f - dragVelocityStretch.coerceIn(0f, 0.10f)) else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 400f),
        label = "dropletSquashY"
    )

    val outerBlurPx = with(density) { 20.dp.toPx() }
    val outerRefH = with(density) { (16f * glassMultiplier).dp.toPx() }
    val outerRefA = with(density) { (32f * glassMultiplier).dp.toPx() }
    val dockTint by animateColorAsState(
        targetValue = if (isDark) Color(0x52101B2E) else Color(0x58FFFFFF),
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "dockTint"
    )

    val outerGlassMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { CircleShape },
            effects = {
                vibrancy()
                blur(outerBlurPx)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    lens(
                        refractionHeight = outerRefH,
                        refractionAmount = outerRefA,
                        depthEffect = true,
                        chromaticAberration = true
                    )
                }
            },
            highlight = { Highlight.Default },
            shadow = {
                Shadow(
                    radius = 22.dp,
                    color = if (isDark) Color.Black.copy(alpha = 0.38f) else Color(0xFF0F172A).copy(alpha = 0.12f)
                )
            },
            exportedBackdrop = dockSurfaceBackdrop,
            onDrawSurface = { drawRect(dockTint) }
        )
    } else {
        Modifier
            .clip(CircleShape)
            .background(if (isDark) Color(0xCC131E33) else Color(0xDDF4F9FF))
            .border(1.dp, Color.White.copy(alpha = if (isDark) 0.2f else 0.85f), CircleShape)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(66.dp)
            .then(outerGlassMod)
            .padding(horizontal = 4.dp, vertical = 5.dp)
    ) {
        val innerWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val tabWidthPx = innerWidthPx / tabCount
        val tabWidthDp = maxWidth / tabCount

        val gestureMod = Modifier
            .fillMaxSize()
            .pointerInput(innerWidthPx, tabCount) {
                detectTapGestures { offset ->
                    val idx = (offset.x / tabWidthPx).toInt().coerceIn(0, tabCount - 1)
                    if (currentHaptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    currentOnSelectTab(currentTabs[idx].first)
                }
            }
            .pointerInput(innerWidthPx, tabCount) {
                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        isDragging = true
                        dragVelocityStretch = 0.04f
                        val frac = ((startOffset.x / tabWidthPx) - 0.5f).coerceIn(0f, (tabCount - 1).toFloat())
                        lastHapticIdx = frac.roundToInt().coerceIn(0, tabCount - 1)
                        if (currentHaptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scope.launch { indicatorPos.snapTo(frac) }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val next = (indicatorPos.value + dragAmount / tabWidthPx)
                            .coerceIn(0f, (tabCount - 1).toFloat())
                        dragVelocityStretch = (abs(dragAmount) / 36f).coerceIn(0.02f, 0.16f)
                        val hovered = next.roundToInt().coerceIn(0, tabCount - 1)
                        if (hovered != lastHapticIdx) {
                            lastHapticIdx = hovered
                            if (currentHaptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        scope.launch { indicatorPos.snapTo(next) }
                    },
                    onDragEnd = {
                        val targetIdx = indicatorPos.value.roundToInt().coerceIn(0, tabCount - 1)
                        dragVelocityStretch = 0f
                        val targetTab = currentTabs[targetIdx].first
                        if (targetIdx != currentSelectedIndex || !currentSheetExpanded) {
                            currentOnSelectTab(targetTab)
                        }
                        isDragging = false
                        scope.launch {
                            indicatorPos.animateTo(
                                targetValue = targetIdx.toFloat(),
                                animationSpec = spring(dampingRatio = 0.65f, stiffness = 380f)
                            )
                        }
                    },
                    onDragCancel = {
                        isDragging = false
                        dragVelocityStretch = 0f
                        scope.launch {
                            indicatorPos.animateTo(
                                targetValue = currentSelectedIndex.toFloat(),
                                animationSpec = spring(dampingRatio = 0.65f, stiffness = 380f)
                            )
                        }
                    }
                )
            }

        Box(modifier = gestureMod) {
            // LAYER A: Tab icons & labels (captured into tabsContentBackdrop so the sliding droplet refracts them!)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(tabsContentBackdrop),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val liveIdx = indicatorPos.value
                tabs.forEachIndexed { idx, (tab, icon) ->
                    val proximity = (1f - abs(liveIdx - idx)).coerceIn(0f, 1f)
                    val isActive = proximity > 0.5f && (sheetExpanded || isDragging)
                    val tint by animateColorAsState(
                        targetValue = when {
                            isActive -> MaterialTheme.colorScheme.primary
                            isDark -> Color(0xFFCBD5E1)
                            else -> Color(0xFF334155)
                        },
                        label = "tabTint_$idx"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier.size((19f + 2f * proximity).dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            color = tint,
                            fontSize = 9.8.sp,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // LAYER B: Apple iOS 26 Sculpted Liquid Glass Droplet
            // - At rest: visible 3D Liquid Glass optics (AGSL lens refraction + chromatic edge + inner highlight + glossy sheen)
            //   with razor-sharp foreground active icon & label.
            // - While dragging: crystal-clear magnifying water-drop lens refracting the underlying icons live!
            val dropletRefH = with(density) { ((if (isDragging) 11f else 9f) * glassMultiplier).dp.toPx() }
            val dropletRefA = with(density) { ((if (isDragging) 22f else 16f) * glassMultiplier).dp.toPx() }
            val dropletTint = when {
                isDragging && isDark -> Color(0x1CFFFFFF)
                isDragging -> Color(0x24FFFFFF)
                isDark -> Color(0x28FFFFFF)
                else -> Color(0x42FFFFFF)
            }

            val specularBrush = Brush.linearGradient(
                colors = if (isDark) {
                    listOf(Color(0x55FFFFFF), Color(0x12FFFFFF), Color(0x3038BDF8))
                } else {
                    listOf(Color(0xB8FFFFFF), Color(0x22FFFFFF), Color(0x440EA5E9))
                }
            )

            val dropletGlassMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Modifier.drawBackdrop(
                    backdrop = if (isDragging) dropletBackdrop else dockSurfaceBackdrop,
                    shape = { CircleShape },
                    effects = {
                        vibrancy()
                        lens(
                            refractionHeight = dropletRefH,
                            refractionAmount = dropletRefA,
                            depthEffect = true,
                            chromaticAberration = true
                        )
                    },
                    highlight = { Highlight.Default },
                    innerShadow = {
                        InnerShadow(
                            radius = 6.dp,
                            color = Color.White.copy(alpha = if (isDark) 0.24f else 0.65f)
                        )
                    },
                    shadow = {
                        Shadow(
                            radius = if (isDragging) 18.dp else 12.dp,
                            color = Color.Black.copy(alpha = if (isDragging) 0.24f else 0.14f)
                        )
                    },
                    onDrawSurface = { drawRect(dropletTint) }
                )
            } else {
                Modifier
                    .clip(CircleShape)
                    .background(dropletTint)
            }

            val crispLabelAlpha by animateFloatAsState(
                targetValue = if (isDragging) 0f else 1f,
                animationSpec = spring(stiffness = 500f),
                label = "crispLabelAlpha"
            )
            val currentTabPair = tabs[indicatorPos.value.roundToInt().coerceIn(0, tabCount - 1)]

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (indicatorPos.value * tabWidthPx).roundToInt(),
                            y = 0
                        )
                    }
                    .width(tabWidthDp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = dragScale * stretchX
                        scaleY = dragScale * squashY
                    }
                    .then(dropletGlassMod)
                    .border(
                        width = if (isDragging) 1.2.dp else 1.dp,
                        brush = specularBrush,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (crispLabelAlpha > 0.02f) {
                    val activeTint = MaterialTheme.colorScheme.primary
                    Column(
                        modifier = Modifier.graphicsLayer { alpha = crispLabelAlpha },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = currentTabPair.second,
                            contentDescription = currentTabPair.first.label,
                            tint = activeTint,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = currentTabPair.first.label,
                            color = activeTint,
                            fontSize = 9.8.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiquidSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    isDark: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF334155),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(46.dp)
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = if (isDark) Color.White.copy(alpha = 0.16f) else Color(0x330F172A)
            )
        )
        Text(
            text = valueText,
            color = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(42.dp)
        )
    }
}

@Composable
fun LiquidToggleRow(
    label: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    isDark: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                    fontSize = 11.5.sp
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = if (isDark) Color.White.copy(alpha = 0.2f) else Color(0x330F172A)
            )
        )
    }
}
