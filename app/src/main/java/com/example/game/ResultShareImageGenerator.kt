package com.example.game

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class ShareImageFormat(val widthPx: Int, val heightPx: Int) {
    STORY_9_16(1080, 1920),
    SQUARE_1_1(1080, 1080)
}

object ResultShareImageGenerator {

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

        // 1. Rich multi-stop backdrop gradient tailored to mode/grade
        val bgColors = when {
            result.isDailyChallenge -> intArrayOf(
                Color.parseColor("#FF512F"),
                Color.parseColor("#DD2476"),
                Color.parseColor("#24243E")
            )
            result.grade == GradeLetter.S -> intArrayOf(
                Color.parseColor("#1A2980"),
                Color.parseColor("#26D0CE"),
                Color.parseColor("#0F2027")
            )
            result.mode == Mode.VERY_FAST -> intArrayOf(
                Color.parseColor("#5F2C82"),
                Color.parseColor("#49A09D"),
                Color.parseColor("#191654")
            )
            else -> intArrayOf(
                Color.parseColor("#1E88E5"),
                Color.parseColor("#1565C0"),
                Color.parseColor("#0D47A1")
            )
        }
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                w.toFloat() * 0.85f,
                h.toFloat(),
                bgColors,
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // 2. Soft decorative glowing bokeh circles & subtle framing
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        glowPaint.color = Color.argb(26, 255, 255, 255)
        canvas.drawCircle(w * 0.14f, h * 0.14f, w * 0.28f, glowPaint)
        glowPaint.color = Color.argb(32, 255, 193, 7)
        canvas.drawCircle(w * 0.88f, h * 0.78f, w * 0.34f, glowPaint)
        glowPaint.color = Color.argb(18, 255, 255, 255)
        canvas.drawCircle(w * 0.82f, h * 0.22f, w * 0.16f, glowPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = Color.argb(55, 255, 255, 255)
        }
        canvas.drawRoundRect(
            RectF(32f, 32f, w - 32f, h - 32f),
            56f,
            56f,
            borderPaint
        )

        val centerX = w / 2f
        val topPad = if (isStory) 130f else 68f

