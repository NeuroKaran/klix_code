package com.klix.code.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.klix.code.data.model.DiffCalculator
import com.klix.code.data.model.EditorTab
import com.klix.code.data.model.FileDiff
import com.klix.code.data.model.FileNode
import com.klix.code.data.model.ProjectItem
import com.klix.code.data.repository.WorkspaceRepository
import com.klix.code.data.repository.WorkspaceRepositoryImpl
import com.klix.code.data.workspace.SandboxWorkspace
import com.klix.code.data.workspace.SandboxWorkspaceManager
import com.klix.code.data.workspace.SandboxWorkspaceManagerImpl
import com.klix.code.data.telemetry.KlixTelemetry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class EditorViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: WorkspaceRepository = WorkspaceRepositoryImpl(application),
    val workspaceManager: SandboxWorkspaceManager = SandboxWorkspaceManagerImpl(application),
    scopeOverride: CoroutineScope? = null
) : AndroidViewModel(application) {

    private val vmScope: CoroutineScope = scopeOverride ?: viewModelScope

    val activeWorkspace: StateFlow<SandboxWorkspace?> = workspaceManager.activeWorkspace
    val workspaces: StateFlow<List<SandboxWorkspace>> = workspaceManager.workspaces

    private val workspaceTabsMap = mutableMapOf<String, List<EditorTab>>()
    private val workspaceActiveTabMap = mutableMapOf<String, Uri?>()

    private val _recentProjects = MutableStateFlow<List<ProjectItem>>(emptyList())
    val recentProjects: StateFlow<List<ProjectItem>> = _recentProjects.asStateFlow()

    private val _currentProject = MutableStateFlow<ProjectItem?>(null)
    val currentProject: StateFlow<ProjectItem?> = _currentProject.asStateFlow()

    private val _fileTree = MutableStateFlow<FileNode?>(null)
    val fileTree: StateFlow<FileNode?> = _fileTree.asStateFlow()

    private val _openTabs = MutableStateFlow<List<EditorTab>>(emptyList())
    val openTabs: StateFlow<List<EditorTab>> = _openTabs.asStateFlow()

    private val _activeTabUri = MutableStateFlow<Uri?>(null)
    val activeTabUri: StateFlow<Uri?> = _activeTabUri.asStateFlow()

    private val _isWordWrap = MutableStateFlow(false)
    val isWordWrap: StateFlow<Boolean> = _isWordWrap.asStateFlow()

    private val _fontSizeSp = MutableStateFlow(14f)
    val fontSizeSp: StateFlow<Float> = _fontSizeSp.asStateFlow()

    private val _isSearchOpen = MutableStateFlow(false)
    val isSearchOpen: StateFlow<Boolean> = _isSearchOpen.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _replaceQuery = MutableStateFlow("")
    val replaceQuery: StateFlow<String> = _replaceQuery.asStateFlow()

    private val _activeDiff = MutableStateFlow<FileDiff?>(null)
    val activeDiff: StateFlow<FileDiff?> = _activeDiff.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>("Ready")
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _cursorPosition = MutableStateFlow(Pair(1, 1))
    val cursorPosition: StateFlow<Pair<Int, Int>> = _cursorPosition.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _autoSavedOnLeaveEvents = MutableSharedFlow<List<EditorTab>>(extraBufferCapacity = 8)
    val autoSavedOnLeaveEvents: SharedFlow<List<EditorTab>> = _autoSavedOnLeaveEvents.asSharedFlow()

    private val pendingClosingUris = mutableSetOf<Uri>()

    init {
        vmScope.launch {
            workspaceManager.initialize()
            val active = workspaceManager.activeWorkspace.value
            if (active != null) {
                openWorkspaceInternal(active)
            }
            workspaceManager.workspaces.collect { list ->
                _recentProjects.value = list.map { ProjectItem(it.rootUri, it.name, it.lastOpened) }
            }
        }
    }

    fun switchWorkspace(workspaceId: String) {
        vmScope.launch {
            val current = workspaceManager.activeWorkspace.value
            val autoSavedTabs = autosaveTabsInternal()
            if (current != null) {
                workspaceTabsMap[current.id] = _openTabs.value
                workspaceActiveTabMap[current.id] = _activeTabUri.value
            }
            val target = workspaceManager.switchWorkspace(workspaceId) ?: return@launch
            openWorkspaceInternal(target)
            if (autoSavedTabs.isNotEmpty()) {
                _autoSavedOnLeaveEvents.tryEmit(autoSavedTabs)
            }
        }
    }

    fun createWorkspace(name: String) {
        vmScope.launch {
            val current = workspaceManager.activeWorkspace.value
            val autoSavedTabs = autosaveTabsInternal()
            if (current != null) {
                workspaceTabsMap[current.id] = _openTabs.value
                workspaceActiveTabMap[current.id] = _activeTabUri.value
            }
            val result = workspaceManager.createWorkspace(name)
            result.onSuccess { newWs ->
                openWorkspaceInternal(newWs)
                if (autoSavedTabs.isNotEmpty()) {
                    _autoSavedOnLeaveEvents.tryEmit(autoSavedTabs)
                }
            }
        }
    }

    fun deleteWorkspace(workspaceId: String) {
        vmScope.launch {
            workspaceTabsMap.remove(workspaceId)
            workspaceActiveTabMap.remove(workspaceId)
            val success = workspaceManager.deleteWorkspace(workspaceId)
            if (success) {
                val nextActive = workspaceManager.activeWorkspace.value
                if (nextActive != null) {
                    openWorkspaceInternal(nextActive)
                }
            }
        }
    }

    private suspend fun openWorkspaceInternal(workspace: SandboxWorkspace) {
        _isLoading.value = true
        _statusMessage.value = "Opening workspace ${workspace.name}..."
        try {
            val isInitialWorkspaceLoad = _currentProject.value == null
            _currentProject.value = ProjectItem(workspace.rootUri, workspace.name, workspace.lastOpened)
            if (!isInitialWorkspaceLoad || _openTabs.value.isEmpty()) {
                _openTabs.value = workspaceTabsMap[workspace.id] ?: emptyList()
                _activeTabUri.value = workspaceActiveTabMap[workspace.id]
            }
            val tree = repository.loadTree(workspace.rootUri)
            _fileTree.value = tree
            _statusMessage.value = "Workspace loaded"
        } catch (e: Exception) {
            _statusMessage.value = "Failed to open workspace: ${e.message}"
        } finally {
            _isLoading.value = false
        }
    }

    fun loadRecentProjects() {
        vmScope.launch {
            val list = workspaceManager.getWorkspaces()
            _recentProjects.value = list.map { ProjectItem(it.rootUri, it.name, it.lastOpened) }
        }
    }

    fun openSandboxWorkspace() {
        vmScope.launch {
            val active = workspaceManager.activeWorkspace.value
            if (active != null) {
                openWorkspaceInternal(active)
            }
        }
    }

    fun openProject(uri: Uri, name: String) {
        val existingWs = workspaceManager.workspaces.value.find { it.rootUri == uri }
        if (existingWs != null) {
            switchWorkspace(existingWs.id)
            return
        }
        vmScope.launch {
            _isLoading.value = true
            _statusMessage.value = "Opening project $name..."
            try {
                _currentProject.value = ProjectItem(uri, name)
                refreshTree()
                _statusMessage.value = "Workspace loaded"
            } catch (e: Exception) {
                _statusMessage.value = "Failed to open project: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun refreshTree() {
        val proj = _currentProject.value ?: return
        vmScope.launch {
            _isLoading.value = true
            try {
                val tree = repository.loadTree(proj.uri)
                _fileTree.value = tree
            } catch (e: Exception) {
                _statusMessage.value = "Failed to load files: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun openFile(fileNode: FileNode) {
        if (fileNode.isDirectory) return

        val existingTab = _openTabs.value.find { it.uri == fileNode.uri }
        if (existingTab != null) {
            _activeTabUri.value = existingTab.uri
            return
        }

        vmScope.launch {
            _isLoading.value = true
            try {
                val content = repository.readFile(fileNode.uri)
                val newTab = EditorTab(
                    uri = fileNode.uri,
                    name = fileNode.name,
                    content = content,
                    originalContent = content
                )
                _openTabs.value = _openTabs.value + newTab
                _activeTabUri.value = newTab.uri
                _statusMessage.value = "Opened ${fileNode.name}"
            } catch (e: Exception) {
                _statusMessage.value = "Failed to read file: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun selectTab(uri: Uri) {
        _activeTabUri.value = uri
    }

    fun closeTab(uri: Uri) {
        val currentTabs = _openTabs.value
        val index = currentTabs.indexOfFirst { it.uri == uri }
        if (index >= 0) {
            val updated = currentTabs.toMutableList().apply { removeAt(index) }
            _openTabs.value = updated
            if (_activeTabUri.value == uri) {
                _activeTabUri.value = when {
                    updated.isEmpty() -> null
                    index < updated.size -> updated[index].uri
                    else -> updated.last().uri
                }
            }
        }
    }

    fun updateActiveTabContent(newContent: String) {
        val activeUri = _activeTabUri.value ?: return
        _openTabs.value = _openTabs.value.map { tab ->
            if (tab.uri == activeUri) {
                val isModified = newContent != tab.originalContent
                tab.copy(content = newContent, isModified = isModified)
            } else {
                tab
            }
        }
    }

    fun saveActiveTab(onComplete: (() -> Unit)? = null) {
        val activeUri = _activeTabUri.value ?: run {
            onComplete?.invoke()
            return
        }
        saveTab(activeUri, onComplete)
    }

    fun saveTab(uri: Uri, onComplete: (() -> Unit)? = null) {
        val tab = _openTabs.value.find { it.uri == uri } ?: run {
            onComplete?.invoke()
            return
        }
        if (!tab.isModified) {
            onComplete?.invoke()
            return
        }

        vmScope.launch {
            try {
                persistTabToDisk(tab)
            } finally {
                onComplete?.invoke()
            }
        }
    }

    fun saveAndCloseTab(uri: Uri) {
        val tab = _openTabs.value.find { it.uri == uri } ?: return
        if (!tab.isModified) {
            closeTab(uri)
            return
        }
        if (!pendingClosingUris.add(uri)) return

        vmScope.launch {
            try {
                val savedTab = persistTabToDisk(tab)
                if (savedTab != null) {
                    closeTab(uri)
                    _statusMessage.value = "Auto-saved ${savedTab.name}"
                    _autoSavedOnLeaveEvents.tryEmit(listOf(savedTab))
                }
            } finally {
                pendingClosingUris.remove(uri)
            }
        }
    }

    fun autosaveModifiedTabs(emitLeavePopup: Boolean = false) {
        if (_openTabs.value.none { it.isModified }) return
        vmScope.launch {
            val savedTabs = autosaveTabsInternal()
            if (savedTabs.isNotEmpty()) {
                _statusMessage.value = if (savedTabs.size == 1) {
                    "Auto-saved ${savedTabs.first().name}"
                } else {
                    "Auto-saved ${savedTabs.size} files"
                }
                if (emitLeavePopup) {
                    _autoSavedOnLeaveEvents.tryEmit(savedTabs)
                }
            }
        }
    }

    private suspend fun autosaveTabsInternal(): List<EditorTab> {
        val modifiedTabs = _openTabs.value.filter { it.isModified }
        if (modifiedTabs.isEmpty()) return emptyList()
        val savedTabs = mutableListOf<EditorTab>()
        for (tab in modifiedTabs) {
            persistTabToDisk(tab)?.let { savedTabs.add(it) }
        }
        return savedTabs
    }

    private suspend fun persistTabToDisk(tab: EditorTab): EditorTab? {
        return try {
            repository.writeFile(tab.uri, tab.content)
            val savedTab = tab.copy(isModified = false, originalContent = tab.content)
            _openTabs.value = _openTabs.value.map {
                if (it.uri == tab.uri && it.content == tab.content) savedTab else it
            }
            val activeWsId = workspaceManager.activeWorkspace.value?.id
            if (activeWsId != null) {
                workspaceTabsMap[activeWsId] = workspaceTabsMap[activeWsId]?.map {
                    if (it.uri == tab.uri && it.content == tab.content) savedTab else it
                } ?: emptyList()
            }
            _statusMessage.value = "Saved ${tab.name}"
            KlixTelemetry.recordBreadcrumb(
                category = "editor.file",
                message = "Saved tab ${tab.name}",
                data = mapOf("file" to tab.name)
            )
            savedTab
        } catch (e: Exception) {
            _statusMessage.value = "Error saving file: ${e.message}"
            KlixTelemetry.recordError(e, "Error saving file ${tab.name}", mapOf("file" to tab.name))
            null
        }
    }

    fun createFile(parentUri: Uri, fileName: String) {
        vmScope.launch {
            try {
                val newUri = repository.createFile(parentUri, fileName)
                if (newUri != null) {
                    refreshTree()
                    _statusMessage.value = "Created $fileName"
                    val node = FileNode(uri = newUri, name = fileName, isDirectory = false)
                    openFile(node)
                }
            } catch (e: Exception) {
                _statusMessage.value = "Failed to create file: ${e.message}"
            }
        }
    }

    fun createDirectory(parentUri: Uri, dirName: String) {
        vmScope.launch {
            try {
                val newUri = repository.createDirectory(parentUri, dirName)
                if (newUri != null) {
                    refreshTree()
                    _statusMessage.value = "Created directory $dirName"
                }
            } catch (e: Exception) {
                _statusMessage.value = "Failed to create directory: ${e.message}"
            }
        }
    }

    fun deleteNode(node: FileNode) {
        vmScope.launch {
            try {
                val deleted = repository.delete(node.uri)
                if (deleted) {
                    closeTab(node.uri)
                    refreshTree()
                    _statusMessage.value = "Deleted ${node.name}"
                }
            } catch (e: Exception) {
                _statusMessage.value = "Failed to delete: ${e.message}"
            }
        }
    }

    fun renameNode(node: FileNode, newName: String) {
        vmScope.launch {
            try {
                val renamed = repository.rename(node.uri, newName)
                if (renamed) {
                    refreshTree()
                    _openTabs.value = _openTabs.value.map {
                        if (it.uri == node.uri) it.copy(name = newName) else it
                    }
                    _statusMessage.value = "Renamed to $newName"
                }
            } catch (e: Exception) {
                _statusMessage.value = "Failed to rename: ${e.message}"
            }
        }
    }

    fun updateCursor(line: Int, col: Int) {
        _cursorPosition.value = Pair(line, col)
    }

    fun toggleWordWrap() {
        _isWordWrap.value = !_isWordWrap.value
    }

    fun zoomIn() {
        _fontSizeSp.value = (_fontSizeSp.value + 1f).coerceAtMost(28f)
    }

    fun zoomOut() {
        _fontSizeSp.value = (_fontSizeSp.value - 1f).coerceAtLeast(9f)
    }

    fun toggleSearch() {
        _isSearchOpen.value = !_isSearchOpen.value
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setReplaceQuery(query: String) {
        _replaceQuery.value = query
    }

    fun showProposedDiff(filePath: String, originalText: String, modifiedText: String, uri: Uri? = null) {
        val diff = DiffCalculator.computeDiff(
            filePath = filePath,
            originalText = originalText,
            modifiedText = modifiedText,
            fileUri = uri
        )
        _activeDiff.value = diff
    }

    fun applyActiveDiff() {
        val diff = _activeDiff.value ?: return
        val uri = diff.fileUri
        if (uri != null) {
            updateTabContentForUri(uri, diff.modifiedText)
            vmScope.launch {
                try {
                    repository.writeFile(uri, diff.modifiedText)
                    _statusMessage.value = "Applied diff to ${diff.filePath}"
                } catch (e: Exception) {
                    _statusMessage.value = "Failed to apply diff: ${e.message}"
                }
            }
        }
        _activeDiff.value = null
    }

    fun discardActiveDiff() {
        _activeDiff.value = null
        _statusMessage.value = "Diff discarded"
    }

    private fun updateTabContentForUri(uri: Uri, content: String) {
        _openTabs.value = _openTabs.value.map { tab ->
            if (tab.uri == uri) {
                tab.copy(content = content, isModified = false, originalContent = content)
            } else {
                tab
            }
        }
    }
}
