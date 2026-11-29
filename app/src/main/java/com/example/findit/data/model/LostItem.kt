package com.example.findit.data.model

data class LostItem(
    val id: String = "",
    val titre: String = "",
    val description: String = "",
    val photoUrl: String = "",
    val lieu: String = "",
    val date: Long = System.currentTimeMillis(),
    val statut: String = "PERDU", // PERDU, TROUVE, RESTITUE
    val userId: String = "",
    val category: String = "Autres",
    val type: String = "LOST", // LOST ou FOUND
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val locationName: String = "",
    val status: String = "ACTIVE"
) {
    // Accesseurs pratiques assurant l'unification des noms de champs
    val itemId: String get() = id.ifEmpty { id }
    val title: String get() = titre
    val imageUrl: String get() = photoUrl
    val createdAt: Long get() = date
}
