package com.example.findit.data.remote

import com.google.firebase.firestore.FirebaseFirestore

object FirebaseRefs {
    val firestore = FirebaseFirestore.getInstance()

    const val USERS_COLLECTION = "users"
    const val ITEMS_COLLECTION = "objets"
    const val CLAIMS_COLLECTION = "claims"
    const val NOTIFICATIONS_SUBCOLLECTION = "notifications"
}