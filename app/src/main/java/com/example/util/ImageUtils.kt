package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object ImageUtils {

    /**
     * Carrega um Bitmap a partir do Uri com downsampling seguro e rotação EXIF corrigida,
     * pronto para ser exibido e enquadrado no modal de corte 1:1.
     */
    suspend fun loadBitmapForCropping(
        context: Context,
        imageUri: Uri,
        maxDimension: Int = 1600
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            context.contentResolver.openInputStream(imageUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }

            val rawWidth = boundsOptions.outWidth
            val rawHeight = boundsOptions.outHeight
            if (rawWidth <= 0 || rawHeight <= 0) return@withContext null

            var inSampleSize = 1
            while ((rawWidth / inSampleSize) > maxDimension || (rawHeight / inSampleSize) > maxDimension) {
                inSampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(imageUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@withContext null

            val exifRotation = try {
                context.contentResolver.openInputStream(imageUri)?.use { exifStream ->
                    val exif = ExifInterface(exifStream)
                    when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f
            } catch (_: Exception) {
                0f
            }

            if (exifRotation != 0f) {
                val matrix = Matrix().apply { postRotate(exifRotation) }
                val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                if (rotated != decoded) {
                    decoded.recycle()
                }
                rotated
            } else {
                decoded
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Executa o corte 1:1 (quadrado) exatamente na região escolhida pelo usuário no cropper,
     * redimensiona para até 512x512 e salva em arquivo JPEG único em filesDir.
     */
    suspend fun cropAndSaveProfileImage(
        context: Context,
        sourceBitmap: Bitmap,
        panX: Float,
        panY: Float,
        zoom: Float,
        viewportSizePx: Float
    ): String? = withContext(Dispatchers.IO) {
        try {
            val bmpW = sourceBitmap.width.toFloat()
            val bmpH = sourceBitmap.height.toFloat()
            if (bmpW <= 0f || bmpH <= 0f || viewportSizePx <= 0f) return@withContext null

            val baseScale = max(viewportSizePx / bmpW, viewportSizePx / bmpH)
            val totalScale = (baseScale * zoom.coerceAtLeast(1f)).coerceAtLeast(0.0001f)
            val renderedW = bmpW * totalScale
            val renderedH = bmpH * totalScale

            val rawCropSize = viewportSizePx / totalScale
            val cropSize = rawCropSize.roundToInt().coerceIn(1, min(sourceBitmap.width, sourceBitmap.height))

            val rawCropX = (((renderedW - viewportSizePx) / 2f) - panX) / totalScale
            val rawCropY = (((renderedH - viewportSizePx) / 2f) - panY) / totalScale

            val cropX = rawCropX.roundToInt().coerceIn(0, (sourceBitmap.width - cropSize).coerceAtLeast(0))
            val cropY = rawCropY.roundToInt().coerceIn(0, (sourceBitmap.height - cropSize).coerceAtLeast(0))

            val squareBitmap = Bitmap.createBitmap(sourceBitmap, cropX, cropY, cropSize, cropSize)

            val targetSize = 512
            val scaledBitmap = if (cropSize != targetSize) {
                val scaled = Bitmap.createScaledBitmap(squareBitmap, targetSize, targetSize, true)
                if (scaled != squareBitmap) {
                    squareBitmap.recycle()
                }
                scaled
            } else {
                squareBitmap
            }

            // Remove avatares anteriores para não acumular arquivos nem gerar cache obsoleto no Coil
            context.filesDir.listFiles()?.forEach { file ->
                if (file.name.startsWith("profile_avatar") && file.name.endsWith(".jpg")) {
                    file.delete()
                }
            }

            val profileFile = File(context.filesDir, "profile_avatar_${System.currentTimeMillis()}.jpg")
            FileOutputStream(profileFile).use { outputStream ->
                scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 88, outputStream)
                outputStream.flush()
            }
            scaledBitmap.recycle()

            profileFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Fallback automático de corte quadrado central 1:1 para casos sem UI interativa.
     */
    suspend fun processAndSaveProfileImage(context: Context, imageUri: Uri): String? = withContext(Dispatchers.IO) {
        val bitmap = loadBitmapForCropping(context, imageUri) ?: return@withContext null
        try {
            val size = 300f
            cropAndSaveProfileImage(
                context = context,
                sourceBitmap = bitmap,
                panX = 0f,
                panY = 0f,
                zoom = 1f,
                viewportSizePx = size
            )
        } finally {
            bitmap.recycle()
        }
    }
}
