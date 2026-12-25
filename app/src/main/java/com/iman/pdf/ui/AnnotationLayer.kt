package com.iman.pdf.ui

import android.widget.Toast
import android.widget.Magnifier
import android.os.Build
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.iman.pdf.annot.Pick
import com.iman.pdf.annot.SavedMarkup
import com.iman.pdf.pdf.TextArea
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import com.iman.pdf.annot.AnnotController
import com.iman.pdf.annot.AnnotTool
import com.iman.pdf.annot.FillMark
import com.iman.pdf.annot.HighlightMark
import com.iman.pdf.annot.MarkPainter
import com.iman.pdf.annot.MarkRect
import com.iman.pdf.annot.StrokeMark
import com.iman.pdf.pdf.TextGlyph
import com.iman.pdf.pdf.TextSelection
import kotlinx.coroutines.launch

private const val MIN_HIGHLIGHT_HEIGHT = 0.016f
private const val TAP_SLACK = 0.006f
private val SELECTION_COLOR = Color(0xFF1473E6)
private val HANDLE_RADIUS = 9.dp
private val HANDLE_REACH = 28.dp

@Composable
fun AnnotationLayer(
    page: Int,
    annot: AnnotController,
    modifier: Modifier = Modifier,
    loadText: suspend (Int) -> List<List<TextGlyph>> = { emptyList() },
    loadSaved: suspend (Int) -> List<SavedMarkup> = { emptyList() },
    revision: Int = 0,
    darkPage: Boolean = false
) {
    val marks = annot.marks.filter { it.page == page }
    val live = annot.live?.takeIf { it.page == page }
    val tool = annot.tool

    var textLines by remember(page) { mutableStateOf<List<List<TextGlyph>>>(emptyList()) }
    LaunchedEffect(page, revision) {
        kotlinx.coroutines.delay(250)
        textLines = loadText(page)
    }
    var saved by remember(page) { mutableStateOf<List<SavedMarkup>>(emptyList()) }
    LaunchedEffect(page, revision) {
        kotlinx.coroutines.delay(250)
        saved = loadSaved(page)
    }
    val currentLines by rememberUpdatedState(textLines)
    val currentLoadText by rememberUpdatedState(loadText)
    val currentSaved by rememberUpdatedState(saved)
    val scope = rememberCoroutineScope()
    var layerSize by remember { mutableStateOf(IntSize.Zero) }
    var layerCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val hostView = LocalView.current
    val density = LocalDensity.current
    val magnifier = remember(hostView) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Magnifier.Builder(hostView)
                .setSize(with(density) { 150.dp.roundToPx() },
                    with(density) { 96.dp.roundToPx() })
                .setInitialZoom(2.4f)
                .setCornerRadius(with(density) { 12.dp.toPx() })
                .setElevation(with(density) { 5.dp.toPx() })
                .build()
        } else null
    }
    DisposableEffect(magnifier) {
        onDispose { dismissMagnifier(magnifier) }
    }

    // Scanned pages with no text and no marks stay untouched, so OCR text can be selected.
    val interactive = textLines.any { it.isNotEmpty() } || saved.isNotEmpty() ||
        marks.any { it is HighlightMark }

    val gestureModifier = if (tool == AnnotTool.NONE) {
        if (!interactive) Modifier else Modifier.pointerInput(page) {
            selectionGestures(page, annot, { currentLines }, { currentSaved }, magnifier)
        }
    } else {
        Modifier.pointerInput(tool, annot.color, annot.opacity, annot.strokeWidth, annot.textSize) {
            val w = size.width.toFloat().coerceAtLeast(1f)
            val h = size.height.toFloat().coerceAtLeast(1f)
            when (tool) {
                AnnotTool.DRAW -> {
                    val points = ArrayList<Pair<Float, Float>>()
                    detectDragGestures(
                        onDragStart = { start ->
                            points.clear()
                            points.add(Pair(start.x / w, start.y / h))
                            annot.live = StrokeMark(
                                page,
                                annot.color,
                                annot.strokeWidth,
                                points.toList(),
                                annot.opacity
                            )
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            points.add(Pair(change.position.x / w, change.position.y / h))
                            annot.live = StrokeMark(
                                page,
                                annot.color,
                                annot.strokeWidth,
                                points.toList(),
                                annot.opacity
                            )
                        },
                        onDragEnd = {
                            annot.live?.let { annot.add(it) }
                            annot.live = null
                        },
                        onDragCancel = { annot.live = null }
                    )
                }

                AnnotTool.FILL -> {
                    var start = Offset.Zero
                    fun fillMark(end: Offset): FillMark {
                        val left = minOf(start.x, end.x) / w
                        val top = minOf(start.y, end.y) / h
                        val right = maxOf(start.x, end.x) / w
                        val bottom = maxOf(start.y, end.y) / h
                        return FillMark(page, annot.color, annot.opacity,
                            MarkRect(left, top, right, bottom), annot.strokeWidth)
                    }
                    detectDragGestures(
                        onDragStart = { point ->
                            start = point
                            annot.live = fillMark(point)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            annot.live = fillMark(change.position)
                        },
                        onDragEnd = { (annot.live as? FillMark)?.let { annot.add(it) }; annot.live = null },
                        onDragCancel = { annot.live = null }
                    )
                }

                AnnotTool.HIGHLIGHT, AnnotTool.UNDERLINE, AnnotTool.STRIKE -> {
                    val kind = when (tool) {
                        AnnotTool.UNDERLINE -> 1
                        AnnotTool.STRIKE -> 2
                        else -> 0
                    }
                    fun markFor(
                        start: Offset,
                        end: Offset,
                        lines: List<List<TextGlyph>>
                    ): HighlightMark {
                        // Read the size now: it changes once the real page ratio is known.
                        val pageW = size.width.toFloat().coerceAtLeast(1f)
                        val pageH = size.height.toFloat().coerceAtLeast(1f)
                        return textMark(
                            page,
                            annot.color,
                            annot.opacity,
                            kind,
                            lines,
                            start.x / pageW,
                            start.y / pageH,
                            end.x / pageW,
                            end.y / pageH
                        )
                    }
                    // A short touch remains available to the PDF viewer for tap/pan/zoom.
                    // Selection starts only after a 150 ms stationary press on a real glyph.
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val pageW = size.width.toFloat().coerceAtLeast(1f)
                        val pageH = size.height.toFloat().coerceAtLeast(1f)
                        val lines = currentLines
                        val startPosition = TextSelection.positionAt(
                            lines, down.position.x / pageW, down.position.y / pageH
                        )
                        val startGlyph = startPosition?.let {
                            lines.getOrNull(it.line)?.getOrNull(it.glyph)
                        }
                        val startsOnText = startGlyph != null &&
                            down.position.x / pageW >= startGlyph.left &&
                            down.position.x / pageW <= startGlyph.right &&
                            down.position.y / pageH >= startGlyph.top &&
                            down.position.y / pageH <= startGlyph.bottom

                        if (!startsOnText || startPosition == null) {
                            val hit = markAt(
                                page, annot, currentSaved,
                                down.position.x / pageW, down.position.y / pageH
                            )
                            if (hit != null) {
                                down.consume()
                                annot.pick = hit
                            }
                            return@awaitEachGesture
                        }

                        // Wait for the next pointer event without consuming it. Its event
                        // timestamp tells us whether the finger stayed down for 150 ms.
                        // Short taps/drags remain available to the PDF viewer's tap/pan/zoom.
                        var activationChange: PointerInputChange? = null
                        var waitingForActivation = true
                        while (waitingForActivation) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null) {
                                waitingForActivation = false
                            } else {
                                val elapsed = change.uptimeMillis - down.uptimeMillis
                                val moved = (change.position - down.position).getDistance() >
                                    viewConfiguration.touchSlop
                                if (!change.pressed || moved) {
                                    if (elapsed >= 150L) activationChange = change
                                    waitingForActivation = false
                                }
                            }
                        }
                        if (activationChange == null) return@awaitEachGesture

                        down.consume()
                        annot.pick = null
                        val anchorPosition = startPosition
                        var first: TextSelection.Position = anchorPosition
                        var last: TextSelection.Position = anchorPosition

                        fun selectedRects(): List<MarkRect> =
                            TextSelection.areas(lines, first, last).map {
                                MarkRect(it.left, it.top, it.right, it.bottom)
                            }

                        fun preview() {
                            val areas = selectedRects()
                            if (areas.isNotEmpty()) {
                                annot.live = HighlightMark(
                                    page, 0xFF1473E6.toInt(),
                                    areas.minOf { it.left }, areas.minOf { it.top },
                                    areas.maxOf { it.right }, areas.maxOf { it.bottom },
                                    kind, areas, 0.38f
                                )
                            }
                        }

                        fun showMagnifier(point: Offset) {
                            val coords = layerCoordinates
                            if (magnifier != null && coords != null) {
                                val source = coords.localToRoot(point)
                                val lift = with(density) { 145.dp.toPx() }
                                showMagnifier(
                                    magnifier, source.x, source.y,
                                    source.x, (source.y - lift).coerceAtLeast(64f)
                                )
                            }
                        }

                        fun updateSelection(point: Offset) {
                            val x = point.x / pageW
                            val y = point.y / pageH
                            val position = TextSelection.positionAt(lines, x, y)
                            if (position != null) {
                                first = minOf(anchorPosition, position)
                                last = maxOf(anchorPosition, position)
                                preview()
                                showMagnifier(point)
                            }
                        }

                        preview()
                        activationChange.consume()
                        updateSelection(activationChange.position)
                        val completed = if (!activationChange.pressed) {
                            true
                        } else {
                            drag(down.id) { change ->
                                change.consume()
                                updateSelection(change.position)
                            }
                        }

                        dismissMagnifier(magnifier)
                        val selected = selectedRects()
                        annot.live = null
                        if (completed && selected.isNotEmpty()) {
                            // Persist the exact glyph range shown in the live preview.
                            // Do not call textMark(): it expands the range to whole words.
                            annot.add(
                                HighlightMark(
                                    page, annot.color,
                                    selected.minOf { it.left }, selected.minOf { it.top },
                                    selected.maxOf { it.right }, selected.maxOf { it.bottom },
                                    kind, selected, annot.opacity
                                )
                            )
                        }
                    }
                }

                else -> {
                    detectTapGestures(
                        onTap = { position ->
                            val x = position.x / size.width
                            val y = position.y / size.height
                            if (tool == AnnotTool.ERASE) {
                                if (!annot.eraseAt(page, x, y)) {
                                    savedAt(currentSaved, x, y)?.let { annot.delete(Pick.Saved(it)) }
                                }
                            } else {
                                annot.placeAt(page, x, y)
                            }
                        }
                    )
                }
            }
        }
    }

    Box(modifier = modifier.onGloballyPositioned { layerCoordinates = it }.onSizeChanged { layerSize = it }.then(gestureModifier)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawIntoCanvas { canvas ->
                MarkPainter.draw(canvas.nativeCanvas, size.width, size.height, marks, live, darkPage)
            }
            val pick = annot.pick?.takeIf { it.page == page } ?: return@Canvas
            val areas = pickAreas(pick, textLines)
            if (pick is Pick.Text) {
                areas.forEach {
                    drawRect(
                        SELECTION_COLOR.copy(alpha = 0.3f),
                        Offset(it.left * size.width, it.top * size.height),
                        Size((it.right - it.left) * size.width, (it.bottom - it.top) * size.height)
                    )
                }
                val radius = HANDLE_RADIUS.toPx() / annot.viewScale
                selectionHandles(areas, size.width, size.height, radius)?.let { (start, end) ->
                    listOf(start, end).forEach { centre ->
                        drawLine(
                            SELECTION_COLOR,
                            Offset(centre.x, centre.y - radius * 2f),
                            centre,
                            strokeWidth = radius / 3f
                        )
                        drawCircle(SELECTION_COLOR, radius, centre)
                    }
                }
            } else {
                areas.forEach {
                    drawRect(
                        SELECTION_COLOR,
                        Offset(it.left * size.width, it.top * size.height),
                        Size((it.right - it.left) * size.width, (it.bottom - it.top) * size.height),
                        style = Stroke(1.5.dp.toPx() / annot.viewScale)
                    )
                }
            }
        }
        PickMenu(page, annot, textLines, layerSize)
    }
}


