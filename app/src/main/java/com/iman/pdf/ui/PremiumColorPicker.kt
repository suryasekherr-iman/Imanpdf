package com.iman.pdf.ui

import android.content.Context
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private val wheelColors = listOf(
    Color.Red, Color(0xFFFF9800), Color.Yellow, Color.Green,
    Color.Cyan, Color.Blue, Color(0xFF8B00FF), Color.Magenta, Color.Red
)

@Composable
internal fun PremiumColorPickerDialog(
    initialColor: Int,
    initialOpacity: Float = 1f,
    onDismiss: () -> Unit,
    onApply: (Int, Float) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("iman_color_engine", Context.MODE_PRIVATE) }
    var selected by remember(initialColor) { mutableIntStateOf(initialColor or (0xFF shl 24)) }
    var opacity by remember(initialOpacity) { mutableFloatStateOf(initialOpacity.coerceIn(0.05f, 1f)) }
    val startHsl = remember(initialColor) { rgbToHsl(initialColor) }
    var hue by remember(initialColor) { mutableFloatStateOf(startHsl.first) }
    var saturation by remember(initialColor) { mutableFloatStateOf(startHsl.second) }
    var lightness by remember(initialColor) { mutableFloatStateOf(startHsl.third) }
    var hex by remember(initialColor) { mutableStateOf("%06X".format(0xFFFFFF and initialColor)) }
    var hText by remember(initialColor) { mutableStateOf(hue.toInt().toString()) }
    var sText by remember(initialColor) { mutableStateOf((saturation * 100).toInt().toString()) }
    var lText by remember(initialColor) { mutableStateOf((lightness * 100).toInt().toString()) }
    var rText by remember(initialColor) { mutableStateOf(AndroidColor.red(initialColor).toString()) }
    var gText by remember(initialColor) { mutableStateOf(AndroidColor.green(initialColor).toString()) }
    var bText by remember(initialColor) { mutableStateOf(AndroidColor.blue(initialColor).toString()) }
    var recent by remember {
        mutableStateOf(readColors(prefs.getString("recent", "").orEmpty()).take(12))
    }
    var favorites by remember {
        mutableStateOf(readColors(prefs.getString("favorites", "").orEmpty()).take(24))
    }

    fun setColor(value: Int) {
        selected = value or (0xFF shl 24)
        val hsl = rgbToHsl(selected)
        hue = hsl.first
        saturation = hsl.second
        lightness = hsl.third
        hex = "%06X".format(0xFFFFFF and selected)
        hText = hue.toInt().toString()
        sText = (saturation * 100).toInt().toString()
        lText = (lightness * 100).toInt().toString()
        rText = AndroidColor.red(selected).toString()
        gText = AndroidColor.green(selected).toString()
        bText = AndroidColor.blue(selected).toString()
    }

    fun applyRgb() {
        val r = rText.toIntOrNull() ?: return
        val g = gText.toIntOrNull() ?: return
        val b = bText.toIntOrNull() ?: return
        setColor(AndroidColor.rgb(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255)))
    }

    fun applyHsl() {
        val h = hText.toFloatOrNull() ?: return
        val s = sText.toFloatOrNull() ?: return
        val l = lText.toFloatOrNull() ?: return
        setColor(hslToColor(h.coerceIn(0f, 360f), (s / 100f).coerceIn(0f, 1f), (l / 100f).coerceIn(0f, 1f)))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RectangleShape,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Color Studio", style = MaterialTheme.typography.headlineSmall)
                    TextButton(onClick = onDismiss) { Text("✕ Close") }
                }
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp))
                            .background(Color(selected))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                    )
                    Column(modifier = Modifier.padding(start = 12.dp)) {
                        Text("#$hex", style = MaterialTheme.typography.titleMedium)
                        Text("Live color preview", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    Canvas(
                        modifier = Modifier.size(224.dp).pointerInput(Unit) {
                            fun updateWheel(point: Offset) {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val dx = point.x - cx
                                val dy = point.y - cy
                                val radius = minOf(cx, cy)
                                val distance = sqrt(dx * dx + dy * dy).coerceAtMost(radius)
                                val newHue = ((atan2(dy, dx) * 180f / PI.toFloat()) + 360f) % 360f
                                val newSat = (distance / radius).coerceIn(0f, 1f)
                                setColor(AndroidColor.HSVToColor(floatArrayOf(newHue, newSat, 1f)))
                            }
                            detectTapGestures(onTap = ::updateWheel)
                        }.pointerInput(Unit) {
                            fun updateWheel(point: Offset) {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val dx = point.x - cx
                                val dy = point.y - cy
                                val radius = minOf(cx, cy)
                                val distance = sqrt(dx * dx + dy * dy).coerceAtMost(radius)
                                val newHue = ((atan2(dy, dx) * 180f / PI.toFloat()) + 360f) % 360f
                                val newSat = (distance / radius).coerceIn(0f, 1f)
                                setColor(AndroidColor.HSVToColor(floatArrayOf(newHue, newSat, 1f)))
                            }
                            detectDragGestures(
                                onDragStart = ::updateWheel,
                                onDrag = { change, _ ->
                                    change.consume()
                                    updateWheel(change.position)
                                }
                            )
                        }
                    ) {
                        val radius = size.minDimension / 2f
                        drawCircle(Brush.sweepGradient(wheelColors), radius = radius)
                        drawCircle(
                            Brush.radialGradient(
                                colors = listOf(Color.White, Color.Transparent),
                                center = center,
                                radius = radius
                            ),
                            radius = radius
                        )
                        val hsv = rgbToHsv(selected)
                        val angle = hsv.first * PI.toFloat() / 180f
                        val markerRadius = hsv.second * radius
                        val marker = Offset(
                            center.x + cos(angle) * markerRadius,
                            center.y + sin(angle) * markerRadius
                        )
                        drawCircle(Color.White, radius = 10.dp.toPx(), center = marker)
                        drawCircle(Color.Black.copy(alpha = 0.75f), radius = 10.dp.toPx(), center = marker, style = Stroke(2.dp.toPx()))
                    }
                }

                Text("HEX", style = MaterialTheme.typography.labelMedium)
                OutlinedTextField(
                    value = hex,
                    onValueChange = { value ->
                        val cleaned = value.filter { it.isDigit() || it.lowercaseChar() in 'a'..'f' }.take(6).uppercase()
                        hex = cleaned
                        if (cleaned.length == 6) cleaned.toLongOrNull(16)?.let { setColor((0xFF000000L or it).toInt()) }
                    },
                    prefix = { Text("#") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("HSL values", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HslField("H°", hText, { hText = it.filter(Char::isDigit).take(3) }, Modifier.weight(1f))
                    HslField("S%", sText, { sText = it.filter(Char::isDigit).take(3) }, Modifier.weight(1f))
                    HslField("L%", lText, { lText = it.filter(Char::isDigit).take(3) }, Modifier.weight(1f))
                    TextButton(onClick = { applyHsl() }) { Text("Set") }
                }

                Text("RGB values", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HslField("R", rText, { rText = it.filter(Char::isDigit).take(3) }, Modifier.weight(1f))
                    HslField("G", gText, { gText = it.filter(Char::isDigit).take(3) }, Modifier.weight(1f))
                    HslField("B", bText, { bText = it.filter(Char::isDigit).take(3) }, Modifier.weight(1f))
                    TextButton(onClick = { applyRgb() }) { Text("Set") }
                }

                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Opacity", style = MaterialTheme.typography.labelMedium)
                    Text("${(opacity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                }
                Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0.05f..1f)
                Box(
                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(Modifier.fillMaxWidth(opacity).height(10.dp).clip(CircleShape).background(Color(selected)))
                }

                Text("Recent colors", style = MaterialTheme.typography.labelMedium)
                ColorSwatches(recent, selected) { setColor(it) }
                Text("Favorite colors", style = MaterialTheme.typography.labelMedium)
                ColorSwatches(favorites, selected) { setColor(it) }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    TextButton(onClick = {
                        favorites = (favorites + selected).distinct().takeLast(24)
                        prefs.edit().putString("favorites", favorites.joinToString(",")).apply()
                    }) { Text(if (selected in favorites) "Saved favorite" else "☆ Save favorite") }
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = {
                        favorites = favorites - selected
                        prefs.edit().putString("favorites", favorites.joinToString(",")).apply()
                    }, enabled = selected in favorites) { Text("Remove") }
                }
            }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Close")
                    }
                    Button(
                        onClick = {
                            recent = (listOf(selected) + recent.filter { it != selected }).take(12)
                            prefs.edit().putString("recent", recent.joinToString(",")).apply()
                            onApply(selected, opacity)
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("✓ Apply") }
                }
            }
        }
    }
}

