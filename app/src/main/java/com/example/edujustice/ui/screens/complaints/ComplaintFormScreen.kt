package com.example.edujusticeai.ui.screens.complaints

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.edujusticeai.services.Complaint
import com.example.edujusticeai.services.FirebaseService
import kotlinx.coroutines.launch
import com.example.edujusticeai.ui.components.BrandScaffold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComplaintFormScreen(category: String, onSubmitted: () -> Unit) {
    val scope = rememberCoroutineScope()
    var description by remember { mutableStateOf("") }
    var isAnonymous by remember { mutableStateOf(false) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        imageUri = uri
    }

    BrandScaffold(title = category.replaceFirstChar { it.uppercase() } + " Complaint", onBack = onSubmitted) { padding ->
        Column(Modifier.padding(padding).padding(16.dp), horizontalAlignment = Alignment.Start) {
            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Describe the issue") }, modifier = Modifier.fillMaxWidth(), minLines = 4)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = isAnonymous, onCheckedChange = { isAnonymous = it })
                Spacer(Modifier.width(8.dp))
                Text("Post anonymously?")
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { imagePicker.launch("image/*") }) { Text("Attach Image (optional)") }
                if (imageUri != null) {
                    AsyncImage(model = imageUri, contentDescription = null, modifier = Modifier.size(64.dp))
                }
            }
            Spacer(Modifier.height(16.dp))
            Button(enabled = !loading, onClick = {
                loading = true; error = null
                scope.launch {
                    val uid = if (isAnonymous) null else FirebaseService.currentUser()?.uid
                    var uploadedUrl: String? = null
                    if (imageUri != null) {
                        val up = FirebaseService.uploadImage(uid, imageUri!!)
                        if (up.isSuccess) uploadedUrl = up.getOrNull() else { loading = false; error = up.exceptionOrNull()?.localizedMessage; return@launch }
                    }
                    val complaint = Complaint(
                        userId = uid,
                        category = category,
                        description = description,
                        imageURL = uploadedUrl,
                        isAnonymous = isAnonymous
                    )
                    val res = FirebaseService.submitComplaint(complaint)
                    if (res.isSuccess) {
                        val complaintId = res.getOrNull()!!
                        // Try to route to user's institute if set
                        val prof = FirebaseService.getUserProfile()
                        val instituteId = prof.getOrNull()?.get("instituteId") as? String
                        if (!instituteId.isNullOrBlank()) {
                            FirebaseService.queueToInstitute(complaintId, instituteId)
                        }
                        loading = false
                        onSubmitted()
                    } else {
                        loading = false
                        error = res.exceptionOrNull()?.localizedMessage
                    }
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Submit") }
            if (error != null) {
                Spacer(Modifier.height(8.dp))
                Text(error!!, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
