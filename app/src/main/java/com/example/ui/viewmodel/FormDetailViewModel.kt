package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.FormRepository
import com.example.data.model.AnswerEntry
import com.example.data.model.FormAccent
import com.example.data.model.FormCategory
import com.example.data.model.FormQuestion
import com.example.data.model.FormResponse
import com.example.data.model.FormStatus
import com.example.data.model.FormTemplate
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class FormDraftState(
    val initialized: Boolean = false,
    val title: String = "",
    val description: String = "",
    val category: FormCategory = FormCategory.GERAL,
    val accent: FormAccent = FormAccent.CORAL,
    val status: FormStatus = FormStatus.DRAFT,
    val questions: List<FormQuestion> = emptyList(),
    val isDirty: Boolean = false
)

class FormDetailViewModel(
    private val repository: FormRepository,
    private val currentUserId: String,
    private val formId: String
) : ViewModel() {

    val formState: StateFlow<UiState<FormTemplate?>> =
        repository.observeForm(currentUserId, formId)
            .map<FormTemplate?, UiState<FormTemplate?>> { form ->
                if (form != null && !_draft.value.initialized) {
                    syncDraftFromRemote(form)
                }
                UiState.Success(form)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing form", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Erro ao carregar o formulário."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val responsesState: StateFlow<UiState<List<FormResponse>>> =
        repository.observeResponses(currentUserId, formId)
            .map<List<FormResponse>, UiState<List<FormResponse>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing responses", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Erro ao carregar respostas."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private val _draft = MutableStateFlow(FormDraftState())
    val draft: StateFlow<FormDraftState> = _draft.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _isSubmittingResponse = MutableStateFlow(false)
    val isSubmittingResponse: StateFlow<Boolean> = _isSubmittingResponse.asStateFlow()

    private val _events = MutableSharedFlow<DetailEvent>()
    val events = _events.asSharedFlow()

    private fun syncDraftFromRemote(form: FormTemplate) {
        _draft.value = FormDraftState(
            initialized = true,
            title = form.title,
            description = form.description,
            category = form.formCategory,
            accent = form.formAccent,
            status = form.formStatus,
            questions = form.questions,
            isDirty = false
        )
    }

    fun updateTitle(title: String) {
        _draft.update { it.copy(title = title.take(120), isDirty = true) }
    }

    fun updateDescription(description: String) {
        _draft.update { it.copy(description = description.take(500), isDirty = true) }
    }

    fun updateCategory(category: FormCategory) {
        _draft.update { it.copy(category = category, isDirty = true) }
    }

    fun updateAccent(accent: FormAccent) {
        _draft.update { it.copy(accent = accent, isDirty = true) }
    }

    fun updateStatus(status: FormStatus) {
        _draft.update { it.copy(status = status, isDirty = true) }
    }

    fun upsertQuestion(question: FormQuestion, isNew: Boolean) {
        _draft.update { state ->
            val current = state.questions.toMutableList()
            if (isNew) {
                if (current.size >= 30) return@update state
                val finalQuestion = if (question.questionId.isBlank()) {
                    question.copy(questionId = UUID.randomUUID().toString())
                } else {
                    question
                }
                current.add(finalQuestion)
            } else {
                val idx = current.indexOfFirst { it.questionId == question.questionId }
                if (idx >= 0) {
                    current[idx] = question
                } else if (current.size < 30) {
                    current.add(question)
                }
            }
            state.copy(questions = current, isDirty = true)
        }
    }

    fun duplicateQuestion(questionId: String) {
        _draft.update { state ->
            if (state.questions.size >= 30) return@update state
            val idx = state.questions.indexOfFirst { it.questionId == questionId }
            if (idx < 0) return@update state
            val original = state.questions[idx]
            val copy = original.copy(
                questionId = UUID.randomUUID().toString(),
                title = "${original.title.take(185)} (Cópia)"
            )
            val updated = state.questions.toMutableList()
            updated.add(idx + 1, copy)
            state.copy(questions = updated, isDirty = true)
        }
    }

    fun removeQuestion(questionId: String) {
        _draft.update { state ->
            state.copy(
                questions = state.questions.filterNot { it.questionId == questionId },
                isDirty = true
            )
        }
    }

    fun moveQuestion(questionId: String, direction: Int) {
        _draft.update { state ->
            val list = state.questions.toMutableList()
            val idx = list.indexOfFirst { it.questionId == questionId }
            val targetIdx = idx + direction
            if (idx < 0 || targetIdx !in list.indices) return@update state
            val item = list.removeAt(idx)
            list.add(targetIdx, item)
            state.copy(questions = list, isDirty = true)
        }
    }

    fun saveForm(onSaved: () -> Unit = {}) {
        val current = _draft.value
        if (current.title.trim().isEmpty()) {
            viewModelScope.launch {
                _events.emit(DetailEvent.Message("Dê um título ao formulário antes de salvar."))
            }
            return
        }
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateForm(
                userId = currentUserId,
                formId = formId,
                title = current.title,
                description = current.description,
                category = current.category,
                accent = current.accent,
                status = current.status,
                questions = current.questions
            )
            _isSaving.value = false
            result.onSuccess {
                _draft.update { it.copy(isDirty = false) }
                _events.emit(DetailEvent.Message("Formulário salvo!"))
                onSaved()
            }.onFailure { err ->
                _events.emit(DetailEvent.Message(err.localizedMessage ?: "Erro ao salvar formulário."))
            }
        }
    }

    fun submitResponse(
        respondentName: String,
        answers: List<AnswerEntry>,
        completionSeconds: Long,
        onSubmitted: () -> Unit
    ) {
        if (_isSubmittingResponse.value) return
        viewModelScope.launch {
            _isSubmittingResponse.value = true
            val result = repository.submitResponse(
                userId = currentUserId,
                formId = formId,
                respondentName = respondentName,
                answers = answers,
                completionSeconds = completionSeconds
            )
            _isSubmittingResponse.value = false
            result.onSuccess {
                onSubmitted()
            }.onFailure { err ->
                _events.emit(DetailEvent.Message(err.localizedMessage ?: "Erro ao enviar resposta."))
            }
        }
    }

    fun deleteResponse(responseId: String) {
        viewModelScope.launch {
            val result = repository.deleteResponse(currentUserId, formId, responseId)
            result.onSuccess {
                _events.emit(DetailEvent.Message("Resposta removida."))
            }.onFailure { err ->
                _events.emit(DetailEvent.Message(err.localizedMessage ?: "Erro ao remover resposta."))
            }
        }
    }

    sealed interface DetailEvent {
        data class Message(val text: String) : DetailEvent
    }

    private companion object {
        const val TAG = "FormDetailVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
