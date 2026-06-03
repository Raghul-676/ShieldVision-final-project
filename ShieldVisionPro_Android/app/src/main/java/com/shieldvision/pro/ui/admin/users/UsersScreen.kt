package com.shieldvision.pro.ui.admin.users

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.shieldvision.pro.data.model.User
import com.shieldvision.pro.ui.theme.*
import java.io.File

@Composable
fun UsersScreen(viewModel: UsersViewModel = hiltViewModel()) {
    val state   by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }

    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            val inputStream = context.contentResolver.openInputStream(it)
            val tempFile = File(context.cacheDir, "import.csv")
            tempFile.outputStream().use { out -> inputStream?.copyTo(out) }
            viewModel.bulkImport(tempFile)
        }
    }

    Box(Modifier.fillMaxSize().background(Background)) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("User Management", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("Create users or bulk import via CSV", fontSize = 13.sp, color = TextSecondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { csvLauncher.launch("text/*") }) {
                        Icon(Icons.Default.Upload, null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("CSV", color = TextSecondary, fontSize = 13.sp)
                    }
                    Button(
                        onClick = { showAddDialog = true },
                        colors  = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = Background)
                    ) { Text("+ Add User", fontWeight = FontWeight.Bold) }
                }
            }

            Spacer(Modifier.height(16.dp))

            // CSV format hint
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape    = RoundedCornerShape(8.dp),
                color    = SurfaceCard
            ) {
                Text(
                    "📋 CSV Format: username,email,password",
                    modifier = Modifier.padding(12.dp),
                    fontSize = 12.sp, color = TextSecondary
                )
            }

            Spacer(Modifier.height(12.dp))

            if (state.isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AccentCyan)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.users) { user ->
                        UserRow(
                            user     = user,
                            onToggle = { viewModel.toggleUser(user.id) },
                            onDelete = { viewModel.deleteUser(user.id) }
                        )
                    }
                }
            }
        }

        state.error?.let {
            Snackbar(modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp), containerColor = AccentRed) {
                Text(it, color = TextPrimary)
            }
        }
        state.successMsg?.let {
            Snackbar(modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp), containerColor = OnlineGreen) {
                Text(it, color = Background)
            }
        }
    }

    if (showAddDialog) {
        AddUserDialog(
            onDismiss = { showAddDialog = false },
            onSave    = { username, email, password ->
                viewModel.createUser(username, email, password)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun UserRow(user: User, onToggle: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceCard)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Avatar
        Surface(
            modifier = Modifier.size(40.dp),
            shape    = RoundedCornerShape(20.dp),
            color    = AccentCyan.copy(alpha = 0.15f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(user.username.first().uppercaseChar().toString(), color = AccentCyan, fontWeight = FontWeight.Bold)
            }
        }

        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(user.username, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Text(user.email, fontSize = 12.sp, color = TextSecondary)
            Text(user.createdAt.take(10), fontSize = 11.sp, color = TextSecondary)
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (user.isActive) OnlineGreen.copy(alpha = 0.15f) else OfflineGray.copy(alpha = 0.15f)
        ) {
            Text(
                if (user.isActive) "Active" else "Disabled",
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                fontSize = 11.sp,
                color    = if (user.isActive) OnlineGreen else OfflineGray
            )
        }

        Spacer(Modifier.width(8.dp))

        TextButton(onClick = onToggle) {
            Text(if (user.isActive) "Disable" else "Enable", fontSize = 12.sp, color = AccentCyan)
        }

        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, null, tint = AccentRed)
        }
    }
}

@Composable
fun AddUserDialog(onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    var username by remember { mutableStateOf("") }
    var email    by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = SurfaceCard,
        title = { Text("Add User", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, modifier = Modifier.fillMaxWidth(), colors = svOutlinedColors(), singleLine = true)
                OutlinedTextField(value = email,    onValueChange = { email = it },    label = { Text("Email") },    modifier = Modifier.fillMaxWidth(), colors = svOutlinedColors(), singleLine = true)
                OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, modifier = Modifier.fillMaxWidth(), colors = svOutlinedColors(), singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = { if (username.isNotBlank() && email.isNotBlank() && password.isNotBlank()) onSave(username, email, password) },
                colors  = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = Background)
            ) { Text("Create", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) } }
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
