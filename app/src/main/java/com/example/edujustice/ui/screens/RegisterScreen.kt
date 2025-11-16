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
fun RegisterScreen(onRegistered: () -> Unit, onGoogle: () -> Unit) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    BrandScaffold(title = "Register") { padding ->
        Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Create Account", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(24.dp))
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") })
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") })
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, visualTransformation = PasswordVisualTransformation())
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(value = confirm, onValueChange = { confirm = it }, label = { Text("Confirm Password") }, visualTransformation = PasswordVisualTransformation())
            Spacer(Modifier.height(16.dp))
            Button(enabled = !loading, onClick = {
                if (password != confirm) { error = "Passwords do not match"; return@Button }
                loading = true; error = null
                scope.launch {
                    val res = FirebaseService.register(name.trim(), email.trim(), password)
                    loading = false
                    if (res.isSuccess) onRegistered() else error = res.exceptionOrNull()?.localizedMessage
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Register") }
            Spacer(Modifier.height(8.dp))
            Button(enabled = !loading, onClick = onGoogle, modifier = Modifier.fillMaxWidth()) { Text("Sign up with Google") }
            if (error != null) {
                Spacer(Modifier.height(8.dp))
                Text(error!!, color = MaterialTheme.colorScheme.error)
            }
        }
        }
    }
}
