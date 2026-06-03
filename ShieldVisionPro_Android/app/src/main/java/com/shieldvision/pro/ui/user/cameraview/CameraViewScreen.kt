package com.shieldvision.pro.ui.user.cameraview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.shieldvision.pro.data.model.SseAlert
import com.shieldvision.pro.ui.theme.*
import com.shieldvision.pro.utils.toAlertColor
import com.shieldvision.pro.utils.toAlertEmoji
import com.shieldvision.pro.utils.toConfidencePercent
import com.shieldvision.pro.utils.toLocalTimeDisplay
import okhttp3.OkHttpClient
import javax.inject.Inject

@Composable
fun CameraViewScreen(
    onBack: () -> Unit,
    okHttpClient: OkHttpClient,
    isAdmin: Boolean = true,
    viewModel: CameraViewViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var drawMode by remember { mutableStateOf(false) }
    var selectedModel by remember { mutableStateOf("intrusion") }
    var roiMap by remember { mutableStateOf<Map<String, List<Float>>>(emptyMap()) }

    // Flash red border on new alert
    var alertFlash by remember { mutableStateOf(false) }
    LaunchedEffect(state.alerts.size) {
        if (state.alerts.isNotEmpty()) {
            alertFlash = true
            kotlinx.coroutines.delay(3000)
            alertFlash = false
        }
    }

    Column(Modifier.fillMaxSize().background(Background)) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceCard)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, null, tint = TextPrimary)
            }
            Column(Modifier.weight(1f)) {
                Text(state.camera?.name ?: "Camera", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text("📍 ${state.camera?.location?.ifBlank { "No location" } ?: ""}", fontSize = 12.sp, color = TextSecondary)
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (state.isStreaming) OnlineGreen.copy(alpha = 0.15f) else OfflineGray.copy(alpha = 0.15f)
            ) {
                Text(
                    if (state.isStreaming) "● LIVE" else "● OFFLINE",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    color    = if (state.isStreaming) OnlineGreen else OfflineGray
                )
            }
        }

        Row(Modifier.fillMaxSize()) {
            // Video panel (left / top on landscape)
            Column(Modifier.weight(1.5f)) {
                // Video + ROI overlay
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(0.dp))
                        .background(if (alertFlash) AccentRed.copy(alpha = 0.15f) else Background)
                ) {
                    if (state.isStreaming) {
                        MjpegView(
                            url          = state.streamUrl,
                            okHttpClient = okHttpClient,
                            modifier     = Modifier.fillMaxSize()
                        )
                        // ROI overlay on top
                        val cam = state.camera
                        if (cam != null) {
                            RoiOverlay(
                                modifier    = Modifier.fillMaxSize(),
                                drawMode    = drawMode,
                                existingRoi = roiMap[selectedModel],
                                modelType   = selectedModel,
                                onRoiDrawn  = { roi ->
                                    roiMap = roiMap + (selectedModel to roi)
                                    viewModel.setRoi(selectedModel, roi)
                                    drawMode = false
                                }
                            )
                        }
                    } else {
                        Box(Modifier.fillMaxSize().background(SurfaceCard), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("📷", fontSize = 48.sp)
                                Text("AWAITING STREAM", fontSize = 14.sp, color = AccentCyan, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                                Text("Tap Start Stream to begin", fontSize = 12.sp, color = TextSecondary)
                            }
                        }
                    }
                }

                // Stream controls
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.isStreaming) {
                        Button(
                            onClick = { viewModel.stopStream() },
                            colors  = ButtonDefaults.buttonColors(containerColor = AccentRed),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Stop, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Stop")
                        }

                        // ROI controls — admin only
                        if (isAdmin) {
                            val models = state.camera?.models?.map { it.modelType } ?: emptyList()
                            if (models.isNotEmpty()) {
                                var expanded by remember { mutableStateOf(false) }
                                Box {
                                    OutlinedButton(onClick = { expanded = true }) {
                                        Text(selectedModel, fontSize = 12.sp, color = AccentCyan)
                                    }
                                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.background(SurfaceCard)) {
                                        models.forEach { m ->
                                            DropdownMenuItem(text = { Text(m, color = TextPrimary) }, onClick = { selectedModel = m; expanded = false })
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { drawMode = !drawMode },
                                    modifier = Modifier.background(if (drawMode) AccentCyan.copy(alpha = 0.2f) else SurfaceCard, RoundedCornerShape(8.dp))
                                ) {
                                    Icon(Icons.Default.Draw, null, tint = if (drawMode) AccentCyan else TextSecondary)
                                }
                                TextButton(onClick = {
                                    roiMap = roiMap - selectedModel
                                    viewModel.setRoi(selectedModel, null)
                                }) { Text("Clear ROI", fontSize = 12.sp, color = TextSecondary) }
                            }
                        }
                    }
                }

                // AI models active
                state.camera?.models?.let { models ->
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        models.forEach { model ->
                            val color = androidx.compose.ui.graphics.Color(model.modelType.let {
                                when (it) { "intrusion" -> 0xFF00B4D8; "fire" -> 0xFFFF6B35; else -> 0xFFEF233C }
                            })
                            Surface(shape = RoundedCornerShape(6.dp), color = color.copy(alpha = 0.15f)) {
                                Text(
                                    "${model.modelType.toAlertEmoji()} ${model.modelType}",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    fontSize = 11.sp, color = color
                                )
                            }
                        }
                    }
                }
            }

            // Alert sidebar
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(SurfaceCard)
                    .padding(12.dp)
            ) {
                Text("🚨 Camera Alerts", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Spacer(Modifier.height(8.dp))

                val allAlerts = state.alerts
                    .filter { it.cameraId == state.camera?.id }
                    .take(40)

                if (allAlerts.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No alerts yet", color = TextSecondary, fontSize = 12.sp)
                    }
                } else {
                    val listState = rememberLazyListState()
                    LaunchedEffect(allAlerts.size) {
                        if (allAlerts.isNotEmpty()) listState.animateScrollToItem(0)
                    }
                    LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(allAlerts) { alert ->
                            CameraAlertItem(alert)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CameraAlertItem(alert: SseAlert) {
    val color = androidx.compose.ui.graphics.Color(alert.alertType.toAlertColor())
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.08f))
            .padding(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Surface(shape = RoundedCornerShape(4.dp), color = color.copy(alpha = 0.2f)) {
                Text(
                    "${alert.alertType.toAlertEmoji()} ${alert.alertType.uppercase()}",
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    fontSize = 10.sp, color = color, fontWeight = FontWeight.Bold
                )
            }
            alert.confidence?.let {
                Text(it.toConfidencePercent(), fontSize = 11.sp, color = AccentLime, fontWeight = FontWeight.Bold)
            }
        }
        Text(alert.timestamp.toLocalTimeDisplay(), fontSize = 10.sp, color = TextSecondary, modifier = Modifier.padding(top = 2.dp))
    }
}

private fun String.toAlertEmoji() = when (this) {
    "intrusion" -> "🛡️"; "fire" -> "🔥"; "violence" -> "🥊"; else -> "⚠️"
}
