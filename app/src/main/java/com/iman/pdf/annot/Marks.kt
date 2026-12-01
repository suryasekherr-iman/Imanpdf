package com.iman.pdf.annot

import android.content.SharedPreferences
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.iman.pdf.pdf.TextSelection
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AnnotTool { NONE, HIGHLIGHT, DRAW, FILL, TEXT, NOTE, SIGN, CHECK, CROSS, DATE, UNDERLINE, STRIKE, ERASE }

class SignatureData(
    val strokes: List<List<Pair<Float, Float>>>,
    val aspect: Float
)

sealed class Mark {
    abstract val page: Int
}

data class StrokeMark(
    override val page: Int,
    val color: Int,
    val width: Float,
    val points: List<Pair<Float, Float>>,
    val opacity: Float = 1f
) : Mark()

/** Page-relative rectangle (0..1). */
data class MarkRect(val left: Float, val top: Float, val right: Float, val bottom: Float)

data class FillMark(
    override val page: Int,
    val color: Int,
    val opacity: Float,
    val rect: MarkRect,
    val strokeWidth: Float
) : Mark()

data class HighlightMark(
    override val page: Int,
    val color: Int,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val kind: Int = 0,
    /** One rectangle per selected text line; empty when the page has no selectable text. */
    val rects: List<MarkRect> = emptyList(),
    val opacity: Float = 0.5f,
    /** Comment attached to this mark. */
    val note: String = ""
) : Mark() {
    fun areas(): List<MarkRect> = rects.ifEmpty { listOf(MarkRect(left, top, right, bottom)) }
}

data class TextMark(
    override val page: Int,
    val x: Float,
    val y: Float,
    val text: String,
    val color: Int,
    val size: Float,
    val boxed: Boolean,
    val opacity: Float = 1f,
    val bold: Boolean = false,
    val weight: Float = 1f
) : Mark()

data class SignMark(
    override val page: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val color: Int,
    val signature: SignatureData,
    val opacity: Float = 1f,
    val strokeScale: Float = 1f
) : Mark()

/** [before] is null for an added mark, [after] is null for a removed one. */
private data class MarkChange(val index: Int, val before: Mark?, val after: Mark?)

/** A highlight, underline or strikethrough that is already written in the PDF. */
data class SavedMarkup(
    val page: Int,
    /** Position in the page's annotation list. */
    val index: Int,
    val kind: Int,
    val areas: List<MarkRect>,
    val color: Int,
    val opacity: Float,
    val note: String
)

/** What the user has picked on a page; a small menu is shown for it. */
sealed class Pick {
    abstract val page: Int

    data class Text(
        override val page: Int,
        val from: TextSelection.Position,
        val to: TextSelection.Position
    ) : Pick()

    data class Pending(val mark: HighlightMark) : Pick() {
        override val page: Int get() = mark.page
    }

    data class Saved(val markup: SavedMarkup) : Pick() {
        override val page: Int get() = markup.page
    }
}

fun defaultMarkColor(kind: Int): Int = if (kind == 0) 0xFFFFEB3B.toInt() else 0xFFE53935.toInt()
fun defaultMarkOpacity(kind: Int): Float = if (kind == 0) 0.5f else 1f

private fun markKind(tool: AnnotTool): Int? = when (tool) {
    AnnotTool.HIGHLIGHT -> 0
    AnnotTool.UNDERLINE -> 1
    AnnotTool.STRIKE -> 2
    else -> null
}

data class PendingText(
    val page: Int,
    val x: Float,
    val y: Float
)

