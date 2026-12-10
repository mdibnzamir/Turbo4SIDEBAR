package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.example.ui.main.MainViewModel
import com.example.ui.main.TurboSideApp
import com.example.ui.theme.TurboSideTheme

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_START_TAB = "extra_start_tab"
    }

    private val viewModel: MainViewModel by viewModels()
    private var requestedTab by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestedTab = intent?.getIntExtra(EXTRA_START_TAB, 0) ?: 0

        setContent {
            TurboSideTheme {
                TurboSideApp(
                    viewModel = viewModel,
                    initialTab = requestedTab
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requestedTab = intent.getIntExtra(EXTRA_START_TAB, 0)
    }
}
