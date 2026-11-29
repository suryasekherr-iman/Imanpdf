package com.iman.pdf.ui

import android.content.Context
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.iman.pdf.annot.AnnotController
import com.iman.pdf.annot.Pick

/** Connects the page menu of highlights to saving, the toolbar and the comment dialog. */
@Composable
internal fun ViewerMarkup(annot: AnnotController, saving: ViewerSaving, onEdited: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("markup_style", Context.MODE_PRIVATE) }
    SideEffect {
        annot.stylePrefs = prefs
        annot.savedEditor = { old, new -> saving.editSaved(old, new) }
    }

    LaunchedEffect(annot.tool, annot.color, annot.opacity) { annot.rememberToolStyle() }

    // A picked saved mark is out of date once the file has changed.
    LaunchedEffect(saving.annotationRevision) { annot.pick = null }

    // Show Save and Undo after a change made from the page menu.
    val edited by rememberUpdatedState(onEdited)
    LaunchedEffect(annot.menuEdits) { if (annot.menuEdits > 0) edited() }

    val target = annot.noteFor
    if (target != null) {
        var note by remember(target) {
            mutableStateOf(
                when (target) {
                    is Pick.Pending -> target.mark.note
                    is Pick.Saved -> target.markup.note
                    is Pick.Text -> ""
                }
            )
        }
        AlertDialog(
            onDismissRequest = { annot.noteFor = null },
            title = { Text("Comment") },
            text = {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    placeholder = { Text("Add a comment") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    annot.noteFor = null
                    annot.restyle(target, newNote = note.trim())
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { annot.noteFor = null }) { Text("Cancel") }
            }
        )
    }
}
