package com.chocho.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.chocho.studio.ui.ChoChoStudioScreen
import com.chocho.studio.ui.theme.ChoChoStudioTheme
import com.chocho.studio.viewmodel.ChoChoViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: ChoChoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val isDark = if (state.settings.autoDayNight) systemDark else state.theme.isDark
            ChoChoStudioTheme(isDark = isDark, accent = state.settings.accent) {
                ChoChoStudioScreen(viewModel = viewModel, isDark = isDark)
            }
        }
    }
}
