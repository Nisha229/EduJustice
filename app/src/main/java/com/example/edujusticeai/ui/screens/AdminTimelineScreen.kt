package com.example.edujusticeai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.edujusticeai.ui.components.BrandScaffold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminTimelineScreen(onBack: () -> Unit) {
    BrandScaffold(title = "Admin Timeline", onBack = onBack) { padding ->
        Column(Modifier.padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Admin case workflow and AI recommendations coming soon.")
        }
    }
}
