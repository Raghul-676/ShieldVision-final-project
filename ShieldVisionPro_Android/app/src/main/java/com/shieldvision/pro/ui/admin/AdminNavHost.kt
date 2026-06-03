package com.shieldvision.pro.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.shieldvision.pro.ui.Routes
import com.shieldvision.pro.ui.admin.alerts.AlertsScreen
import com.shieldvision.pro.ui.admin.cameras.CamerasScreen
import com.shieldvision.pro.ui.admin.dashboard.AdminDashboardScreen
import com.shieldvision.pro.ui.admin.users.UsersScreen
import com.shieldvision.pro.ui.auth.LoginViewModel
import com.shieldvision.pro.ui.theme.*
import com.shieldvision.pro.utils.SessionManager
import okhttp3.OkHttpClient

data class AdminTab(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
fun AdminNavHost(
    onCameraView: (Int) -> Unit,
    onLogout: () -> Unit,
    okHttpClient: OkHttpClient,
    sessionManager: SessionManager
) {
    val navController = rememberNavController()
    val loginViewModel: LoginViewModel = hiltViewModel()
    var showLogoutDialog by remember { mutableStateOf(false) }

    val tabs = listOf(
        AdminTab(Routes.ADMIN_DASHBOARD, "Dashboard", Icons.Default.Dashboard),
        AdminTab(Routes.ADMIN_CAMERAS,   "Cameras",   Icons.Default.Videocam),
        AdminTab(Routes.ADMIN_USERS,     "Users",     Icons.Default.People),
        AdminTab(Routes.ADMIN_ALERTS,    "Alerts",    Icons.Default.NotificationsActive)
    )

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor   = SurfaceCard,
            title = { Text("Sign Out", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text  = { Text("Are you sure you want to sign out?", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        loginViewModel.logout()
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed)
                ) { Text("Sign Out", color = TextPrimary) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    Scaffold(
        containerColor = Background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceCard)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ShieldVision™ Pro",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AccentCyan
                )
                IconButton(onClick = { showLogoutDialog = true }) {
                    Icon(Icons.Default.Logout, contentDescription = "Sign Out", tint = TextSecondary)
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = SurfaceCard, tonalElevation = 0.dp) {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDest = navBackStackEntry?.destination
                tabs.forEach { tab ->
                    val selected = currentDest?.hierarchy?.any { it.route == tab.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick  = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState    = true
                            }
                        },
                        icon  = { Icon(tab.icon, null) },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor   = AccentCyan,
                            selectedTextColor   = AccentCyan,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor      = AccentCyan.copy(alpha = 0.15f)
                        )
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController    = navController,
            startDestination = Routes.ADMIN_DASHBOARD,
            modifier         = Modifier.padding(padding)
        ) {
            composable(Routes.ADMIN_DASHBOARD) { AdminDashboardScreen() }
            composable(Routes.ADMIN_CAMERAS)   { CamerasScreen(onViewCamera = onCameraView, okHttpClient = okHttpClient, sessionManager = sessionManager) }
            composable(Routes.ADMIN_USERS)     { UsersScreen() }
            composable(Routes.ADMIN_ALERTS)    { AlertsScreen() }
        }
    }
}
