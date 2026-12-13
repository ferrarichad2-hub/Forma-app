package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.FormQuestion
import com.example.data.model.FormResponse
import com.example.data.model.QuestionType
import com.example.ui.viewmodel.FormDraftState
import com.example.ui.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun FormResponsesTab(
    draft: FormDraftState,
    responsesState: UiState<List<FormResponse>>,
    onDeleteResponse: (String) -> Unit,
    onGoToFill: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var responsePendingDelete by remember { mutableStateOf<FormResponse?>(null) }

    when (responsesState) {
        is UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = draft.accent.color)
            }
        }

        is UiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        text = responsesState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        }

        is UiState.Success -> {
            val responses = responsesState.data
            if (responses.isEmpty()) {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = null,
                                tint = draft.accent.color,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "Nenhuma resposta ainda",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Quando as respostas forem enviadas na aba Preencher, o resumo visual e os registros aparecerão aqui.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onGoToFill,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = draft.accent.color)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Preencher agora")
                            }
                        }
                    }
                }
            } else {
                val avgSeconds = remember(responses) {
                    val total = responses.sumOf { it.completionSeconds }
                    if (responses.isEmpty()) 0L else total / responses.size
                }

                LazyColumn(
                    modifier = modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "responses_summary_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricTile(
                                    label = "Respostas",
                                    value = responses.size.toString(),
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTile(
                                    label = "Tempo médio",
                                    value = "${avgSeconds}s",
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTile(
                                    label = "Perguntas",
                                    value = draft.questions.size.toString(),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    val report = buildResponsesReport(draft, responses)
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Respostas: ${draft.title}")
                                        putExtra(Intent.EXTRA_TEXT, report)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(intent, "Compartilhar relatório")
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Compartilhar resumo das respostas")
                            }
                        }
                    }

                    if (draft.questions.isNotEmpty()) {
                        item(key = "analytics_section_title") {
                            Text(
                                text = "Análise por pergunta",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }

                        items(
                            items = draft.questions,
                            key = { "analytics_${it.questionId}" }
                        ) { question ->
                            QuestionAnalyticsCard(
                                question = question,
                                responses = responses,
                                accentColor = draft.accent.color,
                                accentContainer = draft.accent.softContainer
                            )
                        }
                    }

                    item(key = "individual_section_title") {
                        Text(
                            text = "Registros individuais (${responses.size})",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    items(
                        items = responses,
                        key = { it.id }
                    ) { response ->
                        IndividualResponseCard(
                            response = response,
                            questions = draft.questions,
                            onDeleteClick = { responsePendingDelete = response }
                        )
                    }
                }
            }
        }
    }

    responsePendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { responsePendingDelete = null },
            title = { Text("Excluir resposta?") },
            text = {
                Text("Remover a resposta de \"${target.respondentName.ifBlank { "Anônimo" }}\" permanentemente?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteResponse(target.id)
                        responsePendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Excluir")
                }
            },
            dismissButton = {
                TextButton(onClick = { responsePendingDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = value, style = MaterialTheme.typography.headlineMedium)
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QuestionAnalyticsCard(
    question: FormQuestion,
    responses: List<FormResponse>,
    accentColor: androidx.compose.ui.graphics.Color,
    accentContainer: androidx.compose.ui.graphics.Color
) {
    val entries = remember(question.questionId, responses) {
        responses.mapNotNull { resp ->
            resp.answers.firstOrNull { it.questionId == question.questionId }
        }
    }
    val qType = question.questionType

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = question.title,
                style = MaterialTheme.typography.titleMedium
            )

            when (qType) {
                QuestionType.RATING, QuestionType.SCALE -> {
                    val numbers = entries.mapNotNull { it.value.toDoubleOrNull() }
                    val avg = if (numbers.isEmpty()) 0.0 else numbers.average()
                    val maxScore = if (qType == QuestionType.RATING) 5 else 10
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accentContainer
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                if (qType == QuestionType.RATING) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = String.format(Locale("pt", "BR"), "%.1f / %d", avg, maxScore),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = accentColor
                                )
                            }
                        }
                        Text(
                            text = "${numbers.size} avaliação(ões)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                QuestionType.SINGLE_CHOICE, QuestionType.DROPDOWN, QuestionType.YES_NO, QuestionType.MULTIPLE_CHOICE -> {
                    val optionLabels = when (qType) {
                        QuestionType.YES_NO -> listOf("Sim", "Não")
                        else -> question.options
                    }
                    val counts = optionLabels.associateWith { label ->
                        if (qType == QuestionType.MULTIPLE_CHOICE) {
                            entries.count { label in it.selectedOptions }
                        } else {
                            entries.count { it.value == label }
                        }
                    }
                    val denominator = entries.size.coerceAtLeast(1)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        counts.forEach { (label, count) ->
                            val ratio = count.toFloat() / denominator.toFloat()
                            val pct = (ratio * 100).toInt()
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "$count ($pct%)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(ratio.coerceIn(0f, 1f))
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(accentColor)
                                    )
                                }
                            }
                        }
                    }
                }

                QuestionType.SHORT_TEXT, QuestionType.PARAGRAPH, QuestionType.DATE -> {
                    val textItems = entries.map { it.value }.filter { it.isNotBlank() }
                    if (textItems.isEmpty()) {
                        Text(
                            text = "Sem respostas preenchidas",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            textItems.take(5).forEach { answer ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = answer,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                            if (textItems.size > 5) {
                                Text(
                                    text = "+ ${textItems.size - 5} resposta(s) abaixo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IndividualResponseCard(
    response: FormResponse,
    questions: List<FormQuestion>,
    onDeleteClick: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("dd/MM/yyyy 'às' HH:mm", Locale("pt", "BR")) }
    val dateLabel = remember(response.submittedAt) {
        val ts = response.submittedAt
        if (ts != null) formatter.format(ts.toDate()) else "Agora"
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = response.respondentName.ifBlank { "Anônimo" },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "$dateLabel • ${response.completionSeconds}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Excluir resposta",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            response.answers.forEach { entry ->
                val qTitle = questions.firstOrNull { it.questionId == entry.questionId }?.title
                    ?: "Pergunta removida"
                val answerText = if (entry.selectedOptions.isNotEmpty()) {
                    entry.selectedOptions.joinToString(", ")
                } else {
                    entry.value.ifBlank { "—" }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = qTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = answerText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

private fun buildResponsesReport(
    draft: FormDraftState,
    responses: List<FormResponse>
): String = buildString {
    appendLine("📋 ${draft.title}")
    if (draft.description.isNotBlank()) {
        appendLine(draft.description)
    }
    appendLine("Total de respostas: ${responses.size}")
    appendLine()
    responses.forEachIndexed { idx, resp ->
        appendLine("--- Resposta #${idx + 1} (${resp.respondentName.ifBlank { "Anônimo" }}) ---")
        resp.answers.forEach { entry ->
            val qTitle = draft.questions.firstOrNull { it.questionId == entry.questionId }?.title
                ?: "Pergunta"
            val ans = if (entry.selectedOptions.isNotEmpty()) {
                entry.selectedOptions.joinToString(", ")
            } else {
                entry.value.ifBlank { "—" }
            }
            appendLine("• $qTitle: $ans")
        }
        appendLine()
    }
}
