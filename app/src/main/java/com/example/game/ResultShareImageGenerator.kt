package com.example.game

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class ShareImageFormat(val widthPx: Int, val heightPx: Int) {
    STORY_9_16(1080, 1920),
    SQUARE_1_1(1080, 1080)
}

private data class GradeCardPalette(
    val bgColors: IntArray,
    val accentColor: Int,
    val secondaryAccent: Int,
    val medalColor: Int,
    val stars: Int,
    val rankTitle: String,
    val reactionHeadline: String,
    val reactionSubtitle: String,
    val celebrationIntensity: Float,
    val showBunting: Boolean
)

object ResultShareImageGenerator {

    val GRADE_STICKER_URLS: Map<GradeLetter, String> = mapOf(
        GradeLetter.S to "https://individual-copper-f5spzy7d.edgeone.dev/",
        GradeLetter.A to "https://alternative-peach-eekcbtbn.edgeone.dev/",
        GradeLetter.B to "https://favourite-turquoise-apymvi9b.edgeone.dev/",
        GradeLetter.C to "https://bewildered-aqua-hxvkqone.edgeone.dev/",
        GradeLetter.D to "https://fascinating-chocolate-kz2xotnw.edgeone.dev/",
        GradeLetter.F to "https://stiff-blush-vc6ayeav.edgeone.dev/"
    )

    @DrawableRes
    fun stickerDrawableFor(grade: GradeLetter): Int = when (grade) {
        GradeLetter.S -> R.drawable.sticker_grade_s
        GradeLetter.A -> R.drawable.sticker_grade_a
        GradeLetter.B -> R.drawable.sticker_grade_b
        GradeLetter.C -> R.drawable.sticker_grade_c
        GradeLetter.D -> R.drawable.sticker_grade_d
        GradeLetter.F -> R.drawable.sticker_grade_f
    }

    fun renderBitmap(
        context: Context,
        result: GameResult,
        language: AppLanguage,
        strings: UiStrings,
        format: ShareImageFormat
    ): Bitmap {
        val w = format.widthPx
        val h = format.heightPx
        val isStory = format == ShareImageFormat.STORY_9_16
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val baseFont = ResourcesCompat.getFont(context, R.font.fredoka) ?: Typeface.SANS_SERIF
        val boldFont = Typeface.create(baseFont, Typeface.BOLD)
        val palette = paletteFor(result)
        val rng = Random(result.grade.ordinal * 997 + result.wpm * 31 + result.letters * 7 + 42)

        // 1. Rich multi-stop backdrop gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                w.toFloat() * 0.78f,
                h.toFloat(),
                palette.bgColors,
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // 2. Soft ambient radial glows + bokeh circles
        drawBackdropGlows(canvas, w.toFloat(), h.toFloat(), palette, isStory)

        // 3. Sunburst rays centered behind the grade medal
        val medalCenterX = if (isStory) w / 2f else 284f
        val medalCenterY = if (isStory) 466f else 296f
        val sunburstRadius = if (isStory) 620f else 420f
        drawSunburstRays(canvas, medalCenterX, medalCenterY, sunburstRadius, palette)

        // 4. Deterministic confetti, streamers & sparkles (keeps card area clear)
        val safeCardZone = if (isStory) {
            RectF(72f, 840f, w - 72f, 1240f)
        } else {
            RectF(68f, 422f, w - 68f, 672f)
        }
        val safeStickerZone = if (isStory) {
            RectF(80f, 1365f, w - 80f, 1742f)
        } else {
            RectF(72f, 700f, w - 72f, 964f)
        }
        drawCelebrationConfetti(
            canvas = canvas,
            w = w.toFloat(),
            h = h.toFloat(),
            palette = palette,
            grade = result.grade,
            rng = rng,
            avoidZones = listOf(safeCardZone, safeStickerZone)
        )

        // 5. Festive top corner bunting pennants for celebratory grades
        val frameInset = if (isStory) 32f else 30f
        val frameRadius = if (isStory) 56f else 48f
        if (palette.showBunting) {
            val buntingColors = intArrayOf(
                Color.parseColor("#FFD600"),
                Color.parseColor("#FF5252"),
                Color.parseColor("#40C4FF"),
                Color.parseColor("#69F0AE"),
                Color.parseColor("#FF80AB")
            )
            val spanX = if (isStory) 320f else 240f
            val dropY = if (isStory) 108f else 84f
            drawBuntingGarland(
                canvas = canvas,
                startX = frameInset + 14f,
                startY = frameInset + dropY,
                endX = frameInset + spanX,
                endY = frameInset + 10f,
                sag = if (isStory) 34f else 24f,
                flagCount = 6,
                colors = buntingColors
            )
            drawBuntingGarland(
                canvas = canvas,
                startX = w - frameInset - spanX,
                startY = frameInset + 10f,
                endX = w - frameInset - 14f,
                endY = frameInset + dropY,
                sag = if (isStory) 34f else 24f,
                flagCount = 6,
                colors = buntingColors
            )
        }

        // 6. Double-layered decorative frame + corner sparkles
        drawDecorativeFrame(canvas, w.toFloat(), h.toFloat(), frameInset, frameRadius, palette.accentColor)

        // 7. Header, Hero, Stats Card, Highlight Strip, Bottom Sticker Showcase & Footer
        if (isStory) {
            drawStoryLayout(context, canvas, w.toFloat(), h.toFloat(), result, language, strings, palette, baseFont, boldFont)
        } else {
            drawSquareLayout(context, canvas, w.toFloat(), h.toFloat(), result, language, strings, palette, baseFont, boldFont)
        }

        return bitmap
    }

    private fun drawStoryLayout(
        context: Context,
        canvas: Canvas,
        w: Float,
        h: Float,
        result: GameResult,
        language: AppLanguage,
        strings: UiStrings,
        palette: GradeCardPalette,
        baseFont: Typeface,
        boldFont: Typeface
    ) {
        val centerX = w / 2f

        // Keyboard emblem + App Title
        drawKeyboardIcon(canvas, centerX - 39f, 102f, 78f)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldFont
            textSize = 68f
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.04f
            setShadowLayer(14f, 0f, 6f, Color.argb(125, 0, 0, 0))
        }
        canvas.drawText(strings.title, centerX, 246f, titlePaint)

