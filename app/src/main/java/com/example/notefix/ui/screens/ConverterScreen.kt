package com.example.notefix.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.notefix.data.ClipboardHelper
import com.example.notefix.engine.FixOptions
import com.example.notefix.engine.NotePresets
import com.example.notefix.engine.OutputMode
import com.example.notefix.ui.NoteFixUiState
import com.example.notefix.ui.OutputViewMode
import com.example.notefix.ui.components.NotePreview
import com.example.notefix.ui.theme.JetBrainsMonoFamily
import com.example.notefix.ui.theme.LocalNoteFixColors
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConverterScreen(
    state: NoteFixUiState,
    onChangeInput: (String) -> Unit,
    onSelectPreset: (String) -> Unit,
    onClearInput: () -> Unit,
    onLoadDefault: () -> Unit,
    onChangeOptions: (FixOptions) -> Unit,
    onSelectOutputMode: (OutputMode) -> Unit,
    onSelectOutputViewMode: (OutputViewMode) -> Unit,
    onResetAll: () -> Unit,
    onSaveToFile: () -> Unit,
    onSavePdf: () -> Unit,
    onSaveImage: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    var plainCopied by remember { mutableStateOf(false) }

    LaunchedEffect(plainCopied) {
        if (plainCopied) {
            delay(1800)
            plainCopied = false
        }
    }

    val emptyClipboardMsg = stringResource(R.string.snackbar_nothing_to_paste)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hero intro
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.hero_title),
                style = MaterialTheme.typography.headlineMedium,
                color = cs.onBackground,
            )
            Text(
                text = stringResource(R.string.hero_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
            )
        }

        // Toolbar: Presets + Output mode segmented control + Inline checkboxes
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Presets row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "${stringResource(R.string.examples_label)}:",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(cs.surfaceVariant)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    NotePresets.ALL.forEach { preset ->
                        val isActive = state.activePresetId == preset.id
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (isActive) colors.segmentActive else cs.surfaceVariant)
                                .clickable { onSelectPreset(preset.id) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("preset_${preset.id}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = preset.shortLabel,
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

            // Output mode segmented control
            OutputModeSegmentedControl(
                selected = state.options.outputMode,
                onSelect = onSelectOutputMode,
            )

            // Inline conversion option toggles
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                OptionCheckboxItem(
                    label = stringResource(R.string.option_scripts),
                    checked = state.options.convertScripts,
                    testTag = "opt_scripts",
                    onToggle = {
                        onChangeOptions(state.options.copy(convertScripts = !state.options.convertScripts))
                    },
                )
                OptionCheckboxItem(
                    label = stringResource(R.string.option_citations),
                    checked = state.options.stripCitations,
                    testTag = "opt_citations",
                    onToggle = {
                        onChangeOptions(state.options.copy(stripCitations = !state.options.stripCitations))
                    },
                )
                OptionCheckboxItem(
                    label = stringResource(R.string.option_tables),
                    checked = state.options.formatTables,
                    testTag = "opt_tables",
                    onToggle = {
                        onChangeOptions(state.options.copy(formatTables = !state.options.formatTables))
                    },
                )
                OptionCheckboxItem(
                    label = stringResource(R.string.option_bold_italic),
                    checked = state.options.preserveBoldItalic,
                    testTag = "opt_bold_italic",
                    onToggle = {
                        onChangeOptions(state.options.copy(preserveBoldItalic = !state.options.preserveBoldItalic))
                    },
                )
            }
        }

        HorizontalDivider(color = cs.outline, thickness = 1.dp)

        // Responsive workspace: stacked on Compact, 2-column side-by-side on Medium/Expanded
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWide = maxWidth >= 760.dp

            val inputPane: @Composable (Modifier) -> Unit = { paneMod ->
                InputEditorPane(
                    rawInput = state.rawInput,
                    lineCount = state.lineCount,
                    hasContent = state.hasContent,
                    onChangeInput = onChangeInput,
                    onPaste = {
                        val pasted = ClipboardHelper.readPlainText(context)
                        if (!pasted.isNullOrEmpty()) {
                            onChangeInput(pasted)
                        } else {
                            onShowMessage(emptyClipboardMsg)
                        }
                    },
                    onClear = onClearInput,
                    modifier = paneMod,
                )
            }

            val outputPane: @Composable (Modifier) -> Unit = { paneMod ->
                OutputViewerPane(
                    state = state,
                    plainCopied = plainCopied,
                    onSelectViewMode = onSelectOutputViewMode,
                    onCopyPlain = {
                        val text = if (state.options.outputMode == OutputMode.MARKDOWN) {
                            state.result.markdown
                        } else {
                            state.result.plainText
                        }
                        if (ClipboardHelper.copyPlainText(context, text, "NoteFix Plain Note")) {
                            plainCopied = true
                        }
                    },
                    onSaveToFile = onSaveToFile,
                    onSavePdf = onSavePdf,
                    onSaveImage = onSaveImage,
                    onShare = {
                        ClipboardHelper.shareText(context, state.exportPayload, "Fixed Note")
                    },
                    onLoadDefault = onLoadDefault,
                    modifier = paneMod,
                )
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    inputPane(Modifier.weight(1f))
                    outputPane(Modifier.weight(1f))
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    inputPane(Modifier.fillMaxWidth())
                    outputPane(Modifier.fillMaxWidth())
                }
            }
        }

        // Quiet unboxed live stats bar
        StatsBar(state = state)

        HorizontalDivider(color = cs.outline, thickness = 1.dp, modifier = Modifier.padding(top = 6.dp))

        // Footer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.footer_privacy),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                textAlign = TextAlign.Center,
            )
            TextButton(
                onClick = onResetAll,
                modifier = Modifier.testTag("reset_sample_button"),
            ) {
                Text(
                    text = stringResource(R.string.reset_sample_options),
                    style = MaterialTheme.typography.labelMedium.copy(
                        textDecoration = TextDecoration.Underline,
                    ),
                    color = cs.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun OutputModeSegmentedControl(
    selected: OutputMode,
    onSelect: (OutputMode) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val items = listOf(
        OutputMode.UNICODE to stringResource(R.string.output_unicode_short),
        OutputMode.RICHTEXT to stringResource(R.string.output_richtext_short),
        OutputMode.MARKDOWN to stringResource(R.string.output_markdown_short),
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(cs.surfaceVariant)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items.forEach { (mode, label) ->
            val isActive = selected == mode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (isActive) cs.primary else cs.surfaceVariant)
                    .clickable { onSelect(mode) }
                    .padding(horizontal = 8.dp, vertical = 8.dp)
                    .testTag("output_mode_${mode.name.lowercase()}"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (isActive) cs.onPrimary else cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun OptionCheckboxItem(
    label: String,
    checked: Boolean,
    testTag: String,
    onToggle: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onToggle)
            .padding(end = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(
                checkedColor = cs.primary,
                checkmarkColor = cs.onPrimary,
                uncheckedColor = cs.onSurfaceVariant,
            ),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = cs.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun InputEditorPane(
    rawInput: String,
    lineCount: Int,
    hasContent: Boolean,
    onChangeInput: (String) -> Unit,
    onPaste: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val shape = RoundedCornerShape(12.dp)

    Surface(
        modifier = modifier,
        shape = shape,
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outline),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Pane header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.headerSurface)
                    .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.raw_note_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (hasContent) {
                        Text(
                            text = "· $lineCount ${if (lineCount == 1) "line" else "lines"}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = colors.textMuted,
                            maxLines = 1,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onPaste,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("paste_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentPaste,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = cs.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.paste_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onClear,
                        enabled = hasContent,
                        modifier = Modifier.testTag("clear_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.clear_label),
                            modifier = Modifier.size(18.dp),
                            tint = if (hasContent) colors.danger else colors.textMuted.copy(alpha = 0.4f),
                        )
                    }
                }
            }

            HorizontalDivider(color = cs.outline, thickness = 1.dp)

            // Monospace editor field
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 210.dp, max = 380.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
            ) {
                BasicTextField(
                    value = rawInput,
                    onValueChange = onChangeInput,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp)
                        .testTag("raw_note_input"),
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 20.sp,
                        color = colors.textBody,
                    ),
                    cursorBrush = SolidColor(cs.primary),
                    decorationBox = { innerTextField ->
                        if (rawInput.isEmpty()) {
                            Text(
                                text = stringResource(R.string.input_placeholder),
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.5.sp,
                                    lineHeight = 20.sp,
                                    color = colors.textMuted,
                                ),
                            )
                        }
                        innerTextField()
                    },
                )
            }
        }
    }
}

