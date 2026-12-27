package com.example.notefix.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.notefix.engine.SymbolCategory
import com.example.notefix.engine.SymbolMaps
import com.example.notefix.ui.theme.LocalNoteFixColors
import com.example.notefix.ui.theme.SourceSerifMathFamily

internal data class PickerSymbol(
    val insertText: String,
    val label: String,
    val searchKey: String,
    val category: SymbolCategory,
)

internal fun buildPickerSymbols(): List<PickerSymbol> {
    val result = mutableListOf<PickerSymbol>()
    val seen = mutableSetOf<String>()

    fun add(insertText: String, label: String, command: String, category: SymbolCategory) {
        val cleaned = insertText.trim()
        if (cleaned.isEmpty() || cleaned == "abc" || !seen.add(cleaned)) return
        result.add(
            PickerSymbol(
                insertText = cleaned,
                label = label,
                searchKey = "$cleaned $label $command".lowercase(),
                category = category,
            )
        )
    }

    for (entry in SymbolMaps.SYMBOL_REFERENCE) {
        if (entry.symbol.trim() == "abc") continue
        if (entry.symbol.contains(" / ")) {
            val parts = entry.symbol.split(" / ").map { it.trim() }
            val cmdParts = entry.command.split(" / ").map { it.trim() }
            parts.forEachIndexed { idx, sym ->
                val cmd = cmdParts.getOrElse(idx) { entry.command }
                val label = if (parts.size == 2 && idx == 0) {
                    entry.label.lowercase()
                } else {
                    entry.label
                }
                add(sym, label, cmd, entry.category)
            }
        } else {
            val cleanInsert = when (entry.symbol) {
                "√x" -> "√"
                else -> entry.symbol
            }
            add(cleanInsert, entry.label, entry.command, entry.category)
        }
    }

    // Ensure key quick-insert symbols are always available
    add("°", "Degree", "\\degree", SymbolCategory.CHEMISTRY_UNITS)
    add("√", "Square root", "\\sqrt", SymbolCategory.OPERATORS)
    add("∅", "Empty set", "\\emptyset", SymbolCategory.CALCULUS_SETS)
    add("⊂", "Subset", "\\subset", SymbolCategory.CALCULUS_SETS)
    add("⊆", "Subset eq", "\\subseteq", SymbolCategory.CALCULUS_SETS)
    add("∴", "Therefore", "\\therefore", SymbolCategory.CALCULUS_SETS)
    add("∵", "Because", "\\because", SymbolCategory.CALCULUS_SETS)
    add("ℏ", "h-bar", "\\hbar", SymbolCategory.CHEMISTRY_UNITS)
    add("Å", "Angstrom", "\\angstrom", SymbolCategory.CHEMISTRY_UNITS)
    add("Ω", "Ohm", "\\ohm", SymbolCategory.CHEMISTRY_UNITS)
    return result
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SymbolPickerSheet(
    onDismiss: () -> Unit,
    onInsertSymbol: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(SymbolCategory.ALL) }

    val allSymbols = remember { buildPickerSymbols() }
    val categories = remember {
        listOf(
            SymbolCategory.ALL,
            SymbolCategory.GREEK,
            SymbolCategory.OPERATORS,
            SymbolCategory.ARROWS,
            SymbolCategory.CALCULUS_SETS,
            SymbolCategory.CHEMISTRY_UNITS,
            SymbolCategory.FONTS_STYLES,
        )
    }

    val filtered = remember(allSymbols, query, selectedCategory) {
        val q = query.trim().lowercase()
        allSymbols.filter { item ->
            if (selectedCategory != SymbolCategory.ALL && item.category != selectedCategory) {
                return@filter false
            }
            if (q.isEmpty()) return@filter true
            item.searchKey.contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.symbol_picker_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.symbol_picker_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("symbol_picker_close"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.action_cancel),
                        tint = cs.onSurfaceVariant,
                    )
                }
            }

            // Search box
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = {
                    Text(
                        text = stringResource(R.string.symbol_search_hint),
                        color = colors.textMuted,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = colors.textMuted,
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.clear_label),
                                tint = colors.textMuted,
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = cs.primary,
                    unfocusedBorderColor = cs.outline,
                    focusedContainerColor = cs.background,
                    unfocusedContainerColor = cs.background,
                    cursorColor = cs.primary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("symbol_picker_search"),
            )

            // Category pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                categories.forEach { cat ->
                    val active = selectedCategory == cat
                    Surface(
                        onClick = { selectedCategory = cat },
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) cs.primaryContainer else cs.surfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (active) cs.primary.copy(alpha = 0.35f) else cs.outline,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("symbol_picker_cat_${cat.name.lowercase()}"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)

            if (filtered.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp, horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.symbol_picker_empty, query),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                    TextButton(
                        onClick = {
                            query = ""
                            selectedCategory = SymbolCategory.ALL
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.symbol_empty_reset))
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 80.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 200.dp, max = 380.dp),
                ) {
                    items(
                        items = filtered,
                        key = { "${it.category.name}_${it.insertText}_${it.label}" },
                    ) { item ->
                        Surface(
                            onClick = { onInsertSymbol(item.insertText) },
                            shape = RoundedCornerShape(10.dp),
                            color = colors.mathBlockBg,
                            border = BorderStroke(1.dp, cs.outline),
                            modifier = Modifier
                                .heightIn(min = 64.dp)
                                .testTag("symbol_tile_${item.label.lowercase().replace(" ", "_")}"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = item.insertText,
                                    style = TextStyle(
                                        fontFamily = SourceSerifMathFamily,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = cs.onSurface,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                    ),
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
