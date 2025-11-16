package com.example.edujusticeai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.edujusticeai.ui.components.BrandScaffold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoScreen(onBack: () -> Unit) {
    BrandScaffold(title = "About / Terms / Privacy / Help", onBack = onBack) { padding ->
        Column(Modifier.padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("About: EduJusticeAI helps students report and resolve education injustice using AI.")
            Text("Terms: Use responsibly. No abusive content.")
            Text("Privacy: We respect user privacy and protect data.")
            Text("Help: Contact support@edujustice.ai")
        }
    }
}
