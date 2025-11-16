package com.example.edujusticeai.ui.screens

import android.util.Base64
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.edujusticeai.ui.components.BrandScaffold
import com.example.edujusticeai.services.ai.ApiImageService
import com.example.edujusticeai.services.ai.ApiOcrService
import com.example.edujusticeai.BuildConfig
import kotlinx.coroutines.launch
import com.example.edujusticeai.services.FirebaseService

@Composable
fun ImageScannerScreen(onBack: () -> Unit) {
    BrandScaffold(title = "Image Evidence", onBack = onBack) { padding ->
        ImageScannerContent(padding)
    }
}

@Composable
private fun ImageScannerContent(padding: PaddingValues) {
    val ctx = LocalContext.current
    val api = remember { ApiImageService(ctx) }
    val ocr = remember { ApiOcrService(ctx) }
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }
    var severity by remember { mutableStateOf<String?>(null) }
    var category by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var ocrText by remember { mutableStateOf<String?>(null) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    imageUri = uri
                    // Save a temporary local copy for demo confirmation
                    runCatching {
                        val input = ctx.contentResolver.openInputStream(uri)
                        val outFile = java.io.File(ctx.cacheDir, "last_image_${System.currentTimeMillis()}.jpg")
                        input.use { ins -> outFile.outputStream().use { outs -> ins?.copyTo(outs) } }
                        snack.showSnackbar("Saved locally: ${'$'}{outFile.name}")
                    }
                    val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    if (bytes == null) { error = "Unable to read image"; return@launch }
                    val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    val res = api.analyzeImageBase64(b64)
                    if (res.isSuccess) {
                        val ss = res.getOrNull()!!
                        val mapped = ApiImageService.mapToSeverity(ss)
                        severity = mapped.first
                        category = mapped.second
                        error = null
                    } else {
                        error = res.exceptionOrNull()?.localizedMessage
                    }
                    // If OCR configured, also run OCR and show text
                    if (BuildConfig.OCR_API_URL.isNotBlank() && BuildConfig.OCR_API_KEY.isNotBlank()) {
                        val or = ocr.ocrFromUri(uri)
                        if (or.isSuccess) ocrText = or.getOrNull() else ocrText = null
                    }
                } catch (e: Exception) {
                    error = e.localizedMessage
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .padding(padding)
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SnackbarHost(snack)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { imagePicker.launch("image/*") },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) { Text("Upload") }
            Button(
                onClick = { imagePicker.launch("image/*") },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) { Text("Camera") }
        }

        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (severity != null || category != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                ElevatedCard(modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Severity", style = MaterialTheme.typography.titleMedium)
                        Text(severity ?: "-")
                    }
                }
                ElevatedCard(modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Category", style = MaterialTheme.typography.titleMedium)
                        Text(category ?: "-")
                    }
                }
            }
        }

        ocrText?.let { txt ->
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("OCR Text", style = MaterialTheme.typography.titleMedium)
                    Text(if (txt.isBlank()) "-" else txt)
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = {
                val uri = imageUri
                if (uri != null) {
                    scope.launch {
                        val uid = FirebaseService.currentUser()?.uid
                        // Upload image first
                        val up = FirebaseService.uploadImage(uid, uri)
                        if (up.isSuccess) {
                            val url = up.getOrNull()
                            val desc = buildString {
                                append("Image evidence submitted.")
                                severity?.let { append("\nSeverity: ").append(it) }
                                category?.let { append("\nCategory: ").append(it) }
                                ocrText?.takeIf { !it.isNullOrBlank() }?.let { append("\nOCR: ").append(it.take(200)) }
                            }
                            val complaint = com.example.edujusticeai.services.Complaint(
                                userId = uid,
                                category = "image_evidence",
                                description = desc,
                                imageURL = url,
                                isAnonymous = false
                            )
                            val r = FirebaseService.submitComplaint(complaint)
                            if (r.isSuccess) {
                                error = null
                            } else {
                                error = r.exceptionOrNull()?.localizedMessage ?: "Submit failed"
                            }
                        } else {
                            error = up.exceptionOrNull()?.localizedMessage ?: "Upload failed"
                        }
                    }
                } else {
                    error = "Please pick an image first"
                }
            }, enabled = imageUri != null) { Text("Submit") }
        }
        Spacer(Modifier.height(8.dp))
        Text("Use this tool to scan images for evidence and get AI assistance.", color = MaterialTheme.colorScheme.onSurface)
    }
}
