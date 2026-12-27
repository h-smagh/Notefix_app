package com.example.notefix.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.notefix.ui.EditableItemKind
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
        glyph = "Ω",
        glyphFamily = SourceSerifMathFamily,
        titleRes = R.string.block_type_equation_title,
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

@Composable
fun BlockQuickInsertBar(
    onInsertKind: (EditableItemKind) -> Unit,
    testTagPrefix: String = "quick_add",
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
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
                Surface(
                    onClick = { onInsertKind(item.kind) },
                    shape = RoundedCornerShape(10.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outline),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .semantics { contentDescription = cd }
                        .testTag("${testTagPrefix}_${item.kind.name.lowercase()}"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        QuickBlockGlyph(
                            item = item,
                            tint = if (item.kind == EditableItemKind.EQUATION) cs.primary else cs.onSurface,
                        )
                    }
                }
            }
        }
    }
}
