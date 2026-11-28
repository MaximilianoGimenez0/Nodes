package com.maxigimenez.nodes.data.remote.dto

import androidx.annotation.Keep
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import com.maxigimenez.nodes.domain.model.ChecklistItem
import com.maxigimenez.nodes.domain.model.EntryType
import com.maxigimenez.nodes.domain.model.NodeEntry
import java.util.Date

@Keep
data class ChecklistItemDto(
    val text: String = "",
    @get:PropertyName("isChecked") @set:PropertyName("isChecked") var isChecked: Boolean = false
)

@Keep
data class NodeEntryDto(
    val id: String = "",
    @ServerTimestamp val createdAt: Date? = null,
    val updatedAt: Date? = null,
    val title: String? = null,
    val value: String? = "",
    val colorKey: String? = null,
    val lastEditedBy: String? = null,
    val userId: String = "",
    val name: String = "",
    val profilePicture: String = "",
    val items: List<ChecklistItemDto>? = emptyList(),
    val type: String = EntryType.NONE.name,
    val category: String? = null
)

fun ChecklistItemDto.toDomain(): ChecklistItem = ChecklistItem(
    text = text,
    isChecked = isChecked
)

fun ChecklistItem.toDto(): ChecklistItemDto = ChecklistItemDto(
    text = text,
    isChecked = isChecked
)

fun NodeEntryDto.toDomain(documentId: String = id): NodeEntry = NodeEntry(
    id = documentId.ifBlank { id },
    createdAt = createdAt,
    updatedAt = updatedAt,
    title = title,
    value = value,
    colorKey = colorKey,
    lastEditedBy = lastEditedBy,
    userId = userId,
    name = name,
    profilePicture = profilePicture,
    items = items?.map { it.toDomain() }.orEmpty(),
    type = runCatching { EntryType.valueOf(type) }.getOrDefault(EntryType.NONE),
    category = category
)

fun NodeEntry.toDto(): NodeEntryDto = NodeEntryDto(
    id = id,
    createdAt = createdAt,
    updatedAt = updatedAt,
    title = title,
    value = value,
    colorKey = colorKey,
    lastEditedBy = lastEditedBy,
    userId = userId,
    name = name,
    profilePicture = profilePicture,
    items = items.map { it.toDto() },
    type = type.name,
    category = category
)
