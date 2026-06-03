package com.shieldvision.pro.ui.admin.dashboard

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.shieldvision.pro.data.model.Alert
import com.shieldvision.pro.ui.theme.*
import com.shieldvision.pro.utils.toAlertColor
import com.shieldvision.pro.utils.toAlertEmoji
import com.shieldvision.pro.utils.toConfidencePercent
import com.shieldvision.pro.utils.toLocalTimeDisplay

@Composable
fun AdminDashboardScreen(viewModel: AdminDashboardViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Background).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Command Center", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text("System overview and real-time activity", fontSize = 13.sp, color = TextSecondary)
            Spacer(Modifier.height(8.dp))
        }

        // Stats row
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("📷", "Cameras",  state.stats.totalCameras.toString(), Modifier.weight(1f))
                StatCard("👥", "Users",    state.stats.totalUsers.toString(),   Modifier.weight(1f))
                StatCard("🚨", "Alerts",   state.stats.totalAlerts.toString(),  Modifier.weight(1f))
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("🛡️", "Intrusion", state.stats.intrusion.toString(), Modifier.weight(1f), IntrusionColor)
                StatCard("🔥", "Fire",      state.stats.fire.toString(),      Modifier.weight(1f), FireColor)
                StatCard("🥊", "Violence",  state.stats.violence.toString(),  Modifier.weight(1f), ViolenceColor)
            }
        }

        // Alert feed — newest first, live SSE prepended automatically
        item {
            SectionCard(title = "🚨 Alert Feed") {
                if (state.alerts.isEmpty()) {
                    EmptyState("No alerts yet")
                } else {
                    val alertListState = rememberLazyListState()
                    LaunchedEffect(state.alerts.size) {
                        alertListState.animateScrollToItem(0)
                    }
                    LazyColumn(
                        state    = alertListState,
                        modifier = Modifier.heightIn(max = 400.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        items(state.alerts) { AlertRow(it) }
                    }
                }
            }
        }
    }
}

@Composable
fun StatCard(emoji: String, label: String, value: String, modifier: Modifier, valueColor: androidx.compose.ui.graphics.Color = AccentCyan) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceCard)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = valueColor)
        Text("$emoji $label", fontSize = 11.sp, color = TextSecondary)
    }
}

@Composable
fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceCard)
            .padding(16.dp)
    ) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
fun AlertRow(alert: Alert) {
    val color = androidx.compose.ui.graphics.Color(alert.alertType.toAlertColor())
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(alert.cameraName, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
            Text(alert.timestamp.toLocalTimeDisplay(), fontSize = 11.sp, color = TextSecondary)
        }
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = color.copy(alpha = 0.15f)
        ) {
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

@Composable
fun EmptyState(text: String) {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text, color = TextSecondary, fontSize = 13.sp)
    }
}