        // 3. Mini keyboard emblem + App Title
        val kbSize = if (isStory) 88f else 68f
        drawKeyboardIcon(canvas, centerX - kbSize / 2f, topPad, kbSize)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldFont
            textSize = if (isStory) 72f else 54f
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            setShadowLayer(12f, 0f, 6f, Color.argb(110, 0, 0, 0))
        }
        val titleY = topPad + kbSize + (if (isStory) 78f else 56f)
        canvas.drawText(strings.title, centerX, titleY, titlePaint)

        // 4. Mode & Language Pill
        val modeLabel = when {
            result.isDailyChallenge -> result.dailyThemeTitle ?: strings.dailyChallengeTitle
            result.mode == Mode.VERY_FAST -> strings.veryFastMode
            else -> strings.normalMode
        }
        val dateStamp = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())
        val pillText = "$modeLabel  •  ${language.flag} ${language.displayName}  •  $dateStamp"
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldFont
            textSize = if (isStory) 30f else 24f
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
        }
        val pillWidth = (pillTextPaint.measureText(pillText) + 72f).coerceAtMost(w - 110f)
        val pillHeight = if (isStory) 60f else 48f
        val pillTop = titleY + (if (isStory) 28f else 18f)
        val pillRect = RectF(centerX - pillWidth / 2f, pillTop, centerX + pillWidth / 2f, pillTop + pillHeight)
        val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(48, 255, 255, 255)
        }
        val pillStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = Color.argb(95, 255, 255, 255)
        }
        canvas.drawRoundRect(pillRect, pillHeight / 2f, pillHeight / 2f, pillBgPaint)
        canvas.drawRoundRect(pillRect, pillHeight / 2f, pillHeight / 2f, pillStrokePaint)
        canvas.drawText(
            pillText,
            centerX,
            pillTop + pillHeight / 2f - (pillTextPaint.descent() + pillTextPaint.ascent()) / 2f,
            pillTextPaint
        )

        // 5. Grade Medal + Celebration Rank + NEW BEST ribbon
        val medalRadius = if (isStory) 142f else 98f
        val medalCenterY = pillTop + pillHeight + (if (isStory) 190f else 130f)

        val gradeColor = when (result.grade) {
            GradeLetter.S -> Color.parseColor("#FFC107")
            GradeLetter.A -> Color.parseColor("#43A047")
            GradeLetter.B -> Color.parseColor("#29B6F6")
            GradeLetter.C, GradeLetter.D -> Color.parseColor("#78909C")
            GradeLetter.F -> Color.parseColor("#E53935")
        }

        // Outer halo
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(65, Color.red(gradeColor), Color.green(gradeColor), Color.blue(gradeColor))
        }
        canvas.drawCircle(centerX, medalCenterY, medalRadius + 24f, haloPaint)

        // White medal base + colored ring
        val medalBasePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawCircle(centerX, medalCenterY, medalRadius, medalBasePaint)
        val medalRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = if (isStory) 14f else 10f
            color = gradeColor
        }
        canvas.drawCircle(centerX, medalCenterY, medalRadius - 7f, medalRingPaint)

        val gradePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldFont
            textSize = if (isStory) 156f else 110f
            color = gradeColor
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            result.grade.name,
            centerX,
            medalCenterY - (gradePaint.descent() + gradePaint.ascent()) / 2f,
            gradePaint
        )

        // New Best badge or Grade Rank Title
        val rankTitle = when {
            result.isNewBest -> "★ ${strings.newBest} ★"
            result.grade == GradeLetter.S -> "TYPING LEGEND"
            result.grade == GradeLetter.A -> "BLAZING SPEED"
            result.grade == GradeLetter.B -> "SHARP REFLEXES"
            result.grade == GradeLetter.C -> "STEADY RHYTHM"
            else -> "KEEP SPRINTING"
        }
        val rankY = medalCenterY + medalRadius + (if (isStory) 68f else 48f)
        if (result.isNewBest) {
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFC107") }
            val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = boldFont
                textSize = if (isStory) 32f else 24f
                color = Color.parseColor("#212121")
                textAlign = Paint.Align.CENTER
            }
            val bw = badgeTextPaint.measureText(rankTitle) + 64f
            val bh = if (isStory) 56f else 44f
            val bRect = RectF(centerX - bw / 2f, rankY - bh * 0.72f, centerX + bw / 2f, rankY + bh * 0.28f)
            canvas.drawRoundRect(bRect, 20f, 20f, badgePaint)
            canvas.drawText(
                rankTitle,
                centerX,
                bRect.centerY() - (badgeTextPaint.descent() + badgeTextPaint.ascent()) / 2f,
                badgeTextPaint
            )
        } else {
            val rankPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = boldFont
                textSize = if (isStory) 38f else 28f
                color = Color.parseColor("#FFC107")
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.08f
            }
            canvas.drawText(rankTitle, centerX, rankY, rankPaint)
        }

        // 6. Hero WPM readout
        val wpmY = rankY + (if (isStory) 115f else 74f)
        val wpmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldFont
            textSize = if (isStory) 108f else 76f
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            setShadowLayer(10f, 0f, 4f, Color.argb(90, 0, 0, 0))
        }
        canvas.drawText("${result.wpm} ${strings.wpmPrefix}", centerX, wpmY, wpmPaint)

        // 7. Stats Card with 4 Metrics + Visual Accuracy Bar
        val cardLeft = 72f
        val cardRight = w - 72f
        val cardTop = wpmY + (if (isStory) 48f else 28f)
        val cardHeight = if (isStory) 440f else 270f
        val cardBottom = cardTop + cardHeight
        val cardRect = RectF(cardLeft, cardTop, cardRight, cardBottom)

        val cardShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(60, 0, 0, 0) }
        canvas.drawRoundRect(
            RectF(cardLeft, cardTop + 12f, cardRight, cardBottom + 12f),
            40f,
            40f,
            cardShadowPaint
        )
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(cardRect, 40f, 40f, cardPaint)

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

        val colW = (cardRight - cardLeft) / 2f
        val rowH = if (isStory) 146f else 90f
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = baseFont
            textSize = if (isStory) 30f else 22f
            color = Color.parseColor("#757575")
            textAlign = Paint.Align.CENTER
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldFont
            textSize = if (isStory) 56f else 38f
            color = Color.parseColor("#212121")
            textAlign = Paint.Align.CENTER
        }

        val gridTop = cardTop + (if (isStory) 36f else 22f)
        metricItems.forEachIndexed { idx, (label, value) ->
            val col = idx % 2
            val row = idx / 2
            val cellX = cardLeft + col * colW + colW / 2f
            val cellY = gridTop + row * rowH
            canvas.drawText(label, cellX, cellY + (if (isStory) 34f else 24f), labelPaint)
            canvas.drawText(value, cellX, cellY + (if (isStory) 96f else 66f), valuePaint)
        }

        // Crosshair dividers inside stats card
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E0E0E0")
            strokeWidth = 3f
        }
        canvas.drawLine(centerX, gridTop + 14f, centerX, gridTop + rowH * 2f - 18f, divPaint)
        canvas.drawLine(cardLeft + 44f, gridTop + rowH - 6f, cardRight - 44f, gridTop + rowH - 6f, divPaint)

        // Visual Accuracy Meter bar at bottom of stats card
        val barLeft = cardLeft + 56f
        val barRight = cardRight - 56f
        val barTop = cardBottom - (if (isStory) 72f else 48f)
        val barH = if (isStory) 22f else 16f
        val barTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EEEEEE") }
        canvas.drawRoundRect(RectF(barLeft, barTop, barRight, barTop + barH), barH / 2f, barH / 2f, barTrack)
        val accFrac = (result.accuracy.coerceIn(0, 100) / 100f).coerceAtLeast(0.05f)
        val barFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (result.accuracy >= 80) Color.parseColor("#43A047") else Color.parseColor("#FFC107")
        }
        canvas.drawRoundRect(
            RectF(barLeft, barTop, barLeft + (barRight - barLeft) * accFrac, barTop + barH),
            barH / 2f,
            barH / 2f,
            barFill
        )

        // Extra Daily Challenge streak bonus pill below stats card (Story or Square)
        if (result.isDailyChallenge && result.dailyStreakPoints > 0 && isStory) {
            val bonusTop = cardBottom + 36f
            val bonusText = "★  +${result.dailyStreakPoints} ${strings.ptsUnit}  (${result.dailyStreakTriggers}× Streak)"
            val bonusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = boldFont
                textSize = 32f
                color = Color.parseColor("#FFC107")
                textAlign = Paint.Align.CENTER
            }
            val bw = bonusPaint.measureText(bonusText) + 64f
            val bRect = RectF(centerX - bw / 2f, bonusTop, centerX + bw / 2f, bonusTop + 62f)
            val bBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(46, 0, 0, 0) }
            canvas.drawRoundRect(bRect, 31f, 31f, bBg)
            canvas.drawText(
                bonusText,
                centerX,
                bRect.centerY() - (bonusPaint.descent() + bonusPaint.ascent()) / 2f,
                bonusPaint
            )
        }

        // 8. Footer Callout
        val footerY = h - (if (isStory) 88f else 56f)
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldFont
            textSize = if (isStory) 32f else 24f
            color = Color.argb(220, 255, 255, 255)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(strings.shareCardTagline, centerX, footerY, footerPaint)

        return bitmap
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
        // Clean older temp share files so cache doesn't grow indefinitely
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
