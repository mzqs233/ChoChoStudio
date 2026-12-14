package com.chocho.studio.ui

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chocho.studio.export.ExportResult
import com.chocho.studio.model.DockTab
import com.chocho.studio.model.ExportRootDir
import com.chocho.studio.ui.canvas.StageCanvas
import com.chocho.studio.ui.glass.LiquidGlassChip
import com.chocho.studio.ui.glass.LiquidGlassDockBar
import com.chocho.studio.ui.glass.LiquidGlassIconButton
import com.chocho.studio.ui.glass.LiquidGlassPillButton
import com.chocho.studio.ui.glass.LiquidGlassSurface
import com.chocho.studio.ui.panels.AnimPanel
import com.chocho.studio.ui.panels.BubblePalettePanel
import com.chocho.studio.ui.panels.CanvasPanel
import com.chocho.studio.ui.panels.SettingsPanel
import com.chocho.studio.ui.panels.SoundPanel
import com.chocho.studio.ui.panels.TextStylePanel
import com.chocho.studio.update.GitHubUpdateChecker
import com.chocho.studio.update.UpdateCheckState
import com.chocho.studio.viewmodel.ChoChoViewModel
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

@Composable
fun ChoChoStudioScreen(viewModel: ChoChoViewModel, isDark: Boolean) {
    val state by viewModel.uiState.collectAsState()
    val glassMul = state.settings.glassIntensity.multiplier
    val context = LocalContext.current

    // Real Liquid Glass LayerBackdrop capturing ONLY the background wallpaper & pure stage canvas!
    // All drawBackdrop(backdrop) surfaces are siblings ABOVE this Box — never nested inside it.
    val backdrop = rememberLayerBackdrop()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.loadPhotoFromUri(uri)
    }

    val openPhotoPicker = {
        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            viewModel.applySystemExportTree(treeUri)
        }
    }

    val openSystemFolderPicker = {
        try {
            folderPicker.launch(null)
        } catch (_: Exception) {
            viewModel.showToast("当前设备未找到系统文件选择器，可使用内置选择器")
        }
    }

    val dockTabs = remember {
        listOf(
            DockTab.CANVAS to Icons.Rounded.PhotoLibrary,
            DockTab.BUBBLE to Icons.Rounded.ChatBubbleOutline,
            DockTab.TEXT to Icons.Rounded.TextFields,
            DockTab.SOUND to Icons.Rounded.GraphicEq,
            DockTab.ANIM to Icons.Rounded.Animation,
            DockTab.SETTINGS to Icons.Rounded.Settings
        )
    }

    LaunchedEffect(state.pendingAutoShare) {
        val pending = state.pendingAutoShare
        if (pending != null) {
            viewModel.consumeAutoShare()
            shareExport(context, pending)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {

        // LAYER 1: Ambient Mesh Gradient + Pure Interactive Stage (recorded into LayerBackdrop)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
        ) {
            AmbientStudioWallpaper(isDark = isDark)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(
                        top = 66.dp,
                        bottom = if (state.sheetExpanded) 338.dp else 132.dp
                    )
            ) {
                StageCanvas(
                    state = state,
                    isDark = isDark,
                    onSelectBubble = { viewModel.selectBubble(it) },
                    onDoubleTapBubble = { viewModel.openInlineEditor(true) },
                    onDragBubble = { id, dx, dy -> viewModel.moveBubbleBy(id, dx, dy) },
                    onTransformBubble = { id, zoom, rot -> viewModel.transformBubble(id, zoom, rot) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // LAYER 2: Floating Liquid Glass Top Header Bar (uniform 38.dp height, zero text wrapping)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LiquidGlassSurface(
                backdrop = backdrop,
                isDark = isDark,
                shape = CircleShape,
                blurRadius = 16.dp,
                refractionHeight = 10.dp,
                refractionAmount = 18.dp,
                chromaticAberration = true,
                modifier = Modifier
                    .height(38.dp)
                    .clip(CircleShape)
                    .clickable { viewModel.toggleTheme(isDark) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "ChoCho",
                        color = if (isDark) Color.White else Color(0xFF0F172A),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false
                    )
                    val iconRotation by animateFloatAsState(
                        targetValue = if (isDark) 360f else 0f,
                        animationSpec = spring(dampingRatio = 0.62f, stiffness = 260f),
                        label = "sunMoonSpin"
                    )
                    AnimatedContent(
                        targetState = isDark,
                        transitionSpec = {
                            (fadeIn(tween(260)) + scaleIn(initialScale = 0.55f, animationSpec = tween(260))) togetherWith
                                (fadeOut(tween(180)) + scaleOut(targetScale = 0.55f, animationSpec = tween(180)))
                        },
                        label = "sunMoonMorph"
                    ) { dark ->
                        Icon(
                            imageVector = if (dark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "切换主题",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(16.dp)
                                .graphicsLayer { rotationZ = iconRotation }
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            LiquidGlassIconButton(
                backdrop = backdrop,
                isDark = isDark,
                icon = Icons.AutoMirrored.Rounded.Undo,
                contentDescription = "撤销",
                enabled = state.canUndo,
                onClick = { viewModel.undo() },
                size = 36.dp
            )
            LiquidGlassIconButton(
                backdrop = backdrop,
                isDark = isDark,
                icon = Icons.AutoMirrored.Rounded.Redo,
                contentDescription = "重做",
                enabled = state.canRedo,
                onClick = { viewModel.redo() },
                size = 36.dp
            )

            LiquidGlassPillButton(
                backdrop = backdrop,
                isDark = isDark,
                accent = state.isPlaying,
                onClick = { viewModel.togglePlayback() },
                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 0.dp)
            ) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = "播放",
                    tint = if (state.isPlaying) Color.White else if (isDark) Color.White else Color(0xFF0F172A),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = if (state.isPlaying) "停止" else "播放",
                    color = if (state.isPlaying) Color.White else if (isDark) Color.White else Color(0xFF0F172A),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }

            LiquidGlassPillButton(
                backdrop = backdrop,
                isDark = isDark,
                accent = true,
                onClick = { viewModel.setShowExportSheet(true) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.IosShare,
                    contentDescription = "导出",
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "导出",
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // LAYER 3: Floating Quick Action Bar + Collapsible Tool Sheet + Liquid Glass Bottom Dock
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Floating quick-action pill (or live playback status pill) safely outside layerBackdrop!
            if (state.isPlaying) {
                val total = state.totalDurationSec.coerceAtLeast(0.1f)
                LiquidGlassSurface(
                    backdrop = backdrop,
                    isDark = true,
                    shape = CircleShape,
                    blurRadius = 14.dp,
                    refractionHeight = 8.dp,
                    refractionAmount = 16.dp,
                    chromaticAberration = false,
                    tintColor = Color(0x900F172A)
                ) {
                    Text(
                        text = String.format("▶ 正在播放  %.1fs / %.1fs", state.playbackTimeSec, total),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            } else if (state.selectedBubble != null) {
                LiquidGlassSurface(
                    backdrop = backdrop,
                    isDark = isDark,
                    shape = CircleShape,
                    blurRadius = 14.dp,
                    refractionHeight = 10.dp,
                    refractionAmount = 18.dp,
                    chromaticAberration = false,
                    tintColor = if (isDark) Color(0x70101829) else Color(0x88FFFFFF)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        QuickPillAction(
                            icon = Icons.Rounded.Edit,
                            label = "编辑",
                            tint = if (isDark) Color.White else Color(0xFF0F172A),
                            onClick = { viewModel.openInlineEditor(true) }
                        )
                        QuickPillAction(
                            icon = Icons.Rounded.Flip,
                            label = "翻转",
                            tint = if (isDark) Color.White else Color(0xFF0F172A),
                            onClick = { viewModel.updateSelectedBubble(true) { it.copy(flipX = !it.flipX) } }
                        )
                        QuickPillAction(
                            icon = Icons.Rounded.ContentCopy,
                            label = "复制",
                            tint = if (isDark) Color.White else Color(0xFF0F172A),
                            onClick = { viewModel.duplicateSelectedBubble() }
                        )
                        QuickPillAction(
                            icon = Icons.Rounded.DeleteOutline,
                            label = "删除",
                            tint = Color(0xFFEF4444),
                            onClick = { viewModel.deleteSelectedBubble() }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = state.sheetExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                LiquidGlassSurface(
                    backdrop = backdrop,
                    isDark = isDark,
                    shape = RoundedCornerShape(28.dp),
                    blurRadius = 24.dp,
                    refractionHeight = (16f * glassMul).dp,
                    refractionAmount = (30f * glassMul).dp,
                    chromaticAberration = true,
                    tintColor = if (isDark) Color(0x780F172A) else Color(0x88FFFFFF),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = if (state.activeTab == DockTab.SETTINGS) 276.dp else 224.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { viewModel.setSheetExpanded(false) }
                                )
                                .padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = state.activeTab.label,
                                color = if (isDark) Color.White else Color(0xFF0F172A),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(if (isDark) Color.White.copy(alpha = 0.28f) else Color(0x330F172A))
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "收起面板",
                                tint = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        when (state.activeTab) {
                            DockTab.CANVAS -> CanvasPanel(state, isDark, viewModel, openPhotoPicker)
                            DockTab.BUBBLE -> BubblePalettePanel(state, isDark, viewModel)
                            DockTab.TEXT -> TextStylePanel(state, isDark, viewModel)
                            DockTab.SOUND -> SoundPanel(state, isDark, viewModel)
                            DockTab.ANIM -> AnimPanel(state, isDark, viewModel)
                            DockTab.SETTINGS -> SettingsPanel(state, isDark, viewModel, openSystemFolderPicker)
                        }
                    }
                }
            }

            LiquidGlassDockBar(
                backdrop = backdrop,
                isDark = isDark,
                activeTab = state.activeTab,
                sheetExpanded = state.sheetExpanded,
                tabs = dockTabs,
                onSelectTab = { viewModel.setActiveTab(it) },
                hapticsEnabled = state.settings.hapticsEnabled,
                glassMultiplier = glassMul
            )
        }

        // LAYER 4: Floating Liquid Glass Toast
        AnimatedVisibility(
            visible = state.toastMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp)
        ) {
            state.toastMessage?.let { msg ->
                LiquidGlassSurface(
                    backdrop = backdrop,
                    isDark = true,
                    shape = CircleShape,
                    blurRadius = 16.dp,
                    refractionHeight = 10.dp,
                    refractionAmount = 18.dp,
                    chromaticAberration = false,
                    tintColor = Color(0xB80F172A)
                ) {
                    Text(
                        text = msg,
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // LAYER 5: Inline Text Editor Liquid Glass Modal
        if (state.showInlineEditor && state.selectedBubble != null) {
            val sel = state.selectedBubble!!
            GlassOverlayBackdrop(onDismiss = { viewModel.openInlineEditor(false) }) {
                LiquidGlassSurface(
                    backdrop = backdrop,
                    isDark = isDark,
                    shape = RoundedCornerShape(28.dp),
                    blurRadius = 24.dp,
                    refractionHeight = 16.dp,
                    refractionAmount = 28.dp,
                    tintColor = if (isDark) Color(0xBA0F172A) else Color(0xCCFFFFFF),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "编辑气泡台词",
                            color = if (isDark) Color.White else Color(0xFF0F172A),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = sel.text,
                            onValueChange = { txt -> viewModel.updateSelectedBubble { it.copy(text = txt) } },
                            placeholder = { Text("输入想说的话，支持换行和标点分句…") },
                            minLines = 3,
                            maxLines = 5,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            LiquidGlassPillButton(
                                backdrop = backdrop,
                                isDark = isDark,
                                accent = true,
                                onClick = { viewModel.openInlineEditor(false) }
                            ) {
                                Text("完成", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            }
                        }
                    }
                }
            }
        }

        // LAYER 6: Liquid Glass Export Sheet Modal
        if (state.showExportSheet) {
            GlassOverlayBackdrop(onDismiss = { if (!state.isExporting) viewModel.setShowExportSheet(false) }) {
                LiquidGlassSurface(
                    backdrop = backdrop,
                    isDark = isDark,
                    shape = RoundedCornerShape(30.dp),
                    blurRadius = 26.dp,
                    refractionHeight = (16f * glassMul).dp,
                    refractionAmount = (30f * glassMul).dp,
                    tintColor = if (isDark) Color(0xC20F172A) else Color(0xD8FFFFFF),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "导出作品",
                            color = if (isDark) Color.White else Color(0xFF0F172A),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "高清直出保存到系统相册/视频/音乐文件夹，也可一键分享给好友",
                            color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                            fontSize = 12.5.sp
                        )

                        if (state.isExporting) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = state.exportStatusText,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                LinearProgressIndicator(
                                    progress = { state.exportProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape)
                                )
                            }
                        } else {
                            ExportOptionRow(
                                icon = Icons.Rounded.Movie,
                                title = "导出带声音 MP4 视频",
                                subtitle = "H.264 高清画质 + 同步 AAC 萌宠配音",
                                accent = true,
                                isDark = isDark,
                                onClick = { viewModel.exportMp4() }
                            )
                            ExportOptionRow(
                                icon = Icons.Rounded.Image,
                                title = "导出高清 PNG 静图",
                                subtitle = "${state.aspect.width} × ${state.aspect.height} 无损气泡贴图",
                                accent = false,
                                isDark = isDark,
                                onClick = { viewModel.exportPng() }
                            )
                            ExportOptionRow(
                                icon = Icons.Rounded.AudioFile,
                                title = "导出纯配音 WAV 音频",
                                subtitle = "44.1kHz 无损配音素材，可导入剪映使用",
                                accent = false,
                                isDark = isDark,
                                onClick = { viewModel.exportWav() }
                            )
                        }

                        state.lastExport?.let { res ->
                            if (!state.isExporting) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f))
                                        .clickable { shareExport(context, res) }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "最近导出：${res.displayName}",
                                            color = if (isDark) Color.White else Color(0xFF0F172A),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "已存至 ${res.savedLocation} · 点此分享",
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "分享",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // LAYER 7: Clear Confirmation Modal
        if (state.showClearConfirm) {
            GlassOverlayBackdrop(onDismiss = { viewModel.setShowClearConfirm(false) }) {
                LiquidGlassSurface(
                    backdrop = backdrop,
                    isDark = isDark,
                    shape = RoundedCornerShape(26.dp),
                    blurRadius = 24.dp,
                    refractionHeight = 14.dp,
                    refractionAmount = 24.dp,
                    tintColor = if (isDark) Color(0xC80F172A) else Color(0xDCFFFFFF),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "清空画布",
                            color = if (isDark) Color.White else Color(0xFF0F172A),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "确定要清空当前照片与所有气泡吗？（清空后仍可撤销）",
                            color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569),
                            fontSize = 13.5.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LiquidGlassPillButton(
                                backdrop = backdrop,
                                isDark = isDark,
                                onClick = { viewModel.setShowClearConfirm(false) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("取消", color = if (isDark) Color.White else Color(0xFF0F172A), fontWeight = FontWeight.SemiBold)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444))
                                    .clickable { viewModel.clearCanvas() }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("确认清空", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            }
                        }
                    }
                }
            }
        }

        // LAYER 9: Secret Starlight Anniversary Easter Egg Page
        AnimatedVisibility(
            visible = state.showEasterEgg,
            enter = fadeIn(tween(520)) + scaleIn(initialScale = 0.94f, animationSpec = tween(520, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(360)) + scaleOut(targetScale = 0.96f, animationSpec = tween(360))
        ) {
            EasterEggScreen(
                hapticsEnabled = state.settings.hapticsEnabled,
                onClose = { viewModel.setShowEasterEgg(false) }
            )
        }

        // Smooth Day/Night Liquid Light Wave Overlay
        ThemeTransitionWaveOverlay(
            isDark = isDark,
            accentColor = MaterialTheme.colorScheme.primary
        )

        // LAYER 8: Built-in Liquid Glass Directory Picker Modal
        if (state.showPathPickerDialog) {
            var draftRoot by remember(state.showPathPickerDialog) { mutableStateOf(state.settings.exportRootDir) }
            var draftFolder by remember(state.showPathPickerDialog) { mutableStateOf(state.settings.exportFolder) }

            GlassOverlayBackdrop(onDismiss = { viewModel.setShowPathPicker(false) }) {
                LiquidGlassSurface(
                    backdrop = backdrop,
                    isDark = isDark,
                    shape = RoundedCornerShape(30.dp),
                    blurRadius = 26.dp,
                    refractionHeight = 16.dp,
                    refractionAmount = 30.dp,
                    tintColor = if (isDark) Color(0xC80F172A) else Color(0xDEFFFFFF),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 520.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "内置路径选择器",
                                color = if (isDark) Color.White else Color(0xFF0F172A),
                                fontSize = 17.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            LiquidGlassChip(
                                label = "改用系统选择器",
                                selected = false,
                                isDark = isDark,
                                onClick = {
                                    viewModel.setShowPathPicker(false)
                                    openSystemFolderPicker()
                                }
                            )
                        }

                        Text(
                            text = "1. 选择存储根目录",
                            color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ExportRootDir.entries.forEach { dir ->
                                val selected = draftRoot == dir
                                val rowBg = when {
                                    selected -> MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.28f else 0.14f)
                                    isDark -> Color.White.copy(alpha = 0.06f)
                                    else -> Color(0x0D0F172A)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(rowBg)
                                        .border(
                                            width = if (selected) 1.5.dp else 0.8.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { draftRoot = dir }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.Folder,
                                        contentDescription = dir.label,
                                        tint = if (selected) MaterialTheme.colorScheme.primary else if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Text(
                                        text = dir.label,
                                        color = if (isDark) Color.White else Color(0xFF0F172A),
                                        fontSize = 13.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Text(
                            text = "2. 子文件夹名称（支持多级路径如 A/B）",
                            color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        OutlinedTextField(
                            value = draftFolder,
                            onValueChange = { draftFolder = it },
                            singleLine = true,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.FolderOpen,
                                    contentDescription = "子目录",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            placeholder = { Text("ChoChoStudio") },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            items(listOf("ChoChoStudio", "ChoCho导出", "气泡表情", "配音素材")) { preset ->
                                LiquidGlassChip(
                                    label = preset,
                                    selected = draftFolder == preset,
                                    isDark = isDark,
                                    onClick = { draftFolder = preset }
                                )
                            }
                        }

                        val previewFolder = draftFolder.trim().trim('/').ifEmpty { "ChoChoStudio" }
                        val previewPath = if (draftRoot == ExportRootDir.AUTO) {
                            "相册/视频/音乐 / $previewFolder"
                        } else {
                            "内部存储 / ${draftRoot.dirName} / $previewFolder"
                        }
                        Text(
                            text = "目标路径：$previewPath",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LiquidGlassPillButton(
                                backdrop = backdrop,
                                isDark = isDark,
                                onClick = { viewModel.setShowPathPicker(false) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("取消", color = if (isDark) Color.White else Color(0xFF0F172A), fontWeight = FontWeight.SemiBold)
                            }
                            LiquidGlassPillButton(
                                backdrop = backdrop,
                                isDark = isDark,
                                accent = true,
                                onClick = { viewModel.applyBuiltInExportPath(draftRoot, draftFolder) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("确认路径", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // LAYER 8B: GitHub Release Update Check Modal
        if (state.showUpdateDialog) {
            GlassOverlayBackdrop(onDismiss = { viewModel.dismissUpdateDialog() }) {
                LiquidGlassSurface(
                    backdrop = backdrop,
                    isDark = isDark,
                    shape = RoundedCornerShape(28.dp),
                    blurRadius = 26.dp,
                    refractionHeight = (16f * glassMul).dp,
                    refractionAmount = (30f * glassMul).dp,
                    tintColor = if (isDark) Color(0xCC0F172A) else Color(0xE0FFFFFF),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp)
                ) {
                    val primaryText = if (isDark) Color.White else Color(0xFF0F172A)
                    val subText = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                    val noteBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0x0F0F172A)

                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (val u = state.updateState) {
                            is UpdateCheckState.Available -> {
                                val info = u.info
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NewReleases,
                                        contentDescription = "发现新版本",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "发现新版本 ${info.latestTag}",
                                            color = primaryText,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "当前版本 ${info.currentVersion} → 最新 ${info.latestTag}",
                                            color = subText,
                                            fontSize = 12.sp
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 180.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(noteBg)
                                        .verticalScroll(rememberScrollState())
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = info.releaseNotes,
                                        color = primaryText.copy(alpha = 0.90f),
                                        fontSize = 12.5.sp,
                                        lineHeight = 19.sp
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    LiquidGlassPillButton(
                                        backdrop = backdrop,
                                        isDark = isDark,
                                        accent = false,
                                        onClick = {
                                            GitHubUpdateChecker.openUrlSafely(context, info.releasePageUrl)
                                            viewModel.dismissUpdateDialog()
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Release 页面", color = primaryText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    LiquidGlassPillButton(
                                        backdrop = backdrop,
                                        isDark = isDark,
                                        accent = true,
                                        onClick = {
                                            val dl = info.apkDownloadUrl ?: info.releasePageUrl
                                            GitHubUpdateChecker.openUrlSafely(context, dl)
                                            viewModel.dismissUpdateDialog()
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        val sizeTag = GitHubUpdateChecker.formatFileSize(info.apkSizeBytes)
                                        val btnText = if (info.apkDownloadUrl != null && sizeTag.isNotEmpty()) {
                                            "下载 ($sizeTag)"
                                        } else {
                                            "前往下载"
                                        }
                                        Text(btnText, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            is UpdateCheckState.UpToDate -> {
                                val info = u.info
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "已是最新",
                                        tint = Color(0xFF10B981),
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "当前已是最新版本",
                                            color = primaryText,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "本地 ${info.currentVersion} · GitHub 最新 ${info.latestTag}",
                                            color = subText,
                                            fontSize = 12.sp
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    LiquidGlassPillButton(
                                        backdrop = backdrop,
                                        isDark = isDark,
                                        accent = false,
                                        onClick = {
                                            GitHubUpdateChecker.openUrlSafely(context, info.releasePageUrl)
                                            viewModel.dismissUpdateDialog()
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("查看 Release", color = primaryText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    LiquidGlassPillButton(
                                        backdrop = backdrop,
                                        isDark = isDark,
                                        accent = true,
                                        onClick = { viewModel.dismissUpdateDialog() },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("知道了", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            is UpdateCheckState.Error -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudOff,
                                        contentDescription = "检查失败",
                                        tint = Color(0xFFF59E0B),
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Text(
                                        text = "检查更新未完成",
                                        color = primaryText,
                                        fontSize = 16.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Text(
                                    text = u.message,
                                    color = subText,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    LiquidGlassPillButton(
                                        backdrop = backdrop,
                                        isDark = isDark,
                                        accent = false,
                                        onClick = {
                                            GitHubUpdateChecker.openUrlSafely(context, u.fallbackUrl)
                                            viewModel.dismissUpdateDialog()
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("打开 Releases", color = primaryText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    LiquidGlassPillButton(
                                        backdrop = backdrop,
                                        isDark = isDark,
                                        accent = true,
                                        onClick = { viewModel.checkForUpdates() },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("重试", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            else -> {
                                viewModel.dismissUpdateDialog()
                            }
                        }
                    }
                }
            }
        }

    }
}

@Composable
private fun QuickPillAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(3.dp))
        Text(label, color = tint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AmbientStudioWallpaper(isDark: Boolean) {
    val darkProgress by animateFloatAsState(
        targetValue = if (isDark) 1f else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "wallpaperDarkProgress"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val bg0 = lerp(Color(0xFFEAF7F3), Color(0xFF090E1A), darkProgress)
        val bg1 = lerp(Color(0xFFE8F1FF), Color(0xFF111C33), darkProgress)
        val bg2 = lerp(Color(0xFFF7ECFF), Color(0xFF1A1330), darkProgress)
        drawRect(brush = Brush.linearGradient(colors = listOf(bg0, bg1, bg2)))

        val orb1 = lerp(Color(0x665EEAD4), Color(0x550EA5E9), darkProgress)
        val orb2 = lerp(Color(0x5593C5FD), Color(0x4D8B5CF6), darkProgress)
        val orb3 = lerp(Color(0x4DF9A8D4), Color(0x40EC4899), darkProgress)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orb1, Color.Transparent),
                center = Offset(w * (0.18f + 0.05f * darkProgress), h * (0.16f + 0.03f * darkProgress)),
                radius = w * 0.65f
            ),
            radius = w * 0.65f,
            center = Offset(w * (0.18f + 0.05f * darkProgress), h * (0.16f + 0.03f * darkProgress))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orb2, Color.Transparent),
                center = Offset(w * (0.85f - 0.04f * darkProgress), h * (0.72f - 0.04f * darkProgress)),
                radius = w * 0.68f
            ),
            radius = w * 0.68f,
            center = Offset(w * (0.85f - 0.04f * darkProgress), h * (0.72f - 0.04f * darkProgress))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orb3, Color.Transparent),
                center = Offset(w * 0.25f, h * 0.88f),
                radius = w * 0.55f
            ),
            radius = w * 0.55f,
            center = Offset(w * 0.25f, h * 0.88f)
        )
    }
}

@Composable
private fun ThemeTransitionWaveOverlay(
    isDark: Boolean,
    accentColor: Color
) {
    var initialized by remember { mutableStateOf(false) }
    val waveProgress = remember { Animatable(1f) }
    var waveTargetDark by remember { mutableStateOf(isDark) }

    LaunchedEffect(isDark) {
        if (!initialized) {
            initialized = true
            return@LaunchedEffect
        }
        waveTargetDark = isDark
        waveProgress.snapTo(0f)
        waveProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 580, easing = FastOutSlowInEasing)
        )
    }

    val p = waveProgress.value
    if (p < 0.995f) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val origin = Offset(size.width * 0.16f, size.height * 0.07f)
            val maxR = kotlin.math.hypot(size.width.toDouble(), size.height.toDouble()).toFloat() * 1.12f
            val r = (maxR * p).coerceAtLeast(1f)
            val fadeOut = (1f - p).coerceIn(0f, 1f)
            val ringColor = if (waveTargetDark) Color(0xFF38BDF8) else Color(0xFFFDE68A)

            // Soft luminous aurora veil expanding outward
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        accentColor.copy(alpha = 0.16f * fadeOut),
                        ringColor.copy(alpha = 0.30f * fadeOut),
                        Color.Transparent
                    ),
                    center = origin,
                    radius = r
                ),
                radius = r,
                center = origin
            )
            // Crisp liquid-light shockwave rim
            drawCircle(
                color = ringColor.copy(alpha = 0.45f * fadeOut),
                radius = r * 0.94f,
                center = origin,
                style = Stroke(width = (10f + 16f * fadeOut))
            )
        }
    }
}

@Composable
private fun GlassOverlayBackdrop(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.34f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
        ) {
            content()
        }
    }
}

@Composable
private fun ExportOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Boolean,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val bg = when {
        accent -> MaterialTheme.colorScheme.primary
        isDark -> Color.White.copy(alpha = 0.10f)
        else -> Color(0x140F172A)
    }
    val fg = when {
        accent -> Color.White
        isDark -> Color.White
        else -> Color(0xFF0F172A)
    }
    val sub = when {
        accent -> Color.White.copy(alpha = 0.85f)
        isDark -> Color(0xFF94A3B8)
        else -> Color(0xFF64748B)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = title, tint = fg, modifier = Modifier.size(24.dp))
        Column {
            Text(title, color = fg, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = sub, fontSize = 11.5.sp)
        }
    }
}

private fun shareExport(context: Context, res: ExportResult) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = res.mimeType
        putExtra(Intent.EXTRA_STREAM, res.shareUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "分享 ${res.displayName}"))
}
