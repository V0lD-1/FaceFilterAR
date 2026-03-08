package com.app.facefitar.data.firebase

import com.app.facefitar.data.model.User
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await

class FirebaseAuthService {
    private val auth = FirebaseAuth.getInstance()

    fun getCurrentUser(): User? {
        return auth.currentUser?.let {
            User(it.uid, it.email, it.displayName)
        }
    }

    suspend fun signIn(email: String, pass: String): User? {
        val result = auth.signInWithEmailAndPassword(email, pass).await()
        return result.user?.let { User(it.uid, it.email, it.displayName) }
    }

    suspend fun signUp(email: String, pass: String): User? {
        val result = auth.createUserWithEmailAndPassword(email, pass).await()
        return result.user?.let { User(it.uid, it.email, it.displayName) }
    }

    fun signOut() {
        auth.signOut()
    }
}
