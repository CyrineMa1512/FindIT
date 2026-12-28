package com.example.findit.ui.claims

import androidx.lifecycle.ViewModel
import com.example.findit.data.model.Claim
import com.example.findit.data.model.LostItem
import com.example.findit.data.repository.ClaimRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ClaimUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class ClaimViewModel(
    private val claimRepository: ClaimRepository = ClaimRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ClaimUiState())
    val uiState: StateFlow<ClaimUiState> = _uiState.asStateFlow()

    fun submitClaim(
        item: LostItem,
        claimantName: String,
        claimantEmail: String,
        message: String,
        onSuccess: () -> Unit
    ) {
        if (message.isBlank()) {
            _uiState.value = ClaimUiState(errorMessage = "Veuillez expliquer pourquoi cet objet est le vôtre.")
            return
        }
        _uiState.value = ClaimUiState(isLoading = true)

        val claim = Claim(
            itemId = item.id,
            itemTitle = item.titre,
            itemImageUrl = item.photoUrl,
            ownerId = item.userId,
            claimantName = claimantName,
            claimantEmail = claimantEmail,
            message = message.trim()
        )

        claimRepository.createClaim(claim) { success, error, _ ->
            if (success) {
                _uiState.value = ClaimUiState(successMessage = "Réclamation envoyée !")
                onSuccess()
            } else {
                _uiState.value = ClaimUiState(errorMessage = error ?: "Erreur lors de l'envoi")
            }
        }
    }

    fun approveClaim(claim: Claim, onDone: () -> Unit = {}) {
        claimRepository.approveClaim(claim) { success, error ->
            if (success) onDone() else _uiState.value = ClaimUiState(errorMessage = error)
        }
    }

    fun rejectClaim(claim: Claim, onDone: () -> Unit = {}) {
        claimRepository.rejectClaim(claim) { success, error ->
            if (success) onDone() else _uiState.value = ClaimUiState(errorMessage = error)
        }
    }

    fun clearMessages() {
        _uiState.value = ClaimUiState()
    }
}