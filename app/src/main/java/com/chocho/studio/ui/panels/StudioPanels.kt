package com.chocho.studio.ui.panels

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.ImageNotSupported
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chocho.studio.audio.TimingEngine
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import com.chocho.studio.model.AccentPalette
import com.chocho.studio.model.BubbleCategory
import com.chocho.studio.model.ExportRootDir
import com.chocho.studio.model.GlassIntensity
import com.chocho.studio.model.StudioTheme
import com.chocho.studio.model.VideoQuality
import com.chocho.studio.model.BubbleFont
import com.chocho.studio.model.BubbleStyleDef
import com.chocho.studio.model.CanvasAspect
import com.chocho.studio.model.CanvasBackdropPreset
import com.chocho.studio.model.ChoChoCatalog
import com.chocho.studio.model.EntranceAnim
import com.chocho.studio.model.PhotoFilter
import com.chocho.studio.model.TextAlignMode
import com.chocho.studio.render.BubbleRenderer
import com.chocho.studio.ui.glass.LiquidGlassChip
import com.chocho.studio.ui.glass.LiquidSliderRow
import com.chocho.studio.ui.glass.LiquidToggleRow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.platform.LocalContext
import com.chocho.studio.update.GitHubUpdateChecker
import com.chocho.studio.update.UpdateCheckState
import com.chocho.studio.viewmodel.ChoChoViewModel
import com.chocho.studio.viewmodel.StudioUiState
import kotlin.math.roundToInt

