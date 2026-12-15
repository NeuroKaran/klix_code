package com.klix.code

import android.app.Application
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.klix.code.data.model.EditorTab
import com.klix.code.data.model.FileNode
import com.klix.code.data.model.ProjectItem
import com.klix.code.data.repository.SearchMatch
import com.klix.code.data.repository.WorkspaceRepository
import com.klix.code.data.workspace.SandboxWorkspace
import com.klix.code.data.workspace.SandboxWorkspaceManager
import com.klix.code.ui.viewmodel.EditorViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.io.File
import java.io.IOException

class EditorViewModelTest {

    private lateinit var mockApp: Application
    private lateinit var fakeRepo: FakeWorkspaceRepository
    private lateinit var fakeWorkspaceManager: FakeSandboxWorkspaceManager
    private lateinit var ws1Uri: Uri
    private lateinit var ws2Uri: Uri
    private lateinit var fileUri1: Uri
    private lateinit var fileUri2: Uri

    private class FakeWorkspaceRepository(
        private val initialFiles: Map<Uri, String> = emptyMap()
    ) : WorkspaceRepository {
        val writtenFiles = mutableMapOf<Uri, String>()
        var failOnWriteUri: Uri? = null

        private val files = initialFiles.toMutableMap()

        override suspend fun persistProjectPermission(uri: Uri, name: String) {}
        override suspend fun getRecentProjects(): List<ProjectItem> = emptyList()
        override suspend fun removeRecentProject(uri: Uri) {}
        override suspend fun loadTree(treeUri: Uri): FileNode? = FileNode(treeUri, "root", isDirectory = true)
        override suspend fun readFile(fileUri: Uri): String = files[fileUri] ?: ""
        override suspend fun writeFile(fileUri: Uri, content: String) {
            if (failOnWriteUri == fileUri) {
                throw IOException("Simulated disk write error")
            }
            files[fileUri] = content
            writtenFiles[fileUri] = content
        }
        override suspend fun createFile(parentDirUri: Uri, name: String): Uri? = null
        override suspend fun createDirectory(parentDirUri: Uri, name: String): Uri? = null
        override suspend fun delete(targetUri: Uri): Boolean = true
        override suspend fun rename(targetUri: Uri, newName: String): Boolean = true
        override suspend fun findDocumentByPath(treeUri: Uri, relativePath: String): DocumentFile? = null
        override suspend fun findOrCreateDocumentByPath(treeUri: Uri, relativePath: String): DocumentFile? = null
        override suspend fun searchFiles(
            treeUri: Uri,
            query: String,
            relativeScope: String?,
            maxResults: Int
        ): List<SearchMatch> = emptyList()
        override suspend fun listDirectory(treeUri: Uri, relativePath: String): List<FileNode> = emptyList()
    }

    private class FakeSandboxWorkspaceManager(
        private val wsList: List<SandboxWorkspace>
    ) : SandboxWorkspaceManager {
        private val _workspaces = MutableStateFlow(wsList)
        override val workspaces: StateFlow<List<SandboxWorkspace>> = _workspaces.asStateFlow()

        private val _activeWorkspace = MutableStateFlow<SandboxWorkspace?>(wsList.firstOrNull())
        override val activeWorkspace: StateFlow<SandboxWorkspace?> = _activeWorkspace.asStateFlow()

        override suspend fun initialize() {}
        override suspend fun getWorkspaces(): List<SandboxWorkspace> = _workspaces.value
        override suspend fun createWorkspace(name: String): Result<SandboxWorkspace> {
            val ws = SandboxWorkspace(
                id = "ws_${name.lowercase()}",
                name = name,
                directoryName = name.lowercase(),
                relativePath = "/workspaces/${name.lowercase()}",
                rootUri = mock(Uri::class.java)
            )
            _workspaces.value = _workspaces.value + ws
            _activeWorkspace.value = ws
            return Result.success(ws)
        }
        override suspend fun switchWorkspace(workspaceId: String): SandboxWorkspace? {
            val target = _workspaces.value.find { it.id == workspaceId } ?: return null
            _activeWorkspace.value = target
            return target
        }
        override suspend fun deleteWorkspace(workspaceId: String): Boolean = false
        override suspend fun renameWorkspace(workspaceId: String, newName: String): Boolean = false
        override fun getWorkspaceDirectory(workspace: SandboxWorkspace): File = File("/tmp/${workspace.directoryName}")
        override fun getWorkspaceDirectoryById(workspaceId: String): File? = File("/tmp/$workspaceId")
    }

    @Before
    fun setup() {
        mockApp = mock(Application::class.java)
        `when`(mockApp.applicationContext).thenReturn(mockApp)

        ws1Uri = mock(Uri::class.java)
        ws2Uri = mock(Uri::class.java)
        fileUri1 = mock(Uri::class.java)
        fileUri2 = mock(Uri::class.java)

        fakeRepo = FakeWorkspaceRepository(
            mapOf(
                fileUri1 to "print('initial')",
                fileUri2 to "fun main() {}"
            )
        )
        fakeWorkspaceManager = FakeSandboxWorkspaceManager(
            listOf(
                SandboxWorkspace("ws1", "Default", "default", "/workspaces/default", ws1Uri),
                SandboxWorkspace("ws2", "Second", "second", "/workspaces/second", ws2Uri)
            )
        )
    }

