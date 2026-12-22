package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.GameViewModel
import com.example.game.ScreenRoute
import com.example.ui.FightScreen
import com.example.ui.SelectScreen
import com.example.ui.TitleScreen
import com.example.ui.theme.FuryClashTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            FuryClashTheme {
                val viewModel: GameViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                Crossfade(
                    targetState = uiState.screen,
                    animationSpec = tween(220),
                    label = "screen_crossfade",
                ) { screen ->
                    when (screen) {
                        ScreenRoute.TITLE -> TitleScreen(
                            uiState = uiState,
                            onSelectMode = viewModel::selectMode,
                            onSelectDifficulty = viewModel::selectDifficulty,
                            onToggleSound = viewModel::toggleSound,
                            onEnterArena = viewModel::navigateToSelect,
                        )
                        ScreenRoute.SELECT -> SelectScreen(
                            uiState = uiState,
                            onBack = viewModel::navigateHome,
                            onSelectFighter = viewModel::selectFighter,
                            onSelectWeapon = viewModel::selectWeapon,
                            onSelectOpponent = viewModel::selectOpponent,
                            onSelectStage = viewModel::selectStage,
                            onStartFight = viewModel::startMatch,
                        )
                        ScreenRoute.FIGHT -> FightScreen(
                            match = uiState.match,
                            soundEnabled = uiState.stats.soundEnabled,
                            viewModel = viewModel,
                        )
                    }
                }
            }
        }
    }
}
