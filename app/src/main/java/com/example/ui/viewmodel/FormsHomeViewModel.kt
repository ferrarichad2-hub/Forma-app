package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.FormRepository
import com.example.data.model.FormAccent
import com.example.data.model.FormCategory
import com.example.data.model.FormQuestion
import com.example.data.model.FormStarterPreset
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
import kotlinx.coroutines.launch

class FormsHomeViewModel(
    private val repository: FormRepository,
    private val currentUserId: String
) : ViewModel() {

    val formsState: StateFlow<UiState<List<FormTemplate>>> =
        repository.observeForms(currentUserId)
            .map<List<FormTemplate>, UiState<List<FormTemplate>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing forms", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Não foi possível carregar os formulários."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedStatusFilter = MutableStateFlow<FormStatus?>(null)
    val selectedStatusFilter: StateFlow<FormStatus?> = _selectedStatusFilter.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _events = MutableSharedFlow<HomeEvent>()
    val events = _events.asSharedFlow()

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectStatusFilter(status: FormStatus?) {
        _selectedStatusFilter.value = status
    }

    fun createBlankForm(
        title: String,
        description: String,
        category: FormCategory,
        accent: FormAccent,
        onCreated: (String) -> Unit
    ) {
        if (_isMutating.value) return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.createForm(
                userId = currentUserId,
                title = title,
                description = description,
                category = category,
                accent = accent,
                status = FormStatus.DRAFT,
                questions = emptyList()
            )
            _isMutating.value = false
            result.onSuccess { formId ->
                onCreated(formId)
            }.onFailure { err ->
                _events.emit(HomeEvent.Message(err.localizedMessage ?: "Erro ao criar formulário."))
            }
        }
    }

    fun createFromPreset(
        preset: FormStarterPreset,
        onCreated: (String) -> Unit
    ) {
        if (_isMutating.value) return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.createForm(
                userId = currentUserId,
                title = preset.title,
                description = preset.description,
                category = preset.category,
                accent = preset.accent,
                status = FormStatus.ACTIVE,
                questions = preset.questions
            )
            _isMutating.value = false
            result.onSuccess { formId ->
                onCreated(formId)
            }.onFailure { err ->
                _events.emit(HomeEvent.Message(err.localizedMessage ?: "Erro ao criar formulário."))
            }
        }
    }

    fun updateStatus(formId: String, status: FormStatus) {
        viewModelScope.launch {
            val result = repository.updateFormStatus(currentUserId, formId, status)
            result.onSuccess {
                _events.emit(HomeEvent.Message("Status alterado para ${status.labelPt}."))
            }.onFailure { err ->
                _events.emit(HomeEvent.Message(err.localizedMessage ?: "Erro ao atualizar status."))
            }
        }
    }

    fun duplicateForm(form: FormTemplate) {
        if (_isMutating.value) return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.duplicateForm(currentUserId, form)
            _isMutating.value = false
            result.onSuccess {
                _events.emit(HomeEvent.Message("Formulário duplicado com sucesso."))
            }.onFailure { err ->
                _events.emit(HomeEvent.Message(err.localizedMessage ?: "Erro ao duplicar formulário."))
            }
        }
    }

    fun deleteForm(formId: String) {
        if (_isMutating.value) return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteForm(currentUserId, formId)
            _isMutating.value = false
            result.onSuccess {
                _events.emit(HomeEvent.Message("Formulário excluído."))
            }.onFailure { err ->
                _events.emit(HomeEvent.Message(err.localizedMessage ?: "Erro ao excluir formulário."))
            }
        }
    }

    sealed interface HomeEvent {
        data class Message(val text: String) : HomeEvent
    }

    private companion object {
        const val TAG = "FormsHomeVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
