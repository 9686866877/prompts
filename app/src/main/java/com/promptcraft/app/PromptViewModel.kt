package com.promptcraft.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PromptViewModel(private val repository: PromptRepository = PromptRepository()) : ViewModel() {
    private val _state = MutableStateFlow(PromptUiState())
    val state: StateFlow<PromptUiState> = _state.asStateFlow()

    fun setIdea(value: String) { _state.value = _state.value.copy(idea = value, error = null) }
    fun setAnswer(value: String) { _state.value = _state.value.copy(answer = value, error = null) }

    fun start() {
        if (_state.value.idea.isBlank()) {
            _state.value = _state.value.copy(error = "Опишите картинку хотя бы несколькими словами")
            return
        }
        request(emptyMap())
    }

    fun answer(value: String = _state.value.answer) {
        val screen = _state.value.screen as? ScreenState.Questions ?: return
        if (value.isBlank()) return
        val current = screen.items[screen.index]
        val updatedAnswers = screen.answers + (current.id to value)
        if (screen.index < screen.items.lastIndex) {
            _state.value = _state.value.copy(
                answer = "",
                screen = screen.copy(index = screen.index + 1, answers = updatedAnswers)
            )
        } else request(updatedAnswers)
    }

    fun reset() { _state.value = PromptUiState() }

    private fun request(answers: Map<String, String>) {
        val idea = _state.value.idea
        _state.value = _state.value.copy(loading = true, error = null, answer = "")
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { repository.create(idea, answers) } }
                .onSuccess { response ->
                    _state.value = when (response) {
                        is ApiResponse.Questions -> _state.value.copy(
                            loading = false,
                            screen = ScreenState.Questions(response.items)
                        )
                        is ApiResponse.Result -> _state.value.copy(
                            loading = false,
                            screen = ScreenState.Result(response.value)
                        )
                    }
                }
                .onFailure {
                    _state.value = _state.value.copy(
                        loading = false,
                        error = it.message ?: "Не удалось получить ответ"
                    )
                }
        }
    }
}
