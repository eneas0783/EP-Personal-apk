package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.ImageUtils
import kotlinx.coroutines.launch
import kotlin.math.max

/**
 * Modal de corte de foto de perfil com proporção travada em 1:1 (quadrada).
 * Permite arrastar (pan) e dar zoom (pinça ou slider) para enquadramento antes de salvar.
 */
@Composable
fun ProfileImageCropperDialog(
    sourceBitmap: Bitmap,
    onDismiss: () -> Unit,
    onCropped: (savedPath: String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val imageBitmap = remember(sourceBitmap) { sourceBitmap.asImageBitmap() }
    androidx.compose.runtime.DisposableEffect(sourceBitmap) {
        onDispose {
            if (!sourceBitmap.isRecycled) {
                sourceBitmap.recycle()
            }
        }
    }
    var viewportPx by remember { mutableFloatStateOf(0f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var isSaving by remember { mutableStateOf(false) }

    fun clampPan(rawX: Float, rawY: Float, currentZoom: Float, boxSize: Float): Pair<Float, Float> {
        if (boxSize <= 0f) return 0f to 0f
        val bmpW = sourceBitmap.width.toFloat()
        val bmpH = sourceBitmap.height.toFloat()
        val baseScale = max(boxSize / bmpW, boxSize / bmpH)
        val renderedW = bmpW * baseScale * currentZoom
        val renderedH = bmpH * baseScale * currentZoom
        val maxX = max(0f, (renderedW - boxSize) / 2f)
        val maxY = max(0f, (renderedH - boxSize) / 2f)
        return rawX.coerceIn(-maxX, maxX) to rawY.coerceIn(-maxY, maxY)
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Crop, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Enquadrar Foto (1:1)",
                        color = GoldPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "Proporção quadrada travada • Arraste e ajuste o zoom",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Viewport 1:1 Travado
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkBg)
                        .border(1.5.dp, GoldPrimary, RoundedCornerShape(12.dp))
                        .onSizeChanged { size ->
                            val side = size.width.toFloat()
                            if (side > 0f) {
                                viewportPx = side
                                val clamped = clampPan(panX, panY, zoom, side)
                                panX = clamped.first
                                panY = clamped.second
                            }
                        }
                        .pointerInput(sourceBitmap) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                val nextZoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                                val clamped = clampPan(
                                    panX + pan.x,
                                    panY + pan.y,
                                    nextZoom,
                                    viewportPx
                                )
                                zoom = nextZoom
                                panX = clamped.first
                                panY = clamped.second
                            }
                        }
                        .testTag("cropper_viewport_1_1"),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = "Prévia do recorte 1:1",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = zoom,
                                scaleY = zoom,
                                translationX = panX,
                                translationY = panY
                            )
                    )

                    // Overlay com grade 1:1 e guia circular do avatar
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val thirdW = w / 3f
                        val thirdH = h / 3f
                        val gridColor = Color.White.copy(alpha = 0.28f)

                        drawLine(gridColor, Offset(thirdW, 0f), Offset(thirdW, h), strokeWidth = 1.dp.toPx())
                        drawLine(gridColor, Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, h), strokeWidth = 1.dp.toPx())
                        drawLine(gridColor, Offset(0f, thirdH), Offset(w, thirdH), strokeWidth = 1.dp.toPx())
                        drawLine(gridColor, Offset(0f, thirdH * 2f), Offset(w, thirdH * 2f), strokeWidth = 1.dp.toPx())

                        drawCircle(
                            color = GoldPrimary.copy(alpha = 0.7f),
                            radius = minOf(w, h) / 2f - 2.dp.toPx(),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Controle de Zoom acessível
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ZoomIn,
                        contentDescription = "Zoom",
                        tint = GoldLight,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Slider(
                        value = zoom,
                        onValueChange = { newZoom ->
                            val clamped = clampPan(panX, panY, newZoom, viewportPx)
                            zoom = newZoom
                            panX = clamped.first
                            panY = clamped.second
                        },
                        valueRange = 1f..4f,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("slider_cropper_zoom"),
                        colors = SliderDefaults.colors(
                            thumbColor = GoldPrimary,
                            activeTrackColor = GoldPrimary,
                            inactiveTrackColor = DarkSurfaceVariant
                        )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = String.format("%.1fx", zoom),
                        color = GoldLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "Proporção 1:1 fixa para foto de perfil",
                    color = TextMuted,
                    fontSize = 10.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isSaving) return@Button
                    isSaving = true
                    scope.launch {
                        val saved = ImageUtils.cropAndSaveProfileImage(
                            context = context,
                            sourceBitmap = sourceBitmap,
                            panX = panX,
                            panY = panY,
                            zoom = zoom,
                            viewportSizePx = if (viewportPx > 0f) viewportPx else 300f
                        )
                        isSaving = false
                        onCropped(saved)
                    }
                },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DarkBg),
                modifier = Modifier.testTag("btn_confirm_crop_profile_image")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = DarkBg, strokeWidth = 2.dp)
                } else {
                    Text("Aplicar Recorte", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text("Cancelar", color = TextSecondary)
            }
        },
        containerColor = DarkSurfaceElevated
    )
}
