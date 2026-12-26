package com.example.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.ai.AssistantService
import com.example.ai.AssistantUiState
import com.example.data.DeskDatabase
import com.example.data.DeskFileEntity
import com.example.data.DeskFileType
import com.example.data.DeskFolderEntity
import com.example.data.DeskPreferences
import com.example.data.DeskRepository
import com.example.engine.ExportAndUpdateHelper
import com.example.engine.ReleaseCheckResult
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "DeskViewModel"

sealed interface DeskDestination {
    data object Hub : DeskDestination
    data class Editor(val fileId: String, val fileType: DeskFileType) : DeskDestination
}

sealed interface UpdateDialogState {
    data object Idle : UpdateDialogState
    data object Checking : UpdateDialogState
    data class Result(val result: ReleaseCheckResult) : UpdateDialogState
}

class DeskViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = DeskPreferences(application)
    private val database = DeskDatabase.getInstance(application)
    private val repository = DeskRepository(database.deskDao(), preferences)
    private val assistantService = AssistantService()

    val files: StateFlow<List<DeskFileEntity>> = repository.allFiles.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val folders: StateFlow<List<DeskFolderEntity>> = repository.allFolders.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val themeMode: StateFlow<ThemeMode> = preferences.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ThemeMode.DARK,
    )

    val githubOwner: StateFlow<String> = preferences.githubOwner.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DeskPreferences.DEFAULT_REPO_OWNER,
    )

    val githubRepo: StateFlow<String> = preferences.githubRepo.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DeskPreferences.DEFAULT_REPO_NAME,
    )

    private val _destination = MutableStateFlow<DeskDestination>(DeskDestination.Hub)
    val destination: StateFlow<DeskDestination> = _destination.asStateFlow()

    private val _assistantState = MutableStateFlow<AssistantUiState>(AssistantUiState.Idle)
    val assistantState: StateFlow<AssistantUiState> = _assistantState.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateDialogState>(UpdateDialogState.Idle)
    val updateState: StateFlow<UpdateDialogState> = _updateState.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private var assistantJob: Job? = null

    init {
        viewModelScope.launch {
            repository.seedIfNeeded()
        }
    }

    fun openFile(file: DeskFileEntity) {
        _assistantState.value = AssistantUiState.Idle
        _destination.value = DeskDestination.Editor(file.id, file.fileType)
    }

    fun navigateToHub() {
        assistantJob?.cancel()
        _assistantState.value = AssistantUiState.Idle
        _destination.value = DeskDestination.Hub
    }

    fun createAndOpenFile(type: DeskFileType, title: String = "", folderId: String? = null) {
        viewModelScope.launch {
            val file = repository.createNewFile(type = type, title = title, folderId = folderId)
            openFile(file)
        }
    }

    suspend fun loadFile(id: String): DeskFileEntity? = repository.getFileById(id)

    fun saveFile(id: String, title: String, contentJson: String) {
        viewModelScope.launch {
            repository.saveFileContent(id, title, contentJson)
        }
    }

    fun renameFile(id: String, newTitle: String) {
        viewModelScope.launch {
            repository.renameFile(id, newTitle)
            _toastMessage.tryEmit("Renamed to ${newTitle.trim()}")
        }
    }

    fun toggleStar(file: DeskFileEntity) {
        viewModelScope.launch {
            repository.setStarred(file.id, !file.isStarred)
        }
    }

    fun moveToTrash(file: DeskFileEntity) {
        viewModelScope.launch {
            repository.moveToTrash(file.id)
            _toastMessage.tryEmit("Moved \"${file.title}\" to Trash")
        }
    }

    fun restoreFile(file: DeskFileEntity) {
        viewModelScope.launch {
            repository.restoreFromTrash(file.id)
            _toastMessage.tryEmit("Restored \"${file.title}\"")
        }
    }

    fun deletePermanently(file: DeskFileEntity) {
        viewModelScope.launch {
            repository.deletePermanently(file.id)
            _toastMessage.tryEmit("Deleted permanently")
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            repository.emptyTrash()
            _toastMessage.tryEmit("Trash emptied")
        }
    }

    fun moveToFolder(fileId: String, folderId: String?) {
        viewModelScope.launch {
            repository.moveToFolder(fileId, folderId)
            _toastMessage.tryEmit("Folder updated")
        }
    }

    fun createFolder(name: String, colorKey: String) {
        viewModelScope.launch {
            repository.createFolder(name, colorKey)
            _toastMessage.tryEmit("Folder created")
        }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            repository.deleteFolder(folderId)
            _toastMessage.tryEmit("Folder removed")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun saveGitHubRepo(owner: String, repo: String) {
        viewModelScope.launch {
            preferences.setGitHubRepo(owner, repo)
            _toastMessage.tryEmit("Update source saved")
        }
    }

    fun checkForUpdates(owner: String, repo: String) {
        viewModelScope.launch {
            _updateState.value = UpdateDialogState.Checking
            val result = ExportAndUpdateHelper.checkGitHubRelease(
                owner = owner,
                repo = repo,
                currentVersion = BuildConfig.VERSION_NAME,
            )
            _updateState.value = UpdateDialogState.Result(result)
        }
    }

    fun resetUpdateState() {
        _updateState.value = UpdateDialogState.Idle
    }

    fun exportBackupJson(context: Context) {
        viewModelScope.launch {
            val json = repository.exportWorkspaceJson()
            val stamp = System.currentTimeMillis() / 1000
            val res = ExportAndUpdateHelper.shareExportFile(
                context = context,
                fileName = "mmj_core_desk_27_backup_$stamp.json",
                mimeType = "application/json",
                content = json,
            )
            if (res.isSuccess) {
                _toastMessage.tryEmit("Backup JSON ready to save or share")
            } else {
                _toastMessage.tryEmit("Export failed: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    fun restoreBackupJson(rawJson: String) {
        viewModelScope.launch {
            val res = repository.restoreWorkspaceJson(rawJson)
            res.onSuccess { (folderCount, fileCount) ->
                _toastMessage.tryEmit("Restored $fileCount files & $folderCount folders")
            }.onFailure { err ->
                _toastMessage.tryEmit("Invalid backup JSON: ${err.localizedMessage ?: "Parse error"}")
            }
        }
    }

    fun requestAssistantDraft(
        moduleType: DeskFileType,
        userPrompt: String,
        contextSnippet: String,
    ) {
        if (userPrompt.isBlank()) return
        if (!isOnline()) {
            _assistantState.value = AssistantUiState.Error(
                "You appear to be offline. Your documents remain safe locally — reconnect to ask Assistant."
            )
            return
        }
        assistantJob?.cancel()
        assistantJob = viewModelScope.launch {
            _assistantState.value = AssistantUiState.Loading
            try {
                val result = assistantService.streamDraft(
                    moduleType = moduleType,
                    userPrompt = userPrompt,
                    contextSnippet = contextSnippet,
                    onChunk = { partial ->
                        _assistantState.value = AssistantUiState.Streaming(partial)
                    }
                )
                if (result.isNotBlank()) {
                    _assistantState.value = AssistantUiState.Success(result)
                } else {
                    _assistantState.value = AssistantUiState.Error("Assistant returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Assistant request timed out", e)
                _assistantState.value = AssistantUiState.Error(
                    "Request timed out. Please try a shorter prompt or retry."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Assistant request failed", e)
                _assistantState.value = AssistantUiState.Error(
                    e.localizedMessage ?: "Assistant could not complete the request."
                )
            }
        }
    }

    fun clearAssistantState() {
        assistantJob?.cancel()
        _assistantState.value = AssistantUiState.Idle
    }

    fun emitToast(message: String) {
        _toastMessage.tryEmit(message)
    }

    private fun isOnline(): Boolean {
        val cm = getApplication<Application>()
            .getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
