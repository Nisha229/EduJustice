package com.example.edujusticeai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.edujusticeai.services.FirebaseService
import kotlinx.coroutines.launch
import com.example.edujusticeai.ui.components.BrandScaffold

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onGoRegister: () -> Unit,
    onGoogle: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    BrandScaffold(title = "Login") { padding ->
        Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("EduJusticeAI", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(24.dp))
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") })
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, visualTransformation = PasswordVisualTransformation())
            Spacer(Modifier.height(16.dp))
            Button(enabled = !loading, onClick = {
                loading = true; error = null
                scope.launch {
                    val res = FirebaseService.login(email.trim(), password)
                    loading = false
                    if (res.isSuccess) onLoginSuccess() else error = res.exceptionOrNull()?.localizedMessage
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Login") }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onGoRegister) { Text("Create account") }
            Spacer(Modifier.height(8.dp))
            Button(enabled = !loading, onClick = onGoogle, modifier = Modifier.fillMaxWidth()) { Text("Sign in with Google") }
            if (error != null) {
                Spacer(Modifier.height(8.dp))
                Text(error!!, color = MaterialTheme.colorScheme.error)
            }
        }
        }
    }
}
