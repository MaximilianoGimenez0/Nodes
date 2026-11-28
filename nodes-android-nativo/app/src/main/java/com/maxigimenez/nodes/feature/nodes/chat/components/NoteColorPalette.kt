package com.maxigimenez.nodes.feature.nodes.chat.components

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.FormatColorReset
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.maxigimenez.nodes.R

@Composable
fun isNodesDarkTheme(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f

enum class NoteColor(
    val key: String,
    @param:StringRes val labelResId: Int,
    val lightColor: Color,
    val darkColor: Color
) {
    DEFAULT(
        key = "default",
        labelResId = R.string.note_color_default,
        lightColor = Color.Unspecified,
        darkColor = Color.Unspecified
    ),
    CORAL(
        key = "coral",
        labelResId = R.string.note_color_coral,
        lightColor = Color(0xFFFCE4E1),
        darkColor = Color(0xFF5C2B29)
    ),
    PEACH(
        key = "peach",
        labelResId = R.string.note_color_peach,
        lightColor = Color(0xFFFDEBD6),
        darkColor = Color(0xFF5A3E1B)
    ),
    SAND(
        key = "sand",
        labelResId = R.string.note_color_sand,
        lightColor = Color(0xFFFEF7C3),
        darkColor = Color(0xFF524B18)
    ),
    MINT(
        key = "mint",
        labelResId = R.string.note_color_mint,
        lightColor = Color(0xFFE2F6D3),
        darkColor = Color(0xFF294620)
    ),
    SAGE(
        key = "sage",
        labelResId = R.string.note_color_sage,
        lightColor = Color(0xFFD4EFEA),
        darkColor = Color(0xFF184642)
    ),
    FOG(
        key = "fog",
        labelResId = R.string.note_color_fog,
        lightColor = Color(0xFFDAE9F8),
        darkColor = Color(0xFF234252)
    ),
    STORM(
        key = "storm",
        labelResId = R.string.note_color_storm,
        lightColor = Color(0xFFDCE4F9),
        darkColor = Color(0xFF1E3557)
    ),
    DUSK(
        key = "dusk",
        labelResId = R.string.note_color_dusk,
        lightColor = Color(0xFFEBE0F7),
        darkColor = Color(0xFF3B2452)
    ),
    BLOSSOM(
        key = "blossom",
        labelResId = R.string.note_color_blossom,
        lightColor = Color(0xFFFBE2EC),
        darkColor = Color(0xFF52223E)
    ),
    CLAY(
        key = "clay",
        labelResId = R.string.note_color_clay,
        lightColor = Color(0xFFEFE6DC),
        darkColor = Color(0xFF3F3124)
    );

    fun resolveColor(isDarkTheme: Boolean, defaultColor: Color): Color {
        if (this == DEFAULT) return defaultColor
        return if (isDarkTheme) darkColor else lightColor
    }

    companion object {
        fun fromKey(key: String?): NoteColor {
            if (key.isNullOrBlank()) return DEFAULT
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: DEFAULT
        }
    }
}

@Composable
fun NoteColorPickerRow(
    selectedColor: NoteColor,
    onColorSelected: (NoteColor) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isNodesDarkTheme()
    val defaultSurface = MaterialTheme.colorScheme.surface

    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(NoteColor.entries, key = { it.key }) { colorOption ->
            val isSelected = colorOption == selectedColor
            val swatchColor = colorOption.resolveColor(isDark, defaultSurface)
            val borderStroke = if (isSelected) {
                BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary)
            } else {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(borderStroke, CircleShape)
                    .clickable { onColorSelected(colorOption) },
                contentAlignment = Alignment.Center
            ) {
                when {
                    isSelected -> Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = stringResource(colorOption.labelResId),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    colorOption == NoteColor.DEFAULT -> Icon(
                        imageVector = Icons.Outlined.FormatColorReset,
                        contentDescription = stringResource(colorOption.labelResId),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
