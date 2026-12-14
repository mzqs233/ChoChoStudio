package com.chocho.studio.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chocho.studio.audio.AnimaleseEngine
import com.chocho.studio.audio.TimingEngine
import com.chocho.studio.export.ExportResult
import com.chocho.studio.export.MediaExporter
import com.chocho.studio.model.AccentPalette
import com.chocho.studio.model.AnimConfig
import com.chocho.studio.model.AppSettings
import com.chocho.studio.model.ExportRootDir
import com.chocho.studio.model.GlassIntensity
import com.chocho.studio.model.VideoQuality
import com.chocho.studio.model.BubbleCategory
import com.chocho.studio.model.BubbleFont
import com.chocho.studio.model.BubbleItem
import com.chocho.studio.model.CanvasAspect
import com.chocho.studio.model.CanvasBackdropPreset
import com.chocho.studio.model.ChoChoCatalog
import com.chocho.studio.model.DockTab
import com.chocho.studio.model.EntranceAnim
import com.chocho.studio.model.PhotoFilter
import com.chocho.studio.model.SoundConfig
import com.chocho.studio.model.StudioTheme
import com.chocho.studio.model.TextAlignMode
import com.chocho.studio.model.VoicePreset
import com.chocho.studio.update.GitHubUpdateChecker
import com.chocho.studio.update.UpdateCheckState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

data class StudioUiState(
    val theme: StudioTheme = StudioTheme.LIGHT_AURORA,
    val settings: AppSettings = AppSettings(),
    val pendingAutoShare: ExportResult? = null,
    val aspect: CanvasAspect = CanvasAspect.SQUARE,
    val photo: Bitmap? = null,
    val photoFilter: PhotoFilter = PhotoFilter.NONE,
    val backdropPreset: CanvasBackdropPreset = CanvasBackdropPreset.AURORA_GLASS,
    val bubbles: List<BubbleItem> = emptyList(),
    val selectedId: String? = null,
    val activeTab: DockTab = DockTab.BUBBLE,
    val sheetExpanded: Boolean = true,
    val selectedCategory: BubbleCategory = BubbleCategory.ALL,
    val sound: SoundConfig = SoundConfig(),
    val anim: AnimConfig = AnimConfig(),
    val isPlaying: Boolean = false,
    val playbackTimeSec: Float = 0f,
    val isExporting: Boolean = false,
    val exportProgress: Float = 0f,
    val exportStatusText: String = "",
    val lastExport: ExportResult? = null,
    val showExportSheet: Boolean = false,
    val showInlineEditor: Boolean = false,
    val showClearConfirm: Boolean = false,
    val showPathPickerDialog: Boolean = false,
    val showEasterEgg: Boolean = false,
    val updateState: UpdateCheckState = UpdateCheckState.Idle,
    val showUpdateDialog: Boolean = false,
    val toastMessage: String? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false
) {
    val selectedBubble: BubbleItem?
        get() = bubbles.find { it.id == selectedId }

    val totalDurationSec: Float
        get() = TimingEngine.totalDuration(bubbles, sound, anim)
}

class ChoChoViewModel(application: Application) : AndroidViewModel(application) {

    val audioEngine = AnimaleseEngine(application)

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<List<BubbleItem>>()
    private val redoStack = ArrayDeque<List<BubbleItem>>()

    private var playJob: Job? = null
    private var previewVoiceJob: Job? = null
    private var toastJob: Job? = null

    private val prefs by lazy {
        getApplication<Application>().getSharedPreferences("chocho_settings_v2", Context.MODE_PRIVATE)
    }

    init {
        loadSavedSettings()
        viewModelScope.launch {
            audioEngine.ensureLoaded()
        }
        loadDemoTemplate(0, silent = true)
    }

