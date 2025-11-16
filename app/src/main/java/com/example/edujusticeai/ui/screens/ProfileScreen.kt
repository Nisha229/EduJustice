package com.example.edujusticeai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.edujusticeai.services.FirebaseService
import com.example.edujusticeai.ui.components.BrandScaffold
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(onBack: () -> Unit) {
    val user = FirebaseService.currentUser()
    var name by remember { mutableStateOf(user?.displayName ?: "") }
    var email by remember { mutableStateOf(user?.email ?: "") }
    val uid = user?.uid ?: ""
    var gender by remember { mutableStateOf("") }
    var institution by remember { mutableStateOf("") }
    var place by remember { mutableStateOf("") }
    var instituteId by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        val prof = FirebaseService.getUserProfile()
        if (prof.isSuccess) {
            val data = prof.getOrNull()
            if (data != null) {
                (data["name"] as? String)?.let { name = it }
                (data["gender"] as? String)?.let { gender = it }
                (data["institution"] as? String)?.let { institution = it }
                (data["place"] as? String)?.let { place = it }
                (data["instituteId"] as? String)?.let { instituteId = it }
            }
        }
    }

    BrandScaffold(title = "Profile", onBack = onBack) { padding ->
        Column(Modifier.padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(value = uid, onValueChange = {}, label = { Text("User ID") }, modifier = Modifier.fillMaxWidth(), enabled = false)
            OutlinedTextField(value = email, onValueChange = {}, label = { Text("Email") }, modifier = Modifier.fillMaxWidth(), enabled = false)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = gender, onValueChange = { gender = it }, label = { Text("Gender") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = institution, onValueChange = { institution = it }, label = { Text("Institution") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = place, onValueChange = { place = it }, label = { Text("Place") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = instituteId, onValueChange = { instituteId = it }, label = { Text("Institute ID (for routing)") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = {
                scope.launch {
                    val r1 = FirebaseService.setUserProfile(name.trim(), gender.trim(), institution.trim(), place.trim())
                    val r2 = if (instituteId.trim().isNotEmpty()) FirebaseService.setUserInstitute(instituteId.trim()) else Result.success(Unit)
                    message = if (r1.isSuccess && r2.isSuccess) "Saved" else (r1.exceptionOrNull()?.localizedMessage ?: r2.exceptionOrNull()?.localizedMessage)
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Save") }
            message?.let { Text(it, color = MaterialTheme.colorScheme.onSurface) }
        }
    }
}