private fun showMagnifier(magnifier: Magnifier, sourceX: Float, sourceY: Float, centerX: Float, centerY: Float) {
    runCatching {
        magnifier.javaClass.getMethod(
            "show",
            Float::class.javaPrimitiveType, Float::class.javaPrimitiveType,
            Float::class.javaPrimitiveType, Float::class.javaPrimitiveType
        ).invoke(magnifier, sourceX, sourceY, centerX, centerY)
    }.recoverCatching {
        magnifier.javaClass.getMethod(
            "show", Float::class.javaPrimitiveType, Float::class.javaPrimitiveType
        ).invoke(magnifier, sourceX, sourceY)
    }
}

private fun dismissMagnifier(magnifier: Magnifier?) {
    if (magnifier == null) return
    runCatching { magnifier.javaClass.getMethod("dismiss").invoke(magnifier) }
}

/** The floating menu for whatever is picked on this page. */
@Composable
private fun PickMenu(
    page: Int,
    annot: AnnotController,
    lines: List<List<TextGlyph>>,
    layer: IntSize
) {
    val pick = annot.pick?.takeIf { it.page == page } ?: return
    if (annot.draggingSelection || annot.noteFor != null) return
    val areas = pickAreas(pick, lines)
    if (areas.isEmpty() || layer.width == 0) return
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val top = areas.minOf { it.top }
    val bottom = areas.maxOf { it.bottom }
    val centre = (areas.first().left + areas.first().right) / 2f
    val below = (bottom - top) * layer.height * annot.viewScale +
        with(LocalDensity.current) { 40.dp.toPx() }

    fun copy(text: String) {
        if (text.isBlank()) {
            Toast.makeText(context, "No text to copy.", Toast.LENGTH_SHORT).show()
        } else {
            clipboard.setText(AnnotatedString(text))
            Toast.makeText(context, "Copied.", Toast.LENGTH_SHORT).show()
        }
        annot.pick = null
    }

    fun copyUnder() = copy(
        TextSelection.textIn(lines, areas.map { TextArea(it.left, it.top, it.right, it.bottom) })
    )

    FloatingMarkMenu(centre * layer.width, top * layer.height, below) {
        when (pick) {
            is Pick.Text -> SelectionMenu(
                color = annot.color,
                opacity = annot.opacity,
                onColorStyle = { color, opacity -> annot.setTextMarkStyle(color, opacity) },
                onMark = { kind -> annot.addFromSelection(page, kind, areas) },
                onCopy = { copy(TextSelection.text(lines, pick.from, pick.to)) }
            )
            is Pick.Pending -> ExistingMarkMenu(
                kind = pick.mark.kind,
                color = pick.mark.color,
                opacity = pick.mark.opacity,
                hasNote = pick.mark.note.isNotBlank(),
                onColor = { annot.restyle(pick, newColor = it) },
                onOpacity = { annot.restyle(pick, newOpacity = it) },
                onNote = { annot.noteFor = pick },
                onCopy = { copyUnder() },
                onDelete = { annot.delete(pick) }
            )
            is Pick.Saved -> ExistingMarkMenu(
                kind = pick.markup.kind,
                color = pick.markup.color,
                opacity = pick.markup.opacity,
                hasNote = pick.markup.note.isNotBlank(),
                onColor = { annot.restyle(pick, newColor = it) },
                onOpacity = { annot.restyle(pick, newOpacity = it) },
                onNote = { annot.noteFor = pick },
                onCopy = { copyUnder() },
                onDelete = { annot.delete(pick) }
            )
        }
    }
}

