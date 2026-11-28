package com.maxigimenez.nodes.feature.nodes

import androidx.lifecycle.SavedStateHandle
import com.maxigimenez.nodes.core.platform.ImageCompressor
import com.maxigimenez.nodes.core.platform.MediaStorageSaver
import com.maxigimenez.nodes.core.platform.ReminderAlarmScheduler
import com.maxigimenez.nodes.domain.model.AppLanguage
import com.maxigimenez.nodes.domain.model.AppSettings
import com.maxigimenez.nodes.domain.model.AppTheme
import com.maxigimenez.nodes.domain.model.ChecklistItem
import com.maxigimenez.nodes.domain.model.EntryType
import com.maxigimenez.nodes.domain.model.FontScaleOption
import com.maxigimenez.nodes.domain.model.Node
import com.maxigimenez.nodes.domain.model.NodeEntry
import com.maxigimenez.nodes.domain.model.UserProfile
import com.maxigimenez.nodes.domain.repository.NodeRepository
import com.maxigimenez.nodes.domain.repository.SettingsRepository
import com.maxigimenez.nodes.domain.repository.UserRepository
import com.maxigimenez.nodes.feature.auth.FakeAuthRepository
import com.maxigimenez.nodes.feature.nodes.chat.NodeChatAction
import com.maxigimenez.nodes.feature.nodes.chat.NodeChatViewModel
import com.maxigimenez.nodes.feature.nodes.editor.NoteEditorAction
import com.maxigimenez.nodes.feature.nodes.editor.NoteEditorEffect
import com.maxigimenez.nodes.feature.nodes.editor.NoteEditorViewModel
import com.maxigimenez.nodes.feature.nodes.info.NodeInfoAction
import com.maxigimenez.nodes.feature.nodes.info.NodeInfoEffect
import com.maxigimenez.nodes.feature.nodes.info.NodeInfoViewModel
import com.maxigimenez.nodes.feature.nodes.list.NodeListDialog
import com.maxigimenez.nodes.feature.nodes.list.NodesListAction
import com.maxigimenez.nodes.feature.nodes.list.NodesListViewModel
import com.maxigimenez.nodes.feature.settings.SettingsAction
import com.maxigimenez.nodes.feature.settings.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NodesAndSettingsViewModelsTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `NodesListViewModel creates node and uppercases invite code`() = runTest {
        val auth = FakeAuthRepository(initialUid = "u1")
        val nodeRepo = FakeNodeRepository()
        val vm = NodesListViewModel(SavedStateHandle(), nodeRepo, auth)

        vm.onAction(NodesListAction.OpenCreateDialog)
        assertEquals(NodeListDialog.CREATE_NODE, vm.uiState.value.activeDialog)
        vm.onAction(NodesListAction.NodeNameChanged("Proyecto X"))
        vm.onAction(NodesListAction.ConfirmCreateNode)

        assertEquals(1, nodeRepo.nodesFlow.value.size)
        assertEquals("Proyecto X", nodeRepo.nodesFlow.value.first().name)
        assertEquals(NodeListDialog.NONE, vm.uiState.value.activeDialog)

        vm.onAction(NodesListAction.OpenJoinDialog)
        vm.onAction(NodesListAction.InviteCodeChanged("ab12cd"))
        assertEquals("AB12CD", vm.uiState.value.inviteCodeInput)
    }

    @Test
    fun `NodeChatViewModel filters categories and syncs reminders automatically`() = runTest {
        val auth = FakeAuthRepository(initialUid = "u1")
        val nodeRepo = FakeNodeRepository(
            initialNode = Node(id = "N1", name = "Nodo 1", ownerId = "u1", members = listOf("u1")),
            initialEntries = listOf(
                NodeEntry(id = "e1", value = "Nota 1", type = EntryType.MESSAGE, category = "Trabajo", userId = "u1"),
                NodeEntry(
                    id = "e2",
                    value = "Alarma",
                    type = EntryType.REMINDER,
                    category = "Personal",
                    items = listOf(ChecklistItem(text = "9999999999999", isChecked = true)),
                    userId = "u1"
                )
            )
        )
        val userRepo = FakeUserRepository(UserProfile(id = "u1", firstName = "Maxi"))
        val alarmScheduler = FakeReminderAlarmScheduler()

        val vm = NodeChatViewModel(
            savedStateHandle = SavedStateHandle(mapOf("nodeId" to "N1")),
            nodeRepository = nodeRepo,
            userRepository = userRepo,
            authRepository = auth,
            imageCompressor = FakeImageCompressor(),
            mediaStorageSaver = FakeMediaStorageSaver(),
            reminderAlarmScheduler = alarmScheduler
        )

        assertEquals(listOf("Personal", "Trabajo"), vm.uiState.value.availableCategories)
        assertEquals(1, alarmScheduler.syncCount)

        vm.onAction(NodeChatAction.ToggleCategoryFilter("Trabajo"))
        assertEquals(1, vm.uiState.value.filteredEntries.size)
        assertEquals("e1", vm.uiState.value.filteredEntries.first().id)
    }

    @Test
    fun `NodeInfoViewModel leaves node and emits navigation back to list`() = runTest {
        val auth = FakeAuthRepository(initialUid = "u1")
        val nodeRepo = FakeNodeRepository(
            initialNode = Node(id = "N1", name = "Nodo 1", ownerId = "u1", members = listOf("u1"))
        )
        val userRepo = FakeUserRepository(UserProfile(id = "u1", firstName = "Maxi"))
        val vm = NodeInfoViewModel(
            savedStateHandle = SavedStateHandle(mapOf("nodeId" to "N1")),
            nodeRepository = nodeRepo,
            userRepository = userRepo,
            authRepository = auth,
            imageCompressor = FakeImageCompressor()
        )

        vm.onAction(NodeInfoAction.ConfirmLeaveNode)
        assertTrue(nodeRepo.leftNodes.contains("N1"))
        // First effect is ShowMessage, second is NavigateToNodesList
        val firstEffect = vm.effects.first()
        assertTrue(firstEffect is NodeInfoEffect.ShowMessage)
        val secondEffect = vm.effects.first()
        assertEquals(NodeInfoEffect.NavigateToNodesList, secondEffect)
    }

    @Test
    fun `NoteEditorViewModel records undo redo and saves new note on exit`() = runTest {
        val auth = FakeAuthRepository(initialUid = "u1")
        val nodeRepo = FakeNodeRepository(
            initialNode = Node(id = "N1", name = "Nodo 1", ownerId = "u1", members = listOf("u1"))
        )
        val userRepo = FakeUserRepository(UserProfile(id = "u1", firstName = "Maxi"))
        val vm = NoteEditorViewModel(
            savedStateHandle = SavedStateHandle(mapOf("nodeId" to "N1")),
            nodeRepository = nodeRepo,
            userRepository = userRepo,
            authRepository = auth
        )

        // Drain initial FocusBody effect
        assertEquals(NoteEditorEffect.FocusBody, vm.effects.first())

        vm.onAction(NoteEditorAction.TitleChanged("Mi nota"))
        vm.onAction(NoteEditorAction.BodyChanged("Contenido inicial"))
        assertTrue(vm.uiState.value.canUndo)

        vm.onAction(NoteEditorAction.Undo)
        assertEquals("", vm.uiState.value.body)
        assertTrue(vm.uiState.value.canRedo)

        vm.onAction(NoteEditorAction.Redo)
        assertEquals("Contenido inicial", vm.uiState.value.body)

        vm.onAction(NoteEditorAction.SaveAndExit("Anon"))
        assertEquals(1, nodeRepo.entriesFlow.value.size)
        assertEquals("Mi nota", nodeRepo.entriesFlow.value.first().title)
        assertEquals("Contenido inicial", nodeRepo.entriesFlow.value.first().value)
    }

    @Test
    fun `SettingsViewModel keeps profile dirty flag and persists app settings`() = runTest {
        val auth = FakeAuthRepository(initialUid = "u1")
        val userRepo = FakeUserRepository(
            UserProfile(id = "u1", firstName = "Maxi", lastName = "Gimenez", email = "m@test.com")
        )
        val settingsRepo = FakeSettingsRepository()
        val vm = SettingsViewModel(settingsRepo, auth, userRepo, FakeImageCompressor())

        assertFalse(vm.uiState.value.isProfileDirty)
        vm.onAction(SettingsAction.FirstNameChanged("Maximiliano"))
        assertTrue(vm.uiState.value.isProfileDirty)

        vm.onAction(SettingsAction.SaveProfileEdits)
        assertEquals("Maximiliano", userRepo.profileFlow.value?.firstName)
        assertFalse(vm.uiState.value.isProfileDirty)

        vm.onAction(SettingsAction.ThemeSelected(AppTheme.DARK))
        assertEquals(AppTheme.DARK, vm.uiState.value.settings.theme)
    }
}