@Composable
private fun HslField(label: String, value: String, onValue: (String) -> Unit, modifier: Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
    )
}

@Composable
private fun ColorSwatches(colors: List<Int>, selected: Int, onSelect: (Int) -> Unit) {
    if (colors.isEmpty()) {
        Text("No colors yet", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            colors.chunked(6).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    row.forEach { color ->
                        Box(
                            modifier = Modifier.size(30.dp).clip(CircleShape)
                                .background(Color(color))
                                .border(
                                    if (selected == color) 3.dp else 1.dp,
                                    if (selected == color) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    CircleShape
                                )
                                .clickable { onSelect(color) }
                        )
                    }
                }
            }
        }
    }
}

private fun readColors(raw: String): List<Int> =
    raw.split(",").mapNotNull { it.toIntOrNull() }.distinct()

private fun rgbToHsv(color: Int): Pair<Float, Float> {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(color, hsv)
    return hsv[0] to hsv[1]
}

private fun rgbToHsl(color: Int): Triple<Float, Float, Float> {
    val r = AndroidColor.red(color) / 255f
    val g = AndroidColor.green(color) / 255f
    val b = AndroidColor.blue(color) / 255f
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val light = (max + min) / 2f
    val hue = when {
        delta == 0f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }
    val sat = if (delta == 0f) 0f else delta / (1f - kotlin.math.abs(2f * light - 1f))
    return Triple(hue, sat, light)
}

private fun hslToColor(h: Float, s: Float, l: Float): Int {
    val c = (1f - kotlin.math.abs(2f * l - 1f)) * s
    val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
    val m = l - c / 2f
    val (r, g, b) = when (h) {
        in 0f..<60f -> Triple(c, x, 0f)
        in 60f..<120f -> Triple(x, c, 0f)
        in 120f..<180f -> Triple(0f, c, x)
        in 180f..<240f -> Triple(0f, x, c)
        in 240f..<300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return AndroidColor.rgb(
        ((r + m) * 255f).toInt().coerceIn(0, 255),
        ((g + m) * 255f).toInt().coerceIn(0, 255),
        ((b + m) * 255f).toInt().coerceIn(0, 255)
    )
}
