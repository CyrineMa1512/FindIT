package com.example.findit.data.repository

import com.example.findit.data.model.Claim
import com.example.findit.data.model.LostItem
import com.example.findit.data.model.Notification
import com.example.findit.data.remote.FirebaseRefs
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.Query

class ClaimRepository {

    private val claimsCollection = FirebaseRefs.firestore.collection(FirebaseRefs.CLAIMS_COLLECTION)
    private val itemsCollection = FirebaseRefs.firestore.collection(FirebaseRefs.ITEMS_COLLECTION)
    private val auth = FirebaseAuth.getInstance()

    fun createClaim(claim: Claim, onResult: (Boolean, String?, String?) -> Unit) {
        val currentUid = auth.currentUser?.uid
        if (currentUid.isNullOrBlank()) {
            onResult(false, "Utilisateur non connecté", null)
            return
        }
        if (currentUid == claim.ownerId) {
            onResult(false, "Vous ne pouvez pas réclamer votre propre annonce", null)
            return
        }

        itemsCollection.document(claim.itemId).get()
            .addOnSuccessListener { itemDoc ->
                if (!itemDoc.exists()) {
                    onResult(false, "Annonce introuvable", null)
                    return@addOnSuccessListener
                }
                val item = itemDoc.toObject(LostItem::class.java)
                if (item == null || item.status != "ACTIVE") {
                    onResult(false, "Cette annonce n'accepte plus de réclamations", null)
                    return@addOnSuccessListener
                }
                if (item.userId == currentUid) {
                    onResult(false, "Vous ne pouvez pas réclamer votre propre annonce", null)
                    return@addOnSuccessListener
                }

                claimsCollection
                    .whereEqualTo("itemId", claim.itemId)
                    .whereEqualTo("claimantId", currentUid)
                    .whereIn("status", listOf(Claim.STATUS_PENDING, Claim.STATUS_APPROVED))
                    .limit(1)
                    .get()
                    .addOnSuccessListener { existing ->
                        if (!existing.isEmpty) {
                            onResult(false, "Vous avez déjà une réclamation active pour cette annonce", null)
                            return@addOnSuccessListener
                        }

                        val docRef = claimsCollection.document()
                        val now = System.currentTimeMillis()
                        val finalClaim = claim.copy(
                            id = docRef.id,
                            claimantId = currentUid,
                            ownerId = item.userId,
                            itemTitle = item.titre,
                            itemImageUrl = item.photoUrl,
                            status = Claim.STATUS_PENDING,
                            createdAt = now,
                            updatedAt = now
                        )

                        val firestore = FirebaseRefs.firestore
                        val notifId = "${docRef.id}_received"
                        val notifRef = firestore.collection(FirebaseRefs.USERS_COLLECTION)
                            .document(item.userId)
                            .collection(FirebaseRefs.NOTIFICATIONS_SUBCOLLECTION)
                            .document(notifId)

                        val notification = Notification(
                            id = notifId,
                            userId = item.userId,
                            claimId = docRef.id,
                            type = Notification.CLAIM_RECEIVED,
                            title = "Nouvelle réclamation",
                            message = "${finalClaim.claimantName.ifBlank { "Un étudiant" }} a réclamé votre objet : ${item.titre}",
                            isRead = false,
                            createdAt = now
                        )

                        val batch = firestore.batch()
                        batch.set(docRef, finalClaim)
                        batch.set(notifRef, notification)
                        batch.commit()
                            .addOnSuccessListener { onResult(true, null, docRef.id) }
                            .addOnFailureListener { e -> onResult(false, e.localizedMessage, null) }
                    }
                    .addOnFailureListener { e -> onResult(false, e.localizedMessage, null) }
            }
            .addOnFailureListener { e -> onResult(false, e.localizedMessage, null) }
    }

