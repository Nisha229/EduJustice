package com.example.edujusticeai.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.edujusticeai.ui.components.BrandScaffold
import com.example.edujusticeai.services.FirebaseService

@Composable
fun AidListScreen(onBack: () -> Unit, onProceedFees: () -> Unit) {
    BrandScaffold(title = "Aid & Scholarships", onBack = onBack) { padding ->
        AidContent(padding, onProceedFees)
    }
}

@Composable
private fun AidContent(padding: PaddingValues, onProceedFees: () -> Unit) {
    var itemsList by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val res = FirebaseService.fetchAidList()
        if (res.isSuccess) itemsList = res.getOrNull()!! else error = res.exceptionOrNull()?.localizedMessage
    }

    Column(modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Recommended NGOs and Scholarships", style = MaterialTheme.typography.titleMedium)
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(itemsList) { item ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(item["name"]?.toString() ?: "Aid", style = MaterialTheme.typography.titleSmall)
                        item["desc"]?.toString()?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                        item["link"]?.toString()?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary) }
                    }
                }
            }
        }
        if (error != null) {
            Text(error!!, color = MaterialTheme.colorScheme.error)
        }
        Button(onClick = onProceedFees, modifier = Modifier.fillMaxWidth()) { Text("Continue to Fees Complaint") }
    }
}