    private fun loadSavedSettings() {
        val rootId = prefs.getString("exportRootDir", ExportRootDir.AUTO.id)
        val rootDir = ExportRootDir.entries.find { it.id == rootId } ?: ExportRootDir.AUTO
        val folder = prefs.getString("exportFolder", "ChoChoStudio") ?: "ChoChoStudio"
        val treeUri = prefs.getString("exportTreeUri", null)
        val treeLabel = prefs.getString("exportTreeLabel", null)
        val accentId = prefs.getString("accent", AccentPalette.SKY.id)
        val accent = AccentPalette.entries.find { it.id == accentId } ?: AccentPalette.SKY
        val autoDayNight = prefs.getBoolean("autoDayNight", true)
        val haptics = prefs.getBoolean("haptics", true)
        val qualityId = prefs.getString("videoQuality", VideoQuality.FHD_1080.id)
        val quality = VideoQuality.entries.find { it.id == qualityId } ?: VideoQuality.FHD_1080
        val fps = prefs.getInt("videoFps", 30)
        val glassId = prefs.getString("glassIntensity", GlassIntensity.STANDARD.id)
        val glass = GlassIntensity.entries.find { it.id == glassId } ?: GlassIntensity.STANDARD
        val autoShare = prefs.getBoolean("autoShare", false)
        val darkManual = prefs.getBoolean("manualDark", false)
        _uiState.update {
            it.copy(
                theme = if (darkManual) StudioTheme.MIDNIGHT_GLASS else StudioTheme.LIGHT_AURORA,
                settings = AppSettings(
                    exportRootDir = rootDir,
                    exportFolder = folder,
                    exportTreeUri = treeUri,
                    exportTreeLabel = treeLabel,
                    accent = accent,
                    autoDayNight = autoDayNight,
                    hapticsEnabled = haptics,
                    videoQuality = quality,
                    videoFps = fps,
                    glassIntensity = glass,
                    autoShareAfterExport = autoShare
                )
            )
        }
    }

    private fun saveSettings(s: AppSettings, theme: StudioTheme) {
        prefs.edit()
            .putString("exportRootDir", s.exportRootDir.id)
            .putString("exportFolder", s.exportFolder)
            .putString("exportTreeUri", s.exportTreeUri)
            .putString("exportTreeLabel", s.exportTreeLabel)
            .putString("accent", s.accent.id)
            .putBoolean("autoDayNight", s.autoDayNight)
            .putBoolean("haptics", s.hapticsEnabled)
            .putString("videoQuality", s.videoQuality.id)
            .putInt("videoFps", s.videoFps)
            .putString("glassIntensity", s.glassIntensity.id)
            .putBoolean("autoShare", s.autoShareAfterExport)
            .putBoolean("manualDark", theme.isDark)
            .apply()
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        _uiState.update { cur ->
            val next = transform(cur.settings)
            saveSettings(next, cur.theme)
            cur.copy(settings = next)
        }
    }

    fun setManualTheme(theme: StudioTheme) {
        _uiState.update { cur ->
            val nextSettings = cur.settings.copy(autoDayNight = false)
            saveSettings(nextSettings, theme)
            cur.copy(theme = theme, settings = nextSettings)
        }
    }

    fun resetSettings() {
        val def = AppSettings()
        val defTheme = StudioTheme.LIGHT_AURORA
        saveSettings(def, defTheme)
        _uiState.update { it.copy(theme = defTheme, settings = def) }
        showToast("已恢复默认设置")
    }


    fun setShowEasterEgg(show: Boolean) {
        _uiState.update { it.copy(showEasterEgg = show) }
    }

    fun setShowPathPicker(show: Boolean) {
        _uiState.update { it.copy(showPathPickerDialog = show) }
    }

    fun applyBuiltInExportPath(root: ExportRootDir, folder: String) {
        val clean = folder.trim().trim('/').ifEmpty { "ChoChoStudio" }
        updateSettings {
            it.copy(
                exportRootDir = root,
                exportFolder = clean,
                exportTreeUri = null,
                exportTreeLabel = null
            )
        }
        _uiState.update { it.copy(showPathPickerDialog = false) }
        val preview = if (root == ExportRootDir.AUTO) "自动分类 / $clean" else "${root.dirName} / $clean"
        showToast("已设置导出路径：$preview")
    }