private class FakeUserRepository(initial: UserProfile? = null) : UserRepository {
    val profileFlow = MutableStateFlow(initial)
    override fun observeUserProfile(uid: String): Flow<UserProfile?> = profileFlow
    override suspend fun getUserProfile(uid: String): UserProfile? = profileFlow.value
    override suspend fun updateUserInfo(uid: String, firstName: String, lastName: String, email: String?) {
        profileFlow.value = (profileFlow.value ?: UserProfile(id = uid)).copy(
            firstName = firstName,
            lastName = lastName,
            email = email ?: profileFlow.value?.email.orEmpty()
        )
    }
    override suspend fun uploadProfilePicture(userId: String, imageBytes: ByteArray): String = "https://img"
    override suspend fun blockUser(currentUid: String, targetUid: String) = Unit
    override suspend fun unblockUser(currentUid: String, targetUid: String) = Unit
}

private class FakeSettingsRepository : SettingsRepository {
    private val state = MutableStateFlow(AppSettings())
    override val appSettings: Flow<AppSettings> = state
    override suspend fun setLanguage(language: AppLanguage) { state.value = state.value.copy(language = language) }
    override suspend fun setTheme(theme: AppTheme) { state.value = state.value.copy(theme = theme) }
    override suspend fun setFontSize(fontSize: FontScaleOption) { state.value = state.value.copy(fontSize = fontSize) }
}

