package com.chocho.studio.render

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.chocho.studio.audio.TimingEngine
import com.chocho.studio.model.AnimConfig
import com.chocho.studio.model.BubbleFont
import com.chocho.studio.model.BubbleItem
import com.chocho.studio.model.BubbleShapeKind
import com.chocho.studio.model.BubbleStyleDef
import com.chocho.studio.model.CanvasAspect
import com.chocho.studio.model.CanvasBackdropPreset
import com.chocho.studio.model.ChoChoCatalog
import com.chocho.studio.model.EntranceAnim
import com.chocho.studio.model.PhotoFilter
import com.chocho.studio.model.SoundConfig
import com.chocho.studio.model.TextAlignMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

object BubbleRenderer {
    const val BASE_W = 400f
    const val BASE_H = 300f

    private fun mixColor(baseColor: Int, targetColor: Int, ratio: Float): Int {
        val r = ratio.coerceIn(0f, 1f)
        val a = Color.alpha(baseColor)
        val red = (Color.red(baseColor) * (1f - r) + Color.red(targetColor) * r).roundToInt()
        val green = (Color.green(baseColor) * (1f - r) + Color.green(targetColor) * r).roundToInt()
        val blue = (Color.blue(baseColor) * (1f - r) + Color.blue(targetColor) * r).roundToInt()
        return Color.argb(a, red, green, blue)
    }

    private fun withAlpha(color: Int, alphaFrac: Float): Int {
        val a = (255 * alphaFrac.coerceIn(0f, 1f)).roundToInt()
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }

    private fun easeOutBack(k: Float): Float {
        val c1 = 1.70158f
        val c3 = c1 + 1f
        return 1f + c3 * (k - 1f).pow(3) + c1 * (k - 1f).pow(2)
    }

    private fun easeOutCubic(k: Float): Float = 1f - (1f - k).pow(3)

    private fun easeOutElastic(k: Float): Float {
        if (k <= 0f) return 0f
        if (k >= 1f) return 1f
        val c4 = (2.0 * PI / 3.0).toFloat()
        return (2.0.pow((-10f * k).toDouble()).toFloat() * sin((k * 10f - 0.75f) * c4)) + 1f
    }

    fun typefaceFor(font: BubbleFont): Typeface = when (font) {
        BubbleFont.HEI -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        BubbleFont.SONG -> Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        BubbleFont.KAI -> Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        BubbleFont.YUAN -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
        BubbleFont.MONO -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        BubbleFont.SERIF_EN -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }

    private fun photoColorFilter(filter: PhotoFilter): ColorMatrixColorFilter? {
        val m = ColorMatrix()
        when (filter) {
            PhotoFilter.NONE -> return null
            PhotoFilter.SOFT -> {
                m.set(floatArrayOf(
                    1.04f, 0f, 0f, 0f, 12f,
                    0f, 1.03f, 0f, 0f, 10f,
                    0f, 0f, 1.06f, 0f, 14f,
                    0f, 0f, 0f, 1f, 0f
                ))
            }
            PhotoFilter.FRESH -> {
                m.setSaturation(1.18f)
                val boost = ColorMatrix(floatArrayOf(
                    0.98f, 0f, 0f, 0f, 4f,
                    0f, 1.05f, 0f, 0f, 6f,
                    0f, 0f, 1.08f, 0f, 8f,
                    0f, 0f, 0f, 1f, 0f
                ))
                m.postConcat(boost)
            }
            PhotoFilter.FILM -> {
                m.setSaturation(0.85f)
                val film = ColorMatrix(floatArrayOf(
                    1.08f, 0.04f, 0f, 0f, 6f,
                    0f, 1.02f, 0.02f, 0f, 4f,
                    0f, 0.02f, 0.90f, 0f, 10f,
                    0f, 0f, 0f, 1f, 0f
                ))
                m.postConcat(film)
            }
            PhotoFilter.WARM -> {
                m.set(floatArrayOf(
                    1.12f, 0f, 0f, 0f, 10f,
                    0f, 1.03f, 0f, 0f, 4f,
                    0f, 0f, 0.88f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                ))
            }
            PhotoFilter.MONO -> {
                m.setSaturation(0f)
            }
        }
        return ColorMatrixColorFilter(m)
    }

