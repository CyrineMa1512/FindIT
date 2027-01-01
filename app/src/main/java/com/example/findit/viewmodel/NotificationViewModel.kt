package com.example.findit.viewmodel

import androidx.lifecycle.ViewModel
import com.example.findit.data.model.Notification
import com.example.findit.data.repository.NotificationRepository
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class NotificationUiState(
    val isLoading: Boolean = true,
    val notifications: List<Notification> = emptyList(),
    val updatingNotificationIds: Set<String> = emptySet(),
    val isMarkingAllAsRead: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class NotificationViewModel(
    private val notificationRepository: NotificationRepository = NotificationRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationUiState())
    val uiState: StateFlow<NotificationUiState> = _uiState.asStateFlow()

    private var listenerRegistration: ListenerRegistration? = null
    private val lock = Any()

    init {
        startObservingNotifications()
    }

    fun startObservingNotifications() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        listenerRegistration?.remove()
        listenerRegistration = notificationRepository.observeNotifications { list, error ->
            if (error != null) {
                _uiState.update { it.copy(isLoading = false, errorMessage = error) }
            } else {
                val unreadCount = list.count { !it.isRead }
                _uiState.update { current ->
                    current.copy(
                        isLoading = false,
                        notifications = list,
                        errorMessage = null,
                        successMessage = if (unreadCount == 0) null else current.successMessage
                    )
                }
            }
        }
    }

    fun markAsRead(notificationId: String) {
        val shouldProceed = synchronized(lock) {
            if (_uiState.value.updatingNotificationIds.contains(notificationId)) {
                false
            } else {
                _uiState.update { it.copy(updatingNotificationIds = it.updatingNotificationIds + notificationId) }
                true
            }
        }

        if (!shouldProceed) return

        notificationRepository.markAsRead(notificationId) { success, error ->
            _uiState.update { it.copy(updatingNotificationIds = it.updatingNotificationIds - notificationId) }
            if (!success && error != null) {
                _uiState.update { it.copy(errorMessage = error) }
            }
        }
    }

    fun markAllAsRead() {
        val shouldProceed = synchronized(lock) {
            if (_uiState.value.isMarkingAllAsRead) {
                false
            } else {
                _uiState.update { it.copy(isMarkingAllAsRead = true, errorMessage = null, successMessage = null) }
                true
            }
        }

        if (!shouldProceed) return

        notificationRepository.markAllAsRead { success, error ->
            _uiState.update { it.copy(isMarkingAllAsRead = false) }
            if (success) {
                _uiState.update { it.copy(successMessage = "Toutes les notifications ont été marquées comme lues") }
            } else if (error != null) {
                _uiState.update { it.copy(errorMessage = error) }
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        listenerRegistration?.remove()
        listenerRegistration = null
    }
}
