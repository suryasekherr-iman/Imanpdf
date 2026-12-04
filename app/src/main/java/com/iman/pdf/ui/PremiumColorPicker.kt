package com.iman.pdf.ui

import android.content.Context
import android.view.WindowManager
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// Hues in equal 60 degree steps, so each point of the wheel shows the colour it picks.
private val wheelColors = listOf(
    Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
)

/**
 * The colour being edited. [argb] is always opaque. The HSV and HSL forms are kept beside
 * it, so that a hue is not lost when the colour passes through black, white or grey.
 */
@Stable
private class StudioColor(start: Int) {
    var argb by mutableIntStateOf(start or (0xFF shl 24))
        private set
    var hsv by mutableStateOf(rgbToHsv(argb))
        private set
    var hsl by mutableStateOf(rgbToHsl(argb))
        private set

    fun setRgb(value: Int) {
        argb = value or (0xFF shl 24)
        hsv = rgbToHsv(argb)
        hsl = rgbToHsl(argb)
    }

    fun setHsv(hue: Float, saturation: Float, value: Float) {
        argb = AndroidColor.HSVToColor(floatArrayOf(hue, saturation, value))
        hsv = Triple(hue, saturation, value)
        hsl = rgbToHsl(argb)
    }

    fun setHsl(hue: Float, saturation: Float, lightness: Float) {
        argb = hslToColor(hue, saturation, lightness)
        hsl = Triple(hue, saturation, lightness)
        hsv = rgbToHsv(argb)
    }
}

@Composable
internal fun PremiumColorPickerDialog(
    initialColor: Int,
    initialOpacity: Float = 1f,
    onDismiss: () -> Unit,
    onApply: (Int, Float) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("iman_color_engine", Context.MODE_PRIVATE) }
    val color = remember(initialColor) { StudioColor(initialColor) }
    var opacity by remember(initialOpacity) {
        mutableFloatStateOf(initialOpacity.coerceIn(0.05f, 1f))
    }
    var recent by remember {
        mutableStateOf(readColors(prefs.getString("recent", "").orEmpty()).take(12))
    }
    var favorites by remember {
        mutableStateOf(readColors(prefs.getString("favorites", "").orEmpty()).take(24))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            // Let the full-screen editor own system-bar and IME insets explicitly.
            // Without this, some Android versions constrain the dialog window before
            // the safe-drawing footer is measured, clipping the action row.
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        DisposableEffect(dialogView) {
            // Configure the platform Dialog window once. Re-applying setLayout from SideEffect
            // on every color/slider recomposition repeatedly forces a window relayout and can
            // make the pinned footer jump or become clipped during editing.
            val window = (dialogView.parent as? DialogWindowProvider)?.window
            window?.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT
            )
            window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            onDispose { }
        }
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RectangleShape,
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .imePadding()
            ) {
                StudioHeader(
                    favorite = color.argb in favorites,
                    onClose = onDismiss,
                    onFavorite = {
                        favorites = if (color.argb in favorites) {
                            favorites - color.argb
                        } else {
                            (favorites + color.argb).takeLast(24)
                        }
                        prefs.edit().putString("favorites", favorites.joinToString(",")).apply()
                    }
                )
                // Only the editor body scrolls. Actions are a separate, measured footer,
                // so they cannot be clipped by the scroll container or covered by content.
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    HexRow(color, initialColor)
                    ColorWheel(color)
                    BrightnessRow(color)
                    OpacityRow(color.argb, opacity) { opacity = it }
                    ValueBoxes(color, opacity) { opacity = it }
                    SwatchGrid("Recent Colors", "Applied colors appear here", recent, color.argb) {
                        color.setRgb(it)
                    }
                    SwatchGrid("Favorites", "Tap the star to save a color", favorites, color.argb) {
                        color.setRgb(it)
                    }
                }
                StudioActions(
                    modifier = Modifier.fillMaxWidth(),
                    onCancel = onDismiss,
                    onApply = {
                        recent = (listOf(color.argb) + recent.filter { it != color.argb }).take(12)
                        prefs.edit().putString("recent", recent.joinToString(",")).apply()
                        onApply(color.argb, opacity)
                    }
                )
            }
        }
    }
}

