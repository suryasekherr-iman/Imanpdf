package com.iman.pdf.pdf

import android.content.Context
import com.iman.pdf.data.StudentStore
import com.iman.pdf.data.StudyHighlight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Copies the saved highlights of an open PDF into Student Spaces. */
object StudentSync {
    private val types = arrayOf("Highlight", "Underline", "Strikethrough")

    suspend fun syncHighlights(context: Context, engine: PdfEngine, documentId: String, title: String) =
        withContext(Dispatchers.IO) {
            try {
                val items = ArrayList<StudyHighlight>()
                for (page in 0 until engine.pageCount) {
                    val marks = engine.savedMarkups(page)
                    if (marks.isEmpty()) continue
                    val lines = engine.textGlyphLines(page)
                    for (mark in marks) {
                        val text = mark.note.trim().ifEmpty { textUnder(mark, lines) }
                        if (text.isBlank()) continue
                        // Student Spaces counts pages from 1.
                        items += StudyHighlight("", title, page + 1, types[mark.kind.coerceIn(0, 2)], text)
                    }
                }
                StudentStore(context).replaceHighlights(documentId, title, items)
            } catch (e: Exception) {
                com.iman.pdf.logSwallowed("StudentSync", e)
            }
        }

    private fun textUnder(mark: com.iman.pdf.annot.SavedMarkup, lines: List<List<TextGlyph>>): String {
        val out = StringBuilder()
        for (line in lines) {
            var added = false
            for (g in line) {
                val cx = (g.left + g.right) / 2
                val cy = (g.top + g.bottom) / 2
                if (mark.areas.any { cx >= it.left && cx <= it.right && cy >= it.top && cy <= it.bottom }) {
                    out.appendCodePoint(g.code); added = true
                }
            }
            if (added) out.append(' ')
        }
        return out.toString().trim()
    }
}
