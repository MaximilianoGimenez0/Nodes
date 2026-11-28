package com.maxigimenez.nodes.domain.model

data class UserProfile(
    val id: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val email: String = "",
    val profilePicture: String? = null,
    val blockedUsers: List<String> = emptyList()
) {
    val fullName: String
        get() = listOf(firstName, lastName)
            .filter { it.isNotBlank() }
            .joinToString(" ")

    val displayFirstName: String?
        get() = firstName.trim().split(" ").firstOrNull()?.takeIf { it.isNotBlank() }

    fun isUserBlocked(targetUid: String): Boolean = blockedUsers.contains(targetUid)
}
