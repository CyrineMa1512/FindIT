package com.example.findit.viewmodel

import android.util.Patterns
import androidx.lifecycle.ViewModel
import com.example.findit.data.model.User
import com.example.findit.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val isPasswordVisible: Boolean = false,
    val isConfirmPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val isProfileLoading: Boolean = false,
    val isPhoneUpdating: Boolean = false,
    val loadingUid: String? = null,
    val requestGeneration: Long = 0,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val isAuthSuccess: Boolean = false,
    val isProfileValid: Boolean = false,
    val isSessionInvalid: Boolean = false,
    val isTemporaryError: Boolean = false,
    val currentUser: User? = null,
    val showForgotPasswordDialog: Boolean = false,
    val resetPasswordEmail: String = ""
)

class AuthViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    // Request generation/token tracker for stale callback protection
    private var currentRequestGeneration: Long = 0
    private var phoneUpdateGeneration: Long = 0

    // Pending callbacks mapped by Pair(UID, Generation) to safely share results of in-flight requests per generation
    private val pendingCallbacks = mutableMapOf<Pair<String, Long>, MutableList<(User?, String?, Boolean) -> Unit>>()

    init {
        loadCurrentUserProfile()
    }

    fun onEmailChange(email: String) {
        _uiState.update { it.copy(email = email, errorMessage = null) }
    }

    fun onPasswordChange(password: String) {
        _uiState.update { it.copy(password = password, errorMessage = null) }
    }

    fun onConfirmPasswordChange(confirmPassword: String) {
        _uiState.update { it.copy(confirmPassword = confirmPassword, errorMessage = null) }
    }

    fun onFirstNameChange(firstName: String) {
        _uiState.update { it.copy(firstName = firstName, errorMessage = null) }
    }

    fun onLastNameChange(lastName: String) {
        _uiState.update { it.copy(lastName = lastName, errorMessage = null) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun toggleConfirmPasswordVisibility() {
        _uiState.update { it.copy(isConfirmPasswordVisible = !it.isConfirmPasswordVisible) }
    }

    fun onResetPasswordEmailChange(email: String) {
        _uiState.update { it.copy(resetPasswordEmail = email, errorMessage = null) }
    }

    fun setForgotPasswordDialogVisible(visible: Boolean) {
        _uiState.update {
            it.copy(
                showForgotPasswordDialog = visible,
                resetPasswordEmail = if (visible) it.email else "",
                errorMessage = null
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearSuccessMessage() {
        _uiState.update { it.copy(successMessage = null) }
    }

    private fun invalidatePhoneUpdate() {
        phoneUpdateGeneration++
        _uiState.update { it.copy(isPhoneUpdating = false) }
    }

    fun resetAuthState() {
        currentRequestGeneration++
        invalidatePhoneUpdate()
        pendingCallbacks.clear()
        _uiState.value = AuthUiState(
            isSessionInvalid = _uiState.value.isSessionInvalid,
            isPhoneUpdating = false
        )
    }

    fun isUserLoggedIn(): Boolean {
        return authRepository.getCurrentUser() != null
    }

    /**
     * Updates the authenticated student's phone number in Firestore with strict session, UID, and role validation.
     */
    fun updatePhoneNumber(phone: String, onSuccess: () -> Unit = {}) {
        val currentUser = authRepository.getCurrentUser()
        if (currentUser == null) {
            _uiState.update { it.copy(errorMessage = "Utilisateur non connecté.") }
            return
        }

        val profile = _uiState.value.currentUser
        if (profile == null || !_uiState.value.isProfileValid || profile.uid != currentUser.uid || !User.isValidRole(profile.role)) {
            _uiState.update { it.copy(errorMessage = "Profil utilisateur invalide ou non synchronisé.") }
            return
        }

        // Prevent duplicate concurrent requests using dedicated isPhoneUpdating state
        if (_uiState.value.isPhoneUpdating) {
            return
        }

        val requestedUid = profile.uid
        val generation = ++phoneUpdateGeneration

        _uiState.update { it.copy(isPhoneUpdating = true, errorMessage = null, successMessage = null) }

        authRepository.updatePhoneNumber(requestedUid, phone) { success, error ->
            // Stale callback & UID validation checks
            if (phoneUpdateGeneration == generation) {
                val activeUser = authRepository.getCurrentUser()
                val cachedProfile = _uiState.value.currentUser

                val isProfileValidAndMatching = cachedProfile != null &&
                        _uiState.value.isProfileValid &&
                        activeUser != null &&
                        activeUser.uid == requestedUid &&
                        cachedProfile.uid == requestedUid &&
                        User.isValidRole(cachedProfile.role)

                if (!isProfileValidAndMatching) {
                    invalidatePhoneUpdate()
                    _uiState.update { it.copy(errorMessage = "Session expirée, UID modifié ou profil invalide.") }
                } else if (success) {
                    val updatedUser = cachedProfile.copy(phone = phone.trim())
                    _uiState.update {
                        it.copy(
                            isPhoneUpdating = false,
                            currentUser = updatedUser,
                            successMessage = "Numéro de téléphone mis à jour avec succès !"
                        )
                    }
                    onSuccess()
                } else {
                    _uiState.update {
                        it.copy(
                            isPhoneUpdating = false,
                            errorMessage = error ?: "Échec de la mise à jour du numéro de téléphone."
                        )
                    }
                }
            }
        }
    }

    /**
     * Centralized profile fetch method with request generation tokens, UID consistency checks,
     * duplicate request prevention, result sharing per generation, and temporary vs permanent error handling.
     */
    private fun executeProfileFetch(
        requestedUid: String,
        onSuccess: (User) -> Unit,
        onError: (String?, Boolean) -> Unit
    ) {
        val currentFirebaseUserUid = authRepository.getCurrentUser()?.uid
        if (currentFirebaseUserUid == null || currentFirebaseUserUid != requestedUid) {
            val gen = _uiState.value.requestGeneration
            val loadingU = _uiState.value.loadingUid
            if (loadingU != null && _uiState.value.isProfileLoading) {
                pendingCallbacks.remove(Pair(loadingU, gen))
                currentRequestGeneration++
                if (_uiState.value.requestGeneration == gen && _uiState.value.loadingUid == loadingU) {
                    _uiState.update { it.copy(isProfileLoading = false, loadingUid = null) }
                }
            }
            invalidatePhoneUpdate() // Added missing phone invalidation for initial null/mismatch
            onError("Utilisateur non authentifié ou UID incohérent.", false)
            return
        }

        // Ensure UID changes are detected before returning a cached valid profile
        if (_uiState.value.currentUser != null && _uiState.value.currentUser?.uid != requestedUid) {
            val oldUid = _uiState.value.currentUser?.uid
            val gen = _uiState.value.requestGeneration
            if (oldUid != null) {
                pendingCallbacks.remove(Pair(oldUid, gen))
            }
            currentRequestGeneration++
            invalidatePhoneUpdate() // Added missing phone invalidation for cached profile UID change
            _uiState.update { it.copy(currentUser = null, isProfileValid = false) }
        }

        // If profile is already valid for this exact UID, invoke success immediately
        if (_uiState.value.currentUser?.uid == requestedUid && _uiState.value.isProfileValid && _uiState.value.currentUser != null) {
            onSuccess(_uiState.value.currentUser!!)
            return
        }

        val activeLoadingUid = _uiState.value.loadingUid
        val activeGeneration = _uiState.value.requestGeneration

        // If already loading for this exact UID, share the existing in-flight request under the active generation
        if (_uiState.value.isProfileLoading && activeLoadingUid == requestedUid) {
            pendingCallbacks.getOrPut(Pair(requestedUid, activeGeneration)) { mutableListOf() }.add { user, error, isTemp ->
                if (user != null && User.isValidRole(user.role)) {
                    onSuccess(user)
                } else {
                    onError(error, isTemp)
                }
            }
            return
        }

        // If active loading UID differs from requestedUid, invalidate the old active request using its exact UID and generation
        if (activeLoadingUid != null && activeLoadingUid != requestedUid && _uiState.value.isProfileLoading) {
            pendingCallbacks.remove(Pair(activeLoadingUid, activeGeneration))
            currentRequestGeneration++
            _uiState.update { it.copy(isProfileLoading = false, loadingUid = null) }
        }

        // Start new request with clean state and new generation token
        val generation = ++currentRequestGeneration
        pendingCallbacks.remove(Pair(requestedUid, generation))

        _uiState.update {
            it.copy(
                isProfileLoading = true,
                loadingUid = requestedUid,
                requestGeneration = generation,
                errorMessage = null,
                isSessionInvalid = false,
                isTemporaryError = false
            )
        }

        authRepository.fetchUserProfile(requestedUid) { user, error, isTemporaryNetworkError ->
            // Stale callback cleanup: if generation is obsolete, clean up only callbacks for this exact generation
            if (currentRequestGeneration != generation) {
                pendingCallbacks.remove(Pair(requestedUid, generation))
                return@fetchUserProfile
            }

            val activeUid = authRepository.getCurrentUser()?.uid
            if (activeUid == null || activeUid != requestedUid) {
                currentRequestGeneration++
                pendingCallbacks.remove(Pair(requestedUid, generation))
                invalidatePhoneUpdate() // Added missing phone invalidation when callback activeUid no longer matches
                if (_uiState.value.requestGeneration == generation) {
                    _uiState.update { it.copy(isProfileLoading = false, loadingUid = null) }
                }
                return@fetchUserProfile
            }

            // Extract and remove pending callbacks strictly belonging to this generation
            val callbacks = pendingCallbacks.remove(Pair(requestedUid, generation))?.toList() ?: emptyList()

            if (user != null && User.isValidRole(user.role)) {
                onSuccess(user)
                callbacks.forEach { cb ->
                    try {
                        cb(user, null, false)
                    } catch (_: Exception) {}
                }
            } else {
                onError(error, isTemporaryNetworkError)
                callbacks.forEach { cb ->
                    try {
                        cb(null, error, isTemporaryNetworkError)
                    } catch (_: Exception) {}
                }
            }
        }
    }

    /**
     * Centralized startup/refresh profile loading path.
     */
    fun loadCurrentUserProfile() {
        val firebaseUser = authRepository.getCurrentUser()
        if (firebaseUser == null) {
            invalidatePhoneUpdate()
            _uiState.update {
                it.copy(
                    isProfileLoading = false,
                    isProfileValid = false,
                    currentUser = null,
                    isSessionInvalid = true,
                    isTemporaryError = false
                )
            }
            return
        }

        val requestedUid = firebaseUser.uid
        executeProfileFetch(
            requestedUid = requestedUid,
            onSuccess = { user ->
                _uiState.update {
                    it.copy(
                        isProfileLoading = false,
                        loadingUid = null,
                        isAuthSuccess = true,
                        isProfileValid = true,
                        currentUser = user,
                        errorMessage = null,
                        isSessionInvalid = false,
                        isTemporaryError = false
                    )
                }
            },
            onError = { error, isTemporaryNetworkError ->
                if (isTemporaryNetworkError) {
                    _uiState.update {
                        it.copy(
                            isProfileLoading = false,
                            loadingUid = null,
                            isTemporaryError = true,
                            isSessionInvalid = false,
                            errorMessage = error ?: "Erreur de connexion temporaire."
                        )
                    }
                } else {
                    authRepository.signOut()
                    invalidatePhoneUpdate()
                    _uiState.update {
                        it.copy(
                            isProfileLoading = false,
                            loadingUid = null,
                            isAuthSuccess = false,
                            isProfileValid = false,
                            currentUser = null,
                            isSessionInvalid = true,
                            isTemporaryError = false,
                            errorMessage = error ?: "Profil utilisateur invalide ou non autorisé."
                        )
                    }
                }
            }
        )
    }

    /**
     * Verifies existing Firebase session and loads/validates Firestore profile at startup.
     */
    fun checkExistingSessionAndLoadProfile(onValidSession: () -> Unit) {
        val firebaseUser = authRepository.getCurrentUser()
        if (firebaseUser == null) {
            invalidatePhoneUpdate()
            _uiState.update {
                it.copy(
                    isProfileLoading = false,
                    isProfileValid = false,
                    currentUser = null,
                    isSessionInvalid = true,
                    isTemporaryError = false
                )
            }
            return
        }

        val requestedUid = firebaseUser.uid
        executeProfileFetch(
            requestedUid = requestedUid,
            onSuccess = { user ->
                _uiState.update {
                    it.copy(
                        isProfileLoading = false,
                        loadingUid = null,
                        isAuthSuccess = true,
                        isProfileValid = true,
                        currentUser = user,
                        errorMessage = null,
                        isSessionInvalid = false,
                        isTemporaryError = false
                    )
                }
                onValidSession()
            },
            onError = { error, isTemporaryNetworkError ->
                if (isTemporaryNetworkError) {
                    _uiState.update {
                        it.copy(
                            isProfileLoading = false,
                            loadingUid = null,
                            isTemporaryError = true,
                            isSessionInvalid = false,
                            errorMessage = error ?: "Erreur de connexion temporaire."
                        )
                    }
                } else {
                    authRepository.signOut()
                    invalidatePhoneUpdate()
                    _uiState.update {
                        it.copy(
                            isProfileLoading = false,
                            loadingUid = null,
                            isAuthSuccess = false,
                            isProfileValid = false,
                            currentUser = null,
                            isSessionInvalid = true,
                            isTemporaryError = false,
                            errorMessage = error ?: "Profil utilisateur invalide ou non autorisé."
                        )
                    }
                }
            }
        )
    }

    fun login() {
        val email = _uiState.value.email.trim()
        val password = _uiState.value.password

        if (email.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Veuillez saisir votre adresse e-mail.") }
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _uiState.update { it.copy(errorMessage = "Adresse e-mail invalide.") }
            return
        }

        if (password.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Veuillez saisir votre mot de passe.") }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        authRepository.signIn(email, password) { success, error ->
            if (success) {
                val firebaseUser = authRepository.getCurrentUser()
                if (firebaseUser != null) {
                    val requestedUid = firebaseUser.uid
                    _uiState.update { it.copy(isLoading = false) }
                    executeProfileFetch(
                        requestedUid = requestedUid,
                        onSuccess = { user ->
                            _uiState.update {
                                it.copy(
                                    isProfileLoading = false,
                                    loadingUid = null,
                                    isAuthSuccess = true,
                                    isProfileValid = true,
                                    currentUser = user,
                                    errorMessage = null,
                                    isSessionInvalid = false,
                                    isTemporaryError = false
                                )
                            }
                        },
                        onError = { profileError, isTemporaryError ->
                            if (isTemporaryError) {
                                _uiState.update {
                                    it.copy(
                                        isProfileLoading = false,
                                        loadingUid = null,
                                        isTemporaryError = true,
                                        isSessionInvalid = false,
                                        errorMessage = profileError ?: "Erreur de connexion temporaire."
                                    )
                                }
                            } else {
                                authRepository.signOut()
                                invalidatePhoneUpdate()
                                _uiState.update {
                                    it.copy(
                                        isProfileLoading = false,
                                        loadingUid = null,
                                        isAuthSuccess = false,
                                        isProfileValid = false,
                                        currentUser = null,
                                        isSessionInvalid = true,
                                        isTemporaryError = false,
                                        errorMessage = profileError ?: "Profil utilisateur invalide ou non autorisé."
                                    )
                                }
                            }
                        }
                    )
                } else {
                    authRepository.signOut()
                    invalidatePhoneUpdate()
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isAuthSuccess = false,
                            isProfileValid = false,
                            currentUser = null,
                            isSessionInvalid = true,
                            isTemporaryError = false,
                            errorMessage = "Utilisateur Firebase introuvable après connexion."
                        )
                    }
                }
            } else {
                invalidatePhoneUpdate() // Added missing phone invalidation for sign-in failure branch
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isAuthSuccess = false,
                        isProfileValid = false,
                        currentUser = null,
                        isSessionInvalid = false,
                        isTemporaryError = false,
                        errorMessage = error ?: "Échec de la connexion. Vérifiez vos identifiants."
                    )
                }
            }
        }
    }

    fun register() {
        val firstName = _uiState.value.firstName.trim()
        val lastName = _uiState.value.lastName.trim()
        val email = _uiState.value.email.trim()
        val password = _uiState.value.password
        val confirmPassword = _uiState.value.confirmPassword

        if (firstName.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Veuillez saisir votre prénom.") }
            return
        }

        if (lastName.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Veuillez saisir votre nom.") }
            return
        }

        if (email.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Veuillez saisir votre adresse e-mail.") }
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _uiState.update { it.copy(errorMessage = "Adresse e-mail invalide.") }
            return
        }

        if (password.length < 6) {
            _uiState.update { it.copy(errorMessage = "Le mot de passe doit contenir au moins 6 caractères.") }
            return
        }

        if (password != confirmPassword) {
            _uiState.update { it.copy(errorMessage = "Les mots de passe ne correspondent pas.") }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        authRepository.signUp(
            firstName = firstName,
            lastName = lastName,
            email = email,
            password = password,
            role = User.ROLE_ETUDIANT
        ) { success, error ->
            if (success) {
                val firebaseUser = authRepository.getCurrentUser()
                if (firebaseUser != null) {
                    val requestedUid = firebaseUser.uid
                    _uiState.update { it.copy(isLoading = false) }
                    executeProfileFetch(
                        requestedUid = requestedUid,
                        onSuccess = { user ->
                            _uiState.update {
                                it.copy(
                                    isProfileLoading = false,
                                    loadingUid = null,
                                    isAuthSuccess = true,
                                    isProfileValid = true,
                                    currentUser = user,
                                    errorMessage = null,
                                    successMessage = "Compte créé avec succès!",
                                    isSessionInvalid = false,
                                    isTemporaryError = false
                                )
                            }
                        },
                        onError = { profileError, isTemporaryError ->
                            if (isTemporaryError) {
                                _uiState.update {
                                    it.copy(
                                        isProfileLoading = false,
                                        loadingUid = null,
                                        isTemporaryError = true,
                                        isSessionInvalid = false,
                                        errorMessage = profileError ?: "Erreur de connexion temporaire."
                                    )
                                }
                            } else {
                                authRepository.signOut()
                                invalidatePhoneUpdate()
                                _uiState.update {
                                    it.copy(
                                        isProfileLoading = false,
                                        loadingUid = null,
                                        isAuthSuccess = false,
                                        isProfileValid = false,
                                        currentUser = null,
                                        isSessionInvalid = true,
                                        isTemporaryError = false,
                                        errorMessage = profileError ?: "Profil utilisateur invalide ou non autorisé."
                                    )
                                }
                            }
                        }
                    )
                } else {
                    authRepository.signOut()
                    invalidatePhoneUpdate()
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isAuthSuccess = false,
                            isProfileValid = false,
                            currentUser = null,
                            isSessionInvalid = true,
                            isTemporaryError = false,
                            errorMessage = "Erreur lors de la création du compte."
                        )
                    }
                }
            } else {
                invalidatePhoneUpdate() // Added missing phone invalidation for sign-up failure branch
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isAuthSuccess = false,
                        isProfileValid = false,
                        currentUser = null,
                        isSessionInvalid = false,
                        isTemporaryError = false,
                        errorMessage = error ?: "Échec de la création du compte."
                    )
                }
            }
        }
    }

    fun sendPasswordReset() {
        val resetEmail = _uiState.value.resetPasswordEmail.trim()
        if (resetEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(resetEmail).matches()) {
            _uiState.update { it.copy(errorMessage = "Veuillez saisir une adresse e-mail valide.") }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        authRepository.sendPasswordResetEmail(resetEmail) { success, error ->
            if (success) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        showForgotPasswordDialog = false,
                        successMessage = "E-mail de réinitialisation envoyé à $resetEmail",
                        errorMessage = null
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error ?: "Impossible d'envoyer l'e-mail de réinitialisation."
                    )
                }
            }
        }
    }

    fun logout() {
        authRepository.signOut()
        resetAuthState()
        _uiState.update { it.copy(isSessionInvalid = true) }
    }
}
