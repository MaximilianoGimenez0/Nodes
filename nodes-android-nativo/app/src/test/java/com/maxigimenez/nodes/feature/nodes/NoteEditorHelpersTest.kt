package com.maxigimenez.nodes.feature.nodes

import androidx.compose.ui.graphics.Color
import com.maxigimenez.nodes.feature.nodes.chat.components.NoteColor
import com.maxigimenez.nodes.feature.nodes.editor.NoteEditHistory
import com.maxigimenez.nodes.feature.nodes.editor.NoteTextSnapshot
import com.maxigimenez.nodes.feature.nodes.editor.formatNoteForShare
import com.maxigimenez.nodes.feature.nodes.editor.insertBulletAtPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteEditorHelpersTest {

    @Test
    fun `NoteColor fromKey resolves known keys case-insensitively and falls back to DEFAULT`() {
        assertEquals(NoteColor.DEFAULT, NoteColor.fromKey(null))
        assertEquals(NoteColor.DEFAULT, NoteColor.fromKey(""))
        assertEquals(NoteColor.DEFAULT, NoteColor.fromKey("unknown_color"))
        assertEquals(NoteColor.CORAL, NoteColor.fromKey("coral"))
        assertEquals(NoteColor.DUSK, NoteColor.fromKey("DUSK"))
    }

    @Test
    fun `NoteColor resolveColor returns fallback for DEFAULT and theme-specific shades otherwise`() {
        val fallback = Color(0xFF123456)
        assertEquals(fallback, NoteColor.DEFAULT.resolveColor(isDarkTheme = false, defaultColor = fallback))
        assertEquals(fallback, NoteColor.DEFAULT.resolveColor(isDarkTheme = true, defaultColor = fallback))

        assertEquals(NoteColor.MINT.lightColor, NoteColor.MINT.resolveColor(isDarkTheme = false, defaultColor = fallback))
        assertEquals(NoteColor.MINT.darkColor, NoteColor.MINT.resolveColor(isDarkTheme = true, defaultColor = fallback))
    }

    @Test
    fun `NoteEditHistory tracks undo and redo snapshots and clears redo on new edit`() {
        val history = NoteEditHistory(NoteTextSnapshot("", ""))
        assertFalse(history.canUndo)
        assertFalse(history.canRedo)
        assertNull(history.undo())

        history.record(NoteTextSnapshot("Title", ""))
        history.record(NoteTextSnapshot("Title", "Body 1"))
        history.record(NoteTextSnapshot("Title", "Body 1"))

        assertTrue(history.canUndo)
        assertEquals(NoteTextSnapshot("Title", ""), history.undo())
        assertTrue(history.canRedo)

        assertEquals(NoteTextSnapshot("Title", "Body 1"), history.redo())
        assertFalse(history.canRedo)

        history.undo()
        history.record(NoteTextSnapshot("Title", "Branch"))
        assertFalse(history.canRedo)
        assertEquals(NoteTextSnapshot("Title", "Branch"), history.current)
    }

    @Test
    fun `insertBulletAtPosition handles empty text, newline, and mid-line cursor`() {
        assertEquals("• " to 2, insertBulletAtPosition("", 0))
        assertEquals("Line 1\n• " to 9, insertBulletAtPosition("Line 1\n", 7))
        assertEquals("Line 1\n• " to 9, insertBulletAtPosition("Line 1", 6))
        assertEquals("Hello\n•  world" to 8, insertBulletAtPosition("Hello world", 5))
    }

    @Test
    fun `formatNoteForShare combines title and body cleanly`() {
        assertEquals("My Title\n\nMy Body", formatNoteForShare(" My Title ", " My Body "))
        assertEquals("Only Title", formatNoteForShare("Only Title", "   "))
        assertEquals("Only Body", formatNoteForShare(null, "Only Body"))
        assertEquals("", formatNoteForShare("", ""))
    }
}
