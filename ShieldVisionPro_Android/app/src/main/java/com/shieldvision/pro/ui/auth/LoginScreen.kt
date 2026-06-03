package com.shieldvision.pro.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.shieldvision.pro.ui.theme.*

@Composable
fun LoginScreen(
    onAdminLogin: () -> Unit,
    onUserLogin: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var serverUrl by remember { mutableStateOf(viewModel.getSavedUrl()) }
    var showServerConfig by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.navigateTo) {
        when (uiState.navigateTo) {
            "admin" -> onAdminLogin()
            "user"  -> onUserLogin()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Brand
            Text(
                text = "ShieldVision™",
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = AccentCyan
            )
            Text(
                text = "PRO SURVEILLANCE",
                fontSize = 11.sp,
                letterSpacing = 4.sp,
                color = TextSecondary,
                modifier = Modifier.padding(bottom = 40.dp)
            )

            // Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceCard)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Sign In", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username") },
                    leadingIcon = { Icon(Icons.Default.Person, null, tint = AccentCyan) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = svTextFieldColors(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    leadingIcon = { Icon(Icons.Default.Lock, null, tint = AccentCyan) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                null, tint = TextSecondary
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None
                                           else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                    colors = svTextFieldColors(),
                    singleLine = true
                )

                if (uiState.error != null) {
                    Text(uiState.error!!, color = AccentRed, fontSize = 13.sp)
                }

                Button(
                    onClick = { viewModel.login(username, password) },
                    enabled = !uiState.isLoading,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = Background)
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Background, strokeWidth = 2.dp)
                    } else {
                        Text("Sign In", fontWeight = FontWeight.Bold)
                    }
                }

                TextButton(
                    onClick = { showServerConfig = !showServerConfig },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("⚙ Server Config", color = TextSecondary, fontSize = 12.sp)
                }

                if (showServerConfig) {
                    OutlinedTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        label = { Text("Server URL") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = svTextFieldColors(),
                        singleLine = true
                    )
                    Button(
                        onClick = { viewModel.saveBaseUrl(serverUrl) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = Background)
                    ) {
                        Text("Save Server URL", fontWeight = FontWeight.Bold)
                    }
                    if (uiState.urlSaved) {
                        Text(
                            "✓ URL saved — restart app to apply",
                            color = OnlineGreen,
                            fontSize = 12.sp,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun svTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor   = AccentCyan,
    unfocusedBorderColor = SurfaceBorder,
    focusedLabelColor    = AccentCyan,
    unfocusedLabelColor  = TextSecondary,
    cursorColor          = AccentCyan,
    focusedTextColor     = TextPrimary,
    unfocusedTextColor   = TextPrimary
)
