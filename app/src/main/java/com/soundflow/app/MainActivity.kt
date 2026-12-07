package com.soundflow.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.soundflow.app.ui.MainViewModel
import com.soundflow.app.ui.SoundFlowRoot
import com.soundflow.app.ui.theme.SoundFlowTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SoundFlowTheme {
                SoundFlowRoot(viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Permissions are granted in system settings, so re-read them when we come back.
        viewModel.refreshSystem()
    }
}
