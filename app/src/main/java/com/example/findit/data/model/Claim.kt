package com.example.findit.data.model

data class Claim(
    val id: String = "",
    val itemId: String = "",
    val itemTitle: String = "",
    val itemImageUrl: String = "",
    val ownerId: String = "",
    val claimantId: String = "",
    val claimantName: String = "",
    val claimantEmail: String = "",
    val message: String = "",
    val proofImageUrl: String = "",
    val status: String = STATUS_PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val STATUS_PENDING = "PENDING"
        const val STATUS_APPROVED = "APPROVED"
        const val STATUS_REJECTED = "REJECTED"
    }
}