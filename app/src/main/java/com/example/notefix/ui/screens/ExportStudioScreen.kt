package com.example.notefix.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.notefix.data.ExportConfig
import com.example.notefix.data.ExportFontStyle
import com.example.notefix.data.ExportFormat
import com.example.notefix.data.ExportImageLayout
import com.example.notefix.data.ExportPageSize
import com.example.notefix.data.ExportPaperStyle
import com.example.notefix.data.ExportTextSize
import com.example.notefix.data.NoteExporter
import com.example.notefix.engine.NoteBlock
import com.example.notefix.ui.components.BitmapMagnifierTarget
import com.example.notefix.ui.components.FullscreenPreviewDialog
import com.example.notefix.ui.components.MagnifierLensOverlay
import com.example.notefix.ui.components.rememberMagnifierLensState
import com.example.notefix.ui.theme.CinzelFamily
import com.example.notefix.ui.theme.DmSansFamily
import com.example.notefix.ui.theme.InterFamily
import com.example.notefix.ui.theme.JetBrainsMonoFamily
import com.example.notefix.ui.theme.JostFamily
import com.example.notefix.ui.theme.LocalNoteFixColors
import com.example.notefix.ui.theme.LoraFamily
import com.example.notefix.ui.theme.OutfitFamily
import com.example.notefix.ui.theme.PlusJakartaSansFamily
import com.example.notefix.ui.theme.SourceSerifMathFamily
import com.example.notefix.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ExportStudioScreen(
    documentTitle: String,
    itemCount: Int,
    blocks: List<NoteBlock>,
    noteSourceText: String,
    noteExtension: String,
    config: ExportConfig,
    onBack: () -> Unit,
    onUpdateConfig: (ExportConfig) -> Unit,
    onExportPdf: () -> Unit,
    onExportLongPng: () -> Unit,
    onExportPngCard: (cardIndex: Int) -> Unit,
    onExportAllPngCards: () -> Unit,
    onExportNote: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val scope = rememberCoroutineScope()

    var previewPages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var pngPreview by remember { mutableStateOf<Bitmap?>(null) }
    var isRendering by remember { mutableStateOf(false) }
    var isTouchLensActive by remember { mutableStateOf(false) }
    var showFullscreenPreview by remember { mutableStateOf(false) }
    val lensState = rememberMagnifierLensState(
        zoomFactor = 1.8f,
        lensSize = 184.dp,
        touchLift = 36.dp,
    )

    val isPagedMode = config.format == ExportFormat.PDF ||
        (config.format == ExportFormat.PNG && config.imageLayout == ExportImageLayout.PAGED_CARDS)
    val counterLabel = if (config.format == ExportFormat.PNG) "Card" else "Page"

    DisposableEffect(Unit) {
        onDispose {
            lensState.dismissHover()
            lensState.dismissTouch()
            lensState.activeBitmap = null
            previewPages.forEach { if (!it.isRecycled) it.recycle() }
            pngPreview?.let { if (!it.isRecycled) it.recycle() }
        }
    }

    LaunchedEffect(blocks, documentTitle, config) {
        if (config.format == ExportFormat.NOTE) {
            lensState.dismissHover()
            lensState.dismissTouch()
            lensState.activeBitmap = null
            isRendering = false
            return@LaunchedEffect
        }
        isRendering = true
        if (isPagedMode) {
            val rendered = withContext(Dispatchers.Default) {
                NoteExporter.renderPdfPreviewPages(
                    context = context,
                    blocks = blocks,
                    title = documentTitle,
                    config = config,
                    previewWidthPx = NoteExporter.PREVIEW_RENDER_WIDTH,
                    counterPrefix = counterLabel,
                )
            }
            lensState.dismissHover()
            lensState.dismissTouch()
            lensState.activeBitmap = null
            val old = previewPages
            previewPages = rendered
            old.forEach { if (!it.isRecycled) it.recycle() }
        } else {
            val rendered = withContext(Dispatchers.Default) {
                NoteExporter.renderPngBitmap(
                    context = context,
                    blocks = blocks,
                    title = documentTitle,
                    config = config,
                    targetWidth = NoteExporter.PREVIEW_RENDER_WIDTH,
                )
            }
            lensState.dismissHover()
            lensState.dismissTouch()
            lensState.activeBitmap = null
            val old = pngPreview
            pngPreview = rendered
            old?.let { if (!it.isRecycled) it.recycle() }
        }
        isRendering = false
    }

    val pageCount = previewPages.size.coerceAtLeast(1)
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount })
    val longPngScrollState = rememberScrollState()

    LaunchedEffect(pageCount) {
        if (pagerState.currentPage >= pageCount) {
            pagerState.scrollToPage((pageCount - 1).coerceAtLeast(0))
        }
    }

    LaunchedEffect(pagerState.currentPage, config.format, config.imageLayout) {
        lensState.dismissHover()
        lensState.dismissTouch()
        isTouchLensActive = false
    }

    val activeBadge = when (config.format) {
        ExportFormat.PDF -> config.format.badge
        ExportFormat.PNG -> if (config.imageLayout == ExportImageLayout.PAGED_CARDS) {
            "Paged Cards"
        } else {
            "Long PNG"
        }
        ExportFormat.NOTE -> ".${noteExtension.uppercase()} File"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { lensState.stageCoordinates = it },
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
    ) {
        // Header bar
        Surface(
            color = colors.headerSurface,
            tonalElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .padding(start = 4.dp, end = 14.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("studio_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = cs.onSurface,
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.studio_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface,
                            maxLines = 1,
                        )
                        Text(
                            text = "$documentTitle  •  $itemCount ${if (itemCount == 1) "item" else "items"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = cs.primaryContainer,
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.25f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(cs.primary),
                            )
                            Text(
                                text = activeBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onPrimaryContainer,
                                maxLines = 1,
                            )
                        }
                    }
                }
                HorizontalDivider(color = cs.outline, thickness = 1.dp)
            }
        }

        // Scrollable studio body
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState(), enabled = !isTouchLensActive),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Live preview stage
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, cs.outline),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp, horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        when {
                            config.format == ExportFormat.NOTE -> {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(260.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    color = cs.surface,
                                    border = BorderStroke(1.dp, cs.outline),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState())
                                            .padding(14.dp),
                                    ) {
                                        Text(
                                            text = noteSourceText,
                                            style = TextStyle(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 11.5.sp,
                                                lineHeight = 18.sp,
                                                color = colors.textBody,
                                            ),
                                        )
                                    }
                                }
                            }

                            isPagedMode -> {
                                val aspect = config.pageSize.widthPt.toFloat() / config.pageSize.heightPt.toFloat()
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(324.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (previewPages.isNotEmpty()) {
                                        HorizontalPager(
                                            state = pagerState,
                                            userScrollEnabled = !isTouchLensActive,
                                            modifier = Modifier.fillMaxSize(),
                                        ) { pageIdx ->
                                            val bmp = previewPages.getOrNull(pageIdx)
                                            val imgBmp = remember(bmp) {
                                                if (bmp != null && !bmp.isRecycled) bmp.asImageBitmap() else null
                                            }
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (imgBmp != null) {
                                                    val pageShape = RoundedCornerShape(10.dp)
                                                    val isCurrentPage = pageIdx == pagerState.currentPage
                                                    val pageContent: @Composable () -> Unit = {
                                                        Surface(
                                                            shape = pageShape,
                                                            color = cs.surface,
                                                            border = BorderStroke(1.dp, cs.outline),
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .shadow(10.dp, pageShape)
                                                                .clip(pageShape),
                                                        ) {
                                                            Image(
                                                                bitmap = imgBmp,
                                                                contentDescription = "$counterLabel ${pageIdx + 1} preview",
                                                                contentScale = ContentScale.Fit,
                                                                modifier = Modifier.fillMaxSize(),
                                                            )
                                                        }
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .height(312.dp)
                                                            .aspectRatio(aspect),
                                                    ) {
                                                        if (isCurrentPage) {
                                                            BitmapMagnifierTarget(
                                                                bitmap = imgBmp,
                                                                lensState = lensState,
                                                                backdropColor = cs.surfaceVariant,
                                                                ariaLabel = "$counterLabel ${pageIdx + 1} zoom lens",
                                                                touchRequiresLongPress = true,
                                                                onTouchLensActiveChange = { isTouchLensActive = it },
                                                                modifier = Modifier.fillMaxSize(),
                                                            ) {
                                                                pageContent()
                                                            }
                                                        } else {
                                                            pageContent()
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(28.dp),
                                            strokeWidth = 2.5.dp,
                                            color = cs.primary,
                                        )
                                    }
                                    if (isRendering && previewPages.isNotEmpty()) {
                                        Surface(
                                            shape = CircleShape,
                                            color = cs.surface.copy(alpha = 0.9f),
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(6.dp),
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier
                                                    .padding(6.dp)
                                                    .size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = cs.primary,
                                            )
                                        }
                                    }
                                    if (previewPages.isNotEmpty()) {
                                        Surface(
                                            shape = CircleShape,
                                            color = cs.surface.copy(alpha = 0.92f),
                                            border = BorderStroke(1.dp, cs.outline),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(2.dp),
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    lensState.dismissHover()
                                                    lensState.dismissTouch()
                                                    isTouchLensActive = false
                                                    showFullscreenPreview = true
                                                },
                                                modifier = Modifier.testTag("studio_expand_preview_button"),
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_fit_screen),
                                                    contentDescription = stringResource(R.string.cd_expand_preview),
                                                    tint = cs.onSurface,
                                                    modifier = Modifier.size(19.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (pageCount > 1) {
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                                                }
                                            },
                                            enabled = pagerState.currentPage > 0,
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                                contentDescription = stringResource(R.string.cd_prev_page),
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = cs.surface,
                                        border = BorderStroke(1.dp, cs.outline),
                                    ) {
                                        Text(
                                            text = "$counterLabel ${pagerState.currentPage + 1} of $pageCount",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = cs.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                        )
                                    }
                                    if (pageCount > 1) {
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(pageCount - 1))
                                                }
                                            },
                                            enabled = pagerState.currentPage < pageCount - 1,
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                                contentDescription = stringResource(R.string.cd_next_page),
                                            )
                                        }
                                    }
                                }
                            }

                            else -> {
                                // Scrollable full-width Long PNG preview with unclipped 1.8× lens
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(344.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val bmp = pngPreview
                                    val imgBmp = remember(bmp) {
                                        if (bmp != null && !bmp.isRecycled) bmp.asImageBitmap() else null
                                    }
                                    if (bmp != null && !bmp.isRecycled && imgBmp != null) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = cs.surface,
                                            border = BorderStroke(1.dp, cs.outline),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .widthIn(max = 380.dp)
                                                .height(332.dp)
                                                .shadow(10.dp, RoundedCornerShape(10.dp)),
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .verticalScroll(longPngScrollState, enabled = !isTouchLensActive),
                                            ) {
                                                BitmapMagnifierTarget(
                                                    bitmap = imgBmp,
                                                    lensState = lensState,
                                                    backdropColor = cs.surfaceVariant,
                                                    ariaLabel = "PNG preview zoom lens",
                                                    touchRequiresLongPress = true,
                                                    onTouchLensActiveChange = { isTouchLensActive = it },
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    Image(
                                                        bitmap = imgBmp,
                                                        contentDescription = stringResource(R.string.cd_image_preview),
                                                        contentScale = ContentScale.FillWidth,
                                                        modifier = Modifier.fillMaxWidth(),
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(28.dp),
                                            strokeWidth = 2.5.dp,
                                            color = cs.primary,
                                        )
                                    }
                                    if (isRendering && pngPreview != null) {
                                        Surface(
                                            shape = CircleShape,
                                            color = cs.surface.copy(alpha = 0.9f),
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(6.dp),
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier
                                                    .padding(6.dp)
                                                    .size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = cs.primary,
                                            )
                                        }
                                    }
                                    if (pngPreview != null) {
                                        Surface(
                                            shape = CircleShape,
                                            color = cs.surface.copy(alpha = 0.92f),
                                            border = BorderStroke(1.dp, cs.outline),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(2.dp),
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    lensState.dismissHover()
                                                    lensState.dismissTouch()
                                                    isTouchLensActive = false
                                                    showFullscreenPreview = true
                                                },
                                                modifier = Modifier.testTag("studio_expand_preview_button"),
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_fit_screen),
                                                    contentDescription = stringResource(R.string.cd_expand_preview),
                                                    tint = cs.onSurface,
                                                    modifier = Modifier.size(19.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = cs.surface,
                                    border = BorderStroke(1.dp, cs.outline),
                                ) {
                                    val exportW = NoteExporter.LONG_PNG_EXPORT_WIDTH
                                    val dims = pngPreview?.let {
                                        val fullH = (it.height.toFloat() * (exportW.toFloat() / it.width.toFloat()))
                                            .toInt()
                                            .coerceAtMost(NoteExporter.MAX_LONG_PNG_HEIGHT)
                                        "Long PNG  •  $exportW × $fullH px"
                                    } ?: "High-Res Long PNG"
                                    Text(
                                        text = dims,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = cs.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Destination selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.studio_section_format),
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FormatCard(
                            icon = Icons.Outlined.PictureAsPdf,
                            label = ExportFormat.PDF.label,
                            selected = config.format == ExportFormat.PDF,
                            onClick = { onUpdateConfig(config.copy(format = ExportFormat.PDF)) },
                            testTag = "format_pdf",
                            modifier = Modifier.weight(1f),
                        )
                        FormatCard(
                            icon = Icons.Outlined.Image,
                            label = ExportFormat.PNG.label,
                            selected = config.format == ExportFormat.PNG,
                            onClick = { onUpdateConfig(config.copy(format = ExportFormat.PNG)) },
                            testTag = "format_png",
                            modifier = Modifier.weight(1f),
                        )
                        FormatCard(
                            icon = Icons.Outlined.Description,
                            label = noteExtension.uppercase(),
                            selected = config.format == ExportFormat.NOTE,
                            onClick = { onUpdateConfig(config.copy(format = ExportFormat.NOTE)) },
                            testTag = "format_note",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Image Layout selector (Paged Cards vs Long Image) when PNG is selected
                if (config.format == ExportFormat.PNG) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.studio_section_image_layout),
                            style = MaterialTheme.typography.labelLarge,
                            color = cs.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ImageLayoutCard(
                                icon = Icons.Outlined.Collections,
                                title = stringResource(R.string.image_layout_cards),
                                subtitle = stringResource(R.string.image_layout_cards_sub),
                                selected = config.imageLayout == ExportImageLayout.PAGED_CARDS,
                                onClick = {
                                    onUpdateConfig(config.copy(imageLayout = ExportImageLayout.PAGED_CARDS))
                                },
                                testTag = "image_layout_cards",
                                modifier = Modifier.weight(1f),
                            )
                            ImageLayoutCard(
                                icon = Icons.Outlined.ViewAgenda,
                                title = stringResource(R.string.image_layout_long),
                                subtitle = stringResource(R.string.image_layout_long_sub),
                                selected = config.imageLayout == ExportImageLayout.LONG_IMAGE,
                                onClick = {
                                    onUpdateConfig(config.copy(imageLayout = ExportImageLayout.LONG_IMAGE))
                                },
                                testTag = "image_layout_long",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                if (config.format != ExportFormat.NOTE) {
                    // Page / Card Size selector
                    if (isPagedMode) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(
                                    if (config.format == ExportFormat.PNG) {
                                        R.string.studio_section_card_size
                                    } else {
                                        R.string.studio_section_page_size
                                    }
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = cs.onSurface,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ExportPageSize.entries.forEach { size ->
                                    StudioChoiceChip(
                                        label = size.label,
                                        selected = config.pageSize == size,
                                        onClick = { onUpdateConfig(config.copy(pageSize = size)) },
                                        testTag = "page_size_${size.name.lowercase()}",
                                    )
                                }
                            }
                        }
                    }

                    // Paper Style visual swatches
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.studio_section_paper_style),
                            style = MaterialTheme.typography.labelLarge,
                            color = cs.onSurface,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ExportPaperStyle.entries.forEach { style ->
                                PaperStyleSwatch(
                                    style = style,
                                    selected = config.paperStyle == style,
                                    onClick = { onUpdateConfig(config.copy(paperStyle = style)) },
                                    testTag = "paper_${style.name.lowercase()}",
                                )
                            }
                        }
                    }

                    // Typography: Font style & Font size
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = stringResource(R.string.studio_section_typography),
                            style = MaterialTheme.typography.labelLarge,
                            color = cs.onSurface,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.studio_label_font_style),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textMuted,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ExportFontStyle.entries.forEach { font ->
                                    val previewFamily = when (font) {
                                        ExportFontStyle.SANS -> InterFamily
                                        ExportFontStyle.GEOMETRIC -> OutfitFamily
                                        ExportFontStyle.JAKARTA -> PlusJakartaSansFamily
                                        ExportFontStyle.DM_SANS -> DmSansFamily
                                        ExportFontStyle.JOST -> JostFamily
                                        ExportFontStyle.SPACE -> SpaceGroteskFamily
                                        ExportFontStyle.OLYMPUS -> CinzelFamily
                                        ExportFontStyle.EDITORIAL -> LoraFamily
                                        ExportFontStyle.SERIF -> SourceSerifMathFamily
                                        ExportFontStyle.MONO -> JetBrainsMonoFamily
                                    }
                                    StudioChoiceChip(
                                        label = font.label,
                                        selected = config.fontStyle == font,
                                        onClick = { onUpdateConfig(config.copy(fontStyle = font)) },
                                        testTag = "font_${font.name.lowercase()}",
                                        fontFamily = previewFamily,
                                    )
                                }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.studio_label_font_size),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textMuted,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ExportTextSize.entries.forEach { textSize ->
                                    StudioChoiceChip(
                                        label = textSize.label,
                                        selected = config.textSize == textSize,
                                        onClick = { onUpdateConfig(config.copy(textSize = textSize)) },
                                        testTag = "size_${textSize.name.lowercase()}",
                                    )
                                }
                            }
                        }
                    }

                    // Formatting Options switch card
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.studio_section_formatting),
                            style = MaterialTheme.typography.labelLarge,
                            color = cs.onSurface,
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = cs.surface,
                            border = BorderStroke(1.dp, cs.outline),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                StudioSwitchRow(
                                    title = stringResource(R.string.studio_opt_header),
                                    checked = config.showHeader,
                                    onToggle = { onUpdateConfig(config.copy(showHeader = !config.showHeader)) },
                                    testTag = "studio_opt_header",
                                )
                                HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                                StudioSwitchRow(
                                    title = stringResource(R.string.studio_opt_citations),
                                    checked = config.showSourceCitations,
                                    onToggle = {
                                        onUpdateConfig(config.copy(showSourceCitations = !config.showSourceCitations))
                                    },
                                    testTag = "studio_opt_citations",
                                )
                                HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                                StudioSwitchRow(
                                    title = stringResource(R.string.studio_opt_timestamps),
                                    checked = config.showTimestamps,
                                    onToggle = {
                                        onUpdateConfig(config.copy(showTimestamps = !config.showTimestamps))
                                    },
                                    testTag = "studio_opt_timestamps",
                                )
                                if (isPagedMode) {
                                    HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                                    StudioSwitchRow(
                                        title = stringResource(
                                            if (config.format == ExportFormat.PNG) {
                                                R.string.studio_opt_card_numbers
                                            } else {
                                                R.string.studio_opt_page_numbers
                                            }
                                        ),
                                        checked = config.showPageNumbers,
                                        onToggle = {
                                            onUpdateConfig(config.copy(showPageNumbers = !config.showPageNumbers))
                                        },
                                        testTag = "studio_opt_page_numbers",
                                    )
                                }
                                HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                                StudioSwitchRow(
                                    title = stringResource(R.string.studio_opt_accent_bar),
                                    checked = config.showAccentBar,
                                    onToggle = {
                                        onUpdateConfig(config.copy(showAccentBar = !config.showAccentBar))
                                    },
                                    testTag = "studio_opt_accent_bar",
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sticky bottom export bar
        Surface(
            color = colors.headerSurface,
            tonalElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
            ) {
                HorizontalDivider(color = cs.outline, thickness = 1.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val isPagedPng = config.format == ExportFormat.PNG &&
                        config.imageLayout == ExportImageLayout.PAGED_CARDS

                    if (isPagedPng && pageCount > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = onExportAllPngCards,
                                enabled = blocks.isNotEmpty(),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, cs.outline),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .testTag("studio_export_all_cards_cta"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FolderCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = cs.onSurface,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.studio_save_all_cards, pageCount),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = cs.onSurface,
                                    maxLines = 1,
                                )
                            }
                            Button(
                                onClick = { onExportPngCard(pagerState.currentPage) },
                                enabled = blocks.isNotEmpty(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = cs.primary,
                                    contentColor = cs.onPrimary,
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .testTag("studio_export_cta"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.studio_save_card, pagerState.currentPage + 1),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                )
                            }
                        }
                    } else {
                        val ctaLabel = when (config.format) {
                            ExportFormat.PDF -> stringResource(R.string.studio_save_pdf)
                            ExportFormat.PNG -> if (isPagedPng) {
                                stringResource(R.string.studio_save_card, pagerState.currentPage + 1)
                            } else {
                                stringResource(R.string.studio_save_png)
                            }
                            ExportFormat.NOTE -> stringResource(R.string.studio_save_note, noteExtension.uppercase())
                        }
                        Button(
                            onClick = {
                                when (config.format) {
                                    ExportFormat.PDF -> onExportPdf()
                                    ExportFormat.PNG -> if (isPagedPng) {
                                        onExportPngCard(pagerState.currentPage)
                                    } else {
                                        onExportLongPng()
                                    }
                                    ExportFormat.NOTE -> onExportNote()
                                }
                            },
                            enabled = blocks.isNotEmpty() || config.format == ExportFormat.NOTE,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.primary,
                                contentColor = cs.onPrimary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                                .heightIn(min = 50.dp)
                                .testTag("studio_export_cta"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = ctaLabel,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                        }
                    }
                }
            }
        }
    }
    MagnifierLensOverlay(state = lensState)
    if (showFullscreenPreview && config.format != ExportFormat.NOTE) {
        val aspect = config.pageSize.widthPt.toFloat() / config.pageSize.heightPt.toFloat()
        FullscreenPreviewDialog(
            isPagedMode = isPagedMode,
            pages = previewPages,
            longPng = pngPreview,
            pageAspectRatio = aspect,
            counterLabel = counterLabel,
            initialPage = pagerState.currentPage,
            onPageChanged = { newPage ->
                if (newPage != pagerState.currentPage && newPage in 0 until pageCount) {
                    scope.launch { pagerState.scrollToPage(newPage) }
                }
            },
            onDismiss = { showFullscreenPreview = false },
        )
    }
    }
}

