package com.app.facefitar.data.repository

import com.app.facefitar.data.firebase.FirebaseAuthService
import com.app.facefitar.data.model.User
import com.app.facefitar.utils.Resource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class AuthRepository(private val authService: FirebaseAuthService) {

    fun getCurrentUser(): User? = authService.getCurrentUser()

    suspend fun login(email: String, pass: String): Flow<Resource<User>> = flow {
        emit(Resource.Loading())
        try {
            val user = authService.signIn(email, pass)
            if (user != null) emit(Resource.Success(user))
            else emit(Resource.Error("Login failed"))
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "An unknown error occurred"))
        }
    }

    suspend fun signup(email: String, pass: String): Flow<Resource<User>> = flow {
        emit(Resource.Loading())
        try {
            val user = authService.signUp(email, pass)
            if (user != null) emit(Resource.Success(user))
            else emit(Resource.Error("Signup failed"))
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "An unknown error occurred"))
        }
    }

    fun logout() = authService.signOut()
}
