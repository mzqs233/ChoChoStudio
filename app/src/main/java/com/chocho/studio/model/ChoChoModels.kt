package com.chocho.studio.model

import androidx.compose.runtime.Immutable
import java.util.UUID

enum class BubbleCategory(val label: String) {
    ALL("全部"),
    LOW_POLY("低模"),
    THREE_D("3D"),
    LINE("线条"),
    SOLID("纯色"),
    DOTS("波点"),
    GRADIENT("渐变"),
    GLASS("玻璃"),
    CREATIVE("创意")
}

enum class BubbleShapeKind {
    RECT, SPEECH, SPEECH_3D, ELLIPSE, PILL, CLOUD, PIXEL, STICKER
}

@Immutable
data class TextBoxRatio(
    val cx: Float,
    val cy: Float,
    val w: Float,
    val h: Float
)

@Immutable
data class BubbleStyleDef(
    val id: String,
    val label: String,
    val category: BubbleCategory,
    val kind: BubbleShapeKind,
    val textBox: TextBoxRatio,
    val defaultColor: Int,
    val defaultTextColor: Int = 0xFF1F3D2E.toInt()
)

enum class BubbleFont(val id: String, val label: String) {
    HEI("hei", "黑体"),
    SONG("song", "宋体"),
    KAI("kai", "楷体"),
    YUAN("yuan", "圆体"),
    MONO("mono", "等宽"),
    SERIF_EN("en", "衬线")
}

enum class TextAlignMode(val label: String) {
    LEFT("左"),
    CENTER("中"),
    RIGHT("右")
}

enum class EntranceAnim(val label: String) {
    POP("弹入"),
    FLOAT("浮入"),
    JELLY("果冻"),
    SWING("摇摆"),
    NONE("无")
}

enum class CanvasAspect(val label: String, val width: Int, val height: Int) {
    SQUARE("1:1", 1080, 1080),
    PORTRAIT_4_5("4:5", 1080, 1350),
    STORY_9_16("9:16", 1080, 1920),
    LANDSCAPE_16_9("16:9", 1920, 1080)
}

enum class PhotoFilter(val label: String) {
    NONE("原图"),
    SOFT("柔光"),
    FRESH("清新"),
    FILM("胶片"),
    WARM("暖阳"),
    MONO("黑白")
}

enum class CanvasBackdropPreset(
    val id: String,
    val label: String,
    val colors: List<Int>
) {
    MINT_PORCELAIN("mint", "薄荷瓷白", listOf(0xFFF3FBF7.toInt(), 0xFFD9F3EA.toInt(), 0xFFE6F1FF.toInt())),
    AURORA_GLASS("aurora", "极光流璃", listOf(0xFFCCF5EC.toInt(), 0xFFBAE0FF.toInt(), 0xFFE5D4FF.toInt())),
    PEACH_SUNSET("peach", "蜜桃晚霞", listOf(0xFFFFEFE6.toInt(), 0xFFFFD4E1.toInt(), 0xFFFFE5B8.toInt())),
    SKY_CLOUD("sky", "晴空云端", listOf(0xFFE5F4FF.toInt(), 0xFFC4E4FF.toInt(), 0xFFF3F9FF.toInt())),
    LAVENDER_MIST("lavender", "香芋雾紫", listOf(0xFFF3ECFF.toInt(), 0xFFE2D4FF.toInt(), 0xFFFFE0F0.toInt())),
    MIDNIGHT_NEON("midnight", "午夜霓虹", listOf(0xFF121A2E.toInt(), 0xFF1F2A48.toInt(), 0xFF2D1E42.toInt()))
}

enum class StudioTheme(val label: String, val isDark: Boolean) {
    LIGHT_AURORA("流璃浅色", false),
    MIDNIGHT_GLASS("深空液态", true)
}

@Immutable
data class VoicePreset(
    val id: String,
    val label: String,
    val hz: Float,
    val rate: Float,
    val bright: Float,
    val echo: Boolean = false
)