    fun applySystemExportTree(uri: Uri) {
        val cr = getApplication<Application>().contentResolver
        try {
            cr.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: Exception) {
        }
        val label = formatTreeUriLabel(uri)
        updateSettings {
            it.copy(
                exportTreeUri = uri.toString(),
                exportTreeLabel = label
            )
        }
        _uiState.update { it.copy(showPathPickerDialog = false) }
        showToast("已绑定系统目录：$label")
    }

    private fun formatTreeUriLabel(uri: Uri): String {
        return try {
            val docId = DocumentsContract.getTreeDocumentId(uri)
            when {
                docId.startsWith("primary:") -> {
                    val rel = docId.removePrefix("primary:").trim('/')
                    if (rel.isEmpty()) "内部存储根目录" else "内部存储 / $rel"
                }
                docId.contains(":") -> {
                    val parts = docId.split(":", limit = 2)
                    val rel = parts.getOrNull(1)?.trim('/') ?: ""
                    if (rel.isEmpty()) "外部存储 (${parts[0]})" else "外部存储 / $rel"
                }
                else -> docId
            }
        } catch (_: Exception) {
            uri.lastPathSegment ?: "自定义系统目录"
        }
    }

    fun consumeAutoShare() {
        _uiState.update { it.copy(pendingAutoShare = null) }
    }

    private fun pushHistory(current: List<BubbleItem>) {
        undoStack.addLast(current)
        if (undoStack.size > 30) undoStack.removeFirst()
        redoStack.clear()
        syncHistoryFlags()
    }