private fun pickAreas(pick: Pick, lines: List<List<TextGlyph>>): List<MarkRect> = when (pick) {
    is Pick.Text -> TextSelection.areas(lines, pick.from, pick.to).map {
        MarkRect(it.left, it.top, it.right, it.bottom)
    }
    is Pick.Pending -> pick.mark.areas()
    is Pick.Saved -> pick.markup.areas
}

/** Centres of the start and end drag handles, in pixels. */
private fun selectionHandles(
    areas: List<MarkRect>,
    width: Float,
    height: Float,
    radius: Float
): Pair<Offset, Offset>? {
    val first = areas.firstOrNull() ?: return null
    val last = areas.last()
    return Offset(first.left * width, first.bottom * height + radius) to
        Offset(last.right * width, last.bottom * height + radius)
}

private fun contains(areas: List<MarkRect>, x: Float, y: Float): Boolean = areas.any {
    x >= it.left - TAP_SLACK && x <= it.right + TAP_SLACK &&
        y >= it.top - TAP_SLACK && y <= it.bottom + TAP_SLACK
}

private fun savedAt(saved: List<SavedMarkup>, x: Float, y: Float): SavedMarkup? =
    saved.lastOrNull { contains(it.areas, x, y) }

/** The topmost text mark under (x, y): unsaved marks first, then marks inside the PDF. */
private fun markAt(
    page: Int,
    annot: AnnotController,
    saved: List<SavedMarkup>,
    x: Float,
    y: Float
): Pick? {
    val pending = annot.marks.filterIsInstance<HighlightMark>()
        .lastOrNull { it.page == page && contains(it.areas(), x, y) }
    if (pending != null) return Pick.Pending(pending)
    return savedAt(saved, x, y)?.let { Pick.Saved(it) }
}

