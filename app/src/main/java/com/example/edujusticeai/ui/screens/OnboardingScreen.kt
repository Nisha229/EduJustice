package com.example.edujusticeai.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun OnboardingScreen(onSkip: () -> Unit, onDone: () -> Unit) {
    var page by remember { mutableStateOf(0) }

    fun next() {
        if (page < 2) page++ else onDone()
    }

    val title: String
    val subtitle: String
    when (page) {
        0 -> {
            title = "Smart Safety With AI"
            subtitle = "Detect risks before they become problems"
        }
        1 -> {
            title = "Simple & Secure Reporting"
            subtitle = "File complaints anonymously and track status"
        }
        else -> {
            title = "Your Personal Support System"
            subtitle = "Counsellors, NGOs & Legal guidance in one app"
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            // Placeholder illustration box to be replaced with real assets later
            Text("Illustration ${page+1}", color = Color.Gray)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.Gray, textAlign = TextAlign.Center)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            OutlinedButton(onClick = onSkip) { Text("Skip") }
            Button(onClick = { next() }) { Text(if (page < 2) "Next" else "Get Started") }
        }
    }
}