    private fun syncHistoryFlags() {
        _uiState.update { it.copy(canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty()) }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        stopPlayback()
        val prev = undoStack.removeLast()
        redoStack.addLast(_uiState.value.bubbles)
        _uiState.update {
            it.copy(
                bubbles = prev,
                selectedId = prev.lastOrNull()?.id,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        stopPlayback()
        val next = redoStack.removeLast()
        undoStack.addLast(_uiState.value.bubbles)
        _uiState.update {
            it.copy(
                bubbles = next,
                selectedId = next.lastOrNull()?.id,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun showToast(msg: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = msg) }
        toastJob = viewModelScope.launch {
            delay(2400L)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    fun toggleTheme(currentlyDark: Boolean) {
        val next = if (currentlyDark) StudioTheme.LIGHT_AURORA else StudioTheme.MIDNIGHT_GLASS
        setManualTheme(next)
        showToast("已切换为${next.label}")
    }

    fun setActiveTab(tab: DockTab) {
        _uiState.update {
            val shouldExpand = if (it.activeTab == tab) !it.sheetExpanded else true
            it.copy(activeTab = tab, sheetExpanded = shouldExpand)
        }
    }

    fun setSheetExpanded(expanded: Boolean) {
        _uiState.update { it.copy(sheetExpanded = expanded) }
    }

    fun setSelectedCategory(cat: BubbleCategory) {
        _uiState.update { it.copy(selectedCategory = cat) }
    }

    fun setAspect(aspect: CanvasAspect) {
        val old = _uiState.value.aspect
        if (old == aspect) return
        val sx = aspect.width.toFloat() / old.width.toFloat()
        val sy = aspect.height.toFloat() / old.height.toFloat()
        _uiState.update { st ->
            st.copy(
                aspect = aspect,
                bubbles = st.bubbles.map { b ->
                    b.copy(x = b.x * sx, y = b.y * sy)
                }
            )
        }
    }

    fun setBackdropPreset(preset: CanvasBackdropPreset) {
        _uiState.update { it.copy(backdropPreset = preset) }
    }

    fun setPhotoFilter(filter: PhotoFilter) {
        _uiState.update { it.copy(photoFilter = filter) }
    }

    fun clearPhoto() {
        _uiState.update { it.copy(photo = null, photoFilter = PhotoFilter.NONE) }
        showToast("已切换回流璃渐变背景")
    }

    fun loadPhotoFromUri(uri: Uri) {
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                try {
                    val cr = getApplication<Application>().contentResolver
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                    val maxDim = max(opts.outWidth, opts.outHeight)
                    var sample = 1
                    while (maxDim / sample > 2048) sample *= 2
                    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                    cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
                } catch (_: Exception) {
                    null
                }
            }
            if (bmp != null) {
                _uiState.update { it.copy(photo = bmp) }
                showToast("照片已加载")
            } else {
                showToast("无法读取图片，请重试")
            }
        }
    }

    fun addBubble(styleId: String) {
        stopPlayback()
        val st = _uiState.value
        pushHistory(st.bubbles)
        val style = ChoChoCatalog.styleOf(styleId)
        val count = st.bubbles.size
        val cx = st.aspect.width * 0.5f + ((count % 3) - 1) * 55f
        val cy = st.aspect.height * (0.34f + (count % 3) * 0.16f)
        val newItem = BubbleItem(
            styleId = styleId,
            text = if (count == 0) "今天也要开心呀～" else "点我编辑文字",
            x = cx.coerceIn(180f, st.aspect.width - 180f),
            y = cy.coerceIn(180f, st.aspect.height - 180f),
            scale = 1.15f,
            textColor = style.defaultTextColor
        )
        _uiState.update {
            it.copy(
                bubbles = it.bubbles + newItem,
                selectedId = newItem.id
            )
        }
    }

    fun selectBubble(id: String?) {
        _uiState.update { it.copy(selectedId = id) }
    }

    fun openInlineEditor(open: Boolean) {
        _uiState.update { it.copy(showInlineEditor = open) }
    }

    fun updateSelectedBubble(recordHistory: Boolean = false, transform: (BubbleItem) -> BubbleItem) {
        val st = _uiState.value
        val id = st.selectedId ?: return
        if (recordHistory) pushHistory(st.bubbles)
        _uiState.update { cur ->
            cur.copy(bubbles = cur.bubbles.map { if (it.id == id) transform(it) else it })
        }
    }

    fun moveBubbleBy(id: String, dx: Float, dy: Float) {
        val st = _uiState.value
        val maxW = st.aspect.width.toFloat()
        val maxH = st.aspect.height.toFloat()
        _uiState.update { cur ->
            cur.copy(
                bubbles = cur.bubbles.map { b ->
                    if (b.id == id) {
                        var nx = (b.x + dx).coerceIn(60f, maxW - 60f)
                        var ny = (b.y + dy).coerceIn(60f, maxH - 60f)
                        if (kotlin.math.abs(nx - maxW / 2f) < 14f) nx = maxW / 2f
                        if (kotlin.math.abs(ny - maxH / 2f) < 14f) ny = maxH / 2f
                        b.copy(x = nx, y = ny)
                    } else b
                }
            )
        }
    }

    fun transformBubble(id: String, zoomFactor: Float, rotationDelta: Float) {
        _uiState.update { cur ->
            cur.copy(
                bubbles = cur.bubbles.map { b ->
                    if (b.id == id) {
                        b.copy(
                            scale = (b.scale * zoomFactor).coerceIn(0.45f, 3.0f),
                            rotation = (b.rotation + rotationDelta) % 360f
                        )
                    } else b
                }
            )
        }
    }

    fun deleteSelectedBubble() {
        val st = _uiState.value
        val id = st.selectedId ?: return
        stopPlayback()
        pushHistory(st.bubbles)
        val remaining = st.bubbles.filterNot { it.id == id }
        _uiState.update {
            it.copy(
                bubbles = remaining,
                selectedId = remaining.lastOrNull()?.id,
                showInlineEditor = false
            )
        }
    }

    fun duplicateSelectedBubble() {
        val st = _uiState.value
        val sel = st.selectedBubble ?: return
        stopPlayback()
        pushHistory(st.bubbles)
        val dup = sel.copy(
            id = "b_" + java.util.UUID.randomUUID().toString().take(8),
            x = min(st.aspect.width - 120f, sel.x + 56f),
            y = min(st.aspect.height - 120f, sel.y + 56f)
        )
        _uiState.update {
            it.copy(
                bubbles = it.bubbles + dup,
                selectedId = dup.id
            )
        }
    }

    fun moveSelectedLayer(delta: Int) {
        val st = _uiState.value
        val idx = st.bubbles.indexOfFirst { it.id == st.selectedId }
        if (idx < 0) return
        val target = (idx + delta).coerceIn(0, st.bubbles.lastIndex)
        if (target == idx) return
        pushHistory(st.bubbles)
        val mutable = st.bubbles.toMutableList()
        val item = mutable.removeAt(idx)
        mutable.add(target, item)
        _uiState.update { it.copy(bubbles = mutable) }
    }

    fun applyVoicePreset(preset: VoicePreset) {
        _uiState.update {
            it.copy(
                sound = it.sound.copy(
                    presetId = preset.id,
                    hz = preset.hz,
                    rate = preset.rate,
                    bright = preset.bright,
                    echo = preset.echo
                )
            )
        }
    }

    fun updateSound(transform: (SoundConfig) -> SoundConfig) {
        _uiState.update { it.copy(sound = transform(it.sound)) }
    }

    fun updateAnim(transform: (AnimConfig) -> AnimConfig) {
        _uiState.update { it.copy(anim = transform(it.anim)) }
    }

    fun previewVoice() {
        previewVoiceJob?.cancel()
        stopPlayback()
        val st = _uiState.value
        val targetBubbles = st.selectedBubble?.let { listOf(it) } ?: st.bubbles
        if (targetBubbles.isEmpty()) {
            showToast("先添加一个气泡再试听哦")
            return
        }
        previewVoiceJob = viewModelScope.launch {
            val pcm = audioEngine.renderPcm(targetBubbles, st.sound.copy(enabled = true), st.anim)
            audioEngine.playPcm(pcm)
        }
    }

    fun togglePlayback() {
        if (_uiState.value.isPlaying) {
            stopPlayback()
        } else {
            startPlayback()
        }
    }

    private fun startPlayback() {
        val st = _uiState.value
        if (st.bubbles.isEmpty()) {
            showToast("画布上还没有气泡哦")
            return
        }
        stopPlayback()
        val total = st.totalDurationSec.coerceAtLeast(0.8f)
        _uiState.update { it.copy(isPlaying = true, playbackTimeSec = 0f, showInlineEditor = false) }

        playJob = viewModelScope.launch {
            val pcm = if (st.sound.enabled) {
                audioEngine.renderPcm(st.bubbles, st.sound, st.anim)
            } else FloatArray(0)

            val audioLaunch = if (st.sound.enabled && pcm.isNotEmpty()) {
                launch { audioEngine.playPcm(pcm) }
            } else null

            val startNs = System.nanoTime()
            while (isActive) {
                val elapsedSec = (System.nanoTime() - startNs) / 1_000_000_000f
                if (elapsedSec >= total) {
                    _uiState.update { it.copy(isPlaying = false, playbackTimeSec = 0f) }
                    break
                }
                _uiState.update { it.copy(playbackTimeSec = elapsedSec) }
                delay(16L)
            }
            audioLaunch?.cancel()
            audioEngine.stopPlayback()
        }
    }

    fun stopPlayback() {
        playJob?.cancel()
        playJob = null
        previewVoiceJob?.cancel()
        previewVoiceJob = null
        audioEngine.stopPlayback()
        if (_uiState.value.isPlaying) {
            _uiState.update { it.copy(isPlaying = false, playbackTimeSec = 0f) }
        }
    }

    fun setShowExportSheet(show: Boolean) {
        _uiState.update { it.copy(showExportSheet = show) }
    }

    fun setShowClearConfirm(show: Boolean) {
        _uiState.update { it.copy(showClearConfirm = show) }
    }

    fun clearCanvas() {
        stopPlayback()
        pushHistory(_uiState.value.bubbles)
        _uiState.update {
            it.copy(
                photo = null,
                photoFilter = PhotoFilter.NONE,
                bubbles = emptyList(),
                selectedId = null,
                showClearConfirm = false
            )
        }
        showToast("已清空画布")
    }

    fun loadDemoTemplate(index: Int, silent: Boolean = false) {
        stopPlayback()
        val st = _uiState.value
        val w = st.aspect.width.toFloat()
        val h = st.aspect.height.toFloat()
        val (preset, items) = when (index % 3) {
            0 -> CanvasBackdropPreset.AURORA_GLASS to listOf(
                BubbleItem(
                    styleId = "gl1",
                    text = "你好呀！我是 ChoCho",
                    x = w * 0.44f,
                    y = h * 0.34f,
                    scale = 1.26f,
                    font = BubbleFont.YUAN,
                    fontSize = 54f,
                    textColor = 0xFF153B34.toInt()
                ),
                BubbleItem(
                    styleId = "td4",
                    text = "点我换照片！还能导出配音视频哦～",
                    x = w * 0.56f,
                    y = h * 0.67f,
                    scale = 1.24f,
                    flipX = true,
                    font = BubbleFont.HEI,
                    fontSize = 44f,
                    textColor = 0xFF1F3D2E.toInt(),
                    splitSentences = true,
                    splitComma = true
                )
            )
            1 -> CanvasBackdropPreset.PEACH_SUNSET to listOf(
                BubbleItem(
                    styleId = "cr2",
                    text = "今天晚饭吃什么好呢？",
                    x = w * 0.50f,
                    y = h * 0.33f,
                    scale = 1.25f,
                    font = BubbleFont.YUAN,
                    fontSize = 50f,
                    textColor = 0xFF3B2230.toInt()
                ),
                BubbleItem(
                    styleId = "gr1",
                    text = "当然是火锅配奶茶！",
                    x = w * 0.52f,
                    y = h * 0.68f,
                    scale = 1.22f,
                    font = BubbleFont.HEI,
                    fontSize = 52f,
                    textColor = 0xFF6B2435.toInt(),
                    bgColor = 0xFFFFD6E0.toInt()
                )
            )
            else -> CanvasBackdropPreset.MIDNIGHT_NEON to listOf(
                BubbleItem(
                    styleId = "cr1",
                    text = "Liquid Glass 液态玻璃",
                    x = w * 0.50f,
                    y = h * 0.36f,
                    scale = 1.28f,
                    font = BubbleFont.HEI,
                    fontSize = 50f,
                    textColor = 0xFFFFFFFF.toInt()
                ),
                BubbleItem(
                    styleId = "cr3",
                    text = "按下播放听听我的声音！",
                    x = w * 0.50f,
                    y = h * 0.68f,
                    scale = 1.20f,
                    font = BubbleFont.MONO,
                    fontSize = 44f,
                    textColor = 0xFF1E293B.toInt()
                )
            )
        }
        _uiState.update {
            it.copy(
                backdropPreset = preset,
                bubbles = items,
                selectedId = items.firstOrNull()?.id
            )
        }
        if (!silent) showToast("已切换创意模板")
    }

    fun exportPng() {
        val st = _uiState.value
        if (st.isExporting) return
        stopPlayback()
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, exportProgress = 0.4f, exportStatusText = "正在生成高清 PNG…") }
            try {
                val res = MediaExporter.exportPng(
                    context = getApplication(),
                    aspect = st.aspect,
                    photo = st.photo,
                    photoFilter = st.photoFilter,
                    backdropPreset = st.backdropPreset,
                    bubbles = st.bubbles,
                    sound = st.sound,
                    anim = st.anim,
                    exportRootDir = st.settings.exportRootDir,
                    exportFolder = st.settings.exportFolder,
                    exportTreeUri = st.settings.exportTreeUri,
                    exportTreeLabel = st.settings.exportTreeLabel
                )
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        exportProgress = 1f,
                        lastExport = res,
                        pendingAutoShare = if (st.settings.autoShareAfterExport) res else null
                    )
                }
                showToast("PNG 已保存到 ${res.savedLocation}")
            } catch (e: Exception) {
                _uiState.update { it.copy(isExporting = false, exportProgress = 0f) }
                showToast("导出失败：${e.localizedMessage ?: "未知错误"}")
            }
        }
    }

    fun exportWav() {
        val st = _uiState.value
        if (st.isExporting) return
        if (st.bubbles.isEmpty()) {
            showToast("画布上还没有气泡文字")
            return
        }
        stopPlayback()
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, exportProgress = 0.5f, exportStatusText = "正在合成 WAV 配音…") }
            try {
                val res = MediaExporter.exportWav(
                    context = getApplication(),
                    audioEngine = audioEngine,
                    bubbles = st.bubbles,
                    sound = st.sound.copy(enabled = true),
                    anim = st.anim,
                    exportRootDir = st.settings.exportRootDir,
                    exportFolder = st.settings.exportFolder,
                    exportTreeUri = st.settings.exportTreeUri,
                    exportTreeLabel = st.settings.exportTreeLabel
                )
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        exportProgress = 1f,
                        lastExport = res,
                        pendingAutoShare = if (st.settings.autoShareAfterExport) res else null
                    )
                }
                showToast("WAV 已保存到 ${res.savedLocation}")
            } catch (e: Exception) {
                _uiState.update { it.copy(isExporting = false, exportProgress = 0f) }
                showToast("导出失败：${e.localizedMessage ?: "未知错误"}")
            }
        }
    }

    fun exportMp4() {
        val st = _uiState.value
        if (st.isExporting) return
        if (st.bubbles.isEmpty()) {
            showToast("请先添加至少一个气泡")
            return
        }
        stopPlayback()
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, exportProgress = 0.05f, exportStatusText = "正在编码带声 MP4 视频…") }
            try {
                val res = MediaExporter.exportMp4(
                    context = getApplication(),
                    audioEngine = audioEngine,
                    aspect = st.aspect,
                    photo = st.photo,
                    photoFilter = st.photoFilter,
                    backdropPreset = st.backdropPreset,
                    bubbles = st.bubbles,
                    sound = st.sound,
                    anim = st.anim,
                    exportRootDir = st.settings.exportRootDir,
                    exportFolder = st.settings.exportFolder,
                    exportTreeUri = st.settings.exportTreeUri,
                    exportTreeLabel = st.settings.exportTreeLabel,
                    videoQuality = st.settings.videoQuality,
                    videoFps = st.settings.videoFps,
                    onProgress = { p ->
                        _uiState.update { it.copy(exportProgress = p) }
                    }
                )
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        exportProgress = 1f,
                        lastExport = res,
                        pendingAutoShare = if (st.settings.autoShareAfterExport) res else null
                    )
                }
                showToast("MP4 已保存到 ${res.savedLocation}")
            } catch (e: Exception) {
                _uiState.update { it.copy(isExporting = false, exportProgress = 0f) }
                showToast("视频编码失败：${e.localizedMessage ?: "未知错误"}")
            }
        }
    }


    val currentVersionName: String
        get() = try {
            val app = getApplication<Application>()
            app.packageManager.getPackageInfo(app.packageName, 0).versionName ?: "2.4.0"
        } catch (_: Exception) {
            "2.4.0"
        }

    fun checkForUpdates() {
        if (_uiState.value.updateState is UpdateCheckState.Checking) return
        viewModelScope.launch {
            _uiState.update { it.copy(updateState = UpdateCheckState.Checking) }
            val result = GitHubUpdateChecker.checkLatestRelease(currentVersionName)
            _uiState.update { it.copy(updateState = result, showUpdateDialog = true) }
        }
    }

    fun dismissUpdateDialog() {
        _uiState.update { it.copy(showUpdateDialog = false) }
    }

    override fun onCleared() {
        stopPlayback()
        super.onCleared()
    }
}
