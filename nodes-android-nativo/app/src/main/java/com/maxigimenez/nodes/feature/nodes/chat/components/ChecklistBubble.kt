package com.maxigimenez.nodes.feature.nodes.chat.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.maxigimenez.nodes.R
import com.maxigimenez.nodes.core.common.DateFormatters
import com.maxigimenez.nodes.domain.model.NodeEntry

@Composable
fun ChecklistBubble(
    entry: NodeEntry,
    userName: String,
    isFromCurrentUser: Boolean,
    profilePicture: String,
    onItemCheckedChange: (Int, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val timeFormat = stringResource(R.string.chat_timestamp_format)
    val placeholder = stringResource(R.string.chat_timestamp_placeholder)
    val timeString = DateFormatters.formatTime(entry.createdAt, timeFormat, placeholder)
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp

    EntryBubbleContainer(
        userName = userName,
        profilePicture = profilePicture,
        isFromCurrentUser = isFromCurrentUser,
        modifier = modifier
    ) {
        Surface(
            color = chatBubbleColor(isFromCurrentUser),
            shape = chatBubbleShape(isFromCurrentUser),
            shadowElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .widthIn(max = screenWidth * 0.75f)
            ) {
                EntryCategoryTag(category = entry.category)

                Text(
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    text = entry.value.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                entry.items.forEachIndexed { index, item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 2.dp)
                    ) {
                        Checkbox(
                            checked = item.isChecked,
                            onCheckedChange = { newChecked -> onItemCheckedChange(index, newChecked) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = item.text,
                            style = MaterialTheme.typography.bodyMedium,
                            textDecoration = if (item.isChecked) TextDecoration.LineThrough else null,
                            color = if (item.isChecked) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = timeString,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}
