package com.promptcraft.app

data class ClarifyingQuestion(
    val id: String,
    val text: String,
    val options: List<String>
)

data class PromptResult(
    val prompt: String,
    val summary: String,
    val parameters: String
)

sealed interface ScreenState {
    data object Idea : ScreenState
    data class Questions(
        val items: List<ClarifyingQuestion>,
        val index: Int = 0,
        val answers: Map<String, String> = emptyMap()
    ) : ScreenState
    data class Result(val value: PromptResult) : ScreenState
}

data class PromptUiState(
    val idea: String = "",
    val answer: String = "",
    val screen: ScreenState = ScreenState.Idea,
    val loading: Boolean = false,
    val error: String? = null
)