    private fun createViewModel(): EditorViewModel {
        return EditorViewModel(
            application = mockApp,
            repository = fakeRepo,
            workspaceManager = fakeWorkspaceManager,
            scopeOverride = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        )
    }

    @Test
    fun `saveAndCloseTab on modified tab autosaves to disk closes tab and emits leave event`() = runBlocking {
        val vm = createViewModel()
        val emitted = mutableListOf<List<EditorTab>>()
        val collectJob = launch(Dispatchers.Unconfined) {
            vm.autoSavedOnLeaveEvents.collect { emitted.add(it) }
        }

        try {
            vm.openFile(FileNode(uri = fileUri1, name = "main.py", isDirectory = false))
            vm.updateActiveTabContent("print('updated before leaving')")
            assertTrue(vm.openTabs.value.single().isModified)

            vm.saveAndCloseTab(fileUri1)

            assertTrue("Tab should be closed so user can leave immediately", vm.openTabs.value.isEmpty())
            assertEquals("print('updated before leaving')", fakeRepo.writtenFiles[fileUri1])
            assertEquals(1, emitted.size)
            assertEquals("main.py", emitted.single().single().name)
            assertFalse(emitted.single().single().isModified)
        } finally {
            collectJob.cancel()
        }
    }

    @Test
    fun `saveAndCloseTab on unmodified tab closes without writing or emitting popup event`() = runBlocking {
        val vm = createViewModel()
        val emitted = mutableListOf<List<EditorTab>>()
        val collectJob = launch(Dispatchers.Unconfined) {
            vm.autoSavedOnLeaveEvents.collect { emitted.add(it) }
        }

        try {
            vm.openFile(FileNode(uri = fileUri1, name = "main.py", isDirectory = false))
            assertFalse(vm.openTabs.value.single().isModified)

            vm.saveAndCloseTab(fileUri1)

            assertTrue(vm.openTabs.value.isEmpty())
            assertTrue("Unmodified tab should not write to disk", fakeRepo.writtenFiles.isEmpty())
            assertTrue("Unmodified tab should not emit autosave popup", emitted.isEmpty())
        } finally {
            collectJob.cancel()
        }
    }

    @Test
    fun `saveAndCloseTab keeps tab open and does not emit popup if disk write fails`() = runBlocking {
        val vm = createViewModel()
        val emitted = mutableListOf<List<EditorTab>>()
        val collectJob = launch(Dispatchers.Unconfined) {
            vm.autoSavedOnLeaveEvents.collect { emitted.add(it) }
        }

        try {
            fakeRepo.failOnWriteUri = fileUri1
            vm.openFile(FileNode(uri = fileUri1, name = "main.py", isDirectory = false))
            vm.updateActiveTabContent("print('unsaved edit')")

            vm.saveAndCloseTab(fileUri1)

            assertEquals("Tab must stay open if autosave write fails", 1, vm.openTabs.value.size)
            assertTrue(vm.openTabs.value.single().isModified)
            assertTrue(emitted.isEmpty())
            assertTrue(vm.statusMessage.value?.startsWith("Error saving file:") == true)
        } finally {
            collectJob.cancel()
        }
    }

    @Test
    fun `autosaveModifiedTabs persists changes silently when emitLeavePopup is false`() = runBlocking {
        val vm = createViewModel()
        val emitted = mutableListOf<List<EditorTab>>()
        val collectJob = launch(Dispatchers.Unconfined) {
            vm.autoSavedOnLeaveEvents.collect { emitted.add(it) }
        }

        try {
            vm.openFile(FileNode(uri = fileUri1, name = "main.py", isDirectory = false))
            vm.updateActiveTabContent("print('backgrounded edit')")

            vm.autosaveModifiedTabs(emitLeavePopup = false)

            assertEquals("print('backgrounded edit')", fakeRepo.writtenFiles[fileUri1])
            assertEquals(1, vm.openTabs.value.size)
            assertFalse("Tab should be clean after background autosave", vm.openTabs.value.single().isModified)
            assertTrue("Silent autosave should not emit popup event", emitted.isEmpty())
        } finally {
            collectJob.cancel()
        }
    }

    @Test
    fun `switchWorkspace autosaves modified tabs before switching and emits leave event`() = runBlocking {
        val vm = createViewModel()
        val emitted = mutableListOf<List<EditorTab>>()
        val collectJob = launch(Dispatchers.Unconfined) {
            vm.autoSavedOnLeaveEvents.collect { emitted.add(it) }
        }

        try {
            vm.openFile(FileNode(uri = fileUri1, name = "main.py", isDirectory = false))
            vm.updateActiveTabContent("print('before workspace switch')")

            vm.switchWorkspace("ws2")

            assertEquals("print('before workspace switch')", fakeRepo.writtenFiles[fileUri1])
            assertEquals("ws2", vm.activeWorkspace.value?.id)
            assertEquals(1, emitted.size)
            assertEquals("main.py", emitted.single().single().name)

            // Switching back preserves clean saved state
            vm.switchWorkspace("ws1")
            assertEquals(1, vm.openTabs.value.size)
            assertFalse(vm.openTabs.value.single().isModified)
        } finally {
            collectJob.cancel()
        }
    }
}