@Composable
private fun FormatCard(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) cs.primaryContainer else cs.surface,
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) cs.primary else cs.outline,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) cs.onPrimaryContainer else cs.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ImageLayoutCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    Surface(
        modifier = modifier
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) cs.primaryContainer else cs.surface,
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) cs.primary else cs.outline,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (selected) cs.onPrimaryContainer else cs.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) cs.onPrimaryContainer.copy(alpha = 0.8f) else colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun StudioChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    fontFamily: androidx.compose.ui.text.font.FontFamily? = null,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = if (selected) cs.primaryContainer else cs.surface,
        border = BorderStroke(
            1.dp,
            if (selected) cs.primary.copy(alpha = 0.55f) else cs.outline,
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = fontFamily ?: MaterialTheme.typography.labelMedium.fontFamily,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PaperStyleSwatch(
    style: ExportPaperStyle,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val palette = remember(style) { NoteExporter.paletteFor(style) }

    Surface(
        shape = RoundedCornerShape(13.dp),
        color = cs.surface,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) cs.primary else cs.outline,
        ),
        modifier = Modifier
            .width(128.dp)
            .clip(RoundedCornerShape(13.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Clean miniature paper swatch matching Export Studio style cards
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(palette.bg))
                    .border(1.dp, Color(palette.border), RoundedCornerShape(8.dp)),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Subtle full-page Dot Grid pattern (Dot Grid paper style)
                    palette.dotGridColor?.let { dotInt ->
                        val dotCol = Color(dotInt)
                        val step = 9.dp.toPx()
                        val radius = 1.dp.toPx()
                        var gx = step
                        while (gx < w - step * 0.4f) {
                            var gy = h * 0.20f + step * 0.7f
                            while (gy < h - step * 0.4f) {
                                drawCircle(dotCol, radius = radius, center = Offset(gx, gy))
                                gy += step
                            }
                            gx += step
                        }
                    }

                    // Study Margin clean dot-grid side column (no filled brown rectangle)
                    if (palette.hasMarginColumn) {
                        val bx = w * 0.68f
                        palette.marginDotColor?.let { dotInt ->
                            val dotCol = Color(dotInt)
                            val step = 7.dp.toPx()
                            val radius = 0.85.dp.toPx()
                            var gx = bx + 6.dp.toPx()
                            while (gx < w - 4.dp.toPx()) {
                                var gy = 10.dp.toPx()
                                while (gy < h - 5.dp.toPx()) {
                                    drawCircle(dotCol, radius = radius, center = Offset(gx, gy))
                                    gy += step
                                }
                                gx += step
                            }
                        }
                        palette.marginDivider?.let { divInt ->
                            val inset = 6.dp.toPx()
                            drawLine(
                                color = Color(divInt),
                                start = Offset(bx, inset),
                                end = Offset(bx, h - inset),
                                strokeWidth = 0.9.dp.toPx(),
                            )
                        }
                    }

                    if (!palette.editorialMode) {
                        // Non-editorial styles keep their clean top accent bar
                        drawRect(
                            color = Color(palette.accentBar),
                            topLeft = Offset.Zero,
                            size = androidx.compose.ui.geometry.Size(w, h * 0.20f),
                        )
                    } else {
                        // Editorial styles (Ivory, Study Margin, Eclipse): pure paper + sleek heading underline + accent dot
                        val lineRight = if (palette.hasMarginColumn) w * 0.60f else w - 12.dp.toPx()
                        val leftX = 10.dp.toPx()
                        drawLine(
                            color = Color(palette.textPrimary),
                            start = Offset(leftX, 13.dp.toPx()),
                            end = Offset(minOf(lineRight, leftX + 38.dp.toPx()), 13.dp.toPx()),
                            strokeWidth = 2.dp.toPx(),
                        )
                        drawLine(
                            color = Color(palette.border),
                            start = Offset(leftX, 19.dp.toPx()),
                            end = Offset(lineRight, 19.dp.toPx()),
                            strokeWidth = 0.8.dp.toPx(),
                        )
                        // Mini table / bullet cue
                        drawCircle(
                            color = Color(palette.accentBar),
                            radius = 1.4.dp.toPx(),
                            center = Offset(leftX + 1.5.dp.toPx(), 28.dp.toPx()),
                        )
                        drawLine(
                            color = Color(palette.textBody).copy(alpha = 0.55f),
                            start = Offset(leftX + 6.dp.toPx(), 28.dp.toPx()),
                            end = Offset(lineRight * 0.88f, 28.dp.toPx()),
                            strokeWidth = 1.4.dp.toPx(),
                        )
                        drawCircle(
                            color = Color(palette.accentBar),
                            radius = 1.4.dp.toPx(),
                            center = Offset(leftX + 1.5.dp.toPx(), 36.dp.toPx()),
                        )
                        drawLine(
                            color = Color(palette.textBody).copy(alpha = 0.40f),
                            start = Offset(leftX + 6.dp.toPx(), 36.dp.toPx()),
                            end = Offset(lineRight * 0.72f, 36.dp.toPx()),
                            strokeWidth = 1.4.dp.toPx(),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = style.label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    ),
                    color = if (selected) cs.onSurface else cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = style.subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = colors.textMuted,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun StudioSwitchRow(
    title: String,
    checked: Boolean,
    onToggle: () -> Unit,
    testTag: String,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Switch, onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = cs.onSurface,
        )
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = cs.onPrimary,
                checkedTrackColor = cs.primary,
                checkedBorderColor = cs.primary,
                uncheckedThumbColor = cs.onSurfaceVariant,
                uncheckedTrackColor = cs.surfaceVariant,
                uncheckedBorderColor = cs.outline,
            ),
        )
    }
}