@Composable
fun CanvasPanel(
    state: StudioUiState,
    isDark: Boolean,
    viewModel: ChoChoViewModel,
    onPickPhoto: () -> Unit
) {
    val titleColor = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val subColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Photo Action Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActionPill(
                icon = Icons.Rounded.AddPhotoAlternate,
                label = if (state.photo == null) "选择相册照片" else "更换照片",
                primary = true,
                isDark = isDark,
                onClick = onPickPhoto,
                modifier = Modifier.weight(1f)
            )
            if (state.photo != null) {
                ActionPill(
                    icon = Icons.Rounded.ImageNotSupported,
                    label = "移除照片",
                    primary = false,
                    isDark = isDark,
                    onClick = { viewModel.clearPhoto() }
                )
            }
            ActionPill(
                icon = Icons.Rounded.DeleteSweep,
                label = "清空",
                primary = false,
                isDark = isDark,
                onClick = { viewModel.setShowClearConfirm(true) }
            )
        }

        // Aspect Ratio
        SectionHeader("画布比例", subColor)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CanvasAspect.entries.forEach { aspect ->
                LiquidGlassChip(
                    label = aspect.label,
                    selected = state.aspect == aspect,
                    isDark = isDark,
                    onClick = { viewModel.setAspect(aspect) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Photo Filter (when photo present) OR Studio Gradient Backdrops
        if (state.photo != null) {
            SectionHeader("照片滤镜", subColor)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PhotoFilter.entries) { filter ->
                    LiquidGlassChip(
                        label = filter.label,
                        selected = state.photoFilter == filter,
                        isDark = isDark,
                        onClick = { viewModel.setPhotoFilter(filter) }
                    )
                }
            }
        } else {
            SectionHeader("流璃氛围底色（无照片时生效）", subColor)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(CanvasBackdropPreset.entries) { preset ->
                    val selected = state.backdropPreset == preset
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { viewModel.setBackdropPreset(preset) }
                            .padding(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp, 38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(preset.colors.map { Color(it) }))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = preset.label,
                            color = if (selected) MaterialTheme.colorScheme.primary else titleColor,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        // Quick Demo Templates
        SectionHeader("一键创意模板", subColor)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("流璃问候", "蜜桃对话", "午夜霓虹").forEachIndexed { idx, name ->
                ActionPill(
                    icon = Icons.Rounded.AutoAwesome,
                    label = name,
                    primary = false,
                    isDark = isDark,
                    onClick = { viewModel.loadDemoTemplate(idx) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun BubblePalettePanel(
    state: StudioUiState,
    isDark: Boolean,
    viewModel: ChoChoViewModel
) {
    val filtered = if (state.selectedCategory == BubbleCategory.ALL) {
        ChoChoCatalog.BUBBLE_STYLES
    } else {
        ChoChoCatalog.BUBBLE_STYLES.filter { it.category == state.selectedCategory }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Category filter pills
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            contentPadding = PaddingValues(end = 6.dp)
        ) {
            items(BubbleCategory.entries) { cat ->
                LiquidGlassChip(
                    label = cat.label,
                    selected = state.selectedCategory == cat,
                    isDark = isDark,
                    onClick = { viewModel.setSelectedCategory(cat) }
                )
            }
        }

        // Horizontal crisp vector bubble cards
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(filtered, key = { it.id }) { style ->
                BubbleStyleCard(
                    style = style,
                    isDark = isDark,
                    onClick = { viewModel.addBubble(style.id) }
                )
            }
        }
    }
}

@Composable
private fun BubbleStyleCard(
    style: BubbleStyleDef,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val cardBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.65f)
    val borderColor = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.90f)
    Column(
        modifier = Modifier
            .width(86.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
        ) {
            val sx = size.width / BubbleRenderer.BASE_W
            val sy = size.height / BubbleRenderer.BASE_H
            drawIntoCanvas { c ->
                c.nativeCanvas.save()
                c.nativeCanvas.scale(sx, sy)
                BubbleRenderer.drawBubbleShape(c.nativeCanvas, style, style.defaultColor)
                c.nativeCanvas.restore()
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = style.label,
            color = if (isDark) Color(0xFFE2E8F0) else Color(0xFF1E293B),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TextStylePanel(
    state: StudioUiState,
    isDark: Boolean,
    viewModel: ChoChoViewModel
) {
    val subColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val sel = state.selectedBubble

    if (sel == null) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "先在画布中点选一个气泡，或去添加新气泡",
                color = subColor,
                fontSize = 13.5.sp
            )
            LiquidGlassChip(
                label = "去气泡库添加",
                selected = true,
                isDark = isDark,
                onClick = { viewModel.setActiveTab(com.chocho.studio.model.DockTab.BUBBLE) }
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Direct text input
        OutlinedTextField(
            value = sel.text,
            onValueChange = { txt -> viewModel.updateSelectedBubble { it.copy(text = txt) } },
            placeholder = { Text("输入气泡台词…", fontSize = 13.5.sp) },
            maxLines = 3,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = if (isDark) Color.White.copy(alpha = 0.20f) else Color(0x330F172A),
                focusedTextColor = if (isDark) Color.White else Color(0xFF0F172A),
                unfocusedTextColor = if (isDark) Color.White else Color(0xFF0F172A)
            ),
            modifier = Modifier.fillMaxWidth()
        )

        // Sentence splitting switches
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidGlassChip(
                label = if (sel.splitSentences) "✓ 按句轮播" else "按句轮播",
                selected = sel.splitSentences,
                isDark = isDark,
                onClick = { viewModel.updateSelectedBubble(true) { it.copy(splitSentences = !it.splitSentences) } }
            )
            if (sel.splitSentences) {
                LiquidGlassChip(
                    label = if (sel.splitComma) "✓ 逗号也拆" else "逗号也拆",
                    selected = sel.splitComma,
                    isDark = isDark,
                    onClick = { viewModel.updateSelectedBubble(true) { it.copy(splitComma = !it.splitComma) } }
                )
            }
        }

        // Fonts
        SectionHeader("字体", subColor)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            items(BubbleFont.entries) { f ->
                LiquidGlassChip(
                    label = f.label,
                    selected = sel.font == f,
                    isDark = isDark,
                    onClick = { viewModel.updateSelectedBubble(true) { it.copy(font = f) } }
                )
            }
        }

        // Size & Line Height & Stroke
        LiquidSliderRow(
            label = "字号",
            valueText = "${sel.fontSize.roundToInt()}",
            value = sel.fontSize,
            range = 20f..130f,
            onValueChange = { v -> viewModel.updateSelectedBubble { it.copy(fontSize = v) } },
            isDark = isDark
        )
        LiquidSliderRow(
            label = "描边",
            valueText = "${sel.strokeWidth.roundToInt()}px",
            value = sel.strokeWidth,
            range = 0f..12f,
            onValueChange = { v -> viewModel.updateSelectedBubble { it.copy(strokeWidth = v) } },
            isDark = isDark
        )
        LiquidSliderRow(
            label = "透明",
            valueText = "${(sel.opacity * 100).roundToInt()}%",
            value = sel.opacity,
            range = 0.25f..1.0f,
            onValueChange = { v -> viewModel.updateSelectedBubble { it.copy(opacity = v) } },
            isDark = isDark
        )

        // Colors: Text & Bubble Fill
        SectionHeader("文字颜色", subColor)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ChoChoCatalog.QUICK_TEXT_COLORS.forEach { c ->
                ColorDot(
                    color = Color(c),
                    selected = sel.textColor == c,
                    onClick = { viewModel.updateSelectedBubble(true) { it.copy(textColor = c) } }
                )
            }
        }

        SectionHeader("气泡底色", subColor)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidGlassChip(
                label = "默认",
                selected = sel.bgColor == null,
                isDark = isDark,
                onClick = { viewModel.updateSelectedBubble(true) { it.copy(bgColor = null) } }
            )
            ChoChoCatalog.QUICK_BG_COLORS.forEach { c ->
                ColorDot(
                    color = Color(c),
                    selected = sel.bgColor == c,
                    onClick = { viewModel.updateSelectedBubble(true) { it.copy(bgColor = c) } }
                )
            }
        }

        // Align & Layer controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextAlignMode.entries.forEach { mode ->
                LiquidGlassChip(
                    label = mode.label,
                    selected = sel.align == mode,
                    isDark = isDark,
                    onClick = { viewModel.updateSelectedBubble(true) { it.copy(align = mode) } }
                )
            }
            Spacer(Modifier.weight(1f))
            IconMiniBtn(Icons.Rounded.KeyboardArrowUp, "上移", isDark) { viewModel.moveSelectedLayer(1) }
            IconMiniBtn(Icons.Rounded.KeyboardArrowDown, "下移", isDark) { viewModel.moveSelectedLayer(-1) }
        }
    }
}

