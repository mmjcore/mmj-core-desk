package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.DeskFileEntity
import com.example.data.DeskFileType
import com.example.data.configureAppCheck
import com.example.ui.DeskDestination
import com.example.ui.DeskViewModel
import com.example.ui.docs.DocsEditorScreen
import com.example.ui.hub.FileHubScreen
import com.example.ui.sheets.SheetsEditorScreen
import com.example.ui.slides.SlidesEditorScreen
import com.example.ui.theme.DeskTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val viewModel: DeskViewModel = viewModel()
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()

            DeskTheme(themeMode = themeMode) {
                DeskAppRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun DeskAppRoot(viewModel: DeskViewModel) {
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    val files by viewModel.files.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val githubOwner by viewModel.githubOwner.collectAsStateWithLifecycle()
    val githubRepo by viewModel.githubRepo.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val assistantState by viewModel.assistantState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val dest = destination) {
            DeskDestination.Hub -> {
                FileHubScreen(
                    files = files,
                    folders = folders,
                    themeMode = themeMode,
                    githubOwner = githubOwner,
                    githubRepo = githubRepo,
                    updateState = updateState,
                    onCreateFile = { type, folderId -> viewModel.createAndOpenFile(type, folderId = folderId) },
                    onOpenFile = viewModel::openFile,
                    onRenameFile = viewModel::renameFile,
                    onToggleStar = viewModel::toggleStar,
                    onMoveToTrash = viewModel::moveToTrash,
                    onRestoreFile = viewModel::restoreFile,
                    onDeletePermanently = viewModel::deletePermanently,
                    onEmptyTrash = viewModel::emptyTrash,
                    onMoveToFolder = viewModel::moveToFolder,
                    onCreateFolder = viewModel::createFolder,
                    onDeleteFolder = viewModel::deleteFolder,
                    onSetThemeMode = viewModel::setThemeMode,
                    onSaveGitHubRepo = viewModel::saveGitHubRepo,
                    onCheckForUpdates = viewModel::checkForUpdates,
                    onResetUpdateState = viewModel::resetUpdateState,
                    onExportBackupJson = { viewModel.exportBackupJson(context) },
                    onRestoreBackupJson = viewModel::restoreBackupJson,
                )
            }
            is DeskDestination.Editor -> {
                var loadedFile by remember(dest.fileId) { mutableStateOf<DeskFileEntity?>(null) }
                LaunchedEffect(dest.fileId) {
                    loadedFile = files.firstOrNull { it.id == dest.fileId } ?: viewModel.loadFile(dest.fileId)
                }
                val file = loadedFile
                if (file == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    when (dest.fileType) {
                        DeskFileType.DOC -> DocsEditorScreen(
                            file = file,
                            assistantState = assistantState,
                            onSave = { t, json -> viewModel.saveFile(file.id, t, json) },
                            onBack = viewModel::navigateToHub,
                            onAskAssistant = { prompt, ctx ->
                                viewModel.requestAssistantDraft(DeskFileType.DOC, prompt, ctx)
                            },
                            onClearAssistant = viewModel::clearAssistantState,
                            onToast = viewModel::emitToast,
                        )
                        DeskFileType.SHEET -> SheetsEditorScreen(
                            file = file,
                            assistantState = assistantState,
                            onSave = { t, json -> viewModel.saveFile(file.id, t, json) },
                            onBack = viewModel::navigateToHub,
                            onAskAssistant = { prompt, ctx ->
                                viewModel.requestAssistantDraft(DeskFileType.SHEET, prompt, ctx)
                            },
                            onClearAssistant = viewModel::clearAssistantState,
                            onToast = viewModel::emitToast,
                        )
                        DeskFileType.SLIDE -> SlidesEditorScreen(
                            file = file,
                            assistantState = assistantState,
                            onSave = { t, json -> viewModel.saveFile(file.id, t, json) },
                            onBack = viewModel::navigateToHub,
                            onAskAssistant = { prompt, ctx ->
                                viewModel.requestAssistantDraft(DeskFileType.SLIDE, prompt, ctx)
                            },
                            onClearAssistant = viewModel::clearAssistantState,
                            onToast = viewModel::emitToast,
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        )
    }
}