@Immutable
data class SoundConfig(
    val enabled: Boolean = true,
    val presetId: String = "normal",
    val hz: Float = 470f,
    val rate: Float = 1.0f,
    val volume: Float = 0.85f,
    val bright: Float = 1.0f,
    val echo: Boolean = false
)

@Immutable
data class AnimConfig(
    val entrance: EntranceAnim = EntranceAnim.POP,
    val gapSec: Float = 0.16f,
    val tailSec: Float = 1.0f,
    val showCursor: Boolean = true,
    val bobEnabled: Boolean = true,
    val bobAmp: Float = 8f
)

@Immutable
data class BubbleItem(
    val id: String = "b_" + UUID.randomUUID().toString().take(8),
    val styleId: String = "gl1",
    val text: String = "你好呀～",
    val x: Float = 540f,
    val y: Float = 540f,
    val scale: Float = 1.15f,
    val rotation: Float = 0f,
    val flipX: Boolean = false,
    val font: BubbleFont = BubbleFont.YUAN,
    val fontSize: Float = 56f,
    val textColor: Int = 0xFF1F3D2E.toInt(),
    val strokeColor: Int = 0xFFFFFFFF.toInt(),
    val strokeWidth: Float = 0f,
    val lineHeight: Float = 1.30f,
    val align: TextAlignMode = TextAlignMode.CENTER,
    val bgColor: Int? = null,
    val opacity: Float = 1.0f,
    val splitSentences: Boolean = false,
    val splitComma: Boolean = false
)

@Immutable
data class PartTiming(
    val text: String,
    val start: Float,
    val textStart: Float,
    val end: Float,
    val charDur: Float
)

enum class DockTab(val label: String) {
    CANVAS("画布"),
    BUBBLE("气泡"),
    TEXT("文字"),
    SOUND("声音"),
    ANIM("动画"),
    SETTINGS("设置")
}

enum class AccentPalette(val id: String, val label: String, val lightPrimary: Long, val darkPrimary: Long) {
    SKY("sky", "晴空蓝", 0xFF0EA5E9, 0xFF38BDF8),
    MINT("mint", "薄荷翠", 0xFF10B981, 0xFF34D399),
    VIOLET("violet", "香芋紫", 0xFF8B5CF6, 0xFFA78BFA),
    SAKURA("sakura", "樱花粉", 0xFFEC4899, 0xFFF472B6),
    AMBER("amber", "琥珀橙", 0xFFF59E0B, 0xFFFBBF24),
    CORAL("coral", "珊瑚红", 0xFFF43F5E, 0xFFFB7185),
    CYAN("cyan", "极光青", 0xFF06B6D4, 0xFF22D3EE)
}

enum class VideoQuality(val id: String, val label: String, val maxDim: Int, val bitRate: Int) {
    HD_720("720p", "720P 轻量", 720, 3_000_000),
    FHD_1080("1080p", "1080P 高清", 1080, 5_500_000)
}

enum class GlassIntensity(val id: String, val label: String, val multiplier: Float) {
    SOFT("soft", "柔和", 0.72f),
    STANDARD("std", "标准", 1.0f),
    VIVID("vivid", "饱满", 1.32f)
}

enum class ExportRootDir(val id: String, val label: String, val dirName: String) {
    AUTO("auto", "自动分类（相册/视频/音乐）", "Auto"),
    PICTURES("pictures", "相册 (Pictures)", "Pictures"),
    DOWNLOADS("downloads", "下载 (Download)", "Download"),
    DOCUMENTS("documents", "文档 (Documents)", "Documents"),
    DCIM("dcim", "相机 (DCIM)", "DCIM"),
    MOVIES("movies", "视频 (Movies)", "Movies"),
    MUSIC("music", "音乐 (Music)", "Music")
}

