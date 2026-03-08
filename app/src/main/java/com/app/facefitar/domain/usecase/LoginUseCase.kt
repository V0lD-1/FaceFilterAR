package com.app.facefitar.domain.usecase

import com.app.facefitar.data.model.User
import com.app.facefitar.data.repository.AuthRepository
import com.app.facefitar.utils.Resource
import kotlinx.coroutines.flow.Flow

class LoginUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String, pass: String): Flow<Resource<User>> {
        return repository.login(email, pass)
    }
}
