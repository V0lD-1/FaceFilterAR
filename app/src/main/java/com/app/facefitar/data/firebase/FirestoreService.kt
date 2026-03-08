package com.app.facefitar.data.firebase

import com.app.facefitar.data.model.User
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class FirestoreService {
    private val db = FirebaseFirestore.getInstance()

    suspend fun saveUserProfile(user: User) {
        db.collection("users").document(user.uid).set(user).await()
    }

    suspend fun toggleFavorite(userId: String, imageUri: String, isFavorite: Boolean) {
        val favoriteData = mapOf(
            "uri" to imageUri,
            "isFavorite" to isFavorite,
            "timestamp" to System.currentTimeMillis()
        )
        db.collection("users").document(userId)
            .collection("favorites").document(imageUri.hashCode().toString())
            .set(favoriteData).await()
    }

    suspend fun isFavorite(userId: String, imageUri: String): Boolean {
        return try {
            val doc = db.collection("users").document(userId)
                .collection("favorites").document(imageUri.hashCode().toString())
                .get().await()
            doc.getBoolean("isFavorite") ?: false
        } catch (e: Exception) {
            false
        }
    }
}
