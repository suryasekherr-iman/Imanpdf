package com.iman.pdf.annot

import android.content.Context
import com.artifex.mupdf.fitz.Document
import com.artifex.mupdf.fitz.PDFDocument
import com.artifex.mupdf.fitz.PDFPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object MarkupEdit {
    /** A copy of [source] with [old] replaced by [new], or deleted when [new] is null. */
    suspend fun apply(context: Context, source: File, old: SavedMarkup, new: SavedMarkup?): File? =
        withContext(Dispatchers.IO) {
            var document: PDFDocument? = null
            try {
                val pdf = Document.openDocument(source.absolutePath) as? PDFDocument
                    ?: return@withContext null
                document = pdf
                val page = pdf.loadPage(old.page) as? PDFPage ?: return@withContext null
                try {
                    val annotation = page.annotations?.getOrNull(old.index)
                        ?: return@withContext null
                    if (new == null) {
                        page.deleteAnnotation(annotation)
                    } else {
                        if (new.color != old.color) {
                            annotation.setColor(
                                floatArrayOf(
                                    ((new.color shr 16) and 255) / 255f,
                                    ((new.color shr 8) and 255) / 255f,
                                    (new.color and 255) / 255f
                                )
                            )
                        }
                        if (new.opacity != old.opacity) annotation.setOpacity(new.opacity)
                        if (new.note != old.note) annotation.setContents(new.note)
                        annotation.update()
                    }
                    page.update()
                } finally { page.destroy() }
                val output = File(context.cacheDir, "annotated_${System.nanoTime()}.pdf")
                pdf.save(output.absolutePath, "garbage=compact,appearance=yes")
                output.takeIf { it.isFile && it.length() > 0 }
            } catch (e: Exception) {
                com.iman.pdf.logSwallowed("MarkupEdit:apply", e)
                null
            } finally {
                try { document?.destroy() } catch (e: Exception) { com.iman.pdf.logSwallowed("MarkupEdit:close", e) }
            }
        }
}
