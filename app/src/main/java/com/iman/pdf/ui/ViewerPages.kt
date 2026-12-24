package com.iman.pdf.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.iman.pdf.annot.AnnotController
import com.iman.pdf.pdf.LastPage
import com.iman.pdf.pdf.PdfEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlin.math.roundToInt

/** The zoomable list of pages. */
@Composable
internal fun ViewerPages(
    engine: PdfEngine,
    listState: LazyListState,
    zoom: ZoomState,
    display: ViewerDisplay,
    annot: AnnotController,
    search: ViewerSearch,
    documentId: String,
    ocrRevision: Int,
    annotationRevision: Int
) {
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidthPx = configuration.screenWidthDp * density.density
    val scale = zoom.scale
    var renderScale by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(scale) {
        delay(300)
        renderScale = when {
            scale > 2f -> 3f
            scale > 1.05f -> 2f
            else -> 1f
        }
    }
    // The PDF engine applies memory-class-aware limits for low-RAM and standard devices.
    val renderWidth = minOf((screenWidthPx * renderScale).toInt(), engine.maxRenderWidth)
        .coerceAtLeast(1)
    val drawing = annot.tool != com.iman.pdf.annot.AnnotTool.NONE
    val hitsByPage by remember(search) {
        derivedStateOf { search.hits.groupBy { it.page } }
    }
    val activeSearchHit = search.hits.getOrNull(search.activeHit)
    var scrollDirection by remember(engine, documentId) { mutableIntStateOf(1) }

    LaunchedEffect(engine, documentId, listState) {
        var previousPage = listState.firstVisibleItemIndex
        snapshotFlow { listState.firstVisibleItemIndex }.collect { page ->
            if (page != previousPage) {
                scrollDirection = if (page > previousPage) 1 else -1
                previousPage = page
            }
        }
    }

    androidx.compose.runtime.SideEffect { annot.viewScale = scale }

    // Warm just one page in the current travel direction, and only after visible pages are ready.
    // Any new scroll cancels a prefetch that is still waiting for the renderer mutex.
    val currentPage = listState.firstVisibleItemIndex
    val scrolling = listState.isScrollInProgress
    LaunchedEffect(
        engine, documentId, currentPage, scrolling, renderWidth,
        annotationRevision, scrollDirection, drawing
    ) {
        if (scrolling || drawing) return@LaunchedEffect
        delay(140)

        var visiblePages = listState.layoutInfo.visibleItemsInfo.map { it.index }
            .filter { it in 0 until engine.pageCount }
        if (visiblePages.isEmpty()) return@LaunchedEffect

        var edgePage = if (scrollDirection > 0) visiblePages.maxOrNull()!! else visiblePages.minOrNull()!!
        var edgePageReady = false
        var attempts = 0
        while (!edgePageReady && attempts < 6) {
            edgePageReady = engine.isPageRendered(edgePage, renderWidth, annotationRevision)
            if (!edgePageReady) {
                delay(80)
                visiblePages = listState.layoutInfo.visibleItemsInfo.map { it.index }
                    .filter { it in 0 until engine.pageCount }
                if (visiblePages.isEmpty()) return@LaunchedEffect
                edgePage = if (scrollDirection > 0) visiblePages.maxOrNull()!! else visiblePages.minOrNull()!!
                attempts += 1
            }
        }
        if (!edgePageReady) return@LaunchedEffect

        val nextPage = edgePage + scrollDirection
        if (nextPage in 0 until engine.pageCount) {
            try {
                engine.renderPageCached(nextPage, renderWidth, annotationRevision)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                com.iman.pdf.logSwallowed("ViewerPages:prefetch", e)
            }
        }
    }

    val snapFling = androidx.compose.foundation.gestures.snapping
        .rememberSnapFlingBehavior(listState)
    LazyColumn(
        state = listState,
        flingBehavior = if (display.pageSnap) snapFling
        else androidx.compose.foundation.gestures.ScrollableDefaults.flingBehavior(),
        userScrollEnabled = !drawing,
        modifier = Modifier
            .layout { measurable, constraints ->
                val h = (constraints.maxHeight / zoom.scale).roundToInt().coerceAtLeast(1)
                val p = measurable.measure(Constraints.fixed(constraints.maxWidth, h))
                layout(constraints.maxWidth, constraints.maxHeight) { p.place(0, 0) }
            }
            .graphicsLayer {
                scaleX = zoom.scale
                scaleY = zoom.scale
                translationX = zoom.offsetX
                transformOrigin = TransformOrigin(0f, 0f)
            }
            .background(MaterialTheme.colorScheme.surfaceVariant),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(
            count = engine.pageCount,
            key = { index -> "$documentId:$index" },
            contentType = { "pdf-page" }
        ) { index ->
            PdfPageItem(
                engine = engine,
                index = index,
                renderWidth = renderWidth,
                annot = annot,
                nightMode = display.nightMode,
                sepiaMode = display.sepiaMode,
                searchHits = hitsByPage[index].orEmpty(),
                activeSearchHit = activeSearchHit?.takeIf { it.page == index },
                documentId = documentId,
                ocrRevision = ocrRevision,
                annotationRevision = annotationRevision
            )
        }
    }
}

