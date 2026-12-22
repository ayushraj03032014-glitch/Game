package com.example.game

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R

enum class ScreenRoute {
    TITLE,
    SELECT,
    FIGHT,
}

enum class GameMode(val label: String) {
    ARCADE("ARCADE"),
    TRAINING("TRAINING"),
}

enum class Difficulty(val label: String, val aiAggression: Float, val aiBlockChance: Float, val aiComboChance: Float) {
    ROOKIE("ROOKIE", 0.38f, 0.14f, 0.25f),
    FIGHTER("FIGHTER", 0.62f, 0.30f, 0.52f),
    MASTER("MASTER", 0.85f, 0.48f, 0.78f),
}

enum class WeaponType(
    val displayName: String,
    val shortName: String,
    val tagline: String,
    val damageMultiplier: Float,
    val reachMultiplier: Float,
    val speedMultiplier: Float,
    val meterMultiplier: Float,
    val bladeColor: Color,
    val edgeGlow: Color,
    val hiltColor: Color,
) {
    KATANA(
        displayName = "KATANA",
        shortName = "KATANA",
        tagline = "Crisp crescent slashes",
        damageMultiplier = 1.00f,
        reachMultiplier = 1.05f,
        speedMultiplier = 1.05f,
        meterMultiplier = 1.05f,
        bladeColor = Color(0xFFE5ECF4),
        edgeGlow = Color(0xFFFF5252),
        hiltColor = Color(0xFFFFC13B),
    ),
    DUAL_DAGGERS(
        displayName = "TWIN DAGGERS",
        shortName = "DAGGERS",
        tagline = "Ultra-fast blade flurry",
        damageMultiplier = 0.90f,
        reachMultiplier = 0.90f,
        speedMultiplier = 1.24f,
        meterMultiplier = 1.22f,
        bladeColor = Color(0xFFD6F7FF),
        edgeGlow = Color(0xFF00E0FF),
        hiltColor = Color(0xFF3E4C63),
    ),
    WAR_GLAIVE(
        displayName = "WAR GLAIVE",
        shortName = "GLAIVE",
        tagline = "Sweeping long reach",
        damageMultiplier = 1.08f,
        reachMultiplier = 1.26f,
        speedMultiplier = 0.92f,
        meterMultiplier = 1.00f,
        bladeColor = Color(0xFFDFFFE8),
        edgeGlow = Color(0xFF2CE59B),
        hiltColor = Color(0xFFD4A244),
    ),
    ODACHI(
        displayName = "HEAVY ODACHI",
        shortName = "ODACHI",
        tagline = "Colossal greatsword hits",
        damageMultiplier = 1.22f,
        reachMultiplier = 1.22f,
        speedMultiplier = 0.84f,
        meterMultiplier = 1.08f,
        bladeColor = Color(0xFFFFEFE0),
        edgeGlow = Color(0xFFFF9800),
        hiltColor = Color(0xFF8C2F39),
    ),
    BO_STAFF(
        displayName = "IRON STAFF",
        shortName = "STAFF",
        tagline = "Spinning combo flow",
        damageMultiplier = 0.95f,
        reachMultiplier = 1.16f,
        speedMultiplier = 1.14f,
        meterMultiplier = 1.16f,
        bladeColor = Color(0xFFE0C89B),
        edgeGlow = Color(0xFFFFDE59),
        hiltColor = Color(0xFF5D462B),
    ),
}

enum class StageId(
    val displayName: String,
    val subtitle: String,
    val skyTint: Color,
    val floorGlow: Color,
    val particleColor: Color,
    val hasRain: Boolean = false,
    val hasEclipse: Boolean = false,
) {
    CRIMSON_DOJO(
        displayName = "CRIMSON DOJO",
        subtitle = "Moonlit Rooftop",
        skyTint = Color(0x28FF4050),
        floorGlow = Color(0x45FFB020),
        particleColor = Color(0xFFFFB866),
    ),
    MIDNIGHT_STORM(
        displayName = "MIDNIGHT STORM",
        subtitle = "Electric Tempest",
        skyTint = Color(0x66061A36),
        floorGlow = Color(0x4D00E0FF),
        particleColor = Color(0xFF7BEBFF),
        hasRain = true,
    ),
    INFERNO_ECLIPSE(
        displayName = "INFERNO ECLIPSE",
        subtitle = "Obsidian Summit",
        skyTint = Color(0x663A0A08),
        floorGlow = Color(0x66FF4D1C),
        particleColor = Color(0xFFFF6D2E),
        hasEclipse = true,
    ),
}

