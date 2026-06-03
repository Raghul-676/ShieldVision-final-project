package com.shieldvision.pro.ui.admin.cameras

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.shieldvision.pro.data.model.Camera
import com.shieldvision.pro.data.model.User
import com.shieldvision.pro.ui.theme.*
import com.shieldvision.pro.utils.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream

val MODEL_OPTIONS = listOf("intrusion", "fire", "violence")

@Composable
fun CamerasScreen(
    onViewCamera: (Int) -> Unit,
    okHttpClient: OkHttpClient,
    sessionManager: SessionManager,
    viewModel: CamerasViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var editCamera by remember { mutableStateOf<Camera?>(null) }
    var assignCamera by remember { mutableStateOf<Camera?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.successMsg) {
        if (state.successMsg != null) {
            kotlinx.coroutines.delay(2000)
            viewModel.clearMessages()
        }
    }

    Box(Modifier.fillMaxSize().background(Background)) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Camera Management", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("Add, configure and assign AI models", fontSize = 13.sp, color = TextSecondary)
                }
                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = Background)
                ) { Text("+ Add Camera", fontWeight = FontWeight.Bold) }
            }

            Spacer(Modifier.height(16.dp))

            if (state.isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AccentCyan)
                }
            } else {
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.drawVerticalScrollbar(listState)
                ) {
                    items(state.cameras) { cam ->
                        CameraCard(
                            camera        = cam,
                            okHttpClient  = okHttpClient,
                            sessionManager = sessionManager,
                            onView        = { onViewCamera(cam.id) },
                            onEdit        = { editCamera = cam },
                            onDelete      = { viewModel.deleteCamera(cam.id) },
                            onAssign      = { assignCamera = cam }
                        )
                    }
                }
            }
        }

        state.error?.let {
            Snackbar(modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp), containerColor = AccentRed) { Text(it, color = TextPrimary) }
        }
        state.successMsg?.let {
            Snackbar(modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp), containerColor = OnlineGreen) { Text(it, color = Background) }
        }
    }

    if (showAddDialog) {
        CameraFormDialog(
            title = "Add Camera",
            onDismiss = { showAddDialog = false },
            onSave = { name, rtsp, loc, models ->
                viewModel.addCamera(name, rtsp, loc, models)
                showAddDialog = false
            }
        )
    }

    editCamera?.let { cam ->
        CameraFormDialog(
            title = "Edit Camera",
            initialName = cam.name,
            initialRtsp = cam.rtspUrl,
            initialLocation = cam.location,
            initialModels = cam.models.map { it.modelType },
            onDismiss = { editCamera = null },
            onSave = { name, rtsp, loc, models ->
                viewModel.updateCamera(cam.id, name, rtsp, loc, cam.isActive, models)
                editCamera = null
            }
        )
    }

    assignCamera?.let { cam ->
        var assignedIds by remember { mutableStateOf<Set<Int>>(emptySet()) }
        LaunchedEffect(cam.id) {
            scope.launch {
                viewModel.loadAll()
                val users = viewModel.getCameraUsers(cam.id)
                assignedIds = users.map { it.userId }.toSet()
            }
        }
        AssignUsersDialog(
            cameraName  = cam.name,
            allUsers    = state.allUsers,
            assignedIds = assignedIds,
            onDismiss   = { assignCamera = null },
            onSave      = { ids -> viewModel.assignUsers(cam.id, ids); assignCamera = null }
        )
    }
}

@Composable
fun CameraCard(
    camera: Camera,
    okHttpClient: OkHttpClient,
    sessionManager: SessionManager,
    onView: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAssign: () -> Unit
) {
    val baseUrl = sessionManager.getBaseUrlBlocking() ?: "http://10.0.2.2:5001"
    val token   = sessionManager.getTokenBlocking() ?: ""
    val feedUrl = "$baseUrl/api/cameras/${camera.id}/feed?token=$token"

    var bitmap by remember(camera.id) { mutableStateOf<android.graphics.Bitmap?>(null) }

    // Live thumbnail — streams frames in background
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
        // Live feed thumbnail with overlaid name + location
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
                    Text("📷", fontSize = 32.sp)
                }
            }
            // Gradient overlay with camera info
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomStart)
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            colors = listOf(
                                androidx.compose.ui.graphics.Color.Transparent,
                                androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.75f)
                            )
                        )
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Column {
                    Text(camera.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = androidx.compose.ui.graphics.Color.White)
                    Text("📍 ${camera.location.ifBlank { "No location" }}", fontSize = 11.sp, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f))
                }
            }
            // Live badge
            Surface(
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                shape    = RoundedCornerShape(20.dp),
                color    = if (bitmap != null) OnlineGreen.copy(alpha = 0.85f) else OfflineGray.copy(alpha = 0.7f)
            ) {
                Text(
                    if (bitmap != null) "● LIVE" else "● OFFLINE",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    color    = androidx.compose.ui.graphics.Color.White
                )
            }
        }

        // Controls row
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            // Model badges
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                camera.models.forEach { model ->
                    val color = androidx.compose.ui.graphics.Color(when (model.modelType) {
                        "intrusion" -> 0xFF00B4D8; "fire" -> 0xFFFF6B35; else -> 0xFFEF233C
                    })
                    Surface(shape = RoundedCornerShape(6.dp), color = color.copy(alpha = 0.15f)) {
                        Text(model.modelType, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), fontSize = 11.sp, color = color)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onView, colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = Background), modifier = Modifier.height(36.dp)) {
                    Text("▶ View", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = onEdit, modifier = Modifier.height(36.dp)) {
                    Text("Edit", fontSize = 12.sp, color = TextPrimary)
                }
                OutlinedButton(onClick = onAssign, modifier = Modifier.height(36.dp)) {
                    Text("Assign", fontSize = 12.sp, color = TextPrimary)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Delete, null, tint = AccentRed)
                }
            }
        }
    }
}

