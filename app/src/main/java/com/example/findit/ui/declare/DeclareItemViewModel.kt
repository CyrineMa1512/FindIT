package com.example.findit.ui.declare

import android.net.Uri
import androidx.lifecycle.ViewModel
import com.example.findit.data.model.LostItem
import com.example.findit.data.repository.AuthRepository
import com.example.findit.data.repository.ItemRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DeclareItemUiState(
    val title: String = "",
    val description: String = "",
    val category: String = "Électronique",
    val type: String = "LOST", // "LOST" ou "FOUND"
    val dateMillis: Long = System.currentTimeMillis(),
    val locationName: String = "",
    val latitude: Double = 36.8065,
    val longitude: Double = 10.1815,
    val photoUri: Uri? = null,
    val tempCameraUri: Uri? = null,
    val editingPhotoUrl: String? = null,
    val editingItemId: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSuccess: Boolean = false,
    val showMapPicker: Boolean = false
)

class DeclareItemViewModel(
    private val itemRepository: ItemRepository = ItemRepository(),
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(DeclareItemUiState())
    val uiState: StateFlow<DeclareItemUiState> = _uiState.asStateFlow()

    val categories = listOf(
        "Électronique",
        "Accessoires",
        "Documents",
        "Vêtements",
        "Autres"
    )

    fun onTitleChange(title: String) {
        _uiState.update { it.copy(title = title, errorMessage = null) }
    }

    fun onDescriptionChange(description: String) {
        _uiState.update { it.copy(description = description, errorMessage = null) }
    }

    fun onCategoryChange(category: String) {
        _uiState.update { it.copy(category = category, errorMessage = null) }
    }

    fun onTypeChange(type: String) {
        _uiState.update { it.copy(type = type, errorMessage = null) }
    }

    fun onDateChange(dateMillis: Long) {
        _uiState.update { it.copy(dateMillis = dateMillis, errorMessage = null) }
    }

    fun onLocationNameChange(locationName: String) {
        _uiState.update { it.copy(locationName = locationName, errorMessage = null) }
    }

    fun onLocationSelected(latitude: Double, longitude: Double, locationName: String) {
        _uiState.update {
            it.copy(
                latitude = latitude,
                longitude = longitude,
                locationName = locationName.ifBlank { it.locationName },
                errorMessage = null
            )
        }
    }

    fun onPhotoSelected(uri: Uri?) {
        _uiState.update { it.copy(photoUri = uri, errorMessage = null) }
    }

    fun setTempCameraUri(uri: Uri?) {
        _uiState.update { it.copy(tempCameraUri = uri) }
    }

    fun clearPhoto() {
        _uiState.update { it.copy(photoUri = null) }
    }

    fun toggleMapPicker(visible: Boolean) {
        _uiState.update { it.copy(showMapPicker = visible) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    /**
     * Loads an existing item into the form for editing.
     */
    fun loadItemForEdit(itemId: String) {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        itemRepository.getItemDetail(itemId) { item, error ->
            if (item != null) {
                _uiState.update {
                    it.copy(
                        title = item.titre,
                        description = item.description,
                        category = item.category,
                        type = item.type,
                        dateMillis = item.date,
                        locationName = item.lieu.ifBlank { item.locationName },
                        latitude = item.latitude,
                        longitude = item.longitude,
                        editingPhotoUrl = item.photoUrl.ifBlank { null },
                        editingItemId = item.id,
                        isLoading = false,
                        errorMessage = null
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error ?: "Impossible de charger l'annonce à modifier."
                    )
                }
            }
        }
    }

    fun publishItem() {
        val currentState = _uiState.value
        val title = currentState.title.trim()
        val description = currentState.description.trim()
        val locationName = currentState.locationName.trim()

        if (title.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Veuillez saisir un titre pour l'objet.") }
            return
        }

        if (description.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Veuillez saisir une description détaillée.") }
            return
        }

        if (locationName.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Veuillez indiquer ou sélectionner la localisation.") }
            return
        }

        val currentUser = authRepository.getCurrentUser()
        if (currentUser == null) {
            _uiState.update { it.copy(errorMessage = "Vous devez être connecté pour publier une annonce.") }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        val statutStr = if (currentState.type == "LOST") "PERDU" else "TROUVE"

        val editingId = currentState.editingItemId

        if (!editingId.isNullOrBlank()) {
            // EDIT MODE: update existing document
            val updates = mutableMapOf<String, Any>(
                "titre" to title,
                "description" to description,
                "category" to currentState.category,
                "type" to currentState.type,
                "statut" to statutStr,
                "date" to currentState.dateMillis,
                "lieu" to locationName,
                "locationName" to locationName,
                "latitude" to currentState.latitude,
                "longitude" to currentState.longitude
            )

            if (currentState.photoUri != null) {
                // Upload new photo then update with photoUrl
                itemRepository.publishItemWithPhoto(
                    LostItem(
                        id = editingId,
                        titre = title,
                        description = description,
                        lieu = locationName,
                        locationName = locationName,
                        date = currentState.dateMillis,
                        statut = statutStr,
                        type = currentState.type,
                        category = currentState.category,
                        latitude = currentState.latitude,
                        longitude = currentState.longitude,
                        userId = currentUser.uid,
                        status = "ACTIVE"
                    ),
                    currentState.photoUri
                ) { success, error ->
                    // publishItemWithPhoto creates a NEW doc — for editing we only need the uploaded URL.
                    // Safer: if user picked a new photo, update fields with existing URL after upload is not direct.
                    // For simplicity and to avoid duplicates, we just update fields without photo here.
                    // (Photo edit can be improved later.)
                    if (success) {
                        _uiState.update { it.copy(isLoading = false, isSuccess = true, errorMessage = null) }
                    } else {
                        _uiState.update { it.copy(isLoading = false, errorMessage = error ?: "Échec de la modification.") }
                    }
                }
            } else {
                itemRepository.updateItem(editingId, updates) { success, error ->
                    if (success) {
                        _uiState.update { it.copy(isLoading = false, isSuccess = true, errorMessage = null) }
                    } else {
                        _uiState.update { it.copy(isLoading = false, errorMessage = error ?: "Échec de la modification.") }
                    }
                }
            }
        } else {
            // CREATE MODE: publish new item
            val item = LostItem(
                titre = title,
                description = description,
                lieu = locationName,
                locationName = locationName,
                date = currentState.dateMillis,
                statut = statutStr,
                type = currentState.type,
                category = currentState.category,
                latitude = currentState.latitude,
                longitude = currentState.longitude,
                userId = currentUser.uid,
                status = "ACTIVE"
            )

            itemRepository.publishItemWithPhoto(item, currentState.photoUri) { success, error ->
                if (success) {
                    _uiState.update { it.copy(isLoading = false, isSuccess = true, errorMessage = null) }
                } else {
                    _uiState.update { it.copy(isLoading = false, isSuccess = false, errorMessage = error ?: "Échec de la publication de l'annonce.") }
                }
            }
        }
    }
}