data class FighterProfile(
    val id: String,
    val name: String,
    val archetype: String,
    val specialName: String,
    val defaultWeapon: WeaponType,
    @DrawableRes val portraitRes: Int,
    val primaryColor: Color,
    val accentColor: Color,
    val suitColor: Color,
    val skinColor: Color,
    val hairColor: Color,
    val powerRating: Float, // 0..1
    val speedRating: Float, // 0..1
    val reachRating: Float, // 0..1
    val moveSpeed: Float,
    val damageMultiplier: Float,
    val jumpVelocity: Float,
    val maxHealth: Float = 100f,
    val isArmored: Boolean = false,
    val hasVisor: Boolean = false,
    val hasScarf: Boolean = false,
)

val FighterRoster = listOf(
    FighterProfile(
        id = "kael",
        name = "KAEL",
        archetype = "RONIN BLADEMASTER",
        specialName = "CRIMSON DRAW",
        defaultWeapon = WeaponType.KATANA,
        portraitRes = R.drawable.img_fighter_kael_1797935872400,
        primaryColor = Color(0xFFFF3D47),
        accentColor = Color(0xFFFFC13B),
        suitColor = Color(0xFF231920),
        skinColor = Color(0xFFE7B38D),
        hairColor = Color(0xFF1A1418),
        powerRating = 0.78f,
        speedRating = 0.80f,
        reachRating = 0.78f,
        moveSpeed = 1.00f,
        damageMultiplier = 1.00f,
        jumpVelocity = 2.08f,
        hasScarf = true,
    ),
    FighterProfile(
        id = "vex",
        name = "VEX",
        archetype = "SHINOBI ASSASSIN",
        specialName = "VOLT TEMPEST",
        defaultWeapon = WeaponType.DUAL_DAGGERS,
        portraitRes = R.drawable.img_fighter_vex_1797935870826,
        primaryColor = Color(0xFF00E0FF),
        accentColor = Color(0xFF7D9EFF),
        suitColor = Color(0xFF151C26),
        skinColor = Color(0xFFD9AE91),
        hairColor = Color(0xFF1D2430),
        powerRating = 0.68f,
        speedRating = 0.96f,
        reachRating = 0.72f,
        moveSpeed = 1.22f,
        damageMultiplier = 0.94f,
        jumpVelocity = 2.24f,
        hasVisor = true,
    ),
    FighterProfile(
        id = "titan",
        name = "TITAN",
        archetype = "WARLORD SPEARMASTER",
        specialName = "JADE CLEAVER",
        defaultWeapon = WeaponType.WAR_GLAIVE,
        portraitRes = R.drawable.img_fighter_titan_1797935873995,
        primaryColor = Color(0xFF2CE59B),
        accentColor = Color(0xFFFFCE4A),
        suitColor = Color(0xFF2C3432),
        skinColor = Color(0xFFC89172),
        hairColor = Color(0xFF2A2420),
        powerRating = 0.96f,
        speedRating = 0.58f,
        reachRating = 0.94f,
        moveSpeed = 0.86f,
        damageMultiplier = 1.18f,
        jumpVelocity = 1.92f,
        isArmored = true,
    ),
)

enum class InputButton(val code: String) {
    LIGHT("L"),
    HEAVY("H"),
    SPECIAL("SP"),
}

