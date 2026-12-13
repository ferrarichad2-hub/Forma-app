package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDownCircle
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.ShortText
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ToggleOn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.FormQuestion
import com.example.data.model.QuestionType
import java.util.UUID

fun QuestionType.icon(): ImageVector = when (this) {
    QuestionType.SHORT_TEXT -> Icons.Rounded.ShortText
    QuestionType.PARAGRAPH -> Icons.Rounded.Notes
    QuestionType.SINGLE_CHOICE -> Icons.Rounded.RadioButtonChecked
    QuestionType.MULTIPLE_CHOICE -> Icons.Rounded.CheckBox
    QuestionType.DROPDOWN -> Icons.Rounded.ArrowDropDownCircle
    QuestionType.RATING -> Icons.Rounded.Star
    QuestionType.SCALE -> Icons.Rounded.LinearScale
    QuestionType.YES_NO -> Icons.Rounded.ToggleOn
    QuestionType.DATE -> Icons.Rounded.CalendarMonth
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuestionEditorSheet(
    initialQuestion: FormQuestion?,
    onDismiss: () -> Unit,
    onSave: (FormQuestion, isNew: Boolean) -> Unit
) {
    val isNew = initialQuestion == null
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember { mutableStateOf(initialQuestion?.title ?: "") }
    var helperText by remember { mutableStateOf(initialQuestion?.helperText ?: "") }
    var selectedType by remember {
        mutableStateOf(initialQuestion?.questionType ?: QuestionType.SHORT_TEXT)
    }
    var required by remember { mutableStateOf(initialQuestion?.required ?: false) }

    val options = remember {
        mutableStateListOf<String>().apply {
            val existing = initialQuestion?.options.orEmpty()
            if (existing.isNotEmpty()) {
                addAll(existing)
            } else {
                add("Opção 1")
                add("Opção 2")
            }
        }
    }
    var newOptionText by remember { mutableStateOf("") }
    var titleError by remember { mutableStateOf(false) }
    var optionsError by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (isNew) "Nova pergunta" else "Editar pergunta",
                style = MaterialTheme.typography.headlineMedium
            )

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it.take(200)
                    titleError = false
                },
                label = { Text("Pergunta *") },
                placeholder = { Text("Ex.: Qual é o seu nível de satisfação?") },
                isError = titleError,
                supportingText = if (titleError) {
                    { Text("Digite o texto da pergunta.") }
                } else null,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("question_title_input")
            )

            OutlinedTextField(
                value = helperText,
                onValueChange = { helperText = it.take(250) },
                label = { Text("Instrução de apoio (opcional)") },
                placeholder = { Text("Ex.: Selecione apenas uma alternativa") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Tipo de resposta",
                style = MaterialTheme.typography.titleSmall
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuestionType.entries.forEach { qType ->
                    FilterChip(
                        selected = selectedType == qType,
                        onClick = {
                            selectedType = qType
                            optionsError = false
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = qType.icon(),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = { Text(qType.labelPt) }
                    )
                }
            }

            Text(
                text = selectedType.descriptionPt,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (selectedType.supportsOptions) {
                HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Opções de escolha (${options.size}/15)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (optionsError) {
                            Text(
                                text = "Adicione pelo menos 2 opções",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    options.forEachIndexed { index, option ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = option,
                                onValueChange = { text ->
                                    options[index] = text.take(100)
                                    optionsError = false
                                },
                                label = { Text("Opção ${index + 1}") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    if (options.size > 1) options.removeAt(index)
                                },
                                enabled = options.size > 1
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remover opção"
                                )
                            }
                        }
                    }

                    if (options.size < 15) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = newOptionText,
                                onValueChange = { newOptionText = it.take(100) },
                                placeholder = { Text("Nova opção...") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    val trimmed = newOptionText.trim()
                                    if (trimmed.isNotEmpty() && options.size < 15) {
                                        options.add(trimmed)
                                        newOptionText = ""
                                        optionsError = false
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(52.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Incluir")
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Resposta obrigatória",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Impede enviar o formulário sem preencher",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = required,
                        onCheckedChange = { required = it }
                    )
                }
            }

            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanOptions = if (selectedType.supportsOptions) {
                        val list = options.map { it.trim() }.filter { it.isNotEmpty() }.toMutableList()
                        val pending = newOptionText.trim()
                        if (pending.isNotEmpty() && list.size < 15) {
                            list.add(pending)
                        }
                        list
                    } else {
                        emptyList()
                    }

                    if (cleanTitle.isEmpty()) {
                        titleError = true
                        return@Button
                    }
                    if (selectedType.supportsOptions && cleanOptions.size < 2) {
                        optionsError = true
                        return@Button
                    }

                    val result = FormQuestion(
                        questionId = initialQuestion?.questionId ?: UUID.randomUUID().toString(),
                        title = cleanTitle,
                        helperText = helperText.trim(),
                        type = selectedType.name,
                        required = required,
                        options = cleanOptions
                    )
                    onSave(result, isNew)
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_question_button")
            ) {
                Text(if (isNew) "Adicionar ao formulário" else "Aplicar alterações")
            }
        }
    }
}