    fun getPendingClaimsForItem(itemId: String, onResult: (List<Claim>, String?) -> Unit) {
        val currentUid = auth.currentUser?.uid
        if (currentUid.isNullOrBlank()) {
            onResult(emptyList(), "Utilisateur non connecté")
            return
        }
        claimsCollection
            .whereEqualTo("itemId", itemId)
            .whereEqualTo("ownerId", currentUid)
            .whereEqualTo("status", Claim.STATUS_PENDING)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { result ->
                val list = result.documents.mapNotNull { doc ->
                    doc.toObject(Claim::class.java)?.copy(id = doc.id)
                }
                onResult(list, null)
            }
            .addOnFailureListener { e -> onResult(emptyList(), e.localizedMessage) }
    }
    fun getClaimsByClaimant(uid: String, onResult: (List<Claim>, String?) -> Unit) {
        claimsCollection
            .whereEqualTo("claimantId", uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { result ->
                val list = result.documents.mapNotNull { doc ->
                    doc.toObject(Claim::class.java)?.copy(id = doc.id)
                }
                onResult(list, null)
            }
            .addOnFailureListener { e -> onResult(emptyList(), e.localizedMessage) }
    }

    fun getClaimsForOwner(uid: String, onResult: (List<Claim>, String?) -> Unit) {
        claimsCollection
            .whereEqualTo("ownerId", uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { result ->
                val list = result.documents.mapNotNull { doc ->
                    doc.toObject(Claim::class.java)?.copy(id = doc.id)
                }
                onResult(list, null)
            }
            .addOnFailureListener { e -> onResult(emptyList(), e.localizedMessage) }
    }

    fun approveClaim(claim: Claim, onResult: (Boolean, String?) -> Unit) {
        val currentUid = auth.currentUser?.uid
        if (currentUid.isNullOrBlank() || currentUid != claim.ownerId) {
            onResult(false, "Action non autorisée")
            return
        }

        val firestore = FirebaseRefs.firestore
        val claimRef = claimsCollection.document(claim.id)
        val itemRef = itemsCollection.document(claim.itemId)
        val now = System.currentTimeMillis()

        claimsCollection
            .whereEqualTo("itemId", claim.itemId)
            .whereEqualTo("ownerId", currentUid)
            .whereEqualTo("status", Claim.STATUS_PENDING)
            .get()
            .addOnSuccessListener { pending ->
                val batch = firestore.batch()

                batch.update(claimRef, mapOf(
                    "status" to Claim.STATUS_APPROVED,
                    "updatedAt" to now
                ))
                batch.update(itemRef, mapOf(
                    "status" to "RETURNED",
                    "statut" to "RESTITUE",
                    "updatedAt" to now
                ))

                // Notification for approved claim
                val approvedNotifId = "${claim.id}_approved"
                val approvedNotifRef = firestore.collection(FirebaseRefs.USERS_COLLECTION)
                    .document(claim.claimantId)
                    .collection(FirebaseRefs.NOTIFICATIONS_SUBCOLLECTION)
                    .document(approvedNotifId)
                val approvedNotification = Notification(
                    id = approvedNotifId,
                    userId = claim.claimantId,
                    claimId = claim.id,
                    type = Notification.CLAIM_APPROVED,
                    title = "Réclamation acceptée",
                    message = "Votre réclamation pour l'objet '${claim.itemTitle}' a été acceptée !",
                    isRead = false,
                    createdAt = now
                )
                batch.set(approvedNotifRef, approvedNotification)

                pending.documents.forEach { doc ->
                    if (doc.id != claim.id) {
                        batch.update(doc.reference, mapOf(
                            "status" to Claim.STATUS_REJECTED,
                            "updatedAt" to now
                        ))

                        // Notification for automatically rejected claim
                        val otherClaimantId = doc.getString("claimantId") ?: ""
                        val itemTitle = doc.getString("itemTitle") ?: claim.itemTitle
                        if (otherClaimantId.isNotBlank()) {
                            val rejectedNotifId = "${doc.id}_rejected"
                            val rejectedNotifRef = firestore.collection(FirebaseRefs.USERS_COLLECTION)
                                .document(otherClaimantId)
                                .collection(FirebaseRefs.NOTIFICATIONS_SUBCOLLECTION)
                                .document(rejectedNotifId)
                            val rejectedNotification = Notification(
                                id = rejectedNotifId,
                                userId = otherClaimantId,
                                claimId = doc.id,
                                type = Notification.CLAIM_REJECTED,
                                title = "Réclamation refusée",
                                message = "Votre réclamation pour l'objet '$itemTitle' a été refusée.",
                                isRead = false,
                                createdAt = now
                            )
                            batch.set(rejectedNotifRef, rejectedNotification)
                        }
                    }
                }

                batch.commit()
                    .addOnSuccessListener { onResult(true, null) }
                    .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
            }
            .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
    }

    fun rejectClaim(claim: Claim, onResult: (Boolean, String?) -> Unit) {
        val currentUid = auth.currentUser?.uid
        if (currentUid.isNullOrBlank() || currentUid != claim.ownerId) {
            onResult(false, "Action non autorisée")
            return
        }
        val firestore = FirebaseRefs.firestore
        val claimRef = claimsCollection.document(claim.id)
        val now = System.currentTimeMillis()

        val notifId = "${claim.id}_rejected"
        val notifRef = firestore.collection(FirebaseRefs.USERS_COLLECTION)
            .document(claim.claimantId)
            .collection(FirebaseRefs.NOTIFICATIONS_SUBCOLLECTION)
            .document(notifId)
        val notification = Notification(
            id = notifId,
            userId = claim.claimantId,
            claimId = claim.id,
            type = Notification.CLAIM_REJECTED,
            title = "Réclamation refusée",
            message = "Votre réclamation pour l'objet '${claim.itemTitle}' a été refusée.",
            isRead = false,
            createdAt = now
        )

        val batch = firestore.batch()
        batch.update(claimRef, mapOf(
            "status" to Claim.STATUS_REJECTED,
            "updatedAt" to now
        ))
        batch.set(notifRef, notification)

        batch.commit()
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
    }
}
