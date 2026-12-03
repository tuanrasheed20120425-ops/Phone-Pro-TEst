package com.trd.phonepro

import android.os.Bundle
import android.telecom.Call
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

class InCallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true); setTurnScreenOn(true)
        setContent {
            var state by remember { mutableIntStateOf(ActiveCall.call?.state ?: Call.STATE_DISCONNECTED) }
            var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
            LaunchedEffect(Unit) { while (true) { state = ActiveCall.call?.state ?: Call.STATE_DISCONNECTED; now = System.currentTimeMillis(); delay(1000) } }
            val call = ActiveCall.call
            val name = call?.details?.handle?.schemeSpecificPart ?: "Unknown caller"
            Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF07102E), Color(0xFF1A3987), Color(0xFF5838A7)))).padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
                Text(if (state == Call.STATE_RINGING) "Incoming call" else "Phone Pro", color = Color.White.copy(alpha = .8f), fontSize = 15.sp)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(112.dp).background(Color.White.copy(alpha = .16f), CircleShape), contentAlignment = Alignment.Center) { Text(name.take(1).uppercase(), color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.height(22.dp)); Text(name, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
                    val connectedAt = call?.details?.connectTimeMillis ?: 0L
                    val elapsed = if (connectedAt > 0L && state == Call.STATE_ACTIVE) ((now - connectedAt).coerceAtLeast(0L) / 1000L) else 0L
                    Text(if (state == Call.STATE_RINGING) "Mobile call" else "%02d:%02d".format(elapsed / 60, elapsed % 60), color = Color.White.copy(alpha = .8f), fontSize = 16.sp)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    if (state == Call.STATE_RINGING) {
                        FilledIconButton(onClick = { call?.answer(android.telecom.VideoProfile.STATE_AUDIO_ONLY) }, modifier = Modifier.size(72.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xFF12C879))) { Icon(Icons.Default.Call, "Answer", tint = Color.White) }
                    }
                    FilledIconButton(onClick = { call?.disconnect(); finish() }, modifier = Modifier.size(72.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xFFE94355))) { Icon(Icons.Default.CallEnd, "End call", tint = Color.White) }
                }
            }
        }
    }
}
