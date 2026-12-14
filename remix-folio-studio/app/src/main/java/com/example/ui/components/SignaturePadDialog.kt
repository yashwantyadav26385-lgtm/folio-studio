package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

@Composable
fun SignaturePadDialog(
    onDismiss: () -> Unit,
    onConfirmBitmap: (Bitmap) -> Unit
) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(IntSize(600, 260)) }
    val inkOptions = remember {
        listOf(
            Color(0xFF18181B),
            Color(0xFF1D4ED8),
            Color(0xFFD9381E)
        )
    }
    var selectedColorIndex by remember { mutableIntStateOf(0) }
    val activeColor = inkOptions[selectedColorIndex]

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Draw Signature") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Sign with your finger below. It will be placed onto the current PDF page.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    color = Color.White,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("signature_canvas")
                                .onSizeChanged { canvasSize = it }
                                .pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragStart = { offset ->
                                            currentStroke = listOf(offset)
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            currentStroke = currentStroke + change.position
                                        },
                                        onDragEnd = {
                                            if (currentStroke.size > 1) {
                                                strokes.add(currentStroke)
                                            }
                                            currentStroke = emptyList()
                                        },
                                        onDragCancel = {
                                            currentStroke = emptyList()
                                        }
                                    )
                                }
                        ) {
                            // Subtle baseline guide
                            val baseY = size.height * 0.78f
                            drawLine(
                                color = Color(0xFFE5DFD5),
                                start = Offset(24f, baseY),
                                end = Offset(size.width - 24f, baseY),
                                strokeWidth = 2f
                            )

                            val allToDraw = strokes + if (currentStroke.size > 1) listOf(currentStroke) else emptyList()
                            for (pts in allToDraw) {
                                val path = Path()
                                path.moveTo(pts.first().x, pts.first().y)
                                for (i in 1 until pts.size) {
                                    path.lineTo(pts[i].x, pts[i].y)
                                }
                                drawPath(
                                    path = path,
                                    color = activeColor,
                                    style = Stroke(
                                        width = 7f,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        inkOptions.forEachIndexed { idx, color ->
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (idx == selectedColorIndex) 3.dp else 1.dp,
                                        color = if (idx == selectedColorIndex) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            Color.LightGray
                                        },
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColorIndex = idx }
                            )
                        }
                    }
                    TextButton(
                        onClick = {
                            strokes.clear()
                            currentStroke = emptyList()
                        }
                    ) {
                        Text("Clear")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val bmp = renderSignatureBitmap(
                        strokes = strokes.toList(),
                        srcW = canvasSize.width.coerceAtLeast(300),
                        srcH = canvasSize.height.coerceAtLeast(150),
                        colorArgb = activeColor.toArgb()
                    )
                    onConfirmBitmap(bmp)
                },
                enabled = strokes.isNotEmpty(),
                modifier = Modifier.testTag("signature_confirm_button")
            ) {
                Text("Place Signature")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun renderSignatureBitmap(
    strokes: List<List<Offset>>,
    srcW: Int,
    srcH: Int,
    colorArgb: Int
): Bitmap {
    val outW = 720
    val outH = (outW.toFloat() * srcH / srcW).toInt().coerceIn(220, 480)
    val scaleX = outW.toFloat() / srcW.toFloat()
    val scaleY = outH.toFloat() / srcH.toFloat()
    val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = colorArgb
        style = AndroidPaint.Style.STROKE
        strokeWidth = 9f
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
    }
    for (pts in strokes) {
        if (pts.size < 2) continue
        val p = AndroidPath()
        p.moveTo(pts.first().x * scaleX, pts.first().y * scaleY)
        for (i in 1 until pts.size) {
            p.lineTo(pts[i].x * scaleX, pts[i].y * scaleY)
        }
        canvas.drawPath(p, paint)
    }
    return bmp
}
