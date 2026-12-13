package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class QuestionType(
    val labelPt: String,
    val descriptionPt: String,
    val supportsOptions: Boolean
) {
    SHORT_TEXT("Texto curto", "Resposta rápida de uma linha", false),
    PARAGRAPH("Parágrafo", "Texto longo e detalhado", false),
    SINGLE_CHOICE("Múltipla escolha", "Escolha apenas uma opção", true),
    MULTIPLE_CHOICE("Caixas de seleção", "Marque uma ou mais opções", true),
    DROPDOWN("Lista suspensa", "Menu compacto de seleção", true),
    RATING("Avaliação", "Nota de 1 a 5 estrelas", false),
    SCALE("Escala numérica", "Nota de 1 a 10", false),
    YES_NO("Sim ou Não", "Escolha binária rápida", false),
    DATE("Data", "Seletor de calendário", false);

    companion object {
        fun fromRaw(raw: String): QuestionType =
            entries.firstOrNull { it.name == raw } ?: SHORT_TEXT
    }
}

enum class FormCategory(val labelPt: String) {
    GERAL("Geral"),
    PESQUISA("Pesquisa"),
    EVENTO("Evento"),
    CADASTRO("Cadastro"),
    AVALIACAO("Avaliação");

    companion object {
        fun fromRaw(raw: String): FormCategory =
            entries.firstOrNull { it.name == raw } ?: GERAL
    }
}

enum class FormAccent(
    val labelPt: String,
    val color: Color,
    val softContainer: Color
) {
    CORAL("Coral", Color(0xFFE85D3F), Color(0xFFFFE5DF)),
    NAVY("Índigo", Color(0xFF1E293B), Color(0xFFE2E8F0)),
    SAGE("Sálvia", Color(0xFF1E8E7E), Color(0xFFD5F3EE)),
    AMBER("Âmbar", Color(0xFFD97706), Color(0xFFFEF3C7)),
    PLUM("Ameixa", Color(0xFF7C3AED), Color(0xFFEDE9FE));

    companion object {
        fun fromRaw(raw: String): FormAccent =
            entries.firstOrNull { it.name == raw } ?: CORAL
    }
}

enum class FormStatus(val labelPt: String) {
    DRAFT("Rascunho"),
    ACTIVE("Ativo"),
    PAUSED("Pausado");

    companion object {
        fun fromRaw(raw: String): FormStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

@Keep
@IgnoreExtraProperties
data class FormQuestion(
    val questionId: String = "",
    val title: String = "",
    val helperText: String = "",
    val type: String = QuestionType.SHORT_TEXT.name,
    val required: Boolean = false,
    val options: List<String> = emptyList()
) {
    val questionType: QuestionType
        get() = QuestionType.fromRaw(type)

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "questionId" to questionId,
        "title" to title.trim().take(200),
        "helperText" to helperText.trim().take(250),
        "type" to QuestionType.fromRaw(type).name,
        "required" to required,
        "options" to options.map { it.trim().take(100) }.filter { it.isNotEmpty() }.take(15)
    )
}

@Keep
@IgnoreExtraProperties
data class FormTemplate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = FormCategory.GERAL.name,
    val accentColorKey: String = FormAccent.CORAL.name,
    val status: String = FormStatus.DRAFT.name,
    val questions: List<FormQuestion> = emptyList(),
    val responseCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val formCategory: FormCategory get() = FormCategory.fromRaw(category)
    val formAccent: FormAccent get() = FormAccent.fromRaw(accentColorKey)
    val formStatus: FormStatus get() = FormStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class AnswerEntry(
    val questionId: String = "",
    val value: String = "",
    val selectedOptions: List<String> = emptyList()
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "questionId" to questionId,
        "value" to value.take(2000),
        "selectedOptions" to selectedOptions.take(15)
    )
}

@Keep
@IgnoreExtraProperties
data class FormResponse(
    @DocumentId val id: String = "",
    val userId: String = "",
    val formId: String = "",
    val respondentName: String = "",
    val answers: List<AnswerEntry> = emptyList(),
    val completionSeconds: Long = 0L,
    @ServerTimestamp val submittedAt: Timestamp? = null
)
