package com.maxigimenez.nodes.feature.nodes.editor

import android.content.ClipData
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maxigimenez.nodes.R
import com.maxigimenez.nodes.core.common.DateFormatters
import com.maxigimenez.nodes.feature.nodes.chat.components.CategoryPickerDialog
import com.maxigimenez.nodes.feature.nodes.chat.components.NoteColorPickerRow
import com.maxigimenez.nodes.feature.nodes.chat.components.ReportEntryDialog
import com.maxigimenez.nodes.feature.nodes.chat.components.isNodesDarkTheme
import kotlinx.coroutines.launch

@Composable
fun NoteEditorRoute(
    onNavigateBack: () -> Unit,
    onShowSnackbar: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NoteEditorViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()
    val bodyFocusRequester = remember { FocusRequester() }
    var bodyFieldValue by remember { mutableStateOf(TextFieldValue(uiState.body)) }

    LaunchedEffect(uiState.body) {
        if (bodyFieldValue.text != uiState.body) {
            bodyFieldValue = bodyFieldValue.copy(
                text = uiState.body,
                selection = TextRange(bodyFieldValue.selection.start.coerceIn(0, uiState.body.length))
            )
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is NoteEditorEffect.ShowMessage -> onShowSnackbar(effect.message.asString(context))
                is NoteEditorEffect.MoveBodyCursor -> {
                    val safeIndex = effect.index.coerceIn(0, viewModel.uiState.value.body.length)
                    bodyFieldValue = TextFieldValue(
                        text = viewModel.uiState.value.body,
                        selection = TextRange(safeIndex)
                    )
                }
                NoteEditorEffect.FocusBody -> bodyFocusRequester.requestFocus()
                NoteEditorEffect.NavigateBack -> onNavigateBack()
            }
        }
    }

    val copiedMsg = stringResource(R.string.note_copied_message)
    val shareTitle = stringResource(R.string.note_share_chooser_title)
    val anonUser = stringResource(R.string.chat_anonymous_user)

    NoteEditorScreen(
        uiState = uiState,
        bodyFieldValue = bodyFieldValue,
        bodyFocusRequester = bodyFocusRequester,
        onBodyFieldChange = { newValue ->
            if (newValue.text.length <= NoteEditorViewModel.MAX_BODY_LENGTH) {
                bodyFieldValue = newValue
                viewModel.onAction(NoteEditorAction.BodyChanged(newValue.text))
            }
        },
        onAction = viewModel::onAction,
        onSaveAndExit = { viewModel.onAction(NoteEditorAction.SaveAndExit(anonUser)) },
        onCopyNote = {
            val formatted = formatNoteForShare(uiState.title, uiState.body)
            coroutineScope.launch {
                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("note", formatted)))
                onShowSnackbar(copiedMsg)
            }
        },
        onShareNote = {
            val formatted = formatNoteForShare(uiState.title, uiState.body)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                putExtra(Intent.EXTRA_TEXT, formatted)
                type = "text/plain"
            }
            context.startActivity(Intent.createChooser(sendIntent, shareTitle))
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    uiState: NoteEditorUiState,
    bodyFieldValue: TextFieldValue,
    bodyFocusRequester: FocusRequester,
    onBodyFieldChange: (TextFieldValue) -> Unit,
    onAction: (NoteEditorAction) -> Unit,
    onSaveAndExit: () -> Unit,
    onCopyNote: () -> Unit,
    onShareNote: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showOverflowMenu by remember { mutableStateOf(false) }

    val isDark = isNodesDarkTheme()
    val targetBgColor = uiState.selectedColor.resolveColor(isDark, MaterialTheme.colorScheme.background)
    val animatedBgColor by animateColorAsState(
        targetValue = targetBgColor,
        label = "noteEditorBackground"
    )

    val timeFormat = stringResource(R.string.chat_timestamp_format)
    val placeholder = stringResource(R.string.chat_timestamp_placeholder)
    val existingEntry = uiState.existingEntry
    val statusText = when {
        existingEntry?.updatedAt != null -> stringResource(
            R.string.note_edited_at,
            DateFormatters.formatTime(existingEntry.updatedAt, timeFormat, placeholder)
        )
        existingEntry?.createdAt != null -> stringResource(
            R.string.note_created_at,
            DateFormatters.formatTime(existingEntry.createdAt, timeFormat, placeholder)
        )
        else -> stringResource(R.string.note_status_new)
    }

    BackHandler {
        if (uiState.showColorPalette) {
            onAction(NoteEditorAction.HideColorPalette)
        } else {
            onSaveAndExit()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = animatedBgColor,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onSaveAndExit) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.common_back),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { onAction(NoteEditorAction.OpenCategoryDialog) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Label,
                            contentDescription = stringResource(R.string.chat_entry_option_add_category),
                            tint = if (!uiState.selectedCategory.isNullOrBlank()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    if (uiState.hasContent && (uiState.isNewNote || uiState.hasChanges)) {
                        IconButton(onClick = onSaveAndExit) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = stringResource(R.string.common_save),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Box {
                        IconButton(onClick = { showOverflowMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(R.string.chat_entry_options_title),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            if (uiState.hasContent) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.note_action_copy)) },
                                    leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onCopyNote()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.note_action_share)) },
                                    leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onShareNote()
                                    }
                                )
                            }

                            if (uiState.canReport) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.chat_entry_option_report)) },
                                    leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onAction(NoteEditorAction.OpenReportConfirm)
                                    }
                                )
                            }

                            if (uiState.canDelete) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.chat_entry_option_delete),
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        onAction(NoteEditorAction.OpenDeleteConfirm)
                                    }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(animatedBgColor)
                    .imePadding()
                    .navigationBarsPadding()
            ) {
                AnimatedVisibility(
                    visible = uiState.showColorPalette,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        NoteColorPickerRow(
                            selectedColor = uiState.selectedColor,
                            onColorSelected = { onAction(NoteEditorAction.ColorSelected(it)) }
                        )
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onAction(NoteEditorAction.ToggleColorPalette) }) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = stringResource(R.string.note_color_picker_desc),
                                tint = if (uiState.showColorPalette) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        IconButton(
                            onClick = {
                                onAction(NoteEditorAction.InsertBullet(bodyFieldValue.selection.start))
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                                contentDescription = stringResource(R.string.note_action_bullet_desc),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            enabled = uiState.canUndo,
                            onClick = { onAction(NoteEditorAction.Undo) }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = stringResource(R.string.note_action_undo),
                                tint = if (uiState.canUndo) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                                }
                            )
                        }
                        IconButton(
                            enabled = uiState.canRedo,
                            onClick = { onAction(NoteEditorAction.Redo) }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Redo,
                                contentDescription = stringResource(R.string.note_action_redo),
                                tint = if (uiState.canRedo) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                                }
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            BasicTextField(
                value = uiState.title,
                onValueChange = { onAction(NoteEditorAction.TitleChanged(it)) },
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { bodyFocusRequester.requestFocus() }
                ),
                decorationBox = { innerTextField ->
                    Box {
                        if (uiState.title.isEmpty()) {
                            Text(
                                text = stringResource(R.string.note_title_placeholder),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                            )
                        }
                        innerTextField()
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            BasicTextField(
                value = bodyFieldValue,
                onValueChange = onBodyFieldChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(bodyFocusRequester),
                minLines = 10,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 26.sp
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences
                ),
                decorationBox = { innerTextField ->
                    Box {
                        if (bodyFieldValue.text.isEmpty()) {
                            Text(
                                text = stringResource(R.string.note_body_placeholder),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                            )
                        }
                        innerTextField()
                    }
                }
            )

            if (!uiState.selectedCategory.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(20.dp))
                InputChip(
                    selected = true,
                    onClick = { onAction(NoteEditorAction.OpenCategoryDialog) },
                    label = { Text(uiState.selectedCategory) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Label,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.note_remove_category_desc),
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { onAction(NoteEditorAction.CategorySelected(null)) }
                        )
                    },
                    shape = RoundedCornerShape(10.dp)
                )
            }

            if (existingEntry != null) {
                Spacer(modifier = Modifier.height(24.dp))
                val lastEditor = existingEntry.lastEditedBy?.takeIf { it.isNotBlank() }
                val metaCaption = if (lastEditor != null) {
                    stringResource(R.string.note_edited_by_author, existingEntry.name, lastEditor)
                } else {
                    stringResource(R.string.note_created_by_author, existingEntry.name)
                }
                Text(
                    text = metaCaption,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    if (uiState.showCategoryDialog) {
        CategoryPickerDialog(
            initialCategory = uiState.selectedCategory,
            availableCategories = uiState.availableCategories,
            onConfirm = { onAction(NoteEditorAction.CategorySelected(it)) },
            onDismiss = { onAction(NoteEditorAction.DismissCategoryDialog) }
        )
    }

    if (uiState.showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { onAction(NoteEditorAction.DismissDeleteConfirm) },
            title = { Text(stringResource(R.string.chat_entry_option_delete)) },
            text = { Text(stringResource(R.string.note_delete_confirm_message)) },
            confirmButton = {
                TextButton(onClick = { onAction(NoteEditorAction.ConfirmDelete) }) {
                    Text(
                        text = stringResource(R.string.confirm),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { onAction(NoteEditorAction.DismissDeleteConfirm) }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    if (uiState.showReportConfirm) {
        ReportEntryDialog(
            onConfirm = { onAction(NoteEditorAction.ConfirmReport) },
            onDismiss = { onAction(NoteEditorAction.DismissReportConfirm) }
        )
    }
}