    /**
     * Render complete scene (background/photo + animated bubbles) onto [canvas] with logical size [aspect].
     * Pass [timeSec] = null for static editing frame.
     */
    fun renderScene(
        canvas: Canvas,
        aspect: CanvasAspect,
        photo: Bitmap?,
        photoFilter: PhotoFilter,
        backdropPreset: CanvasBackdropPreset,
        bubbles: List<BubbleItem>,
        sound: SoundConfig,
        anim: AnimConfig,
        timeSec: Float? = null,
        selectedBubbleId: String? = null,
        showSnapX: Boolean = false,
        showSnapY: Boolean = false
    ) {
        val w = aspect.width.toFloat()
        val h = aspect.height.toFloat()

        // 1. Background or Photo
        if (photo != null && !photo.isRecycled) {
            drawCenterCropPhoto(canvas, photo, w, h, photoFilter)
        } else {
            drawStudioBackdrop(canvas, w, h, backdropPreset)
        }

        // 2. Snap guides when dragging in edit mode
        if (timeSec == null && (showSnapX || showSnapY)) {
            val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xAA38BDF8.toInt()
                strokeWidth = 3f
            }
            if (showSnapX) canvas.drawLine(w / 2f, 0f, w / 2f, h, guidePaint)
            if (showSnapY) canvas.drawLine(0f, h / 2f, w, h / 2f, guidePaint)
        }

