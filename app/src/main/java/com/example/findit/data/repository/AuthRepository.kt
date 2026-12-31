package com.example.findit.data.repository

import com.example.findit.data.model.User
import com.example.findit.data.remote.FirebaseRefs
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser

class AuthRepository {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val firestore = FirebaseRefs.firestore

    fun getCurrentUser(): FirebaseUser? = auth.currentUser

    fun signIn(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        auth.signInWithEmailAndPassword(email.trim(), password)
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
    }

    /**
     * Legacy/backward-compatible signUp method.
     */
    fun signUp(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        signUp(
            firstName = "",
            lastName = "",
            email = email,
            password = password,
            role = User.ROLE_ETUDIANT,
            onResult = onResult
        )
    }

    /**
     * Complete signUp with user profile creation in Cloud Firestore ("users" collection).
     * Strictly forces role to "etudiant" for self-registering users.
     */
    fun signUp(
        firstName: String,
        lastName: String,
        email: String,
        password: String,
        role: String = User.ROLE_ETUDIANT,
        onResult: (Boolean, String?) -> Unit
    ) {
        val cleanEmail = email.trim()
        val enforcedRole = User.ROLE_ETUDIANT

        auth.createUserWithEmailAndPassword(cleanEmail, password)
            .addOnSuccessListener { authResult ->
                val user = authResult.user
                if (user == null) {
                    onResult(false, "User creation failed: Firebase user is null.")
                    return@addOnSuccessListener
                }

                val uid = user.uid
                val fullName = "${firstName.trim()} ${lastName.trim()}".trim()

                val userDocRef = firestore.collection(FirebaseRefs.USERS_COLLECTION).document(uid)

                userDocRef.get()
                    .addOnSuccessListener { documentSnapshot ->
                        if (documentSnapshot.exists()) {
                            onResult(true, null)
                        } else {
                            val userData = hashMapOf(
                                "uid" to uid,
                                "firstName" to firstName.trim(),
                                "lastName" to lastName.trim(),
                                "fullName" to fullName,
                                "email" to cleanEmail,
                                "role" to enforcedRole,
                                "phone" to ""
                            )
                            userDocRef.set(userData)
                                .addOnSuccessListener {
                                    onResult(true, null)
                                }
                                .addOnFailureListener { e ->
                                    val err = e.localizedMessage ?: "Firestore write error"
                                    handleProfileFailure(user, err, onResult)
                                }
                        }
                    }
                    .addOnFailureListener { e ->
                        val err = e.localizedMessage ?: "Firestore status check error"
                        handleProfileFailure(user, err, onResult)
                    }
            }
            .addOnFailureListener { e ->
                onResult(false, e.localizedMessage)
            }
    }

    /**
     * Fetch and validate authenticated user profile from Cloud Firestore.
     * Returns (User?, errorMessage?, isTemporaryNetworkError).
     */
    fun fetchUserProfile(uid: String, onResult: (User?, String?, Boolean) -> Unit) {
        val userDocRef = firestore.collection(FirebaseRefs.USERS_COLLECTION).document(uid)
        userDocRef.get()
            .addOnSuccessListener { documentSnapshot ->
                if (!documentSnapshot.exists()) {
                    onResult(null, "Profil utilisateur introuvable dans Firestore.", false)
                    return@addOnSuccessListener
                }

                val user = documentSnapshot.toObject(User::class.java)
                if (user == null) {
                    onResult(null, "Impossible de décoder le profil utilisateur.", false)
                    return@addOnSuccessListener
                }

                // Validate UID match
                if (user.uid.isBlank() || user.uid != uid) {
                    onResult(null, "Erreur de correspondance d'identifiant utilisateur (UID mismatch).", false)
                    return@addOnSuccessListener
                }

                // Validate role against exact supported roles
                if (!User.isValidRole(user.role)) {
                    onResult(null, "Rôle utilisateur invalide ou non autorisé: '${user.role}'", false)
                    return@addOnSuccessListener
                }

                onResult(user, null, false)
            }
            .addOnFailureListener { e ->
                // Temporary network or Firestore failure (do not force sign out on temporary network issues)
                onResult(null, "Erreur réseau lors de la récupération du profil: ${e.localizedMessage}", true)
            }
    }

    /**
     * Updates only the phone field in the specified user's Firestore profile document,
     * verifying that the authenticated user's UID matches expectedUid.
     */
    fun updatePhoneNumber(expectedUid: String, phone: String, onResult: (Boolean, String?) -> Unit) {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            onResult(false, "Utilisateur non connecté.")
            return
        }

        val authUid = currentUser.uid
        if (expectedUid.isBlank() || authUid != expectedUid) {
            onResult(false, "Erreur de vérification d'identité (UID mismatch).")
            return
        }

        val cleanPhone = phone.trim()
        val userDocRef = firestore.collection(FirebaseRefs.USERS_COLLECTION).document(authUid)

        userDocRef.update("phone", cleanPhone)
            .addOnSuccessListener {
                onResult(true, null)
            }
            .addOnFailureListener { e ->
                onResult(false, e.localizedMessage ?: "Échec de la mise à jour du numéro de téléphone.")
            }
    }

    /**
     * Reliable error cleanup strategy when Firestore profile creation fails.
     */
    private fun handleProfileFailure(
        user: FirebaseUser,
        profileError: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        user.delete().addOnCompleteListener { deleteSnapshot ->
            auth.signOut()
            if (deleteSnapshot.isSuccessful) {
                onResult(false, "Profile creation failed: $profileError")
            } else {
                val deleteErr = deleteSnapshot.exception?.localizedMessage ?: "Unknown cleanup error"
                onResult(false, "Profile creation failed: $profileError (Account cleanup error: $deleteErr)")
            }
        }
    }

    fun sendPasswordResetEmail(email: String, onResult: (Boolean, String?) -> Unit) {
        auth.sendPasswordResetEmail(email.trim())
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
    }

    fun signOut() {
        auth.signOut()
    }
}