enum class AttackId(
    val button: InputButton,
    val label: String,
    val startup: Float,
    val active: Float,
    val recovery: Float,
    val damage: Float,
    val meterGain: Float,
    val chipDamage: Float,
    val reach: Float,
    val hitHeight: Float,
    val hitstun: Float,
    val blockstun: Float,
    val hitstop: Float,
    val knockbackX: Float,
    val knockbackY: Float,
    val lungeSpeed: Float,
    val isHeavy: Boolean = false,
    val isSpecial: Boolean = false,
    val isLauncher: Boolean = false,
    val isAerial: Boolean = false,
    val multiHits: Int = 1,
) {
    // Light blade chain: L -> L -> L
    LIGHT_1(
        button = InputButton.LIGHT, label = "QUICK SLASH",
        startup = 0.055f, active = 0.08f, recovery = 0.14f,
        damage = 5.5f, meterGain = 10f, chipDamage = 0.8f,
        reach = 0.28f, hitHeight = 0.26f, hitstun = 0.30f, blockstun = 0.14f,
        hitstop = 0.032f, knockbackX = 0.18f, knockbackY = 0f, lungeSpeed = 0.24f,
    ),
    LIGHT_2(
        button = InputButton.LIGHT, label = "BACKHAND CUT",
        startup = 0.06f, active = 0.085f, recovery = 0.16f,
        damage = 6.5f, meterGain = 11f, chipDamage = 1.0f,
        reach = 0.31f, hitHeight = 0.26f, hitstun = 0.33f, blockstun = 0.16f,
        hitstop = 0.04f, knockbackX = 0.24f, knockbackY = 0f, lungeSpeed = 0.30f,
    ),
    LIGHT_3(
        button = InputButton.LIGHT, label = "THRUST STEP",
        startup = 0.075f, active = 0.10f, recovery = 0.21f,
        damage = 8.5f, meterGain = 13f, chipDamage = 1.4f,
        reach = 0.36f, hitHeight = 0.28f, hitstun = 0.38f, blockstun = 0.18f,
        hitstop = 0.055f, knockbackX = 0.42f, knockbackY = 0.32f, lungeSpeed = 0.40f,
    ),

    // Heavy blade attacks & chain finishers
    HEAVY_1(
        button = InputButton.HEAVY, label = "HEAVY CLEAVE",
        startup = 0.11f, active = 0.11f, recovery = 0.25f,
        damage = 12f, meterGain = 17f, chipDamage = 2.0f,
        reach = 0.36f, hitHeight = 0.32f, hitstun = 0.40f, blockstun = 0.22f,
        hitstop = 0.075f, knockbackX = 0.56f, knockbackY = 0.22f, lungeSpeed = 0.44f,
        isHeavy = true,
    ),
    HEAVY_COMBO_OVERHEAD(
        button = InputButton.HEAVY, label = "HELM SPLITTER",
        startup = 0.095f, active = 0.11f, recovery = 0.22f,
        damage = 13f, meterGain = 19f, chipDamage = 2.4f,
        reach = 0.38f, hitHeight = 0.34f, hitstun = 0.44f, blockstun = 0.22f,
        hitstop = 0.08f, knockbackX = 0.48f, knockbackY = 0.36f, lungeSpeed = 0.50f,
        isHeavy = true,
    ),
    HEAVY_LAUNCHER(
        button = InputButton.HEAVY, label = "MOON RISER",
        startup = 0.085f, active = 0.13f, recovery = 0.24f,
        damage = 14.5f, meterGain = 22f, chipDamage = 2.8f,
        reach = 0.37f, hitHeight = 0.44f, hitstun = 0.56f, blockstun = 0.24f,
        hitstop = 0.095f, knockbackX = 0.58f, knockbackY = 1.48f, lungeSpeed = 0.58f,
        isHeavy = true, isLauncher = true,
    ),
    HEAVY_FINISHER(
        button = InputButton.HEAVY, label = "CYCLONE SLASH",
        startup = 0.10f, active = 0.14f, recovery = 0.28f,
        damage = 17f, meterGain = 25f, chipDamage = 3.2f,
        reach = 0.43f, hitHeight = 0.38f, hitstun = 0.62f, blockstun = 0.26f,
        hitstop = 0.115f, knockbackX = 1.18f, knockbackY = 1.10f, lungeSpeed = 0.74f,
        isHeavy = true, isLauncher = true,
    ),

    // Aerial blade attacks
    AIR_LIGHT(
        button = InputButton.LIGHT, label = "AIR SLICE",
        startup = 0.055f, active = 0.15f, recovery = 0.12f,
        damage = 6.5f, meterGain = 10f, chipDamage = 1.0f,
        reach = 0.30f, hitHeight = 0.34f, hitstun = 0.34f, blockstun = 0.16f,
        hitstop = 0.04f, knockbackX = 0.24f, knockbackY = 0f, lungeSpeed = 0.15f,
        isAerial = true,
    ),
    AIR_HEAVY(
        button = InputButton.HEAVY, label = "FALLING CLEAVE",
        startup = 0.08f, active = 0.18f, recovery = 0.18f,
        damage = 11.5f, meterGain = 16f, chipDamage = 2.0f,
        reach = 0.35f, hitHeight = 0.36f, hitstun = 0.44f, blockstun = 0.20f,
        hitstop = 0.075f, knockbackX = 0.50f, knockbackY = 0.28f, lungeSpeed = 0.28f,
        isHeavy = true, isAerial = true,
    ),

    // Special Super Blade Finisher (consumes 100 meter)
    SPECIAL_FINISHER(
        button = InputButton.SPECIAL, label = "BLADE FINISHER",
        startup = 0.14f, active = 0.46f, recovery = 0.30f,
        damage = 34f, meterGain = 0f, chipDamage = 8.5f,
        reach = 0.72f, hitHeight = 0.48f, hitstun = 0.85f, blockstun = 0.34f,
        hitstop = 0.14f, knockbackX = 1.65f, knockbackY = 1.55f, lungeSpeed = 1.28f,
        isHeavy = true, isSpecial = true, isLauncher = true, multiHits = 4,
    );

    val totalDuration: Float get() = startup + active + recovery
}