/** Draggable page number shown while scrolling. */
@Composable
internal fun BoxScope.ViewerPagePill(
    pageCount: Int,
    listState: LazyListState,
    containerHeightPx: Float,
    drawing: Boolean
) {
    var dragging by remember { mutableStateOf(false) }
    var pillVisible by remember { mutableStateOf(true) }
    val currentPage by remember { derivedStateOf { listState.firstVisibleItemIndex } }
    val progress by remember {
        derivedStateOf {
            if (pageCount <= 1) {
                0f
            } else {
                val first = listState.layoutInfo.visibleItemsInfo.firstOrNull()
                val fraction = if (first != null && first.size > 0) {
                    (-first.offset).toFloat() / first.size.toFloat()
                } else {
                    0f
                }
                ((listState.firstVisibleItemIndex + fraction.coerceIn(0f, 1f)) /
                    (pageCount - 1).toFloat()).coerceIn(0f, 1f)
            }
        }
    }
    val scrolling = listState.isScrollInProgress
    LaunchedEffect(scrolling, dragging, drawing) {
        if (scrolling || dragging || drawing) {
            pillVisible = true
        } else {
            delay(1500)
            pillVisible = false
        }
    }
    val pillAlpha by animateFloatAsState(
        targetValue = if (pillVisible) 1f else 0f,
        label = "pillAlpha"
    )
    if (pillAlpha > 0f) {
        PagePill(
            pageNumber = currentPage + 1,
            pageCount = pageCount,
            progress = progress,
            containerHeightPx = containerHeightPx,
            alpha = pillAlpha,
            listState = listState,
            onDragging = { dragging = it }
        )
    }
}

/** Remembers the reading position and zoom of this document. */
@Composable
internal fun ViewerPositionMemory(
    documentId: String,
    pageCount: Int,
    listState: LazyListState,
    zoom: ZoomState
) {
    val context = LocalContext.current
    val scale = zoom.scale
    LaunchedEffect(scale) {
        LastPage.saveZoom(context, documentId, scale)
    }
    val currentPage by remember { derivedStateOf { listState.firstVisibleItemIndex } }
    LaunchedEffect(currentPage, listState.firstVisibleItemScrollOffset) {
        delay(250)
        LastPage.savePosition(
            context,
            documentId,
            pageCount,
            currentPage,
            listState.firstVisibleItemScrollOffset,
            0
        )
    }
    DisposableEffect(documentId) {
        onDispose {
            LastPage.savePosition(
                context,
                documentId,
                pageCount,
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset,
                0
            )
            LastPage.saveZoom(context, documentId, zoom.scale)
        }
    }
}
