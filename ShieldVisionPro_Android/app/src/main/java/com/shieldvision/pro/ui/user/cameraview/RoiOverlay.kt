package com.shieldvision.pro.ui.user.cameraview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.shieldvision.pro.ui.theme.AccentCyan
import com.shieldvision.pro.ui.theme.AccentLime

// roi is normalized [x1,y1,x2,y2] in 0..1
@Composable
fun RoiOverlay(
    modifier: Modifier = Modifier,
    drawMode: Boolean,
    existingRoi: List<Float>?,
    modelType: String,
    onRoiDrawn: (List<Float>) -> Unit
) {
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragCurrent by remember { mutableStateOf<Offset?>(null) }
    val textMeasurer = rememberTextMeasurer()

    val roiColor = if (modelType == "intrusion") AccentCyan else AccentLime

    Canvas(
        modifier = modifier.then(
            if (drawMode) Modifier.pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset -> dragStart = offset; dragCurrent = offset },
                    onDrag      = { _, dragAmount -> dragCurrent = dragCurrent?.plus(dragAmount) },
                    onDragEnd   = {
                        val start = dragStart
                        val end   = dragCurrent
                        if (start != null && end != null) {
                            val w = size.width.toFloat()
                            val h = size.height.toFloat()
                            if (kotlin.math.abs(end.x - start.x) > 20 && kotlin.math.abs(end.y - start.y) > 20) {
                                val roi = listOf(
                                    minOf(start.x, end.x) / w,
                                    minOf(start.y, end.y) / h,
                                    maxOf(start.x, end.x) / w,
                                    maxOf(start.y, end.y) / h
                                )
                                onRoiDrawn(roi)
                            }
                        }
                        dragStart   = null
                        dragCurrent = null
                    }
                )
            } else Modifier
        )
    ) {
        val w = size.width
        val h = size.height

        // Draw confirmed ROI
        existingRoi?.let { roi ->
            val x1 = roi[0] * w; val y1 = roi[1] * h
            val x2 = roi[2] * w; val y2 = roi[3] * h
            drawRect(
                color   = roiColor.copy(alpha = 0.08f),
                topLeft = Offset(x1, y1),
                size    = Size(x2 - x1, y2 - y1)
            )
            drawRect(
                color   = roiColor,
                topLeft = Offset(x1, y1),
                size    = Size(x2 - x1, y2 - y1),
                style   = Stroke(width = 2f)
            )
            drawText(
                textMeasurer = textMeasurer,
                text         = "${modelType.uppercase()} ZONE",
                topLeft      = Offset(x1 + 6f, y1 + 4f),
                style        = TextStyle(color = roiColor, fontSize = 10.sp)
            )
        }

        // Draw in-progress drag rect
        val start = dragStart
        val end   = dragCurrent
        if (drawMode && start != null && end != null) {
            val x1 = minOf(start.x, end.x); val y1 = minOf(start.y, end.y)
            val x2 = maxOf(start.x, end.x); val y2 = maxOf(start.y, end.y)
            drawRect(
                color   = AccentCyan.copy(alpha = 0.1f),
                topLeft = Offset(x1, y1),
                size    = Size(x2 - x1, y2 - y1)
            )
            drawRect(
                color   = AccentCyan,
                topLeft = Offset(x1, y1),
                size    = Size(x2 - x1, y2 - y1),
                style   = Stroke(width = 2f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 6f)))
            )
        }
    }
}
