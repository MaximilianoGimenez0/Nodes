package com.maxigimenez.nodes.domain.repository

import com.maxigimenez.nodes.domain.model.ChecklistItem
import com.maxigimenez.nodes.domain.model.Node
import com.maxigimenez.nodes.domain.model.NodeEntry
import com.maxigimenez.nodes.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface NodeRepository {
    fun observeNodesForUser(userId: String): Flow<List<Node>>
    fun observeNodeDetails(nodeId: String): Flow<Node?>
    fun observeNodeEntries(nodeId: String): Flow<List<NodeEntry>>
    suspend fun getNodeEntry(nodeId: String, entryId: String): NodeEntry?
    suspend fun getNodeMembers(memberIds: List<String>): List<UserProfile>
    suspend fun getReminderEntriesForUser(userId: String): List<Pair<String, NodeEntry>>
    suspend fun joinNode(nodeId: String, userId: String)
    suspend fun createNode(name: String, userId: String): Node
    suspend fun addNodeEntry(nodeId: String, entry: NodeEntry)
    suspend fun uploadEntryImage(nodeId: String, imageBytes: ByteArray): String
    suspend fun deleteNodeEntry(nodeId: String, entryId: String)
    suspend fun updateEntryCategory(nodeId: String, entryId: String, newCategory: String)
    suspend fun updateTextNote(
        nodeId: String,
        entryId: String,
        title: String?,
        value: String,
        colorKey: String?,
        category: String?,
        lastEditedBy: String?
    )
    suspend fun updateEntryColor(nodeId: String, entryId: String, colorKey: String?)
    suspend fun reportEntry(nodeId: String, entry: NodeEntry, reporterUid: String)
    suspend fun updateChecklistItemState(
        nodeId: String,
        entryId: String,
        newItemsList: List<ChecklistItem>
    )
    suspend fun deactivateReminder(nodeId: String, entryId: String)
    suspend fun updateNodeName(nodeId: String, newName: String)
    suspend fun uploadNodePicture(nodeId: String, imageBytes: ByteArray): String
    suspend fun toggleAdminRole(nodeId: String, targetUid: String, makeAdmin: Boolean)
    suspend fun leaveNode(node: Node, userId: String)
}
