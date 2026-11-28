package com.maxigimenez.nodes.domain

import com.maxigimenez.nodes.data.remote.dto.ChecklistItemDto
import com.maxigimenez.nodes.data.remote.dto.NodeDto
import com.maxigimenez.nodes.data.remote.dto.NodeEntryDto
import com.maxigimenez.nodes.data.remote.dto.toDomain
import com.maxigimenez.nodes.domain.model.AppLanguage
import com.maxigimenez.nodes.domain.model.AppTheme
import com.maxigimenez.nodes.domain.model.EntryType
import com.maxigimenez.nodes.domain.model.FontScaleOption
import com.maxigimenez.nodes.domain.model.Node
import com.maxigimenez.nodes.domain.validator.AuthValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainModelsAndValidatorTest {

    @Test
    fun `AuthValidator validates emails, passwords, and non-blank fields in pure JVM`() {
        assertTrue(AuthValidator.isValidEmail("maxi@example.com"))
        assertTrue(AuthValidator.isValidEmail("  user.name+tag@sub.domain.ar  "))
        assertFalse(AuthValidator.isValidEmail(""))
        assertFalse(AuthValidator.isValidEmail("not-an-email"))
        assertFalse(AuthValidator.isValidEmail("user@domain"))

        assertFalse(AuthValidator.isValidPassword("12345"))
        assertTrue(AuthValidator.isValidPassword("123456"))

        assertFalse(AuthValidator.isNotBlank("   "))
        assertTrue(AuthValidator.isNotBlank("Maxi"))
    }

    @Test
    fun `AppTheme and AppLanguage migrate legacy Spanish DataStore keys seamlessly`() {
        assertEquals(AppTheme.LIGHT, AppTheme.fromStorage("Claro"))
        assertEquals(AppTheme.DARK, AppTheme.fromStorage("Oscuro"))
        assertEquals(AppTheme.SYSTEM, AppTheme.fromStorage("Automático (Sistema)"))
        assertEquals(AppTheme.LIGHT, AppTheme.fromStorage("light"))
        assertEquals(AppTheme.DARK, AppTheme.fromStorage("dark"))
        assertEquals(AppTheme.SYSTEM, AppTheme.fromStorage(null))

        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromStorage("Inglés"))
        assertEquals(AppLanguage.PORTUGUESE, AppLanguage.fromStorage("Portugués"))
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromStorage("Español"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromStorage("en"))
        assertEquals(AppLanguage.PORTUGUESE, AppLanguage.fromStorage("pt"))
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromStorage(null))

        assertEquals(FontScaleOption.SMALL, FontScaleOption.fromIndex(0))
        assertEquals(FontScaleOption.MEDIUM, FontScaleOption.fromIndex(1))
        assertEquals(FontScaleOption.LARGE, FontScaleOption.fromIndex(2))
        assertEquals(FontScaleOption.MEDIUM, FontScaleOption.fromIndex(99))
    }

    @Test
    fun `Node isAdmin and isOwner evaluate permissions accurately`() {
        val node = Node(
            id = "ABC123",
            name = "Equipo",
            ownerId = "owner-1",
            admins = listOf("admin-2"),
            members = listOf("owner-1", "admin-2", "member-3")
        )

        assertTrue(node.isOwner("owner-1"))
        assertFalse(node.isOwner("admin-2"))
        assertTrue(node.isAdmin("owner-1"))
        assertTrue(node.isAdmin("admin-2"))
        assertFalse(node.isAdmin("member-3"))
        assertFalse(node.isAdmin(null))
    }

    @Test
    fun `DTO mappers preserve Firestore document ids and parse EntryType safely`() {
        val node = NodeDto(name = "Trabajo", ownerId = "u1").toDomain(documentId = "DOC1")
        assertEquals("DOC1", node.id)
        assertEquals("Trabajo", node.name)

        val validEntry = NodeEntryDto(
            value = "Hola",
            type = "CHECK_LIST",
            items = listOf(ChecklistItemDto(text = "Item 1", isChecked = true))
        ).toDomain(documentId = "E1")
        assertEquals("E1", validEntry.id)
        assertEquals(EntryType.CHECK_LIST, validEntry.type)
        assertTrue(validEntry.items.first().isChecked)

        val unknownTypeEntry = NodeEntryDto(type = "FUTURE_TYPE").toDomain("E2")
        assertEquals(EntryType.NONE, unknownTypeEntry.type)
    }
}