/**
 * Reading mode: long press selects a word (drag on to extend), the two handles adjust the
 * selection, and a tap on a mark opens its menu. Other touches are left to the viewer.
 */
private suspend fun PointerInputScope.selectionGestures(
    page: Int,
    annot: AnnotController,
    lines: () -> List<List<TextGlyph>>,
    saved: () -> List<SavedMarkup>,
    magnifier: Magnifier?
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val width = size.width.toFloat().coerceAtLeast(1f)
        val height = size.height.toFloat().coerceAtLeast(1f)

        val selected = (annot.pick as? Pick.Text)?.takeIf { it.page == page }
        if (selected != null) {
            val radius = HANDLE_RADIUS.toPx() / annot.viewScale
            val reach = HANDLE_REACH.toPx() / annot.viewScale
            val areas = pickAreas(selected, lines())
            val handles = selectionHandles(areas, width, height, radius)
            if (handles != null) {
                val toStart = (down.position - handles.first).getDistance()
                val toEnd = (down.position - handles.second).getDistance()
                if (minOf(toStart, toEnd) <= reach) {
                    val movingStart = toStart < toEnd
                    val area = if (movingStart) areas.first() else areas.last()
                    // Keeps the selected point on the text line, above the finger.
                    val grab = Offset(
                        (if (movingStart) area.left else area.right) * width,
                        (area.top + area.bottom) / 2f * height
                    ) - down.position
                    val fixed = if (movingStart) selected.to else selected.from
                    down.consume()
                    annot.draggingSelection = true
                    try {
                        drag(down.id) { change ->
                            change.consume()
                            val point = change.position + grab
                            TextSelection.positionAt(lines(), point.x / width, point.y / height)
                                ?.let { moved ->
                                    annot.pick = Pick.Text(page, minOf(moved, fixed), maxOf(moved, fixed))
                                }
                        }
                    } finally {
                        annot.draggingSelection = false
                    }
                    return@awaitEachGesture
                }
            }
        }

        var tap: PointerInputChange? = null
        var cancelled = false
        withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            while (tap == null && !cancelled) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change == null || event.changes.size > 1 || change.isConsumed ||
                    (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                ) {
                    cancelled = true
                } else if (!change.pressed) {
                    tap = change
                }
            }
        }
        if (cancelled) return@awaitEachGesture

        val x = down.position.x / width
        val y = down.position.y / height
        val up = tap
        if (up != null) {
            val hit = markAt(page, annot, saved(), x, y)
            if (hit != null || annot.pick != null) {
                up.consume()
                annot.pick = hit
            }
            return@awaitEachGesture
        }

        // Long press.
        val word = TextSelection.wordAt(lines(), x, y) ?: return@awaitEachGesture
        annot.pick = Pick.Text(page, word.first, word.second)
        annot.draggingSelection = true
        try {
            var extending = false
            do {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id }
                event.changes.forEach { it.consume() }
                if (change != null && change.pressed) {
                    if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                        extending = true
                    }
                    if (extending) {
                        TextSelection.positionAt(lines(), change.position.x / width, change.position.y / height)
                            ?.let {
                                annot.pick = Pick.Text(page, minOf(word.first, it), maxOf(word.second, it))
                            }
                    }
                }
            } while (change != null && change.pressed)
        } finally {
            annot.draggingSelection = false
        }
    }
}