class AnnotController {
    var tool by mutableStateOf(AnnotTool.NONE)
    var color by mutableIntStateOf(0xFF1E88E5.toInt())
    var strokeWidth by mutableFloatStateOf(0.004f)
    var opacity by mutableFloatStateOf(0.4f)
    var symbolBold by mutableStateOf(false)
    var symbolWeight by mutableFloatStateOf(1f)
    var textSize by mutableFloatStateOf(0.03f)
    var live by mutableStateOf<Mark?>(null)
    var pendingText by mutableStateOf<PendingText?>(null)
    var signature by mutableStateOf<SignatureData?>(null)
    var needSignature by mutableStateOf(false)
    val marks = mutableStateListOf<Mark>()
    private val undoStack = mutableStateListOf<MarkChange>()
    private val redoStack = mutableStateListOf<MarkChange>()
    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    var pick by mutableStateOf<Pick?>(null)
    /** True while a finger is moving a text selection; panning is off meanwhile. */
    var draggingSelection by mutableStateOf(false)
    /** The mark whose comment is being typed. */
    var noteFor by mutableStateOf<Pick?>(null)
    var viewScale by mutableFloatStateOf(1f)
    /** Grows with every change made from the page menu. */
    var menuEdits by mutableIntStateOf(0)
        private set
    /** Changes a saved mark; a null second value deletes it. */
    var savedEditor: ((SavedMarkup, SavedMarkup?) -> Unit)? = null
    /** Keeps the last colour and opacity of each text marking tool. */
    var stylePrefs: SharedPreferences? = null

    fun styleColor(kind: Int): Int =
        stylePrefs?.getInt("color_$kind", defaultMarkColor(kind)) ?: defaultMarkColor(kind)

    fun styleOpacity(kind: Int): Float =
        stylePrefs?.getFloat("opacity_$kind", defaultMarkOpacity(kind)) ?: defaultMarkOpacity(kind)

    private fun saveStyle(kind: Int, color: Int, opacity: Float) {
        stylePrefs?.edit()?.putInt("color_$kind", color)?.putFloat("opacity_$kind", opacity)?.apply()
    }

    fun rememberToolStyle() {
        markKind(tool)?.let { saveStyle(it, color, opacity) }
    }

    /** Applies one shared color-engine choice to future highlight, underline and strike marks. */
    fun setTextMarkStyle(newColor: Int, newOpacity: Float) {
        color = newColor
        opacity = newOpacity.coerceIn(0.05f, 1f)
        saveStyle(0, color, opacity)
        saveStyle(1, color, opacity)
        saveStyle(2, color, opacity)
    }

    fun addFromSelection(page: Int, kind: Int, areas: List<MarkRect>) {
        pick = null
        if (areas.isEmpty()) return
        add(
            HighlightMark(
                page,
                styleColor(kind),
                areas.minOf { it.left },
                areas.minOf { it.top },
                areas.maxOf { it.right },
                areas.maxOf { it.bottom },
                kind,
                areas,
                styleOpacity(kind)
            )
        )
        menuEdits++
    }

    /** Applies a new colour, opacity or comment to the picked mark. */
    fun restyle(target: Pick, newColor: Int? = null, newOpacity: Float? = null, newNote: String? = null) {
        when (target) {
            is Pick.Pending -> {
                val old = target.mark
                val new = old.copy(
                    color = newColor ?: old.color,
                    opacity = newOpacity ?: old.opacity,
                    note = newNote ?: old.note
                )
                if (new != old && replace(old, new)) {
                    saveStyle(new.kind, new.color, new.opacity)
                    pick = Pick.Pending(new)
                    menuEdits++
                }
            }
            is Pick.Saved -> {
                val old = target.markup
                val new = old.copy(
                    color = newColor ?: old.color,
                    opacity = newOpacity ?: old.opacity,
                    note = newNote ?: old.note
                )
                pick = null
                if (new != old) {
                    saveStyle(new.kind, new.color, new.opacity)
                    savedEditor?.invoke(old, new)
                    menuEdits++
                }
            }
            is Pick.Text -> Unit
        }
    }

    fun delete(target: Pick) {
        pick = null
        when (target) {
            is Pick.Pending -> remove(target.mark)
            is Pick.Saved -> savedEditor?.invoke(target.markup, null)
            is Pick.Text -> return
        }
        menuEdits++
    }

    private fun replace(old: Mark, new: Mark): Boolean {
        val at = marks.indexOfLast { it === old }
        if (at < 0) return false
        marks[at] = new
        undoStack.add(MarkChange(at, old, new))
        redoStack.clear()
        return true
    }

