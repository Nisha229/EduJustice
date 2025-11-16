package com.example.edujusticeai.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.repeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.edujusticeai.ui.components.BrandScaffold

@Composable
fun SOSScreen(onBack: () -> Unit) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(targetValue = if (pressed) 1.05f else 1f, label = "scale", animationSpec = tween(600))

    BrandScaffold(title = "SOS", onBack = onBack) { padding ->
        Column(Modifier.padding(padding).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(24.dp))
            Box(
                modifier = Modifier
                    .size(250.dp)
                    .scale(scale)
                    .background(Color.Red.copy(0.85f), shape = MaterialTheme.shapes.extraLarge)
                    .clickable {
                        pressed = !pressed
                        // TODO: trigger emergency workflow (call, sms, etc.)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("SOS", fontSize = 42.sp, color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(24.dp))
            Text("Press to Send Help Alert", fontSize = 18.sp)
            Spacer(Modifier.height(24.dp))
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { /* TODO: call helpline */ }, modifier = Modifier.fillMaxWidth()) { Text("Call Emergency Helpline") }
                    Button(onClick = { /* TODO: share live location */ }, modifier = Modifier.fillMaxWidth()) { Text("Share Live Location") }
                    OutlinedAction(text = "Fake Incoming Call")
                }
            }
        }
    }
}

@Composable
private fun OutlinedAction(text: String) {
    androidx.compose.material3.OutlinedButton(onClick = { /*TODO*/ }, modifier = Modifier.fillMaxWidth()) { Text(text) }
}