@Composable
private fun OutputViewerPane(
    state: NoteFixUiState,
    plainCopied: Boolean,
    onSelectViewMode: (OutputViewMode) -> Unit,
    onCopyPlain: () -> Unit,
    onSaveToFile: () -> Unit,
    onSavePdf: () -> Unit,
    onSaveImage: () -> Unit,
    onShare: () -> Unit,
    onLoadDefault: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val shape = RoundedCornerShape(12.dp)
    var exportMenuExpanded by remember { mutableStateOf(false) }
    val sourceLabel = when (state.options.outputMode) {
        OutputMode.RICHTEXT -> stringResource(R.string.source_html_label)
        OutputMode.MARKDOWN -> stringResource(R.string.source_markdown_label)
        OutputMode.UNICODE -> stringResource(R.string.source_plain_label)
    }
    val textExtLabel = state.exportExtension.uppercase()

    Surface(
        modifier = modifier,
        shape = shape,
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outline),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Pane header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.headerSurface)
                    .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.fixed_note_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurface,
                        maxLines = 1,
                    )

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(cs.surfaceVariant)
                            .border(1.dp, cs.outline, RoundedCornerShape(7.dp))
                            .padding(2.dp),
                    ) {
                        ViewToggleChip(
                            label = stringResource(R.string.preview_label),
                            selected = state.outputViewMode == OutputViewMode.PREVIEW,
                            testTag = "view_preview",
                            onClick = { onSelectViewMode(OutputViewMode.PREVIEW) },
                        )
                        ViewToggleChip(
                            label = sourceLabel,
                            selected = state.outputViewMode == OutputViewMode.SOURCE,
                            testTag = "view_source",
                            onClick = { onSelectViewMode(OutputViewMode.SOURCE) },
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onCopyPlain,
                        enabled = state.hasContent,
                        modifier = Modifier.testTag("copy_plain_button"),
                    ) {
                        Icon(
                            imageVector = if (plainCopied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.copy_plain),
                            modifier = Modifier.size(18.dp),
                            tint = if (plainCopied) cs.primary else if (state.hasContent) cs.onSurfaceVariant else colors.textMuted.copy(alpha = 0.4f),
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { exportMenuExpanded = true },
                            enabled = state.hasContent,
                            modifier = Modifier.testTag("save_file_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = stringResource(R.string.save_note_cd),
                                modifier = Modifier.size(18.dp),
                                tint = if (state.hasContent) cs.onSurfaceVariant else colors.textMuted.copy(alpha = 0.4f),
                            )
                        }
                        DropdownMenu(
                            expanded = exportMenuExpanded,
                            onDismissRequest = { exportMenuExpanded = false },
                            containerColor = cs.surface,
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.export_pdf),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = cs.onSurface,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.PictureAsPdf,
                                        contentDescription = null,
                                        tint = cs.onSurfaceVariant,
                                    )
                                },
                                onClick = {
                                    exportMenuExpanded = false
                                    onSavePdf()
                                },
                                modifier = Modifier.testTag("export_pdf_item"),
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.export_image),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = cs.onSurface,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Image,
                                        contentDescription = null,
                                        tint = cs.onSurfaceVariant,
                                    )
                                },
                                onClick = {
                                    exportMenuExpanded = false
                                    onSaveImage()
                                },
                                modifier = Modifier.testTag("export_image_item"),
                            )
                            HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.export_text, textExtLabel),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = cs.onSurface,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Description,
                                        contentDescription = null,
                                        tint = cs.onSurfaceVariant,
                                    )
                                },
                                onClick = {
                                    exportMenuExpanded = false
                                    onSaveToFile()
                                },
                                modifier = Modifier.testTag("export_text_item"),
                            )
                        }
                    }
                    IconButton(
                        onClick = onShare,
                        enabled = state.hasContent,
                        modifier = Modifier.testTag("share_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = stringResource(R.string.share_note_cd),
                            modifier = Modifier.size(18.dp),
                            tint = if (state.hasContent) cs.onSurfaceVariant else colors.textMuted.copy(alpha = 0.4f),
                        )
                    }
                }
            }

            HorizontalDivider(color = cs.outline, thickness = 1.dp)

            // Output body
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp)
                    .padding(16.dp)
                    .testTag("fixed_note_output"),
            ) {
                if (!state.hasContent) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            modifier = Modifier.size(34.dp),
                            tint = colors.textMuted,
                        )
                        Text(
                            text = stringResource(R.string.empty_output_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = stringResource(R.string.empty_output_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        OutlinedButton(
                            onClick = onLoadDefault,
                            border = BorderStroke(1.dp, cs.outline),
                            modifier = Modifier.testTag("load_default_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.load_default_example),
                                style = MaterialTheme.typography.labelLarge,
                                color = cs.onSurface,
                            )
                        }
                    }
                } else {
                    AnimatedContent(
                        targetState = state.outputViewMode,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "output_view_transition",
                    ) { mode ->
                        if (mode == OutputViewMode.PREVIEW) {
                            NotePreview(blocks = state.result.blocks)
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                            ) {
                                Text(
                                    text = state.sourceText,
                                    style = TextStyle(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 12.sp,
                                        lineHeight = 19.5.sp,
                                        color = colors.textBody,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewToggleChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(5.dp))
            .background(if (selected) colors.segmentActive else cs.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) cs.onSurface else cs.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun StatsBar(state: NoteFixUiState) {
    val colors = LocalNoteFixColors.current
    val stats = state.result.stats
    val items = remember(stats) {
        buildList {
            if (stats.formulasFixed > 0) {
                add("${stats.formulasFixed} ${if (stats.formulasFixed == 1) "formula" else "formulas"} fixed")
            }
            if (stats.greekConverted > 0) {
                add("${stats.greekConverted} Greek ${if (stats.greekConverted == 1) "letter" else "letters"}")
            }
            if (stats.symbolsConverted > 0) {
                add("${stats.symbolsConverted} ${if (stats.symbolsConverted == 1) "symbol" else "symbols"} converted")
            }
            if (stats.tablesFormatted > 0) {
                add("${stats.tablesFormatted} ${if (stats.tablesFormatted == 1) "table" else "tables"} formatted")
            }
            if (stats.citationsRemoved > 0) {
                add("${stats.citationsRemoved} ${if (stats.citationsRemoved == 1) "citation" else "citations"} removed")
            }
        }
    }

    val summary = when {
        state.hasContent && items.isNotEmpty() -> items.joinToString(" · ")
        state.hasContent -> stringResource(R.string.stats_no_latex)
        else -> stringResource(R.string.stats_local_hint)
    }

    val modeHint = when (state.options.outputMode) {
        OutputMode.UNICODE -> stringResource(R.string.hint_unicode)
        OutputMode.RICHTEXT -> stringResource(R.string.hint_richtext)
        OutputMode.MARKDOWN -> stringResource(R.string.hint_markdown)
    }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = summary,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFeatureSettings = "tnum",
            ),
            color = colors.textMuted,
        )
        if (state.hasContent) {
            Text(
                text = modeHint,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted.copy(alpha = 0.85f),
            )
        }
    }
}
