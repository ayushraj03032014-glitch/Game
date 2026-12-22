package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.game.DefaultComboGuide
import com.example.game.FighterState
import com.example.game.GameMode
import com.example.game.InputButton
import com.example.game.MatchState
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricGold
import com.example.ui.theme.FlameCrimson
import com.example.ui.theme.HealthTrail
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.ceil

@Composable
fun FightHud(
    match: MatchState,
    onPause: () -> Unit,
    onOpenCombos: () -> Unit,
    onFillMeter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        // Health Bars + Round Timer
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FighterBarColumn(
                fighter = match.player,
                alignLeft = true,
                modifier = Modifier.weight(1f),
            )

            // Center Timer & Pause Control
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(56.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xD90E121B),
                    border = BorderStroke(1.5.dp, if (match.timerSeconds < 15f && match.mode == GameMode.ARCADE) FlameCrimson else ElectricGold.copy(alpha = 0.8f)),
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (match.mode == GameMode.TRAINING) "∞" else "${ceil(match.timerSeconds).toInt().coerceAtLeast(0)}",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = if (match.mode == GameMode.TRAINING) 28.sp else 30.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (match.timerSeconds < 15f && match.mode == GameMode.ARCADE) FlameCrimson else ElectricGold,
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onPause,
                        modifier = Modifier.testTag("fight_pause_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = stringResource(R.string.btn_pause),
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            FighterBarColumn(
                fighter = match.opponent,
                alignLeft = false,
                modifier = Modifier.weight(1f),
            )
        }

        // Utility Row: Combo Guide chip + Training MAX METER button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = SlateElevated.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, SlateOutline),
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenCombos)
                    .testTag("hud_combos_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MenuBook,
                        contentDescription = null,
                        tint = CyberCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.btn_move_list),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                    )
                }
            }

            if (match.mode == GameMode.TRAINING) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ElectricGold.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, ElectricGold),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onFillMeter)
                        .testTag("training_max_meter_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = ElectricGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.btn_fill_meter),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ElectricGold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FighterBarColumn(
    fighter: FighterState,
    alignLeft: Boolean,
    modifier: Modifier = Modifier,
) {
    val hpFraction = (fighter.health / fighter.profile.maxHealth).coerceIn(0f, 1f)
    val trailFraction = (fighter.trailHealth / fighter.profile.maxHealth).coerceIn(0f, 1f)
    val meterFraction = (fighter.meter / 100f).coerceIn(0f, 1f)
    val infinite = rememberInfiniteTransition(label = "meter_glow")
    val glowPulse by infinite.animateFloat(
        initialValue = 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "glow",
    )

    Column(
        modifier = modifier,
        horizontalAlignment = if (alignLeft) Alignment.Start else Alignment.End,
    ) {
        // Portrait + Name + Round orbs
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (alignLeft) {
                PortraitBadge(fighter)
            }
            Column(horizontalAlignment = if (alignLeft) Alignment.Start else Alignment.End) {
                Text(
                    text = "${fighter.profile.name} • ${fighter.weapon.shortName}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp),
                    color = fighter.profile.primaryColor,
                    maxLines = 1,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (i in 0 until 2) {
                        val won = fighter.roundsWon > i
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (won) ElectricGold else Color(0xFF283044))
                                .border(1.dp, ElectricGold.copy(alpha = 0.6f), CircleShape)
                        )
                    }
                }
            }
            if (!alignLeft) {
                PortraitBadge(fighter)
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Health bar with delayed damage trail
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0xDD111622))
                .border(1.5.dp, Color(0xFF3E4A66), RoundedCornerShape(5.dp)),
        ) {
            // Trail
            Box(
                modifier = Modifier
                    .fillMaxWidth(trailFraction)
                    .fillMaxHeight()
                    .align(if (alignLeft) Alignment.CenterStart else Alignment.CenterEnd)
                    .background(HealthTrail)
            )
            // Current Health
            val hpColors = if (hpFraction < 0.28f) {
                listOf(Color(0xFFFF2436), Color(0xFFFF6D2E))
            } else {
                listOf(fighter.profile.primaryColor, fighter.profile.accentColor)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(hpFraction)
                    .fillMaxHeight()
                    .align(if (alignLeft) Alignment.CenterStart else Alignment.CenterEnd)
                    .background(Brush.horizontalGradient(if (alignLeft) hpColors else hpColors.reversed()))
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Segmented Special Meter
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (!alignLeft && fighter.isMeterFull) {
                Text(
                    text = stringResource(R.string.label_super_ready),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = ElectricGold.copy(alpha = glowPulse),
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(9.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xCC0D1119))
                    .border(
                        1.dp,
                        if (fighter.isMeterFull) ElectricGold.copy(alpha = glowPulse) else SlateOutline,
                        RoundedCornerShape(4.dp),
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(meterFraction)
                        .fillMaxHeight()
                        .align(if (alignLeft) Alignment.CenterStart else Alignment.CenterEnd)
                        .background(
                            if (fighter.isMeterFull) {
                                Brush.horizontalGradient(listOf(ElectricGold, Color.White, fighter.profile.accentColor))
                            } else {
                                Brush.horizontalGradient(listOf(CyberCyan.copy(alpha = 0.7f), fighter.profile.accentColor))
                            }
                        )
                )
            }
            if (alignLeft && fighter.isMeterFull) {
                Text(
                    text = stringResource(R.string.label_super_ready),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = ElectricGold.copy(alpha = glowPulse),
                )
            }
        }
    }
}

