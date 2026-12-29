package com.example.notefix.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Toc
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.notefix.ui.OutlineEntry
import com.example.notefix.ui.theme.LocalNoteFixColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteOutlineModalSheet(
    entries: List<OutlineEntry>,
    activeItemId: Long?,
    onSelectEntry: (OutlineEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surface,
        tonalElevation = 0.dp,
        modifier = Modifier.testTag("outline_modal_sheet"),
    ) {
        NoteOutlineListContent(
            entries = entries,
            activeItemId = activeItemId,
            onSelectEntry = onSelectEntry,
            showCloseButton = false,
            onDismiss = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 440.dp)
                .navigationBarsPadding(),
        )
    }
}

@Composable
fun NoteOutlineSideDrawer(
    visible: Boolean,
    entries: List<OutlineEntry>,
    activeItemId: Long?,
    onSelectEntry: (OutlineEntry) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(140)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.22f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    )
                    .testTag("outline_drawer_scrim"),
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            ) + fadeIn(tween(160)),
            exit = slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            ) + fadeOut(tween(120)),
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            Row(
                modifier = Modifier
                    .width(308.dp)
                    .fillMaxHeight(),
            ) {
                VerticalDivider(color = cs.outline, thickness = 1.dp)
                Surface(
                    color = cs.surface,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("outline_side_drawer"),
                ) {
                    NoteOutlineListContent(
                        entries = entries,
                        activeItemId = activeItemId,
                        onSelectEntry = onSelectEntry,
                        showCloseButton = true,
                        onDismiss = onDismiss,
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteOutlineListContent(
    entries: List<OutlineEntry>,
    activeItemId: Long?,
    onSelectEntry: (OutlineEntry) -> Unit,
    showCloseButton: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val minLevel = remember(entries) { entries.minOfOrNull { it.level } ?: 1 }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 18.dp,
                    end = if (showCloseButton) 6.dp else 18.dp,
                    top = if (showCloseButton) 12.dp else 2.dp,
                    bottom = 12.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Toc,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = stringResource(R.string.editor_outline_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = cs.onSurface,
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = cs.surfaceVariant,
            ) {
                Text(
                    text = if (entries.size == 1) {
                        stringResource(R.string.editor_outline_count_single)
                    } else {
                        stringResource(R.string.editor_outline_count_plural, entries.size)
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Medium,
                    ),
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            if (showCloseButton) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("outline_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_close_outline),
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)

        if (entries.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
            ) {
                Text(
                    text = stringResource(R.string.editor_outline_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(
                    items = entries,
                    key = { it.itemId },
                ) { entry ->
                    val isActive = entry.itemId == activeItemId
                    val relativeDepth = (entry.level - minLevel).coerceIn(0, 3)
                    val isTopLevel = relativeDepth == 0

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isActive) cs.primaryContainer.copy(alpha = 0.65f) else Color.Transparent,
                        border = if (isActive) {
                            BorderStroke(1.dp, cs.primary.copy(alpha = 0.28f))
                        } else {
                            null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button) { onSelectEntry(entry) }
                            .testTag("outline_item_${entry.itemId}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(
                                    start = (10 + relativeDepth * 14).dp,
                                    end = 12.dp,
                                    top = 10.dp,
                                    bottom = 10.dp,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = when {
                                    isActive -> cs.primary
                                    isTopLevel -> cs.primaryContainer
                                    else -> cs.surfaceVariant
                                },
                            ) {
                                Text(
                                    text = "H${entry.level}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.5.sp,
                                    ),
                                    color = when {
                                        isActive -> cs.onPrimary
                                        isTopLevel -> cs.onPrimaryContainer
                                        else -> cs.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            Text(
                                text = entry.title,
                                style = if (isTopLevel) {
                                    MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                } else {
                                    MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                },
                                color = if (isActive) cs.primary else cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (isActive) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(cs.primary),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
