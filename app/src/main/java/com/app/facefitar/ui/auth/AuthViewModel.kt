package com.app.facefitar.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.facefitar.data.firebase.FirebaseAuthService
import com.app.facefitar.data.model.User
import com.app.facefitar.data.repository.AuthRepository
import com.app.facefitar.utils.Resource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuthViewModel(
    private val repository: AuthRepository = AuthRepository(FirebaseAuthService())
) : ViewModel() {

    private val _authState = MutableStateFlow<Resource<User>>(Resource.Idle()) // Changed from Success to Idle
    val authState: StateFlow<Resource<User>> = _authState.asStateFlow()

    fun login(email: String, pass: String) {
        if (email.isEmpty() || pass.isEmpty()) {
            _authState.value = Resource.Error("Fields cannot be empty")
            return
        }
        _authState.value = Resource.Loading()
        viewModelScope.launch {
            repository.login(email, pass).collect {
                _authState.value = it
            }
        }
    }

    fun signup(email: String, pass: String) {
        if (email.isEmpty() || pass.isEmpty()) {
            _authState.value = Resource.Error("Fields cannot be empty")
            return
        }
        _authState.value = Resource.Loading()
        viewModelScope.launch {
            repository.signup(email, pass).collect {
                _authState.value = it
            }
        }
    }
}
