package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.model.WorkoutSummary
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.max

object SocialCardGenerator {

    private const val CARD_WIDTH = 1080
    private const val CARD_HEIGHT = 1920 // 9:16 Instagram Story / Status ratio

    /**
     * Creates a high-resolution 1080x1920 workout story image with the official EP Training logo brand.
     */
    fun generateStoryBitmap(
        userPhoto: Bitmap?,
        summary: WorkoutSummary,
        context: Context? = null,
        logoBitmap: Bitmap? = null
    ): Bitmap {
        val outputBitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outputBitmap)

        // 1. Draw Background or User Photo
        if (userPhoto != null) {
            // Scale and crop center to fill 1080x1920
            val scale = max(CARD_WIDTH.toFloat() / userPhoto.width, CARD_HEIGHT.toFloat() / userPhoto.height)
            val scaledW = userPhoto.width * scale
            val scaledH = userPhoto.height * scale
            val left = (CARD_WIDTH - scaledW) / 2f
            val top = (CARD_HEIGHT - scaledH) / 2f
            val destRect = RectF(left, top, left + scaledW, top + scaledH)
            val photoPaint = Paint(Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(userPhoto, null, destRect, photoPaint)
        } else {
            // Dark luxury gradient
            val bgPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(),
                    intArrayOf(Color.parseColor("#1B1B22"), Color.parseColor("#0F0F12"), Color.parseColor("#09090B")),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(), bgPaint)

            // Subtle gold geometric diamond lines in background
            val linePaint = Paint().apply {
                color = Color.parseColor("#1AD4AF37")
                strokeWidth = 3f
                style = Paint.Style.STROKE
            }
            canvas.drawCircle(CARD_WIDTH / 2f, CARD_HEIGHT * 0.45f, 320f, linePaint)
            canvas.drawCircle(CARD_WIDTH / 2f, CARD_HEIGHT * 0.45f, 420f, linePaint)
        }

        // 2. High-contrast Dark Vignette / Gradient Overlays (Top and Bottom)
        val topOverlay = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, 520f,
                intArrayOf(Color.parseColor("#F50B0B0E"), Color.parseColor("#B00B0B0E"), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, CARD_WIDTH.toFloat(), 520f, topOverlay)

