package com.iman.pdf.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LineWeight
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.iman.pdf.annot.AnnotController
import com.iman.pdf.annot.AnnotTool
import kotlin.math.roundToInt

private val palette = listOf(
    0xFF000000, 0xFF0333FF, 0xFF69D923, 0xFFFFC928, 0xFFFF7900, 0xFFE33124,
    0xFFA12C88, 0xFF28D4E8, 0xFF00875A, 0xFFFFEB3B, 0xFFFFC09F, 0xFFF47B9B,
    0xFFE56CF0, 0xFFFFFFFF, 0xFFCCCCCC, 0xFFAAAAAA, 0xFF777777, 0xFF444444
).map { it.toInt() }

private val rainbow = listOf(
    Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
)

/** The settings of the active tool. */
@Composable
internal fun AnnotOptions(annot: AnnotController, onOpenStudio: () -> Unit) {
    val tool = annot.tool
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        toolHint(tool)?.let { HintRow(it) }
        if (tool != AnnotTool.NONE && tool != AnnotTool.ERASE) {
            ColorSection(annot, onOpenStudio)
            OpacityCard(annot)
        }
        when (tool) {
            AnnotTool.DRAW -> ThicknessCard(annot, "Thickness")
            AnnotTool.SIGN -> {
                ThicknessCard(annot, "Signature thickness")
                TextButton(onClick = { annot.needSignature = true }) { Text("Change signature") }
            }
            AnnotTool.TEXT -> {
                BoldRow(annot)
                WeightCard(annot)
                TextSizeCard(annot)
            }
            AnnotTool.NOTE, AnnotTool.DATE -> TextSizeCard(annot)
            else -> Unit
        }
    }
}

private fun toolHint(tool: AnnotTool): String? = when (tool) {
    AnnotTool.NONE -> "Choose a tool above"
    AnnotTool.ERASE -> "Tap a mark to erase it"
    AnnotTool.SIGN -> "Tap on the page to place your signature"
    AnnotTool.CHECK, AnnotTool.CROSS -> "Tap on the page to place the mark"
    AnnotTool.FILL -> "Drag on the PDF to fill a rectangular area"
    else -> null
}

@Composable
private fun HintRow(text: String) {
    Row(
        modifier = Modifier.padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Outlined.Info,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text,
            modifier = Modifier.padding(start = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ColorSection(annot: AnnotController, onOpenStudio: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Outlined.Palette,
                contentDescription = null,
                modifier = Modifier.size(26.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.padding(start = 8.dp).weight(1f)) {
                Text("Color", style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(
                    "#" + "%06X".format(0xFFFFFF and annot.color),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            StudioButton(annot.color, onOpenStudio)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(palette) { argb ->
                    ColorDot(argb, selected = annot.color == argb) { annot.color = argb }
                }
            }
            Box(
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Brush.sweepGradient(rainbow))
                    .clickable(role = Role.Button, onClick = onOpenStudio)
                    .semantics { contentDescription = "More colors" },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White)
            }
        }
    }
}

@Composable
private fun StudioButton(color: Int, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(20.dp).clip(CircleShape).background(Color(color))
                    .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
            )
            Text(
                "Open Color Studio",
                modifier = Modifier.padding(start = 8.dp),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1
            )
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}

@Composable
private fun ColorDot(argb: Int, selected: Boolean, onClick: () -> Unit) {
    val ring = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    Box(
        modifier = Modifier
            .size(40.dp)
            .border(2.5.dp, ring, CircleShape)
            .padding(5.dp)
            .clip(CircleShape)
            .background(Color(argb))
            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f), CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Color " + "%06X".format(0xFFFFFF and argb) }
    )
}

@Composable
private fun OpacityCard(annot: AnnotController) {
    val opacity = annot.opacity.coerceIn(0.05f, 1f)
    val color = Color(annot.color)
    SliderCard(
        icon = Icons.Outlined.Opacity,
        title = "Opacity",
        badge = "${(opacity * 100).roundToInt()}%",
        low = "5%",
        high = "100%",
        value = opacity,
        range = 0.05f..1f,
        onChange = { annot.opacity = it },
        gradient = listOf(color.copy(alpha = 0.05f), color),
        checkered = true
    )
}

@Composable
private fun ThicknessCard(annot: AnnotController, title: String) {
    SliderCard(
        icon = Icons.Outlined.LineWeight,
        title = title,
        badge = "${(annot.strokeWidth * 1000).roundToInt()}",
        low = "2",
        high = "14",
        value = annot.strokeWidth,
        range = 0.002f..0.014f,
        onChange = { annot.strokeWidth = it }
    )
}

@Composable
private fun TextSizeCard(annot: AnnotController) {
    SliderCard(
        icon = Icons.Outlined.FormatSize,
        title = "Text size",
        badge = "${(annot.textSize * 1000).roundToInt()}",
        low = "20",
        high = "70",
        value = annot.textSize,
        range = 0.02f..0.07f,
        onChange = { annot.textSize = it }
    )
}

@Composable
private fun WeightCard(annot: AnnotController) {
    SliderCard(
        icon = Icons.Outlined.LineWeight,
        title = "Weight",
        badge = "${(annot.symbolWeight * 100).roundToInt()}%",
        low = "50%",
        high = "180%",
        value = annot.symbolWeight,
        range = 0.5f..1.8f,
        onChange = { annot.symbolWeight = it }
    )
}

@Composable
private fun BoldRow(annot: AnnotController) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Outlined.FormatBold,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            "Bold",
            modifier = Modifier.padding(start = 8.dp).weight(1f),
            style = MaterialTheme.typography.titleSmall
        )
        Switch(checked = annot.symbolBold, onCheckedChange = { annot.symbolBold = it })
    }
}

@Composable
private fun SliderCard(
    icon: ImageVector,
    title: String,
    badge: String,
    low: String,
    high: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    gradient: List<Color>? = null,
    checkered: Boolean = false
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    title,
                    modifier = Modifier.padding(start = 8.dp).weight(1f),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    badge,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                SliderLimit(low)
                ImanSlider(
                    label = title,
                    value = value,
                    onValueChange = onChange,
                    valueRange = range,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    gradient = gradient,
                    checkered = checkered
                )
                SliderLimit(high)
            }
        }
    }
}

@Composable
private fun SliderLimit(text: String) {
    Text(
        text,
        modifier = Modifier.width(36.dp),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        maxLines = 1
    )
}

/** Clear All, Reset, Apply and Close as four equal buttons. */
@Composable
internal fun AnnotActions(
    onClearAll: () -> Unit,
    onReset: () -> Unit,
    onApply: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ActionButton(Icons.Outlined.Delete, "Clear All", Modifier.weight(1f), onClick = onClearAll)
        ActionButton(Icons.Outlined.Refresh, "Reset", Modifier.weight(1f), onClick = onReset)
        ActionButton(Icons.Filled.Check, "Apply", Modifier.weight(1f), main = true, onClick = onApply)
        ActionButton(Icons.Filled.Close, "Close", Modifier.weight(1f), onClick = onClose)
    }
}

// The icon sits above the label so that no label breaks on a narrow phone.
@Composable
private fun ActionButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier,
    main: Boolean = false,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    val fill = if (main) {
        Modifier.background(brandBrush)
    } else {
        Modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
    }
    val content = if (main) Color.White else MaterialTheme.colorScheme.onSurface
    Column(
        modifier = modifier
            .height(54.dp)
            .clip(shape)
            .then(fill)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = content)
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = content,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
