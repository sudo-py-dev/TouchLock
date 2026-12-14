package com.touchlock.presentation.setup

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.touchlock.presentation.overlay.OverlayService
import com.touchlock.presentation.theme.TouchLockTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class SetupActivity : AppCompatActivity() {
    private val viewModel: SetupViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val theme by viewModel.appTheme.collectAsState()
            TouchLockTheme(selection = theme) {
                SetupScreen(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
        viewModel.onOverlayActiveStatusChanged(OverlayService.isRunning)
        OverlayService.setSetupVisible(true)
    }

    override fun onPause() {
        super.onPause()
        OverlayService.setSetupVisible(false)
    }
}