private class FakeNodeRepository(
    initialNode: Node? = null,
    initialEntries: List<NodeEntry> = emptyList()
) : NodeRepository {
    val nodesFlow = MutableStateFlow(listOfNotNull(initialNode))
    val nodeDetailFlow = MutableStateFlow(initialNode)
    val entriesFlow = MutableStateFlow(initialEntries)
    val leftNodes = mutableListOf<String>()

    override fun observeNodesForUser(userId: String): Flow<List<Node>> = nodesFlow
    override fun observeNodeDetails(nodeId: String): Flow<Node?> = nodeDetailFlow
    override fun observeNodeEntries(nodeId: String): Flow<List<NodeEntry>> = entriesFlow
    override suspend fun getNodeEntry(nodeId: String, entryId: String): NodeEntry? =
        entriesFlow.value.firstOrNull { it.id == entryId }
    override suspend fun getNodeMembers(memberIds: List<String>): List<UserProfile> =
        memberIds.map { UserProfile(id = it, firstName = "User $it") }
    override suspend fun getReminderEntriesForUser(userId: String): List<Pair<String, NodeEntry>> = emptyList()
    override suspend fun joinNode(nodeId: String, userId: String) = Unit
    override suspend fun createNode(name: String, userId: String): Node {
        val created = Node(id = "NEW123", name = name, ownerId = userId, members = listOf(userId), admins = listOf(userId))
        nodesFlow.value = nodesFlow.value + created
        return created
    }
    override suspend fun addNodeEntry(nodeId: String, entry: NodeEntry) {
        entriesFlow.value = entriesFlow.value + entry.copy(id = "e-${entriesFlow.value.size + 1}")
    }
    override suspend fun uploadEntryImage(nodeId: String, imageBytes: ByteArray): String = "https://img"
    override suspend fun deleteNodeEntry(nodeId: String, entryId: String) {
        entriesFlow.value = entriesFlow.value.filterNot { it.id == entryId }
    }
    override suspend fun updateEntryCategory(nodeId: String, entryId: String, newCategory: String) = Unit
    override suspend fun updateTextNote(nodeId: String, entryId: String, title: String?, value: String, colorKey: String?, category: String?, lastEditedBy: String?) = Unit
    override suspend fun updateEntryColor(nodeId: String, entryId: String, colorKey: String?) = Unit
    override suspend fun reportEntry(nodeId: String, entry: NodeEntry, reporterUid: String) = Unit
    override suspend fun updateChecklistItemState(nodeId: String, entryId: String, newItemsList: List<ChecklistItem>) = Unit
    override suspend fun deactivateReminder(nodeId: String, entryId: String) = Unit
    override suspend fun updateNodeName(nodeId: String, newName: String) = Unit
    override suspend fun uploadNodePicture(nodeId: String, imageBytes: ByteArray): String = "https://img"
    override suspend fun toggleAdminRole(nodeId: String, targetUid: String, makeAdmin: Boolean) = Unit
    override suspend fun leaveNode(node: Node, userId: String) { leftNodes += node.id }
}

private class FakeImageCompressor : ImageCompressor {
    override suspend fun compressUri(uriString: String, maxWidth: Int, maxHeight: Int, quality: Int): ByteArray = byteArrayOf(1, 2, 3)
}

private class FakeMediaStorageSaver : MediaStorageSaver {
    override suspend fun downloadAndSaveImage(imageUrl: String): Boolean = true
}

private class FakeReminderAlarmScheduler : ReminderAlarmScheduler {
    var syncCount = 0
    override fun schedule(entry: NodeEntry, nodeId: String?): Boolean = true
    override fun cancel(entryId: String) = Unit
    override fun syncReminders(nodeId: String, entries: List<NodeEntry>) { syncCount++ }
}
