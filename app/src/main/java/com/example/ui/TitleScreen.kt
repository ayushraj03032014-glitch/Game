package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.AppUiState
import com.example.game.Difficulty
import com.example.game.FighterRoster
import com.example.game.GameMode
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricGold
import com.example.ui.theme.FlameCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.sin

@Composable
fun TitleScreen(
    uiState: AppUiState,
    onSelectMode: (GameMode) -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit,
    onToggleSound: () -> Unit,
    onEnterArena: () -> Unit,
) {
    val infinite = rememberInfiniteTransition(label = "title_pulse")
    val ctaPulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(tween(950, easing = LinearEasing), RepeatMode.Reverse),
        label = "cta_scale",
    )
    val emberPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing)),
        label = "embers",
    )

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        Image(
            painter = painterResource(id = R.drawable.img_arena_dojo_1797935871147),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x9E090B12), Color(0x5A090B12), Color(0xD80B0D12), Color(0xF20B0D12))
                    )
                )
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            for (i in 0 until 22) {
                val seed = i * 1.73f
                val px = ((seed * 0.37f + sin(emberPhase + seed) * 0.05f) % 1f + 1f) % 1f * w
                val py = (1f - ((emberPhase / 6.283f + i * 0.051f) % 1f)) * h
                drawCircle(
                    color = (if (i % 3 == 0) CyberCyan else SolarAmber).copy(alpha = 0.45f),
                    radius = 2f + (i % 4) * 1.5f,
                    center = Offset(px, py),
                )
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 10.dp),
        ) {
            val isLandscape = maxWidth > maxHeight

            Column(modifier = Modifier.fillMaxSize()) {
                // Top bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SlateElevated.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.72f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_icon_india_katana_clean),
                                contentDescription = "Free Freeze logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                            )
                            Text("3D BLADE ARENA", style = MaterialTheme.typography.labelMedium, color = ElectricGold)
                        }
                    }

                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(SlateElevated.copy(alpha = 0.85f))
                            .testTag("title_sound_toggle"),
                    ) {
                        Icon(
                            imageVector = if (uiState.stats.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = stringResource(if (uiState.stats.soundEnabled) R.string.btn_sound_on else R.string.btn_sound_off),
                            tint = if (uiState.stats.soundEnabled) SolarAmber else TextSecondary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                if (isLandscape) {
                    // Epic widescreen arcade split: Left Logo + Portraits, Right Controls + Start
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            FighterMedallionRow(compact = true)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "FREE FREEZE",
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 64.sp,
                                    lineHeight = 56.sp,
                                    fontStyle = FontStyle.Italic,
                                    shadow = Shadow(color = FlameCrimson, offset = Offset(0f, 6f), blurRadius = 20f),
                                ),
                                color = ElectricGold,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(R.string.title_tagline),
                                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.8.sp),
                                color = CyberCyan,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Katana, Daggers, Glaive, Odachi & Staff • No guns",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f).widthIn(max = 420.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            StatsRibbon(uiState)
                            ModeDifficultyControls(uiState, onSelectMode, onSelectDifficulty)
                            PlayCtaButton(ctaPulse, onEnterArena)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        FighterMedallionRow(compact = false)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "FREE",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 80.sp,
                                lineHeight = 66.sp,
                                fontStyle = FontStyle.Italic,
                                shadow = Shadow(color = FlameCrimson, offset = Offset(0f, 8f), blurRadius = 22f),
                            ),
                            color = ElectricGold,
                        )
                        Text(
                            text = "FREEZE",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 68.sp,
                                lineHeight = 54.sp,
                                fontStyle = FontStyle.Italic,
                            ),
                            color = TextPrimary,
                        )
                        Text(
                            text = stringResource(R.string.title_tagline),
                            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 3.sp),
                            color = CyberCyan,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        StatsRibbon(uiState)
                        Spacer(modifier = Modifier.height(16.dp))
                        ModeDifficultyControls(uiState, onSelectMode, onSelectDifficulty)
                        Spacer(modifier = Modifier.height(20.dp))
                        PlayCtaButton(ctaPulse, onEnterArena)
                    }
                }
            }
        }
    }
}

@Composable
private fun FighterMedallionRow(compact: Boolean) {
    Row(
        horizontalArrangement = Arrangement.spacedBy((-12).dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FighterRoster.forEachIndexed { idx, fighter ->
            val isCenter = idx == 0
            val sizeDp = when {
                compact && isCenter -> 76.dp
                compact -> 60.dp
                isCenter -> 90.dp
                else -> 72.dp
            }
            Box(
                modifier = Modifier
                    .offset(y = if (isCenter) 0.dp else 8.dp)
                    .size(sizeDp)
                    .clip(CircleShape)
                    .border(if (isCenter) 3.dp else 2.dp, fighter.primaryColor, CircleShape)
                    .background(ObsidianBg)
            ) {
                Image(
                    painter = painterResource(id = fighter.portraitRes),
                    contentDescription = fighter.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun StatsRibbon(uiState: AppUiState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SlateElevated.copy(alpha = 0.85f))
            .border(1.dp, SlateOutline, RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        StatChip(Icons.Filled.Bolt, stringResource(R.string.label_best_combo), if (uiState.stats.bestCombo > 0) "${uiState.stats.bestCombo} HIT" else "--", ElectricGold)
        StatChip(Icons.Filled.EmojiEvents, stringResource(R.string.label_wins), "${uiState.stats.totalWins}", CyberCyan)
        StatChip(Icons.Filled.LocalFireDepartment, stringResource(R.string.label_streak), "${uiState.stats.winStreak}", FlameCrimson)
    }
}

@Composable
private fun ModeDifficultyControls(
    uiState: AppUiState,
    onSelectMode: (GameMode) -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GameMode.entries.forEach { mode ->
            val selected = uiState.mode == mode
            Surface(
                shape = RoundedCornerShape(11.dp),
                color = if (selected) SolarAmber.copy(alpha = 0.22f) else SlateElevated.copy(alpha = 0.72f),
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) SolarAmber else SlateOutline),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .clickable { onSelectMode(mode) }
                    .testTag("mode_${mode.name.lowercase()}"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(mode.label, style = MaterialTheme.typography.labelLarge, color = if (selected) ElectricGold else TextSecondary)
                }
            }
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Difficulty.entries.forEach { diff ->
            val selected = uiState.difficulty == diff
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (selected) CyberCyan.copy(alpha = 0.2f) else SlateElevated.copy(alpha = 0.58f),
                border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) CyberCyan else SlateOutline.copy(alpha = 0.6f)),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectDifficulty(diff) }
                    .testTag("diff_${diff.name.lowercase()}"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(diff.label, style = MaterialTheme.typography.labelMedium, color = if (selected) CyberCyan else TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun PlayCtaButton(ctaPulse: Float, onEnterArena: () -> Unit) {
    Button(
        onClick = onEnterArena,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = FlameCrimson, contentColor = TextPrimary),
        border = BorderStroke(2.dp, ElectricGold),
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .scale(ctaPulse)
            .testTag("enter_arena_button"),
    ) {
        Icon(Icons.Filled.SportsMma, contentDescription = null, tint = ElectricGold, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.size(8.dp))
        Text(
            text = stringResource(R.string.btn_play),
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp),
        )
    }
}

@Composable
private fun StatChip(icon: ImageVector, label: String, value: String, tint: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}