@Composable
fun SoundPanel(
    state: StudioUiState,
    isDark: Boolean,
    viewModel: ChoChoViewModel
) {
    val subColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val snd = state.sound

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidGlassChip(
                label = if (snd.enabled) "🔊 配音已开" else "🔇 已静音",
                selected = snd.enabled,
                isDark = isDark,
                onClick = { viewModel.updateSound { it.copy(enabled = !it.enabled) } }
            )
            Spacer(Modifier.weight(1f))
            ActionPill(
                icon = Icons.Rounded.GraphicEq,
                label = "试听",
                primary = true,
                isDark = isDark,
                onClick = { viewModel.previewVoice() }
            )
            ActionPill(
                icon = Icons.Rounded.Download,
                label = "WAV",
                primary = false,
                isDark = isDark,
                onClick = { viewModel.exportWav() }
            )
        }

        SectionHeader("音色预设（离线 6762 字拼音音库）", subColor)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            items(ChoChoCatalog.VOICE_PRESETS) { preset ->
                LiquidGlassChip(
                    label = preset.label,
                    selected = snd.presetId == preset.id,
                    isDark = isDark,
                    onClick = { viewModel.applyVoicePreset(preset) }
                )
            }
        }

        LiquidSliderRow(
            label = "音高",
            valueText = "${snd.hz.roundToInt()}Hz",
            value = snd.hz,
            range = 280f..640f,
            onValueChange = { v -> viewModel.updateSound { it.copy(hz = v, presetId = "custom") } },
            isDark = isDark
        )
        LiquidSliderRow(
            label = "语速",
            valueText = String.format("%.2fx", snd.rate),
            value = snd.rate,
            range = 0.6f..1.6f,
            onValueChange = { v -> viewModel.updateSound { it.copy(rate = v, presetId = "custom") } },
            isDark = isDark
        )
        LiquidSliderRow(
            label = "音量",
            valueText = "${(snd.volume * 100).roundToInt()}%",
            value = snd.volume,
            range = 0f..1.0f,
            onValueChange = { v -> viewModel.updateSound { it.copy(volume = v) } },
            isDark = isDark
        )
        LiquidToggleRow(
            label = "趣味回声",
            subtitle = "给配音叠加轻盈空间回响效果",
            checked = snd.echo,
            onCheckedChange = { on -> viewModel.updateSound { it.copy(echo = on) } },
            isDark = isDark
        )
    }
}

