package com.iman.pdf.pdf

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class PdfRenderCacheTest {

    @Test
    fun repeatedPageRenderUsesCacheAndAnnotationRevisionGetsFreshPixels() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = createPdf(context)
        val engine = PdfEngine.open(context, Uri.fromFile(file))
        assertTrue("Generated PDF should open", engine != null)

        try {
            val pdf = requireNotNull(engine)
            assertTrue("The viewer must allow a visible page to render", pdf.maxRenderWidth >= 720)
            assertFalse("An untouched page must not be reported as cached", pdf.isPageRendered(1, 720))

            val first = pdf.renderPageCached(0, 720, revision = 0)
            assertTrue("Rendered page should have real pixels", first.width > 0 && first.height > 0)
            assertTrue("Rendered page should be present in the LRU cache", pdf.isPageRendered(0, 720, 0))

            val repeated = pdf.renderPageCached(0, 720, revision = 0)
            assertSame("An identical request should reuse the same Bitmap", first, repeated)

            val updated = pdf.renderPageCached(0, 720, revision = 1)
            assertNotSame(
                "A new annotation revision must not reuse stale page pixels",
                first,
                updated
            )
            assertTrue("The updated revision should be cached", pdf.isPageRendered(0, 720, 1))
        } finally {
            engine?.close()
            file.delete()
        }
    }

    private fun createPdf(context: Context): File {
        val file = File(context.cacheDir, "render_cache_${System.nanoTime()}.pdf")
        val document = PdfDocument()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 24f }
        try {
            for (number in 1..2) {
                val page = document.startPage(
                    PdfDocument.PageInfo.Builder(595, 842, number).create()
                )
                page.canvas.drawText("PDF render cache test page $number", 40f, 80f, paint)
                document.finishPage(page)
            }
            file.outputStream().use(document::writeTo)
        } finally {
            document.close()
        }
        return file
    }
}
