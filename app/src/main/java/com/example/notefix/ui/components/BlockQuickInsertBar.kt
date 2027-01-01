package com.example.notefix.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.HorizontalRule
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.notefix.ui.EditableItemKind
import com.example.notefix.ui.theme.LocalNoteFixColors
import com.example.notefix.ui.theme.PlusJakartaSansFamily
import com.example.notefix.ui.theme.SourceSerifMathFamily

private data class QuickBlockIcon(
    val kind: EditableItemKind,
    val glyph: String? = null,
    val glyphFamily: FontFamily = PlusJakartaSansFamily,
    val icon: ImageVector? = null,
    val titleRes: Int,
)

private val QUICK_BLOCK_ICONS = listOf(
    QuickBlockIcon(
        kind = EditableItemKind.PARAGRAPH,
        glyph = "¶",
        glyphFamily = SourceSerifMathFamily,
        titleRes = R.string.block_type_paragraph_title,
    ),
    QuickBlockIcon(
        kind = EditableItemKind.HEADING,
        glyph = "H",
        glyphFamily = PlusJakartaSansFamily,
        titleRes = R.string.block_type_heading_title,
    ),
    QuickBlockIcon(
        kind = EditableItemKind.QUOTE,
        icon = Icons.Outlined.FormatQuote,
        titleRes = R.string.block_type_quote_title,
    ),
    QuickBlockIcon(
        kind = EditableItemKind.TABLE,
        icon = Icons.Outlined.TableChart,
        titleRes = R.string.block_type_table_title,
    ),
    QuickBlockIcon(
        kind = EditableItemKind.EQUATION,
        glyph = "±",
        glyphFamily = SourceSerifMathFamily,
        titleRes = R.string.block_type_equation_title,
    ),
    QuickBlockIcon(
        kind = EditableItemKind.IMAGE,
        icon = Icons.Outlined.Image,
        titleRes = R.string.block_type_image_title,
    ),
    QuickBlockIcon(
        kind = EditableItemKind.DIVIDER,
        icon = Icons.Outlined.HorizontalRule,
        titleRes = R.string.block_type_divider_title,
    ),
)

@Composable
private fun QuickBlockGlyph(
    item: QuickBlockIcon,
    tint: Color,
) {
    if (item.glyph != null) {
        Text(
            text = item.glyph,
            style = TextStyle(
                fontFamily = item.glyphFamily,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = tint,
            ),
        )
    } else if (item.icon != null) {
        Icon(
            imageVector = item.icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp),
        )
    }
}

internal fun quickBlockTitleRes(kind: EditableItemKind): Int =
    QUICK_BLOCK_ICONS.first { it.kind == kind }.titleRes

@Composable
internal fun QuickBlockGlyphForKind(
    kind: EditableItemKind,
    tint: Color,
) {
    val item = remember(kind) { QUICK_BLOCK_ICONS.first { it.kind == kind } }
    QuickBlockGlyph(item = item, tint = tint)
}

@Composable
fun BlockQuickInsertBar(
    onInsertKind: (EditableItemKind) -> Unit,
    testTagPrefix: String = "quick_add",
    draggingKind: EditableItemKind? = null,
    showDragHint: Boolean = false,
    onDragInsertStart: ((kind: EditableItemKind, rootPosition: Offset) -> Unit)? = null,
    onDragInsertMove: ((rootPosition: Offset) -> Unit)? = null,
    onDragInsertEnd: (() -> Unit)? = null,
    onDragInsertCancel: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val latestOnDragStart by rememberUpdatedState(onDragInsertStart)
    val latestOnDragMove by rememberUpdatedState(onDragInsertMove)
    val latestOnDragEnd by rememberUpdatedState(onDragInsertEnd)
    val latestOnDragCancel by rememberUpdatedState(onDragInsertCancel)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QUICK_BLOCK_ICONS.forEach { item ->
                val cd = stringResource(R.string.cd_quick_add_block, stringResource(item.titleRes))
                val isBeingDragged = draggingKind == item.kind
                var iconRootOrigin by remember { mutableStateOf(Offset.Zero) }
                val shape = RoundedCornerShape(10.dp)

                Surface(
                    shape = shape,
                    color = if (isBeingDragged) cs.primaryContainer else cs.surface,
                    border = BorderStroke(
                        1.dp,
                        if (isBeingDragged) cs.primary else cs.outline,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .alpha(if (isBeingDragged) 0.55f else 1f)
                        .onGloballyPositioned { iconRootOrigin = it.positionInRoot() }
                        .clip(shape)
                        .clickable { onInsertKind(item.kind) }
                        .then(
                            if (onDragInsertStart != null) {
                                Modifier.pointerInput(item.kind) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { localOffset ->
                                            latestOnDragStart?.invoke(item.kind, iconRootOrigin + localOffset)
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            latestOnDragMove?.invoke(iconRootOrigin + change.position)
                                        },
                                        onDragEnd = {
                                            latestOnDragEnd?.invoke()
                                        },
                                        onDragCancel = {
                                            latestOnDragCancel?.invoke()
                                        },
                                    )
                                }
                            } else {
                                Modifier
                            }
                        )
                        .semantics {
                            role = Role.Button
                            contentDescription = cd
                        }
                        .testTag("${testTagPrefix}_${item.kind.name.lowercase()}"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        QuickBlockGlyph(
                            item = item,
                            tint = if (item.kind == EditableItemKind.EQUATION || isBeingDragged) {
                                cs.primary
                            } else {
                                cs.onSurface
                            },
                        )
                    }
                }
            }
        }
        if (showDragHint) {
            Text(
                text = stringResource(R.string.editor_quick_add_hint),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
            )
        }
    }
}

@Composable
fun BlockKindDragGhost(
    kind: EditableItemKind,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val item = remember(kind) { QUICK_BLOCK_ICONS.first { it.kind == kind } }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = cs.primary,
        shadowElevation = 10.dp,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickBlockGlyph(item = item, tint = cs.onPrimary)
            Text(
                text = stringResource(item.titleRes),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = cs.onPrimary,
            )
        }
    }
}
