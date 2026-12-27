package com.example.core

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiState<out T> {
    data object Idle : AiState<Nothing>
    data object Loading : AiState<Nothing>
    data class Streaming(val partialText: String) : AiState<Nothing>
    data class Success<T>(val data: T) : AiState<T>
    data class Error(val message: String) : AiState<Nothing>
}
