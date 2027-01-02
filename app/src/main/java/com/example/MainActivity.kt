package com.example

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.notefix.data.ClipboardHelper
import com.example.notefix.data.NoteExporter
import com.example.notefix.data.ThemeMode
import com.example.notefix.ui.AppOverlay
import com.example.notefix.ui.AppTab
import com.example.notefix.ui.NoteFixViewModel
import com.example.notefix.ui.components.DockDestination
import com.example.notefix.ui.components.DockOrientation
import com.example.notefix.ui.components.FloatingDock
import com.example.notefix.ui.components.LoadingMorphMath
import com.example.notefix.ui.components.NoteFixLoadingScreen
import com.example.notefix.ui.components.ThemeRevealController
import com.example.notefix.ui.components.ThemeRevealHost
import com.example.notefix.ui.screens.BlockEditorScreen
import com.example.notefix.ui.screens.ConverterScreen
import com.example.notefix.ui.screens.ExportStudioScreen
import com.example.notefix.ui.screens.PersonalNotesScreen
import com.example.notefix.ui.screens.SettingsScreen
import com.example.notefix.ui.theme.LocalNoteFixColors
import com.example.notefix.ui.theme.NoteFixTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_NoteFix)
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            setTranslucent(false)
        }
        window.setBackgroundDrawableResource(R.color.splash_background)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashView ->
                splashView.remove()
            }
        }
        enableEdgeToEdge()
        setContent {
            val vm: NoteFixViewModel = viewModel()
            val state by vm.uiState.collectAsStateWithLifecycle()
            val launchScreenCompleted by vm.launchScreenCompleted.collectAsStateWithLifecycle()
            var mountMainApp by remember { mutableStateOf(launchScreenCompleted) }
            var isFirstFrameReady by remember { mutableStateOf(launchScreenCompleted) }

            LaunchedEffect(launchScreenCompleted) {
                if (launchScreenCompleted) {
                    mountMainApp = true
                } else if (!mountMainApp) {
                    // Let NoteFixLoadingScreen draw Frame 1 immediately before mounting the main tree.
                    withFrameNanos { }
                    mountMainApp = true
                }
            }

            val systemDark = isSystemInDarkTheme()
            val effectiveDarkMode = when (state.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            LaunchedEffect(effectiveDarkMode) {
                if (effectiveDarkMode) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                        ),
                        navigationBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                        ),
                    )
                }
            }

            NoteFixTheme(darkTheme = effectiveDarkMode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (mountMainApp) {
                        LaunchedEffect(Unit) {
                            isFirstFrameReady = true
                        }
                        ThemeRevealHost { revealController ->
                            NoteFixApp(
                                viewModel = vm,
                                revealController = revealController,
                                effectiveDarkMode = effectiveDarkMode,
                                systemDark = systemDark,
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = !launchScreenCompleted,
                        enter = EnterTransition.None,
                        exit = fadeOut(
                            animationSpec = tween(
                                durationMillis = LoadingMorphMath.EXIT_FADE_DURATION_MS,
                                easing = FastOutSlowInEasing,
                            ),
                        ) + scaleOut(
                            targetScale = 1.02f,
                            animationSpec = tween(
                                durationMillis = LoadingMorphMath.EXIT_FADE_DURATION_MS,
                                easing = FastOutSlowInEasing,
                            ),
                        ),
                    ) {
                        NoteFixLoadingScreen(
                            isReady = state.isInitialStateLoaded && isFirstFrameReady,
                            onFinished = { vm.markLaunchScreenCompleted() },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteFixApp(
    viewModel: NoteFixViewModel,
    revealController: ThemeRevealController,
    effectiveDarkMode: Boolean,
    systemDark: Boolean,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var activeNotesFolder by remember { mutableStateOf("") }

    val savedMsg = stringResource(R.string.snackbar_saved_file)
    val savedPdfMsg = stringResource(R.string.snackbar_saved_pdf)
    val savedImageMsg = stringResource(R.string.snackbar_saved_image)
    val savedCardsFormat = stringResource(R.string.snackbar_saved_cards)
    val saveFailedMsg = stringResource(R.string.snackbar_save_failed)

    var pendingCardIndex by remember { mutableStateOf(0) }

    val saveFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(state.activeExportMimeType),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(state.activeExportPayload.toByteArray(Charsets.UTF_8))
                        }
                        true
                    } catch (_: Exception) {
                        false
                    }
                }
                snackbarHostState.showSnackbar(if (ok) savedMsg else saveFailedMsg)
            }
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        if (uri != null) {
            val blocksSnapshot = state.activeExportBlocks
            val titleSnapshot = state.activeExportTitle
            val configSnapshot = state.exportConfig
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            NoteExporter.exportPdf(
                                context = context,
                                blocks = blocksSnapshot,
                                title = titleSnapshot,
                                config = configSnapshot,
                                outputStream = stream,
                            )
                        }
                        true
                    } catch (_: Exception) {
                        false
                    }
                }
                snackbarHostState.showSnackbar(if (ok) savedPdfMsg else saveFailedMsg)
            }
        }
    }

    val saveImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png"),
    ) { uri ->
        if (uri != null) {
            val blocksSnapshot = state.activeExportBlocks
            val titleSnapshot = state.activeExportTitle
            val configSnapshot = state.exportConfig
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            NoteExporter.exportPng(
                                context = context,
                                blocks = blocksSnapshot,
                                title = titleSnapshot,
                                config = configSnapshot,
                                outputStream = stream,
                            )
                        }
                        true
                    } catch (_: Exception) {
                        false
                    }
                }
                snackbarHostState.showSnackbar(if (ok) savedImageMsg else saveFailedMsg)
            }
        }
    }

    val saveCardLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png"),
    ) { uri ->
        if (uri != null) {
            val blocksSnapshot = state.activeExportBlocks
            val titleSnapshot = state.activeExportTitle
            val configSnapshot = state.exportConfig
            val indexSnapshot = pendingCardIndex
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            NoteExporter.exportPngCard(
                                context = context,
                                blocks = blocksSnapshot,
                                title = titleSnapshot,
                                config = configSnapshot,
                                cardIndex = indexSnapshot,
                                outputStream = stream,
                            )
                        }
                        true
                    } catch (_: Exception) {
                        false
                    }
                }
                snackbarHostState.showSnackbar(if (ok) savedImageMsg else saveFailedMsg)
            }
        }
    }

    val saveAllCardsFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri ->
        if (treeUri != null) {
            val blocksSnapshot = state.activeExportBlocks
            val titleSnapshot = state.activeExportTitle
            val configSnapshot = state.exportConfig
            val baseNameSnapshot = state.safeFileBaseName
            scope.launch {
                val count = withContext(Dispatchers.IO) {
                    try {
                        NoteExporter.exportAllPngCardsToTree(
                            context = context,
                            blocks = blocksSnapshot,
                            title = titleSnapshot,
                            config = configSnapshot,
                            baseName = baseNameSnapshot,
                            treeUri = treeUri,
                        )
                    } catch (_: Exception) {
                        0
                    }
                }
                if (count > 0) {
                    snackbarHostState.showSnackbar(savedCardsFormat.format(count))
                } else {
                    snackbarHostState.showSnackbar(saveFailedMsg)
                }
            }
        }
    }

    if (state.overlay != AppOverlay.NONE) {
        BackHandler {
            viewModel.navigateBackFromOverlay()
        }
    } else if (state.currentTab != AppTab.CONVERTER) {
        BackHandler {
            viewModel.selectTab(AppTab.CONVERTER)
        }
    }

    val showMessage: (String) -> Unit = { msg ->
        scope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    val undoActionLabel = stringResource(R.string.action_undo)
    val showUndoMessage: (String, () -> Unit) -> Unit = { msg, undoAction ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = undoActionLabel,
                withDismissAction = true,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                undoAction()
            }
        }
    }

    if (state.overlay == AppOverlay.EDITOR) {
        val personalDraft = state.activeNoteDraft
        val copiedNoteMsg = stringResource(R.string.snackbar_note_copied)
        val deletedNoteMsg = stringResource(R.string.snackbar_note_deleted)
        val sentHomeMsg = stringResource(R.string.snackbar_note_sent_home)
        val pinnedMsg = stringResource(R.string.snackbar_note_pinned)
        val unpinnedMsg = stringResource(R.string.snackbar_note_unpinned)

        val existingFolders = remember(state.personalNotes) {
            state.personalNotes.mapNotNull { it.folder.trim().ifEmpty { null } }
                .distinctBy { it.lowercase() }
                .sortedWith(String.CASE_INSENSITIVE_ORDER)
        }

        Box(modifier = Modifier.fillMaxSize()) {
            BlockEditorScreen(
                documentTitle = state.activeEditorTitle,
                rawTitle = state.rawActiveEditorTitle,
                editorSessionKey = personalDraft?.id ?: "home_editor",
                items = state.activeEditorItems,
                canUndo = state.canUndo,
                canRedo = state.canRedo,
                onBack = viewModel::navigateBackFromOverlay,
                onUpdateTitle = viewModel::updateDocumentTitle,
                onUndo = viewModel::undoEditorAction,
                onRedo = viewModel::redoEditorAction,
                onToggleSelect = viewModel::toggleItemSelection,
                onSelectAll = viewModel::selectAllItems,
                onClearSelection = viewModel::clearItemSelection,
                onSelectByKind = viewModel::selectItemsByKind,
                onMoveUp = viewModel::moveItemUp,
                onMoveDown = viewModel::moveItemDown,
                onDragStart = viewModel::beginDragReorder,
                onDragMove = viewModel::moveItemInDrag,
                onDragEnd = viewModel::endDragReorder,
                onDuplicate = viewModel::duplicateItem,
                onDelete = viewModel::deleteItem,
                onConvertKind = viewModel::convertItemKind,
                onDuplicateSelected = viewModel::duplicateSelectedItems,
                onDeleteSelected = viewModel::deleteSelectedItems,
                onMoveSelectedUp = viewModel::moveSelectedItemsUp,
                onMoveSelectedDown = viewModel::moveSelectedItemsDown,
                onSaveBlocks = viewModel::updateItemBlocks,
                onInsertEmptyBlock = viewModel::addEmptyBlock,
                onDiscardEmptyBlock = viewModel::discardEmptyNewItem,
                fixOptions = state.options,
                showBorderEffect = state.blockBorderEffectEnabled,
                onOpenExportStudio = { viewModel.openExportStudio(fromEditor = true) },
                isPinned = personalDraft?.pinned == true,
                onTogglePin = personalDraft?.let { draft ->
                    {
                        viewModel.togglePinPersonalNote(draft.id)
                        showMessage(if (draft.pinned) unpinnedMsg else pinnedMsg)
                    }
                },
                currentFolder = personalDraft?.folder.orEmpty(),
                existingFolders = existingFolders,
                onUpdateFolder = personalDraft?.let { draft ->
                    { folder -> viewModel.updatePersonalNoteFolder(draft.id, folder) }
                },
                onCopyNote = personalDraft?.let {
                    {
                        val text = viewModel.activePersonalNoteText()
                        if (text.isNotEmpty() &&
                            ClipboardHelper.copyPlainText(context, text, state.activeEditorTitle)
                        ) {
                            showMessage(copiedNoteMsg)
                        }
                    }
                },
                onSendToHome = personalDraft?.let {
                    {
                        viewModel.sendActivePersonalNoteToHome()
                        showMessage(sentHomeMsg)
                    }
                },
                onDeleteNote = personalDraft?.let { draft ->
                    {
                        viewModel.deletePersonalNote(draft.id)
                        showMessage(deletedNoteMsg)
                    }
                },
                onShowMessage = showMessage,
                onShowUndoMessage = showUndoMessage,
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 88.dp),
            )
        }
        return
    }

    if (state.overlay == AppOverlay.EXPORT_STUDIO) {
        Box(modifier = Modifier.fillMaxSize()) {
            ExportStudioScreen(
                documentTitle = state.activeExportTitle,
                itemCount = state.activeExportItemCount,
                blocks = state.activeExportBlocks,
                noteSourceText = state.activeExportSourceText,
                noteExtension = state.activeExportExtension,
                config = state.exportConfig,
                onBack = viewModel::navigateBackFromOverlay,
                onUpdateConfig = viewModel::updateExportConfig,
                onExportPdf = {
                    savePdfLauncher.launch("${state.safeFileBaseName}.pdf")
                },
                onExportLongPng = {
                    saveImageLauncher.launch("${state.safeFileBaseName}.png")
                },
                onExportPngCard = { cardIndex ->
                    pendingCardIndex = cardIndex
                    val num = String.format(java.util.Locale.US, "%02d", cardIndex + 1)
                    saveCardLauncher.launch("${state.safeFileBaseName}-card-$num.png")
                },
                onExportAllPngCards = {
                    saveAllCardsFolderLauncher.launch(null)
                },
                onExportNote = {
                    saveFileLauncher.launch("${state.safeFileBaseName}.${state.activeExportExtension}")
                },
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 84.dp),
            )
        }
        return
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
    ) {
        val useRail = maxWidth >= 760.dp && state.verticalDockOnWide
        val isCompact = maxWidth < 760.dp
        val view = LocalView.current
        var isImeVisible by remember {
            mutableStateOf(
                ViewCompat.getRootWindowInsets(view)
                    ?.isVisible(WindowInsetsCompat.Type.ime()) == true
            )
        }
        DisposableEffect(view) {
            val listener = android.view.ViewTreeObserver.OnGlobalLayoutListener {
                isImeVisible = ViewCompat.getRootWindowInsets(view)
                    ?.isVisible(WindowInsetsCompat.Type.ime()) == true
            }
            view.viewTreeObserver.addOnGlobalLayoutListener(listener)
            onDispose {
                view.viewTreeObserver.removeOnGlobalLayoutListener(listener)
            }
        }
        val hideBottomDockForIme = isCompact && isImeVisible
        val hazeState = remember { HazeState() }
        val dockDestinations = NavItems.map { item ->
            DockDestination(
                id = item.tab.name.lowercase(),
                label = stringResource(item.labelRes),
                iconRes = item.iconRes,
                selected = state.currentTab == item.tab,
                onClick = { viewModel.selectTab(item.tab) },
                testTag = if (useRail) {
                    "rail_${item.tab.name.lowercase()}"
                } else {
                    "nav_${item.tab.name.lowercase()}"
                },
            )
        }

        // Everything inside hazeSource (background gradient + screens) is sampled by the liquid-glass dock
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState)
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(colors.bgTop, colors.bgBottom),
                    )
                ),
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(
                            bottom = if (!useRail && !hideBottomDockForIme && state.currentTab == AppTab.SETTINGS) 78.dp else 0.dp
                        ),
                    )
                },
                floatingActionButton = {
                    AnimatedVisibility(
                        visible = state.currentTab != AppTab.SETTINGS && !hideBottomDockForIme,
                        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.85f, animationSpec = tween(180)),
                        exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.85f, animationSpec = tween(140)),
                        modifier = Modifier.padding(bottom = if (useRail) 0.dp else 78.dp),
                    ) {
                        val isNotesTab = state.currentTab == AppTab.NOTES
                        ExtendedFloatingActionButton(
                            onClick = {
                                val folder = if (isNotesTab) activeNotesFolder else ""
                                viewModel.openNewPersonalNote(folder)
                            },
                            expanded = isNotesTab,
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary,
                            shape = RoundedCornerShape(16.dp),
                            elevation = FloatingActionButtonDefaults.elevation(
                                defaultElevation = 4.dp,
                                pressedElevation = 6.dp,
                            ),
                            icon = {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = stringResource(R.string.notes_new),
                                    modifier = Modifier.size(22.dp),
                                )
                            },
                            text = {
                                Text(
                                    text = stringResource(R.string.notes_new),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    maxLines = 1,
                                )
                            },
                            modifier = Modifier.testTag(
                                if (isNotesTab) "notes_new_fab" else "home_new_note_fab"
                            ),
                        )
                    }
                },
                topBar = {
                    NoteFixTopBar(
                        darkMode = effectiveDarkMode,
                        onToggleDarkMode = { buttonCenter ->
                            revealController.toggleTheme(
                                originInRoot = buttonCenter,
                                fromCenter = state.themeTransitionFromCenter,
                                durationMillis = 420,
                                onApplyTheme = { viewModel.toggleDarkMode(effectiveDarkMode) },
                            )
                        },
                        onBrandClick = { viewModel.selectTab(AppTab.CONVERTER) },
                    )
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(start = if (useRail) 100.dp else 0.dp),
                ) {
                    Crossfade(
                        targetState = state.currentTab,
                        label = "tab_crossfade",
                    ) { tab ->
                        when (tab) {
                            AppTab.CONVERTER -> {
                                val savedToNotesMsg = stringResource(R.string.snackbar_saved_to_notes)
                                val openLabel = stringResource(R.string.action_open)
                                ConverterScreen(
                                    state = state,
                                    onChangeInput = viewModel::updateInput,
                                    onClearInput = viewModel::clearInput,
                                    onSelectOutputMode = viewModel::setOutputMode,
                                    onSelectOutputViewMode = viewModel::setOutputViewMode,
                                    onOpenEditor = viewModel::openEditor,
                                    onOpenExportStudio = { viewModel.openExportStudio(fromEditor = false) },
                                    onSaveToNotes = {
                                        val noteId = viewModel.saveConverterNoteToLibrary()
                                        if (noteId != null) {
                                            scope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                val result = snackbarHostState.showSnackbar(
                                                    message = savedToNotesMsg,
                                                    actionLabel = openLabel,
                                                    withDismissAction = true,
                                                    duration = SnackbarDuration.Short,
                                                )
                                                if (result == SnackbarResult.ActionPerformed) {
                                                    viewModel.openPersonalNote(noteId)
                                                }
                                            }
                                        }
                                    },
                                    onShowMessage = showMessage,
                                    bottomDockVisible = !useRail && !hideBottomDockForIme,
                                )
                            }

                            AppTab.NOTES -> {
                                val sentHomeMsg = stringResource(R.string.snackbar_note_sent_home)
                                PersonalNotesScreen(
                                    notes = state.personalNotes,
                                    onCreateNote = { initialFolder -> viewModel.openNewPersonalNote(initialFolder) },
                                    onOpenNote = viewModel::openPersonalNote,
                                    onTogglePin = viewModel::togglePinPersonalNote,
                                    onUpdateFolder = viewModel::updatePersonalNoteFolder,
                                    onDeleteNote = viewModel::deletePersonalNote,
                                    onSendToHome = { note ->
                                        viewModel.sendPersonalNoteToHome(note.title, note.content)
                                        showMessage(sentHomeMsg)
                                    },
                                    onOpenExportStudio = { note ->
                                        viewModel.exportPersonalNote(note.title, note.content)
                                    },
                                    onActiveFolderChanged = { folder ->
                                        activeNotesFolder = folder
                                    },
                                    onShowMessage = showMessage,
                                )
                            }

                            AppTab.SETTINGS -> SettingsScreen(
                                options = state.options,
                                themeMode = state.themeMode,
                                themeTransitionFromCenter = state.themeTransitionFromCenter,
                                verticalDockOnWide = state.verticalDockOnWide,
                                blockBorderEffectEnabled = state.blockBorderEffectEnabled,
                                onChangeOptions = viewModel::updateOptions,
                                onSelectThemeMode = { mode, origin ->
                                    if (mode != state.themeMode) {
                                        val targetIsDark = when (mode) {
                                            ThemeMode.SYSTEM -> systemDark
                                            ThemeMode.LIGHT -> false
                                            ThemeMode.DARK -> true
                                        }
                                        if (targetIsDark != effectiveDarkMode) {
                                            revealController.toggleTheme(
                                                originInRoot = origin,
                                                fromCenter = state.themeTransitionFromCenter,
                                                durationMillis = 420,
                                                onApplyTheme = { viewModel.setThemeMode(mode) },
                                            )
                                        } else {
                                            viewModel.setThemeMode(mode)
                                        }
                                    }
                                },
                                onToggleTransitionFromCenter = viewModel::setThemeTransitionFromCenter,
                                onToggleVerticalDockOnWide = viewModel::setVerticalDockOnWide,
                                onToggleBlockBorderEffect = viewModel::setBlockBorderEffectEnabled,
                                onResetOptions = viewModel::resetOptions,
                                onShowMessage = showMessage,
                            )
                        }
                    }
                }
            }
        }

        // Floating liquid-glass dock sits outside hazeSource to avoid recursive sampling
        if (useRail) {
            FloatingDock(
                destinations = dockDestinations,
                hazeState = hazeState,
                orientation = DockOrientation.Vertical,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 16.dp),
            )
        } else {
            AnimatedVisibility(
                visible = !hideBottomDockForIme,
                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.96f, animationSpec = tween(180)),
                exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.96f, animationSpec = tween(140)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                FloatingDock(
                    destinations = dockDestinations,
                    hazeState = hazeState,
                    orientation = DockOrientation.Horizontal,
                )
            }
        }
    }
}

