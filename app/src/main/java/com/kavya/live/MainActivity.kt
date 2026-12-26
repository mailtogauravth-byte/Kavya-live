package com.kavya.live

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    private val micState = mutableStateOf(false)
    private val micPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        micState.value = it
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        micState.value = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF241A25), Color(0xFF090B12))))) {
                    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("KAVYA LIVE", color = Color.White, fontSize = 13.sp, letterSpacing = 4.sp)
                            Text("Your AI companion", color = Color.LightGray, fontSize = 13.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(250.dp).background(Brush.radialGradient(listOf(Color(0xFF76546C), Color(0xFF302633), Color(0xFF17151E))), CircleShape), contentAlignment = Alignment.Center) {
                                Text("K", color = Color(0xFFF5E8EF), fontSize = 100.sp, fontWeight = FontWeight.Light)
                            }
                            Spacer(Modifier.height(24.dp))
                            Text("Kavya", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Medium)
                            Text("Avatar setup is the next milestone", color = Color.LightGray, fontSize = 13.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(if (micState.value) "Microphone permission granted" else "Tap the microphone to grant access", color = Color.LightGray, fontSize = 12.sp)
                            Spacer(Modifier.height(14.dp))
                            FilledIconButton(onClick = { if (!micState.value) micPermission.launch(Manifest.permission.RECORD_AUDIO) }, modifier = Modifier.size(76.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xFFB86B91))) {
                                Icon(if (micState.value) Icons.Default.Mic else Icons.Default.MicOff, contentDescription = "Microphone permission", tint = Color.White, modifier = Modifier.size(30.dp))
                            }
                            Spacer(Modifier.height(18.dp))
                            Text("Prototype 0.1 · On-device-first", color = Color(0xFF817A88), fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}
