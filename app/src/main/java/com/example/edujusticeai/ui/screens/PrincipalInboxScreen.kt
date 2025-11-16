package com.example.edujusticeai.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.edujusticeai.ui.components.BrandScaffold
import com.example.edujusticeai.services.FirebaseService
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

@Composable
fun PrincipalInboxScreen(onBack: () -> Unit) {
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var instituteId by remember { mutableStateOf<String?>(null) }
    var items by remember { mutableStateOf<List<Map<String, Any?>>>(emptyList()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        val pair = FirebaseService.getUserInstituteAndRole()
        if (pair.isSuccess) {
            val (inst, role) = pair.getOrNull() ?: (null to null)
            val allowed = setOf("principal", "college_admin", "university_admin")
            if (role !in allowed || inst.isNullOrBlank()) {
                error = "Not authorized or missing instituteId"
                loading = false
                return@LaunchedEffect
            }
            instituteId = inst
            val q = FirebaseService.listInstituteQueue(inst)
            if (q.isSuccess) {
                items = q.getOrNull().orEmpty()
                loading = false
            } else {
                error = q.exceptionOrNull()?.localizedMessage
                loading = false
            }
        } else {
            error = pair.exceptionOrNull()?.localizedMessage
            loading = false
        }
    }

    BrandScaffold(title = "Institute Inbox", onBack = onBack) { padding ->
        if (loading) {
            Column(Modifier.padding(padding).fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                CircularProgressIndicator()
            }
        } else if (error != null) {
            Column(Modifier.padding(padding).fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text(error!!, color = MaterialTheme.colorScheme.error)
            }
        } else {
            LazyColumn(Modifier.padding(padding).fillMaxSize()) {
                items(items) { it ->
                    val id = it["id"] as? String ?: ""
                    val category = it["category"] as? String ?: ""
                    val description = it["description"] as? String ?: ""
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text("#" + id.takeLast(6) + " • " + category, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.padding(2.dp))
                        Text(description, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.padding(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                val inst = instituteId ?: return@Button
                                scope.launch {
                                    val r = FirebaseService.acknowledgeComplaint(id, inst)
                                    if (r.isSuccess) items = items.filterNot { (it["id"] as? String) == id }
                                    else error = r.exceptionOrNull()?.localizedMessage
                                }
                            }) { Text("Acknowledge") }
                            OutlinedButton(onClick = {
                                scope.launch {
                                    val r = FirebaseService.escalateComplaint(id, "police")
                                    if (r.isSuccess) items = items.filterNot { (it["id"] as? String) == id }
                                    else error = r.exceptionOrNull()?.localizedMessage
                                }
                            }) { Text("Escalate") }
                        }
                    }
                }
            }
        }
    }
}
