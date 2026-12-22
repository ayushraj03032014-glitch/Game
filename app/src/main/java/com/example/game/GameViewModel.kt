package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PlayerStats
import com.example.data.PreferencesRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AppUiState(
    val screen: ScreenRoute = ScreenRoute.TITLE,
    val mode: GameMode = GameMode.ARCADE,
    val selectedPlayerIndex: Int = 0,
    val selectedWeapon: WeaponType = WeaponType.KATANA,
    val selectedOpponentIndex: Int = 1,
    val selectedStage: StageId = StageId.CRIMSON_DOJO,
    val difficulty: Difficulty = Difficulty.FIGHTER,
    val stats: PlayerStats = PlayerStats(),
    val match: MatchState = MatchState(),
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = PreferencesRepository(application)
    val audio = GameAudio()

    private val _haptics = MutableSharedFlow<GameEngine.HapticEvent>(extraBufferCapacity = 16)
    val haptics: SharedFlow<GameEngine.HapticEvent> = _haptics.asSharedFlow()

    private val engine = GameEngine(
        audio = audio,
        onHapticEvent = { event -> _haptics.tryEmit(event) },
        onMatchFinished = { playerWon, bestCombo ->
            viewModelScope.launch {
                prefs.recordMatchResult(playerWon)
                prefs.recordBestCombo(bestCombo)
            }
        },
        onNewComboRecord = { combo ->
            viewModelScope.launch {
                prefs.recordBestCombo(combo)
            }
        },
    )

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    @Volatile
    private var controlsState = InputControlsState()

    init {
        viewModelScope.launch {
            prefs.statsFlow.collect { stats ->
                audio.enabled = stats.soundEnabled
                _uiState.update { it.copy(stats = stats, difficulty = stats.difficulty) }
            }
        }
    }

    fun selectMode(mode: GameMode) {
        audio.playUiTap()
        _uiState.update { it.copy(mode = mode) }
    }

    fun selectDifficulty(difficulty: Difficulty) {
        audio.playUiTap()
        _uiState.update { it.copy(difficulty = difficulty) }
        viewModelScope.launch { prefs.setDifficulty(difficulty) }
    }

    fun toggleSound() {
        val next = !_uiState.value.stats.soundEnabled
        audio.enabled = next
        if (next) audio.playUiTap()
        viewModelScope.launch { prefs.setSoundEnabled(next) }
    }

    fun navigateToSelect() {
        audio.playUiTap()
        _uiState.update { it.copy(screen = ScreenRoute.SELECT) }
    }

    fun navigateHome() {
        audio.playUiTap()
        controlsState = InputControlsState()
        _uiState.update { it.copy(screen = ScreenRoute.TITLE) }
    }

    fun selectFighter(index: Int) {
        audio.playUiTap()
        val safeIdx = index.coerceIn(0, FighterRoster.lastIndex)
        val fighter = FighterRoster[safeIdx]
        val oppIdx = (safeIdx + 1) % FighterRoster.size
        _uiState.update {
            it.copy(
                selectedPlayerIndex = safeIdx,
                selectedWeapon = fighter.defaultWeapon,
                selectedOpponentIndex = if (it.selectedOpponentIndex == safeIdx) oppIdx else it.selectedOpponentIndex,
            )
        }
    }

    fun selectWeapon(weapon: WeaponType) {
        audio.playUiTap()
        _uiState.update { it.copy(selectedWeapon = weapon) }
    }

    fun selectOpponent(index: Int) {
        audio.playUiTap()
        val safeIdx = index.coerceIn(0, FighterRoster.lastIndex)
        _uiState.update { it.copy(selectedOpponentIndex = safeIdx) }
    }

    fun selectStage(stage: StageId) {
        audio.playUiTap()
        _uiState.update { it.copy(selectedStage = stage) }
    }

    fun startMatch() {
        audio.playBell()
        controlsState = InputControlsState()
        val s = _uiState.value
        val player = FighterRoster[s.selectedPlayerIndex]
        val opponent = FighterRoster[s.selectedOpponentIndex]
        val initial = engine.createInitialMatch(
            playerProfile = player,
            playerWeapon = s.selectedWeapon,
            opponentProfile = opponent,
            opponentWeapon = opponent.defaultWeapon,
            stage = s.selectedStage,
            mode = s.mode,
            difficulty = s.difficulty,
        )
        _uiState.update { it.copy(screen = ScreenRoute.FIGHT, match = initial) }
    }

    fun stepFrame(dtSeconds: Float) {
        val current = _uiState.value
        if (current.screen != ScreenRoute.FIGHT) return
        val updatedMatch = engine.step(current.match, dtSeconds, controlsState)
        _uiState.update { it.copy(match = updatedMatch) }
    }

    fun setMoveLeft(pressed: Boolean) {
        controlsState = controlsState.copy(left = pressed)
    }

    fun setMoveRight(pressed: Boolean) {
        controlsState = controlsState.copy(right = pressed)
    }

    fun setBlock(pressed: Boolean) {
        controlsState = controlsState.copy(block = pressed)
    }

    fun onJump() {
        _uiState.update { it.copy(match = engine.triggerPlayerJump(it.match)) }
    }

    fun onAttack(button: InputButton) {
        _uiState.update { it.copy(match = engine.queuePlayerInput(it.match, button)) }
    }

    fun fillTrainingMeter() {
        _uiState.update { it.copy(match = engine.fillPlayerMeter(it.match)) }
    }

    fun togglePause() {
        audio.playUiTap()
        controlsState = InputControlsState()
        _uiState.update {
            it.copy(
                match = it.match.copy(
                    isPaused = !it.match.isPaused,
                    showMoveList = false,
                )
            )
        }
    }

    fun toggleMoveList() {
        audio.playUiTap()
        _uiState.update {
            val nextShow = !it.match.showMoveList
            it.copy(
                match = it.match.copy(
                    showMoveList = nextShow,
                    isPaused = nextShow || it.match.isPaused,
                )
            )
        }
    }

    fun resumeMatch() {
        audio.playUiTap()
        _uiState.update { it.copy(match = it.match.copy(isPaused = false, showMoveList = false)) }
    }
}
