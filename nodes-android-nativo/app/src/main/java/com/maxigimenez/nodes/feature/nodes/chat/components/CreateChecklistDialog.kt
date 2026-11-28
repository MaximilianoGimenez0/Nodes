package com.maxigimenez.nodes.feature.nodes.chat.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.maxigimenez.nodes.R
import com.maxigimenez.nodes.core.designsystem.component.CharacterLimitedOutlinedTextField
import com.maxigimenez.nodes.domain.model.ChecklistItem

@Composable
fun CreateChecklistDialog(
    onConfirm: (title: String, items: List<ChecklistItem>) -> Unit,
    onDismiss: () -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var items by remember { mutableStateOf<List<String>>(emptyList()) }
    var currentItemText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.checklist_dialog_title)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CharacterLimitedOutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    maxLength = 20,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.checklist_dialog_list_title_label)) },
                    singleLine = true
                )

                HorizontalDivider()

                items.forEachIndexed { index, item ->
                    if (item.isNotBlank()) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .padding(end = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(item)
                            }

                            IconButton(
                                onClick = { items = items.filterIndexed { i, _ -> i != index } },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.checklist_dialog_delete_item_desc),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                CharacterLimitedOutlinedTextField(
                    value = currentItemText,
                    onValueChange = { currentItemText = it },
                    maxLength = 20,
                    label = { Text(stringResource(R.string.checklist_dialog_new_item_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (currentItemText.isNotBlank()) {
                                    items = items + currentItemText.trim()
                                    currentItemText = ""
                                }
                            },
                            enabled = currentItemText.isNotBlank()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = stringResource(R.string.checklist_dialog_add_item_desc)
                            )
                        }
                    }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val finalItems = (items + currentItemText.trim()).filter { it.isNotBlank() }
                    onConfirm(
                        title.trim(),
                        finalItems.map { ChecklistItem(text = it, isChecked = false) }
                    )
                },
                enabled = title.isNotBlank() && (items.any { it.isNotBlank() } || currentItemText.isNotBlank())
            ) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        }
    )
}