@Composable
private fun PortraitBadge(fighter: FighterState) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(1.5.dp, fighter.profile.primaryColor, RoundedCornerShape(8.dp))
    ) {
        Image(
            painter = painterResource(id = fighter.profile.portraitRes),
            contentDescription = fighter.profile.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
fun ComboOverlay(
    fighter: FighterState,
    alignStart: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = fighter.comboCounter >= 2 || (fighter.lastComboTitle != null && fighter.lastComboTitleTimer > 0f),
        enter = fadeIn(tween(90)) + scaleIn(initialScale = 0.7f),
        exit = fadeOut(tween(180)),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = if (alignStart) Alignment.Start else Alignment.End,
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            if (fighter.comboCounter >= 2) {
                Text(
                    text = "${fighter.comboCounter} HIT!",
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = 42.sp,
                        lineHeight = 36.sp,
                        fontStyle = FontStyle.Italic,
                        shadow = Shadow(Color.Black, Offset(0f, 4f), 8f),
                    ),
                    color = ElectricGold,
                )
                Text(
                    text = "${fighter.comboDamage} DMG",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = fighter.profile.accentColor,
                )
            }
            if (fighter.lastComboTitle != null && fighter.lastComboTitleTimer > 0f) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = fighter.profile.primaryColor.copy(alpha = 0.9f),
                ) {
                    Text(
                        text = fighter.lastComboTitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun ActiveChainStrip(
    sequence: List<InputButton>,
    modifier: Modifier = Modifier,
) {
    if (sequence.isEmpty()) return
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xBB0B0D12))
            .border(1.dp, SlateOutline, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        sequence.forEachIndexed { idx, btn ->
            if (idx > 0) {
                Text(
                    text = "›",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                )
            }
            InputChipPill(btn)
        }
    }
}

@Composable
fun InputChipPill(btn: InputButton) {
    val bg = when (btn) {
        InputButton.LIGHT -> CyberCyan
        InputButton.HEAVY -> FlameCrimson
        InputButton.SPECIAL -> ElectricGold
    }
    Box(
        modifier = Modifier
            .size(width = if (btn == InputButton.SPECIAL) 30.dp else 22.dp, height = 22.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = btn.code,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = ObsidianBg,
        )
    }
}

@Composable
fun ArcadeControlsDeck(
    player: FighterState,
    onMoveLeft: (Boolean) -> Unit,
    onMoveRight: (Boolean) -> Unit,
    onBlock: (Boolean) -> Unit,
    onJump: () -> Unit,
    onAttack: (InputButton) -> Unit,
    modifier: Modifier = Modifier,
    transparentBackground: Boolean = false,
) {
    val specialReady = player.isMeterFull
    val infinite = rememberInfiniteTransition(label = "sp_pulse")
    val spPulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(380, easing = LinearEasing), RepeatMode.Reverse),
        label = "sp_scale",
    )

    val bgColor = if (transparentBackground) Color.Transparent else Color(0xFF0E121B)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // LEFT SIDE: Movement + Jump + Block
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HoldActionButton(
                    label = stringResource(R.string.control_jump),
                    icon = Icons.Filled.ArrowUpward,
                    accent = CyberCyan,
                    onPressChanged = { pressed -> if (pressed) onJump() },
                    modifier = Modifier.size(width = 70.dp, height = 54.dp).testTag("btn_jump"),
                )
                HoldActionButton(
                    label = stringResource(R.string.control_block),
                    icon = Icons.Filled.Shield,
                    accent = SolarAmber,
                    onPressChanged = onBlock,
                    modifier = Modifier.size(width = 70.dp, height = 54.dp).testTag("btn_block"),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HoldActionButton(
                    label = "◀",
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    accent = TextPrimary,
                    onPressChanged = onMoveLeft,
                    modifier = Modifier.size(width = 70.dp, height = 66.dp).testTag("btn_left"),
                    hideLabel = true,
                )
                HoldActionButton(
                    label = "▶",
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    accent = TextPrimary,
                    onPressChanged = onMoveRight,
                    modifier = Modifier.size(width = 70.dp, height = 66.dp).testTag("btn_right"),
                    hideLabel = true,
                )
            }
        }

        // RIGHT SIDE: Special Finisher + Light + Heavy Combat Cluster
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.End,
        ) {
            // SPECIAL SUPER BUTTON (glows brightly at 100%)
            val spFill = (player.meter / 100f).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .scale(if (specialReady) spPulse else 1f)
                    .size(width = 148.dp, height = 56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (specialReady) ElectricGold else Color(0xFF1A2030))
                    .border(
                        width = if (specialReady) 3.dp else 1.5.dp,
                        color = if (specialReady) Color.White else SlateOutline,
                        shape = RoundedCornerShape(16.dp),
                    )
                    .clickable(enabled = true) { onAttack(InputButton.SPECIAL) }
                    .testTag("btn_special"),
                contentAlignment = Alignment.Center,
            ) {
                if (!specialReady) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .fillMaxWidth(spFill)
                            .background(Brush.horizontalGradient(listOf(CyberCyan.copy(alpha = 0.4f), SolarAmber.copy(alpha = 0.55f))))
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = if (specialReady) ObsidianBg else SolarAmber,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = if (specialReady) "SP  READY!" else "SP  ${(spFill * 100).toInt()}%",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                        color = if (specialReady) ObsidianBg else TextPrimary,
                    )
                }
            }

            // LIGHT & HEAVY Attack Buttons
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AttackArcadeButton(
                    code = stringResource(R.string.control_light),
                    subtitle = "LIGHT",
                    containerColor = CyberCyan,
                    borderColor = Color.White,
                    onTap = { onAttack(InputButton.LIGHT) },
                    modifier = Modifier.size(72.dp).testTag("btn_light"),
                )
                AttackArcadeButton(
                    code = stringResource(R.string.control_heavy),
                    subtitle = "HEAVY",
                    containerColor = FlameCrimson,
                    borderColor = ElectricGold,
                    onTap = { onAttack(InputButton.HEAVY) },
                    modifier = Modifier.size(78.dp).testTag("btn_heavy"),
                )
            }
        }
    }
}