@Composable
private fun StudioHeader(favorite: Boolean, onClose: () -> Unit, onFavorite: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onClose) {
            Icon(Icons.Filled.Close, contentDescription = "Close")
        }
        Text(
            "Color Studio",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )
        IconButton(onClick = onFavorite) {
            Icon(
                if (favorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                contentDescription = if (favorite) "Remove from favorites" else "Save to favorites",
                tint = if (favorite) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

/** The old and new colour side by side, and the editable hex code. */
@Composable
private fun HexRow(color: StudioColor, initialColor: Int) {
    val argb = color.argb
    var text by remember(argb) { mutableStateOf("%06X".format(0xFFFFFF and argb)) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier
                .size(width = 56.dp, height = 36.dp)
                .clip(CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 28.dp, height = 36.dp)
                    .background(Color(initialColor or (0xFF shl 24)))
                    .clickable { color.setRgb(initialColor) }
                    .semantics { contentDescription = "Previous color" }
            )
            Box(modifier = Modifier.size(width = 28.dp, height = 36.dp).background(Color(argb)))
        }
        Text(
            "#",
            modifier = Modifier.padding(start = 18.dp, end = 10.dp),
            style = MaterialTheme.typography.titleMedium
        )
        StudioField(
            value = text,
            label = "Hex color",
            keyboard = KeyboardOptions(
                keyboardType = KeyboardType.Ascii,
                capitalization = KeyboardCapitalization.Characters,
                autoCorrectEnabled = false
            ),
            onValueChange = { typed ->
                val clean = typed.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }.take(6)
                text = clean
                if (clean.length == 6) color.setRgb(clean.toInt(16))
            },
            modifier = Modifier
                .width(116.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                .padding(vertical = 8.dp)
        )
    }
}

@Composable
private fun StudioField(
    value: String,
    label: String,
    keyboard: KeyboardOptions,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.semantics { contentDescription = label },
        singleLine = true,
        keyboardOptions = keyboard,
        textStyle = MaterialTheme.typography.titleMedium.merge(
            TextStyle(color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center)
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary)
    )
}

/** Hue runs around the wheel and saturation grows from the centre outwards. */
@Composable
private fun ColorWheel(color: StudioColor) {
    val current by rememberUpdatedState(color)
    Canvas(
        modifier = Modifier
            .widthIn(max = 260.dp)
            .fillMaxWidth()
            .aspectRatio(1f)
            .semantics { contentDescription = "Color wheel" }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val middle = Offset(size.width / 2f, size.height / 2f)
                    val radius = min(middle.x, middle.y)
                    val start = down.position - middle
                    // Touches in the empty corners are left for scrolling.
                    if (sqrt(start.x * start.x + start.y * start.y) > radius) {
                        return@awaitEachGesture
                    }
                    fun pick(point: Offset) {
                        val dx = point.x - middle.x
                        val dy = point.y - middle.y
                        val hue = ((atan2(dy, dx) * 180f / PI.toFloat()) + 360f) % 360f
                        val saturation = (sqrt(dx * dx + dy * dy) / radius).coerceIn(0f, 1f)
                        // Picking from a nearly black colour restores full brightness.
                        val value = current.hsv.third.let { if (it < 0.15f) 1f else it }
                        current.setHsv(hue, saturation, value)
                    }
                    down.consume()
                    pick(down.position)
                    drag(down.id) { change ->
                        pick(change.position)
                        change.consume()
                    }
                }
            }
    ) {
        val radius = size.minDimension / 2f
        drawCircle(Brush.sweepGradient(wheelColors), radius = radius)
        drawCircle(
            Brush.radialGradient(
                colors = listOf(Color.White, Color.White.copy(alpha = 0f)),
                center = center,
                radius = radius
            ),
            radius = radius
        )
        val angle = color.hsv.first * PI.toFloat() / 180f
        val distance = color.hsv.second * radius
        val marker = Offset(
            center.x + cos(angle) * distance,
            center.y + sin(angle) * distance
        )
        drawCircle(Color.Black.copy(alpha = 0.35f), radius = 15.dp.toPx(), center = marker)
        drawCircle(Color.White, radius = 13.dp.toPx(), center = marker)
        drawCircle(Color(color.argb), radius = 9.dp.toPx(), center = marker)
        drawCircle(
            Color.Black.copy(alpha = 0.2f),
            radius = 9.dp.toPx(),
            center = marker,
            style = Stroke(1.dp.toPx())
        )
    }
}

@Composable
private fun BrightnessRow(color: StudioColor) {
    val (hue, saturation, value) = color.hsv
    val full = Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, 1f)))
    LabelledSlider(
        title = "Brightness",
        percent = (value * 100).roundToInt(),
        value = value,
        range = 0f..1f,
        gradient = listOf(Color.Black, full),
        checkered = false
    ) { color.setHsv(hue, saturation, it) }
}

@Composable
private fun OpacityRow(argb: Int, opacity: Float, onChange: (Float) -> Unit) {
    LabelledSlider(
        title = "Opacity",
        percent = (opacity * 100).roundToInt(),
        value = opacity,
        range = 0.05f..1f,
        gradient = listOf(Color(argb).copy(alpha = 0.05f), Color(argb)),
        checkered = true,
        onChange = onChange
    )
}

@Composable
private fun LabelledSlider(
    title: String,
    percent: Int,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    gradient: List<Color>,
    checkered: Boolean,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            ImanSlider(
                label = title,
                value = value,
                onValueChange = onChange,
                valueRange = range,
                modifier = Modifier.weight(1f),
                gradient = gradient,
                checkered = checkered
            )
            Text(
                "$percent%",
                modifier = Modifier.width(52.dp),
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.End,
                maxLines = 1
            )
        }
    }
}