@Composable
fun AnimPanel(
    state: StudioUiState,
    isDark: Boolean,
    viewModel: ChoChoViewModel
) {
    val subColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val anim = state.anim

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SectionHeader("入场动效", subColor)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            items(EntranceAnim.entries) { mode ->
                LiquidGlassChip(
                    label = mode.label,
                    selected = anim.entrance == mode,
                    isDark = isDark,
                    onClick = { viewModel.updateAnim { it.copy(entrance = mode) } }
                )
            }
        }

        LiquidToggleRow(
            label = "持续上下浮动",
            subtitle = "播放与导出视频时气泡轻盈呼吸起伏",
            checked = anim.bobEnabled,
            onCheckedChange = { on -> viewModel.updateAnim { it.copy(bobEnabled = on) } },
            isDark = isDark
        )
        if (anim.bobEnabled) {
            LiquidSliderRow(
                label = "幅度",
                valueText = "${anim.bobAmp.roundToInt()}px",
                value = anim.bobAmp,
                range = 2f..22f,
                onValueChange = { v -> viewModel.updateAnim { it.copy(bobAmp = v) } },
                isDark = isDark
            )
        }

        LiquidToggleRow(
            label = "打字机光标",
            checked = anim.showCursor,
            onCheckedChange = { on -> viewModel.updateAnim { it.copy(showCursor = on) } },
            isDark = isDark
        )

        LiquidSliderRow(
            label = "间隔",
            valueText = String.format("%.2fs", anim.gapSec),
            value = anim.gapSec,
            range = 0.04f..0.60f,
            onValueChange = { v -> viewModel.updateAnim { it.copy(gapSec = v) } },
            isDark = isDark
        )
        LiquidSliderRow(
            label = "停留",
            valueText = String.format("%.1fs", anim.tailSec),
            value = anim.tailSec,
            range = 0.2f..3.0f,
            onValueChange = { v -> viewModel.updateAnim { it.copy(tailSec = v) } },
            isDark = isDark
        )

        // Visual Dialogue Timeline Strip
        SectionHeader(
            String.format("对话时间轴（总计 %.1f 秒）", state.totalDurationSec),
            subColor
        )
        if (state.bubbles.isEmpty()) {
            Text("暂无气泡节点", color = subColor, fontSize = 12.sp)
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.bubbles.indices.toList()) { idx ->
                    val b = state.bubbles[idx]
                    val span = TimingEngine.bubbleSpan(b, state.sound, state.anim)
                    val selected = b.id == state.selectedId
                    LiquidGlassChip(
                        label = "${idx + 1}. ${b.text.take(6)} (${String.format("%.1fs", span)})",
                        selected = selected,
                        isDark = isDark,
                        onClick = { viewModel.selectBubble(b.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, color: Color) {
    Text(
        text = title,
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
private fun ColorDot(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 3.dp else 1.2.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.18f),
                shape = CircleShape
            )
            .clickable(onClick = onClick)
    )
}

@Composable
private fun ActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    primary: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = when {
        primary -> MaterialTheme.colorScheme.primary
        isDark -> Color.White.copy(alpha = 0.12f)
        else -> Color.White.copy(alpha = 0.72f)
    }
    val fg = when {
        primary -> Color.White
        isDark -> Color(0xFFF1F5F9)
        else -> Color(0xFF0F172A)
    }
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .border(
                1.dp,
                if (primary) Color.White.copy(alpha = 0.35f)
                else if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.90f),
                CircleShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, color = fg, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun IconMiniBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    isDark: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.70f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = if (isDark) Color.White else Color(0xFF0F172A),
            modifier = Modifier.size(18.dp)
        )
    }
}