@Composable
fun CameraFormDialog(
    title: String,
    initialName: String     = "",
    initialRtsp: String     = "",
    initialLocation: String = "",
    initialModels: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (String, String, String, List<String>) -> Unit
) {
    var name     by remember { mutableStateOf(initialName) }
    var rtsp     by remember { mutableStateOf(initialRtsp) }
    var location by remember { mutableStateOf(initialLocation) }
    val selectedModels = remember { mutableStateListOf<String>().also { it.addAll(initialModels) } }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = SurfaceCard,
        title = { Text(title, color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Camera Name") }, modifier = Modifier.fillMaxWidth(), colors = svOutlinedColors(), singleLine = true)
                OutlinedTextField(value = rtsp, onValueChange = { rtsp = it }, label = { Text("RTSP URL / Source") }, modifier = Modifier.fillMaxWidth(), colors = svOutlinedColors(), singleLine = true)
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location") }, modifier = Modifier.fillMaxWidth(), colors = svOutlinedColors(), singleLine = true)
                Text("AI Models", fontSize = 13.sp, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MODEL_OPTIONS.forEach { model ->
                        val checked = model in selectedModels
                        FilterChip(
                            selected = checked,
                            onClick  = { if (checked) selectedModels.remove(model) else selectedModels.add(model) },
                            label    = { Text(model, fontSize = 12.sp) },
                            colors   = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentCyan.copy(alpha = 0.2f),
                                selectedLabelColor     = AccentCyan
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank() && rtsp.isNotBlank()) onSave(name, rtsp, location, selectedModels.toList()) },
                colors  = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = Background)
            ) { Text("Save", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
fun AssignUsersDialog(
    cameraName: String,
    allUsers: List<User>,
    assignedIds: Set<Int>,
    onDismiss: () -> Unit,
    onSave: (List<Int>) -> Unit
) {
    val selected = remember(assignedIds) { mutableStateListOf<Int>().also { it.addAll(assignedIds) } }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = SurfaceCard,
        title = { Text("Assign Users to $cameraName", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                items(allUsers) { user ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = user.id in selected,
                            onCheckedChange = { checked ->
                                if (checked) selected.add(user.id) else selected.remove(user.id)
                            },
                            colors = CheckboxDefaults.colors(checkedColor = AccentCyan)
                        )
                        Column(Modifier.padding(start = 8.dp)) {
                            Text(user.username, fontSize = 14.sp, color = TextPrimary)
                            Text(user.email, fontSize = 12.sp, color = TextSecondary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selected.toList()) },
                colors  = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = Background)
            ) { Text("Save", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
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

fun Modifier.drawVerticalScrollbar(state: androidx.compose.foundation.lazy.LazyListState): Modifier =
    drawWithContent {
        drawContent()
        val totalItems    = state.layoutInfo.totalItemsCount
        if (totalItems == 0) return@drawWithContent
        val visibleItems  = state.layoutInfo.visibleItemsInfo
        if (visibleItems.size >= totalItems) return@drawWithContent
        val viewportH     = state.layoutInfo.viewportEndOffset.toFloat()
        val thumbH        = (visibleItems.size.toFloat() / totalItems) * viewportH
        val scrollOffset  = state.firstVisibleItemIndex.toFloat() / totalItems * viewportH
        val barW          = 4.dp.toPx()
        val barX          = size.width - barW - 2.dp.toPx()
        drawRoundRect(
            color        = androidx.compose.ui.graphics.Color(0xFF00B4D8),
            topLeft      = Offset(barX, scrollOffset),
            size         = Size(barW, thumbH.coerceAtLeast(24.dp.toPx())),
            cornerRadius = CornerRadius(2.dp.toPx())
        )
    }