@Composable
private fun NoteFixTopBar(
    darkMode: Boolean,
    onToggleDarkMode: (Offset?) -> Unit,
    onBrandClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    var toggleButtonCenter by remember { mutableStateOf<Offset?>(null) }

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
                    .height(60.dp)
                    .padding(start = 16.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    onClick = onBrandClick,
                    color = Color.Transparent,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(32.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = cs.surfaceVariant,
                            border = BorderStroke(1.dp, cs.outline),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_notefix_logo),
                                contentDescription = stringResource(R.string.app_name),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(8.dp)),
                            )
                        }
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                letterSpacing = (-0.4).sp,
                            ),
                            color = cs.onSurface,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(
                        onClick = { onToggleDarkMode(toggleButtonCenter) },
                        modifier = Modifier
                            .onGloballyPositioned { coords ->
                                toggleButtonCenter = coords.boundsInRoot().center
                            }
                            .testTag("theme_toggle_button"),
                    ) {
                        AnimatedContent(
                            targetState = darkMode,
                            transitionSpec = {
                                (fadeIn(tween(180)) + scaleIn(initialScale = 0.7f, animationSpec = tween(220))) togetherWith
                                    (fadeOut(tween(140)) + scaleOut(targetScale = 0.7f, animationSpec = tween(180)))
                            },
                            label = "theme_icon_transition",
                        ) { isDark ->
                            Icon(
                                imageVector = if (isDark) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                                contentDescription = stringResource(
                                    if (isDark) R.string.toggle_light_mode_cd else R.string.toggle_dark_mode_cd
                                ),
                                modifier = Modifier.size(20.dp),
                                tint = cs.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = cs.outline, thickness = 1.dp)
        }
    }
}

private data class NavItemSpec(
    val tab: AppTab,
    val labelRes: Int,
    val iconRes: Int,
)

private val NavItems = listOf(
    NavItemSpec(
        tab = AppTab.CONVERTER,
        labelRes = R.string.nav_converter,
        iconRes = R.drawable.ic_dock_home,
    ),
    NavItemSpec(
        tab = AppTab.NOTES,
        labelRes = R.string.nav_notes,
        iconRes = R.drawable.ic_dock_notes,
    ),
    NavItemSpec(
        tab = AppTab.SETTINGS,
        labelRes = R.string.nav_settings,
        iconRes = R.drawable.ic_dock_settings,
    ),
)
