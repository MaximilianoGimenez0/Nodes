package com.maxigimenez.nodes.feature.nodes.chat.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maxigimenez.nodes.R
import com.maxigimenez.nodes.core.common.DateFormatters
import com.maxigimenez.nodes.domain.model.NodeEntry

@Composable
fun MessageNoteBubble(
    entry: NodeEntry,
    userName: String,
    isFromCurrentUser: Boolean,
    profilePicture: String,
    modifier: Modifier = Modifier
) {
    val noteTitle = entry.title?.takeIf { it.isNotBlank() }
    val noteBody = entry.value?.takeIf { it.isNotBlank() }
    val displayDate = entry.updatedAt ?: entry.createdAt
    val isEdited = entry.updatedAt != null

    val timeFormat = stringResource(R.string.chat_timestamp_format)
    val placeholder = stringResource(R.string.chat_timestamp_placeholder)
    val formattedTime = DateFormatters.formatTime(displayDate, timeFormat, placeholder)
    val timestampLabel = if (isEdited) {
        stringResource(R.string.note_edited_at, formattedTime)
    } else {
        formattedTime
    }

    val isDark = isNodesDarkTheme()
    val noteColor = NoteColor.fromKey(entry.colorKey)
    val defaultCardColor = if (isFromCurrentUser) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val cardColor = noteColor.resolveColor(isDark, defaultCardColor)
    val contentColor = if (noteColor == NoteColor.DEFAULT && isFromCurrentUser) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val cardBorder = if (noteColor == NoteColor.DEFAULT) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f))
    } else {
        BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    }

    val screenWidth = LocalConfiguration.current.screenWidthDp.dp

    EntryBubbleContainer(
        userName = userName,
        profilePicture = profilePicture,
        isFromCurrentUser = isFromCurrentUser,
        modifier = modifier
    ) {
        Surface(
            color = cardColor,
            contentColor = contentColor,
            shape = RoundedCornerShape(16.dp),
            border = cardBorder,
            shadowElevation = if (noteColor == NoteColor.DEFAULT) 1.dp else 2.dp
        ) {
            Column(
                modifier = Modifier
                    .widthIn(min = 164.dp, max = screenWidth * 0.78f)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                if (noteTitle != null) {
                    Text(
                        text = noteTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = contentColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (noteBody != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }

                if (noteBody != null) {
                    Text(
                        text = noteBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = contentColor.copy(alpha = if (noteTitle != null) 0.9f else 1f),
                        lineHeight = 20.sp,
                        maxLines = 8,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!entry.category.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = contentColor.copy(alpha = 0.08f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Label,
                                contentDescription = stringResource(R.string.chat_category_label),
                                modifier = Modifier.size(13.dp),
                                tint = contentColor.copy(alpha = 0.75f)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = entry.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = contentColor.copy(alpha = 0.85f),
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = contentColor.copy(alpha = 0.55f)
                    )
                    Text(
                        text = timestampLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.65f)
                    )
                }
            }
        }
    }
}