        // Mode · Language · Date pill
        val modeLabel = modeLabelFor(result, strings)
        val dateStamp = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())
        val pillText = "$modeLabel  •  ${language.flag} ${language.displayName}  •  $dateStamp"
        drawGlassPill(canvas, centerX, 276f, 54f, w - 120f, pillText, boldFont, 27f)

        // Grade Medal + 5-Star Rating Row
        drawGradeMedal(canvas, centerX, 466f, 114f, result.grade, palette, boldFont)
        drawFiveStarsRow(canvas, centerX, 612f, palette.stars, starRadius = 19f, gap = 14f)

        // NEW BEST ribbon or Rank Pill
        val rankText = if (result.isNewBest) "★  ${strings.newBest}  ★" else palette.rankTitle
        drawRankBanner(
            canvas = canvas,
            centerX = centerX,
            top = 648f,
            height = 54f,
            text = rankText,
            isNewBest = result.isNewBest,
            accentColor = palette.accentColor,
            boldFont = boldFont,
            textSize = 30f
        )

        // Hero WPM readout flanked by celebratory accent dashes & stars
        val wpmText = "${result.wpm} ${strings.wpmPrefix}"
        val wpmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldFont
            textSize = 104f
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            setShadowLayer(12f, 0f, 5f, Color.argb(110, 0, 0, 0))
        }
        fitTextSize(wpmPaint, wpmText, w - 220f, 64f)
        canvas.drawText(wpmText, centerX, 808f, wpmPaint)
        val halfWpm = wpmPaint.measureText(wpmText) / 2f
        val flourishY = 772f
        val flourishPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(170, 255, 255, 255)
            strokeWidth = 5f
            strokeCap = Paint.Cap.ROUND
        }
        if (centerX - halfWpm > 125f) {
            canvas.drawLine(centerX - halfWpm - 62f, flourishY, centerX - halfWpm - 26f, flourishY, flourishPaint)
            drawFourPointStar(canvas, centerX - halfWpm - 84f, flourishY, 13f, palette.accentColor)
            canvas.drawLine(centerX + halfWpm + 26f, flourishY, centerX + halfWpm + 62f, flourishY, flourishPaint)
            drawFourPointStar(canvas, centerX + halfWpm + 84f, flourishY, 13f, palette.accentColor)
        }

        // Crisp White Stats Card (4 Metrics + Labeled Accuracy Bar)
        drawStatsCard(
            canvas = canvas,
            rect = RectF(72f, 844f, w - 72f, 1234f),
            result = result,
            strings = strings,
            baseFont = baseFont,
            boldFont = boldFont,
            isCompact = false
        )

        // Highlight strip below stats card
        val highlightText = when {
            result.isDailyChallenge && result.dailyStreakPoints > 0 ->
                "★  +${result.dailyStreakPoints} ${strings.ptsUnit}  •  ${result.dailyStreakTriggers}× STREAK BONUS"
            result.isNewBest ->
                "★  NEW PERSONAL RECORD  •  ${result.accuracy}% ${strings.accuracyLabel.uppercase(Locale.getDefault())}"
            else ->
                "${result.grade.name}-RANK RUN  •  ${result.letters} ${strings.lettersUnit.uppercase(Locale.getDefault())} TYPED"
        }
        drawHighlightStrip(
            canvas = canvas,
            centerX = centerX,
            top = 1262f,
            height = 56f,
            maxWidth = w - 144f,
            text = highlightText,
            accentColor = palette.accentColor,
            boldFont = boldFont,
            textSize = 26f
        )

        // Bottom Grade Cartoon Sticker Showcase + Reaction Speech Bubble
        drawStickerShowcase(
            context = context,
            canvas = canvas,
            stageRect = RectF(72f, 1358f, w - 72f, 1748f),
            result = result,
            strings = strings,
            palette = palette,
            baseFont = baseFont,
            boldFont = boldFont,
            isCompact = false
        )

        // Footer Callout
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldFont
            textSize = 30f
            color = Color.argb(235, 255, 255, 255)
            textAlign = Paint.Align.CENTER
            setShadowLayer(6f, 0f, 2f, Color.argb(90, 0, 0, 0))
        }
        fitTextSize(footerPaint, strings.shareCardTagline, w - 130f, 20f)
        canvas.drawText(strings.shareCardTagline, centerX, h - 102f, footerPaint)

        val subFooterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = baseFont
            textSize = 20f
            color = Color.argb(175, 255, 255, 255)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        canvas.drawText("OFFICIAL SCORE CARD  •  #FASTTYPER", centerX, h - 62f, subFooterPaint)
    }

    private fun drawSquareLayout(
        context: Context,
        canvas: Canvas,
        w: Float,
        h: Float,
        result: GameResult,
        language: AppLanguage,
        strings: UiStrings,
        palette: GradeCardPalette,
        baseFont: Typeface,
        boldFont: Typeface
    ) {
        val centerX = w / 2f

        // Inline keyboard emblem + App Title
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldFont
            textSize = 50f
            color = Color.WHITE
            textAlign = Paint.Align.LEFT
            letterSpacing = 0.04f
            setShadowLayer(10f, 0f, 4f, Color.argb(115, 0, 0, 0))
        }
        val kbSize = 58f
        val gap = 16f
        val titleW = titlePaint.measureText(strings.title)
        val totalHeaderW = kbSize + gap + titleW
        val headerStartX = centerX - totalHeaderW / 2f
        drawKeyboardIcon(canvas, headerStartX, 70f, kbSize)
        canvas.drawText(
            strings.title,
            headerStartX + kbSize + gap,
            99f - (titlePaint.descent() + titlePaint.ascent()) / 2f,
            titlePaint
        )

        // Mode · Language · Date pill
        val modeLabel = modeLabelFor(result, strings)
        val dateStamp = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())
        val pillText = "$modeLabel  •  ${language.flag} ${language.displayName}  •  $dateStamp"
        drawGlassPill(canvas, centerX, 144f, 44f, w - 120f, pillText, boldFont, 22f)

        // Side-by-side Hero: Medal + Stars (left), Rank + WPM + summary (right)
        val medalCenterX = 284f
        val medalCenterY = 296f
        drawGradeMedal(canvas, medalCenterX, medalCenterY, 80f, result.grade, palette, boldFont)
        drawFiveStarsRow(canvas, medalCenterX, 398f, palette.stars, starRadius = 12f, gap = 8f)

        val rightCenterX = 684f
        val rankText = if (result.isNewBest) "★ ${strings.newBest} ★" else palette.rankTitle
        drawRankBanner(
            canvas = canvas,
            centerX = rightCenterX,
            top = 222f,
            height = 44f,
            text = rankText,
            isNewBest = result.isNewBest,
            accentColor = palette.accentColor,
            boldFont = boldFont,
            textSize = 23f
        )

        val wpmText = "${result.wpm} ${strings.wpmPrefix}"
        val wpmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldFont
            textSize = 78f
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            setShadowLayer(10f, 0f, 4f, Color.argb(100, 0, 0, 0))
        }
        fitTextSize(wpmPaint, wpmText, 540f, 48f)
        canvas.drawText(wpmText, rightCenterX, 344f, wpmPaint)

        val heroSubText = if (result.isDailyChallenge && result.dailyStreakPoints > 0) {
            "★ +${result.dailyStreakPoints} ${strings.ptsUnit}  •  ${result.dailyStreakTriggers}× Streak"
        } else {
            "${result.letters} ${strings.lettersUnit}  •  ${result.accuracy}% ${strings.accuracyLabel}"
        }
        val heroSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = baseFont
            textSize = 24f
            color = Color.argb(230, 255, 255, 255)
            textAlign = Paint.Align.CENTER
        }
        fitTextSize(heroSubPaint, heroSubText, 540f, 18f)
        canvas.drawText(heroSubText, rightCenterX, 386f, heroSubPaint)

        // Crisp White Stats Card
        drawStatsCard(
            canvas = canvas,
            rect = RectF(68f, 426f, w - 68f, 670f),
            result = result,
            strings = strings,
            baseFont = baseFont,
            boldFont = boldFont,
            isCompact = true
        )

        // Bottom Grade Cartoon Sticker Showcase
        drawStickerShowcase(
            context = context,
            canvas = canvas,
            stageRect = RectF(68f, 698f, w - 68f, 966f),
            result = result,
            strings = strings,
            palette = palette,
            baseFont = baseFont,
            boldFont = boldFont,
            isCompact = true
        )

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldFont
            textSize = 22f
            color = Color.argb(225, 255, 255, 255)
            textAlign = Paint.Align.CENTER
        }
        fitTextSize(footerPaint, strings.shareCardTagline, w - 120f, 16f)
        canvas.drawText(strings.shareCardTagline, centerX, h - 56f, footerPaint)
    }

    private fun drawBackdropGlows(
        canvas: Canvas,
        w: Float,
        h: Float,
        palette: GradeCardPalette,
        isStory: Boolean
    ) {
        val accentR = Color.red(palette.accentColor)
        val accentG = Color.green(palette.accentColor)
        val accentB = Color.blue(palette.accentColor)

        val topGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.5f,
                if (isStory) h * 0.24f else h * 0.28f,
                w * 0.58f,
                intArrayOf(Color.argb(78, accentR, accentG, accentB), Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, topGlow)

        val bottomGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.30f,
                if (isStory) h * 0.81f else h * 0.77f,
                w * 0.48f,
                intArrayOf(Color.argb(85, accentR, accentG, accentB), Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, bottomGlow)

        val bokeh = Paint(Paint.ANTI_ALIAS_FLAG)
        bokeh.color = Color.argb(22, 255, 255, 255)
        canvas.drawCircle(w * 0.10f, h * 0.18f, w * 0.22f, bokeh)
        canvas.drawCircle(w * 0.90f, h * 0.20f, w * 0.16f, bokeh)
        canvas.drawCircle(w * 0.88f, h * 0.84f, w * 0.26f, bokeh)
        canvas.drawCircle(w * 0.14f, h * 0.68f, w * 0.13f, bokeh)
    }

    private fun drawSunburstRays(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        palette: GradeCardPalette
    ) {
        val alpha = (24f * palette.celebrationIntensity).toInt().coerceIn(8, 28)
        val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx,
                cy,
                radius,
                intArrayOf(Color.argb(alpha + 14, 255, 255, 255), Color.TRANSPARENT),
                floatArrayOf(0.18f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        val rayCount = 16
        val stepDeg = 360f / rayCount
        val wedgeHalfDeg = stepDeg * 0.26f
        val oval = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
        for (i in 0 until rayCount) {
            val startAngle = i * stepDeg - wedgeHalfDeg
            canvas.drawArc(oval, startAngle, wedgeHalfDeg * 2f, true, rayPaint)
        }
    }

    private fun drawCelebrationConfetti(
        canvas: Canvas,
        w: Float,
        h: Float,
        palette: GradeCardPalette,
        grade: GradeLetter,
        rng: Random,
        avoidZones: List<RectF>
    ) {
        val confettiColors = when (grade) {
            GradeLetter.S, GradeLetter.A, GradeLetter.B -> intArrayOf(
                Color.parseColor("#FFD600"),
                Color.parseColor("#FF5252"),
                Color.parseColor("#40C4FF"),
                Color.parseColor("#69F0AE"),
                Color.parseColor("#FF80AB"),
                Color.WHITE
            )
            GradeLetter.C -> intArrayOf(
                Color.parseColor("#FFCA28"),
                Color.parseColor("#40C4FF"),
                Color.parseColor("#B388FF"),
                Color.WHITE
            )
            GradeLetter.D -> intArrayOf(
                Color.parseColor("#FFAB40"),
                Color.parseColor("#FF8A65"),
                Color.WHITE
            )
            GradeLetter.F -> intArrayOf(
                Color.parseColor("#FF8A80"),
                Color.parseColor("#F8BBD0"),
                Color.parseColor("#E1BEE7"),
                Color.WHITE
            )
        }

        val count = when (grade) {
            GradeLetter.S -> 74
            GradeLetter.A -> 60
            GradeLetter.B -> 48
            GradeLetter.C -> 36
            GradeLetter.D -> 26
            GradeLetter.F -> 24
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        repeat(count) {
            val x = rng.nextFloat() * (w - 110f) + 55f
            val y = rng.nextFloat() * (h - 140f) + 70f
            if (avoidZones.any { it.contains(x, y) }) return@repeat

            val color = confettiColors[rng.nextInt(confettiColors.size)]
            val alpha = rng.nextInt(135, 230)
            paint.color = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
            val shapeType = rng.nextInt(4)
            canvas.save()
            canvas.translate(x, y)
            canvas.rotate(rng.nextFloat() * 360f)
            when (shapeType) {
                0 -> {
                    // Confetti ribbon rectangle
                    val rw = rng.nextFloat() * 18f + 12f
                    val rh = rng.nextFloat() * 7f + 5f
                    paint.style = Paint.Style.FILL
                    canvas.drawRoundRect(RectF(-rw / 2f, -rh / 2f, rw / 2f, rh / 2f), 3f, 3f, paint)
                }
                1 -> {
                    // Circle dot
                    val r = rng.nextFloat() * 6f + 3.5f
                    paint.style = Paint.Style.FILL
                    canvas.drawCircle(0f, 0f, r, paint)
                }
                2 -> {
                    // Diamond
                    val s = rng.nextFloat() * 9f + 6f
                    val path = Path().apply {
                        moveTo(0f, -s)
                        lineTo(s * 0.65f, 0f)
                        lineTo(0f, s)
                        lineTo(-s * 0.65f, 0f)
                        close()
                    }
                    paint.style = Paint.Style.FILL
                    canvas.drawPath(path, paint)
                }
                else -> {
                    // 4-point sparkle
                    val s = rng.nextFloat() * 11f + 7f
                    drawFourPointStar(canvas, 0f, 0f, s, Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color)))
                }
            }
            canvas.restore()
        }

        // Extra crisp 4-point sparkles in prime celebratory spots
        if (palette.celebrationIntensity >= 0.45f) {
            drawFourPointStar(canvas, w * 0.14f, h * 0.25f, 18f, Color.WHITE)
            drawFourPointStar(canvas, w * 0.86f, h * 0.28f, 20f, palette.accentColor)
            drawFourPointStar(canvas, w * 0.17f, h * 0.40f, 14f, palette.accentColor)
            drawFourPointStar(canvas, w * 0.84f, h * 0.41f, 15f, Color.WHITE)
        }
    }

    private fun drawBuntingGarland(
        canvas: Canvas,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        sag: Float,
        flagCount: Int,
        colors: IntArray
    ) {
        val ctrlX = (startX + endX) / 2f
        val ctrlY = (startY + endY) / 2f + sag
        val stringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
            color = Color.argb(180, 255, 255, 255)
        }
        val stringPath = Path().apply {
            moveTo(startX, startY)
            quadTo(ctrlX, ctrlY, endX, endY)
        }
        canvas.drawPath(stringPath, stringPaint)

        val flagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        for (i in 0 until flagCount) {
            val t0 = (i + 0.1f) / flagCount
            val t1 = (i + 0.9f) / flagCount
            val tm = (t0 + t1) / 2f
            val (x0, y0) = quadPoint(startX, startY, ctrlX, ctrlY, endX, endY, t0)
            val (x1, y1) = quadPoint(startX, startY, ctrlX, ctrlY, endX, endY, t1)
            val (xm, ym) = quadPoint(startX, startY, ctrlX, ctrlY, endX, endY, tm)
            val flagDrop = 34f
            val path = Path().apply {
                moveTo(x0, y0)
                lineTo(x1, y1)
                lineTo(xm + 4f, ym + flagDrop)
                close()
            }
            val c = colors[i % colors.size]
            flagPaint.color = Color.argb(220, Color.red(c), Color.green(c), Color.blue(c))
            canvas.drawPath(path, flagPaint)
        }
    }

    private fun quadPoint(
        x0: Float, y0: Float, cx: Float, cy: Float, x1: Float, y1: Float, t: Float
    ): Pair<Float, Float> {
        val u = 1f - t
        val x = u * u * x0 + 2f * u * t * cx + t * t * x1
        val y = u * u * y0 + 2f * u * t * cy + t * t * y1
        return x to y
    }

    private fun drawDecorativeFrame(
        canvas: Canvas,
        w: Float,
        h: Float,
        inset: Float,
        radius: Float,
        accentColor: Int
    ) {
        val outerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            color = Color.argb(95, 255, 255, 255)
        }
        canvas.drawRoundRect(RectF(inset, inset, w - inset, h - inset), radius, radius, outerBorder)

        val innerInset = inset + 13f
        val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb(75, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
            pathEffect = DashPathEffect(floatArrayOf(14f, 12f), 0f)
        }
        canvas.drawRoundRect(
            RectF(innerInset, innerInset, w - innerInset, h - innerInset),
            (radius - 10f).coerceAtLeast(16f),
            (radius - 10f).coerceAtLeast(16f),
            innerBorder
        )

        val cornerOffset = inset + 32f
        val starColor = Color.argb(210, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        drawFourPointStar(canvas, cornerOffset, cornerOffset, 12f, starColor)
        drawFourPointStar(canvas, w - cornerOffset, cornerOffset, 12f, starColor)
        drawFourPointStar(canvas, cornerOffset, h - cornerOffset, 12f, starColor)
        drawFourPointStar(canvas, w - cornerOffset, h - cornerOffset, 12f, starColor)
    }

    private fun drawGlassPill(
        canvas: Canvas,
        centerX: Float,
        top: Float,
        height: Float,
        maxWidth: Float,
        text: String,
        boldFont: Typeface,
        baseTextSize: Float
    ) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldFont
            textSize = baseTextSize
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
        }
        fitTextSize(textPaint, text, maxWidth - 64f, 16f)
        val width = (textPaint.measureText(text) + 64f).coerceAtMost(maxWidth)
        val rect = RectF(centerX - width / 2f, top, centerX + width / 2f, top + height)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(56, 0, 0, 0) }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = Color.argb(120, 255, 255, 255)
        }
        canvas.drawRoundRect(rect, height / 2f, height / 2f, bg)
        canvas.drawRoundRect(rect, height / 2f, height / 2f, stroke)
        canvas.drawText(
            text,
            centerX,
            rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f,
            textPaint
        )
    }

    private fun drawGradeMedal(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        grade: GradeLetter,
        palette: GradeCardPalette,
        boldFont: Typeface
    ) {
        // Outer translucent pulsing ring
        val outerHalo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(72, Color.red(palette.accentColor), Color.green(palette.accentColor), Color.blue(palette.accentColor))
        }
        canvas.drawCircle(cx, cy, radius + 24f, outerHalo)

        val dashedOrbit = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
            color = Color.argb(175, 255, 255, 255)
            pathEffect = DashPathEffect(floatArrayOf(12f, 10f), 0f)
        }
        canvas.drawCircle(cx, cy, radius + 14f, dashedOrbit)

        // Drop shadow + crisp white badge base
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(80, 0, 0, 0) }
        canvas.drawCircle(cx, cy + 8f, radius, shadow)

        val base = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawCircle(cx, cy, radius, base)

        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = radius * 0.12f
            color = palette.medalColor
        }
        canvas.drawCircle(cx, cy, radius - radius * 0.08f, ring)

        val gradePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldFont
            textSize = radius * 1.18f
            color = palette.medalColor
            textAlign = Paint.Align.CENTER
            setShadowLayer(6f, 0f, 3f, Color.argb(45, 0, 0, 0))
        }
        canvas.drawText(
            grade.name,
            cx,
            cy - (gradePaint.descent() + gradePaint.ascent()) / 2f,
            gradePaint
        )
    }

    private fun drawFiveStarsRow(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        filledCount: Int,
        starRadius: Float,
        gap: Float
    ) {
        val total = 5
        val totalW = total * (starRadius * 2f) + (total - 1) * gap
        val startX = centerX - totalW / 2f + starRadius
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.parseColor("#FFD600")
            setShadowLayer(4f, 0f, 2f, Color.argb(90, 0, 0, 0))
        }
        val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(72, 255, 255, 255)
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = Color.argb(190, 255, 255, 255)
        }
        for (i in 0 until total) {
            val sx = startX + i * (starRadius * 2f + gap)
            val path = fivePointStarPath(sx, centerY, starRadius, starRadius * 0.48f)
            if (i < filledCount) {
                canvas.drawPath(path, fillPaint)
                canvas.drawPath(path, strokePaint)
            } else {
                canvas.drawPath(path, emptyPaint)
            }
        }
    }

    private fun drawRankBanner(
        canvas: Canvas,
        centerX: Float,
        top: Float,
        height: Float,
        text: String,
        isNewBest: Boolean,
        accentColor: Int,
        boldFont: Typeface,
        textSize: Float
    ) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldFont
            this.textSize = textSize
            color = if (isNewBest) Color.parseColor("#1A1A1A") else accentColor
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        fitTextSize(textPaint, text, 520f, 18f)
        val bw = textPaint.measureText(text) + 64f
        val rect = RectF(centerX - bw / 2f, top, centerX + bw / 2f, top + height)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isNewBest) Color.parseColor("#FFD600") else Color.argb(70, 0, 0, 0)
        }
        canvas.drawRoundRect(rect, height / 2f, height / 2f, bgPaint)
        if (!isNewBest) {
            val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = accentColor
            }
            canvas.drawRoundRect(rect, height / 2f, height / 2f, border)
        }
        canvas.drawText(
            text,
            centerX,
            rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f,
            textPaint
        )
    }

    private fun drawStatsCard(
        canvas: Canvas,
        rect: RectF,
        result: GameResult,
        strings: UiStrings,
        baseFont: Typeface,
        boldFont: Typeface,
        isCompact: Boolean
    ) {
        val corner = if (isCompact) 34f else 40f
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(72, 0, 0, 0) }
        canvas.drawRoundRect(
            RectF(rect.left, rect.top + 10f, rect.right, rect.bottom + 10f),
            corner,
            corner,
            shadowPaint
        )
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(rect, corner, corner, cardPaint)

        val charsPerSec = if (result.seconds > 0) {
            String.format(Locale.US, "%.1f/s", result.letters.toDouble() / result.seconds.toDouble())
        } else {
            "0.0/s"
        }
        val metricItems = listOf(
            strings.lettersLabel to result.letters.toString(),
            strings.accuracyLabel to "${result.accuracy}%",
            strings.timeLabel to "${result.seconds}${strings.secondsSuffix}",
            "Speed" to charsPerSec
        )

        val centerX = rect.centerX()
        val colW = rect.width() / 2f
        val rowH = if (isCompact) 80f else 130f
        val gridTop = rect.top + (if (isCompact) 18f else 28f)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = baseFont
            textSize = if (isCompact) 21f else 28f
            color = Color.parseColor("#6E7781")
            textAlign = Paint.Align.CENTER
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldFont
            textSize = if (isCompact) 36f else 52f
            color = Color.parseColor("#1F2328")
            textAlign = Paint.Align.CENTER
        }

        metricItems.forEachIndexed { idx, (label, value) ->
            val col = idx % 2
            val row = idx / 2
            val cellX = rect.left + col * colW + colW / 2f
            val cellY = gridTop + row * rowH
            canvas.drawText(label, cellX, cellY + (if (isCompact) 22f else 32f), labelPaint)
            canvas.drawText(value, cellX, cellY + (if (isCompact) 60f else 88f), valuePaint)
        }

        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6EAF0")
            strokeWidth = 3f
        }
        canvas.drawLine(centerX, gridTop + 10f, centerX, gridTop + rowH * 2f - 12f, divPaint)
        canvas.drawLine(rect.left + 44f, gridTop + rowH - 4f, rect.right - 44f, gridTop + rowH - 4f, divPaint)

        // Labeled Visual Accuracy Bar
        val barLeft = rect.left + 52f
        val barRight = rect.right - 52f
        val barH = if (isCompact) 16f else 22f
        val barTop = rect.bottom - (if (isCompact) 36f else 54f)

        val barCaptionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldFont
            textSize = if (isCompact) 18f else 22f
            color = Color.parseColor("#57606A")
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(strings.accuracyLabel, barLeft, barTop - 10f, barCaptionPaint)
        barCaptionPaint.textAlign = Paint.Align.RIGHT
        barCaptionPaint.color = if (result.accuracy >= 80) Color.parseColor("#2E7D32") else Color.parseColor("#E65100")
        canvas.drawText("${result.accuracy}%", barRight, barTop - 10f, barCaptionPaint)

        val barTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EAEEF2") }
        canvas.drawRoundRect(RectF(barLeft, barTop, barRight, barTop + barH), barH / 2f, barH / 2f, barTrack)

        val accFrac = (result.accuracy.coerceIn(0, 100) / 100f).coerceAtLeast(0.05f)
        val fillRight = barLeft + (barRight - barLeft) * accFrac
        val barFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                barLeft,
                barTop,
                fillRight,
                barTop,
                if (result.accuracy >= 80) {
                    intArrayOf(Color.parseColor("#43A047"), Color.parseColor("#00E676"))
                } else {
                    intArrayOf(Color.parseColor("#FB8C00"), Color.parseColor("#FFD54F"))
                },
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(barLeft, barTop, fillRight, barTop + barH), barH / 2f, barH / 2f, barFill)
    }

    private fun drawHighlightStrip(
        canvas: Canvas,
        centerX: Float,
        top: Float,
        height: Float,
        maxWidth: Float,
        text: String,
        accentColor: Int,
        boldFont: Typeface,
        textSize: Float
    ) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldFont
            this.textSize = textSize
            color = accentColor
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.04f
        }
        fitTextSize(textPaint, text, maxWidth - 56f, 16f)
        val bw = (textPaint.measureText(text) + 56f).coerceAtMost(maxWidth)
        val rect = RectF(centerX - bw / 2f, top, centerX + bw / 2f, top + height)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(82, 0, 0, 0) }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = Color.argb(145, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        }
        canvas.drawRoundRect(rect, height / 2f, height / 2f, bg)
        canvas.drawRoundRect(rect, height / 2f, height / 2f, stroke)
        canvas.drawText(
            text,
            centerX,
            rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f,
            textPaint
        )
    }

    private fun drawStickerShowcase(
        context: Context,
        canvas: Canvas,
        stageRect: RectF,
        result: GameResult,
        strings: UiStrings,
        palette: GradeCardPalette,
        baseFont: Typeface,
        boldFont: Typeface,
        isCompact: Boolean
    ) {
        val stageCorner = if (isCompact) 36f else 44f
        val stageBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(42, 255, 255, 255) }
        val stageStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(105, 255, 255, 255)
        }
        canvas.drawRoundRect(stageRect, stageCorner, stageCorner, stageBg)
        canvas.drawRoundRect(stageRect, stageCorner, stageCorner, stageStroke)

        val stickerSize = if (isCompact) 226f else 318f
        val stickerLeft = stageRect.left + (if (isCompact) 34f else 40f)
        val stickerTop = stageRect.centerY() - stickerSize / 2f
        val stickerRect = RectF(stickerLeft, stickerTop, stickerLeft + stickerSize, stickerTop + stickerSize)

        drawGradeStickerMedallion(
            context = context,
            canvas = canvas,
            grade = result.grade,
            rect = stickerRect,
            accentColor = palette.accentColor,
            borderWidth = if (isCompact) 11f else 14f,
            tiltDegrees = -3.5f
        )

        // Comic speech / reaction bubble to the right of the sticker
        val bubbleLeft = stickerRect.right + (if (isCompact) 38f else 42f)
        val bubbleRight = stageRect.right - (if (isCompact) 32f else 38f)
        val bubbleHeight = if (isCompact) 190f else 244f
        val bubbleTop = stageRect.centerY() - bubbleHeight / 2f
        val bubbleRect = RectF(bubbleLeft, bubbleTop, bubbleRight, bubbleTop + bubbleHeight)
        val bubbleCorner = if (isCompact) 28f else 34f

        val tailTipX = bubbleLeft - (if (isCompact) 26f else 30f)
        val tailY = stageRect.centerY() + (if (isCompact) 8f else 10f)

        // Bubble shadow
        val bShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(55, 0, 0, 0) }
        canvas.drawRoundRect(
            RectF(bubbleRect.left, bubbleRect.top + 8f, bubbleRect.right, bubbleRect.bottom + 8f),
            bubbleCorner,
            bubbleCorner,
            bShadow
        )

        val bFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(248, 255, 255, 255) }
        canvas.drawRoundRect(bubbleRect, bubbleCorner, bubbleCorner, bFill)

        val tailPath = Path().apply {
            moveTo(bubbleLeft + 4f, tailY - 22f)
            lineTo(tailTipX, tailY)
            lineTo(bubbleLeft + 4f, tailY + 22f)
            close()
        }
        canvas.drawPath(tailPath, bFill)

        val bStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
            color = palette.accentColor
        }
        canvas.drawRoundRect(bubbleRect, bubbleCorner, bubbleCorner, bStroke)

        val bCenterX = bubbleRect.centerX()
        val innerMaxW = bubbleRect.width() - 48f

        // Micro grade pill inside speech bubble
        val chipText = "${strings.gradeLabel.uppercase(Locale.getDefault())} ${result.grade.name}  •  ${result.wpm} ${strings.wpmPrefix}"
        val chipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldFont
            textSize = if (isCompact) 18f else 22f
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
        }
        fitTextSize(chipPaint, chipText, innerMaxW - 28f, 14f)
        val chipW = chipPaint.measureText(chipText) + 32f
        val chipH = if (isCompact) 32f else 38f
        val chipTop = bubbleRect.top + (if (isCompact) 24f else 32f)
        val chipRect = RectF(bCenterX - chipW / 2f, chipTop, bCenterX + chipW / 2f, chipTop + chipH)
        val chipBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.medalColor }
        canvas.drawRoundRect(chipRect, chipH / 2f, chipH / 2f, chipBg)
        canvas.drawText(
            chipText,
            bCenterX,
            chipRect.centerY() - (chipPaint.descent() + chipPaint.ascent()) / 2f,
            chipPaint
        )

        // Reaction headline
        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldFont
            textSize = if (isCompact) 40f else 48f
            color = Color.parseColor("#1A1F2C")
            textAlign = Paint.Align.CENTER
        }
        fitTextSize(headPaint, palette.reactionHeadline, innerMaxW, 24f)
        val headY = chipRect.bottom + (if (isCompact) 54f else 68f)
        canvas.drawText(palette.reactionHeadline, bCenterX, headY, headPaint)

        // Reaction subtitle
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = baseFont
            textSize = if (isCompact) 22f else 27f
            color = Color.parseColor("#57606A")
            textAlign = Paint.Align.CENTER
        }
        fitTextSize(subPaint, palette.reactionSubtitle, innerMaxW, 16f)
        canvas.drawText(palette.reactionSubtitle, bCenterX, headY + (if (isCompact) 36f else 44f), subPaint)

        // Decorative sparkle around the sticker & bubble
        drawFourPointStar(canvas, stickerRect.right - 8f, stickerRect.top + 8f, 16f, palette.accentColor)
        drawFourPointStar(canvas, stickerRect.left - 8f, stickerRect.bottom - 14f, 13f, Color.WHITE)
        drawFourPointStar(canvas, bubbleRect.right - 16f, bubbleRect.top - 10f, 12f, Color.WHITE)
    }

    private fun drawGradeStickerMedallion(
        context: Context,
        canvas: Canvas,
        grade: GradeLetter,
        rect: RectF,
        accentColor: Int,
        borderWidth: Float,
        tiltDegrees: Float
    ) {
        val outerCorner = rect.width() * 0.24f
        canvas.save()
        canvas.rotate(tiltDegrees, rect.centerX(), rect.centerY())

        // Soft ambient glow behind sticker
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(95, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        }
        val glowRect = RectF(rect.left - 10f, rect.top - 10f, rect.right + 10f, rect.bottom + 10f)
        canvas.drawRoundRect(glowRect, outerCorner + 10f, outerCorner + 10f, glow)

        // Drop shadow
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(85, 0, 0, 0) }
        val shadowRect = RectF(rect.left + 4f, rect.top + 12f, rect.right + 4f, rect.bottom + 12f)
        canvas.drawRoundRect(shadowRect, outerCorner, outerCorner, shadow)

        // Thick glossy white die-cut sticker rim
        val whiteFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(rect, outerCorner, outerCorner, whiteFill)

        // Inner clipped image area (flush bottom so hoodie rests cleanly against bottom curve)
        val innerRect = RectF(
            rect.left + borderWidth,
            rect.top + borderWidth,
            rect.right - borderWidth,
            rect.bottom - borderWidth
        )
        val innerCorner = (outerCorner - borderWidth * 0.65f).coerceAtLeast(14f)
        val clipPath = Path().apply {
            addRoundRect(innerRect, innerCorner, innerCorner, Path.Direction.CW)
        }

        canvas.save()
        canvas.clipPath(clipPath)
        canvas.drawRect(innerRect, whiteFill)

        val resId = stickerDrawableFor(grade)
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inScaled = false
        }
        val stickerBitmap = BitmapFactory.decodeResource(context.resources, resId, opts)
        if (stickerBitmap != null) {
            try {
                // Slight 6% top/side breathing room while anchoring bottom flush
                val sideInset = innerRect.width() * 0.03f
                val drawSize = innerRect.width() - sideInset * 2f
                val dst = RectF(
                    innerRect.left + sideInset,
                    innerRect.bottom - drawSize,
                    innerRect.right - sideInset,
                    innerRect.bottom
                )
                val src = Rect(0, 0, stickerBitmap.width, stickerBitmap.height)
                val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(stickerBitmap, src, dst, bmpPaint)
            } finally {
                stickerBitmap.recycle()
            }
        }
        canvas.restore()

        // Crisp accent outline separating the white sticker border from the backdrop
        val accentStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = accentColor
        }
        canvas.drawRoundRect(rect, outerCorner, outerCorner, accentStroke)

        canvas.restore()
    }

    private fun drawFourPointStar(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int) {
        val inner = radius * 0.28f
        val path = Path().apply {
            moveTo(cx, cy - radius)
            quadTo(cx + inner * 0.35f, cy - inner * 0.35f, cx + radius, cy)
            quadTo(cx + inner * 0.35f, cy + inner * 0.35f, cx, cy + radius)
            quadTo(cx - inner * 0.35f, cy + inner * 0.35f, cx - radius, cy)
            quadTo(cx - inner * 0.35f, cy - inner * 0.35f, cx, cy - radius)
            close()
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = color
        }
        canvas.drawPath(path, paint)
    }

    private fun fivePointStarPath(cx: Float, cy: Float, outerR: Float, innerR: Float): Path {
        val path = Path()
        for (i in 0 until 10) {
            val angle = -PI / 2.0 + i * (PI / 5.0)
            val r = if (i % 2 == 0) outerR else innerR
            val px = cx + (r * cos(angle)).toFloat()
            val py = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        return path
    }

    private fun fitTextSize(paint: Paint, text: String, maxWidth: Float, minSize: Float) {
        while (paint.textSize > minSize && paint.measureText(text) > maxWidth) {
            paint.textSize = (paint.textSize - 2f).coerceAtLeast(minSize)
        }
    }

    private fun modeLabelFor(result: GameResult, strings: UiStrings): String = when {
        result.isDailyChallenge -> result.dailyThemeTitle ?: strings.dailyChallengeTitle
        result.mode == Mode.VERY_FAST -> strings.veryFastMode
        else -> strings.normalMode
    }

    private fun paletteFor(result: GameResult): GradeCardPalette {
        val base = when (result.grade) {
            GradeLetter.S -> GradeCardPalette(
                bgColors = intArrayOf(Color.parseColor("#1B1464"), Color.parseColor("#0652DD"), Color.parseColor("#12CBC4")),
                accentColor = Color.parseColor("#FFD600"),
                secondaryAccent = Color.parseColor("#40C4FF"),
                medalColor = Color.parseColor("#F59E0B"),
                stars = 5,
                rankTitle = "TYPING LEGEND",
                reactionHeadline = "UNSTOPPABLE!",
                reactionSubtitle = "Pure keyboard mastery",
                celebrationIntensity = 1.0f,
                showBunting = true
            )
            GradeLetter.A -> GradeCardPalette(
                bgColors = intArrayOf(Color.parseColor("#00B09B"), Color.parseColor("#0F6B4E"), Color.parseColor("#0B2027")),
                accentColor = Color.parseColor("#FFD600"),
                secondaryAccent = Color.parseColor("#69F0AE"),
                medalColor = Color.parseColor("#2E7D32"),
                stars = 4,
                rankTitle = "BLAZING SPEED",
                reactionHeadline = "NAILED IT!",
                reactionSubtitle = "Too smooth to catch",
                celebrationIntensity = 0.85f,
                showBunting = true
            )
            GradeLetter.B -> GradeCardPalette(
                bgColors = intArrayOf(Color.parseColor("#1E88E5"), Color.parseColor("#1565C0"), Color.parseColor("#0A2463")),
                accentColor = Color.parseColor("#FFD600"),
                secondaryAccent = Color.parseColor("#40C4FF"),
                medalColor = Color.parseColor("#0288D1"),
                stars = 3,
                rankTitle = "SHARP REFLEXES",
                reactionHeadline = "NICE PACE!",
                reactionSubtitle = "Solid speed & flow",
                celebrationIntensity = 0.65f,
                showBunting = true
            )
            GradeLetter.C -> GradeCardPalette(
                bgColors = intArrayOf(Color.parseColor("#3F51B5"), Color.parseColor("#283593"), Color.parseColor("#1A233A")),
                accentColor = Color.parseColor("#FFCA28"),
                secondaryAccent = Color.parseColor("#80D8FF"),
                medalColor = Color.parseColor("#5C6BC0"),
                stars = 2,
                rankTitle = "STEADY RHYTHM",
                reactionHeadline = "KEEP GOING!",
                reactionSubtitle = "Warming up fast",
                celebrationIntensity = 0.45f,
                showBunting = true
            )
            GradeLetter.D -> GradeCardPalette(
                bgColors = intArrayOf(Color.parseColor("#D84315"), Color.parseColor("#6A1B4D"), Color.parseColor("#1F1B2E")),
                accentColor = Color.parseColor("#FFAB40"),
                secondaryAccent = Color.parseColor("#FF8A65"),
                medalColor = Color.parseColor("#E65100"),
                stars = 1,
                rankTitle = "ALMOST THERE",
                reactionHeadline = "WHOA, CLOSE!",
                reactionSubtitle = "Shake it off & retry",
                celebrationIntensity = 0.30f,
                showBunting = false
            )
            GradeLetter.F -> GradeCardPalette(
                bgColors = intArrayOf(Color.parseColor("#8E24AA"), Color.parseColor("#AD1457"), Color.parseColor("#1B1726")),
                accentColor = Color.parseColor("#FF8A80"),
                secondaryAccent = Color.parseColor("#F8BBD0"),
                medalColor = Color.parseColor("#D32F2F"),
                stars = 0,
                rankTitle = "COMEBACK TIME",
                reactionHeadline = "REMATCH SOON!",
                reactionSubtitle = "Every legend starts here",
                celebrationIntensity = 0.22f,
                showBunting = false
            )
        }

        return when {
            result.isDailyChallenge -> base.copy(
                bgColors = intArrayOf(
                    Color.parseColor("#FF512F"),
                    Color.parseColor("#DD2476"),
                    Color.parseColor("#24243E")
                )
            )
            result.mode == Mode.VERY_FAST && result.grade in setOf(GradeLetter.S, GradeLetter.A, GradeLetter.B) -> base.copy(
                bgColors = intArrayOf(
                    Color.parseColor("#6A11CB"),
                    Color.parseColor("#2575FC"),
                    Color.parseColor("#141E30")
                )
            )
            else -> base
        }
    }

    private fun drawKeyboardIcon(canvas: Canvas, left: Float, top: Float, size: Float) {
        val h = size * 0.72f
        val kbTop = top + (size - h) / 2f
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(RectF(left, kbTop, left + size, kbTop + h), size * 0.18f, size * 0.18f, whitePaint)

        val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1565C0") }
        val keyW = size * 0.13f
        val keyH = h * 0.19f
        val gapX = size * 0.045f
        val startX = left + size * 0.11f
        for (row in 0..1) {
            val ky = kbTop + h * (0.18f + row * 0.27f)
            for (col in 0..4) {
                val kx = startX + col * (keyW + gapX)
                canvas.drawRoundRect(RectF(kx, ky, kx + keyW, ky + keyH), 4f, 4f, keyPaint)
            }
        }
        canvas.drawRoundRect(
            RectF(left + size * 0.22f, kbTop + h * 0.72f, left + size * 0.78f, kbTop + h * 0.72f + keyH),
            4f,
            4f,
            keyPaint
        )
    }

    fun saveShareableImage(
        context: Context,
        bitmap: Bitmap,
        result: GameResult,
        format: ShareImageFormat
    ): Uri {
        val dir = File(context.cacheDir, "shared_results").apply { mkdirs() }
        dir.listFiles()?.forEach { existing ->
            if (System.currentTimeMillis() - existing.lastModified() > 24 * 60 * 60 * 1000L) {
                existing.delete()
            }
        }
        val fileName = "fast_typer_${format.name.lowercase(Locale.US)}_${result.runId.take(8)}.png"
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.flush()
        }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun launchShareChooser(
        context: Context,
        imageUri: Uri,
        result: GameResult,
        strings: UiStrings
    ) {
        val caption = "${strings.title}: ${result.wpm} ${strings.wpmPrefix} · " +
            "${result.grade.name} (${result.letters} ${strings.lettersUnit}, ${result.accuracy}%)! #FastTyper"
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, imageUri)
            putExtra(Intent.EXTRA_TEXT, caption)
            putExtra(Intent.EXTRA_SUBJECT, strings.title)
            clipData = ClipData.newRawUri("Fast Typer Result", imageUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, strings.shareResultImage).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
