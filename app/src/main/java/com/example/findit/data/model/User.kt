package com.example.findit.data.model

data class User(
    val uid: String = "",
    val email: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val fullName: String = "",
    val role: String = "",
    val phone: String = ""
) {
    companion object {
        const val ROLE_ETUDIANT = "etudiant"

        fun isValidRole(role: String): Boolean {
            return role == ROLE_ETUDIANT
        }
    }
}
