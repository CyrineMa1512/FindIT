package com.example.findit.data.repository

import android.net.Uri
import android.util.Log
import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.ErrorInfo
import com.cloudinary.android.callback.UploadCallback
import com.example.findit.data.model.LostItem
import com.example.findit.data.remote.FirebaseRefs
import com.google.firebase.auth.FirebaseAuth

class ItemRepository {
    private val itemsCollection = FirebaseRefs.firestore.collection(FirebaseRefs.ITEMS_COLLECTION)
    private val auth = FirebaseAuth.getInstance()

    fun getItems(onResult: (List<LostItem>, String?) -> Unit) {
        itemsCollection.get()
            .addOnSuccessListener { result ->
                val items = mutableListOf<LostItem>()
                for (doc in result) {
                    val item = doc.toObject(LostItem::class.java).copy(id = doc.id)
                    items.add(item)
                }
                onResult(items, null)
            }
            .addOnFailureListener { e -> onResult(emptyList(), e.localizedMessage) }
    }

    fun addItem(item: LostItem, onResult: (Boolean, String?) -> Unit) {
        val resolvedUserId = item.userId.ifBlank { auth.currentUser?.uid ?: "" }
        if (resolvedUserId.isBlank()) {
            onResult(false, "Utilisateur non connecté")
            return
        }

        val docRef = itemsCollection.document()
        val itemWithIdAndUser = item.copy(id = docRef.id, userId = resolvedUserId)
        docRef.set(itemWithIdAndUser)
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
    }

    fun getItemDetail(itemId: String, onResult: (LostItem?, String?) -> Unit) {
        itemsCollection.document(itemId).get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val item = doc.toObject(LostItem::class.java)?.copy(id = doc.id)
                    onResult(item, null)
                } else {
                    onResult(null, "Objet introuvable")
                }
            }
            .addOnFailureListener { e -> onResult(null, e.localizedMessage) }
    }

    fun deleteItem(itemId: String, onResult: (Boolean, String?) -> Unit) {
        itemsCollection.document(itemId).delete()
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
    }

    fun updateItem(itemId: String, updatedFields: Map<String, Any>, onResult: (Boolean, String?) -> Unit) {
        itemsCollection.document(itemId).update(updatedFields)
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
    }

    /**
     * Publie une annonce avec photo envoyée vers Cloudinary (unsigned upload preset: findit_unsigned).
     */
    fun publishItemWithPhoto(
        item: LostItem,
        imageUri: Uri?,
        onResult: (Boolean, String?) -> Unit
    ) {
        val resolvedUserId = item.userId.ifBlank { auth.currentUser?.uid ?: "" }
        if (resolvedUserId.isBlank()) {
            onResult(false, "Utilisateur non connecté")
            return
        }
        val validatedItem = item.copy(userId = resolvedUserId)

        if (imageUri == null) {
            addItem(validatedItem, onResult)
            return
        }

        Log.d("ItemRepository", "=== CLOUDINARY UPLOAD START ===")
        Log.d("ItemRepository", "URI: $imageUri")

        try {
            MediaManager.get().upload(imageUri)
                .unsigned("findit_unsigned")
                .callback(object : UploadCallback {
                    override fun onStart(requestId: String) {
                        Log.d("ItemRepository", "Cloudinary upload started: $requestId")
                    }

                    override fun onProgress(requestId: String, bytes: Long, totalBytes: Long) {
                        // Progression optionnelle
                    }

                    override fun onSuccess(requestId: String, resultData: Map<*, *>) {
                        val secureUrl = resultData["secure_url"] as? String
                        Log.d("ItemRepository", "Cloudinary upload success: secure_url = $secureUrl")

                        if (!secureUrl.isNullOrBlank()) {
                            val updatedItem = validatedItem.copy(photoUrl = secureUrl)
                            val docRef = itemsCollection.document()
                            val finalItem = updatedItem.copy(id = docRef.id)

                            docRef.set(finalItem)
                                .addOnSuccessListener {
                                    Log.d("ItemRepository", "Firestore save success with id ${docRef.id}")
                                    onResult(true, null)
                                }
                                .addOnFailureListener { e ->
                                    Log.e("ItemRepository", "Firestore save failure: ${e.localizedMessage}", e)
                                    onResult(false, "Échec de l'enregistrement de l'annonce: ${e.localizedMessage}")
                                }
                        } else {
                            onResult(false, "Échec: URL sécurisée Cloudinary introuvable.")
                        }
                    }

                    override fun onError(requestId: String, error: ErrorInfo) {
                        Log.e("ItemRepository", "Cloudinary upload error [code ${error.code}]: ${error.description}")
                        onResult(false, "Échec d'envoi de la photo sur Cloudinary: ${error.description}")
                    }

                    override fun onReschedule(requestId: String, error: ErrorInfo) {
                        Log.w("ItemRepository", "Cloudinary upload rescheduled: ${error.description}")
                        onResult(false, "Envoi de la photo reporté: ${error.description}")
                    }
                })
                .dispatch()
        } catch (e: Exception) {
            Log.e("ItemRepository", "Exception initializing Cloudinary upload", e)
            onResult(false, "Erreur Cloudinary: ${e.localizedMessage}")
        }
    }
}