        // 3. Draw Bubbles
        for (i in bubbles.indices) {
            val b = bubbles[i]
            val sched = TimingEngine.partSchedule(b, sound, anim)
            if (sched.isEmpty()) continue
            val bStart = TimingEngine.bubbleStart(bubbles, i, sound, anim)

            val activeIdx: Int
            val absStart: Float
            val absEnd: Float
            if (timeSec == null) {
                activeIdx = 0
                absStart = bStart + sched[0].start
                absEnd = Float.POSITIVE_INFINITY
            } else {
                var found = -1
                for (k in sched.indices) {
                    val a = bStart + sched[k].start
                    val z = bStart + sched[k].end
                    if (timeSec >= a && timeSec < z) {
                        found = k
                        break
                    }
                }
                if (found >= 0) {
                    activeIdx = found
                    absStart = bStart + sched[found].start
                    absEnd = bStart + sched[found].end
                } else if (i == bubbles.lastIndex && timeSec >= bStart + sched.last().end) {
                    activeIdx = sched.lastIndex
                    absStart = bStart + sched.last().start
                    absEnd = Float.POSITIVE_INFINITY
                } else {
                    continue
                }
            }

            val part = sched[activeIdx]
            val isLast = (i == bubbles.lastIndex && activeIdx == sched.lastIndex)
            var scaleMul = 1f
            var alpha = 1f
            var dy = 0f
            var rotExtra = 0f
            var shownChars = Int.MAX_VALUE

            if (timeSec != null) {
                val k = ((timeSec - absStart) / 0.42f).coerceIn(0f, 1f)
                when (anim.entrance) {
                    EntranceAnim.POP -> scaleMul = easeOutBack(k)
                    EntranceAnim.FLOAT -> dy = (1f - easeOutCubic(k)) * 76f
                    EntranceAnim.JELLY -> scaleMul = easeOutElastic(k)
                    EntranceAnim.SWING -> {
                        scaleMul = easeOutCubic(k)
                        rotExtra = sin(k * PI.toFloat() * 3f) * (1f - k) * 14f
                    }
                    EntranceAnim.NONE -> {}
                }
                alpha = (k * 2.4f).coerceIn(0f, 1f)
                if (!isLast && absEnd.isFinite()) {
                    alpha *= ((absEnd - timeSec) / 0.16f).coerceIn(0f, 1f)
                }
                val ts = bStart + part.textStart
                shownChars = if (timeSec < ts) 0 else max(0, floor((timeSec - ts) / part.charDur).toInt() + 1)
                if (anim.bobEnabled) {
                    dy += sin(timeSec * PI.toFloat() * 2f / TimingEngine.BOB_PERIOD + i * 0.8f) * anim.bobAmp
                }
            }

            drawSingleBubble(
                canvas = canvas,
                b = b,
                text = part.text,
                scaleMul = scaleMul,
                alpha = alpha * b.opacity,
                dy = dy,
                rotExtra = rotExtra,
                shownChars = shownChars,
                timeSec = timeSec,
                textStartSec = bStart + part.textStart,
                showCursor = anim.showCursor && timeSec != null
            )

            // Subtle selection halo in edit mode
            if (timeSec == null && b.id == selectedBubbleId) {
                drawSelectionFrame(canvas, b)
            }
        }
    }

    private fun drawCenterCropPhoto(
        canvas: Canvas,
        photo: Bitmap,
        w: Float,
        h: Float,
        filter: PhotoFilter
    ) {
        val scale = max(w / photo.width, h / photo.height)
        val dx = (w - photo.width * scale) / 2f
        val dy = (h - photo.height * scale) / 2f
        val matrix = Matrix().apply {
            postScale(scale, scale)
            postTranslate(dx, dy)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = photoColorFilter(filter)
        }
        canvas.drawBitmap(photo, matrix, paint)
    }

    private fun drawStudioBackdrop(
        canvas: Canvas,
        w: Float,
        h: Float,
        preset: CanvasBackdropPreset
    ) {
        val colors = preset.colors.toIntArray()
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w, h, colors, null, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // Soft glowing orbs for Liquid Glass depth
        val orb1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.22f, h * 0.24f, w * 0.45f,
                intArrayOf(withAlpha(Color.WHITE, 0.38f), Color.TRANSPARENT),
                null, Shader.TileMode.CLAMP
            )
        }
        val orb2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.80f, h * 0.78f, w * 0.48f,
                intArrayOf(withAlpha(colors.last(), 0.45f), Color.TRANSPARENT),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(w * 0.22f, h * 0.24f, w * 0.45f, orb1)
        canvas.drawCircle(w * 0.80f, h * 0.78f, w * 0.48f, orb2)
    }

    private fun drawSelectionFrame(canvas: Canvas, b: BubbleItem) {
        val bw = BASE_W * b.scale
        val bh = BASE_H * b.scale
        canvas.save()
        canvas.translate(b.x, b.y)
        canvas.rotate(b.rotation)
        val rect = RectF(-bw / 2f - 8f, -bh / 2f - 8f, bw / 2f + 8f, bh / 2f + 8f)
        val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = 0xCC0EA5E9.toInt()
            strokeWidth = 4f
            pathEffect = android.graphics.DashPathEffect(floatArrayOf(16f, 12f), 0f)
        }
        canvas.drawRoundRect(rect, 28f, 28f, halo)
        canvas.restore()
    }

    private fun drawSingleBubble(
        canvas: Canvas,
        b: BubbleItem,
        text: String,
        scaleMul: Float,
        alpha: Float,
        dy: Float,
        rotExtra: Float,
        shownChars: Int,
        timeSec: Float?,
        textStartSec: Float,
        showCursor: Boolean
    ) {
        if (alpha <= 0.01f || scaleMul <= 0.01f) return
        val style = ChoChoCatalog.styleOf(b.styleId)
        val bw = BASE_W * b.scale
        val bh = BASE_H * b.scale

        canvas.saveLayerAlpha(null, (alpha.coerceIn(0f, 1f) * 255).roundToInt())
        canvas.translate(b.x, b.y + dy)
        canvas.rotate(b.rotation + rotExtra)
        canvas.scale(scaleMul, scaleMul)

        // Draw bubble vector graphic (with optional horizontal flip)
        canvas.save()
        if (b.flipX) canvas.scale(-1f, 1f)
        canvas.translate(-bw / 2f, -bh / 2f)
        canvas.scale(bw / BASE_W, bh / BASE_H)
        drawBubbleShape(canvas, style, b.bgColor ?: style.defaultColor)
        canvas.restore()

        // Draw text inside bubble's safe text box
        val visibleText = if (shownChars < text.length) text.take(shownChars) else text
        val tb = style.textBox
        val tcx = (if (b.flipX) 1f - tb.cx else tb.cx) * bw - bw / 2f
        val tcy = tb.cy * bh - bh / 2f
        val boxW = tb.w * bw
        val boxH = tb.h * bh

        val showCaret = showCursor && timeSec != null &&
            shownChars < text.length &&
            timeSec >= textStartSec &&
            (((timeSec - textStartSec) * 2.8f).toInt() % 2 == 0)

        drawBubbleText(
            canvas = canvas,
            b = b,
            text = visibleText,
            cx = tcx,
            cy = tcy,
            boxW = boxW,
            boxH = boxH,
            showCaret = showCaret
        )

        canvas.restore()
    }

    /**
     * Draw any of the 25 vector bubble styles in 400x300 local coordinates.
     * Also used directly for palette thumbnail previews!
     */
    fun drawBubbleShape(canvas: Canvas, bubbleStyle: BubbleStyleDef, baseColor: Int) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }

        // Soft ambient drop shadow for depth
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = 0x180F172A
        }

        when {
            bubbleStyle.id.startsWith("lp") -> {
                val (rx, ry, n, jit, seed) = when (bubbleStyle.id) {
                    "lp1" -> Quintuple(152f, 114f, 9, 0.10f, 7)
                    "lp2" -> Quintuple(168f, 128f, 8, 0.075f, 23)
                    else -> Quintuple(158f, 118f, 7, 0.14f, 41)
                }
                val pts = jitterPoly(200f, 150f, rx, ry, n, jit, seed)
                drawFacetedPoly(canvas, pts, baseColor)
            }

            bubbleStyle.id == "td1" -> {
                val p = ellipsePath()
                canvas.save(); canvas.translate(0f, 8f); canvas.drawPath(p, shadowPaint); canvas.restore()
                fillPaint.shader = RadialGradient(
                    136f, 84f, 260f,
                    intArrayOf(Color.WHITE, baseColor, mixColor(baseColor, Color.BLACK, 0.22f)),
                    floatArrayOf(0f, 0.52f, 1f), Shader.TileMode.CLAMP
                )
                canvas.drawPath(p, fillPaint)
                canvas.save()
                canvas.rotate(-22f, 148f, 103f)
                fillPaint.shader = null
                fillPaint.color = withAlpha(Color.WHITE, 0.72f)
                canvas.drawOval(RectF(104f, 77f, 192f, 129f), fillPaint)
                canvas.restore()
            }

            bubbleStyle.id == "td2" -> {
                val p = rectPath()
                canvas.save(); canvas.translate(0f, 8f); canvas.drawPath(p, shadowPaint); canvas.restore()
                fillPaint.shader = RadialGradient(
                    136f, 84f, 270f,
                    intArrayOf(Color.WHITE, baseColor, mixColor(baseColor, Color.BLACK, 0.22f)),
                    floatArrayOf(0f, 0.52f, 1f), Shader.TileMode.CLAMP
                )
                canvas.drawPath(p, fillPaint)
                fillPaint.shader = null
                fillPaint.color = withAlpha(Color.WHITE, 0.55f)
                canvas.drawRoundRect(RectF(60f, 52f, 180f, 78f), 13f, 13f, fillPaint)
            }

            bubbleStyle.id == "td3" -> {
                val p = pillPath()
                canvas.save(); canvas.translate(0f, 8f); canvas.drawPath(p, shadowPaint); canvas.restore()
                fillPaint.shader = RadialGradient(
                    136f, 96f, 250f,
                    intArrayOf(Color.WHITE, baseColor, mixColor(baseColor, Color.BLACK, 0.22f)),
                    floatArrayOf(0f, 0.52f, 1f), Shader.TileMode.CLAMP
                )
                canvas.drawPath(p, fillPaint)
                fillPaint.shader = null
                fillPaint.color = withAlpha(Color.WHITE, 0.55f)
                canvas.drawRoundRect(RectF(66f, 92f, 186f, 114f), 11f, 11f, fillPaint)
            }

            bubbleStyle.id == "td4" -> {
                val p = speech3dPath()
                canvas.save(); canvas.translate(0f, 8f); canvas.drawPath(p, shadowPaint); canvas.restore()
                fillPaint.shader = RadialGradient(
                    188f, 106f, 235f,
                    intArrayOf(
                        mixColor(baseColor, Color.WHITE, 0.72f),
                        baseColor,
                        mixColor(baseColor, Color.BLACK, 0.10f),
                        mixColor(baseColor, Color.BLACK, 0.20f)
                    ),
                    floatArrayOf(0f, 0.52f, 0.78f, 1f), Shader.TileMode.CLAMP
                )
                canvas.drawPath(p, fillPaint)
                strokePaint.color = 0x558E96A4
                strokePaint.strokeWidth = 2.5f
                canvas.drawPath(p, strokePaint)
            }

            bubbleStyle.id.startsWith("ln") -> {
                val (body, tail) = bodyAndTail(bubbleStyle.kind)
                fillPaint.color = baseColor
                strokePaint.color = 0xFF22392C.toInt()
                strokePaint.strokeWidth = 5f
                tail?.let { canvas.drawPath(it, fillPaint); canvas.drawPath(it, strokePaint) }
                canvas.drawPath(body, fillPaint)
                canvas.drawPath(body, strokePaint)
                strokePaint.color = 0x2822392C
                strokePaint.strokeWidth = 2f
                canvas.save()
                canvas.translate(2f, 2f)
                canvas.scale(0.95f, 0.94f, 200f, 150f)
                canvas.drawPath(body, strokePaint)
                canvas.restore()
            }

            bubbleStyle.id.startsWith("so") -> {
                val (body, tail) = bodyAndTail(bubbleStyle.kind)
                canvas.save(); canvas.translate(0f, 6f)
                tail?.let { canvas.drawPath(it, shadowPaint) }
                canvas.drawPath(body, shadowPaint)
                canvas.restore()
                fillPaint.color = baseColor
                tail?.let { canvas.drawPath(it, fillPaint) }
                canvas.drawPath(body, fillPaint)
                strokePaint.color = 0x1A1F3D2E
                strokePaint.strokeWidth = 2f
                canvas.drawPath(body, strokePaint)
            }

            bubbleStyle.id.startsWith("dt") -> {
                val (body, tail) = bodyAndTail(bubbleStyle.kind)
                val dotColor = mixColor(baseColor, Color.BLACK, 0.20f)
                fillPaint.color = baseColor
                tail?.let { canvas.drawPath(it, fillPaint) }
                canvas.drawPath(body, fillPaint)
                val dp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = dotColor }
                val drawDots: (Path) -> Unit = { clipP ->
                    canvas.save()
                    canvas.clipPath(clipP)
                    var y = 6f
                    while (y < 300f) {
                        var x = 6f
                        while (x < 400f) {
                            canvas.drawCircle(x, y, 4.2f, dp)
                            canvas.drawCircle(x + 12f, y + 12f, 4.2f, dp)
                            x += 24f
                        }
                        y += 24f
                    }
                    canvas.restore()
                }
                tail?.let { drawDots(it) }
                drawDots(body)
            }

            bubbleStyle.id.startsWith("gr") -> {
                val (body, tail) = bodyAndTail(bubbleStyle.kind)
                val cStart = mixColor(baseColor, Color.WHITE, 0.35f)
                val cEnd = mixColor(baseColor, Color.BLACK, 0.14f)
                fillPaint.shader = LinearGradient(30f, 30f, 370f, 270f, cStart, cEnd, Shader.TileMode.CLAMP)
                canvas.save(); canvas.translate(0f, 6f); canvas.drawPath(body, shadowPaint); canvas.restore()
                tail?.let { canvas.drawPath(it, fillPaint) }
                canvas.drawPath(body, fillPaint)
            }

            bubbleStyle.id.startsWith("gl") -> {
                val (body, tail) = bodyAndTail(bubbleStyle.kind)
                // Frosted Liquid Glass bubble with specular sheen and crisp rim highlight
                fillPaint.color = withAlpha(Color.WHITE, 0.30f)
                tail?.let { canvas.drawPath(it, fillPaint) }
                canvas.drawPath(body, fillPaint)

                canvas.save()
                canvas.clipPath(body)
                canvas.rotate(-14f, 150f, 72f)
                fillPaint.color = withAlpha(Color.WHITE, 0.44f)
                canvas.drawOval(RectF(-60f, -48f, 360f, 192f), fillPaint)
                fillPaint.color = withAlpha(baseColor, 0.24f)
                canvas.drawOval(RectF(-60f, -48f, 360f, 192f), fillPaint)
                canvas.restore()

                strokePaint.shader = LinearGradient(
                    30f, 30f, 370f, 270f,
                    intArrayOf(withAlpha(Color.WHITE, 0.95f), withAlpha(baseColor, 0.55f), withAlpha(Color.WHITE, 0.85f)),
                    null, Shader.TileMode.CLAMP
                )
                strokePaint.strokeWidth = 3.5f
                canvas.drawPath(body, strokePaint)
            }

            bubbleStyle.id == "cr1" -> {
                // Neon Liquid Glass Speech Bubble
                val (body, tail) = bodyAndTail(BubbleShapeKind.SPEECH)
                fillPaint.shader = LinearGradient(
                    30f, 30f, 370f, 260f,
                    intArrayOf(withAlpha(baseColor, 0.78f), withAlpha(mixColor(baseColor, 0xFF00D4FF.toInt(), 0.45f), 0.68f)),
                    null, Shader.TileMode.CLAMP
                )
                tail?.let { canvas.drawPath(it, fillPaint) }
                canvas.drawPath(body, fillPaint)
                canvas.save()
                canvas.clipPath(body)
                fillPaint.shader = null
                fillPaint.color = withAlpha(Color.WHITE, 0.28f)
                canvas.drawOval(RectF(40f, 12f, 280f, 108f), fillPaint)
                canvas.restore()
                strokePaint.color = withAlpha(Color.WHITE, 0.90f)
                strokePaint.strokeWidth = 3.5f
                canvas.drawPath(body, strokePaint)
            }

            bubbleStyle.id == "cr2" -> {
                // Thought Cloud
                val p = cloudPath()
                canvas.save(); canvas.translate(0f, 8f); canvas.drawPath(p, shadowPaint); canvas.restore()
                fillPaint.color = baseColor
                canvas.drawPath(p, fillPaint)
                strokePaint.color = 0xFF334155.toInt()
                strokePaint.strokeWidth = 4f
                canvas.drawPath(p, strokePaint)
                // Thought dots
                canvas.drawCircle(116f, 252f, 14f, fillPaint)
                canvas.drawCircle(116f, 252f, 14f, strokePaint)
                canvas.drawCircle(86f, 278f, 9f, fillPaint)
                canvas.drawCircle(86f, 278f, 9f, strokePaint)
            }

            bubbleStyle.id == "cr3" -> {
                // Retro Pixel Speech Box
                val p = pixelPath()
                val offsetShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1E293B.toInt() }
                canvas.save(); canvas.translate(10f, 10f); canvas.drawPath(p, offsetShadow); canvas.restore()
                fillPaint.color = baseColor
                canvas.drawPath(p, fillPaint)
                strokePaint.color = 0xFF1E293B.toInt()
                strokePaint.strokeWidth = 6f
                canvas.drawPath(p, strokePaint)
            }

            else -> {
                // Scrapbook Sticker with Washi Tape
                val p = rectPath()
                canvas.save(); canvas.translate(0f, 8f); canvas.drawPath(p, shadowPaint); canvas.restore()
                fillPaint.color = Color.WHITE
                canvas.drawRoundRect(RectF(20f, 20f, 380f, 280f), 62f, 62f, fillPaint)
                fillPaint.color = baseColor
                canvas.drawPath(p, fillPaint)
                // Top washi tape strip
                canvas.save()
                canvas.rotate(-5f, 200f, 32f)
                fillPaint.color = withAlpha(mixColor(baseColor, 0xFF6366F1.toInt(), 0.4f), 0.72f)
                canvas.drawRoundRect(RectF(140f, 12f, 260f, 44f), 6f, 6f, fillPaint)
                canvas.restore()
            }
        }
    }

    private fun rectPath(): Path = Path().apply {
        addRoundRect(RectF(30f, 30f, 370f, 270f), 56f, 56f, Path.Direction.CW)
    }

    private fun ellipsePath(): Path = Path().apply {
        addOval(RectF(50f, 38f, 350f, 262f), Path.Direction.CW)
    }

    private fun pillPath(): Path = Path().apply {
        addRoundRect(RectF(30f, 74f, 370f, 226f), 76f, 76f, Path.Direction.CW)
    }

    private fun speechTailPath(): Path = Path().apply {
        moveTo(92f, 214f)
        lineTo(66f, 292f)
        lineTo(172f, 232f)
        close()
    }

    private fun speech3dPath(): Path = Path().apply {
        moveTo(208f, 22f)
        cubicTo(296f, 22f, 358f, 68f, 358f, 126f)
        cubicTo(358f, 184f, 296f, 230f, 208f, 230f)
        cubicTo(192f, 230f, 178f, 229f, 164f, 226f)
        cubicTo(142f, 254f, 108f, 271f, 70f, 274f)
        cubicTo(92f, 256f, 106f, 232f, 102f, 206f)
        cubicTo(74f, 186f, 58f, 158f, 58f, 126f)
        cubicTo(58f, 68f, 120f, 22f, 208f, 22f)
        close()
    }

    private fun cloudPath(): Path = Path().apply {
        addOval(RectF(56f, 78f, 174f, 196f), Path.Direction.CW)
        addOval(RectF(110f, 34f, 256f, 168f), Path.Direction.CW)
        addOval(RectF(214f, 54f, 342f, 186f), Path.Direction.CW)
        addOval(RectF(126f, 110f, 294f, 228f), Path.Direction.CW)
        addOval(RectF(72f, 120f, 196f, 222f), Path.Direction.CW)
    }

    private fun pixelPath(): Path = Path().apply {
        moveTo(48f, 36f)
        lineTo(352f, 36f)
        lineTo(352f, 52f)
        lineTo(368f, 52f)
        lineTo(368f, 228f)
        lineTo(352f, 228f)
        lineTo(352f, 244f)
        lineTo(146f, 244f)
        lineTo(96f, 282f)
        lineTo(106f, 244f)
        lineTo(48f, 244f)
        lineTo(48f, 228f)
        lineTo(32f, 228f)
        lineTo(32f, 52f)
        lineTo(48f, 52f)
        close()
    }

    private fun bodyAndTail(kind: BubbleShapeKind): Pair<Path, Path?> = when (kind) {
        BubbleShapeKind.SPEECH -> Path().apply {
            addRoundRect(RectF(30f, 30f, 370f, 230f), 54f, 54f, Path.Direction.CW)
        } to speechTailPath()
        BubbleShapeKind.ELLIPSE -> ellipsePath() to null
        BubbleShapeKind.PILL -> pillPath() to null
        else -> rectPath() to null
    }

    private fun jitterPoly(cx: Float, cy: Float, rx: Float, ry: Float, n: Int, jit: Float, seedIn: Int): List<Pair<Float, Float>> {
        var s = seedIn
        fun rnd(): Float {
            s = (s * 9301 + 49297) % 233280
            return s.toFloat() / 233280f
        }
        return List(n) { i ->
            val a = -PI / 2.0 + i.toDouble() / n * PI * 2.0
            val k = 1f + (rnd() * 2f - 1f) * jit
            (cx + cos(a).toFloat() * rx * k) to (cy + sin(a).toFloat() * ry * k)
        }
    }

    private fun drawFacetedPoly(canvas: Canvas, pts: List<Pair<Float, Float>>, baseColor: Int) {
        val cx = pts.map { it.first }.average().toFloat()
        val cy = pts.map { it.second }.average().toFloat()
        val poly = Path().apply {
            moveTo(pts[0].first, pts[0].second)
            for (i in 1 until pts.size) lineTo(pts[i].first, pts[i].second)
            close()
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = baseColor }
        canvas.drawPath(poly, fill)
        for (i in pts.indices) {
            val p = pts[i]
            val q = pts[(i + 1) % pts.size]
            val tri = Path().apply {
                moveTo(cx, cy); lineTo(p.first, p.second); lineTo(q.first, q.second); close()
            }
            val light = i % 2 == 0
            fill.color = if (light) withAlpha(Color.WHITE, 0.18f) else withAlpha(0xFF0D2A1E.toInt(), 0.08f)
            canvas.drawPath(tri, fill)
        }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = 0x381F3D2E
            strokeWidth = 2.5f
        }
        canvas.drawPath(poly, stroke)
    }

    private fun drawBubbleText(
        canvas: Canvas,
        b: BubbleItem,
        text: String,
        cx: Float,
        cy: Float,
        boxW: Float,
        boxH: Float,
        showCaret: Boolean
    ) {
        if (text.isEmpty() && !showCaret) return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = typefaceFor(b.font)
            color = b.textColor
            textAlign = when (b.align) {
                TextAlignMode.LEFT -> Paint.Align.LEFT
                TextAlignMode.CENTER -> Paint.Align.CENTER
                TextAlignMode.RIGHT -> Paint.Align.RIGHT
            }
        }

        // Auto-fit font size inside boxW x boxH
        var sz = b.fontSize.coerceIn(16f, 160f)
        var lines: List<String> = emptyList()
        while (sz >= 14f) {
            paint.textSize = sz
            lines = wrapText(paint, text, boxW)
            val totalH = lines.size * sz * b.lineHeight
            if (totalH <= boxH || sz <= 16f) break
            sz -= 2f
        }

        val lineH = sz * b.lineHeight
        val totalH = lines.size * lineH
        val fm = paint.fontMetrics
        val baselineOffset = -(fm.ascent + fm.descent) / 2f
        val startY = cy - totalH / 2f + lineH / 2f + baselineOffset

        val drawX = when (b.align) {
            TextAlignMode.LEFT -> cx - boxW / 2f
            TextAlignMode.CENTER -> cx
            TextAlignMode.RIGHT -> cx + boxW / 2f
        }

        val strokePaint = if (b.strokeWidth > 0.5f) {
            Paint(paint).apply {
                style = Paint.Style.STROKE
                color = b.strokeColor
                strokeWidth = b.strokeWidth * 2f
                strokeJoin = Paint.Join.ROUND
            }
        } else null

        lines.forEachIndexed { idx, line ->
            val y = startY + idx * lineH
            val displayLine = if (showCaret && idx == lines.lastIndex) "$line|" else line
            strokePaint?.let { canvas.drawText(displayLine, drawX, y, it) }
            canvas.drawText(displayLine, drawX, y, paint)
        }
    }

    private fun wrapText(paint: Paint, text: String, maxW: Float): List<String> {
        if (text.isEmpty()) return listOf("")
        val out = mutableListOf<String>()
        for (para in text.split('\n')) {
            if (para.isEmpty()) {
                out.add("")
                continue
            }
            var cur = StringBuilder()
            for (ch in para) {
                val candidate = cur.toString() + ch
                if (paint.measureText(candidate) > maxW && cur.isNotEmpty()) {
                    out.add(cur.toString())
                    cur = StringBuilder().append(ch)
                } else {
                    cur.append(ch)
                }
            }
            if (cur.isNotEmpty()) out.add(cur.toString())
        }
        return if (out.isEmpty()) listOf("") else out
    }

    private data class Quintuple<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
}
