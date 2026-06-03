package com.shieldvision.pro.ui.admin.alerts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterList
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertsScreen(viewModel: AlertsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    var showFilters by remember { mutableStateOf(false) }
    var filterType by remember { mutableStateOf("") }
    var filterCamId by remember { mutableStateOf<Int?>(null) }

    Column(Modifier.fillMaxSize().background(Background).padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Alert Center", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text("${state.alerts.size} alerts", fontSize = 13.sp, color = TextSecondary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = { showFilters = !showFilters }) {
                    Icon(Icons.Default.FilterList, null, tint = if (showFilters) AccentCyan else TextSecondary)
                }
                TextButton(onClick = { viewModel.clearFilters(); filterType = ""; filterCamId = null }) {
                    Text("Clear", color = TextSecondary, fontSize = 13.sp)
                }
            }
        }

        // Filter panel
        if (showFilters) {
            Spacer(Modifier.height(12.dp))
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(SurfaceCard).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Filters", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)

                // Alert type chips
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("", "intrusion", "fire", "violence").forEach { type ->
                        FilterChip(
                            selected = filterType == type,
                            onClick  = {
                                filterType = type
                                viewModel.applyFilters(filterCamId, type.ifBlank { null }, null, null)
                            },
                            label = { Text(if (type.isBlank()) "All" else type, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentCyan.copy(alpha = 0.2f),
                                selectedLabelColor     = AccentCyan
                            )
                        )
                    }
                }

                // Camera dropdown
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
                        value = state.cameras.find { it.id == filterCamId }?.name ?: "All Cameras",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Camera") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        colors = svOutlinedColors()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.background(SurfaceCard)) {
                        DropdownMenuItem(text = { Text("All Cameras", color = TextPrimary) }, onClick = {
                            filterCamId = null
                            viewModel.applyFilters(null, filterType.ifBlank { null }, null, null)
                            expanded = false
                        })
                        state.cameras.forEach { cam ->
                            DropdownMenuItem(text = { Text(cam.name, color = TextPrimary) }, onClick = {
                                filterCamId = cam.id
                                viewModel.applyFilters(cam.id, filterType.ifBlank { null }, null, null)
                                expanded = false
                            })
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        if (state.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AccentCyan)
            }
        } else if (state.alerts.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No alerts found", color = TextSecondary)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.alerts, key = { "${it.id}_${it.timestamp}" }) { alert ->
                    AlertCard(alert = alert, onDelete = { viewModel.deleteAlert(alert.id) })
                }
            }
        }
    }
}

@Composable
fun AlertCard(alert: Alert, onDelete: () -> Unit) {
    val color = androidx.compose.ui.graphics.Color(alert.alertType.toAlertColor())
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceCard)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(shape = RoundedCornerShape(8.dp), color = color.copy(alpha = 0.15f), modifier = Modifier.size(44.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Text(alert.alertType.toAlertEmoji(), fontSize = 20.sp)
            }
        }

        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(alert.cameraName, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(4.dp), color = color.copy(alpha = 0.15f)) {
                    Text(alert.alertType.uppercase(), modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 10.sp, color = color, fontWeight = FontWeight.Bold)
                }
                if (alert.roiTriggered) {
                    Surface(shape = RoundedCornerShape(4.dp), color = AccentOrange.copy(alpha = 0.15f)) {
                        Text("ROI", modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 10.sp, color = AccentOrange)
                    }
                }
            }
            Text(alert.timestamp.toLocalTimeDisplay(), fontSize = 11.sp, color = TextSecondary)
        }

        Column(horizontalAlignment = Alignment.End) {
            alert.confidence?.let {
                Text(it.toConfidencePercent(), fontSize = 13.sp, color = AccentLime, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Delete, null, tint = AccentRed, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun svOutlinedColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor   = AccentCyan,
    unfocusedBorderColor = SurfaceBorder,
    focusedLabelColor    = AccentCyan,
    unfocusedLabelColor  = TextSecondary,
    cursorColor          = AccentCyan,
    focusedTextColor     = TextPrimary,
    unfocusedTextColor   = TextPrimary
)
