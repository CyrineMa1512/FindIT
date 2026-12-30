package com.example.findit.viewmodel

import androidx.lifecycle.ViewModel
import com.example.findit.data.model.User
import com.example.findit.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ReporterContactUiState(
    val isLoading: Boolean = false,
    val reporterUser: User? = null,
    val errorMessage: String? = null
)

class ReporterContactViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReporterContactUiState())
    val uiState: StateFlow<ReporterContactUiState> = _uiState.asStateFlow()

    private var currentRequestGeneration: Long = 0

    fun loadReporterProfile(userId: String) {
        val generation = ++currentRequestGeneration

        if (userId.isBlank()) {
            _uiState.update { ReporterContactUiState(isLoading = false, errorMessage = "Identifiant de reporter invalide.") }
            return
        }

        _uiState.update { ReporterContactUiState(isLoading = true, reporterUser = null, errorMessage = null) }

        authRepository.fetchPublicProfile(userId) { user, error ->
            if (currentRequestGeneration != generation) return@fetchPublicProfile

            if (user != null) {
                _uiState.update { ReporterContactUiState(isLoading = false, reporterUser = user, errorMessage = null) }
            } else {
                _uiState.update {
                    ReporterContactUiState(
                        isLoading = false,
                        reporterUser = null,
                        errorMessage = error ?: "Impossible de charger le profil du reporter."
                    )
                }
            }
        }
    }

    fun clearState() {
        currentRequestGeneration++
        _uiState.update { ReporterContactUiState() }
    }
}
