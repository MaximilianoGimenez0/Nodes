package com.maxigimenez.nodes.feature.nodes.list.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.maxigimenez.nodes.R
import com.maxigimenez.nodes.core.designsystem.component.CharacterLimitedOutlinedTextField

@Composable
fun CreateNodeDialog(
    nodeName: String,
    onNameChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.create_workspace_dialog_title)) },
        text = {
            CharacterLimitedOutlinedTextField(
                value = nodeName,
                onValueChange = onNameChange,
                maxLength = 25,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.create_workspace_dialog_label)) },
                singleLine = true
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = nodeName.isNotBlank()
            ) {
                Text(stringResource(R.string.create_workspace_dialog_confirm_button))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        }
    )
}

@Composable
fun JoinNodeDialog(
    nodeCode: String,
    onCodeChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.join_workspace_dialog_title)) },
        text = {
            CharacterLimitedOutlinedTextField(
                value = nodeCode,
                onValueChange = onCodeChange,
                maxLength = 6,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.join_workspace_dialog_label)) },
                singleLine = true
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = nodeCode.isNotBlank()
            ) {
                Text(stringResource(R.string.join_workspace_dialog_confirm_button))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        }
    )
}
