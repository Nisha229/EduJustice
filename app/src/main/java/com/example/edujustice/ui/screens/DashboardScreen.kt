package com.example.edujustice.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.edujusticeai.ui.components.BrandScaffold
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Help
import androidx.compose.material.icons.filled.Report
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.edujusticeai.services.FirebaseService
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onOpenEmotion: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenImage: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenCommunity: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenComplaint: () -> Unit,
    onLogout: () -> Unit
) {
    var greet by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        val prof = FirebaseService.getUserProfile()
        greet = prof.getOrNull()?.get("name") as? String
            ?: FirebaseService.currentUser()?.email
            ?: "there"
    }

    BrandScaffold(title = "EduJustice AI", actions = {
        TextButton(onClick = onLogout, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onPrimary)) {
            Text("Logout", color = MaterialTheme.colorScheme.onPrimary)
        }
    }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            // Header + Highlight card
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val displayName = greet ?: "there"
                Text("Hi $displayName 👋", style = MaterialTheme.typography.titleLarge)
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("Safety Status: Normal", style = MaterialTheme.typography.titleMedium)
                            Text("No active alerts in your area", style = MaterialTheme.typography.bodyMedium)
                        }
                        Button(onClick = onOpenMap) { Text("Map") }
                    }
                }
            }

            // 2-column grid of required features
            Column(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    FeatureCard(Icons.Outlined.EmojiEmotions, "Text Emotion", onClick = onOpenEmotion, modifier = Modifier.weight(1f))
                    FeatureCard(Icons.Outlined.Mic, "Voice Complaint", onClick = onOpenVoice, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    FeatureCard(Icons.Outlined.Image, "Image Scanner", onClick = onOpenImage, modifier = Modifier.weight(1f))
                    FeatureCard(Icons.Outlined.Map, "Safety Map", onClick = onOpenMap, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    FeatureCard(Icons.Outlined.Help, "AI Assistant", onClick = onOpenAssistant, modifier = Modifier.weight(1f))
                    FeatureCard(Icons.Filled.Report, "Complaint", onClick = onOpenComplaint, modifier = Modifier.weight(1f))
                }
            }

            // Bottom Navigation: Home | Community | Profile
            NavigationBar {
                NavigationBarItem(selected = true, onClick = { /* Home */ }, label = { Text("Home") }, icon = { Icon(Icons.Outlined.Home, contentDescription = null) })
                NavigationBarItem(selected = false, onClick = onOpenCommunity, label = { Text("Community") }, icon = { Icon(Icons.Outlined.Groups, contentDescription = null) })
                NavigationBarItem(selected = false, onClick = onOpenProfile, label = { Text("Profile") }, icon = { Icon(Icons.Outlined.Person, contentDescription = null) })
            }
        }
    }
}

@Composable
private fun FeatureCard(icon: ImageVector, title: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    ElevatedCard(modifier) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null)
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text("Open") }
        }
    }
}
