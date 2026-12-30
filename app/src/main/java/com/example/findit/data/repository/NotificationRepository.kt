package com.example.findit.data.repository

import com.example.findit.data.model.Notification
import com.example.findit.data.remote.FirebaseRefs
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

class NotificationRepository {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseRefs.firestore

    /**
     * NON-BLOCKING LIFECYCLE CONTRACT:
     * 1. Lifecycle States: ACTIVE -> STOPPING. Once STOPPING begins, no new callbacks are admitted.
     * 2. Atomic Admission: Callback admission and transitioning to STOPPING are strictly coordinated via ReentrantLock.
     * 3. Non-Blocking Cleanup: `remove()` atomically transitions to STOPPING, unregisters listeners outside the lock,
     *    and returns immediately without blocking or waiting for in-flight callbacks.
     * 4. Execution & Decrement: `onResult()` runs outside the lock. Every admitted callback increments `activeCallbacks`
     *    on admission and decrements it exactly once in a `finally` block.
     * 5. Registration Race Protection: If `remove()` / `cleanup()` is invoked before or during `addSnapshotListener`,
     *    the resulting listener registration is inspected and immediately detached.
     * 6. Impossibility & Non-Blocking Guarantee: `remove()` never blocks on active callbacks, eliminating any potential
     *    for re-entrant or cross-thread deadlocks.
     */
    fun observeNotifications(onResult: (List<Notification>, String?) -> Unit): ListenerRegistration? {
        val currentUid = auth.currentUser?.uid
        if (currentUid.isNullOrBlank()) {
            onResult(emptyList(), "Utilisateur non connecté")
            return null
        }

        val lock = ReentrantLock()
        var firestoreListener: ListenerRegistration? = null
        var authListener: FirebaseAuth.AuthStateListener? = null
        var isStopping = false
        var activeCallbacks = 0

        val cleanup: () -> Unit = {
            var firestoreToRem: ListenerRegistration? = null
            lock.withLock {
                if (!isStopping) {
                    isStopping = true
                    authListener?.let { auth.removeAuthStateListener(it) }
                    firestoreToRem = firestoreListener
                    firestoreListener = null
                }
            }
            firestoreToRem?.remove()
        }

        authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val activeUid = firebaseAuth.currentUser?.uid
            if (activeUid == null || activeUid != currentUid) {
                cleanup()
            }
        }
        auth.addAuthStateListener(authListener)

        val registration = firestore.collection(FirebaseRefs.USERS_COLLECTION)
            .document(currentUid)
            .collection(FirebaseRefs.NOTIFICATIONS_SUBCOLLECTION)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, e ->
                var firestoreToRem: ListenerRegistration? = null

                val payload: Pair<List<Notification>, String?> = lock.withLock {
                    if (isStopping) return@addSnapshotListener

                    val activeUid = auth.currentUser?.uid
                    if (activeUid == null || activeUid != currentUid) {
                        if (!isStopping) {
                            isStopping = true
                            auth.removeAuthStateListener(authListener)
                            firestoreToRem = firestoreListener
                            firestoreListener = null
                        }
                        return@addSnapshotListener
                    }

                    activeCallbacks++

                    if (e != null) {
                        Pair(emptyList(), e.localizedMessage ?: "Erreur lors de l'observation des notifications")
                    } else if (snapshot != null) {
                        val list = snapshot.documents.mapNotNull { doc ->
                            doc.toObject(Notification::class.java)?.copy(id = doc.id)
                        }
                        Pair(list, null)
                    } else {
                        Pair(emptyList(), null)
                    }
                }

                firestoreToRem?.remove()

                try {
                    val shouldDeliver = lock.withLock {
                        !isStopping && auth.currentUser?.uid == currentUid
                    }
                    if (shouldDeliver) {
                        onResult(payload.first, payload.second)
                    }
                } finally {
                    lock.withLock {
                        activeCallbacks--
                    }
                }
            }

        var detachRegistration = false
        lock.withLock {
            if (isStopping) {
                detachRegistration = true
            } else {
                firestoreListener = registration
            }
        }
        if (detachRegistration) {
            registration.remove()
        }

        return object : ListenerRegistration {
            override fun remove() {
                cleanup()
            }
        }
    }

    /**
     * Marks a specific notification as read by updating only the isRead field.
     */
    fun markAsRead(notificationId: String, onResult: (Boolean, String?) -> Unit) {
        val currentUid = auth.currentUser?.uid
        if (currentUid.isNullOrBlank()) {
            onResult(false, "Utilisateur non connecté")
            return
        }

        if (notificationId.isBlank()) {
            onResult(false, "Identifiant de notification invalide")
            return
        }

        firestore.collection(FirebaseRefs.USERS_COLLECTION)
            .document(currentUid)
            .collection(FirebaseRefs.NOTIFICATIONS_SUBCOLLECTION)
            .document(notificationId)
            .update("isRead", true)
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.localizedMessage ?: "Échec de la mise à jour de la notification") }
    }

    /**
     * Marks all currently unread notifications as read, chunking operations into batches of at most 500.
     */
    fun markAllAsRead(onResult: (Boolean, String?) -> Unit) {
        val currentUid = auth.currentUser?.uid
        if (currentUid.isNullOrBlank()) {
            onResult(false, "Utilisateur non connecté")
            return
        }

        val notifRef = firestore.collection(FirebaseRefs.USERS_COLLECTION)
            .document(currentUid)
            .collection(FirebaseRefs.NOTIFICATIONS_SUBCOLLECTION)

        notifRef.whereEqualTo("isRead", false).get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.isEmpty) {
                    onResult(true, null)
                    return@addOnSuccessListener
                }

                val chunks = snapshot.documents.chunked(500)
                commitNotificationBatches(chunks, 0, onResult)
            }
            .addOnFailureListener { e -> onResult(false, e.localizedMessage ?: "Échec de la récupération des notifications non lues") }
    }

    private fun commitNotificationBatches(
        chunks: List<List<com.google.firebase.firestore.DocumentSnapshot>>,
        index: Int,
        onResult: (Boolean, String?) -> Unit
    ) {
        if (index >= chunks.size) {
            onResult(true, null)
            return
        }

        val batch = firestore.batch()
        chunks[index].forEach { doc ->
            batch.update(doc.reference, "isRead", true)
        }

        batch.commit()
            .addOnSuccessListener {
                commitNotificationBatches(chunks, index + 1, onResult)
            }
            .addOnFailureListener { e ->
                val errorMsg = e.localizedMessage ?: "Échec de la mise à jour par lots"
                if (index > 0) {
                    onResult(false, "Succès partiel: $errorMsg")
                } else {
                    onResult(false, errorMsg)
                }
            }
    }
}
