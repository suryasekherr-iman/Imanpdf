package com.iman.pdf.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Backspace
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.FormatColorFill
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Highlight
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.StrikethroughS
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.iman.pdf.annot.AnnotController
import com.iman.pdf.annot.AnnotTool
import com.iman.pdf.annot.SignatureStore
import com.iman.pdf.annot.TextMark

private class ToolEntry(val tool: AnnotTool, val icon: ImageVector, val label: String)

private val toolEntries = listOf(
    ToolEntry(AnnotTool.HIGHLIGHT, Icons.Outlined.Highlight, "Highlight"),
    ToolEntry(AnnotTool.UNDERLINE, Icons.Outlined.FormatUnderlined, "Underline"),
    ToolEntry(AnnotTool.STRIKE, Icons.Outlined.StrikethroughS, "Strikethrough"),
    ToolEntry(AnnotTool.DRAW, Icons.Outlined.Draw, "Draw"),
    ToolEntry(AnnotTool.FILL, Icons.Outlined.FormatColorFill, "Fill"),
    ToolEntry(AnnotTool.TEXT, Icons.Outlined.TextFields, "Text"),
    ToolEntry(AnnotTool.NOTE, Icons.Outlined.StickyNote2, "Note"),
    ToolEntry(AnnotTool.SIGN, Icons.Outlined.Gesture, "Signature"),
    ToolEntry(AnnotTool.CHECK, Icons.Outlined.Check, "Tick"),
    ToolEntry(AnnotTool.CROSS, Icons.Outlined.Cancel, "Cross"),
    ToolEntry(AnnotTool.DATE, Icons.Outlined.CalendarToday, "Date"),
    ToolEntry(AnnotTool.ERASE, Icons.Outlined.Backspace, "Eraser")
)

private val symbolGroups = listOf(
    "Checks & bullets" to "✓ ✔ ☑ ✅ ✕ ✖ ✗ ✘ ❌ • · ‣ ⁃ ◦ ◉ ○ ◌ ● ◘ ◙ ▪ ▫ ■ □ ▢ ▣ ◆ ◇ ◈ ❖ ★ ☆ ✦ ✧ ✩ ✪ ✫ ✬ ✭ ✮ ✯ ✰".split(" "),
    "Currency" to "$ ¢ £ ¤ ¥ ֏ ؋ ৳ ฿ ៛ ₡ ₦ ₨ ₩ ₪ ₫ € ₭ ₮ ₯ ₰ ₱ ₲ ₳ ₴ ₵ ₶ ₷ ₸ ₹ ₺ ₻ ₼ ₽ ₾ ₿".split(" "),
    "Brackets & lines" to "( ) [ ] { } ⟨ ⟩ ⟪ ⟫ ⟦ ⟧ ⦃ ⦄ ⦗ ⦘ 「 」 『 』 【 】 〔 〕 〖 〗 | ¦ ‖ │ ┃ ┆ ┇ ┊ ┋ ╎ ╏ ─ ━ ┄ ┅ ┈ ┉ ╌ ╍ ╱ ╲ ╳".split(" "),
    "Math & science" to "- − × ÷ = ≠ ≈ ≡ ≢ ≤ ≥ < > ≪ ≫ ± ∓ √ ∛ ∜ ∞ π τ φ ω ∆ ∑ ∏ ∫ ∬ ∭ ∮ ∂ ∇ ∀ ∃ ∄ ∈ ∉ ∋ ∌ ∩ ∪ ⊂ ⊃ ⊆ ⊇ ∅ ⊕ ⊗ ⊥ ∥ ∟ ∠ ∡ ∢ ∴ ∵ ∝ ‰ ‱ ° ′ ″".split(" "),
    "Arrows" to "← ↑ → ↓ ↔ ↕ ↖ ↗ ↘ ↙ ↤ ↥ ↦ ↧ ⇐ ⇑ ⇒ ⇓ ⇔ ⇕ ⇖ ⇗ ⇘ ⇙ ➔ ➘ ➙ ➚ ➛ ➜ ➝ ➞ ➟ ➠ ➡ ➢ ➣ ➤ ➥ ➦ ➧ ➨ ➩ ➪ ➫ ➬ ➭ ➮ ➯ ➱ ➲ ➳ ➴ ➵ ➶ ➷ ➸ ➹ ➺ ➻ ➼ ➽ ➾ ↺ ↻ ⇄ ⇅ ⇆ ⇇ ⇈ ⇉ ⇊".split(" "),
    "Other signs" to "© ® ™ ℠ ℗ § ¶ † ‡ ※ ⁂ ⁕ ⁑ ⁎ ⁜ ‽ ⁇ ⁈ ⁉ ¡ ¿ № ℅ ℆ ℁ ℀ ℃ ℉ Ω ℧ K Å ℮ ℹ ℞ ℟ ℡ ℣ ℤ ℕ ℝ ℚ ℂ ℙ ♠ ♣ ♥ ♦ ♤ ♧ ♡ ♢ ♪ ♫ ♬ ♭ ♮ ♯".split(" ")
)

