package com.shieldvision.pro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.shieldvision.pro.ui.AppNavigation
import com.shieldvision.pro.ui.theme.ShieldVisionTheme
import com.shieldvision.pro.utils.SessionManager
import dagger.hilt.android.AndroidEntryPoint
import okhttp3.OkHttpClient
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var sessionManager: SessionManager
    @Inject lateinit var okHttpClient: OkHttpClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShieldVisionTheme {
                AppNavigation(
                    sessionManager = sessionManager,
                    okHttpClient   = okHttpClient
                )
            }
        }
    }
}
