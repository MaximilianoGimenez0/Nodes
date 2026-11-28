package com.maxigimenez.nodes.data.remote.dto

import androidx.annotation.Keep
import com.google.firebase.firestore.ServerTimestamp
import com.maxigimenez.nodes.domain.model.Node
import java.util.Date

@Keep
data class NodeDto(
    val id: String = "",
    val name: String = "",
    val inviteCode: String = "",
    @ServerTimestamp val createdAt: Date? = null,
    val members: List<String> = emptyList(),
    val admins: List<String> = emptyList(),
    val ownerId: String = "",
    val workspacePicture: String? = null
)

fun NodeDto.toDomain(documentId: String = id): Node = Node(
    id = documentId.ifBlank { id },
    name = name,
    inviteCode = inviteCode,
    createdAt = createdAt,
    members = members,
    admins = admins,
    ownerId = ownerId,
    workspacePicture = workspacePicture
)

fun Node.toDto(): NodeDto = NodeDto(
    id = id,
    name = name,
    inviteCode = inviteCode,
    createdAt = createdAt,
    members = members,
    admins = admins,
    ownerId = ownerId,
    workspacePicture = workspacePicture
)
