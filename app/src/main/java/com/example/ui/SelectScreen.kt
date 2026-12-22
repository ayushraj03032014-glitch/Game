package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.AppUiState
import com.example.game.FighterProfile
import com.example.game.FighterRoster
import com.example.game.StageId
import com.example.game.WeaponType
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricGold
import com.example.ui.theme.FlameCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SelectScreen(
    uiState: AppUiState,
    onBack: () -> Unit,
    onSelectFighter: (Int) -> Unit,
    onSelectWeapon: (WeaponType) -> Unit,
    onSelectOpponent: (Int) -> Unit,
    onSelectStage: (StageId) -> Unit,
    onStartFight: () -> Unit,
) {
    BackHandler { onBack() }

    val selectedFighter = FighterRoster[uiState.selectedPlayerIndex]
    val selectedWeapon = uiState.selectedWeapon
    val selectedOpponent = FighterRoster[uiState.selectedOpponentIndex]

    val combinedPower = (selectedFighter.powerRating * selectedWeapon.damageMultiplier).coerceIn(0.2f, 1f)
    val combinedSpeed = (selectedFighter.speedRating * selectedWeapon.speedMultiplier).coerceIn(0.2f, 1f)
    val combinedReach = (selectedFighter.reachRating * selectedWeapon.reachMultiplier).coerceIn(0.2f, 1f)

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
                .background(Brush.verticalGradient(listOf(Color(0xD80B0D12), Color(0xC80B0D12), Color(0xF50B0D12))))
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            val isLandscape = maxWidth > maxHeight

            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(SlateElevated.copy(alpha = 0.85f))
                            .testTag("select_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.btn_back), tint = TextPrimary, modifier = Modifier.size(22.dp))
                    }

                    Text(
                        text = stringResource(R.string.label_select_fighter),
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp, fontStyle = FontStyle.Italic),
                        color = ElectricGold,
                    )

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SlateElevated.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = uiState.mode.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                if (isLandscape) {
                    // Clean two-column landscape selection deck
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Left Column: Fighters + Stats
                        Column(
                            modifier = Modifier.weight(1.05f).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FighterRoster.forEachIndexed { index, fighter ->
                                    FighterSelectCard(
                                        fighter = fighter,
                                        selected = index == uiState.selectedPlayerIndex,
                                        onClick = { onSelectFighter(index) },
                                        modifier = Modifier.weight(1f).testTag("fighter_card_${fighter.id}"),
                                    )
                                }
                            }
                            StatsShowcaseCard(selectedFighter, selectedWeapon, combinedPower, combinedSpeed, combinedReach)
                        }

                        // Right Column: Weapon Picker + Opponent + Stage + Launch
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            WeaponPickerSection(selectedWeapon, onSelectWeapon)
                            OpponentStrip(uiState, selectedOpponent, onSelectOpponent)
                            StagePickerSection(uiState, onSelectStage)
                            Spacer(modifier = Modifier.weight(1f))
                            FightLaunchButton(selectedFighter, onStartFight)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            FighterRoster.forEachIndexed { index, fighter ->
                                FighterSelectCard(
                                    fighter = fighter,
                                    selected = index == uiState.selectedPlayerIndex,
                                    onClick = { onSelectFighter(index) },
                                    modifier = Modifier.weight(1f).testTag("fighter_card_${fighter.id}"),
                                )
                            }
                        }
                        WeaponPickerSection(selectedWeapon, onSelectWeapon)
                        StatsShowcaseCard(selectedFighter, selectedWeapon, combinedPower, combinedSpeed, combinedReach)
                        OpponentStrip(uiState, selectedOpponent, onSelectOpponent)
                        StagePickerSection(uiState, onSelectStage)
                        FightLaunchButton(selectedFighter, onStartFight)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeaponPickerSection(
    selectedWeapon: WeaponType,
    onSelectWeapon: (WeaponType) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.label_select_weapon), style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Text(selectedWeapon.tagline, style = MaterialTheme.typography.labelSmall, color = selectedWeapon.edgeGlow)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            WeaponType.entries.forEach { weapon ->
                val active = weapon == selectedWeapon
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) weapon.edgeGlow.copy(alpha = 0.22f) else SlateElevated.copy(alpha = 0.78f),
                    border = BorderStroke(if (active) 2.dp else 1.dp, if (active) weapon.edgeGlow else SlateOutline),
                    modifier = Modifier
                        .width(72.dp)
                        .height(58.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectWeapon(weapon) }
                        .testTag("weapon_${weapon.name.lowercase()}"),
                ) {
                    Column(
                        modifier = Modifier.padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        WeaponGlyph(weapon = weapon, modifier = Modifier.size(28.dp))
                        Text(
                            text = weapon.shortName,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 8.5.sp),
                            color = if (active) TextPrimary else TextSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsShowcaseCard(
    fighter: FighterProfile,
    weapon: WeaponType,
    power: Float,
    speed: Float,
    reach: Float,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SlateElevated.copy(alpha = 0.9f),
        border = BorderStroke(1.5.dp, weapon.edgeGlow.copy(alpha = 0.85f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "${fighter.name} • ${weapon.displayName}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic),
                        color = fighter.primaryColor,
                    )
                    Text(fighter.archetype, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = weapon.edgeGlow.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, weapon.edgeGlow.copy(alpha = 0.85f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, tint = fighter.accentColor, modifier = Modifier.size(13.dp))
                        Text(fighter.specialName, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp), color = fighter.accentColor)
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            StatBar(stringResource(R.string.label_power), power, FlameCrimson)
            Spacer(modifier = Modifier.height(4.dp))
            StatBar(stringResource(R.string.label_speed), speed, CyberCyan)
            Spacer(modifier = Modifier.height(4.dp))
            StatBar(stringResource(R.string.label_reach), reach, SolarAmber)
        }
    }
}

@Composable
private fun OpponentStrip(
    uiState: AppUiState,
    selectedOpponent: FighterProfile,
    onSelectOpponent: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(stringResource(R.string.label_opponent), style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FighterRoster.forEachIndexed { idx, f ->
                val active = idx == uiState.selectedOpponentIndex
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .border(if (active) 2.5.dp else 1.dp, if (active) f.primaryColor else SlateOutline, CircleShape)
                        .clickable { onSelectOpponent(idx) }
                        .testTag("opponent_chip_${f.id}"),
                ) {
                    Image(painter = painterResource(id = f.portraitRes), contentDescription = "Opponent ${f.name}", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
            }
        }
        Text(
            text = "${selectedOpponent.name} (${selectedOpponent.defaultWeapon.shortName})",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = selectedOpponent.primaryColor,
        )
    }
}

@Composable
private fun StagePickerSection(
    uiState: AppUiState,
    onSelectStage: (StageId) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.label_select_stage), style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        Spacer(modifier = Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StageId.entries.forEach { stage ->
                val active = uiState.selectedStage == stage
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) stage.particleColor.copy(alpha = 0.22f) else SlateElevated.copy(alpha = 0.72f),
                    border = BorderStroke(if (active) 2.dp else 1.dp, if (active) stage.particleColor else SlateOutline),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectStage(stage) }
                        .testTag("stage_${stage.name.lowercase()}"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 4.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(stage.displayName, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp), color = if (active) TextPrimary else TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(stage.subtitle, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = if (active) stage.particleColor else TextSecondary.copy(alpha = 0.7f), maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun FightLaunchButton(fighter: FighterProfile, onStartFight: () -> Unit) {
    Button(
        onClick = onStartFight,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = fighter.primaryColor, contentColor = ObsidianBg),
        border = BorderStroke(2.dp, ElectricGold),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("start_fight_button"),
    ) {
        Icon(Icons.Filled.FlashOn, contentDescription = null, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.size(5.dp))
        Text(stringResource(R.string.btn_fight), style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp))
    }
}

@Composable
private fun FighterSelectCard(
    fighter: FighterProfile,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SlateElevated,
        border = BorderStroke(if (selected) 3.dp else 1.dp, if (selected) fighter.primaryColor else SlateOutline),
        modifier = modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1.0f)) {
            Image(painter = painterResource(id = fighter.portraitRes), contentDescription = fighter.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            if (!selected) {
                Box(modifier = Modifier.fillMaxSize().background(Color(0x55000000)))
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE60B0D12))))
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(fighter.name, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp), color = if (selected) fighter.accentColor else TextPrimary)
            }
        }
    }
}

@Composable
private fun StatBar(label: String, value: Float, color: Color) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.size(width = 32.dp, height = 14.dp))
        Box(modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(ObsidianBg)) {
            Box(modifier = Modifier.fillMaxWidth(value.coerceIn(0f, 1f)).height(8.dp).clip(RoundedCornerShape(4.dp)).background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.7f), color))))
        }
    }
}