@Composable
fun AnnotToolbar(
    annot: AnnotController,
    onSaveAnnotations: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var confirmClose by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var customColorOpen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (annot.signature == null) {
            annot.signature = SignatureStore.load(context)
        }
    }

    val requestClose: () -> Unit = {
        if (annot.marks.isNotEmpty()) confirmClose = true else onClose()
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AnnotCapsule(annot, onSave = onSaveAnnotations, onClose = requestClose)
            AnnotCard(
                annot = annot,
                onOpenStudio = { customColorOpen = true },
                onClearAll = { confirmClear = true },
                onApply = onSaveAnnotations,
                onClose = requestClose
            )
        }
    }

    if (confirmClear) {
        ClearDialog(annot) { confirmClear = false }
    }

    if (customColorOpen) {
        PremiumColorPickerDialog(
            initialColor = annot.color,
            initialOpacity = annot.opacity,
            onDismiss = { customColorOpen = false },
            onApply = { color, opacity ->
                annot.color = color
                annot.opacity = opacity
                customColorOpen = false
            }
        )
    }

    if (annot.needSignature) {
        SignaturePadDialog(
            onSave = { data ->
                SignatureStore.save(context, data)
                annot.signature = data
                annot.needSignature = false
            },
            onDismiss = {
                annot.needSignature = false
                if (annot.signature == null) {
                    annot.select(AnnotTool.NONE)
                }
            }
        )
    }

    TextEntryDialogs(annot)

    if (confirmClose) {
        AlertDialog(
            onDismissRequest = { confirmClose = false },
            title = { Text("Unsaved marks") },
            text = { Text("Save your marks on this PDF, or discard them?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClose = false
                        onSaveAnnotations()
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        confirmClose = false
                        annot.clearAll()
                        onClose()
                    }
                ) {
                    Text("Discard")
                }
            }
        )
    }
}

private fun toggle(current: AnnotTool, wanted: AnnotTool): AnnotTool {
    return if (current == wanted) AnnotTool.NONE else wanted
}

/** The rounded bar: the tools scroll, while redo, undo, save and close stay in place. */
@Composable
private fun AnnotCapsule(annot: AnnotController, onSave: () -> Unit, onClose: () -> Unit) {
    val listState = rememberLazyListState()
    // Brings the active tool into view, also when it was chosen outside this bar.
    LaunchedEffect(annot.tool) {
        val at = toolEntries.indexOfFirst { it.tool == annot.tool }
        if (at < 0) return@LaunchedEffect
        val layout = listState.layoutInfo
        val fully = layout.visibleItemsInfo.any {
            it.index == at && it.offset >= 0 && it.offset + it.size <= layout.viewportEndOffset
        }
        if (!fully) listState.animateScrollToItem((at - 1).coerceAtLeast(0))
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                state = listState,
                modifier = Modifier.weight(1f).clip(CircleShape),
                verticalAlignment = Alignment.CenterVertically
            ) {
                itemsIndexed(toolEntries) { index, entry ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (index > 0) CapsuleDivider()
                        ToolButton(entry, annot.tool == entry.tool) {
                            annot.select(toggle(annot.tool, entry.tool))
                        }
                    }
                }
            }
            CapsuleDivider()
            CapsuleAction(Icons.AutoMirrored.Filled.Redo, "Redo", enabled = annot.canRedo) {
                annot.redo()
            }
            CapsuleAction(Icons.AutoMirrored.Filled.Undo, "Undo", enabled = annot.canUndo) {
                annot.undo()
            }
            CapsuleAction(
                Icons.Outlined.Save,
                "Save PDF",
                tint = MaterialTheme.colorScheme.primary,
                onClick = onSave
            )
            CapsuleAction(Icons.Filled.Close, "Close", onClick = onClose)
        }
    }
}

