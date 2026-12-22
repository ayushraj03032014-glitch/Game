package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.ArenaCanvas
import com.example.game.GameEngine
import com.example.game.GameViewModel
import com.example.game.MatchPhase
import com.example.game.MatchState
import com.example.ui.theme.ObsidianBg
import kotlin.math.roundToInt

@Composable
fun FightScreen(
    match: MatchState,
    soundEnabled: Boolean,
    viewModel: GameViewModel,
) {
    val haptics = LocalHapticFeedback.current

    BackHandler {
        if (match.phase == MatchPhase.MATCH_OVER) {
            viewModel.navigateHome()
        } else {
            viewModel.togglePause()
        }
    }

    // Haptics feedback listener
    LaunchedEffect(Unit) {
        viewModel.haptics.collect { event ->
            when (event) {
                GameEngine.HapticEvent.LIGHT -> haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                GameEngine.HapticEvent.HEAVY,
                GameEngine.HapticEvent.BLOCK -> haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                GameEngine.HapticEvent.SUPER,
                GameEngine.HapticEvent.KO -> haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    // Fixed-safe 60fps simulation loop
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                } else {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.04f)
                    lastNanos = frameNanos
                    viewModel.stepFrame(dt)
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val isWide = maxWidth > maxHeight

        if (isWide) {
            // Landscape / Tablet: full-bleed 3D arena with ergonomic thumb-zone floating controls
            Box(modifier = Modifier.fillMaxSize()) {
                ArenaWithOverlays(match = match, modifier = Modifier.fillMaxSize())
                FightHud(
                    match = match,
                    onPause = { viewModel.togglePause() },
                    onOpenCombos = { viewModel.toggleMoveList() },
                    onFillMeter = { viewModel.fillTrainingMeter() },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 8.dp),
                )
                ArcadeControlsDeck(
                    player = match.player,
                    onMoveLeft = viewModel::setMoveLeft,
                    onMoveRight = viewModel::setMoveRight,
                    onBlock = viewModel::setBlock,
                    onJump = viewModel::onJump,
                    onAttack = viewModel::onAttack,
                    transparentBackground = true,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        } else {
            // Portrait Phone: cinematic upper arena + crisp tactile arcade deck below
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    ArenaWithOverlays(match = match, modifier = Modifier.fillMaxSize())
                    FightHud(
                        match = match,
                        onPause = { viewModel.togglePause() },
                        onOpenCombos = { viewModel.toggleMoveList() },
                        onFillMeter = { viewModel.fillTrainingMeter() },
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                }
                // Crisp divider glow
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    match.player.profile.primaryColor.copy(alpha = 0.7f),
                                    match.opponent.profile.primaryColor.copy(alpha = 0.7f),
                                    Color.Transparent,
                                )
                            )
                        )
                        .padding(top = 2.dp)
                )
                ArcadeControlsDeck(
                    player = match.player,
                    onMoveLeft = viewModel::setMoveLeft,
                    onMoveRight = viewModel::setMoveRight,
                    onBlock = viewModel::setBlock,
                    onJump = viewModel::onJump,
                    onAttack = viewModel::onAttack,
                    transparentBackground = false,
                )
            }
        }

        // Pause / Combo Guide modal
        if (match.isPaused) {
            PauseOrComboModal(
                match = match,
                soundEnabled = soundEnabled,
                onToggleSound = viewModel::toggleSound,
                onResume = viewModel::resumeMatch,
                onRestart = viewModel::startMatch,
                onSelectFighter = viewModel::navigateToSelect,
                onHome = viewModel::navigateHome,
                onShowCombos = { viewModel.toggleMoveList() },
            )
        }

        // Match Result overlay
        if (match.phase == MatchPhase.MATCH_OVER) {
            MatchResultOverlay(
                match = match,
                onRematch = viewModel::startMatch,
                onSelectFighter = viewModel::navigateToSelect,
                onHome = viewModel::navigateHome,
            )
        }
    }
}

@Composable
private fun ArenaWithOverlays(
    match: MatchState,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()
        val floorY = hPx * 0.84f
        val unit = minOf(wPx * 0.5f, hPx * 0.92f)

        ArenaCanvas(match = match, modifier = Modifier.fillMaxSize())

        // Floating damage & status callouts
        match.callouts.forEach { callout ->
            val sx = wPx * 0.5f + callout.x * (wPx * 0.44f)
            val sy = floorY - callout.y * (unit * 0.60f)
            val alpha = (callout.life / callout.maxLife).coerceIn(0f, 1f)
            Text(
                text = callout.text,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = (24f * callout.scale).sp,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    shadow = Shadow(Color.Black, Offset(0f, 3f), 6f),
                ),
                color = callout.color,
                modifier = Modifier
                    .offset { IntOffset((sx - 36f).roundToInt(), (sy - 20f).roundToInt()) }
                    .alpha(alpha),
            )
        }

        // Live Combo Counters (left for Player, right for Opponent)
        ComboOverlay(
            fighter = match.player,
            alignStart = true,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 112.dp),
        )
        ComboOverlay(
            fighter = match.opponent,
            alignStart = false,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 112.dp),
        )

        // Live Player Combo Input Chain Strip at bottom of arena
        ActiveChainStrip(
            sequence = match.player.activeInputSequence,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
        )

        // Dramatic Super Freeze Banner!
        AnimatedVisibility(
            visible = match.phase == MatchPhase.SUPER_FREEZE,
            enter = fadeIn() + scaleIn(initialScale = 1.4f),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            val caster = if (match.superFreezeOwnerIsPlayer) match.player else match.opponent
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                caster.profile.primaryColor.copy(alpha = 0.92f),
                                caster.profile.accentColor.copy(alpha = 0.95f),
                                caster.profile.primaryColor.copy(alpha = 0.92f),
                                Color.Transparent,
                            )
                        )
                    )
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = match.superBannerTitle,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = 48.sp,
                        fontStyle = FontStyle.Italic,
                        shadow = Shadow(Color.Black, Offset(0f, 5f), 12f),
                    ),
                    color = ObsidianBg,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // Round / Fight / KO center banner
        AnimatedVisibility(
            visible = match.bannerText.isNotEmpty() && match.phase != MatchPhase.MATCH_OVER && match.phase != MatchPhase.SUPER_FREEZE,
            enter = fadeIn() + scaleIn(initialScale = 1.3f),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Text(
                text = match.bannerText,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 62.sp,
                    fontStyle = FontStyle.Italic,
                    shadow = Shadow(Color.Black, Offset(0f, 6f), 16f),
                ),
                color = match.bannerAccent,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .background(Color(0x55000000), RoundedCornerShape(14.dp))
                    .padding(horizontal = 24.dp, vertical = 4.dp),
            )
        }
    }
}
