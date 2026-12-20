package com.example.blockify

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.blockify.ui.BlockifyApp
import com.example.blockify.ui.BlockifyViewModel
import com.example.blockify.ui.theme.BlockifyTheme

class MainActivity : ComponentActivity() {

    private val viewModel: BlockifyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        viewModel.applyPendingCloakOnStart(this)
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            BlockifyTheme(themeId = uiState.selectedTheme) {
                BlockifyApp(viewModel = viewModel)
            }
        }
    }
}
