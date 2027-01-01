package com.example.findit.data.model

import com.google.firebase.firestore.PropertyName

data class Notification(
    val id: String = "",
    val userId: String = "",
    val claimId: String = "",
    val type: String = CLAIM_RECEIVED,
    val title: String = "",
    val message: String = "",
    @get:PropertyName("isRead") @field:PropertyName("isRead")
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val CLAIM_RECEIVED = "CLAIM_RECEIVED"
        const val CLAIM_APPROVED = "CLAIM_APPROVED"
        const val CLAIM_REJECTED = "CLAIM_REJECTED"
    }
}