/**
 * A highlight, underline or strikethrough for a drag from (startX, startY) to (endX, endY).
 * It follows the text; on pages without text under the finger it keeps the dragged box.
 */
private fun textMark(
    page: Int,
    color: Int,
    opacity: Float,
    kind: Int,
    lines: List<List<TextGlyph>>,
    startX: Float,
    startY: Float,
    endX: Float,
    endY: Float
): HighlightMark {
    val areas = TextSelection.select(lines, startX, startY, endX, endY).map {
        MarkRect(it.left, it.top, it.right, it.bottom)
    }
    if (areas.isNotEmpty()) {
        return HighlightMark(
            page,
            color,
            areas.minOf { it.left },
            areas.minOf { it.top },
            areas.maxOf { it.right },
            areas.maxOf { it.bottom },
            kind,
            areas,
            opacity
        )
    }
    val left = minOf(startX, endX).coerceIn(0f, 1f)
    val right = maxOf(startX, endX).coerceIn(0f, 1f)
    var top = minOf(startY, endY).coerceIn(0f, 1f)
    var bottom = maxOf(startY, endY).coerceIn(0f, 1f)
    if (kind == 0 && bottom - top < MIN_HIGHLIGHT_HEIGHT) {
        // Scanned page: keep the dragged box, tall enough to be visible.
        top = (top - MIN_HIGHLIGHT_HEIGHT / 2f).coerceAtLeast(0f)
        bottom = (bottom + MIN_HIGHLIGHT_HEIGHT / 2f).coerceAtMost(1f)
    }
    return HighlightMark(page, color, left, top, right, bottom, kind, opacity = opacity)
}
