package com.example.edujusticeai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.edujusticeai.ui.components.BrandScaffold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NgoDirectoryScreen(onBack: () -> Unit) {
    BrandScaffold(title = "NGO Directory", onBack = onBack) { padding ->
        Column(Modifier.padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("List of NGOs and contacts coming soon.")
            Text("We will add categories, search, and tap-to-call/email.")
        }
    }
}
