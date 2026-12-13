package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.viewmodel.FormDetailViewModel
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormWorkspaceScreen(
    viewModel: FormDetailViewModel,
    initialTab: Int,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val responsesState by viewModel.responsesState.collectAsStateWithLifecycle()
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmittingResponse.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is FormDetailViewModel.DetailEvent.Message -> {
                    snackbarHostState.showSnackbar(event.text)
                }
            }
        }
    }

    val handleBack = {
        if (draft.isDirty) {
            showDiscardDialog = true
        } else {
            onNavigateBack()
        }
    }

    BackHandler(enabled = draft.isDirty) {
        showDiscardDialog = true
    }

    val responseCount = (responsesState as? UiState.Success)?.data?.size ?: 0

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(
                        onClick = handleBack,
                        modifier = Modifier.testTag("workspace_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Voltar"
                        )
                    }
                },
                title = {
                    Text(
                        text = draft.title.ifBlank { "Formulário" },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    if (draft.initialized) {
                        IconButton(
                            onClick = {
                                val textSummary = buildString {
                                    appendLine("📋 ${draft.title}")
                                    if (draft.description.isNotBlank()) {
                                        appendLine(draft.description)
                                    }
                                    appendLine()
                                    draft.questions.forEachIndexed { idx, q ->
                                        val req = if (q.required) " *" else ""
                                        appendLine("${idx + 1}. ${q.title}$req (${q.questionType.labelPt})")
                                        q.options.forEach { opt -> appendLine("   - $opt") }
                                    }
                                }
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, draft.title)
                                    putExtra(Intent.EXTRA_TEXT, textSummary)
                                }
                                context.startActivity(
                                    Intent.createChooser(intent, "Compartilhar formulário")
                                )
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Compartilhar estrutura do formulário"
                            )
                        }

                        if (draft.isDirty) {
                            TextButton(
                                onClick = { viewModel.saveForm() },
                                enabled = !isSaving,
                                modifier = Modifier.testTag("topbar_save_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null
                                )
                                Text(if (isSaving) "Salvando" else "Salvar")
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize()
            ) {
                when (val state = formState) {
                    is UiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                        }
                    }

                    is UiState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = state.message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }

                    is UiState.Success -> {
                        if (state.data == null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Formulário não encontrado",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    TextButton(onClick = onNavigateBack) {
                                        Text("Voltar para o início")
                                    }
                                }
                            }
                        } else {
                            PrimaryTabRow(
                                selectedTabIndex = selectedTab,
                                containerColor = MaterialTheme.colorScheme.background
                            ) {
                                Tab(
                                    selected = selectedTab == 0,
                                    onClick = { selectedTab = 0 },
                                    text = { Text("Editor") },
                                    modifier = Modifier.testTag("tab_builder")
                                )
                                Tab(
                                    selected = selectedTab == 1,
                                    onClick = { selectedTab = 1 },
                                    text = { Text("Preencher") },
                                    modifier = Modifier.testTag("tab_fill")
                                )
                                Tab(
                                    selected = selectedTab == 2,
                                    onClick = { selectedTab = 2 },
                                    text = { Text("Respostas ($responseCount)") },
                                    modifier = Modifier.testTag("tab_responses")
                                )
                            }

                            when (selectedTab) {
                                0 -> FormBuilderTab(
                                    draft = draft,
                                    onTitleChange = viewModel::updateTitle,
                                    onDescriptionChange = viewModel::updateDescription,
                                    onCategoryChange = viewModel::updateCategory,
                                    onAccentChange = viewModel::updateAccent,
                                    onStatusChange = viewModel::updateStatus,
                                    onUpsertQuestion = viewModel::upsertQuestion,
                                    onDuplicateQuestion = viewModel::duplicateQuestion,
                                    onRemoveQuestion = viewModel::removeQuestion,
                                    onMoveQuestion = viewModel::moveQuestion,
                                    onSaveClick = { viewModel.saveForm() },
                                    isSaving = isSaving
                                )

                                1 -> FormFillTab(
                                    draft = draft,
                                    isSubmitting = isSubmitting,
                                    onSubmitResponse = { name, answers, secs, onDone ->
                                        viewModel.submitResponse(name, answers, secs, onDone)
                                    },
                                    onGoToBuilder = { selectedTab = 0 },
                                    onGoToResponses = { selectedTab = 2 }
                                )

                                2 -> FormResponsesTab(
                                    draft = draft,
                                    responsesState = responsesState,
                                    onDeleteResponse = viewModel::deleteResponse,
                                    onGoToFill = { selectedTab = 1 }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Salvar antes de sair?") },
            text = {
                Text("Você fez alterações neste formulário que ainda não foram salvas.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardDialog = false
                        viewModel.saveForm { onNavigateBack() }
                    }
                ) {
                    Text("Salvar e sair")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onNavigateBack()
                    }
                ) {
                    Text("Descartar")
                }
            }
        )
    }
}
