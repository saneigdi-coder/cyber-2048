package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.Cyber2048ViewModel
import com.example.ui.Cyber2048Screen
import com.example.ui.theme.Cyber2048Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            Cyber2048Theme {
                val viewModel: Cyber2048ViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                Cyber2048Screen(
                    uiState = uiState,
                    onSwipe = viewModel::onSwipe,
                    onUndo = { viewModel.undo(this@MainActivity) },
                    onDismissUndoAdError = viewModel::dismissUndoAdError,
                    onRequestNewGame = viewModel::requestNewGame,
                    onConfirmNewGame = viewModel::confirmNewGame,
                    onDismissRestartConfirmation = viewModel::dismissRestartConfirmation,
                    onContinueAfterWin = viewModel::continueAfterWin,
                    onOpenSettings = viewModel::openSettings,
                    onCloseSettings = viewModel::closeSettings,
                    onToggleSound = viewModel::toggleSound,
                    onToggleVibration = viewModel::toggleVibration,
                    onSelectAnimationSpeed = viewModel::setAnimationSpeed,
                )
            }
        }
    }
}
