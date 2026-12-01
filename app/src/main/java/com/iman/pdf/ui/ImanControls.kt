package com.iman.pdf.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.iman.pdf.ui.theme.BrandBlue
import com.iman.pdf.ui.theme.BrandBlueDeep

/** The brand gradient used on the main action of a panel. */
internal val brandBrush: Brush
    get() = Brush.linearGradient(listOf(BrandBlue, BrandBlueDeep))

/**
 * The slider used by the annotation panel and Color Studio.
 *
 * With a [gradient] the whole track shows it (opacity, brightness). Without one the track
 * is filled with the brand colour up to the thumb.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ImanSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    gradient: List<Color>? = null,
    checkered: Boolean = false
) {
    val empty = MaterialTheme.colorScheme.outline
    val span = valueRange.endInclusive - valueRange.start
    val fraction = if (span <= 0f) 0f else ((value - valueRange.start) / span).coerceIn(0f, 1f)
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.semantics { contentDescription = label },
        valueRange = valueRange,
        thumb = {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .shadow(4.dp, CircleShape)
                    .background(Color.White, CircleShape)
                    .padding(5.dp)
                    .background(BrandBlue, CircleShape)
            )
        },
        track = {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .border(1.dp, empty.copy(alpha = 0.6f), CircleShape)
            ) {
                val radius = CornerRadius(size.height / 2f)
                val shape = Path().apply {
                    addRoundRect(RoundRect(0f, 0f, size.width, size.height, radius))
                }
                clipPath(shape) {
                    if (checkered) drawCheckers()
                    if (gradient != null) {
                        drawRect(Brush.horizontalGradient(gradient))
                    } else {
                        drawRect(empty)
                        drawRect(
                            brush = Brush.horizontalGradient(listOf(BrandBlueDeep, BrandBlue)),
                            size = Size(size.width * fraction, size.height)
                        )
                    }
                }
            }
        }
    )
}

private fun DrawScope.drawCheckers() {
    val cell = size.height / 2f
    if (cell <= 0f) return
    drawRect(Color(0xFFDDDDDD))
    var column = 0
    while (column * cell < size.width) {
        drawRect(
            color = Color(0xFF8A8A8A),
            topLeft = Offset(column * cell, if (column % 2 == 0) 0f else cell),
            size = Size(cell, cell)
        )
        column++
    }
}