    private fun remove(mark: Mark) {
        val at = marks.indexOfLast { it === mark }
        if (at < 0) return
        marks.removeAt(at)
        undoStack.add(MarkChange(at, mark, null))
        redoStack.clear()
    }

    fun select(newTool: AnnotTool) {
        tool = newTool
        live = null
        pick = null
        when (newTool) {
            AnnotTool.HIGHLIGHT -> color = 0xFFFFEB3B.toInt()
            AnnotTool.DRAW -> color = 0xFF1E88E5.toInt()
            AnnotTool.FILL -> color = 0xFFFFEB3B.toInt()
            AnnotTool.TEXT -> color = 0xFF000000.toInt()
            AnnotTool.NOTE -> color = 0xFF000000.toInt()
            AnnotTool.SIGN -> color = 0xFF1A237E.toInt()
            AnnotTool.CHECK -> color = 0xFF000000.toInt()
            AnnotTool.CROSS -> color = 0xFF000000.toInt()
            AnnotTool.DATE -> color = 0xFF000000.toInt()
            AnnotTool.UNDERLINE -> color = 0xFFE53935.toInt()
            AnnotTool.STRIKE -> color = 0xFFE53935.toInt()
            AnnotTool.ERASE -> {
            }
            AnnotTool.NONE -> {
            }
        }
        opacity = if (newTool == AnnotTool.FILL) 0.4f else 1f
        markKind(newTool)?.let {
            color = styleColor(it)
            opacity = styleOpacity(it)
        }
        if (newTool == AnnotTool.SIGN && signature == null) {
            needSignature = true
        }
    }

    /** Puts the active tool back to its starting colour, opacity, thickness and text size. */
    fun resetStyle() {
        strokeWidth = 0.004f
        textSize = 0.03f
        symbolBold = false
        symbolWeight = 1f
        val kind = markKind(tool)
        if (kind == null) {
            select(tool)
        } else {
            color = defaultMarkColor(kind)
            opacity = defaultMarkOpacity(kind)
            saveStyle(kind, color, opacity)
        }
    }

    fun placeAt(page: Int, x: Float, y: Float) {
        when (tool) {
            AnnotTool.ERASE -> eraseAt(page, x, y)
            AnnotTool.CHECK -> add(TextMark(page, x - 0.025f, y - 0.025f, "✓", color, 0.05f, false, opacity, symbolBold))
            AnnotTool.CROSS -> add(TextMark(page, x - 0.025f, y - 0.025f, "✗", color, 0.05f, false, opacity, symbolBold))
            AnnotTool.DATE -> {
                val today = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
                add(TextMark(page, x, y, today, color, textSize, false, opacity, symbolBold))
            }
            AnnotTool.SIGN -> {
                val sig = signature
                if (sig == null) {
                    needSignature = true
                } else {
                    add(
                        SignMark(
                            page,
                            (x - 0.15f).coerceAtLeast(0f),
                            (y - 0.04f).coerceAtLeast(0f),
                            0.3f,
                            color,
                            sig,
                            opacity,
                            strokeWidth / 0.004f
                        )
                    )
                }
            }
            else -> pendingText = PendingText(page, x, y)
        }
    }

    fun add(mark: Mark) {
        marks.add(mark)
        undoStack.add(MarkChange(marks.lastIndex, null, mark))
        redoStack.clear()
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        pick = null
        val change = undoStack.removeAt(undoStack.lastIndex)
        swap(change.index, change.after, change.before)
        redoStack.add(change)
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        pick = null
        val change = redoStack.removeAt(redoStack.lastIndex)
        swap(change.index, change.before, change.after)
        undoStack.add(change)
    }

    private fun swap(index: Int, from: Mark?, to: Mark?) {
        val at = if (from == null) -1 else marks.indexOfLast { it === from }
        if (at >= 0) {
            if (to == null) marks.removeAt(at) else marks[at] = to
        } else if (to != null) {
            marks.add(index.coerceIn(0, marks.size), to)
        }
    }

