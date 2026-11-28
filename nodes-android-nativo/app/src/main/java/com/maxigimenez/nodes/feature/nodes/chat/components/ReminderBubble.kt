package com.maxigimenez.nodes.feature.nodes.chat.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.maxigimenez.nodes.R
import com.maxigimenez.nodes.core.common.DateFormatters
import com.maxigimenez.nodes.domain.model.NodeEntry

@Composable
fun ReminderBubble(
    entry: NodeEntry,
    userName: String,
    isFromCurrentUser: Boolean,
    profilePicture: String,
    onItemStateChange: (index: Int, isChecked: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val reminderItem = entry.items.firstOrNull()
    val title = entry.value ?: stringResource(R.string.chat_reminder_default_title)
    val timestamp = reminderItem?.text?.toLongOrNull() ?: 0L
    val isChecked = reminderItem?.isChecked ?: false

    val context = LocalContext.current
    val invalidTime = stringResource(R.string.chat_reminder_invalid_time)
    val formattedAlarmTime = remember(timestamp, invalidTime, context) {
        DateFormatters.formatAlarmDateTime(timestamp, context, invalidTime)
    }

    val timeFormat = stringResource(R.string.chat_timestamp_format)
    val placeholder = stringResource(R.string.chat_timestamp_placeholder)
    val timeString = DateFormatters.formatTime(entry.createdAt, timeFormat, placeholder)
    val hasAlarmPassed = remember(timestamp, isChecked) {
        timestamp != 0L && timestamp < System.currentTimeMillis()
    }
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            textDecoration = if (hasAlarmPassed) {
                                TextDecoration.LineThrough
                            } else {
                                TextDecoration.None
                            },
                            color = if (hasAlarmPassed) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Alarm,
                                contentDescription = stringResource(R.string.chat_reminder_alarm_icon_description),
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = formattedAlarmTime,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (hasAlarmPassed) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Switch(
                        checked = isChecked,
                        onCheckedChange = { newState -> onItemStateChange(0, newState) },
                        enabled = !hasAlarmPassed
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = timeString,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.align(Alignment.End),
                    color = if (isFromCurrentUser) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}
