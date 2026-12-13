package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AnswerEntry
import com.example.data.model.FormQuestion
import com.example.data.model.FormStatus
import com.example.data.model.QuestionType
import com.example.ui.viewmodel.FormDraftState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun FormFillTab(
    draft: FormDraftState,
    isSubmitting: Boolean,
    onSubmitResponse: (
        respondentName: String,
        answers: List<AnswerEntry>,
        completionSeconds: Long,
        onDone: () -> Unit
    ) -> Unit,
    onGoToBuilder: () -> Unit,
    onGoToResponses: () -> Unit,
    modifier: Modifier = Modifier
) {
    var respondentName by remember { mutableStateOf("") }
    val singleAnswers = remember(draft.questions) { mutableStateMapOf<String, String>() }
    val multiAnswers = remember(draft.questions) { mutableStateMapOf<String, List<String>>() }
    var invalidQuestionIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var startTimeMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var submittedSuccess by remember { mutableStateOf(false) }

    if (submittedSuccess) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.tertiaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Text(
                        text = "Resposta registrada!",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Os dados foram salvos com segurança no histórico do formulário \"${draft.title}\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = {
                            respondentName = ""
                            singleAnswers.clear()
                            multiAnswers.clear()
                            invalidQuestionIds = emptySet()
                            startTimeMs = System.currentTimeMillis()
                            submittedSuccess = false
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("fill_another_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Enviar outra resposta")
                    }
                    OutlinedButton(
                        onClick = onGoToResponses,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text("Ver respostas coletadas")
                    }
                }
            }
        }
        return
    }

    if (draft.questions.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Formulário ainda sem perguntas",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Adicione pelo menos uma pergunta na aba Editor para preencher ou testar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onGoToBuilder, shape = RoundedCornerShape(12.dp)) {
                        Text("Ir para o Editor")
                    }
                }
            }
        }
        return
    }

    val requiredQuestions = remember(draft.questions) { draft.questions.filter { it.required } }
    val answeredRequiredCount = requiredQuestions.count { q ->
        if (q.questionType == QuestionType.MULTIPLE_CHOICE) {
            multiAnswers[q.questionId].orEmpty().isNotEmpty()
        } else {
            !singleAnswers[q.questionId].isNullOrBlank()
        }
    }
    val progress = if (requiredQuestions.isEmpty()) {
        1f
    } else {
        answeredRequiredCount.toFloat() / requiredQuestions.size.toFloat()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (draft.status == FormStatus.PAUSED) {
            item(key = "paused_notice") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PauseCircleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "Este formulário está pausado. Você ainda pode registrar respostas manualmente ou em modo teste.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        item(key = "fill_banner") {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .background(draft.accent.color)
                    )
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = draft.title.ifBlank { "Formulário sem título" },
                            style = MaterialTheme.typography.headlineMedium
                        )
                        if (draft.description.isNotBlank()) {
                            Text(
                                text = draft.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (requiredQuestions.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                color = draft.accent.color,
                                trackColor = draft.accent.softContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                            )
                            Text(
                                text = "$answeredRequiredCount de ${requiredQuestions.size} obrigatória(s) respondida(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item(key = "respondent_name") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Identificação",
                        style = MaterialTheme.typography.titleSmall
                    )
                    OutlinedTextField(
                        value = respondentName,
                        onValueChange = { respondentName = it.take(100) },
                        label = { Text("Nome do respondente (opcional)") },
                        placeholder = { Text("Anônimo") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        itemsIndexed(
            items = draft.questions,
            key = { _, q -> q.questionId }
        ) { index, question ->
            val isError = question.questionId in invalidQuestionIds
            FillQuestionCard(
                index = index,
                question = question,
                accentColor = draft.accent.color,
                accentContainer = draft.accent.softContainer,
                value = singleAnswers[question.questionId].orEmpty(),
                selectedOptions = multiAnswers[question.questionId].orEmpty(),
                isError = isError,
                onValueChange = { newValue ->
                    singleAnswers[question.questionId] = newValue
                    if (newValue.isNotBlank()) {
                        invalidQuestionIds = invalidQuestionIds - question.questionId
                    }
                },
                onMultiChange = { newSelection ->
                    multiAnswers[question.questionId] = newSelection
                    if (newSelection.isNotEmpty()) {
                        invalidQuestionIds = invalidQuestionIds - question.questionId
                    }
                }
            )
        }

        item(key = "submit_row") {
            Button(
                onClick = {
                    val missing = draft.questions.filter { q ->
                        if (!q.required) return@filter false
                        if (q.questionType == QuestionType.MULTIPLE_CHOICE) {
                            multiAnswers[q.questionId].orEmpty().isEmpty()
                        } else {
                            singleAnswers[q.questionId].isNullOrBlank()
                        }
                    }.map { it.questionId }.toSet()

                    if (missing.isNotEmpty()) {
                        invalidQuestionIds = missing
                        return@Button
                    }

                    val entries = draft.questions.map { q ->
                        if (q.questionType == QuestionType.MULTIPLE_CHOICE) {
                            AnswerEntry(
                                questionId = q.questionId,
                                value = "",
                                selectedOptions = multiAnswers[q.questionId].orEmpty()
                            )
                        } else {
                            AnswerEntry(
                                questionId = q.questionId,
                                value = singleAnswers[q.questionId].orEmpty(),
                                selectedOptions = emptyList()
                            )
                        }
                    }

                    val elapsedSeconds = ((System.currentTimeMillis() - startTimeMs) / 1000L)
                        .coerceAtLeast(1L)

                    onSubmitResponse(
                        respondentName.ifBlank { "Anônimo" },
                        entries,
                        elapsedSeconds
                    ) {
                        submittedSuccess = true
                    }
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = draft.accent.color),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("submit_form_response_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Rounded.Send, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Enviar resposta", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FillQuestionCard(
    index: Int,
    question: FormQuestion,
    accentColor: androidx.compose.ui.graphics.Color,
    accentContainer: androidx.compose.ui.graphics.Color,
    value: String,
    selectedOptions: List<String>,
    isError: Boolean,
    onValueChange: (String) -> Unit,
    onMultiChange: (List<String>) -> Unit
) {
    val qType = question.questionType

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isError) 1.5.dp else 1.dp,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${index + 1}. ${question.title}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                if (question.required) {
                    Text(
                        text = "*",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            if (question.helperText.isNotBlank()) {
                Text(
                    text = question.helperText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            when (qType) {
                QuestionType.SHORT_TEXT -> {
                    OutlinedTextField(
                        value = value,
                        onValueChange = { onValueChange(it.take(500)) },
                        placeholder = { Text("Sua resposta") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                QuestionType.PARAGRAPH -> {
                    OutlinedTextField(
                        value = value,
                        onValueChange = { onValueChange(it.take(2000)) },
                        placeholder = { Text("Escreva sua resposta detalhada") },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                QuestionType.SINGLE_CHOICE -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        question.options.forEach { option ->
                            val selected = value == option
                            Surface(
                                onClick = { onValueChange(option) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) accentContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = { onValueChange(option) }
                                    )
                                    Text(
                                        text = option,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }
                        }
                    }
                }

                QuestionType.MULTIPLE_CHOICE -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        question.options.forEach { option ->
                            val checked = option in selectedOptions
                            val toggle = {
                                val next = if (checked) {
                                    selectedOptions - option
                                } else {
                                    selectedOptions + option
                                }
                                onMultiChange(next)
                            }
                            Surface(
                                onClick = toggle,
                                shape = RoundedCornerShape(12.dp),
                                color = if (checked) accentContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(
                                    width = if (checked) 1.5.dp else 1.dp,
                                    color = if (checked) accentColor else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { toggle() }
                                    )
                                    Text(
                                        text = option,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }
                        }
                    }
                }

                QuestionType.DROPDOWN -> {
                    var expanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded }
                    ) {
                        OutlinedTextField(
                            value = value,
                            onValueChange = {},
                            readOnly = true,
                            placeholder = { Text("Selecione uma opção") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            question.options.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = {
                                        onValueChange(option)
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                QuestionType.RATING -> {
                    val currentStars = value.toIntOrNull() ?: 0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        (1..5).forEach { star ->
                            val isFilled = star <= currentStars
                            val scale by animateFloatAsState(
                                targetValue = if (isFilled) 1.12f else 1f,
                                animationSpec = spring(),
                                label = "starScale"
                            )
                            IconButton(
                                onClick = { onValueChange(star.toString()) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (isFilled) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = "$star estrela(s)",
                                    tint = if (isFilled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .scale(scale)
                                )
                            }
                        }
                    }
                }

                QuestionType.SCALE -> {
                    val currentScore = value.toIntOrNull()
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        (1..10).forEach { number ->
                            val selected = currentScore == number
                            Surface(
                                onClick = { onValueChange(number.toString()) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) accentColor else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "$number",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                QuestionType.YES_NO -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf("Sim", "Não").forEach { option ->
                            val selected = value == option
                            Surface(
                                onClick = { onValueChange(option) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) accentContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = option,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                QuestionType.DATE -> {
                    var showPicker by remember { mutableStateOf(false) }
                    Surface(
                        onClick = { showPicker = true },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = value.ifBlank { "Selecionar data" },
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (value.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = "Abrir calendário",
                                tint = accentColor
                            )
                        }
                    }

                    if (showPicker) {
                        val datePickerState = rememberDatePickerState()
                        DatePickerDialog(
                            onDismissRequest = { showPicker = false },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        datePickerState.selectedDateMillis?.let { millis ->
                                            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).apply {
                                                timeZone = TimeZone.getTimeZone("UTC")
                                            }
                                            onValueChange(sdf.format(Date(millis)))
                                        }
                                        showPicker = false
                                    }
                                ) {
                                    Text("Confirmar")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showPicker = false }) {
                                    Text("Cancelar")
                                }
                            }
                        ) {
                            DatePicker(state = datePickerState)
                        }
                    }
                }
            }

            if (isError) {
                Text(
                    text = "Esta pergunta é obrigatória.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
