package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

object ImageUtils {

    /**
     * Processa a imagem do Uri:
     * - Carrega o bitmap decodificado
     * - Executa corte central quadrado automático (1:1 / crop)
     * - Redimensiona para resolução máxima de 512x512 para economizar memória
     * - Comprime em JPEG (qualidade 85) e salva no armazenamento interno do app
     * - Retorna o caminho absoluto do arquivo salvo
     */
    suspend fun processAndSaveProfileImage(context: Context, imageUri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val inputStream = context.contentResolver.openInputStream(imageUri) ?: return@withContext null
            val originalBitmap = BitmapFactory.decodeStream(inputStream)
            inputStream.close()
            if (originalBitmap == null) return@withContext null

            // 1. Corte quadrado central automático (1:1)
            val width = originalBitmap.width
            val height = originalBitmap.height
            val cropSize = min(width, height)
            val cropX = (width - cropSize) / 2
            val cropY = (height - cropSize) / 2

            val squareBitmap = Bitmap.createBitmap(originalBitmap, cropX, cropY, cropSize, cropSize)
            if (squareBitmap != originalBitmap) {
                originalBitmap.recycle()
            }

            // 2. Redimensionamento suave para até 512x512
            val targetSize = 512
            val scaledBitmap = if (cropSize > targetSize) {
                val scaled = Bitmap.createScaledBitmap(squareBitmap, targetSize, targetSize, true)
                if (scaled != squareBitmap) {
                    squareBitmap.recycle()
                }
                scaled
            } else {
                squareBitmap
            }

            // 3. Salvar no cache interno / filesDir do app
            val profileFile = File(context.filesDir, "profile_avatar.jpg")
            val outputStream = FileOutputStream(profileFile)
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
            outputStream.flush()
            outputStream.close()
            scaledBitmap.recycle()

            profileFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