@Composable
fun SettingsPanel(
    state: StudioUiState,
    isDark: Boolean,
    viewModel: ChoChoViewModel,
    onOpenSystemFolderPicker: () -> Unit
) {
    val s = state.settings
    val titleColor = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val subColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val cardBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.58f)
    val cardBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.85f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Custom Export Path (Built-in Picker + System SAF Folder Picker)
        SectionHeader("自定义导出路径", subColor)
        val cleanFolder = s.exportFolder.trim().trim('/').ifEmpty { "ChoChoStudio" }
        val isSafMode = !s.exportTreeUri.isNullOrBlank()
        val activePathLabel = if (isSafMode) {
            s.exportTreeLabel?.takeIf { it.isNotBlank() } ?: "自定义系统目录"
        } else if (s.exportRootDir == ExportRootDir.AUTO) {
            "自动分类（相册/视频/音乐） / $cleanFolder"
        } else {
            "${s.exportRootDir.dirName} / $cleanFolder"
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(cardBg)
                .border(1.dp, cardBorder, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (isSafMode) "当前模式：系统文件选择器目录" else "当前模式：内置路径选择器",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = activePathLabel,
                color = titleColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActionPill(
                icon = Icons.Rounded.CreateNewFolder,
                label = "内置选择器",
                primary = !isSafMode,
                isDark = isDark,
                onClick = { viewModel.setShowPathPicker(true) },
                modifier = Modifier.weight(1f)
            )
            ActionPill(
                icon = Icons.Rounded.FolderOpen,
                label = "系统文件选择器",
                primary = isSafMode,
                isDark = isDark,
                onClick = onOpenSystemFolderPicker,
                modifier = Modifier.weight(1f)
            )
        }

        // 2. Theme Accent Color
        SectionHeader("主题颜色（当前：${s.accent.label}）", subColor)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AccentPalette.entries.forEach { palette ->
                val dotColor = Color(if (isDark) palette.darkPrimary else palette.lightPrimary)
                val selected = s.accent == palette
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                        .border(
                            width = if (selected) 3.dp else 1.2.dp,
                            color = if (selected) Color.White else Color.Black.copy(alpha = 0.16f),
                            shape = CircleShape
                        )
                        .clickable { viewModel.updateSettings { it.copy(accent = palette) } }
                )
            }
        }

        // 3. Auto Day / Night Switch + Manual Mode
        LiquidToggleRow(
            label = "自动切换白天 / 黑夜",
            subtitle = "开启后跟随手机系统深浅色模式自动切换",
            checked = s.autoDayNight,
            onCheckedChange = { on -> viewModel.updateSettings { it.copy(autoDayNight = on) } },
            isDark = isDark
        )
        if (!s.autoDayNight) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioTheme.entries.forEach { t ->
                    LiquidGlassChip(
                        label = t.label,
                        selected = state.theme == t,
                        isDark = isDark,
                        onClick = { viewModel.setManualTheme(t) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Video Export Quality & FPS
        SectionHeader("视频导出规格", subColor)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VideoQuality.entries.forEach { q ->
                LiquidGlassChip(
                    label = q.label,
                    selected = s.videoQuality == q,
                    isDark = isDark,
                    onClick = { viewModel.updateSettings { it.copy(videoQuality = q) } },
                    modifier = Modifier.weight(1f)
                )
            }
            listOf(30, 60).forEach { fps ->
                LiquidGlassChip(
                    label = "${fps}fps",
                    selected = s.videoFps == fps,
                    isDark = isDark,
                    onClick = { viewModel.updateSettings { it.copy(videoFps = fps) } }
                )
            }
        }

        // 5. Liquid Glass Refraction Intensity
        SectionHeader("液态玻璃折射质感", subColor)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassIntensity.entries.forEach { level ->
                LiquidGlassChip(
                    label = level.label,
                    selected = s.glassIntensity == level,
                    isDark = isDark,
                    onClick = { viewModel.updateSettings { it.copy(glassIntensity = level) } },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 6. Haptics & Auto Share
        LiquidToggleRow(
            label = "触感震动反馈",
            subtitle = "滑动底栏水滴与切换功能时提供细腻震动",
            checked = s.hapticsEnabled,
            onCheckedChange = { on -> viewModel.updateSettings { it.copy(hapticsEnabled = on) } },
            isDark = isDark
        )
        LiquidToggleRow(
            label = "导出完成后自动分享",
            subtitle = "生成视频、静图或音频后直接弹出系统分享面板",
            checked = s.autoShareAfterExport,
            onCheckedChange = { on -> viewModel.updateSettings { it.copy(autoShareAfterExport = on) } },
            isDark = isDark
        )

        // 7. Reset Defaults
        ActionPill(
            icon = Icons.Rounded.RestartAlt,
            label = "恢复默认设置",
            primary = false,
            isDark = isDark,
            onClick = { viewModel.resetSettings() },
            modifier = Modifier.fillMaxWidth()
        )

        // 8. Check for Updates (GitHub Releases)
        val settingsContext = LocalContext.current
        val updateSubtitle = when (val u = state.updateState) {
            is UpdateCheckState.Idle -> "从 GitHub Release 获取最新版本"
            is UpdateCheckState.Checking -> "正在连接 GitHub 检查更新…"
            is UpdateCheckState.Available -> "发现新版本 ${u.info.latestTag} · 点击查看并下载"
            is UpdateCheckState.UpToDate -> "当前已是最新版本 (${u.info.latestTag})"
            is UpdateCheckState.Error -> u.message
        }
        val hasNewUpdate = state.updateState is UpdateCheckState.Available
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    if (hasNewUpdate) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else cardBg
                )
                .border(
                    1.dp,
                    if (hasNewUpdate) MaterialTheme.colorScheme.primary.copy(alpha = 0.50f) else cardBorder,
                    RoundedCornerShape(18.dp)
                )
                .clickable { viewModel.checkForUpdates() }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "检查更新",
                        color = titleColor,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (hasNewUpdate) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "NEW",
                                color = Color.White,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
                Text(
                    text = updateSubtitle,
                    color = if (hasNewUpdate) MaterialTheme.colorScheme.primary else subColor,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            if (state.updateState is UpdateCheckState.Checking) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Icon(
                    imageVector = if (hasNewUpdate) Icons.Rounded.NewReleases else Icons.Rounded.SystemUpdate,
                    contentDescription = "检查更新",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // 9. Author Info Card (links to https://github.com/mzqs233/)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(cardBg)
                .border(1.dp, cardBorder, RoundedCornerShape(18.dp))
                .clickable {
                    GitHubUpdateChecker.openUrlSafely(settingsContext, GitHubUpdateChecker.AUTHOR_GITHUB_URL)
                }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "ChoCho 气泡工坊 · v${viewModel.currentVersionName}",
                    color = titleColor,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "作者：mzqs233 · github.com/mzqs233",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = "作者认证",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Icon(
                    imageVector = Icons.Rounded.OpenInNew,
                    contentDescription = "打开作者 GitHub 主页",
                    tint = subColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // 9. Poetic signature at the very bottom (tap 10 times to unlock the Starlight Easter Egg!)
        val poemHaptic = LocalHapticFeedback.current
        var poemTapCount by remember { mutableIntStateOf(0) }
        Text(
            text = "渡川枕晚霁，双影赴千里。",
            color = if (poemTapCount >= 6) MaterialTheme.colorScheme.primary else subColor.copy(alpha = 0.90f),
            fontSize = 13.sp,
            fontFamily = FontFamily.Serif,
            letterSpacing = 1.6.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (s.hapticsEnabled) poemHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    poemTapCount++
                    if (poemTapCount >= 10) {
                        poemTapCount = 0
                        viewModel.setShowEasterEgg(true)
                    }
                }
                .padding(top = 6.dp, bottom = 10.dp)
        )
    }
}