@Immutable
data class AppSettings(
    val exportRootDir: ExportRootDir = ExportRootDir.AUTO,
    val exportFolder: String = "ChoChoStudio",
    val exportTreeUri: String? = null,
    val exportTreeLabel: String? = null,
    val accent: AccentPalette = AccentPalette.SKY,
    val autoDayNight: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val videoQuality: VideoQuality = VideoQuality.FHD_1080,
    val videoFps: Int = 30,
    val glassIntensity: GlassIntensity = GlassIntensity.STANDARD,
    val autoShareAfterExport: Boolean = false
)

object ChoChoCatalog {
    private val T_RECT = TextBoxRatio(0.50f, 0.50f, 0.70f, 0.48f)
    private val T_SPEECH = TextBoxRatio(0.50f, 0.44f, 0.70f, 0.44f)
    private val T_SPEECH3D = TextBoxRatio(0.52f, 0.42f, 0.58f, 0.42f)
    private val T_ELLIPSE = TextBoxRatio(0.50f, 0.50f, 0.58f, 0.44f)
    private val T_PILL = TextBoxRatio(0.50f, 0.50f, 0.68f, 0.34f)
    private val T_CLOUD = TextBoxRatio(0.50f, 0.46f, 0.62f, 0.40f)

    val BUBBLE_STYLES: List<BubbleStyleDef> = listOf(
        // 低模
        BubbleStyleDef("lp1", "切面椭圆", BubbleCategory.LOW_POLY, BubbleShapeKind.ELLIPSE, T_ELLIPSE, 0xFFDFF3E3.toInt()),
        BubbleStyleDef("lp2", "切面方块", BubbleCategory.LOW_POLY, BubbleShapeKind.RECT, T_RECT, 0xFFE6EFFF.toInt()),
        BubbleStyleDef("lp3", "切面多角", BubbleCategory.LOW_POLY, BubbleShapeKind.ELLIPSE, T_ELLIPSE, 0xFFFFF0D8.toInt()),
        // 3D
        BubbleStyleDef("td1", "立体圆球", BubbleCategory.THREE_D, BubbleShapeKind.ELLIPSE, T_ELLIPSE, 0xFFFFDADA.toInt()),
        BubbleStyleDef("td2", "立体方块", BubbleCategory.THREE_D, BubbleShapeKind.RECT, T_RECT, 0xFFDCEBFF.toInt()),
        BubbleStyleDef("td3", "立体胶囊", BubbleCategory.THREE_D, BubbleShapeKind.PILL, T_PILL, 0xFFFFF0C9.toInt()),
        BubbleStyleDef("td4", "立体带尾", BubbleCategory.THREE_D, BubbleShapeKind.SPEECH_3D, T_SPEECH3D, 0xFFF5F7FA.toInt()),
        // 线条
        BubbleStyleDef("ln1", "线框方", BubbleCategory.LINE, BubbleShapeKind.RECT, T_RECT, 0xFFFFFFFF.toInt()),
        BubbleStyleDef("ln2", "线框圆", BubbleCategory.LINE, BubbleShapeKind.ELLIPSE, T_ELLIPSE, 0xFFFFFFFF.toInt()),
        BubbleStyleDef("ln3", "线框带尾", BubbleCategory.LINE, BubbleShapeKind.SPEECH, T_SPEECH, 0xFFFFFFFF.toInt()),
        // 纯色
        BubbleStyleDef("so1", "纯色方", BubbleCategory.SOLID, BubbleShapeKind.RECT, T_RECT, 0xFFFFE9B0.toInt()),
        BubbleStyleDef("so2", "纯色圆", BubbleCategory.SOLID, BubbleShapeKind.ELLIPSE, T_ELLIPSE, 0xFFCFE9FF.toInt()),
        BubbleStyleDef("so3", "纯色带尾", BubbleCategory.SOLID, BubbleShapeKind.SPEECH, T_SPEECH, 0xFFFFD6D6.toInt()),
        // 波点
        BubbleStyleDef("dt1", "波点方", BubbleCategory.DOTS, BubbleShapeKind.RECT, T_RECT, 0xFFFFF6E0.toInt()),
        BubbleStyleDef("dt2", "波点圆", BubbleCategory.DOTS, BubbleShapeKind.ELLIPSE, T_ELLIPSE, 0xFFEAF6E6.toInt()),
        BubbleStyleDef("dt3", "波点带尾", BubbleCategory.DOTS, BubbleShapeKind.SPEECH, T_SPEECH, 0xFFFDECF4.toInt()),
        // 渐变
        BubbleStyleDef("gr1", "渐变方", BubbleCategory.GRADIENT, BubbleShapeKind.RECT, T_RECT, 0xFFFFE7C2.toInt()),
        BubbleStyleDef("gr2", "渐变圆", BubbleCategory.GRADIENT, BubbleShapeKind.ELLIPSE, T_ELLIPSE, 0xFFCDEFFF.toInt()),
        BubbleStyleDef("gr3", "渐变胶囊", BubbleCategory.GRADIENT, BubbleShapeKind.PILL, T_PILL, 0xFFE3F7D9.toInt()),
        // 玻璃
        BubbleStyleDef("gl1", "玻璃方", BubbleCategory.GLASS, BubbleShapeKind.RECT, T_RECT, 0xFF9ED8FF.toInt()),
        BubbleStyleDef("gl2", "玻璃圆", BubbleCategory.GLASS, BubbleShapeKind.ELLIPSE, T_ELLIPSE, 0xFFB9F0D6.toInt()),
        // 创意拓展
        BubbleStyleDef("cr1", "霓虹液态", BubbleCategory.CREATIVE, BubbleShapeKind.SPEECH, T_SPEECH, 0xFF7B61FF.toInt(), 0xFFFFFFFF.toInt()),
        BubbleStyleDef("cr2", "云朵思考", BubbleCategory.CREATIVE, BubbleShapeKind.CLOUD, T_CLOUD, 0xFFFFFFFF.toInt()),
        BubbleStyleDef("cr3", "像素复古", BubbleCategory.CREATIVE, BubbleShapeKind.PIXEL, T_RECT, 0xFFFFF5CC.toInt()),
        BubbleStyleDef("cr4", "手账贴纸", BubbleCategory.CREATIVE, BubbleShapeKind.STICKER, T_RECT, 0xFFFFE6EE.toInt())
    )

