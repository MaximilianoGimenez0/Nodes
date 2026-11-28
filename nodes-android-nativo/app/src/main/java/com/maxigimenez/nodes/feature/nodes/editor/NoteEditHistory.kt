package com.maxigimenez.nodes.feature.nodes.editor

data class NoteTextSnapshot(
    val title: String,
    val body: String
)

class NoteEditHistory(
    initial: NoteTextSnapshot,
    private val maxEntries: Int = 50
) {
    private val undoStack = ArrayDeque<NoteTextSnapshot>().apply { addLast(initial) }
    private val redoStack = ArrayDeque<NoteTextSnapshot>()

    val current: NoteTextSnapshot
        get() = undoStack.last()

    val canUndo: Boolean
        get() = undoStack.size > 1

    val canRedo: Boolean
        get() = redoStack.isNotEmpty()

    fun record(snapshot: NoteTextSnapshot) {
        if (snapshot == undoStack.last()) return
        undoStack.addLast(snapshot)
        while (undoStack.size > maxEntries) {
            undoStack.removeFirst()
        }
        redoStack.clear()
    }

    fun undo(): NoteTextSnapshot? {
        if (!canUndo) return null
        val popped = undoStack.removeLast()
        redoStack.addLast(popped)
        return undoStack.last()
    }

    fun redo(): NoteTextSnapshot? {
        if (!canRedo) return null
        val restored = redoStack.removeLast()
        undoStack.addLast(restored)
        return restored
    }
}

fun insertBulletAtPosition(text: String, cursorIndex: Int): Pair<String, Int> {
    val safeCursor = cursorIndex.coerceIn(0, text.length)
    val before = text.substring(0, safeCursor)
    val after = text.substring(safeCursor)
    val insertion = if (before.isEmpty() || before.endsWith("\n")) "• " else "\n• "
    return (before + insertion + after) to (safeCursor + insertion.length)
}

fun formatNoteForShare(title: String?, body: String?): String {
    val cleanTitle = title?.trim().orEmpty()
    val cleanBody = body?.trim().orEmpty()
    return when {
        cleanTitle.isNotEmpty() && cleanBody.isNotEmpty() -> "$cleanTitle\n\n$cleanBody"
        cleanTitle.isNotEmpty() -> cleanTitle
        else -> cleanBody
    }
}
