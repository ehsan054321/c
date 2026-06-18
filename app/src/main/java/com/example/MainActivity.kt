package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.ui.DialerViewModel
import com.example.ui.screens.ActiveCallScreen
import com.example.ui.screens.MainDialerScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            // Sleek obsidian dark by default, customizable by the user
            var isDarkMode by remember { mutableStateOf(true) }

            val viewModel: DialerViewModel by viewModels()
            val isCallActive by viewModel.isCallActive.collectAsState()

            MyApplicationTheme(darkTheme = isDarkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AnimatedContent(
                        targetState = isCallActive,
                        transitionSpec = {
                            (fadeIn() + scaleIn(initialScale = 0.95f)).togetherWith(fadeOut())
                        },
                        label = "CallSessionTransitions"
                    ) { active ->
                        if (active) {
                            ActiveCallScreen(viewModel = viewModel)
                        } else {
                            MainDialerScreen(
                                viewModel = viewModel,
                                isDarkMode = isDarkMode,
                                onToggleTheme = { isDarkMode = !isDarkMode }
                            )
                        }
                    }
                }
            }
        }
    }
}