    /** True when (x, y) is within [tolerance] of the line from a to b. */
    private fun nearSegment(
        x: Float,
        y: Float,
        a: Pair<Float, Float>,
        b: Pair<Float, Float>,
        tolerance: Float
    ): Boolean {
        val dx = b.first - a.first
        val dy = b.second - a.second
        val lengthSquared = dx * dx + dy * dy
        val t = if (lengthSquared == 0f) {
            0f
        } else {
            (((x - a.first) * dx + (y - a.second) * dy) / lengthSquared).coerceIn(0f, 1f)
        }
        val px = a.first + t * dx - x
        val py = a.second + t * dy - y
        return px * px + py * py <= tolerance * tolerance
    }

    private fun hit(mark: Mark, x: Float, y: Float): Boolean {
        val tol = 0.03f
        return when (mark) {
            is StrokeMark -> mark.points.indices.any { i ->
                nearSegment(x, y, mark.points[i], mark.points[maxOf(i - 1, 0)], tol)
            }
            is FillMark -> x >= mark.rect.left - tol && x <= mark.rect.right + tol &&
                y >= mark.rect.top - tol && y <= mark.rect.bottom + tol
            is HighlightMark -> mark.areas().any {
                x >= it.left - tol && x <= it.right + tol &&
                    y >= it.top - tol && y <= it.bottom + tol
            }
            is TextMark -> {
                val lines = mark.text.split("\n")
                val longest = lines.maxOf { it.length }
                x >= mark.x - tol && x <= mark.x + mark.size * 0.6f * longest + tol &&
                    y >= mark.y - tol && y <= mark.y + mark.size * 0.9f * lines.size + tol
            }
            is SignMark ->
                x >= mark.x - tol && x <= mark.x + mark.width + tol &&
                    y >= mark.y - tol &&
                    y <= mark.y + mark.width / mark.signature.aspect * 0.7f + tol
        }
    }

    fun eraseAt(page: Int, x: Float, y: Float): Boolean {
        for (i in marks.indices.reversed()) {
            val mark = marks[i]
            if (mark.page == page && hit(mark, x, y)) {
                marks.removeAt(i)
                undoStack.add(MarkChange(i, mark, null))
                redoStack.clear()
                return true
            }
        }
        return false
    }

    fun clearAll() {
        marks.clear()
        undoStack.clear()
        redoStack.clear()
        live = null
        pendingText = null
        pick = null
        noteFor = null
    }
}

object MarkPainter {

    fun draw(
        canvas: Canvas,
        width: Float,
        height: Float,
        marks: List<Mark>,
        live: Mark? = null,
        darkPage: Boolean = false
    ) {
        marks.forEach { drawMark(canvas, width, height, it, darkPage) }
        if (live != null) {
            drawMark(canvas, width, height, live, darkPage)
        }
    }

    private fun drawMark(canvas: Canvas, width: Float, height: Float, mark: Mark, darkPage: Boolean) {
        when (mark) {
            is StrokeMark -> drawStroke(canvas, width, height, mark)
            is HighlightMark -> drawHighlight(canvas, width, height, mark, darkPage)
            is FillMark -> drawFill(canvas, width, height, mark)
            is TextMark -> drawText(canvas, width, height, mark)
            is SignMark -> drawSign(canvas, width, height, mark)
        }
    }