data class ComboGuideEntry(
    val name: String,
    val sequence: List<InputButton>,
    val note: String,
    val isSuper: Boolean = false,
)

val DefaultComboGuide = listOf(
    ComboGuideEntry(
        name = "TRIPLE SLASH",
        sequence = listOf(InputButton.LIGHT, InputButton.LIGHT, InputButton.LIGHT),
        note = "Fast 3-hit blade chain",
    ),
    ComboGuideEntry(
        name = "HELM SPLITTER",
        sequence = listOf(InputButton.LIGHT, InputButton.HEAVY),
        note = "Overhead weapon break",
    ),
    ComboGuideEntry(
        name = "MOON RISER",
        sequence = listOf(InputButton.LIGHT, InputButton.LIGHT, InputButton.HEAVY),
        note = "Rising crescent launcher (+meter)",
    ),
    ComboGuideEntry(
        name = "TEMPEST CLEAVE",
        sequence = listOf(InputButton.LIGHT, InputButton.HEAVY, InputButton.HEAVY),
        note = "Double heavy blade slam",
    ),
    ComboGuideEntry(
        name = "CYCLONE FINISH",
        sequence = listOf(InputButton.LIGHT, InputButton.LIGHT, InputButton.LIGHT, InputButton.HEAVY),
        note = "Max 4-hit sweeping slash",
    ),
    ComboGuideEntry(
        name = "SUPER CANCEL",
        sequence = listOf(InputButton.LIGHT, InputButton.LIGHT, InputButton.HEAVY, InputButton.SPECIAL),
        note = "Unleash crescent wave finisher at 100%",
        isSuper = true,
    ),
)

enum class FighterPose {
    IDLE, WALK, JUMP, BLOCK, ATTACK, HITSTUN, KNOCKDOWN, VICTORY, SPECIAL
}

