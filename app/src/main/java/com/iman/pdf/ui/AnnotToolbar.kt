package com.iman.pdf.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material.icons.outlined.StrikethroughS
import androidx.compose.material.icons.outlined.Backspace
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.FormatColorFill
import androidx.compose.material.icons.outlined.Highlight
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.iman.pdf.annot.AnnotController
import com.iman.pdf.annot.AnnotTool
import com.iman.pdf.annot.SignatureStore
import com.iman.pdf.annot.TextMark

private val palette = listOf(
    0xFF000000.toInt(), 0xFF69D923.toInt(), 0xFFFFC928.toInt(), 0xFFFF7900.toInt(),
    0xFFE33124.toInt(), 0xFFA12C88.toInt(), 0xFF28D4E8.toInt(), 0xFF00875A.toInt(),
    0xFFFFF176.toInt(), 0xFFFFC09F.toInt(), 0xFFF47B9B.toInt(), 0xFFE56CF0.toInt(),
    0xFFFFFFFF.toInt(), 0xFFCCCCCC.toInt(), 0xFFAAAAAA.toInt(), 0xFF777777.toInt(),
    0xFF444444.toInt(), 0xFF3D5AFE.toInt()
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
    var symbolsOpen by remember { mutableStateOf(false) }
    var typed by remember { mutableStateOf("") }
    var customColorOpen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (annot.signature == null) {
            annot.signature = SignatureStore.load(context)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToolButton(Icons.Outlined.Highlight, annot.tool == AnnotTool.HIGHLIGHT) {
                    annot.select(toggle(annot.tool, AnnotTool.HIGHLIGHT))
                }
                ToolButton(Icons.Outlined.FormatUnderlined, annot.tool == AnnotTool.UNDERLINE) {
                    annot.select(toggle(annot.tool, AnnotTool.UNDERLINE))
                }
                ToolButton(Icons.Outlined.StrikethroughS, annot.tool == AnnotTool.STRIKE) {
                    annot.select(toggle(annot.tool, AnnotTool.STRIKE))
                }
                ToolButton(Icons.Outlined.Draw, annot.tool == AnnotTool.DRAW) {
                    annot.select(toggle(annot.tool, AnnotTool.DRAW))
                }
                ToolButton(Icons.Outlined.FormatColorFill, annot.tool == AnnotTool.FILL) {
                    annot.select(toggle(annot.tool, AnnotTool.FILL))
                }
                ToolButton(Icons.Outlined.TextFields, annot.tool == AnnotTool.TEXT) {
                    annot.select(toggle(annot.tool, AnnotTool.TEXT))
                }
                ToolButton(Icons.Outlined.StickyNote2, annot.tool == AnnotTool.NOTE) {
                    annot.select(toggle(annot.tool, AnnotTool.NOTE))
                }
                ToolButton(Icons.Outlined.Gesture, annot.tool == AnnotTool.SIGN) {
                    annot.select(toggle(annot.tool, AnnotTool.SIGN))
                }
                ToolButton(Icons.Outlined.Check, annot.tool == AnnotTool.CHECK) {
                    annot.select(toggle(annot.tool, AnnotTool.CHECK))
                }
                ToolButton(Icons.Outlined.Cancel, annot.tool == AnnotTool.CROSS) {
                    annot.select(toggle(annot.tool, AnnotTool.CROSS))
                }
                ToolButton(Icons.Outlined.CalendarToday, annot.tool == AnnotTool.DATE) {
                    annot.select(toggle(annot.tool, AnnotTool.DATE))
                }
                ToolButton(Icons.Outlined.Backspace, annot.tool == AnnotTool.ERASE) {
                    annot.select(toggle(annot.tool, AnnotTool.ERASE))
                }
            }
            IconButton(
                onClick = { annot.redo() },
                enabled = annot.canRedo,
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo")
            }
            IconButton(
                onClick = { annot.undo() },
                enabled = annot.canUndo,
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
            }
            IconButton(
                onClick = { onSaveAnnotations() },
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Icon(Icons.Outlined.Save, contentDescription = "Save PDF")
            }
            IconButton(
                onClick = {
                    if (annot.marks.isNotEmpty()) {
                        confirmClose = true
                    } else {
                        onClose()
                    }
                },
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Close")
            }
        }

        if (annot.tool != AnnotTool.NONE && annot.tool != AnnotTool.ERASE) {
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Color", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(onClick = { customColorOpen = true }) {
                        Box(
                            modifier = Modifier.size(20.dp).clip(CircleShape)
                                .background(Color(annot.color))
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )
                        Text("  Open Color Studio  ›")
                    }
                }
                Text(
                    "#" + "%06X".format(0xFFFFFF and annot.color),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val textTool = annot.tool == AnnotTool.HIGHLIGHT ||
                    annot.tool == AnnotTool.UNDERLINE || annot.tool == AnnotTool.STRIKE
                palette.chunked(if (textTool) palette.size else 6).forEach { colorRow ->
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .then(if (textTool) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
                            .padding(vertical = 3.dp),
                        horizontalArrangement = if (textTool) Arrangement.spacedBy(10.dp)
                            else Arrangement.SpaceEvenly
                    ) {
                        colorRow.forEach { argb ->
                            val chosen = annot.color == argb
                            Box(
                                modifier = Modifier.size(32.dp).clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (chosen) 3.dp else 1.dp,
                                        color = if (chosen) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape
                                    )
                                    .clickable { annot.color = argb }
                            )
                        }
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Opacity", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${(annot.opacity.coerceIn(0.05f, 1f) * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = annot.opacity.coerceIn(0.05f, 1f),
                            onValueChange = { annot.opacity = it },
                            valueRange = 0.05f..1f
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("0%", style = MaterialTheme.typography.labelSmall)
                            Text("100%", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Transparency", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${((1f - annot.opacity.coerceIn(0.05f, 1f)) * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = 1f - annot.opacity.coerceIn(0.05f, 1f),
                            onValueChange = { annot.opacity = 1f - it },
                            valueRange = 0f..0.95f
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("0%", style = MaterialTheme.typography.labelSmall)
                            Text("100%", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        if (annot.tool == AnnotTool.SIGN) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Signature thickness", style = MaterialTheme.typography.labelMedium)
                Slider(value = annot.strokeWidth, onValueChange = { annot.strokeWidth = it },
                    valueRange = 0.002f..0.014f, modifier = Modifier.padding(start = 8.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Tap on the page to place your signature",
                    style = MaterialTheme.typography.labelMedium
                )
                TextButton(onClick = { annot.needSignature = true }) {
                    Text("Change")
                }
            }
        }

        if (annot.tool == AnnotTool.ERASE) {
            Text(
                "Tap a mark to erase it",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        if (annot.tool == AnnotTool.CHECK || annot.tool == AnnotTool.CROSS) {
            Text(
                "Tap on the page to place the mark",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        if (annot.tool == AnnotTool.FILL) {
            Text("Drag on the PDF to fill a rectangular area", style = MaterialTheme.typography.labelMedium)
        }

        if (annot.tool == AnnotTool.DRAW) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Thickness", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = annot.strokeWidth,
                    onValueChange = { annot.strokeWidth = it },
                    valueRange = 0.002f..0.014f,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
        }

        if (annot.tool == AnnotTool.TEXT || annot.tool == AnnotTool.NOTE || annot.tool == AnnotTool.DATE) {
            if (annot.tool == AnnotTool.TEXT) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { annot.symbolBold = !annot.symbolBold }) {
                        Text(if (annot.symbolBold) "Bold symbols" else "Regular symbols")
                    }
                    Text("Weight", style = MaterialTheme.typography.labelMedium)
                    Slider(value = annot.symbolWeight, onValueChange = { annot.symbolWeight = it },
                        valueRange = 0.5f..1.8f, modifier = Modifier.weight(1f))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Text size", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = annot.textSize,
                    onValueChange = { annot.textSize = it },
                    valueRange = 0.02f..0.07f,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { confirmClear = true }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.Backspace, contentDescription = null)
                Text(" Clear All")
            }
            TextButton(onClick = { annot.select(annot.tool) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.automirrored.filled.Undo, contentDescription = null)
                Text(" Reset")
            }
            androidx.compose.material3.Button(
                onClick = onSaveAnnotations,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.Save, contentDescription = null)
                Text(" Apply")
            }
            TextButton(
                onClick = {
                    if (annot.marks.isNotEmpty()) confirmClose = true else onClose()
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Close, contentDescription = null)
                Text(" Close")
            }
        }
    }


    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear all annotations?") },
            text = { Text("This removes all unsaved marks from this PDF.") },
            confirmButton = {
                TextButton(onClick = {
                    annot.clearAll()
                    confirmClear = false
                }) { Text("Clear all") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            }
        )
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

@Composable
private fun ToolButton(
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .clip(CircleShape)
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    Color.Transparent
                }
            ),
        colors = IconButtonDefaults.iconButtonColors(
            contentColor = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null
        )
    }
}