    private fun drawStroke(canvas: Canvas, width: Float, height: Float, mark: StrokeMark) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = mark.color
        paint.alpha = (255f * mark.opacity).toInt().coerceIn(0, 255)
        paint.strokeWidth = mark.width * width
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        val points = mark.points
        if (points.size == 1) {
            paint.style = Paint.Style.FILL
            canvas.drawCircle(
                points[0].first * width,
                points[0].second * height,
                paint.strokeWidth / 2f,
                paint
            )
        } else if (points.size > 1) {
            paint.style = Paint.Style.STROKE
            val path = Path()
            path.moveTo(points[0].first * width, points[0].second * height)
            for (i in 1 until points.size) {
                path.lineTo(points[i].first * width, points[i].second * height)
            }
            canvas.drawPath(path, paint)
        }
    }

    private fun drawHighlight(
        canvas: Canvas,
        width: Float,
        height: Float,
        mark: HighlightMark,
        darkPage: Boolean
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = mark.color
        paint.alpha = (255f * mark.opacity).toInt().coerceIn(0, 255)
        if (mark.kind != 0) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = maxOf(3f, 0.003f * width)
            paint.strokeCap = Paint.Cap.ROUND
            mark.areas().forEach { area ->
                val lineY = if (mark.kind == 1) {
                    area.bottom * height
                } else {
                    (area.top + area.bottom) / 2f * height
                }
                canvas.drawLine(area.left * width, lineY, area.right * width, lineY, paint)
            }
            return
        }
        paint.style = Paint.Style.FILL
        paint.blendMode = if (darkPage) BlendMode.SCREEN else BlendMode.MULTIPLY
        mark.areas().forEach { area ->
            canvas.drawRect(
                area.left * width,
                area.top * height,
                area.right * width,
                area.bottom * height,
                paint
            )
        }
    }

    private fun drawFill(canvas: Canvas, width: Float, height: Float, mark: FillMark) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mark.color
            alpha = (255f * mark.opacity).toInt().coerceIn(0, 255)
            style = Paint.Style.FILL
        }
        canvas.drawRect(mark.rect.left * width, mark.rect.top * height,
            mark.rect.right * width, mark.rect.bottom * height, paint)
    }

    private fun drawText(canvas: Canvas, width: Float, height: Float, mark: TextMark) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.textSize = mark.size * width
        paint.color = mark.color
        paint.alpha = (255f * mark.opacity).toInt().coerceIn(0, 255)
        paint.typeface = when {
            mark.bold || mark.weight >= 1.25f -> android.graphics.Typeface.DEFAULT_BOLD
            mark.weight <= 0.75f -> android.graphics.Typeface.create("sans-serif-light", android.graphics.Typeface.NORMAL)
            else -> android.graphics.Typeface.DEFAULT
        }
        if (mark.weight > 1f && !mark.bold) {
            paint.style = Paint.Style.FILL_AND_STROKE
            paint.strokeWidth = (mark.weight - 1f) * paint.textSize * 0.06f
        }
        val lines = mark.text.split("\n")
        val metrics = paint.fontMetrics
        val lineHeight = metrics.descent - metrics.ascent
        val left = mark.x * width
        val top = mark.y * height

        if (mark.boxed) {
            var widest = 0f
            lines.forEach { widest = maxOf(widest, paint.measureText(it)) }
            val pad = paint.textSize * 0.4f
            val background = Paint(Paint.ANTI_ALIAS_FLAG)
            background.color = 0xFFFFF59D.toInt()
            canvas.drawRoundRect(
                left - pad,
                top - pad,
                left + widest + pad,
                top + lineHeight * lines.size + pad,
                pad,
                pad,
                background
            )
        }

        lines.forEachIndexed { index, line ->
            canvas.drawText(line, left, top - metrics.ascent + index * lineHeight, paint)
        }
    }

    private fun drawSign(canvas: Canvas, width: Float, height: Float, mark: SignMark) {
        val boxWidth = mark.width * width
        val boxHeight = boxWidth / mark.signature.aspect
        val left = mark.x * width
        val top = mark.y * height
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = mark.color
        paint.alpha = (255f * mark.opacity).toInt().coerceIn(0, 255)
        paint.strokeWidth = boxWidth * 0.015f * mark.strokeScale
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        mark.signature.strokes.forEach { stroke ->
            if (stroke.size == 1) {
                paint.style = Paint.Style.FILL
                canvas.drawCircle(
                    left + stroke[0].first * boxWidth,
                    top + stroke[0].second * boxHeight,
                    paint.strokeWidth / 2f,
                    paint
                )
            } else if (stroke.size > 1) {
                paint.style = Paint.Style.STROKE
                val path = Path()
                path.moveTo(
                    left + stroke[0].first * boxWidth,
                    top + stroke[0].second * boxHeight
                )
                for (i in 1 until stroke.size) {
                    path.lineTo(
                        left + stroke[i].first * boxWidth,
                        top + stroke[i].second * boxHeight
                    )
                }
                canvas.drawPath(path, paint)
            }
        }
    }
}
