package com.shieldvision.pro.ui

import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.compose.runtime.*
import androidx.navigation.compose.*
import com.shieldvision.pro.ui.admin.AdminNavHost
import com.shieldvision.pro.ui.auth.LoginScreen
import com.shieldvision.pro.ui.user.UserNavHost
import com.shieldvision.pro.ui.user.cameraview.CameraViewScreen
import com.shieldvision.pro.utils.SessionManager
import okhttp3.OkHttpClient

@Composable
fun AppNavigation(
    sessionManager: SessionManager,
    okHttpClient: OkHttpClient
) {
    val navController = rememberNavController()

    // Determine start destination based on saved session
    val startDest = remember {
        when {
            !sessionManager.isLoggedIn()          -> Routes.LOGIN
            sessionManager.getRoleBlocking() == "admin" -> "admin_host"
            else                                  -> "user_host"
        }
    }

    NavHost(navController = navController, startDestination = startDest) {

        composable(Routes.LOGIN) {
            LoginScreen(
                onAdminLogin = {
                    navController.navigate("admin_host") {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                onUserLogin = {
                    navController.navigate("user_host") {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                }
            )
        }

        composable("admin_host") {
            AdminNavHost(
                onCameraView   = { cameraId -> navController.navigate(Routes.cameraView(cameraId)) },
                onLogout       = { navController.navigate(Routes.LOGIN) { popUpTo("admin_host") { inclusive = true } } },
                okHttpClient   = okHttpClient,
                sessionManager = sessionManager
            )
        }

        composable("user_host") {
            UserNavHost(
                onCameraClick  = { cameraId -> navController.navigate(Routes.cameraView(cameraId)) },
                onLogout       = { navController.navigate(Routes.LOGIN) { popUpTo("user_host") { inclusive = true } } },
                okHttpClient   = okHttpClient,
                sessionManager = sessionManager
            )
        }

        composable(
            route = Routes.CAMERA_VIEW,
            arguments = listOf(navArgument("cameraId") { type = NavType.StringType })
        ) {
            val isAdmin = sessionManager.getRoleBlocking() == "admin"
            CameraViewScreen(
                onBack       = { navController.popBackStack() },
                okHttpClient = okHttpClient,
                isAdmin      = isAdmin
            )
        }
    }
}