/** H S L A or R G B A boxes; the arrows switch between the two. */
@Composable
private fun ValueBoxes(color: StudioColor, opacity: Float, onOpacity: (Float) -> Unit) {
    var rgb by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { rgb = !rgb }, modifier = Modifier.size(32.dp)) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Switch format")
        }
        if (rgb) {
            val argb = color.argb
            val r = AndroidColor.red(argb)
            val g = AndroidColor.green(argb)
            val b = AndroidColor.blue(argb)
            NumberBox("R", r, 0, 255, Modifier.weight(1f)) {
                color.setRgb(AndroidColor.rgb(it, g, b))
            }
            NumberBox("G", g, 0, 255, Modifier.weight(1f)) {
                color.setRgb(AndroidColor.rgb(r, it, b))
            }
            NumberBox("B", b, 0, 255, Modifier.weight(1f)) {
                color.setRgb(AndroidColor.rgb(r, g, it))
            }
        } else {
            val (h, s, l) = color.hsl
            NumberBox("H", h.roundToInt(), 0, 360, Modifier.weight(1f)) {
                color.setHsl(it.toFloat(), s, l)
            }
            NumberBox("S", (s * 100).roundToInt(), 0, 100, Modifier.weight(1f)) {
                color.setHsl(h, it / 100f, l)
            }
            NumberBox("L", (l * 100).roundToInt(), 0, 100, Modifier.weight(1f)) {
                color.setHsl(h, s, it / 100f)
            }
        }
        NumberBox("A", (opacity * 100).roundToInt(), 5, 100, Modifier.weight(1f)) {
            onOpacity(it / 100f)
        }
        IconButton(onClick = { rgb = !rgb }, modifier = Modifier.size(32.dp)) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Switch format")
        }
    }
}

@Composable
private fun NumberBox(
    label: String,
    value: Int,
    lowest: Int,
    highest: Int,
    modifier: Modifier,
    onValue: (Int) -> Unit
) {
    var text by remember(label, value) { mutableStateOf(value.toString()) }
    Column(
        modifier = modifier
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StudioField(
            value = text,
            label = label,
            keyboard = KeyboardOptions(keyboardType = KeyboardType.Number),
            onValueChange = { typed ->
                val digits = typed.filter { it.isDigit() }.take(3)
                val number = digits.toIntOrNull()
                text = if (number != null && number > highest) highest.toString() else digits
                // A number below the minimum may still be half typed, so it is not applied.
                if (number != null && number >= lowest) onValue(min(number, highest))
            },
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { if (!it.isFocused) text = value.toString() }
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SwatchGrid(
    title: String,
    emptyText: String,
    colors: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (colors.isEmpty()) {
            Text(
                emptyText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        colors.chunked(6).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { argb ->
                    val shape = RoundedCornerShape(8.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(shape)
                            .background(Color(argb))
                            .border(
                                if (selected == argb) 3.dp else 1.dp,
                                if (selected == argb) MaterialTheme.colorScheme.onBackground
                                else MaterialTheme.colorScheme.outline,
                                shape
                            )
                            .clickable { onSelect(argb) }
                            .semantics {
                                contentDescription = "Color " + "%06X".format(0xFFFFFF and argb)
                            }
                    )
                }
                repeat(6 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun StudioActions(
    modifier: Modifier = Modifier,
    onCancel: () -> Unit,
    onApply: () -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            onClick = onCancel,
            modifier = Modifier.weight(1f).height(50.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("Cancel", style = MaterialTheme.typography.titleSmall)
            }
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .height(50.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(brandBrush)
                .clickable(role = Role.Button, onClick = onApply),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White)
            Text(
                "Apply",
                modifier = Modifier.padding(start = 8.dp),
                style = MaterialTheme.typography.titleSmall,
                color = Color.White
            )
        }
    }
}

private fun readColors(raw: String): List<Int> =
    raw.split(",").mapNotNull { it.toIntOrNull() }.distinct()

private fun rgbToHsv(color: Int): Triple<Float, Float, Float> {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(color, hsv)
    return Triple(hsv[0], hsv[1], hsv[2])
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
    return Triple(hue, sat.coerceIn(0f, 1f), light)
}

private fun hslToColor(h: Float, s: Float, l: Float): Int {
    val c = (1f - kotlin.math.abs(2f * l - 1f)) * s
    val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
    val m = l - c / 2f
    val (r, g, b) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return AndroidColor.rgb(
        ((r + m) * 255f).roundToInt().coerceIn(0, 255),
        ((g + m) * 255f).roundToInt().coerceIn(0, 255),
        ((b + m) * 255f).roundToInt().coerceIn(0, 255)
    )
}
