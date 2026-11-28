package com.maxigimenez.nodes.domain.model

import java.util.Date

enum class EntryType {
    MESSAGE, CHECK_LIST, IMAGE, REMINDER, NONE
}

data class ChecklistItem(
    val text: String = "",
    val isChecked: Boolean = false
)

data class NodeEntry(
    val id: String = "",
    val createdAt: Date? = null,
    val updatedAt: Date? = null,
    val title: String? = null,
    val value: String? = "",
    val colorKey: String? = null,
    val lastEditedBy: String? = null,
    val userId: String = "",
    val name: String = "",
    val profilePicture: String = "",
    val items: List<ChecklistItem> = emptyList(),
    val type: EntryType = EntryType.NONE,
    val category: String? = null
)