@Composable
private fun HoldActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onPressChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    hideLabel: Boolean = false,
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (pressed) accent.copy(alpha = 0.35f) else SlateElevated.copy(alpha = 0.9f))
            .border(
                width = if (pressed) 2.dp else 1.2.dp,
                color = if (pressed) accent else SlateOutline,
                shape = RoundedCornerShape(14.dp),
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPressChanged(true)
                    waitForUpOrCancellation()
                    pressed = false
                    onPressChanged(false)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (hideLabel) {
            Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(34.dp))
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
                Text(text = label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
            }
        }
    }
}

@Composable
private fun AttackArcadeButton(
    code: String,
    subtitle: String,
    containerColor: Color,
    borderColor: Color,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .scale(if (pressed) 0.92f else 1f)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(
                        containerColor.copy(alpha = if (pressed) 1f else 0.92f),
                        containerColor.copy(alpha = 0.65f),
                    )
                )
            )
            .border(if (pressed) 3.dp else 2.dp, borderColor, CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onTap()
                    waitForUpOrCancellation()
                    pressed = false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = code,
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
                color = ObsidianBg,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = ObsidianBg.copy(alpha = 0.85f),
            )
        }
    }
}

@Composable
fun PauseOrComboModal(
    match: MatchState,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onSelectFighter: () -> Unit,
    onHome: () -> Unit,
    onShowCombos: (Boolean) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC06070B))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SlateElevated,
            border = BorderStroke(2.dp, ElectricGold.copy(alpha = 0.7f)),
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth()
                .widthIn(max = 420.dp),
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (match.showMoveList) stringResource(R.string.label_combo_guide) else stringResource(R.string.paused_title),
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp, fontStyle = FontStyle.Italic),
                        color = ElectricGold,
                    )
                    IconButton(onClick = onResume) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = stringResource(R.string.btn_resume), tint = TextPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (match.showMoveList) {
                    DefaultComboGuide.forEach { entry ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (entry.isSuper) ElectricGold.copy(alpha = 0.14f) else ObsidianBg.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, if (entry.isSuper) ElectricGold else SlateOutline),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = entry.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (entry.isSuper) ElectricGold else TextPrimary,
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        entry.sequence.forEachIndexed { idx, btn ->
                                            if (idx > 0) Text("›", color = TextSecondary, fontSize = 11.sp)
                                            InputChipPill(btn)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = entry.note,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onResume,
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = ObsidianBg),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                    ) {
                        Text(stringResource(R.string.btn_resume), style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    Button(
                        onClick = onResume,
                        colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = ObsidianBg),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pause_resume_button"),
                    ) {
                        Text(stringResource(R.string.btn_resume), style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onShowCombos(true) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_move_list))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onToggleSound,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(
                            if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (soundEnabled) "SOUND: ON" else "SOUND: OFF")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = onRestart, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text(stringResource(R.string.btn_rematch))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(onClick = onSelectFighter, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text(stringResource(R.string.btn_select_fighter))
                        }
                        OutlinedButton(onClick = onHome, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text(stringResource(R.string.btn_home))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MatchResultOverlay(
    match: MatchState,
    onRematch: () -> Unit,
    onSelectFighter: () -> Unit,
    onHome: () -> Unit,
) {
    val playerWon = match.winnerIsPlayer == true
    val accent = if (playerWon) ElectricGold else FlameCrimson

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD407090F)),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = SlateElevated,
            border = BorderStroke(2.5.dp, accent),
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth()
                .widthIn(max = 420.dp),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = if (playerWon) stringResource(R.string.result_victory) else stringResource(R.string.result_defeat),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 62.sp,
                        lineHeight = 56.sp,
                        fontStyle = FontStyle.Italic,
                        shadow = Shadow(accent.copy(alpha = 0.7f), Offset(0f, 6f), 18f),
                    ),
                    color = accent,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "${match.player.roundsWon} - ${match.opponent.roundsWon}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianBg)
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    ResultStat(stringResource(R.string.label_max_combo), "${match.player.maxComboMatch} HIT", ElectricGold)
                    ResultStat(stringResource(R.string.label_damage_dealt), "${match.player.totalDamageMatch}", FlameCrimson)
                    ResultStat(stringResource(R.string.label_specials_hit), "${match.player.specialsLandedMatch}", CyberCyan)
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = onRematch,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FlameCrimson, contentColor = TextPrimary),
                    border = BorderStroke(2.dp, ElectricGold),
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("result_rematch_button"),
                ) {
                    Text(stringResource(R.string.btn_rematch), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp))
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(onClick = onSelectFighter, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text(stringResource(R.string.btn_select_fighter))
                    }
                    OutlinedButton(onClick = onHome, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text(stringResource(R.string.btn_home))
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = color)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}
