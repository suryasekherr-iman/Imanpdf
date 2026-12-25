package com.iman.pdf.pdf

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.LruCache
import com.iman.pdf.core.pdf.MuPdfEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** Compatibility facade for existing screens; all PDF work is delegated to MuPDF. */
class PdfEngine private constructor(
    val file: File,
    private val mupdf: MuPdfEngine,
    private val deleteFileOnClose: Boolean,
    renderCacheMaxKb: Int,
    val maxRenderWidth: Int
) {
    private data class RenderKey(
        val page: Int,
        val width: Int,
        val revision: Int,
        val generation: Int
    )

    private val renderCacheGuard = Any()
    private var renderGeneration = 0
    private val renderMutex = Mutex()
    private val renderCache = object : LruCache<RenderKey, Bitmap>(renderCacheMaxKb.coerceAtLeast(1024)) {
        override fun sizeOf(key: RenderKey, value: Bitmap): Int =
            (value.allocationByteCount / 1024).coerceAtLeast(1)
    }

    val pageCount: Int get() = mupdf.pageCount

    /**
     * Cancellable, serialized rendering for the scrolling viewer.
     *
     * Requests that leave the visible LazyColumn window can cancel while waiting for the renderer,
     * preventing a fast fling from building a long queue of obsolete page renders. Completed
     * bitmaps are shared through a memory-bounded LRU cache.
     */
    suspend fun renderPageCached(
        index: Int,
        targetWidth: Int,
        revision: Int = 0
    ): Bitmap = withContext(Dispatchers.IO) {
        require(index in 0 until pageCount) { "PDF page index is out of range." }
        val safeWidth = targetWidth.coerceIn(1, maxRenderWidth)
        val generation = synchronized(renderCacheGuard) { renderGeneration }
        val key = RenderKey(index, safeWidth, revision, generation)

        renderCache.get(key)?.let { return@withContext it }

        renderMutex.withLock {
            currentCoroutineContext().ensureActive()
            renderCache.get(key)?.let { return@withLock it }

            // A finished render is kept even if its row has just left the screen: a fling often
            // comes straight back to it.
            val bitmap = renderPageWithFallback(index, safeWidth)

            val accepted = synchronized(renderCacheGuard) {
                if (renderGeneration != generation) {
                    false
                } else {
                    renderCache.put(key, bitmap)
                    true
                }
            }
            if (!accepted) {
                bitmap.recycle()
                throw CancellationException("The PDF changed while its page was rendering.")
            }
            bitmap
        }
    }

    /** The already rendered bitmap, if any. Never blocks, so it is safe during composition. */
    fun cachedPage(index: Int, targetWidth: Int, revision: Int = 0): Bitmap? {
        val safeWidth = targetWidth.coerceIn(1, maxRenderWidth)
        val generation = synchronized(renderCacheGuard) { renderGeneration }
        return renderCache.get(RenderKey(index, safeWidth, revision, generation))
    }

    fun isPageRendered(index: Int, targetWidth: Int, revision: Int = 0): Boolean =
        cachedPage(index, targetWidth, revision) != null

    private fun renderPageWithFallback(index: Int, requestedWidth: Int): Bitmap {
        return try {
            checkNotNull(mupdf.renderPageToWidth(index, requestedWidth)) {
                "MuPDF could not render page ${index + 1}."
            }
        } catch (first: OutOfMemoryError) {
            // Drop only cached references, then make one lower-resolution attempt instead of
            // allowing an oversized page raster to terminate the process on a small-heap device.
            synchronized(renderCacheGuard) { renderCache.evictAll() }
            val fallbackWidth = (requestedWidth * 0.75f).toInt().coerceAtLeast(480)
            if (fallbackWidth >= requestedWidth) throw first
            try {
                checkNotNull(mupdf.renderPageToWidth(index, fallbackWidth)) {
                    "MuPDF could not render page ${index + 1} at reduced resolution."
                }
            } catch (second: OutOfMemoryError) {
                second.addSuppressed(first)
                throw second
            }
        }
    }

    private fun invalidateRenderCache(reloadRatios: Boolean = true) {
        synchronized(renderCacheGuard) {
            renderGeneration += 1
            renderCache.evictAll()
        }
        ratios.clear()
        if (reloadRatios) loadPageRatios()
    }

    /** Page shapes are read up front so list rows never change height while scrolling. */
    private fun loadPageRatios() {
        for (index in 0 until pageCount) pageAspectRatio(index)
    }

    /** Non-blocking lookup for composition. */
    fun cachedPageAspectRatio(index: Int): Float? = ratios[index]

    fun renderPage(index: Int, targetWidth: Int): Bitmap {
        return checkNotNull(mupdf.renderPageToWidth(index, targetWidth.coerceIn(1, maxRenderWidth))) {
            "MuPDF render failed"
        }
    }

    fun renderPageToBitmap(index: Int, scale: Float = 2f): Bitmap? =
        mupdf.renderPageToBitmap(index, scale)

    private val ratios = ConcurrentHashMap<Int, Float>()

    fun pageAspectRatio(index: Int): Float =
        ratios[index] ?: mupdf.pageAspectRatio(index).also { ratios[index] = it }

    fun pageBounds(index: Int): android.graphics.RectF? = mupdf.pageBounds(index)
    fun pageText(index: Int): String = mupdf.pageText(index)
    fun searchPage(index: Int, query: String): List<FloatArray> = mupdf.searchPage(index, query)

    /** Detects interactive AcroForm fields on one page without modifying the PDF. */
    fun formFields(pageIndex: Int): List<PdfFormField> =
        PdfFormFields.read(mupdf, pageIndex)

    /** Applies user-entered AcroForm values in memory; caller persists with saveDocument(). */
    fun updateFormFields(updates: List<PdfFormFieldUpdate>): Boolean {
        val updated = mupdf.updateFormFields(updates)
        invalidateRenderCache()
        return updated
    }

    fun save(output: File, options: String = "garbage=compact"): Boolean = mupdf.save(output, options)
    fun textGlyphLines(index: Int): List<List<TextGlyph>> = mupdf.textGlyphLines(index)

    fun savedMarkups(index: Int): List<com.iman.pdf.annot.SavedMarkup> = mupdf.savedMarkups(index)

    fun replaceWith(newFile: File): Boolean {
        val replaced = mupdf.replaceDocument(newFile)
        invalidateRenderCache()
        return replaced
    }

    fun saveDocument(savePath: String): Boolean {
        val saved = mupdf.saveDocument(savePath)
        invalidateRenderCache()
        return saved
    }

    fun reloadDocument(filePath: String): Boolean {
        val reloaded = mupdf.reloadDocument(filePath)
        invalidateRenderCache()
        return reloaded
    }

    fun close() {
        // Close waits for any native render already in progress; invalidating afterwards also
        // clears a page bitmap that completed just before MuPDF released the document.
        mupdf.closeDocument()
        invalidateRenderCache(reloadRatios = false)
        if (deleteFileOnClose) file.delete()
    }

    companion object {
        suspend fun open(context: Context, uri: Uri): PdfEngine? = withContext(Dispatchers.IO) {
            var temp: File? = null
            try {
                // Choose conservative render limits from platform memory capability, never a
                // device model. This keeps the same viewer implementation safe from API 29 onward.
                val activityManager =
                    context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                val memoryClass = activityManager?.memoryClass ?: 192
                val lowRamDevice = activityManager?.isLowRamDevice == true
                val renderCacheMb = when {
                    lowRamDevice -> 10
                    memoryClass <= 192 -> 12
                    else -> (memoryClass / 4).coerceIn(32, 96)
                }
                val maxRenderWidth = when {
                    lowRamDevice -> 1280
                    memoryClass <= 192 -> 1536
                    else -> 2048
                }

                // Always edit a temporary working copy; only files already in the cache are used directly.
                val copiedToCache = uri.scheme != "file" ||
                    !checkNotNull(uri.path).startsWith(context.cacheDir.absolutePath + File.separator)
                val source = if (!copiedToCache) File(checkNotNull(uri.path)) else {
                    temp = File(context.cacheDir, "mupdf_${System.nanoTime()}.pdf")
                    val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
                    input.use { stream -> temp!!.outputStream().use { stream.copyTo(it) } }
                    temp!!
                }
                val engine = MuPdfEngine()
                if (!engine.openDocument(source.absolutePath)) {
                    engine.closeDocument()
                    return@withContext null
                }
                val deleteOnClose = copiedToCache || source.absolutePath.startsWith(
                    context.cacheDir.absolutePath + File.separator
                )
                PdfEngine(
                    source,
                    engine,
                    deleteOnClose,
                    renderCacheMb * 1024,
                    maxRenderWidth
                ).also { it.loadPageRatios() }
            } catch (e: Exception) {
                com.iman.pdf.logSwallowed("PdfEngine:open", e)
                temp?.delete()
                null
            }
        }
    }
}
