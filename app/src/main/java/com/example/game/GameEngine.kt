package com.example.game

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin 2D melee weapon fighting simulation engine.
 * Supports Katana, Twin Daggers, War Glaive, Heavy Odachi, and Iron Staff (zero guns),
 * with Light/Heavy combo chains, input buffering, cancel windows, special meter,
 * Super Cancel blade finishers, hitstop, and smart AI.
 */
class GameEngine(
    private val audio: GameAudio,
    private val onHapticEvent: (HapticEvent) -> Unit = {},
    private val onMatchFinished: (playerWon: Boolean, bestCombo: Int) -> Unit = { _, _ -> },
    private val onNewComboRecord: (combo: Int) -> Unit = {},
) {
    enum class HapticEvent { LIGHT, HEAVY, SUPER, BLOCK, KO }

    private val gravity = 5.4f
    private val arenaBound = 0.87f
    private val minSeparation = 0.19f
    private var nextCalloutId = 1L
    private var aiDecisionTimer = 0.2f
    private var aiDesiredAction: AiAction = AiAction.APPROACH
    private var aiComboRemaining: List<InputButton> = emptyList()
    private var trainingHealTimer = 0f

    private enum class AiAction {
        IDLE, APPROACH, RETREAT, BLOCK, JUMP_IN
    }

    fun createInitialMatch(
        playerProfile: FighterProfile,
        playerWeapon: WeaponType,
        opponentProfile: FighterProfile,
        opponentWeapon: WeaponType,
        stage: StageId,
        mode: GameMode,
        difficulty: Difficulty,
    ): MatchState {
        aiDecisionTimer = 0.35f
        aiComboRemaining = emptyList()
        trainingHealTimer = 0f
        return MatchState(
            mode = mode,
            stage = stage,
            difficulty = difficulty,
            player = FighterState(
                profile = playerProfile,
                weapon = playerWeapon,
                isPlayer = true,
                x = -0.44f,
                facing = 1,
                health = playerProfile.maxHealth,
                trailHealth = playerProfile.maxHealth,
                meter = if (mode == GameMode.TRAINING) 50f else 0f,
            ),
            opponent = FighterState(
                profile = opponentProfile,
                weapon = opponentWeapon,
                isPlayer = false,
                x = 0.44f,
                facing = -1,
                health = opponentProfile.maxHealth,
                trailHealth = opponentProfile.maxHealth,
                meter = 0f,
            ),
            roundNumber = 1,
            timerSeconds = 99f,
            phase = if (mode == GameMode.TRAINING) MatchPhase.FIGHTING else MatchPhase.INTRO,
            phaseTimer = if (mode == GameMode.TRAINING) 0f else 1.45f,
            bannerText = if (mode == GameMode.TRAINING) "TRAINING" else "ROUND 1",
            bannerAccent = Color(0xFFFFB020),
            ambientFlakes = createAmbientFlakes(stage),
        )
    }

    private fun createAmbientFlakes(stage: StageId): List<AmbientFlake> {
        val count = if (stage.hasRain) 48 else 26
        return List(count) {
            AmbientFlake(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                speedX = if (stage.hasRain) -0.22f else (Random.nextFloat() - 0.5f) * 0.08f,
                speedY = if (stage.hasRain) 1.15f + Random.nextFloat() * 0.5f else (if (stage.hasEclipse) -0.14f else 0.06f) + (Random.nextFloat() - 0.5f) * 0.05f,
                size = if (stage.hasRain) 1.5f + Random.nextFloat() * 1.5f else 2f + Random.nextFloat() * 3.5f,
                alpha = 0.25f + Random.nextFloat() * 0.5f,
            )
        }
    }

    fun queuePlayerInput(state: MatchState, button: InputButton): MatchState {
        if (state.isPaused || state.phase != MatchPhase.FIGHTING) return state
        return applyAttackInput(state, isPlayer = true, button = button)
    }

    fun triggerPlayerJump(state: MatchState): MatchState {
        if (state.isPaused || state.phase != MatchPhase.FIGHTING) return state
        val p = state.player
        if (!p.isGrounded || p.hitstunTimer > 0f || p.blockstunTimer > 0f || p.knockdownTimer > 0f) return state
        if (p.currentAttack != null && !p.currentAttack.isAerial) return state
        audio.playWhoosh()
        return state.copy(
            player = p.copy(
                vy = p.profile.jumpVelocity,
                y = 0.01f,
                pose = FighterPose.JUMP,
                isBlocking = false,
            )
        )
    }

    fun fillPlayerMeter(state: MatchState): MatchState {
        if (state.mode != GameMode.TRAINING) return state
        audio.playSuperReady()
        return state.copy(
            player = state.player.copy(meter = 100f),
            callouts = state.callouts + FloatingCallout(
                id = nextCalloutId++,
                text = "MAX METER!",
                x = state.player.x,
                y = state.player.y + 0.52f,
                life = 0.9f,
                maxLife = 0.9f,
                color = Color(0xFFFFDE59),
                scale = 1.15f,
            ),
            shockwaves = state.shockwaves + Shockwave(
                x = state.player.x,
                y = state.player.y + 0.22f,
                radius = 0.05f,
                maxRadius = 0.38f,
                life = 0.38f,
                maxLife = 0.38f,
                color = Color(0xFFFFDE59),
            ),
        )
    }

    fun step(state: MatchState, rawDt: Float, controls: InputControlsState): MatchState {
        if (state.isPaused) return state
        val dt = rawDt.coerceIn(0f, 0.04f)
        if (dt <= 0f) return state

        var s = state.copy(
            elapsedTime = state.elapsedTime + dt,
            shakeIntensity = (state.shakeIntensity - dt * 2.8f).coerceAtLeast(0f),
            superFlashAlpha = (state.superFlashAlpha - dt * 1.9f).coerceAtLeast(0f),
            screenTintFlash = (state.screenTintFlash - dt * 3.8f).coerceAtLeast(0f),
            ambientFlakes = updateAmbientFlakes(state.ambientFlakes, dt),
        )

        val fxDt = if (s.hitstopTimer > 0f || s.phase == MatchPhase.SUPER_FREEZE) dt * 0.25f else dt
        s = updateVfx(s, fxDt)

        if (s.hitstopTimer > 0f) {
            return s.copy(hitstopTimer = (s.hitstopTimer - dt).coerceAtLeast(0f))
        }

        when (s.phase) {
            MatchPhase.INTRO -> {
                val rem = s.phaseTimer - dt
                val banner = when {
                    rem > 0.65f -> if (s.roundNumber >= 3) "FINAL ROUND" else "ROUND ${s.roundNumber}"
                    rem > 0f -> "CLASH!"
                    else -> ""
                }
                val accent = if (rem <= 0.65f) Color(0xFFFF3D47) else Color(0xFFFFB020)
                if (s.phaseTimer > 0.65f && rem <= 0.65f) {
                    audio.playBell()
                }
                return if (rem <= 0f) {
                    s.copy(phase = MatchPhase.FIGHTING, phaseTimer = 0f, bannerText = "")
                } else {
                    s.copy(phaseTimer = rem, bannerText = banner, bannerAccent = accent)
                }
            }

            MatchPhase.SUPER_FREEZE -> {
                val rem = s.phaseTimer - dt
                if (rem <= 0f) {
                    val isP = s.superFreezeOwnerIsPlayer
                    val caster = if (isP) s.player else s.opponent
                    val wave = SlashWave(
                        x = caster.x + caster.facing * 0.16f,
                        y = caster.y + 0.26f,
                        vx = caster.facing * 1.55f,
                        size = 0.28f,
                        life = 0.58f,
                        maxLife = 0.58f,
                        primaryColor = caster.weapon.edgeGlow,
                        edgeColor = caster.weapon.bladeColor,
                        weapon = caster.weapon,
                    )
                    return s.copy(
                        phase = MatchPhase.FIGHTING,
                        phaseTimer = 0f,
                        superFlashAlpha = 0.85f,
                        shakeIntensity = 0.52f,
                        slashWaves = s.slashWaves + wave,
                    )
                }
                return s.copy(phaseTimer = rem)
            }

            MatchPhase.ROUND_OVER -> {
                val rem = s.phaseTimer - dt
                val p = updateFighterPhysics(s.player, dt)
                val o = updateFighterPhysics(s.opponent, dt)
                if (rem <= 0f) {
                    val pWins = p.roundsWon
                    val oWins = o.roundsWon
                    return if (pWins >= 2 || oWins >= 2) {
                        val playerWon = pWins > oWins
                        onMatchFinished(playerWon, p.maxComboMatch)
                        s.copy(
                            player = p,
                            opponent = o,
                            phase = MatchPhase.MATCH_OVER,
                            phaseTimer = 0f,
                            winnerIsPlayer = playerWon,
                            bannerText = if (playerWon) "VICTORY" else "DEFEAT",
                        )
                    } else {
                        s.copy(
                            player = p.copy(
                                x = -0.44f, y = 0f, vx = 0f, vy = 0f, facing = 1,
                                health = p.profile.maxHealth, trailHealth = p.profile.maxHealth,
                                pose = FighterPose.IDLE, currentAttack = null, attackElapsed = 0f,
                                hitstunTimer = 0f, blockstunTimer = 0f, knockdownTimer = 0f,
                                activeInputSequence = emptyList(), comboCounter = 0, comboDamage = 0,
                                lastComboTitle = null, bufferedInput = null,
                            ),
                            opponent = o.copy(
                                x = 0.44f, y = 0f, vx = 0f, vy = 0f, facing = -1,
                                health = o.profile.maxHealth, trailHealth = o.profile.maxHealth,
                                pose = FighterPose.IDLE, currentAttack = null, attackElapsed = 0f,
                                hitstunTimer = 0f, blockstunTimer = 0f, knockdownTimer = 0f,
                                activeInputSequence = emptyList(), comboCounter = 0, comboDamage = 0,
                                lastComboTitle = null, bufferedInput = null,
                            ),
                            roundNumber = s.roundNumber + 1,
                            timerSeconds = 99f,
                            phase = MatchPhase.INTRO,
                            phaseTimer = 1.45f,
                            bannerText = if (s.roundNumber + 1 >= 3) "FINAL ROUND" else "ROUND ${s.roundNumber + 1}",
                            bannerAccent = Color(0xFFFFB020),
                            slashWaves = emptyList(),
                        )
                    }
                }
                return s.copy(player = p, opponent = o, phaseTimer = rem)
            }

            MatchPhase.MATCH_OVER -> {
                val p = updateFighterPhysics(s.player, dt)
                val o = updateFighterPhysics(s.opponent, dt)
                return s.copy(player = p, opponent = o)
            }

            MatchPhase.FIGHTING -> Unit
        }

        val pInput = s.player.copy(
            isMovingLeft = controls.left && !controls.block,
            isMovingRight = controls.right && !controls.block,
            isBlocking = controls.block && s.player.isGrounded && s.player.currentAttack == null && s.player.hitstunTimer <= 0f && s.player.knockdownTimer <= 0f,
        )
        s = s.copy(player = pInput)

        s = if (s.mode == GameMode.TRAINING) {
            updateTrainingDummy(s, dt)
        } else {
            updateAi(s, dt)
        }

        val pFacing = if (s.player.currentAttack == null && s.player.hitstunTimer <= 0f && s.player.knockdownTimer <= 0f) {
            if (s.opponent.x >= s.player.x) 1 else -1
        } else s.player.facing
        val oFacing = if (s.opponent.currentAttack == null && s.opponent.hitstunTimer <= 0f && s.opponent.knockdownTimer <= 0f) {
            if (s.player.x >= s.opponent.x) 1 else -1
        } else s.opponent.facing

        s = s.copy(
            player = updateFighterState(s.player.copy(facing = pFacing), dt),
            opponent = updateFighterState(s.opponent.copy(facing = oFacing), dt),
        )

        s = consumeBufferedInput(s, isPlayer = true)
        s = consumeBufferedInput(s, isPlayer = false)

        s = resolvePushboxes(s)

        s = resolveAttackHit(s, attackerIsPlayer = true)
        s = resolveAttackHit(s, attackerIsPlayer = false)

        if (s.mode == GameMode.ARCADE) {
            val newTimer = (s.timerSeconds - dt).coerceAtLeast(0f)
            s = s.copy(timerSeconds = newTimer)
            if (newTimer <= 0f) {
                return finishRound(s, timeout = true)
            }
            if (s.player.health <= 0f || s.opponent.health <= 0f) {
                return finishRound(s, timeout = false)
            }
        } else {
            if (s.opponent.health <= 5f && s.opponent.hitstunTimer <= 0f) {
                s = s.copy(opponent = s.opponent.copy(health = s.opponent.profile.maxHealth, trailHealth = s.opponent.profile.maxHealth))
            }
        }

        return s
    }

    private fun updateTrainingDummy(state: MatchState, dt: Float): MatchState {
        var o = state.opponent.copy(isMovingLeft = false, isMovingRight = false, isBlocking = false)
        if (state.player.comboTimer <= 0f && o.hitstunTimer <= 0f && o.health < o.profile.maxHealth) {
            trainingHealTimer += dt
            if (trainingHealTimer >= 1.1f) {
                o = o.copy(health = o.profile.maxHealth, trailHealth = o.profile.maxHealth)
                trainingHealTimer = 0f
            }
        } else {
            trainingHealTimer = 0f
        }
        return state.copy(opponent = o)
    }

    private fun updateAi(state: MatchState, dt: Float): MatchState {
        var s = state
        val o = s.opponent
        val p = s.player
        val dist = abs(p.x - o.x)

        if (aiComboRemaining.isNotEmpty() && o.hitstunTimer <= 0f && o.knockdownTimer <= 0f) {
            val nextBtn = aiComboRemaining.first()
            if (o.currentAttack == null || canCancelAttack(o, nextBtn)) {
                s = applyAttackInput(s, isPlayer = false, button = nextBtn)
                aiComboRemaining = aiComboRemaining.drop(1)
            }
        }

        aiDecisionTimer -= dt
        if (aiDecisionTimer <= 0f) {
            val diff = s.difficulty
            aiDecisionTimer = when (diff) {
                Difficulty.ROOKIE -> 0.42f + Random.nextFloat() * 0.35f
                Difficulty.FIGHTER -> 0.24f + Random.nextFloat() * 0.26f
                Difficulty.MASTER -> 0.14f + Random.nextFloat() * 0.18f
            }

            if (o.isMeterFull && dist < 0.72f && o.hitstunTimer <= 0f && Random.nextFloat() < diff.aiComboChance) {
                s = applyAttackInput(s, isPlayer = false, button = InputButton.SPECIAL)
                return s
            }

            val engageRange = 0.36f * o.weapon.reachMultiplier
            if (p.currentAttack != null && dist < 0.46f && Random.nextFloat() < diff.aiBlockChance) {
                aiDesiredAction = AiAction.BLOCK
            } else if (dist > engageRange) {
                aiDesiredAction = if (Random.nextFloat() < 0.12f * diff.aiAggression && o.isGrounded) {
                    AiAction.JUMP_IN
                } else {
                    AiAction.APPROACH
                }
            } else {
                val roll = Random.nextFloat()
                when {
                    roll < diff.aiAggression * 0.85f -> {
                        aiComboRemaining = if (Random.nextFloat() < diff.aiComboChance) {
                            when (Random.nextInt(4)) {
                                0 -> listOf(InputButton.LIGHT, InputButton.LIGHT, InputButton.HEAVY)
                                1 -> listOf(InputButton.LIGHT, InputButton.HEAVY)
                                2 -> listOf(InputButton.LIGHT, InputButton.LIGHT, InputButton.LIGHT, InputButton.HEAVY)
                                else -> listOf(InputButton.LIGHT, InputButton.LIGHT, InputButton.LIGHT)
                            }
                        } else {
                            listOf(if (Random.nextBoolean()) InputButton.LIGHT else InputButton.HEAVY)
                        }
                        aiDesiredAction = AiAction.IDLE
                    }
                    roll < diff.aiAggression + 0.18f -> aiDesiredAction = AiAction.RETREAT
                    else -> aiDesiredAction = AiAction.BLOCK
                }
            }
        }

        val curO = s.opponent
        val moveDir = if (p.x >= curO.x) 1 else -1
        val canMove = curO.currentAttack == null && curO.hitstunTimer <= 0f && curO.knockdownTimer <= 0f

        val nextO = when (aiDesiredAction) {
            AiAction.APPROACH -> curO.copy(
                isMovingRight = canMove && moveDir > 0,
                isMovingLeft = canMove && moveDir < 0,
                isBlocking = false,
            )
            AiAction.RETREAT -> curO.copy(
                isMovingRight = canMove && moveDir < 0,
                isMovingLeft = canMove && moveDir > 0,
                isBlocking = false,
            )
            AiAction.BLOCK -> curO.copy(
                isMovingLeft = false,
                isMovingRight = false,
                isBlocking = canMove && curO.isGrounded,
            )
            AiAction.JUMP_IN -> {
                aiDesiredAction = AiAction.APPROACH
                if (canMove && curO.isGrounded) {
                    curO.copy(vy = curO.profile.jumpVelocity * 0.94f, y = 0.01f, pose = FighterPose.JUMP)
                } else curO
            }
            AiAction.IDLE -> curO.copy(isMovingLeft = false, isMovingRight = false, isBlocking = false)
        }
        return s.copy(opponent = nextO)
    }

    private fun applyAttackInput(state: MatchState, isPlayer: Boolean, button: InputButton): MatchState {
        val f = if (isPlayer) state.player else state.opponent
        if (f.hitstunTimer > 0f || f.blockstunTimer > 0f || f.knockdownTimer > 0f) {
            return state
        }

        if (button == InputButton.SPECIAL) {
            if (!f.isMeterFull) return state
            val canSuperCancel = f.currentAttack == null || (f.currentAttack != AttackId.SPECIAL_FINISHER && f.attackConnected)
            if (!canSuperCancel) {
                return updateFighterInState(state, isPlayer, f.copy(bufferedInput = InputButton.SPECIAL, bufferTimer = 0.18f))
            }
            return launchSpecialMove(state, isPlayer, f)
        }

        if (f.currentAttack == null) {
            val attack = if (!f.isGrounded) {
                if (button == InputButton.LIGHT) AttackId.AIR_LIGHT else AttackId.AIR_HEAVY
            } else {
                if (button == InputButton.LIGHT) AttackId.LIGHT_1 else AttackId.HEAVY_1
            }
            return startAttack(state, isPlayer, f, attack, resetChain = true, comboTitle = null)
        }

        if (canCancelAttack(f, button)) {
            val next = resolveComboFollowUp(f, button)
            if (next != null) {
                val (attack, title) = next
                return startAttack(state, isPlayer, f, attack, resetChain = false, comboTitle = title)
            }
        }

        return updateFighterInState(state, isPlayer, f.copy(bufferedInput = button, bufferTimer = 0.18f))
    }

    private fun consumeBufferedInput(state: MatchState, isPlayer: Boolean): MatchState {
        val f = if (isPlayer) state.player else state.opponent
        val buf = f.bufferedInput ?: return state
        if (f.bufferTimer <= 0f) {
            return updateFighterInState(state, isPlayer, f.copy(bufferedInput = null))
        }
        if (f.hitstunTimer > 0f || f.knockdownTimer > 0f) return state
        if (f.currentAttack == null || canCancelAttack(f, buf)) {
            val cleared = updateFighterInState(state, isPlayer, f.copy(bufferedInput = null, bufferTimer = 0f))
            return applyAttackInput(cleared, isPlayer, buf)
        }
        return state
    }

    private fun canCancelAttack(f: FighterState, button: InputButton): Boolean {
        val atk = f.currentAttack ?: return true
        if (atk == AttackId.SPECIAL_FINISHER) return false
        if (button == InputButton.SPECIAL && f.isMeterFull) return f.attackElapsed >= atk.startup * 0.75f
        if (atk.isAerial) return false
        val minCancelTime = if (f.attackConnected) atk.startup + atk.active * 0.35f else atk.startup + atk.active * 0.85f
        val maxCancelTime = atk.totalDuration - 0.02f
        return f.attackElapsed in minCancelTime..maxCancelTime && resolveComboFollowUp(f, button) != null
    }

    private fun resolveComboFollowUp(f: FighterState, button: InputButton): Pair<AttackId, String?>? {
        val cur = f.currentAttack ?: return null
        return when (cur) {
            AttackId.LIGHT_1 -> when (button) {
                InputButton.LIGHT -> AttackId.LIGHT_2 to null
                InputButton.HEAVY -> AttackId.HEAVY_COMBO_OVERHEAD to "HELM SPLITTER!"
                InputButton.SPECIAL -> null
            }
            AttackId.LIGHT_2 -> when (button) {
                InputButton.LIGHT -> AttackId.LIGHT_3 to "TRIPLE SLASH!"
                InputButton.HEAVY -> AttackId.HEAVY_LAUNCHER to "MOON RISER!"
                InputButton.SPECIAL -> null
            }
            AttackId.LIGHT_3 -> when (button) {
                InputButton.HEAVY -> AttackId.HEAVY_FINISHER to "CYCLONE FINISH!"
                else -> null
            }
            AttackId.HEAVY_1, AttackId.HEAVY_COMBO_OVERHEAD -> when (button) {
                InputButton.HEAVY -> AttackId.HEAVY_FINISHER to "TEMPEST CLEAVE!"
                else -> null
            }
            else -> null
        }
    }

    private fun startAttack(
        state: MatchState,
        isPlayer: Boolean,
        fighter: FighterState,
        attack: AttackId,
        resetChain: Boolean,
        comboTitle: String?,
    ): MatchState {
        audio.playWhoosh()
        val seq = if (resetChain) listOf(attack.button) else (fighter.activeInputSequence + attack.button).takeLast(5)
        val lungeDir = fighter.facing.toFloat()
        val newVx = if (fighter.isGrounded) lungeDir * attack.lungeSpeed else fighter.vx + lungeDir * attack.lungeSpeed * 0.4f
        val newVy = if (attack.isLauncher && fighter.isGrounded) 0.55f else fighter.vy

        val updated = fighter.copy(
            pose = FighterPose.ATTACK,
            currentAttack = attack,
            attackElapsed = 0f,
            attackHitsLanded = 0,
            lastHitTimestamp = -10f,
            attackConnected = false,
            isBlocking = false,
            vx = newVx,
            vy = newVy,
            activeInputSequence = seq,
            comboChainCount = if (resetChain) 1 else fighter.comboChainCount + 1,
            lastComboTitle = comboTitle ?: fighter.lastComboTitle,
            lastComboTitleTimer = if (comboTitle != null) 1.25f else fighter.lastComboTitleTimer,
            bufferedInput = null,
            bufferTimer = 0f,
        )

        val extraParticles = if (comboTitle != null) {
            spawnBurst(
                x = fighter.x + fighter.facing * 0.16f,
                y = fighter.y + 0.28f,
                count = 12,
                color = fighter.weapon.edgeGlow,
                speed = 0.95f,
            )
        } else emptyList()

        return updateFighterInState(state, isPlayer, updated).copy(
            particles = state.particles + extraParticles,
        )
    }

    private fun launchSpecialMove(state: MatchState, isPlayer: Boolean, fighter: FighterState): MatchState {
        audio.playSuperActivate()
        onHapticEvent(HapticEvent.SUPER)
        val wasSuperCancel = fighter.currentAttack != null
        val seq = if (wasSuperCancel) {
            (fighter.activeInputSequence + InputButton.SPECIAL).takeLast(5)
        } else {
            listOf(InputButton.SPECIAL)
        }
        val title = if (wasSuperCancel) "SUPER CANCEL!" else fighter.profile.specialName
        val updated = fighter.copy(
            meter = 0f,
            pose = FighterPose.SPECIAL,
            currentAttack = AttackId.SPECIAL_FINISHER,
            attackElapsed = 0f,
            attackHitsLanded = 0,
            lastHitTimestamp = -10f,
            attackConnected = false,
            invulnTimer = 0.85f,
            isBlocking = false,
            vx = fighter.facing * AttackId.SPECIAL_FINISHER.lungeSpeed,
            activeInputSequence = seq,
            lastComboTitle = title,
            lastComboTitleTimer = 1.6f,
            specialsLandedMatch = fighter.specialsLandedMatch + 1,
            bufferedInput = null,
            bufferTimer = 0f,
        )

        val burst = spawnBurst(fighter.x, fighter.y + 0.26f, count = 28, color = fighter.weapon.edgeGlow, speed = 1.7f) +
            spawnBurst(fighter.x, fighter.y + 0.26f, count = 16, color = fighter.weapon.bladeColor, speed = 1.25f)

        return updateFighterInState(state, isPlayer, updated).copy(
            phase = MatchPhase.SUPER_FREEZE,
            phaseTimer = 0.56f,
            superFreezeOwnerIsPlayer = isPlayer,
            superBannerTitle = fighter.profile.specialName,
            superFlashAlpha = 1f,
            screenTintFlash = 0.65f,
            shakeIntensity = 0.35f,
            particles = state.particles + burst,
            shockwaves = state.shockwaves + Shockwave(
                x = fighter.x,
                y = fighter.y + 0.25f,
                radius = 0.06f,
                maxRadius = 0.78f,
                life = 0.55f,
                maxLife = 0.55f,
                color = fighter.weapon.edgeGlow,
                isVerticalSlash = true,
            ),
            callouts = state.callouts + FloatingCallout(
                id = nextCalloutId++,
                text = if (wasSuperCancel) "SUPER CANCEL!" else "${fighter.weapon.shortName}!",
                x = fighter.x,
                y = fighter.y + 0.56f,
                life = 1.0f,
                maxLife = 1.0f,
                color = fighter.weapon.edgeGlow,
                scale = 1.32f,
            ),
        )
    }

    private fun updateFighterState(f: FighterState, dt: Float): FighterState {
        // Weapon speed scales attack animation pacing!
        val atkDt = dt * f.weapon.speedMultiplier

        var next = f.copy(
            animTime = f.animTime + dt,
            scarfPhase = f.scarfPhase + dt * (5f + abs(f.vx) * 6f),
            hitstunTimer = (f.hitstunTimer - dt).coerceAtLeast(0f),
            blockstunTimer = (f.blockstunTimer - dt).coerceAtLeast(0f),
            flashTimer = (f.flashTimer - dt).coerceAtLeast(0f),
            knockdownTimer = (f.knockdownTimer - dt).coerceAtLeast(0f),
            invulnTimer = (f.invulnTimer - dt).coerceAtLeast(0f),
            bufferTimer = (f.bufferTimer - dt).coerceAtLeast(0f),
            lastComboTitleTimer = (f.lastComboTitleTimer - dt).coerceAtLeast(0f),
        )

        if (next.trailHealth > next.health) {
            val drainSpeed = if (next.hitstunTimer > 0f) 10f else 48f
            next = next.copy(trailHealth = (next.trailHealth - drainSpeed * dt).coerceAtLeast(next.health))
        } else {
            next = next.copy(trailHealth = next.health)
        }

        if (next.comboTimer > 0f) {
            val ct = next.comboTimer - dt
            next = if (ct <= 0f) {
                next.copy(
                    comboTimer = 0f,
                    comboCounter = 0,
                    comboDamage = 0,
                    activeInputSequence = if (next.currentAttack == null) emptyList() else next.activeInputSequence,
                )
            } else {
                next.copy(comboTimer = ct)
            }
        } else if (next.currentAttack == null && next.activeInputSequence.isNotEmpty()) {
            next = next.copy(activeInputSequence = emptyList())
        }

        if (next.currentAttack != null) {
            val atk = next.currentAttack
            val stepDt = if (atk.isSpecial) dt else atkDt
            val newElapsed = next.attackElapsed + stepDt
            if (newElapsed >= atk.totalDuration || (atk.isAerial && next.isGrounded && newElapsed > 0.08f)) {
                next = next.copy(
                    currentAttack = null,
                    attackElapsed = 0f,
                    pose = if (next.isGrounded) FighterPose.IDLE else FighterPose.JUMP,
                )
            } else {
                next = next.copy(attackElapsed = newElapsed)
            }
        }

        if (next.currentAttack == null && next.hitstunTimer <= 0f && next.blockstunTimer <= 0f && next.knockdownTimer <= 0f) {
            val walkSpeed = 0.78f * next.profile.moveSpeed
            val targetVx = when {
                next.isMovingRight -> walkSpeed
                next.isMovingLeft -> -walkSpeed
                else -> 0f
            }
            next = next.copy(vx = targetVx)
        } else if (next.isGrounded) {
            next = next.copy(vx = next.vx * (1f - (dt * 7.5f).coerceAtMost(0.95f)))
        }

        next = updateFighterPhysics(next, dt)

        val pose = when {
            next.knockdownTimer > 0f || next.health <= 0f -> FighterPose.KNOCKDOWN
            next.hitstunTimer > 0f -> FighterPose.HITSTUN
            next.currentAttack == AttackId.SPECIAL_FINISHER -> FighterPose.SPECIAL
            next.currentAttack != null -> FighterPose.ATTACK
            next.isBlocking || next.blockstunTimer > 0f -> FighterPose.BLOCK
            !next.isGrounded -> FighterPose.JUMP
            abs(next.vx) > 0.06f -> FighterPose.WALK
            else -> FighterPose.IDLE
        }

        return next.copy(pose = pose)
    }

    private fun updateFighterPhysics(f: FighterState, dt: Float): FighterState {
        val x = (f.x + f.vx * dt).coerceIn(-arenaBound, arenaBound)
        var y = f.y + f.vy * dt
        var vy = f.vy
        if (y > 0f || vy > 0f) {
            vy -= gravity * dt
        }
        if (y <= 0f) {
            y = 0f
            vy = 0f
        }
        return f.copy(x = x, y = y, vy = vy)
    }

    private fun resolvePushboxes(state: MatchState): MatchState {
        val p = state.player
        val o = state.opponent
        val heightDiff = abs(p.y - o.y)
        if (heightDiff > 0.36f) return state
        val dx = o.x - p.x
        val dist = abs(dx)
        if (dist < minSeparation) {
            val push = (minSeparation - dist) * 0.5f
            val dir = if (dx >= 0f) 1f else -1f
            val newPx = (p.x - dir * push).coerceIn(-arenaBound, arenaBound)
            val newOx = (o.x + dir * push).coerceIn(-arenaBound, arenaBound)
            return state.copy(player = p.copy(x = newPx), opponent = o.copy(x = newOx))
        }
        return state
    }

    private fun resolveAttackHit(state: MatchState, attackerIsPlayer: Boolean): MatchState {
        val attacker = if (attackerIsPlayer) state.player else state.opponent
        val defender = if (attackerIsPlayer) state.opponent else state.player
        val atk = attacker.currentAttack ?: return state
        if (defender.invulnTimer > 0f || defender.knockdownTimer > 0f || defender.health <= 0f) return state

        val inActive = attacker.attackElapsed >= atk.startup && attacker.attackElapsed <= atk.startup + atk.active
        if (!inActive) return state

        val hitInterval = if (atk.multiHits > 1) atk.active / atk.multiHits else atk.active + 1f
        if (attacker.attackHitsLanded >= atk.multiHits) return state
        if (attacker.attackElapsed - attacker.lastHitTimestamp < hitInterval * 0.92f) return state

        val weaponReach = atk.reach * if (atk.isSpecial) 1.0f else attacker.weapon.reachMultiplier
        val dx = defender.x - attacker.x
        val inFront = dx * attacker.facing >= -0.08f
        val distX = abs(dx)
        val distY = abs((defender.y + 0.16f) - (attacker.y + 0.16f))
        if (!inFront || distX > weaponReach || distY > atk.hitHeight) return state

        val wasMeterFullBefore = attacker.isMeterFull
        val isBlocked = defender.isBlocking && defender.isGrounded && !atk.isLauncher && atk.button != InputButton.SPECIAL
        val isLastMultiHit = attacker.attackHitsLanded + 1 >= atk.multiHits

        val hitX = (attacker.x + defender.x) * 0.5f + attacker.facing * 0.05f
        val hitY = defender.y + if (atk.isLauncher) 0.34f else 0.26f

        if (isBlocked) {
            audio.playBlock()
            onHapticEvent(HapticEvent.BLOCK)
            val chip = (atk.chipDamage / atk.multiHits) * attacker.profile.damageMultiplier * attacker.weapon.damageMultiplier
            val newDefHealth = (defender.health - chip).coerceAtLeast(1f)
            val newAtkMeter = (attacker.meter + (atk.meterGain * 0.35f / atk.multiHits) * attacker.weapon.meterMultiplier).coerceAtMost(100f)
            val newDefMeter = (defender.meter + 8.5f / atk.multiHits).coerceAtMost(100f)

            val updatedAttacker = attacker.copy(
                attackHitsLanded = attacker.attackHitsLanded + 1,
                lastHitTimestamp = attacker.attackElapsed,
                attackConnected = true,
                meter = newAtkMeter,
            )
            val updatedDefender = defender.copy(
                health = newDefHealth,
                meter = newDefMeter,
                blockstunTimer = atk.blockstun,
                vx = attacker.facing * atk.knockbackX * 0.52f,
                flashTimer = 0.06f,
            )

            var next = updateFighterInState(state, attackerIsPlayer, updatedAttacker)
            next = updateFighterInState(next, !attackerIsPlayer, updatedDefender)
            return next.copy(
                hitstopTimer = atk.hitstop * 0.55f,
                shakeIntensity = (next.shakeIntensity + 0.08f).coerceAtMost(0.4f),
                particles = next.particles + spawnBurst(hitX, hitY, count = 10, color = Color(0xFFFFFFFF), speed = 1.0f),
                shockwaves = next.shockwaves + Shockwave(
                    x = hitX, y = hitY, radius = 0.03f, maxRadius = 0.22f, life = 0.22f, maxLife = 0.22f, color = Color(0xFF69E7FF),
                ),
                callouts = next.callouts + FloatingCallout(
                    id = nextCalloutId++,
                    text = "PARRY",
                    x = hitX,
                    y = hitY + 0.16f,
                    life = 0.55f,
                    maxLife = 0.55f,
                    color = Color(0xFF69E7FF),
                    scale = 0.85f,
                ),
            )
        }

        // CLEAN BLADE HIT!
        val newCombo = if (attacker.comboTimer > 0f) attacker.comboCounter + 1 else 1
        val scaling = (1f - (newCombo - 1) * 0.055f).coerceAtLeast(0.55f)
        val rawDmg = (atk.damage / atk.multiHits) * attacker.profile.damageMultiplier * attacker.weapon.damageMultiplier * scaling
        val finalDmg = rawDmg.coerceAtLeast(2f)
        val dmgInt = finalDmg.roundToInt().coerceAtLeast(1)

        val comboMeterBonus = if (newCombo >= 3 && atk.isHeavy && !atk.isSpecial) 10f else 0f
        val newAtkMeter = if (atk.isSpecial) attacker.meter else (attacker.meter + (atk.meterGain / atk.multiHits) * attacker.weapon.meterMultiplier + comboMeterBonus).coerceAtMost(100f)
        val newDefMeter = (defender.meter + if (atk.isSpecial) 4f else 7f / atk.multiHits).coerceAtMost(100f)

        if (!wasMeterFullBefore && newAtkMeter >= 100f && attackerIsPlayer) {
            audio.playSuperReady()
        }

        when {
            atk.isSpecial -> {
                audio.playSuperHit()
                onHapticEvent(HapticEvent.SUPER)
            }
            atk.isHeavy -> {
                audio.playHeavyHit(newCombo)
                onHapticEvent(HapticEvent.HEAVY)
            }
            else -> {
                audio.playLightHit(newCombo)
                onHapticEvent(HapticEvent.LIGHT)
            }
        }

        val newComboDmg = if (attacker.comboTimer > 0f) attacker.comboDamage + dmgInt else dmgInt
        val newBest = maxOf(attacker.maxComboMatch, newCombo)
        if (attackerIsPlayer && newCombo > attacker.maxComboMatch && newCombo >= 2) {
            onNewComboRecord(newCombo)
        }

        val updatedAttacker = attacker.copy(
            attackHitsLanded = attacker.attackHitsLanded + 1,
            lastHitTimestamp = attacker.attackElapsed,
            attackConnected = true,
            meter = newAtkMeter,
            comboCounter = newCombo,
            comboDamage = newComboDmg,
            comboTimer = 1.25f,
            maxComboMatch = newBest,
            totalDamageMatch = attacker.totalDamageMatch + dmgInt,
        )

        val applyFullLaunch = !atk.isSpecial || isLastMultiHit
        val launchVy = when {
            !applyFullLaunch -> 0.25f
            !defender.isGrounded && !atk.isLauncher -> 0.75f
            else -> atk.knockbackY
        }
        val pushVx = attacker.facing * if (applyFullLaunch) atk.knockbackX else atk.knockbackX * 0.25f

        val newDefHealth = (defender.health - finalDmg).coerceAtLeast(if (state.mode == GameMode.TRAINING) 1f else 0f)
        val updatedDefender = defender.copy(
            health = newDefHealth,
            meter = newDefMeter,
            hitstunTimer = atk.hitstun,
            vx = pushVx,
            vy = launchVy,
            y = if (launchVy > 0.1f && defender.isGrounded) 0.02f else defender.y,
            flashTimer = 0.11f,
            isBlocking = false,
            currentAttack = null,
            attackElapsed = 0f,
            activeInputSequence = emptyList(),
            bufferedInput = null,
        )

        val burstColor = if (atk.isHeavy) attacker.weapon.edgeGlow else attacker.weapon.bladeColor
        val sparkCount = when {
            atk.isSpecial -> 22
            atk.isHeavy -> 14
            else -> 9
        }

        var next = updateFighterInState(state, attackerIsPlayer, updatedAttacker)
        next = updateFighterInState(next, !attackerIsPlayer, updatedDefender)
        return next.copy(
            hitstopTimer = if (atk.isSpecial && !isLastMultiHit) 0.045f else atk.hitstop,
            shakeIntensity = (next.shakeIntensity + when {
                atk.isSpecial -> 0.42f
                atk.isHeavy -> 0.22f
                else -> 0.08f
            }).coerceAtMost(0.65f),
            screenTintFlash = if (atk.isSpecial && isLastMultiHit) 0.55f else next.screenTintFlash,
            particles = next.particles +
                spawnBurst(hitX, hitY, count = sparkCount, color = burstColor, speed = if (atk.isHeavy) 1.6f else 1.1f) +
                if (atk.isHeavy) spawnBurst(hitX, hitY, count = 6, color = Color.White, speed = 1.25f) else emptyList(),
            shockwaves = next.shockwaves + Shockwave(
                x = hitX,
                y = hitY,
                radius = 0.04f,
                maxRadius = when {
                    atk.isSpecial -> 0.54f
                    atk.isHeavy -> 0.34f
                    else -> 0.20f
                },
                life = if (atk.isHeavy) 0.30f else 0.20f,
                maxLife = if (atk.isHeavy) 0.30f else 0.20f,
                color = burstColor,
                isVerticalSlash = atk.isLauncher || atk.isHeavy,
            ),
            callouts = next.callouts + FloatingCallout(
                id = nextCalloutId++,
                text = if (atk.isSpecial && isLastMultiHit) "SLASH -$dmgInt" else "-$dmgInt",
                x = hitX + (Random.nextFloat() - 0.5f) * 0.08f,
                y = hitY + 0.14f,
                life = 0.65f,
                maxLife = 0.65f,
                color = burstColor,
                scale = when {
                    atk.isSpecial -> 1.35f
                    atk.isHeavy -> 1.15f
                    else -> 0.92f
                },
            ),
        )
    }

    private fun finishRound(state: MatchState, timeout: Boolean): MatchState {
        audio.playKo()
        onHapticEvent(HapticEvent.KO)
        val p = state.player
        val o = state.opponent
        val playerWon = if (timeout) p.health >= o.health else o.health <= 0f && p.health > 0f
        val draw = !timeout && p.health <= 0f && o.health <= 0f

        val nextP = if (playerWon && !draw) p.copy(roundsWon = p.roundsWon + 1, pose = FighterPose.VICTORY) else p.copy(pose = FighterPose.KNOCKDOWN)
        val nextO = if (!playerWon && !draw) o.copy(roundsWon = o.roundsWon + 1, pose = FighterPose.VICTORY) else o.copy(pose = FighterPose.KNOCKDOWN)

        val banner = when {
            draw -> "DOUBLE K.O.!"
            timeout -> "TIME OVER!"
            playerWon && p.health >= p.profile.maxHealth -> "PERFECT K.O.!"
            else -> "K.O.!"
        }
        return state.copy(
            player = nextP,
            opponent = nextO,
            phase = MatchPhase.ROUND_OVER,
            phaseTimer = 2.0f,
            bannerText = banner,
            bannerAccent = if (playerWon) Color(0xFFFFDE59) else Color(0xFFFF3D47),
            shakeIntensity = 0.62f,
            screenTintFlash = 0.72f,
            hitstopTimer = 0.24f,
            shockwaves = state.shockwaves + Shockwave(
                x = if (playerWon) o.x else p.x,
                y = 0.28f,
                radius = 0.08f,
                maxRadius = 0.85f,
                life = 0.7f,
                maxLife = 0.7f,
                color = Color(0xFFFFDE59),
            ),
        )
    }

    private fun updateFighterInState(state: MatchState, isPlayer: Boolean, updated: FighterState): MatchState =
        if (isPlayer) state.copy(player = updated) else state.copy(opponent = updated)

    private fun spawnBurst(x: Float, y: Float, count: Int, color: Color, speed: Float): List<Particle> {
        return List(count) {
            val angle = Random.nextDouble(0.0, Math.PI * 2.0)
            val spd = (0.35f + Random.nextFloat() * 0.85f) * speed
            Particle(
                x = x,
                y = y,
                vx = (cos(angle) * spd).toFloat(),
                vy = (sin(angle) * spd).toFloat() + 0.25f,
                life = 0.24f + Random.nextFloat() * 0.26f,
                maxLife = 0.50f,
                size = 3f + Random.nextFloat() * 5f,
                color = color,
                isStreak = Random.nextFloat() < 0.72f,
            )
        }
    }

    private fun updateVfx(state: MatchState, dt: Float): MatchState {
        val particles = state.particles.mapNotNull { p ->
            val life = p.life - dt
            if (life <= 0f) null else p.copy(
                x = p.x + p.vx * dt,
                y = p.y + p.vy * dt,
                vy = p.vy - 2.4f * dt,
                life = life,
            )
        }
        val shockwaves = state.shockwaves.mapNotNull { sw ->
            val life = sw.life - dt
            if (life <= 0f) null else {
                val progress = 1f - (life / sw.maxLife)
                sw.copy(
                    radius = sw.maxRadius * (1f - (1f - progress) * (1f - progress)),
                    life = life,
                )
            }
        }
        val callouts = state.callouts.mapNotNull { c ->
            val life = c.life - dt
            if (life <= 0f) null else c.copy(y = c.y + 0.34f * dt, life = life)
        }
        val waves = state.slashWaves.mapNotNull { w ->
            val life = w.life - dt
            if (life <= 0f) null else w.copy(x = w.x + w.vx * dt, life = life)
        }
        return state.copy(
            particles = particles,
            shockwaves = shockwaves,
            callouts = callouts,
            slashWaves = waves,
        )
    }

    private fun updateAmbientFlakes(flakes: List<AmbientFlake>, dt: Float): List<AmbientFlake> {
        return flakes.map { f ->
            var nx = f.x + f.speedX * dt
            var ny = f.y + f.speedY * dt
            if (nx < 0f) nx += 1f
            if (nx > 1f) nx -= 1f
            if (ny > 1f) ny -= 1f
            if (ny < 0f) ny += 1f
            f.copy(x = nx, y = ny)
        }
    }
}
