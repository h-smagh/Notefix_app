package com.example.notefix.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.notefix.data.ClipboardHelper
import com.example.notefix.engine.OutputMode
import com.example.notefix.ui.NoteFixUiState
import com.example.notefix.ui.OutputViewMode
import com.example.notefix.ui.components.NotePreview
import com.example.notefix.ui.components.rememberShineBorderProgress
import com.example.notefix.ui.components.shineBorder
import com.example.notefix.ui.theme.JetBrainsMonoFamily
import com.example.notefix.ui.theme.LocalNoteFixColors
import kotlinx.coroutines.delay

@Composable
fun ConverterScreen(
    state: NoteFixUiState,
    onChangeInput: (String) -> Unit,
    onClearInput: () -> Unit,
    onSelectOutputMode: (OutputMode) -> Unit,
    onSelectOutputViewMode: (OutputViewMode) -> Unit,
    onOpenEditor: () -> Unit,
    onOpenExportStudio: () -> Unit,
    onSaveToNotes: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val view = LocalView.current
    val shineProgress = rememberShineBorderProgress()
    var plainCopied by remember { mutableStateOf(false) }

    // Watch root window IME visibility directly so dismissing the keyboard clears input focus
    DisposableEffect(view, focusManager) {
        var wasImeVisible = ViewCompat.getRootWindowInsets(view)
            ?.isVisible(WindowInsetsCompat.Type.ime()) == true
        val listener = android.view.ViewTreeObserver.OnGlobalLayoutListener {
            val isImeVisible = ViewCompat.getRootWindowInsets(view)
                ?.isVisible(WindowInsetsCompat.Type.ime()) == true
            if (wasImeVisible && !isImeVisible) {
                focusManager.clearFocus()
            }
            wasImeVisible = isImeVisible
        }
        view.viewTreeObserver.addOnGlobalLayoutListener(listener)
        onDispose {
            view.viewTreeObserver.removeOnGlobalLayoutListener(listener)
        }
    }

    LaunchedEffect(plainCopied) {
        if (plainCopied) {
            delay(1800)
            plainCopied = false
        }
    }

    val emptyClipboardMsg = stringResource(R.string.snackbar_nothing_to_paste)

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                }
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
        // Hero intro (collapses subtitle once content is pasted so working panes sit higher)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.hero_title),
                style = MaterialTheme.typography.headlineMedium,
                color = cs.onBackground,
            )
            AnimatedVisibility(
                visible = !state.hasContent,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Text(
                    text = stringResource(R.string.hero_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }

        HorizontalDivider(color = cs.outline, thickness = 1.dp)

        // Responsive workspace: stacked on Compact, 2-column side-by-side on Medium/Expanded
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWide = maxWidth >= 760.dp
            val emptyBodyHeight = if (isWide) 256.dp else 212.dp
            val paneMinHeight = if (isWide) 360.dp else 236.dp
            val paneMaxHeight = if (isWide) 560.dp else 380.dp

            val inputPane: @Composable (Modifier) -> Unit = { paneMod ->
                InputEditorPane(
                    rawInput = state.rawInput,
                    lineCount = state.lineCount,
                    hasContent = state.hasContent,
                    emptyBodyHeight = emptyBodyHeight,
                    minBodyHeight = paneMinHeight,
                    maxBodyHeight = paneMaxHeight,
                    shineProgress = { shineProgress.value },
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
                    emptyBodyHeight = emptyBodyHeight,
                    minBodyHeight = paneMinHeight,
                    shineProgress = { shineProgress.value },
                    onSelectViewMode = onSelectOutputViewMode,
                    onSelectOutputMode = onSelectOutputMode,
                    onCopyPlain = {
                        val text = when {
                            state.outputViewMode == OutputViewMode.SOURCE && state.options.outputMode == OutputMode.RICHTEXT -> {
                                state.result.html
                            }
                            state.options.outputMode == OutputMode.MARKDOWN -> {
                                state.result.markdown
                            }
                            else -> {
                                state.result.plainText
                            }
                        }
                        if (ClipboardHelper.copyPlainText(context, text, "NoteFix Note")) {
                            plainCopied = true
                        }
                    },
                    onOpenEditor = onOpenEditor,
                    onOpenExportStudio = onOpenExportStudio,
                    onSaveToNotes = onSaveToNotes,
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

        // Quiet unboxed live stats bar (shown once a note is entered)
        if (state.hasContent) {
            StatsBar(state = state)
        }

        HorizontalDivider(color = cs.outline, thickness = 1.dp, modifier = Modifier.padding(top = 6.dp))

        // Footer
        Text(
            text = stringResource(R.string.footer_privacy),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
        )
        }
    }
}

@Composable
private fun InputEditorPane(
    rawInput: String,
    lineCount: Int,
    hasContent: Boolean,
    emptyBodyHeight: androidx.compose.ui.unit.Dp,
    minBodyHeight: androidx.compose.ui.unit.Dp,
    maxBodyHeight: androidx.compose.ui.unit.Dp,
    shineProgress: () -> Float,
    onChangeInput: (String) -> Unit,
    onPaste: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val shape = RoundedCornerShape(16.dp)
    val focusRequester = remember { FocusRequester() }
    var isFocused by remember { mutableStateOf(false) }
    val showEmptyPrompt = rawInput.isEmpty() && !isFocused

    val isDarkMode = cs.background.luminance() < 0.5f
    val shineColor = if (isDarkMode) Color.White else Color.Black
    val shineWidth = if (isFocused) 1.8.dp else 1.25.dp
    val shineAlpha = when {
        isFocused && isDarkMode -> 0.96f
        isFocused -> 0.85f
        isDarkMode -> 0.56f
        else -> 0.42f
    }
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) cs.primary else cs.outline,
        animationSpec = tween(durationMillis = 220),
        label = "input_border_color",
    )
    val borderWidth = if (isFocused) 1.5.dp else 1.dp

    val blinkTransition = rememberInfiniteTransition(label = "placeholder_cursor_blink")
    val cursorAlpha by blinkTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1060
                1f at 0
                1f at 520
                0f at 530
                0f at 1050
            },
            repeatMode = RepeatMode.Restart,
        ),
        label = "cursor_alpha",
    )

    Surface(
        modifier = modifier.shineBorder(
            progress = shineProgress,
            shineColor = shineColor,
            cornerRadius = 16.dp,
            borderWidth = shineWidth,
            phaseOffset = 0f,
            maxAlpha = shineAlpha,
        ),
        shape = shape,
        color = cs.surface,
        tonalElevation = 0.dp,
        shadowElevation = 2.dp,
        border = BorderStroke(borderWidth, borderColor),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Pane header with subtle warm linen code icon well
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .background(colors.headerSurface)
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(cs.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Code,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = cs.onSurfaceVariant,
                        )
                    }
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

                if (!showEmptyPrompt) {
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
                                tint = if (hasContent) cs.onSurfaceVariant else colors.textMuted.copy(alpha = 0.4f),
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = cs.outline, thickness = 1.dp)

            // Editor canvas with centered reference-style empty prompt and blinking cursor
            val currentInputMinHeight = if (!hasContent && !isFocused) emptyBodyHeight else minBodyHeight
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (!hasContent && !isFocused) {
                            Modifier.height(emptyBodyHeight)
                        } else {
                            Modifier.heightIn(min = minBodyHeight, max = maxBodyHeight)
                        }
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        focusRequester.requestFocus()
                    },
                contentAlignment = Alignment.TopStart,
            ) {
                BasicTextField(
                    value = rawInput,
                    onValueChange = onChangeInput,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = currentInputMinHeight)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp)
                        .focusRequester(focusRequester)
                        .onFocusChanged { isFocused = it.isFocused }
                        .testTag("raw_note_input"),
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 20.sp,
                        color = colors.textBody,
                    ),
                    cursorBrush = SolidColor(if (rawInput.isEmpty() && isFocused) Color.Transparent else cs.primary),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.TopStart,
                        ) {
                            if (rawInput.isEmpty() && isFocused) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(R.string.input_placeholder),
                                        style = TextStyle(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 12.5.sp,
                                            lineHeight = 20.sp,
                                            color = colors.textMuted,
                                        ),
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(1.75.dp)
                                            .height(16.dp)
                                            .clip(RoundedCornerShape(1.dp))
                                            .background(cs.primary.copy(alpha = cursorAlpha)),
                                    )
                                }
                            }
                            innerTextField()
                        }
                    },
                )

                if (showEmptyPrompt) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.Center)
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(cs.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentPaste,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = cs.onSurface,
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.input_empty_title),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = cs.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(R.string.input_empty_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                textAlign = TextAlign.Center,
                            )
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Button(
                            onClick = onPaste,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.primary,
                                contentColor = cs.onPrimary,
                            ),
                            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("paste_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentPaste,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.paste_from_clipboard),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OutputViewerPane(
    state: NoteFixUiState,
    plainCopied: Boolean,
    emptyBodyHeight: androidx.compose.ui.unit.Dp,
    minBodyHeight: androidx.compose.ui.unit.Dp,
    shineProgress: () -> Float,
    onSelectViewMode: (OutputViewMode) -> Unit,
    onSelectOutputMode: (OutputMode) -> Unit,
    onCopyPlain: () -> Unit,
    onOpenEditor: () -> Unit,
    onOpenExportStudio: () -> Unit,
    onSaveToNotes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val shape = RoundedCornerShape(16.dp)
    val isUnicode = state.options.outputMode == OutputMode.UNICODE
    val isHtml = state.options.outputMode == OutputMode.RICHTEXT
    val isMarkdown = state.options.outputMode == OutputMode.MARKDOWN

    val activeLabel = when {
        isHtml -> stringResource(R.string.source_html_label)
        isMarkdown -> stringResource(R.string.output_markdown_short)
        else -> stringResource(R.string.output_unicode_short)
    }

    var menuExpanded by remember { mutableStateOf(false) }

    val isDark = cs.surface.luminance() < 0.5f
    val activeIndicatorColor = if (isDark) colors.successGlow else colors.success
    val isDarkMode = cs.background.luminance() < 0.5f
    val shineColor = if (isDarkMode) Color.White else Color.Black
    val shineWidth = if (state.hasContent) 1.45.dp else 1.25.dp
    val shineAlpha = when {
        state.hasContent && isDarkMode -> 0.72f
        state.hasContent -> 0.56f
        isDarkMode -> 0.56f
        else -> 0.42f
    }

    val badgeIconTint by animateColorAsState(
        targetValue = if (state.hasContent) activeIndicatorColor else cs.onSurfaceVariant,
        animationSpec = tween(durationMillis = 240),
        label = "fixed_badge_tint",
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (state.hasContent) 1f else 0f,
        animationSpec = tween(durationMillis = 280),
        label = "fixed_badge_glow",
    )

    Surface(
        modifier = modifier.shineBorder(
            progress = shineProgress,
            shineColor = shineColor,
            cornerRadius = 16.dp,
            borderWidth = shineWidth,
            phaseOffset = 0.5f,
            maxAlpha = shineAlpha,
        ),
        shape = shape,
        color = cs.surface,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, cs.outline),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Pane header with matching icon well (glows green when input has content)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .background(colors.headerSurface)
                    .padding(start = 12.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(cs.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .drawBehind {
                                    if (glowAlpha > 0.01f) {
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    activeIndicatorColor.copy(alpha = 0.22f * glowAlpha),
                                                    activeIndicatorColor.copy(alpha = 0.07f * glowAlpha),
                                                    Color.Transparent,
                                                ),
                                                radius = size.maxDimension * 0.62f,
                                            ),
                                            radius = size.maxDimension * 0.62f,
                                        )
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = badgeIconTint,
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.fixed_note_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    // Compact format switcher button + dropdown menu
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { menuExpanded = true }
                                .testTag("output_mode_dropdown"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(cs.surfaceVariant)
                                    .border(1.dp, cs.outline, RoundedCornerShape(9.dp))
                                    .padding(start = 10.dp, end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = activeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = cs.onSurface,
                                    maxLines = 1,
                                )
                                Icon(
                                    imageVector = Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = cs.onSurfaceVariant,
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = cs.surface,
                        ) {
                            OutputModeMenuItem(
                                label = stringResource(R.string.output_unicode_short),
                                selected = isUnicode,
                                testTag = "output_mode_unicode",
                                onClick = {
                                    menuExpanded = false
                                    onSelectOutputMode(OutputMode.UNICODE)
                                    onSelectViewMode(OutputViewMode.PREVIEW)
                                },
                            )
                            OutputModeMenuItem(
                                label = stringResource(R.string.source_html_label),
                                selected = isHtml,
                                testTag = "output_mode_richtext",
                                onClick = {
                                    menuExpanded = false
                                    onSelectOutputMode(OutputMode.RICHTEXT)
                                    onSelectViewMode(OutputViewMode.SOURCE)
                                },
                            )
                            OutputModeMenuItem(
                                label = stringResource(R.string.output_markdown_short),
                                selected = isMarkdown,
                                testTag = "output_mode_markdown",
                                onClick = {
                                    menuExpanded = false
                                    onSelectOutputMode(OutputMode.MARKDOWN)
                                    onSelectViewMode(OutputViewMode.SOURCE)
                                },
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onCopyPlain,
                    enabled = state.hasContent,
                    modifier = Modifier.testTag("copy_plain_button"),
                ) {
                    Icon(
                        imageVector = if (plainCopied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                        contentDescription = stringResource(R.string.copy_plain),
                        modifier = Modifier.size(18.dp),
                        tint = if (plainCopied) colors.success else if (state.hasContent) cs.onSurfaceVariant else colors.textMuted.copy(alpha = 0.4f),
                    )
                }
            }

            HorizontalDivider(color = cs.outline, thickness = 1.dp)

            if (state.hasContent) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.headerSurface.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onOpenEditor,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, cs.outline),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("open_editor_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EditNote,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = cs.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_edit_blocks),
                            style = MaterialTheme.typography.labelLarge,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Button(
                        onClick = onOpenExportStudio,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("open_export_studio_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_export_studio),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        onClick = onSaveToNotes,
                        shape = RoundedCornerShape(9.dp),
                        color = cs.surface,
                        border = BorderStroke(1.dp, cs.outline),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("save_to_notes_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.BookmarkAdd,
                                contentDescription = stringResource(R.string.cd_save_to_notes),
                                modifier = Modifier.size(20.dp),
                                tint = cs.onSurfaceVariant,
                            )
                        }
                    }
                }
                HorizontalDivider(color = cs.outline, thickness = 1.dp)
            }

            // Output body
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (!state.hasContent) {
                            Modifier.height(emptyBodyHeight)
                        } else {
                            Modifier.heightIn(min = minBodyHeight)
                        }
                    )
                    .padding(horizontal = 16.dp, vertical = if (!state.hasContent) 0.dp else 16.dp)
                    .testTag("fixed_note_output"),
                contentAlignment = if (!state.hasContent) Alignment.Center else Alignment.TopStart,
            ) {
                if (!state.hasContent) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(cs.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = cs.onSurface,
                            )
                        }
                        Text(
                            text = stringResource(R.string.empty_output_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = stringResource(R.string.empty_output_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center,
                        )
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
private fun OutputModeMenuItem(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = if (selected) cs.onSurface else cs.onSurfaceVariant,
            )
        },
        trailingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = cs.primary,
                )
            }
        } else {
            null
        },
        onClick = onClick,
        modifier = Modifier.testTag(testTag),
    )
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

    val summary = if (items.isNotEmpty()) {
        items.joinToString(" · ")
    } else {
        stringResource(R.string.stats_no_latex)
    }

    val modeHint = when (state.options.outputMode) {
        OutputMode.UNICODE -> stringResource(R.string.hint_unicode)
        OutputMode.RICHTEXT -> stringResource(R.string.hint_richtext)
        OutputMode.MARKDOWN -> stringResource(R.string.hint_markdown)
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (items.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { stat ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Text(
                            text = stat,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        } else {
            Text(
                text = summary,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = colors.textMuted,
            )
        }
        if (state.hasContent) {
            Text(
                text = modeHint,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted.copy(alpha = 0.9f),
            )
        }
    }
}
