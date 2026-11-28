package com.maxigimenez.nodes.data.remote.dto

import androidx.annotation.Keep
import com.maxigimenez.nodes.domain.model.UserProfile

@Keep
data class UserProfileDto(
    val id: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val email: String = "",
    val profilePicture: String? = null,
    val blockedUsers: List<String> = emptyList()
)

fun UserProfileDto.toDomain(documentId: String = id): UserProfile = UserProfile(
    id = documentId.ifBlank { id },
    firstName = firstName,
    lastName = lastName,
    email = email,
    profilePicture = profilePicture,
    blockedUsers = blockedUsers
)

fun UserProfile.toDto(): UserProfileDto = UserProfileDto(
    id = id,
    firstName = firstName,
    lastName = lastName,
    email = email,
    profilePicture = profilePicture,
    blockedUsers = blockedUsers
)
