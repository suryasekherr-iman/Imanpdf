package com.iman.pdf.pdf

/** One glyph of a page, in page-relative coordinates (0..1). */
data class TextGlyph(
    val code: Int,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

/** One selected area, in page-relative coordinates (0..1). */
data class TextArea(val left: Float, val top: Float, val right: Float, val bottom: Float)

/**
 * Selects text the way a text reader does: from the word under the finger-down point,
 * along the reading order, to the word under the finger-up point.
 */
object TextSelection {
    /** How far (in line heights) the first touch may be from text and still select it. */
    private const val START_REACH = 1.5f

    /** Vertical distance counts more than horizontal, so a drag into a margin stays on its line. */
    private const val VERTICAL_WEIGHT = 4f

    /** A glyph of the page: line number and index in that line, ordered in reading order. */
    data class Position(val line: Int, val glyph: Int) : Comparable<Position> {
        override fun compareTo(other: Position): Int =
            if (line != other.line) line - other.line else glyph - other.glyph
    }

    /** The word at (x, y), or null when there is no text close to that point. */
    fun wordAt(lines: List<List<TextGlyph>>, x: Float, y: Float): Pair<Position, Position>? {
        val boxes = lines.map { bounds(it) }
        val index = nearestLine(boxes, x, y) ?: return null
        val box = boxes[index] ?: return null
        val reach = (box.bottom - box.top) * START_REACH
        if (gap(x, box.left, box.right) > reach || gap(y, box.top, box.bottom) > reach) return null
        val glyph = nearestGlyph(lines[index], x)
        return Position(index, wordStart(lines[index], glyph)) to
            Position(index, wordEnd(lines[index], glyph))
    }

    /** The glyph closest to (x, y). */
    fun positionAt(lines: List<List<TextGlyph>>, x: Float, y: Float): Position? {
        val index = nearestLine(lines.map { bounds(it) }, x, y) ?: return null
        return Position(index, nearestGlyph(lines[index], x))
    }

    /** One area per line from [from] to [to], both included. */
    fun areas(lines: List<List<TextGlyph>>, from: Position, to: Position): List<TextArea> =
        (from.line..to.line).mapNotNull { index ->
            val line = lines.getOrNull(index) ?: return@mapNotNull null
            val begin = if (index == from.line) from.glyph else 0
            val end = if (index == to.line) minOf(to.glyph, line.lastIndex) else line.lastIndex
            if (begin > end) {
                null
            } else {
                bounds(line.subList(begin, end + 1).filterNot { isSpace(it) })
            }
        }

    fun text(lines: List<List<TextGlyph>>, from: Position, to: Position): String =
        (from.line..to.line).joinToString("\n") { index ->
            val line = lines.getOrNull(index).orEmpty()
            val begin = if (index == from.line) from.glyph else 0
            val end = if (index == to.line) minOf(to.glyph, line.lastIndex) else line.lastIndex
            buildString {
                for (i in begin..end) appendCodePoint(line[i].code)
            }.trim()
        }.trim()

    /** The text lying under [areas] (used to copy an existing highlight). */
    fun textIn(lines: List<List<TextGlyph>>, areas: List<TextArea>): String =
        lines.mapNotNull { line ->
            val inside = line.filter { glyph ->
                val x = (glyph.left + glyph.right) / 2f
                val y = (glyph.top + glyph.bottom) / 2f
                areas.any { x >= it.left && x <= it.right && y >= it.top && y <= it.bottom }
            }
            if (inside.isEmpty()) null else buildString {
                inside.forEach { appendCodePoint(it.code) }
            }.trim()
        }.joinToString("\n")

    /** One area per selected line; empty when the drag did not start on or near text. */
    fun select(
        lines: List<List<TextGlyph>>,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float
    ): List<TextArea> {
        val boxes = lines.map { bounds(it) }
        val anchor = nearestLine(boxes, startX, startY) ?: return emptyList()
        val anchorBox = boxes[anchor] ?: return emptyList()
        val reach = (anchorBox.bottom - anchorBox.top) * START_REACH
        if (gap(startX, anchorBox.left, anchorBox.right) > reach ||
            gap(startY, anchorBox.top, anchorBox.bottom) > reach
        ) {
            return emptyList()
        }
        val focus = nearestLine(boxes, endX, endY) ?: return emptyList()

        var first = Position(anchor, nearestGlyph(lines[anchor], startX))
        var last = Position(focus, nearestGlyph(lines[focus], endX))
        if (first > last) {
            first = last.also { last = first }
        }

        val from = Position(first.line, wordStart(lines[first.line], first.glyph))
        val to = Position(last.line, wordEnd(lines[last.line], last.glyph))
        return areas(lines, from, to)
    }

    private fun isSpace(glyph: TextGlyph): Boolean =
        Character.isWhitespace(glyph.code) || Character.isSpaceChar(glyph.code)

    private fun bounds(glyphs: List<TextGlyph>): TextArea? {
        val visible = glyphs.filter { it.right > it.left && it.bottom > it.top }
        if (visible.isEmpty() || visible.all { isSpace(it) }) return null
        return TextArea(
            visible.minOf { it.left },
            visible.minOf { it.top },
            visible.maxOf { it.right },
            visible.maxOf { it.bottom }
        )
    }

    private fun gap(value: Float, low: Float, high: Float): Float =
        maxOf(low - value, value - high, 0f)

    private fun nearestLine(boxes: List<TextArea?>, x: Float, y: Float): Int? {
        var best: Int? = null
        var bestScore = Float.MAX_VALUE
        var bestCentre = Float.MAX_VALUE
        boxes.forEachIndexed { index, box ->
            if (box == null) return@forEachIndexed
            val score = gap(y, box.top, box.bottom) * VERTICAL_WEIGHT + gap(x, box.left, box.right)
            val centre = kotlin.math.abs(y - (box.top + box.bottom) / 2f)
            if (score < bestScore || (score == bestScore && centre < bestCentre)) {
                best = index
                bestScore = score
                bestCentre = centre
            }
        }
        return best
    }

    private fun nearestGlyph(line: List<TextGlyph>, x: Float): Int {
        var best = 0
        var bestGap = Float.MAX_VALUE
        line.forEachIndexed { index, glyph ->
            if (!isSpace(glyph) && glyph.right > glyph.left) {
                val distance = gap(x, glyph.left, glyph.right)
                if (distance < bestGap) {
                    best = index
                    bestGap = distance
                }
            }
        }
        return best
    }

    private fun wordStart(line: List<TextGlyph>, at: Int): Int {
        var index = at
        while (index > 0 && !isSpace(line[index - 1])) index--
        return index
    }

    private fun wordEnd(line: List<TextGlyph>, at: Int): Int {
        var index = at
        while (index < line.lastIndex && !isSpace(line[index + 1])) index++
        return index
    }
}
