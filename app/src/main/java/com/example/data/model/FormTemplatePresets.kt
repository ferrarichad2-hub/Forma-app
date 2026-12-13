package com.example.data.model

import java.util.UUID

data class FormStarterPreset(
    val id: String,
    val title: String,
    val description: String,
    val category: FormCategory,
    val accent: FormAccent,
    val questions: List<FormQuestion>
)

object FormTemplatePresets {
    fun all(): List<FormStarterPreset> = listOf(
        FormStarterPreset(
            id = "satisfaction",
            title = "Pesquisa de Satisfação",
            description = "Avalie a experiência dos clientes com seu atendimento ou produto.",
            category = FormCategory.PESQUISA,
            accent = FormAccent.CORAL,
            questions = listOf(
                FormQuestion(
                    questionId = UUID.randomUUID().toString(),
                    title = "Como você avalia sua experiência geral?",
                    helperText = "Toque nas estrelas de 1 a 5",
                    type = QuestionType.RATING.name,
                    required = true
                ),
                FormQuestion(
                    questionId = UUID.randomUUID().toString(),
                    title = "Qual a chance de recomendar nosso serviço?",
                    helperText = "De 1 (pouco provável) a 10 (muito provável)",
                    type = QuestionType.SCALE.name,
                    required = true
                ),
                FormQuestion(
                    questionId = UUID.randomUUID().toString(),
                    title = "O que mais chamou sua atenção positivamente?",
                    helperText = "",
                    type = QuestionType.MULTIPLE_CHOICE.name,
                    required = false,
                    options = listOf("Atendimento", "Qualidade", "Rapidez", "Preço justo")
                ),
                FormQuestion(
                    questionId = UUID.randomUUID().toString(),
                    title = "Deixe um comentário ou sugestão",
                    helperText = "Sua opinião nos ajuda a melhorar",
                    type = QuestionType.PARAGRAPH.name,
                    required = false
                )
            )
        ),
        FormStarterPreset(
            id = "event",
            title = "Inscrição em Evento",
            description = "Confirmação de presença, restrições e escolha de horários.",
            category = FormCategory.EVENTO,
            accent = FormAccent.SAGE,
            questions = listOf(
                FormQuestion(
                    questionId = UUID.randomUUID().toString(),
                    title = "Nome completo",
                    helperText = "",
                    type = QuestionType.SHORT_TEXT.name,
                    required = true
                ),
                FormQuestion(
                    questionId = UUID.randomUUID().toString(),
                    title = "Você confirma presença presencial?",
                    helperText = "",
                    type = QuestionType.YES_NO.name,
                    required = true
                ),
                FormQuestion(
                    questionId = UUID.randomUUID().toString(),
                    title = "Qual trilha você pretende acompanhar?",
                    helperText = "",
                    type = QuestionType.SINGLE_CHOICE.name,
                    required = true,
                    options = listOf("Design & Produto", "Engenharia", "Negócios")
                ),
                FormQuestion(
                    questionId = UUID.randomUUID().toString(),
                    title = "Data de chegada prevista",
                    helperText = "",
                    type = QuestionType.DATE.name,
                    required = false
                )
            )
        ),
        FormStarterPreset(
            id = "registration",
            title = "Cadastro de Cliente",
            description = "Colete dados de contato, segmento e preferências.",
            category = FormCategory.CADASTRO,
            accent = FormAccent.NAVY,
            questions = listOf(
                FormQuestion(
                    questionId = UUID.randomUUID().toString(),
                    title = "Nome ou Empresa",
                    helperText = "",
                    type = QuestionType.SHORT_TEXT.name,
                    required = true
                ),
                FormQuestion(
                    questionId = UUID.randomUUID().toString(),
                    title = "Segmento de atuação",
                    helperText = "",
                    type = QuestionType.DROPDOWN.name,
                    required = true,
                    options = listOf("Tecnologia", "Comércio", "Educação", "Saúde", "Outro")
                ),
                FormQuestion(
                    questionId = UUID.randomUUID().toString(),
                    title = "Deseja receber novidades por e-mail?",
                    helperText = "",
                    type = QuestionType.YES_NO.name,
                    required = false
                )
            )
        )
    )
}