data class FighterState(
    val profile: FighterProfile,
    val weapon: WeaponType = profile.defaultWeapon,
    val isPlayer: Boolean,
    val x: Float,              // World X in [-1f, +1f], floor visible roughly [-0.92, +0.92]
    val y: Float = 0f,         // Elevation above ground >= 0
    val vx: Float = 0f,
    val vy: Float = 0f,
    val facing: Int = 1,       // +1 right, -1 left
    val health: Float = 100f,
    val trailHealth: Float = 100f,
    val meter: Float = 0f,     // 0..100
    val roundsWon: Int = 0,
    val pose: FighterPose = FighterPose.IDLE,
    val currentAttack: AttackId? = null,
    val attackElapsed: Float = 0f,
    val attackHitsLanded: Int = 0,
    val lastHitTimestamp: Float = -10f,
    val attackConnected: Boolean = false,
    val comboChainCount: Int = 0,
    val activeInputSequence: List<InputButton> = emptyList(),
    val hitstunTimer: Float = 0f,
    val blockstunTimer: Float = 0f,
    val flashTimer: Float = 0f,
    val knockdownTimer: Float = 0f,
    val invulnTimer: Float = 0f,
    val isBlocking: Boolean = false,
    val isMovingLeft: Boolean = false,
    val isMovingRight: Boolean = false,
    val animTime: Float = 0f,
    val scarfPhase: Float = 0f,
    val comboCounter: Int = 0,
    val comboDamage: Int = 0,
    val comboTimer: Float = 0f,
    val lastComboTitle: String? = null,
    val lastComboTitleTimer: Float = 0f,
    val bufferedInput: InputButton? = null,
    val bufferTimer: Float = 0f,
    val maxComboMatch: Int = 0,
    val totalDamageMatch: Int = 0,
    val specialsLandedMatch: Int = 0,
) {
    val isGrounded: Boolean get() = y <= 0.001f
    val isMeterFull: Boolean get() = meter >= 100f
}

data class Particle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val maxLife: Float,
    val size: Float,
    val color: Color,
    val isStreak: Boolean = false,
)

data class Shockwave(
    val x: Float,
    val y: Float,
    val radius: Float,
    val maxRadius: Float,
    val life: Float,
    val maxLife: Float,
    val color: Color,
    val isVerticalSlash: Boolean = false,
)

data class FloatingCallout(
    val id: Long,
    val text: String,
    val x: Float,
    val y: Float,
    val life: Float,
    val maxLife: Float,
    val color: Color,
    val scale: Float = 1f,
)

data class SlashWave(
    val x: Float,
    val y: Float,
    val vx: Float,
    val size: Float,
    val life: Float,
    val maxLife: Float,
    val primaryColor: Color,
    val edgeColor: Color,
    val weapon: WeaponType,
)

data class AmbientFlake(
    val x: Float,
    val y: Float,
    val speedX: Float,
    val speedY: Float,
    val size: Float,
    val alpha: Float,
)

enum class MatchPhase {
    INTRO,
    FIGHTING,
    SUPER_FREEZE,
    ROUND_OVER,
    MATCH_OVER,
}

data class InputControlsState(
    val left: Boolean = false,
    val right: Boolean = false,
    val block: Boolean = false,
)

data class MatchState(
    val mode: GameMode = GameMode.ARCADE,
    val stage: StageId = StageId.CRIMSON_DOJO,
    val difficulty: Difficulty = Difficulty.FIGHTER,
    val player: FighterState = FighterState(FighterRoster[0], weapon = WeaponType.KATANA, isPlayer = true, x = -0.45f, facing = 1),
    val opponent: FighterState = FighterState(FighterRoster[1], weapon = WeaponType.DUAL_DAGGERS, isPlayer = false, x = 0.45f, facing = -1),
    val roundNumber: Int = 1,
    val timerSeconds: Float = 99f,
    val phase: MatchPhase = MatchPhase.INTRO,
    val phaseTimer: Float = 1.6f,
    val bannerText: String = "ROUND 1",
    val bannerAccent: Color = Color(0xFFFFB020),
    val hitstopTimer: Float = 0f,
    val shakeIntensity: Float = 0f,
    val superFreezeOwnerIsPlayer: Boolean = true,
    val superBannerTitle: String = "",
    val superFlashAlpha: Float = 0f,
    val particles: List<Particle> = emptyList(),
    val shockwaves: List<Shockwave> = emptyList(),
    val callouts: List<FloatingCallout> = emptyList(),
    val slashWaves: List<SlashWave> = emptyList(),
    val ambientFlakes: List<AmbientFlake> = emptyList(),
    val winnerIsPlayer: Boolean? = null,
    val isPaused: Boolean = false,
    val showMoveList: Boolean = false,
    val elapsedTime: Float = 0f,
    val screenTintFlash: Float = 0f,
)