        val bottomOverlay = Paint().apply {
            shader = LinearGradient(
                0f, CARD_HEIGHT * 0.40f, 0f, CARD_HEIGHT.toFloat(),
                intArrayOf(Color.TRANSPARENT, Color.parseColor("#CC0B0B0E"), Color.parseColor("#F80B0B0E")),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, CARD_HEIGHT * 0.40f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(), bottomOverlay)

        // 3. Top Header: Official EP Training Brand Logo & Typography
        val resolvedLogo: Bitmap? = logoBitmap ?: try {
            context?.let { ctx ->
                android.graphics.BitmapFactory.decodeResource(ctx.resources, com.example.R.drawable.img_ep_logo)
            }
        } catch (_: Exception) {
            null
        }

        val goldColor = Color.parseColor("#D4AF37")
        val goldLight = Color.parseColor("#FFE082")
        val whiteColor = Color.parseColor("#FFFFFF")
        val grayColor = Color.parseColor("#A5A5B5")

        // Draw Official EP Training Logo
        val brandTextY: Float
        if (resolvedLogo != null) {
            val logoSize = 136f
            val logoLeft = (CARD_WIDTH - logoSize) / 2f
            val logoTop = 55f
            val logoRect = RectF(logoLeft, logoTop, logoLeft + logoSize, logoTop + logoSize)

            // Luxury Dark Badge with Gold Border behind Logo
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CC121214")
                style = Paint.Style.FILL
            }
            val badgeBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#80D4AF37")
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
            val badgeRect = RectF(logoLeft - 10f, logoTop - 10f, logoLeft + logoSize + 10f, logoTop + logoSize + 10f)
            canvas.drawRoundRect(badgeRect, 20f, 20f, badgePaint)
            canvas.drawRoundRect(badgeRect, 20f, 20f, badgeBorder)

            canvas.drawBitmap(resolvedLogo, null, logoRect, Paint(Paint.FILTER_BITMAP_FLAG))
            brandTextY = logoTop + logoSize + 52f
        } else {
            brandTextY = 150f
        }

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldColor
            textSize = 58f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.15f
        }
        canvas.drawText("EP TRAINING", CARD_WIDTH / 2f, brandTextY, brandPaint)

        val subBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldLight
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.22f
        }
        canvas.drawText("WORKOUT TRACKER & PERFORMANCE", CARD_WIDTH / 2f, brandTextY + 36f, subBrandPaint)

        // Divider gold line
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#55D4AF37")
            strokeWidth = 2f
        }
        canvas.drawLine(CARD_WIDTH / 2f - 180f, brandTextY + 60f, CARD_WIDTH / 2f + 180f, brandTextY + 60f, dividerPaint)

        // 4. Routine Name & Date Badge
        val routinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = whiteColor
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(summary.routineName, CARD_WIDTH / 2f, brandTextY + 120f, routinePaint)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = grayColor
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(summary.dateFormatted, CARD_WIDTH / 2f, brandTextY + 162f, datePaint)

        // 5. Stat Cards Grid (Positioned lower down so user's photo is in prime spotlight)
        val gridTop = CARD_HEIGHT * 0.68f
        val marginX = 80f
        val cardSpacing = 18f
        val cardWidth = (CARD_WIDTH - (marginX * 2) - cardSpacing) / 2f
        val cardHeight = 110f

        val durationFormatted = formatDuration(summary.durationSeconds)
        val volumeFormatted = String.format("%.0f kg", summary.totalVolumeKg)
        val setsFormatted = "${summary.totalCompletedSets} séries"
        val exercisesFormatted = "${summary.totalExercises} exercícios"

        val stats = listOf(
            Pair("TEMPO DE TREINO", durationFormatted),
            Pair("VOLUME TOTAL", volumeFormatted),
            Pair("SÉRIES CONCLUÍDAS", setsFormatted),
            Pair(
                if (summary.averageRpe != null) "RPE MÉDIO" else "EXERCÍCIOS FEITOS",
                if (summary.averageRpe != null) "RPE ${String.format("%.1f", summary.averageRpe)}" else exercisesFormatted
            )
        )

        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6141418")
            style = Paint.Style.FILL
        }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#44D4AF37")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }

        val statLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = grayColor
            textSize = 19f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
            textAlign = Paint.Align.CENTER
        }

        val statValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldLight
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        stats.forEachIndexed { i, stat ->
            val col = i % 2
            val row = i / 2
            val cx = marginX + col * (cardWidth + cardSpacing)
            val cy = gridTop + row * (cardHeight + cardSpacing)
            val rect = RectF(cx, cy, cx + cardWidth, cy + cardHeight)

            canvas.drawRoundRect(rect, 18f, 18f, cardBgPaint)
            canvas.drawRoundRect(rect, 18f, 18f, cardBorderPaint)

            canvas.drawText(stat.first, rect.centerX(), rect.top + 38f, statLabelPaint)
            canvas.drawText(stat.second, rect.centerX(), rect.top + 84f, statValPaint)
        }

        // 6. Highlighted Personal Records / Heaviest Exercise Banner (Compact at bottom)
        val bannerTop = gridTop + (cardHeight * 2) + cardSpacing + 12f
        val bannerRect = RectF(marginX, bannerTop, CARD_WIDTH - marginX, bannerTop + 145f)

        val bannerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                bannerRect.left, bannerRect.top, bannerRect.right, bannerRect.bottom,
                intArrayOf(Color.parseColor("#33D4AF37"), Color.parseColor("#15D4AF37")),
                null,
                Shader.TileMode.CLAMP
            )
        }
        val bannerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldColor
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(bannerRect, 20f, 20f, bannerBgPaint)
        canvas.drawRoundRect(bannerRect, 20f, 20f, bannerBorderPaint)

        val prTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldColor
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.06f
        }

        val prBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = whiteColor
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val prSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = grayColor
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }

        if (summary.newRecords.isNotEmpty()) {
            val record = summary.newRecords.first()
            canvas.drawText("★ NOVO RECORDE PESSOAL (PR) BATIDO!", bannerRect.centerX(), bannerRect.top + 40f, prTitlePaint)
            canvas.drawText("${record.exerciseName} : ${record.maxWeightKg} kg", bannerRect.centerX(), bannerRect.top + 82f, prBodyPaint)
            canvas.drawText("1RM Estimado: ${String.format("%.1f", record.estimated1rm)} kg", bannerRect.centerX(), bannerRect.top + 122f, prSubPaint)
        } else {
            canvas.drawText("MAIOR VOLUME DA SESSÃO", bannerRect.centerX(), bannerRect.top + 40f, prTitlePaint)
            canvas.drawText(summary.heaviestExerciseName, bannerRect.centerX(), bannerRect.top + 82f, prBodyPaint)
            canvas.drawText("Volume acumulado: ${String.format("%.0f kg", summary.heaviestExerciseVolume)}", bannerRect.centerX(), bannerRect.top + 122f, prSubPaint)
        }

        // 7. Bottom Signature
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#80D4AF37")
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.1f
        }
        canvas.drawText("#EPTraining • Foco & Disciplina", CARD_WIDTH / 2f, CARD_HEIGHT - 50f, footerPaint)

        return outputBitmap
    }

    /**
     * Saves image to device public MediaStore gallery.
     */
    fun saveToGallery(context: Context, bitmap: Bitmap): Uri? {
        val filename = "EP_Training_${System.currentTimeMillis()}.png"
        var fos: OutputStream? = null
        var imageUri: Uri? = null

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/EPTraining")
                }
                imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                if (imageUri != null) {
                    fos = resolver.openOutputStream(imageUri)
                }
            } else {
                val imagesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).toString() + "/EPTraining"
                val file = File(imagesDir)
                if (!file.exists()) {
                    file.mkdirs()
                }
                val image = File(imagesDir, filename)
                fos = FileOutputStream(image)
                imageUri = Uri.fromFile(image)
            }

            fos?.use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            return imageUri
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    /**
     * Shares image via Intent.ACTION_SEND
     */
    fun shareImage(context: Context, bitmap: Bitmap) {
        try {
            val cachePath = File(context.cacheDir, "images")
            cachePath.mkdirs()
            val file = File(cachePath, "ep_training_workout.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val contentUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_TEXT, "Mais um treino concluído com o EP Training! 💪🔥 #EPTraining")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Compartilhar Treino"))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun formatDuration(seconds: Long): String {
        return TimeFormatter.formatWorkoutDuration(seconds)
    }
}
