package com.maxigimenez.nodes.domain.model

import java.util.Date

data class Node(
    val id: String = "",
    val name: String = "",
    val inviteCode: String = "",
    val createdAt: Date? = null,
    val members: List<String> = emptyList(),
    val admins: List<String> = emptyList(),
    val ownerId: String = "",
    val workspacePicture: String? = null
) {
    fun isOwner(userId: String?): Boolean = !userId.isNullOrBlank() && ownerId == userId

    fun isAdmin(userId: String?): Boolean =
        !userId.isNullOrBlank() && (ownerId == userId || admins.contains(userId))
}