@Composable
private fun ToolButton(entry: ToolEntry, chosen: Boolean, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(width = 46.dp, height = 40.dp)
            .clip(CircleShape)
            .background(
                if (chosen) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
            )
            .semantics { selected = chosen },
        colors = IconButtonDefaults.iconButtonColors(
            contentColor = if (chosen) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
    ) {
        Icon(imageVector = entry.icon, contentDescription = entry.label)
    }
}

@Composable
private fun CapsuleDivider() {
    Box(
        modifier = Modifier
            .padding(horizontal = 2.dp)
            .width(1.dp)
            .height(22.dp)
            .background(MaterialTheme.colorScheme.outline)
    )
}

@Composable
private fun CapsuleAction(
    icon: ImageVector,
    label: String,
    enabled: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(40.dp),
        colors = IconButtonDefaults.iconButtonColors(
            contentColor = tint,
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
        )
    ) {
        Icon(icon, contentDescription = label)
    }
}

/** The options card. Its handle hides the options, to free the page while marking. */
@Composable
private fun AnnotCard(
    annot: AnnotController,
    onOpenStudio: () -> Unit,
    onClearAll: () -> Unit,
    onApply: () -> Unit,
    onClose: () -> Unit
) {
    var expanded by remember { mutableStateOf(true) }
    LaunchedEffect(annot.tool) { expanded = true }
    // The options may use about a third of the screen, so the page stays visible.
    val optionsHeight = (LocalConfiguration.current.screenHeightDp * 0.34f).dp

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clickable(role = Role.Button) { expanded = !expanded },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (expanded) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
                    contentDescription = if (expanded) "Hide options" else "Show options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AnimatedVisibility(visible = expanded) {
                // A new scroll state for each tool, so every tool starts at the top.
                val scroll = remember(annot.tool) { ScrollState(0) }
                Column(
                    modifier = Modifier
                        .heightIn(max = optionsHeight)
                        .verticalScroll(scroll)
                        .padding(bottom = 10.dp)
                ) {
                    AnnotOptions(annot, onOpenStudio)
                }
            }
            AnnotActions(
                onClearAll = onClearAll,
                onReset = { annot.resetStyle() },
                onApply = onApply,
                onClose = onClose
            )
        }
    }
}

@Composable
private fun ClearDialog(annot: AnnotController, onDone: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text("Clear all annotations?") },
        text = { Text("This removes all unsaved marks from this PDF.") },
        confirmButton = {
            TextButton(onClick = {
                annot.clearAll()
                onDone()
            }) { Text("Clear all") }
        },
        dismissButton = {
            TextButton(onClick = onDone) { Text("Cancel") }
        }
    )
}

/** The dialog for typing a text mark or note, with its symbol chooser. */
@Composable
private fun TextEntryDialogs(annot: AnnotController) {
    var symbolsOpen by remember { mutableStateOf(false) }
    var typed by remember { mutableStateOf("") }

    val place = annot.pendingText
    if (place != null) {
        AlertDialog(
            onDismissRequest = {
                typed = ""
                annot.pendingText = null
            },
            title = {
                Text(if (annot.tool == AnnotTool.NOTE) "Add note" else "Add text")
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = typed,
                        onValueChange = { typed = it },
                        placeholder = { Text("Type here") },
                        minLines = 2
                    )
                    TextButton(onClick = { symbolsOpen = true }) { Text("Insert symbol") }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val text = typed.trim()
                        if (text.isNotEmpty()) {
                            annot.add(
                                TextMark(
                                    page = place.page,
                                    x = place.x,
                                    y = place.y,
                                    text = text,
                                    color = annot.color,
                                    size = annot.textSize,
                                    boxed = annot.tool == AnnotTool.NOTE,
                                    opacity = annot.opacity,
                                    bold = annot.symbolBold,
                                    weight = annot.symbolWeight
                                )
                            )
                        }
                        typed = ""
                        annot.pendingText = null
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        typed = ""
                        annot.pendingText = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (symbolsOpen) {
        AlertDialog(
            onDismissRequest = { symbolsOpen = false },
            title = { Text("Choose a symbol") },
            text = {
                Column(modifier = Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                    symbolGroups.forEach { (heading, symbols) ->
                        Text(heading, style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                            symbols.forEach { symbol ->
                                TextButton(onClick = { typed += symbol }) { Text(symbol) }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { symbolsOpen = false }) { Text("Done") } }
        )
    }
}
