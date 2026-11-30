package com.iman.pdf.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material.icons.outlined.Highlight
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.StrikethroughS
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import kotlin.math.roundToInt

private val markColors = listOf(
    0xFFFFEB3B.toInt(), 0xFF69D923.toInt(), 0xFF28D4E8.toInt(),
    0xFFF47B9B.toInt(), 0xFFFF7900.toInt(), 0xFFE53935.toInt()
)

/**
 * A floating menu above the point (x, y) of the page. When there is no room above, it is
 * shown [below] pixels under that point.
 */
@Composable
internal fun FloatingMarkMenu(x: Float, y: Float, below: Float, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val gap = with(density) { 10.dp.roundToPx() }
    val topLimit = with(density) { 88.dp.roundToPx() }
    Box(modifier = Modifier.offset { IntOffset(x.roundToInt(), y.roundToInt()) }.size(0.dp)) {
        Popup(
            popupPositionProvider = object : PopupPositionProvider {
                override fun calculatePosition(
                    anchorBounds: IntRect,
                    windowSize: IntSize,
                    layoutDirection: LayoutDirection,
                    popupContentSize: IntSize
                ): IntOffset {
                    val maxX = (windowSize.width - popupContentSize.width - gap).coerceAtLeast(gap)
                    val maxY = (windowSize.height - popupContentSize.height - gap).coerceAtLeast(topLimit)
                    val left = (anchorBounds.left - popupContentSize.width / 2).coerceIn(gap, maxX)
                    var top = anchorBounds.top - popupContentSize.height - gap
                    if (top < topLimit) top = anchorBounds.top + below.roundToInt()
                    return IntOffset(left, top.coerceIn(topLimit, maxY))
                }
            }
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shadowElevation = 8.dp
            ) {
                Box(modifier = Modifier.padding(6.dp)) { content() }
            }
        }
    }
}

@Composable
internal fun SelectionMenu(
    color: Int,
    opacity: Float,
    onColorStyle: (Int, Float) -> Unit,
    onMark: (Int) -> Unit,
    onCopy: () -> Unit
) {
    var pickerOpen by remember { mutableStateOf(false) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row {
            MenuAction(Icons.Outlined.Highlight, "Highlight") { onMark(0) }
            MenuAction(Icons.Outlined.FormatUnderlined, "Underline") { onMark(1) }
            MenuAction(Icons.Outlined.StrikethroughS, "Strike") { onMark(2) }
            MenuAction(Icons.Outlined.ContentCopy, "Copy", onCopy)
        }
        Text(
            "Color Studio",
            modifier = Modifier.clickable { pickerOpen = true }.padding(horizontal = 12.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
    if (pickerOpen) {
        PremiumColorPickerDialog(
            initialColor = color,
            initialOpacity = opacity,
            onDismiss = { pickerOpen = false },
            onApply = { selectedColor, selectedOpacity ->
                onColorStyle(selectedColor, selectedOpacity)
                pickerOpen = false
            }
        )
    }
}

@Composable
internal fun ExistingMarkMenu(
    kind: Int,
    color: Int,
    opacity: Float,
    hasNote: Boolean,
    onColor: (Int) -> Unit,
    onOpacity: (Float) -> Unit,
    onNote: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    var pickerOpen by remember { mutableStateOf(false) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            markColors.forEach { argb ->
                Box(
                    modifier = Modifier.size(30.dp).clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (color == argb) 3.dp else 1.dp,
                            color = if (color == argb) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                        .clickable { onColor(argb) }
                )
            }
        }
        if (kind == 0) {
            Row {
                listOf(0.25f, 0.5f, 0.75f, 1f).forEach { value ->
                    val chosen = kotlin.math.abs(opacity - value) < 0.05f
                    Text(
                        text = "${(value * 100).toInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (chosen) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable { onOpacity(value) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
        Row {
            MenuAction(Icons.Outlined.StickyNote2, if (hasNote) "Edit comment" else "Comment", onNote)
            MenuAction(Icons.Outlined.ContentCopy, "Copy", onCopy)
            MenuAction(Icons.Outlined.Delete, "Delete", onDelete)
        }
        Text(
            "More colors",
            modifier = Modifier.clickable { pickerOpen = true }.padding(horizontal = 12.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
    if (pickerOpen) {
        PremiumColorPickerDialog(
            initialColor = color,
            initialOpacity = opacity,
            onDismiss = { pickerOpen = false },
            onApply = { selectedColor, selectedOpacity ->
                onColor(selectedColor)
                onOpacity(selectedOpacity)
                pickerOpen = false
            }
        )
    }
}

@Composable
private fun MenuAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(22.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}
