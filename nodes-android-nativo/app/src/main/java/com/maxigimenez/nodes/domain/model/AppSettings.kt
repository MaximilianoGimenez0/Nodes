package com.maxigimenez.nodes.domain.model

enum class AppTheme(val storageKey: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromStorage(raw: String?): AppTheme = when (raw) {
            "light", "Claro" -> LIGHT
            "dark", "Oscuro" -> DARK
            else -> SYSTEM
        }
    }
}

enum class AppLanguage(val storageKey: String, val languageTag: String) {
    SPANISH("es", "es"),
    ENGLISH("en", "en"),
    PORTUGUESE("pt", "pt");

    companion object {
        fun fromStorage(raw: String?): AppLanguage = when (raw) {
            "en", "Inglés" -> ENGLISH
            "pt", "Portugués" -> PORTUGUESE
            else -> SPANISH
        }
    }
}

enum class FontScaleOption(val index: Int, val scale: Float) {
    SMALL(0, 0.85f),
    MEDIUM(1, 1.0f),
    LARGE(2, 1.15f);

    companion object {
        fun fromIndex(index: Int?): FontScaleOption =
            entries.firstOrNull { it.index == index } ?: MEDIUM
    }
}

data class AppSettings(
    val theme: AppTheme = AppTheme.SYSTEM,
    val language: AppLanguage = AppLanguage.SPANISH,
    val fontSize: FontScaleOption = FontScaleOption.MEDIUM
)
