package com.app.facefitar.ui.auth

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.app.facefitar.R
import com.app.facefitar.ui.camera.CameraActivity
import com.app.facefitar.utils.Resource
import com.google.firebase.auth.FirebaseAuth

class AuthActivity : ComponentActivity() {
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        if (FirebaseAuth.getInstance().currentUser != null) {
            startActivity(Intent(this, CameraActivity::class.java))
            finish()
            return
        }

        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme()
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AuthScreen(viewModel)
                }
            }
        }
    }

    @Composable
    fun AuthScreen(viewModel: AuthViewModel) {
        var email by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        val authState by viewModel.authState.collectAsState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.app_icon),
                contentDescription = "App Logo",
                modifier = Modifier.size(150.dp)
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(text = "FaceFilter AR Login", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(16.dp))
            
            TextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            
            TextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { viewModel.login(email, password) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Login")
            }
            
            TextButton(onClick = { viewModel.signup(email, password) }) {
                Text("Don't have an account? Sign Up")
            }

            when (authState) {
                is Resource.Loading -> CircularProgressIndicator()
                is Resource.Success -> {
                    LaunchedEffect(Unit) {
                        startActivity(Intent(this@AuthActivity, CameraActivity::class.java))
                        finish()
                    }
                }
                is Resource.Error -> {
                    Text(text = authState.message ?: "Error", color = MaterialTheme.colorScheme.error)
                }
                else -> {}
            }
        }
    }
}