    val STYLE_MAP: Map<String, BubbleStyleDef> = BUBBLE_STYLES.associateBy { it.id }

    fun styleOf(id: String): BubbleStyleDef = STYLE_MAP[id] ?: BUBBLE_STYLES.first()

    val VOICE_PRESETS: List<VoicePreset> = listOf(
        VoicePreset("normal", "正常", 470f, 1.00f, 1.00f),
        VoicePreset("peppy", "活泼", 520f, 1.12f, 1.10f),
        VoicePreset("soft", "软萌", 492f, 0.92f, 0.90f),
        VoicePreset("lazy", "慵懒", 420f, 0.82f, 0.80f),
        VoicePreset("angry", "生气", 530f, 1.18f, 1.15f),
        VoicePreset("kitty", "萌宠", 585f, 1.22f, 1.20f),
        VoicePreset("robot", "回声", 440f, 0.96f, 1.05f, echo = true),
        VoicePreset("deep", "低沉", 330f, 0.86f, 0.78f)
    )

    val QUICK_BG_COLORS: List<Int> = listOf(
        0xFFFFFFFF.toInt(),
        0xFFFFE9B0.toInt(),
        0xFFFFD6E0.toInt(),
        0xFFCFE9FF.toInt(),
        0xFFD9F5E4.toInt(),
        0xFFE8DCFF.toInt(),
        0xFF23293A.toInt()
    )

    val QUICK_TEXT_COLORS: List<Int> = listOf(
        0xFF1F3D2E.toInt(),
        0xFF111827.toInt(),
        0xFFFFFFFF.toInt(),
        0xFFE11D48.toInt(),
        0xFF2563EB.toInt(),
        0xFF7C3AED.toInt(),
        0xFFD97706.toInt()
    )
}
