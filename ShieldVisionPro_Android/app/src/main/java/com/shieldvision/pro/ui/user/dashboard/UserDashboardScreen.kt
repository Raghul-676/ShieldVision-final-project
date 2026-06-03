package com.shieldvision.pro.ui.user.dashboard

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.shieldvision.pro.data.model.Camera
import com.shieldvision.pro.ui.theme.*
import com.shieldvision.pro.utils.SessionManager
import com.shieldvision.pro.utils.toAlertColor
import com.shieldvision.pro.utils.toAlertEmoji
import com.shieldvision.pro.utils.toConfidencePercent
import com.shieldvision.pro.utils.toLocalTimeDisplay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream

@Composable
fun UserDashboardScreen(
    onCameraClick: (Int) -> Unit,
    okHttpClient: OkHttpClient,
    sessionManager: SessionManager,
    viewModel: UserDashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()

    // Scroll to alerts section when new alert arrives
    LaunchedEffect(state.alerts.size) {
        if (state.alerts.isNotEmpty() && !state.isLoading) {
            val alertSectionIndex = state.cameras.size + 1
            listState.animateScrollToItem(alertSectionIndex)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().background(Background).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("My Surveillance", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text("Live feeds from your assigned cameras", fontSize = 13.sp, color = TextSecondary)
            Spacer(Modifier.height(8.dp))
        }

        if (state.isLoading) {
            item {
                Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AccentCyan)
                }
            }
        } else {
            if (state.cameras.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(SurfaceCard).padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No cameras assigned yet.\nContact your administrator.", color = TextSecondary, fontSize = 14.sp)
                    }
                }
            } else {
                items(state.cameras) { cam ->
                    UserLiveCameraCard(
                        camera        = cam,
                        okHttpClient  = okHttpClient,
                        sessionManager = sessionManager,
                        onClick       = { onCameraClick(cam.id) }
                    )
                }
            }

            // Alert feed
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(SurfaceCard).padding(16.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("🚨 My Alert Feed", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Surface(shape = RoundedCornerShape(20.dp), color = OnlineGreen.copy(alpha = 0.15f)) {
                            Text("LIVE", modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), fontSize = 10.sp, color = OnlineGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(12.dp))

                    val displayAlerts = state.alerts.take(50)

                    if (displayAlerts.isEmpty()) {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text("No alerts yet", color = TextSecondary, fontSize = 13.sp)
                        }
                    } else {
                        displayAlerts.forEach { alert ->
                            val color = Color(alert.alertType.toAlertColor())
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(alert.cameraName, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                                    Text(alert.timestamp.toLocalTimeDisplay(), fontSize = 11.sp, color = TextSecondary)
                                }
                                Surface(shape = RoundedCornerShape(6.dp), color = color.copy(alpha = 0.15f)) {
                                    Text(
                                        "${alert.alertType.toAlertEmoji()} ${alert.alertType.uppercase()}",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        fontSize = 11.sp, color = color, fontWeight = FontWeight.Bold
                                    )
                                }
                                alert.confidence?.let {
                                    Text(it.toConfidencePercent(), fontSize = 11.sp, color = AccentLime, modifier = Modifier.padding(start = 8.dp))
                                }
                            }
                            HorizontalDivider(color = SurfaceBorder, thickness = 0.5.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UserLiveCameraCard(
    camera: Camera,
    okHttpClient: OkHttpClient,
    sessionManager: SessionManager,
    onClick: () -> Unit
) {
    val baseUrl = sessionManager.getBaseUrlBlocking() ?: "http://10.0.2.2:5001"
    val token   = sessionManager.getTokenBlocking() ?: ""
    val feedUrl = "$baseUrl/api/cameras/${camera.id}/feed?token=$token"

    var bitmap by remember(camera.id) { mutableStateOf<android.graphics.Bitmap?>(null) }

    LaunchedEffect(feedUrl) {
        withContext(Dispatchers.IO) {
            try {
                val response = okHttpClient.newCall(Request.Builder().url(feedUrl).build()).execute()
                val stream   = response.body?.byteStream() ?: return@withContext
                val buf      = ByteArrayOutputStream()
                var prev     = -1
                var inJpeg   = false
                while (isActive) {
                    val b = stream.read()
                    if (b == -1) break
                    if (!inJpeg) {
                        if (prev == 0xFF && b == 0xD8) { inJpeg = true; buf.reset(); buf.write(0xFF); buf.write(0xD8) }
                    } else {
                        buf.write(b)
                        if (prev == 0xFF && b == 0xD9) {
                            val bytes = buf.toByteArray()
                            val bmp   = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            if (bmp != null) withContext(Dispatchers.Main) { bitmap = bmp }
                            buf.reset(); inJpeg = false
                        }
                        if (buf.size() > 2_000_000) { buf.reset(); inJpeg = false }
                    }
                    prev = b
                }
            } catch (_: Exception) {}
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceCard)
    ) {
        // Live feed
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Background)
        ) {
            if (bitmap != null) {
                Image(
                    bitmap             = bitmap!!.asImageBitmap(),
                    contentDescription = camera.name,
                    modifier           = Modifier.fillMaxSize(),
                    contentScale       = ContentScale.Crop
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AccentCyan, modifier = Modifier.size(32.dp))
                }
            }
            // Gradient + info overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomStart)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Column {
                    Text(camera.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("📍 ${camera.location.ifBlank { "No location" }}", fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f))
                }
            }
            // LIVE badge
            Surface(
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                shape    = RoundedCornerShape(20.dp),
                color    = if (bitmap != null) OnlineGreen.copy(alpha = 0.85f) else OfflineGray.copy(alpha = 0.7f)
            ) {
                Text(
                    if (bitmap != null) "● LIVE" else "● CONNECTING",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White
                )
            }
        }

        // Model badges only — no edit/assign/delete controls
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            camera.models.forEach { model ->
                val color = Color(when (model.modelType) {
                    "intrusion" -> 0xFF00B4D8; "fire" -> 0xFFFF6B35; else -> 0xFFEF233C
                })
                Surface(shape = RoundedCornerShape(6.dp), color = color.copy(alpha = 0.15f)) {
                    Text(model.modelType, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), fontSize = 11.sp, color = color)
                }
            }
        }
    }
}
