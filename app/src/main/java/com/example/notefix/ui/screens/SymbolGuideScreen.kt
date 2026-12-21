package com.example.notefix.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.notefix.data.ClipboardHelper
import com.example.notefix.engine.SymbolCategory
import com.example.notefix.engine.SymbolEntry
import com.example.notefix.engine.SymbolMaps
import com.example.notefix.ui.theme.JetBrainsMonoFamily
import com.example.notefix.ui.theme.LocalNoteFixColors
import com.example.notefix.ui.theme.SourceSerifMathFamily
import kotlinx.coroutines.delay

@Composable
fun SymbolGuideScreen(
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current

    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(SymbolCategory.ALL) }
    var copiedCommand by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(copiedCommand) {
        if (copiedCommand != null) {
            delay(1500)
            copiedCommand = null
        }
    }

    val filtered = remember(query, category) {
        val q = query.trim().lowercase()
        SymbolMaps.SYMBOL_REFERENCE.filter { entry ->
            if (category != SymbolCategory.ALL && entry.category != category) return@filter false
            if (q.isEmpty()) return@filter true
            entry.command.lowercase().contains(q) ||
                entry.label.lowercase().contains(q) ||
                entry.symbol.lowercase().contains(q) ||
                entry.example.lowercase().contains(q)
        }
    }

    val copiedFormat = stringResource(R.string.snackbar_copied_symbol)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.symbol_guide_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = cs.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.symbol_guide_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                    )
                }

                // Search field
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("symbol_search_input"),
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
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = cs.primary,
                        unfocusedBorderColor = cs.outline,
                        focusedContainerColor = cs.surface,
                        unfocusedContainerColor = cs.surface,
                    ),
                )

                // Category tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(cs.surfaceVariant)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        SymbolCategory.entries.forEach { cat ->
                            val isActive = category == cat
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (isActive) colors.segmentActive else cs.surfaceVariant)
                                    .clickable { category = cat }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("symbol_cat_${cat.name.lowercase()}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (isActive) cs.onSurface else cs.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outline),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "No symbols match \"$query\" in ${category.label}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = {
                                query = ""
                                category = SymbolCategory.ALL
                            },
                            border = BorderStroke(1.dp, cs.outline),
                            modifier = Modifier.testTag("symbol_reset_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.symbol_empty_reset),
                                color = cs.onSurface,
                            )
                        }
                    }
                }
            }
        } else {
            itemsIndexed(
                items = filtered,
                key = { _, entry -> "${entry.category.name}-${entry.command}" },
            ) { index, entry ->
                val isCopied = copiedCommand == entry.command
                val isFirst = index == 0
                val isLast = index == filtered.lastIndex
                val shape = when {
                    isFirst && isLast -> RoundedCornerShape(12.dp)
                    isFirst -> RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
                    isLast -> RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
                    else -> RoundedCornerShape(0.dp)
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = shape,
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outline),
                ) {
                    Column {
                        SymbolRow(
                            entry = entry,
                            isCopied = isCopied,
                            onCopy = {
                                if (ClipboardHelper.copyPlainText(context, entry.symbol, entry.label)) {
                                    copiedCommand = entry.command
                                    onShowMessage(String.format(copiedFormat, entry.symbol))
                                }
                            },
                        )
                        if (!isLast) {
                            HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun SymbolRow(
    entry: SymbolEntry,
    isCopied: Boolean,
    onCopy: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCopy)
            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Unicode output badge
        Box(
            modifier = Modifier
                .width(52.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.mathBlockBg)
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = entry.symbol,
                style = TextStyle(
                    fontFamily = SourceSerifMathFamily,
                    fontSize = 18.sp,
                    color = cs.onSurface,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Details
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = entry.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = entry.command,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.5.sp,
                        color = cs.primary,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = entry.example,
                style = TextStyle(
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    color = colors.textMuted,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        IconButton(onClick = onCopy) {
            Icon(
                imageVector = if (isCopied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                contentDescription = "Copy ${entry.label} symbol ${entry.symbol}",
                modifier = Modifier.size(18.dp),
                tint = if (isCopied) cs.primary else colors.textMuted,
            )
        }
    }
}
