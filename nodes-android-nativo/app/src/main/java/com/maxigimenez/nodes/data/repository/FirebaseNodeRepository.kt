package com.maxigimenez.nodes.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.maxigimenez.nodes.data.remote.FirebaseStorageDataSource
import com.maxigimenez.nodes.data.remote.dto.NodeDto
import com.maxigimenez.nodes.data.remote.dto.NodeEntryDto
import com.maxigimenez.nodes.data.remote.dto.UserProfileDto
import com.maxigimenez.nodes.data.remote.dto.toDomain
import com.maxigimenez.nodes.data.remote.dto.toDto
import com.maxigimenez.nodes.domain.model.ChecklistItem
import com.maxigimenez.nodes.domain.model.EntryType
import com.maxigimenez.nodes.domain.model.Node
import com.maxigimenez.nodes.domain.model.NodeEntry
import com.maxigimenez.nodes.domain.model.UserProfile
import com.maxigimenez.nodes.domain.repository.NodeRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseNodeRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val storageDataSource: FirebaseStorageDataSource
) : NodeRepository {

    private val nodesCollection
        get() = firestore.collection(WORKSPACES_COLLECTION)

    override fun observeNodesForUser(userId: String): Flow<List<Node>> = callbackFlow {
        val listener = nodesCollection
            .whereArrayContains("members", userId)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshots != null) {
                    val nodes = snapshots.documents.mapNotNull { doc ->
                        doc.toObject(NodeDto::class.java)?.toDomain(doc.id)
                    }
                    trySend(nodes)
                }
            }
        awaitClose { listener.remove() }
    }

    override fun observeNodeDetails(nodeId: String): Flow<Node?> = callbackFlow {
        val listener = nodesCollection.document(nodeId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(null)
                    return@addSnapshotListener
                }
                if (snapshot?.exists() == true) {
                    trySend(snapshot.toObject(NodeDto::class.java)?.toDomain(snapshot.id))
                } else {
                    trySend(null)
                }
            }
        awaitClose { listener.remove() }
    }

    override fun observeNodeEntries(nodeId: String): Flow<List<NodeEntry>> = callbackFlow {
        val listener = nodesCollection.document(nodeId)
            .collection(ENTRIES_COLLECTION)
            .orderBy("createdAt")
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val entries = snapshots?.documents?.mapNotNull { doc ->
                    doc.toObject(NodeEntryDto::class.java)?.toDomain(doc.id)
                }.orEmpty()
                trySend(entries)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun getNodeEntry(nodeId: String, entryId: String): NodeEntry? = try {
        val doc = nodesCollection.document(nodeId)
            .collection(ENTRIES_COLLECTION)
            .document(entryId)
            .get()
            .await()
        doc.toObject(NodeEntryDto::class.java)?.toDomain(doc.id)
    } catch (_: Exception) {
        null
    }

    override suspend fun getNodeMembers(memberIds: List<String>): List<UserProfile> {
        if (memberIds.isEmpty()) return emptyList()
        return memberIds.mapNotNull { uid ->
            try {
                val doc = firestore.collection(USERS_COLLECTION).document(uid).get().await()
                doc.toObject(UserProfileDto::class.java)?.toDomain(doc.id)
            } catch (_: Exception) {
                null
            }
        }
    }

    override suspend fun getReminderEntriesForUser(userId: String): List<Pair<String, NodeEntry>> {
        val workspaces = nodesCollection
            .whereArrayContains("members", userId)
            .get()
            .await()

        val result = mutableListOf<Pair<String, NodeEntry>>()
        for (doc in workspaces.documents) {
            val workspaceId = doc.id
            val reminders = nodesCollection.document(workspaceId)
                .collection(ENTRIES_COLLECTION)
                .whereEqualTo("type", EntryType.REMINDER.name)
                .get()
                .await()

            for (entryDoc in reminders.documents) {
                val entry = entryDoc.toObject(NodeEntryDto::class.java)?.toDomain(entryDoc.id)
                if (entry != null) {
                    result += workspaceId to entry
                }
            }
        }
        return result
    }

    override suspend fun joinNode(nodeId: String, userId: String) {
        nodesCollection.document(nodeId)
            .update("members", FieldValue.arrayUnion(userId))
            .await()
    }

    override suspend fun createNode(name: String, userId: String): Node {
        val newNodeId = generateUniqueNodeId()
        val newNode = Node(
            id = newNodeId,
            name = name.trim(),
            ownerId = userId,
            members = listOf(userId),
            admins = listOf(userId),
            inviteCode = newNodeId
        )
        nodesCollection.document(newNodeId).set(newNode.toDto()).await()
        return newNode
    }

    override suspend fun addNodeEntry(nodeId: String, entry: NodeEntry) {
        nodesCollection.document(nodeId)
            .collection(ENTRIES_COLLECTION)
            .add(entry.toDto())
            .await()
    }

    override suspend fun uploadEntryImage(nodeId: String, imageBytes: ByteArray): String =
        storageDataSource.uploadImage("nodes/$nodeId/entries", imageBytes)

    override suspend fun deleteNodeEntry(nodeId: String, entryId: String) {
        nodesCollection.document(nodeId)
            .collection(ENTRIES_COLLECTION)
            .document(entryId)
            .delete()
            .await()
    }

    override suspend fun updateEntryCategory(nodeId: String, entryId: String, newCategory: String) {
        val normalized = newCategory.trim().takeIf { it.isNotBlank() }
        nodesCollection.document(nodeId)
            .collection(ENTRIES_COLLECTION)
            .document(entryId)
            .update("category", normalized)
            .await()
    }

    override suspend fun updateTextNote(
        nodeId: String,
        entryId: String,
        title: String?,
        value: String,
        colorKey: String?,
        category: String?,
        lastEditedBy: String?
    ) {
        val updates = hashMapOf<String, Any?>(
            "title" to title?.trim()?.takeIf { it.isNotBlank() },
            "value" to value.trimEnd(),
            "colorKey" to colorKey?.takeIf { it.isNotBlank() && it != "default" },
            "category" to category?.trim()?.takeIf { it.isNotBlank() },
            "lastEditedBy" to lastEditedBy?.trim()?.takeIf { it.isNotBlank() },
            "updatedAt" to FieldValue.serverTimestamp()
        )
        nodesCollection.document(nodeId)
            .collection(ENTRIES_COLLECTION)
            .document(entryId)
            .update(updates)
            .await()
    }

    override suspend fun updateEntryColor(nodeId: String, entryId: String, colorKey: String?) {
        val normalized = colorKey?.takeIf { it.isNotBlank() && it != "default" }
        nodesCollection.document(nodeId)
            .collection(ENTRIES_COLLECTION)
            .document(entryId)
            .update("colorKey", normalized)
            .await()
    }

    override suspend fun reportEntry(nodeId: String, entry: NodeEntry, reporterUid: String) {
        val report = hashMapOf(
            "reportedBy" to reporterUid,
            "reportedUser" to entry.userId,
            "nodeId" to nodeId,
            "entryId" to entry.id,
            "content" to entry.value,
            "type" to entry.type.name,
            "timestamp" to FieldValue.serverTimestamp(),
            "status" to "PENDING"
        )
        firestore.collection(REPORTS_COLLECTION).add(report).await()
    }

    override suspend fun updateChecklistItemState(
        nodeId: String,
        entryId: String,
        newItemsList: List<ChecklistItem>
    ) {
        nodesCollection.document(nodeId)
            .collection(ENTRIES_COLLECTION)
            .document(entryId)
            .update("items", newItemsList.map { it.toDto() })
            .await()
    }

    override suspend fun deactivateReminder(nodeId: String, entryId: String) {
        val entryRef = nodesCollection.document(nodeId)
            .collection(ENTRIES_COLLECTION)
            .document(entryId)
        val snapshot = entryRef.get().await()
        val entry = snapshot.toObject(NodeEntryDto::class.java)?.toDomain(snapshot.id) ?: return
        if (entry.items.isNotEmpty()) {
            val updatedItems = entry.items.mapIndexed { index, item ->
                if (index == 0) item.copy(isChecked = false) else item
            }
            entryRef.update("items", updatedItems.map { it.toDto() }).await()
        }
    }

    override suspend fun updateNodeName(nodeId: String, newName: String) {
        nodesCollection.document(nodeId).update("name", newName.trim()).await()
    }

    override suspend fun uploadNodePicture(nodeId: String, imageBytes: ByteArray): String {
        val downloadUrl = storageDataSource.uploadImage("node_pictures/$nodeId", imageBytes)
        nodesCollection.document(nodeId).update("workspacePicture", downloadUrl).await()
        return downloadUrl
    }

    override suspend fun toggleAdminRole(nodeId: String, targetUid: String, makeAdmin: Boolean) {
        val update = if (makeAdmin) {
            FieldValue.arrayUnion(targetUid)
        } else {
            FieldValue.arrayRemove(targetUid)
        }
        nodesCollection.document(nodeId).update("admins", update).await()
    }

    override suspend fun leaveNode(node: Node, userId: String) {
        val nodeRef = nodesCollection.document(node.id)
        if (node.isAdmin(userId)) {
            val entriesSnapshot = nodeRef.collection(ENTRIES_COLLECTION).get().await()
            val batch = firestore.batch()
            entriesSnapshot.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            nodeRef.delete().await()
        } else {
            nodeRef.update("members", FieldValue.arrayRemove(userId)).await()
        }
    }

    private suspend fun generateUniqueNodeId(): String {
        var candidate = generateRandomCode(INVITE_CODE_LENGTH)
        while (nodesCollection.document(candidate).get().await().exists()) {
            candidate = generateRandomCode(INVITE_CODE_LENGTH)
        }
        return candidate
    }

    private fun generateRandomCode(length: Int): String {
        val allowedChars = ('A'..'Z') + ('2'..'9')
        return (1..length).map { allowedChars.random() }.joinToString("")
    }

    private companion object {
        const val WORKSPACES_COLLECTION = "workspaces"
        const val ENTRIES_COLLECTION = "entries"
        const val USERS_COLLECTION = "users"
        const val REPORTS_COLLECTION = "reports"
        const val INVITE_CODE_LENGTH = 6
    }
}
