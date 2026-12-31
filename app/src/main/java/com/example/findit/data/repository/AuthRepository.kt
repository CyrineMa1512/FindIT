package com.example.findit.data.repository

import com.example.findit.data.model.User
import com.example.findit.data.remote.FirebaseRefs
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.SetOptions

class AuthRepository {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val firestore = FirebaseRefs.firestore

    companion object {
        const val PUBLIC_PROFILES_COLLECTION = "publicProfiles"
    }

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
     * Complete signUp with user profile creation in Cloud Firestore ("users" collection)
     * and synchronized public profile in "publicProfiles".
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
                val trimmedFirstName = firstName.trim()
                val trimmedLastName = lastName.trim()
                val fullName = "$trimmedFirstName $trimmedLastName".trim()

                val userDocRef = firestore.collection(FirebaseRefs.USERS_COLLECTION).document(uid)
                val publicDocRef = firestore.collection(PUBLIC_PROFILES_COLLECTION).document(uid)

                userDocRef.get()
                    .addOnSuccessListener { documentSnapshot ->
                        if (documentSnapshot.exists()) {
                            onResult(true, null)
                        } else {
                            val userData = hashMapOf(
                                "uid" to uid,
                                "firstName" to trimmedFirstName,
                                "lastName" to trimmedLastName,
                                "fullName" to fullName,
                                "email" to cleanEmail,
                                "role" to enforcedRole,
                                "phone" to ""
                            )
                            val publicData = hashMapOf(
                                "uid" to uid,
                                "firstName" to trimmedFirstName,
                                "lastName" to trimmedLastName,
                                "phone" to ""
                            )

                            val batch = firestore.batch()
                            batch.set(userDocRef, userData)
                            batch.set(publicDocRef, publicData)

                            batch.commit()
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

                // Ensure public profile exists for existing/legacy accounts when owner loads profile
                ensurePublicProfileSynced(uid, user.firstName, user.lastName, user.phone)

                onResult(user, null, false)
            }
            .addOnFailureListener { e ->
                // Temporary network or Firestore failure (do not force sign out on temporary network issues)
                onResult(null, "Erreur réseau lors de la récupération du profil: ${e.localizedMessage}", true)
            }
    }

    /**
     * Fetches public contact profile for any student strictly from /publicProfiles/{uid}.
     */
    fun fetchPublicProfile(uid: String, onResult: (User?, String?) -> Unit) {
        if (uid.isBlank()) {
            onResult(null, "Identifiant de reporter invalide.")
            return
        }

        val publicRef = firestore.collection(PUBLIC_PROFILES_COLLECTION).document(uid)
        publicRef.get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val firstName = doc.getString("firstName") ?: ""
                    val lastName = doc.getString("lastName") ?: ""
                    val phone = doc.getString("phone") ?: ""
                    val user = User(uid = uid, firstName = firstName, lastName = lastName, phone = phone)
                    onResult(user, null)
                } else {
                    onResult(null, "Le profil public du reporter n'est pas encore disponible.")
                }
            }
            .addOnFailureListener { e ->
                onResult(null, e.localizedMessage ?: "Erreur réseau lors de la récupération du profil public.")
            }
    }

    private fun ensurePublicProfileSynced(uid: String, firstName: String, lastName: String, phone: String) {
        val publicRef = firestore.collection(PUBLIC_PROFILES_COLLECTION).document(uid)
        publicRef.get().addOnSuccessListener { doc ->
            if (!doc.exists()) {
                val publicData = hashMapOf(
                    "uid" to uid,
                    "firstName" to firstName,
                    "lastName" to lastName,
                    "phone" to phone
                )
                publicRef.set(publicData)
            }
        }
    }

    /**
     * Updates only the phone field in the specified user's Firestore profile document
     * and synchronized public profile document, verifying that the authenticated user's UID matches expectedUid.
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
        val publicDocRef = firestore.collection(PUBLIC_PROFILES_COLLECTION).document(authUid)

        val batch = firestore.batch()
        batch.update(userDocRef, "phone", cleanPhone)
        batch.set(publicDocRef, mapOf("phone" to cleanPhone, "uid" to authUid), SetOptions.merge())

        batch.commit()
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
