package com.example.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * 3D perspective camera projection helper mapping world (x, y, z) to screen coordinates.
 * y >= 0 is elevation above the floor plane; z > 0 goes into the screen toward the horizon.
 */
private class Camera3D(
    val viewWidth: Float,
    val viewHeight: Float,
    val camX: Float,
    val camY: Float,
    val camZ: Float,
    val fovScale: Float,
    val shakeX: Float,
    val shakeY: Float,
) {
    private val horizonY = if (viewWidth > viewHeight) viewHeight * 0.41f else viewHeight * 0.45f

    fun depthScale(z: Float): Float {
        val dz = (z - camZ).coerceAtLeast(0.45f)
        return fovScale / dz
    }

    fun project(wx: Float, wy: Float, wz: Float): Offset {
        val s = depthScale(wz)
        val sx = viewWidth * 0.5f + (wx - camX) * s + shakeX
        val sy = horizonY + (camY - wy) * s + shakeY
        return Offset(sx, sy)
    }
}

@Composable
fun ArenaCanvas(
    match: MatchState,
    modifier: Modifier = Modifier,
) {
    val stage = match.stage
    Box(modifier = modifier) {
        // Atmospheric dojo backdrop behind the 3D arena deck
        Image(
            painter = painterResource(id = R.drawable.img_arena_dojo_1797935871147),
            contentDescription = stage.displayName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val unit = minOf(w * 0.52f, h * 0.88f)

            // Dynamic 3D tracking camera follows midpoint & zooms smoothly with fighter spacing!
            val midX = ((match.player.x + match.opponent.x) * 0.5f) * 0.52f
            val dist = abs(match.player.x - match.opponent.x)
            val baseZoom = if (match.phase == MatchPhase.SUPER_FREEZE) 0.42f else 0f
            val targetCamZ = (-1.55f - (dist * 0.55f).coerceIn(0f, 0.55f) + baseZoom)
            val midY = 0.54f + max(match.player.y, match.opponent.y) * 0.16f

            val shakeAmt = match.shakeIntensity * unit * 0.042f
            val shakeX = if (shakeAmt > 0.2f) sin(match.elapsedTime * 96f) * shakeAmt else 0f
            val shakeY = if (shakeAmt > 0.2f) cos(match.elapsedTime * 82f) * shakeAmt * 0.65f else 0f

            val cam = Camera3D(
                viewWidth = w,
                viewHeight = h,
                camX = midX,
                camY = midY,
                camZ = targetCamZ,
                fovScale = unit * 1.48f,
                shakeX = shakeX,
                shakeY = shakeY,
            )

            // Stage mood tint
            drawRect(color = stage.skyTint)

            // 3D Eclipse sun/moon for Inferno stage
            if (stage.hasEclipse) {
                val eclipseCenter = Offset(w * 0.5f - midX * 40f, h * 0.22f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xBBFF5722), Color(0x44FF9100), Color.Transparent),
                        center = eclipseCenter,
                        radius = minOf(w, h) * 0.34f,
                    ),
                    radius = minOf(w, h) * 0.34f,
                    center = eclipseCenter,
                )
                drawCircle(color = Color(0xFF0A0506), radius = minOf(w, h) * 0.105f, center = eclipseCenter)
                drawCircle(
                    color = Color(0xFFFF8F3D),
                    radius = minOf(w, h) * 0.112f,
                    center = eclipseCenter,
                    style = Stroke(width = 4f),
                )
            }

            // Storm lightning flash
            if (stage.hasRain && sin(match.elapsedTime * 1.45f) > 0.96f) {
                drawRect(color = Color(0x3C9CF4FF))
            }

            // True 3D Perspective Arena Floor & Side Pillars
            draw3DArenaDeck(cam, stage, match.elapsedTime)

            // Dynamic 3D ambient flakes / rain across depth planes
            match.ambientFlakes.forEachIndexed { idx, flake ->
                val depth = 0.35f + (idx % 5) * 0.35f
                val fx = flake.x * w
                val fy = flake.y * h
                if (stage.hasRain) {
                    val streakLen = 14f + depth * 12f
                    drawLine(
                        color = stage.particleColor.copy(alpha = flake.alpha * 0.65f),
                        start = Offset(fx, fy),
                        end = Offset(fx - 7f, fy + streakLen),
                        strokeWidth = flake.size * 0.55f,
                        cap = StrokeCap.Round,
                    )
                } else {
                    drawCircle(
                        color = stage.particleColor.copy(alpha = flake.alpha),
                        radius = flake.size * (0.6f + depth * 0.35f),
                        center = Offset(fx, fy),
                    )
                }
            }

            // Super Freeze dramatic dim + radial 3D speedlines
            if (match.phase == MatchPhase.SUPER_FREEZE || match.superFlashAlpha > 0.02f) {
                val dim = if (match.phase == MatchPhase.SUPER_FREEZE) 0.72f else match.superFlashAlpha * 0.45f
                drawRect(color = Color(0xFF05060A).copy(alpha = dim))

                val caster = if (match.superFreezeOwnerIsPlayer) match.player else match.opponent
                val cPos = cam.project(caster.x, caster.y + 0.32f, 0f)
                for (i in 0 until 24) {
                    val angle = (i / 24f) * 2f * PI.toFloat() + match.elapsedTime * 2.8f
                    val innerR = unit * 0.14f
                    val outerR = maxOf(w, h) * 0.95f
                    drawLine(
                        color = (if (i % 2 == 0) caster.weapon.edgeGlow else caster.weapon.bladeColor).copy(alpha = dim * 0.58f),
                        start = Offset(cPos.x + cos(angle) * innerR, cPos.y + sin(angle) * innerR),
                        end = Offset(cPos.x + cos(angle) * outerR, cPos.y + sin(angle) * outerR),
                        strokeWidth = if (i % 3 == 0) 5.5f else 2f,
                    )
                }
            }

            // Floor reflections beneath fighters
            listOf(match.player, match.opponent).forEach { fighter ->
                val fGround = cam.project(fighter.x, 0f, 0f)
                val fScale = cam.depthScale(0f) * 0.72f
                draw3DFighterShadowAndReflection(fGround, fighter.y, fScale, fighter.weapon.edgeGlow, fighter.isMeterFull)
            }

            // Depth-sorted 3D Volumetric Fighters (attacker rendered on top!)
            val drawOrder = if (match.player.pose == FighterPose.SPECIAL || match.player.pose == FighterPose.ATTACK) {
                listOf(match.opponent, match.player)
            } else {
                listOf(match.player, match.opponent)
            }
            drawOrder.forEach { fighter ->
                val footPos = cam.project(fighter.x, fighter.y, 0f)
                val fScale = cam.depthScale(0f) * 0.68f
                draw3DVolumetricFighter(
                    fighter = fighter,
                    footCenter = footPos,
                    scale = fScale,
                    elapsedTime = match.elapsedTime,
                )
            }

            // 3D Projected Crescent Blade Slash Waves (no guns!)
            match.slashWaves.forEach { wave ->
                val pos = cam.project(wave.x, wave.y, 0f)
                val gPos = cam.project(wave.x, 0f, 0f)
                val alpha = (wave.life / wave.maxLife).coerceIn(0f, 1f)
                val dir = if (wave.vx >= 0f) 1f else -1f
                val r = wave.size * cam.depthScale(0f) * 0.72f

                // Floor specular glow tracking under the flying blade wave
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(wave.primaryColor.copy(alpha = alpha * 0.52f), Color.Transparent),
                        center = gPos,
                        radius = r * 1.1f,
                    ),
                    topLeft = Offset(gPos.x - r * 1.1f, gPos.y - r * 0.22f),
                    size = Size(r * 2.2f, r * 0.44f),
                )
                draw3DCrescentWave(pos, r, dir, wave.primaryColor, wave.edgeColor, alpha)
            }

            // Perspective Shockwaves tilted on the ground / vertical slice
            match.shockwaves.forEach { sw ->
                val pos = cam.project(sw.x, sw.y, 0f)
                val alpha = (sw.life / sw.maxLife).coerceIn(0f, 1f)
                val r = sw.radius * cam.depthScale(0f) * 0.65f
                if (sw.isVerticalSlash) {
                    drawOval(
                        color = sw.color.copy(alpha = alpha * 0.92f),
                        topLeft = Offset(pos.x - r * 0.30f, pos.y - r * 1.3f),
                        size = Size(r * 0.60f, r * 2.6f),
                        style = Stroke(width = 8f * alpha + 1.5f),
                    )
                } else {
                    drawOval(
                        color = sw.color.copy(alpha = alpha * 0.92f),
                        topLeft = Offset(pos.x - r, pos.y - r * 0.72f),
                        size = Size(r * 2f, r * 1.44f),
                        style = Stroke(width = 8f * alpha + 1.5f),
                    )
                }
            }

            // 3D Spark Streaks
            match.particles.forEach { p ->
                val pos = cam.project(p.x, p.y, 0f)
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                if (p.isStreak) {
                    val tail = Offset(pos.x - p.vx * 22f, pos.y + p.vy * 22f)
                    drawLine(
                        color = p.color.copy(alpha = alpha),
                        start = tail,
                        end = pos,
                        strokeWidth = p.size * 0.72f,
                        cap = StrokeCap.Round,
                    )
                } else {
                    drawCircle(
                        color = p.color.copy(alpha = alpha),
                        radius = p.size * alpha,
                        center = pos,
                    )
                }
            }

            if (match.screenTintFlash > 0.02f) {
                drawRect(color = Color.White.copy(alpha = match.screenTintFlash * 0.28f))
            }
        }
    }
}

private fun DrawScope.draw3DArenaDeck(
    cam: Camera3D,
    stage: StageId,
    elapsedTime: Float,
) {
    val leftEdge = -1.25f
    val rightEdge = 1.25f
    val backZ = 1.85f
    val frontZ = -0.58f

    val bl = cam.project(leftEdge, 0f, backZ)
    val br = cam.project(rightEdge, 0f, backZ)
    val fl = cam.project(leftEdge, 0f, frontZ)
    val fr = cam.project(rightEdge, 0f, frontZ)

    // Perspective stone/wood fighting platform surface
    val deckPath = Path().apply {
        moveTo(bl.x, bl.y)
        lineTo(br.x, br.y)
        lineTo(fr.x, fr.y)
        lineTo(fl.x, fl.y)
        close()
    }
    drawPath(
        path = deckPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xD8111520), Color(0xF0171D2B), Color(0xFF0A0D14)),
            startY = bl.y,
            endY = fl.y,
        ),
    )

    // Subtle colored stage light bouncing off center floor
    val floorCenter = cam.project(0f, 0f, 0f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(stage.floorGlow, stage.floorGlow.copy(alpha = 0.16f), Color.Transparent),
            center = floorCenter,
            radius = size.width * 0.56f,
        ),
        topLeft = Offset(floorCenter.x - size.width * 0.56f, bl.y - 10f),
        size = Size(size.width * 1.12f, (fl.y - bl.y) * 1.25f),
    )

    // Converging 3D longitudinal perspective lines
    val gridColor = stage.particleColor.copy(alpha = 0.24f)
    val numCols = 10
    for (i in 0..numCols) {
        val wx = leftEdge + (rightEdge - leftEdge) * (i.toFloat() / numCols)
        val pBack = cam.project(wx, 0f, backZ)
        val pFront = cam.project(wx, 0f, frontZ)
        drawLine(
            color = if (i == numCols / 2) stage.particleColor.copy(alpha = 0.48f) else gridColor,
            start = pBack,
            end = pFront,
            strokeWidth = if (i == numCols / 2) 3f else 1.5f,
        )
    }

    // Horizontal depth rows receding smoothly toward horizon
    val zRows = listOf(-0.35f, -0.10f, 0.20f, 0.58f, 1.05f, 1.55f, backZ)
    zRows.forEach { rz ->
        val pL = cam.project(leftEdge, 0f, rz)
        val pR = cam.project(rightEdge, 0f, rz)
        drawLine(
            color = gridColor.copy(alpha = if (rz == 0.20f || rz == -0.10f) 0.42f else 0.22f),
            start = pL,
            end = pR,
            strokeWidth = if (rz < 0.25f) 2f else 1.2f,
        )
    }

    // 3D Torii/Stone boundary pillars framing back corners of stage
    for (side in listOf(-1.02f, 1.02f)) {
        val pBot = cam.project(side, 0f, 1.35f)
        val pTop = cam.project(side, 1.35f, 1.35f)
        val pillarW = cam.depthScale(1.35f) * 0.085f
        drawLine(color = Color(0xFF0A0B10), start = pBot, end = pTop, strokeWidth = pillarW + 5f, cap = StrokeCap.Square)
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF28181A), Color(0xFF5D2726), Color(0xFF1A0E10)),
                startX = pBot.x - pillarW * 0.5f,
                endX = pBot.x + pillarW * 0.5f,
            ),
            start = pBot,
            end = pTop,
            strokeWidth = pillarW,
            cap = StrokeCap.Square,
        )
        // Glowing lantern orb suspended near pillar top
        val glow = 0.85f + 0.15f * sin(elapsedTime * 3.2f + side)
        val orb = cam.project(side * 0.90f, 0.98f, 1.32f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(stage.particleColor.copy(alpha = 0.72f * glow), Color.Transparent),
                center = orb,
                radius = pillarW * 2.2f,
            ),
            radius = pillarW * 2.2f,
            center = orb,
        )
        drawCircle(color = Color(0xFFFFF3C4), radius = pillarW * 0.32f, center = orb)
    }

    // Glowing combat centerline ring etched in perspective on floor
    val ringCenter = cam.project(0f, 0f, 0f)
    val ringRx = cam.depthScale(0f) * 0.42f
    val ringRy = ringRx * 0.20f
    drawOval(
        color = stage.particleColor.copy(alpha = 0.35f),
        topLeft = Offset(ringCenter.x - ringRx, ringCenter.y - ringRy),
        size = Size(ringRx * 2f, ringRy * 2f),
        style = Stroke(width = 2.5f),
    )

    // Raised beveled front rim of fighting deck
    drawLine(
        brush = Brush.horizontalGradient(
            listOf(Color.Transparent, stage.particleColor.copy(alpha = 0.7f), Color.Transparent),
        ),
        start = fl,
        end = fr,
        strokeWidth = 4f,
    )
}

private fun DrawScope.draw3DFighterShadowAndReflection(
    groundCenter: Offset,
    elevation: Float,
    scale: Float,
    glowColor: Color,
    isSuperReady: Boolean,
) {
    val factor = (1f - elevation * 0.42f).coerceIn(0.35f, 1f)
    val rx = scale * 0.24f * factor
    val ry = scale * 0.068f * factor
    // Directional cast shadow stretched slightly back-right
    drawOval(
        color = Color(0xBB000000).copy(alpha = 0.72f * factor),
        topLeft = Offset(groundCenter.x - rx * 0.85f, groundCenter.y - ry * 0.55f),
        size = Size(rx * 2.2f, ry * 1.6f),
    )
    // Specular floor glow when meter full
    if (isSuperReady) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(glowColor.copy(alpha = 0.5f * factor), Color.Transparent),
                center = groundCenter,
                radius = rx * 1.55f,
            ),
            topLeft = Offset(groundCenter.x - rx * 1.55f, groundCenter.y - ry * 1.8f),
            size = Size(rx * 3.1f, ry * 3.6f),
        )
    }
}

/**
 * Draws a richly shaded volumetric 3D-style fighter with cylindrical light/shadow gradients,
 * torso twist, rim lighting, depth-ordered limbs, melee weapon, and curved 3D slash ribbons.
 */
private fun DrawScope.draw3DVolumetricFighter(
    fighter: FighterState,
    footCenter: Offset,
    scale: Float,
    elapsedTime: Float,
) {
    val f = fighter.facing.toFloat()
    val p = fighter.profile
    val weapon = fighter.weapon
    val flash = fighter.flashTimer > 0f
    val atk = fighter.currentAttack
    val atkProg = if (atk != null) (fighter.attackElapsed / atk.totalDuration).coerceIn(0f, 1f) else 0f

    if (fighter.isMeterFull || fighter.pose == FighterPose.SPECIAL) {
        val pulse = 0.85f + 0.18f * sin(elapsedTime * 14f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(weapon.edgeGlow.copy(alpha = 0.42f * pulse), p.primaryColor.copy(alpha = 0.18f), Color.Transparent),
                center = Offset(footCenter.x, footCenter.y - scale * 0.50f),
                radius = scale * 0.68f * pulse,
            ),
            radius = scale * 0.68f * pulse,
            center = Offset(footCenter.x, footCenter.y - scale * 0.50f),
        )
    }

    val breath = sin(fighter.animTime * 4.2f) * 0.018f
    val walkSwing = if (fighter.pose == FighterPose.WALK) sin(fighter.animTime * 14f) else 0f

    var torsoLean = 0f
    var hipDrop = 0f
    var frontFoot = Offset(f * 0.14f, 0f)
    var backFoot = Offset(-f * 0.15f, -0.02f) // Slight 3D Z depth offset!
    var frontKnee = Offset(f * 0.11f, -0.22f)
    var backKnee = Offset(-f * 0.09f, -0.23f)
    var frontHand = Offset(f * 0.22f, -0.56f)
    var backHand = Offset(-f * 0.05f, -0.58f)
    var bodyRotationDeg = 0f

    var frontWeaponAngleDeg = if (f > 0) -30f else -150f
    var backWeaponAngleDeg = if (f > 0) -148f else -32f
    var slashArcStartDeg: Float? = null
    var slashArcSweepDeg = 0f
    var slashArcRadiusScale = 0.78f

    when (fighter.pose) {
        FighterPose.IDLE -> {
            hipDrop = breath * 0.7f
            torsoLean = f * 0.04f
            frontHand = Offset(f * 0.21f, -0.54f + breath)
            backHand = Offset(f * 0.02f, -0.59f - breath * 0.6f)
            frontWeaponAngleDeg = when (weapon) {
                WeaponType.BO_STAFF, WeaponType.WAR_GLAIVE -> if (f > 0) -52f else -128f
                else -> if (f > 0) -26f else -154f
            }
        }
        FighterPose.WALK -> {
            hipDrop = abs(walkSwing) * -0.025f
            torsoLean = f * 0.10f
            frontFoot = Offset(f * (0.04f + walkSwing * 0.17f), max(0f, -walkSwing) * -0.05f)
            backFoot = Offset(f * (-0.04f - walkSwing * 0.17f), max(0f, walkSwing) * -0.05f - 0.02f)
            frontKnee = Offset(frontFoot.x * 0.8f + f * 0.06f, -0.22f)
            backKnee = Offset(backFoot.x * 0.8f + f * 0.04f, -0.23f)
            frontHand = Offset(f * (0.19f - walkSwing * 0.05f), -0.54f)
            backHand = Offset(f * (0.02f + walkSwing * 0.05f), -0.59f)
            frontWeaponAngleDeg = if (f > 0) -42f + walkSwing * 10f else -138f - walkSwing * 10f
        }
        FighterPose.JUMP -> {
            hipDrop = -0.03f
            torsoLean = f * 0.08f
            frontFoot = Offset(f * 0.12f, -0.14f)
            backFoot = Offset(-f * 0.12f, -0.13f)
            frontKnee = Offset(f * 0.21f, -0.32f)
            backKnee = Offset(-f * 0.06f, -0.29f)
            frontHand = Offset(f * 0.18f, -0.66f)
            backHand = Offset(-f * 0.08f, -0.65f)
            frontWeaponAngleDeg = if (f > 0) -64f else -116f
        }
        FighterPose.BLOCK -> {
            hipDrop = 0.05f
            torsoLean = -f * 0.08f
            frontHand = Offset(f * 0.18f, -0.62f)
            backHand = Offset(f * 0.08f, -0.59f)
            frontWeaponAngleDeg = if (f > 0) -84f else -96f
        }
        FighterPose.HITSTUN -> {
            hipDrop = 0.03f
            torsoLean = -f * 0.16f
            frontHand = Offset(-f * 0.06f, -0.52f)
            backHand = Offset(-f * 0.20f, -0.60f)
            bodyRotationDeg = -f * 10f
            frontWeaponAngleDeg = if (f > 0) 40f else 140f
        }
        FighterPose.KNOCKDOWN -> {
            bodyRotationDeg = -f * 78f
            hipDrop = 0.28f
            frontHand = Offset(-f * 0.18f, -0.45f)
            backHand = Offset(f * 0.12f, -0.50f)
            frontWeaponAngleDeg = 18f
        }
        FighterPose.VICTORY -> {
            torsoLean = 0f
            frontHand = Offset(f * 0.14f, -0.92f)
            backHand = Offset(-f * 0.16f, -0.52f)
            frontWeaponAngleDeg = -90f
        }
        FighterPose.SPECIAL -> {
            val drive = sin(atkProg * PI.toFloat()).coerceIn(0f, 1f)
            torsoLean = f * (0.24f * drive)
            frontFoot = Offset(f * 0.22f, 0f)
            backFoot = Offset(-f * 0.24f, -0.02f)
            frontHand = Offset(f * (0.42f + 0.14f * drive), -0.58f - 0.10f * drive)
            backHand = Offset(-f * 0.16f, -0.54f)
            frontWeaponAngleDeg = if (f > 0) -10f + 55f * drive else 190f - 55f * drive
            slashArcStartDeg = if (f > 0) -115f else 65f
            slashArcSweepDeg = if (f > 0) 205f else -205f
            slashArcRadiusScale = 1.08f
        }
        FighterPose.ATTACK -> {
            val swing = sin(atkProg.coerceIn(0f, 1f) * PI.toFloat())
            when (atk) {
                AttackId.LIGHT_1 -> {
                    torsoLean = f * 0.12f * swing
                    frontHand = Offset(f * (0.22f + 0.24f * swing), -0.58f)
                    frontWeaponAngleDeg = if (f > 0) -80f + 105f * atkProg else -100f - 105f * atkProg
                    slashArcStartDeg = if (f > 0) -75f else -105f
                    slashArcSweepDeg = if (f > 0) 115f else -115f
                    slashArcRadiusScale = 0.74f
                }
                AttackId.LIGHT_2 -> {
                    torsoLean = f * 0.14f * swing
                    backHand = Offset(f * (0.14f + 0.30f * swing), -0.56f)
                    frontHand = Offset(f * 0.10f, -0.56f)
                    frontWeaponAngleDeg = if (f > 0) 40f - 115f * atkProg else 140f + 115f * atkProg
                    backWeaponAngleDeg = if (f > 0) -12f else 192f
                    slashArcStartDeg = if (f > 0) -65f else -115f
                    slashArcSweepDeg = if (f > 0) 130f else -130f
                    slashArcRadiusScale = 0.78f
                }
                AttackId.LIGHT_3, AttackId.AIR_LIGHT -> {
                    torsoLean = f * 0.18f * swing
                    frontHand = Offset(f * (0.24f + 0.34f * swing), -0.56f)
                    frontWeaponAngleDeg = if (f > 0) -4f else 184f
                    slashArcStartDeg = if (f > 0) -30f else 150f
                    slashArcSweepDeg = if (f > 0) 60f else -60f
                    slashArcRadiusScale = 0.88f
                }
                AttackId.HEAVY_1, AttackId.HEAVY_COMBO_OVERHEAD -> {
                    torsoLean = f * 0.20f * swing
                    frontHand = Offset(f * (0.20f + 0.28f * swing), -0.78f + 0.34f * atkProg)
                    frontWeaponAngleDeg = if (f > 0) -125f + 175f * atkProg else -55f - 175f * atkProg
                    slashArcStartDeg = if (f > 0) -115f else -65f
                    slashArcSweepDeg = if (f > 0) 168f else -168f
                    slashArcRadiusScale = 0.96f
                }
                AttackId.HEAVY_LAUNCHER -> {
                    torsoLean = f * 0.10f * swing
                    frontHand = Offset(f * (0.22f + 0.20f * swing), -0.40f - 0.50f * swing)
                    frontWeaponAngleDeg = if (f > 0) 55f - 155f * atkProg else 125f + 155f * atkProg
                    slashArcStartDeg = if (f > 0) 40f else 140f
                    slashArcSweepDeg = if (f > 0) -158f else 158f
                    slashArcRadiusScale = 0.98f
                }
                AttackId.HEAVY_FINISHER, AttackId.AIR_HEAVY -> {
                    bodyRotationDeg = f * 18f * swing
                    frontHand = Offset(f * (0.24f + 0.30f * swing), -0.60f)
                    frontWeaponAngleDeg = if (f > 0) -135f + 220f * atkProg else -45f - 220f * atkProg
                    slashArcStartDeg = if (f > 0) -130f else -50f
                    slashArcSweepDeg = if (f > 0) 215f else -215f
                    slashArcRadiusScale = 1.06f
                }
                else -> Unit
            }
        }
    }

    val suitCol = if (flash) Color.White else p.suitColor
    val skinCol = if (flash) Color.White else p.skinColor
    val primCol = if (flash) Color.White else p.primaryColor
    val accCol = if (flash) Color.White else p.accentColor
    val hairCol = if (flash) Color.White else p.hairColor

    fun pt(o: Offset): Offset = Offset(footCenter.x + o.x * scale, footCenter.y + o.y * scale)

    val hip = Offset(0f, -0.42f + hipDrop)
    val shoulder = Offset(torsoLean, -0.71f + hipDrop)
    val head = Offset(torsoLean + f * 0.02f, -0.85f + hipDrop)

    rotate(degrees = bodyRotationDeg, pivot = pt(Offset(0f, -0.32f))) {
        // Flowing 3D-shaded scarf behind Kael
        if (p.hasScarf) {
            val scarfPath = Path().apply {
                val start = pt(Offset(torsoLean - f * 0.04f, -0.73f + hipDrop))
                moveTo(start.x, start.y)
                val wave1 = sin(fighter.scarfPhase) * 0.055f * scale
                val wave2 = cos(fighter.scarfPhase * 1.3f) * 0.075f * scale
                cubicTo(
                    start.x - f * 0.16f * scale, start.y + wave1,
                    start.x - f * 0.28f * scale, start.y + 0.08f * scale + wave2,
                    start.x - f * 0.38f * scale, start.y + 0.12f * scale - wave1,
                )
            }
            drawPath(scarfPath, Color(0xFF3A070C), style = Stroke(width = scale * 0.08f, cap = StrokeCap.Round))
            drawPath(scarfPath, primCol, style = Stroke(width = scale * 0.058f, cap = StrokeCap.Round))
            drawPath(scarfPath, accCol.copy(alpha = 0.45f), style = Stroke(width = scale * 0.018f, cap = StrokeCap.Round))
        }

        val limbW = scale * if (p.isArmored) 0.122f else 0.094f

        // Back leg (darker ambient depth!)
        draw3DLimb(pt(hip), pt(backKnee), pt(backFoot), suitCol, limbW * 0.94f, rimColor = accCol.copy(alpha = 0.35f), depthDarken = 0.68f)
        // Back arm
        draw3DLimb(
            pt(shoulder),
            pt(Offset((shoulder.x + backHand.x) * 0.5f - f * 0.04f, (shoulder.y + backHand.y) * 0.5f + 0.05f)),
            pt(backHand),
            skinCol,
            limbW * 0.84f,
            rimColor = Color.White.copy(alpha = 0.35f),
            depthDarken = 0.72f,
        )
        if (weapon == WeaponType.DUAL_DAGGERS) {
            draw3DWeapon(weapon, pt(backHand), backWeaponAngleDeg, scale * 0.9f, flash)
        }
        draw3DSphere(pt(backHand), scale * 0.058f, primCol, accCol)

        // Volumetric 3D Sculpted Torso with specular highlight & rim light
        val torsoW = scale * if (p.isArmored) 0.28f else 0.22f
        val hipPt = pt(hip)
        val shPt = pt(shoulder)
        drawLine(color = Color(0xFF07090F), start = hipPt, end = shPt, strokeWidth = torsoW + 5f, cap = StrokeCap.Round)
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF0D1018), suitCol, lerpColor(suitCol, Color.White, 0.24f), suitCol, Color(0xFF0D1018)),
                startX = shPt.x - torsoW * 0.5f,
                endX = shPt.x + torsoW * 0.5f,
            ),
            start = hipPt,
            end = shPt,
            strokeWidth = torsoW,
            cap = StrokeCap.Round,
        )
        // Belt / armor sash highlight
        drawLine(color = primCol, start = pt(Offset(hip.x - 0.10f, hip.y - 0.04f)), end = pt(Offset(hip.x + 0.10f, hip.y - 0.04f)), strokeWidth = scale * 0.068f, cap = StrokeCap.Round)
        drawLine(color = accCol.copy(alpha = 0.7f), start = pt(Offset(hip.x - 0.09f, hip.y - 0.055f)), end = pt(Offset(hip.x + 0.09f, hip.y - 0.055f)), strokeWidth = scale * 0.018f, cap = StrokeCap.Round)

        if (p.isArmored) {
            draw3DSphere(shPt, scale * 0.115f, primCol, accCol)
        } else {
            drawLine(
                color = accCol.copy(alpha = 0.9f),
                start = pt(Offset(shoulder.x - f * 0.04f, shoulder.y + 0.02f)),
                end = pt(Offset(hip.x + f * 0.06f, hip.y - 0.04f)),
                strokeWidth = scale * 0.032f,
                cap = StrokeCap.Round,
            )
        }

        // Front leg with 3D cylindrical highlight
        draw3DLimb(pt(hip), pt(frontKnee), pt(frontFoot), suitCol, limbW, rimColor = primCol.copy(alpha = 0.55f), depthDarken = 1f)
        draw3DSphere(pt(frontFoot), scale * 0.062f, primCol, accCol)

        // Volumetric 3D Shaded Head
        val headPt = pt(head)
        val headR = scale * if (p.isArmored) 0.12f else 0.108f
        draw3DSphere(headPt, headR, skinCol, Color.White)

        when {
            p.hasVisor -> {
                drawArc(
                    brush = Brush.verticalGradient(listOf(lerpColor(hairCol, Color.White, 0.35f), hairCol)),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(headPt.x - headR * 1.06f, headPt.y - headR * 1.06f),
                    size = Size(headR * 2.12f, headR * 1.8f),
                )
                drawRoundRect(
                    color = primCol,
                    topLeft = Offset(headPt.x + f * headR * 0.10f - headR * 0.38f, headPt.y - headR * 0.14f),
                    size = Size(headR * 1.02f, headR * 0.30f),
                    cornerRadius = CornerRadius(5f, 5f),
                )
            }
            p.isArmored -> {
                drawArc(
                    brush = Brush.verticalGradient(listOf(Color(0xFFB5C5C2), Color(0xFF4F5C59))),
                    startAngle = 175f,
                    sweepAngle = 190f,
                    useCenter = true,
                    topLeft = Offset(headPt.x - headR * 1.10f, headPt.y - headR * 1.15f),
                    size = Size(headR * 2.20f, headR * 1.6f),
                )
                drawCircle(color = accCol, radius = headR * 0.22f, center = Offset(headPt.x + f * headR * 0.38f, headPt.y - headR * 0.08f))
            }
            else -> {
                val hairPath = Path().apply {
                    moveTo(headPt.x - headR, headPt.y - headR * 0.2f)
                    lineTo(headPt.x - headR * 1.1f, headPt.y - headR * 0.95f)
                    lineTo(headPt.x - headR * 0.4f, headPt.y - headR * 0.85f)
                    lineTo(headPt.x, headPt.y - headR * 1.38f)
                    lineTo(headPt.x + headR * 0.45f, headPt.y - headR * 0.9f)
                    lineTo(headPt.x + headR * 1.05f, headPt.y - headR * 1.05f)
                    lineTo(headPt.x + headR * 0.95f, headPt.y - headR * 0.2f)
                    close()
                }
                drawPath(hairPath, hairCol)
                drawLine(color = primCol, start = Offset(headPt.x - headR, headPt.y - headR * 0.30f), end = Offset(headPt.x + headR, headPt.y - headR * 0.30f), strokeWidth = headR * 0.30f, cap = StrokeCap.Round)
                drawCircle(color = Color(0xFF1A1418), radius = headR * 0.14f, center = Offset(headPt.x + f * headR * 0.44f, headPt.y + headR * 0.02f))
            }
        }

        // Front arm + 3D Shaded Melee Weapon!
        val elbow = Offset((shoulder.x + frontHand.x) * 0.5f - f * 0.03f, (shoulder.y + frontHand.y) * 0.5f + 0.06f)
        draw3DLimb(pt(shoulder), pt(elbow), pt(frontHand), skinCol, limbW * 0.88f, rimColor = Color.White.copy(alpha = 0.5f), depthDarken = 1f)
        val handPt = pt(frontHand)
        draw3DWeapon(weapon, handPt, frontWeaponAngleDeg, scale, flash)
        draw3DSphere(handPt, scale * 0.062f, primCol, accCol)

        // Foreshortened 3D Elliptical Slash Ribbon Arc!
        if (slashArcStartDeg != null && atk != null && fighter.attackElapsed >= atk.startup * 0.45f) {
            val arcAlpha = (1f - (atkProg * 0.72f)).coerceIn(0.22f, 0.95f)
            val arcRx = scale * slashArcRadiusScale * weapon.reachMultiplier
            val arcRy = arcRx * if (atk.isLauncher) 1.05f else 0.78f
            val center = pt(Offset(f * 0.14f, -0.56f))
            val topLeft = Offset(center.x - arcRx, center.y - arcRy)
            val arcSize = Size(arcRx * 2f, arcRy * 2f)

            drawArc(
                color = weapon.edgeGlow.copy(alpha = arcAlpha * 0.8f),
                startAngle = slashArcStartDeg,
                sweepAngle = slashArcSweepDeg,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = scale * if (atk.isHeavy) 0.18f else 0.12f, cap = StrokeCap.Round),
            )
            drawArc(
                color = weapon.bladeColor.copy(alpha = arcAlpha),
                startAngle = slashArcStartDeg + slashArcSweepDeg * 0.06f,
                sweepAngle = slashArcSweepDeg * 0.88f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = scale * if (atk.isHeavy) 0.06f else 0.04f, cap = StrokeCap.Round),
            )
        }

        // Guard parry arc
        if (fighter.pose == FighterPose.BLOCK) {
            val shieldCenter = pt(Offset(f * 0.24f, -0.52f))
            drawArc(
                color = Color(0xFF69E7FF),
                startAngle = if (f > 0) -65f else 115f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(shieldCenter.x - scale * 0.22f, shieldCenter.y - scale * 0.30f),
                size = Size(scale * 0.44f, scale * 0.60f),
                style = Stroke(width = scale * 0.046f, cap = StrokeCap.Round),
            )
        }
    }
}

private fun DrawScope.draw3DSphere(center: Offset, radius: Float, baseColor: Color, highlightColor: Color) {
    drawCircle(color = Color(0xFF07090E), radius = radius + 2.5f, center = center)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(lerpColor(baseColor, highlightColor, 0.55f), baseColor, lerpColor(baseColor, Color.Black, 0.48f)),
            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.30f),
            radius = radius * 1.25f,
        ),
        radius = radius,
        center = center,
    )
}

private fun DrawScope.draw3DLimb(
    start: Offset,
    mid: Offset,
    end: Offset,
    color: Color,
    width: Float,
    rimColor: Color,
    depthDarken: Float,
) {
    val shaded = Color(
        red = (color.red * depthDarken).coerceIn(0f, 1f),
        green = (color.green * depthDarken).coerceIn(0f, 1f),
        blue = (color.blue * depthDarken).coerceIn(0f, 1f),
        alpha = color.alpha,
    )
    val path = Path().apply {
        moveTo(start.x, start.y)
        lineTo(mid.x, mid.y)
        lineTo(end.x, end.y)
    }
    drawPath(path, Color(0xFF07090E), style = Stroke(width = width + 5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, shaded, style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round))
    // Specular highlight ridge running down top/front edge
    drawPath(path, rimColor, style = Stroke(width = width * 0.28f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.draw3DWeapon(
    weapon: WeaponType,
    handPos: Offset,
    angleDeg: Float,
    scale: Float,
    flash: Boolean,
) {
    val blade = if (flash) Color.White else weapon.bladeColor
    val glow = if (flash) Color.White else weapon.edgeGlow
    val hilt = if (flash) Color.White else weapon.hiltColor

    rotate(degrees = angleDeg, pivot = handPos) {
        when (weapon) {
            WeaponType.KATANA -> {
                drawLine(Color(0xFF1A1418), Offset(handPos.x - scale * 0.14f, handPos.y), handPos, strokeWidth = scale * 0.048f, cap = StrokeCap.Round)
                drawLine(hilt, Offset(handPos.x, handPos.y - scale * 0.068f), Offset(handPos.x, handPos.y + scale * 0.068f), strokeWidth = scale * 0.036f, cap = StrokeCap.Round)
                val path = Path().apply {
                    moveTo(handPos.x, handPos.y - scale * 0.026f)
                    quadraticTo(handPos.x + scale * 0.36f, handPos.y - scale * 0.05f, handPos.x + scale * 0.72f, handPos.y - scale * 0.12f)
                    lineTo(handPos.x + scale * 0.64f, handPos.y - scale * 0.01f)
                    quadraticTo(handPos.x + scale * 0.34f, handPos.y + scale * 0.028f, handPos.x, handPos.y + scale * 0.026f)
                    close()
                }
                drawPath(path, Color(0xFF0A0C12), style = Stroke(width = 4.5f))
                drawPath(
                    path,
                    Brush.verticalGradient(
                        listOf(Color.White, blade, Color(0xFF7B8CA4)),
                        startY = handPos.y - scale * 0.10f,
                        endY = handPos.y + scale * 0.03f,
                    ),
                )
                drawLine(glow, Offset(handPos.x + scale * 0.06f, handPos.y + scale * 0.014f), Offset(handPos.x + scale * 0.64f, handPos.y - scale * 0.028f), strokeWidth = scale * 0.018f, cap = StrokeCap.Round)
            }
            WeaponType.DUAL_DAGGERS -> {
                drawLine(hilt, Offset(handPos.x - scale * 0.10f, handPos.y), handPos, strokeWidth = scale * 0.042f, cap = StrokeCap.Round)
                val path = Path().apply {
                    moveTo(handPos.x, handPos.y - scale * 0.03f)
                    lineTo(handPos.x + scale * 0.38f, handPos.y - scale * 0.055f)
                    lineTo(handPos.x + scale * 0.45f, handPos.y)
                    lineTo(handPos.x + scale * 0.30f, handPos.y + scale * 0.034f)
                    lineTo(handPos.x, handPos.y + scale * 0.03f)
                    close()
                }
                drawPath(path, Color(0xFF090B10), style = Stroke(width = 4f))
                drawPath(path, Brush.verticalGradient(listOf(Color.White, blade, Color(0xFF5FA3BD)), handPos.y - scale * 0.05f, handPos.y + scale * 0.04f))
                drawLine(glow, Offset(handPos.x + scale * 0.04f, handPos.y), Offset(handPos.x + scale * 0.40f, handPos.y - scale * 0.015f), strokeWidth = scale * 0.022f, cap = StrokeCap.Round)
            }
            WeaponType.WAR_GLAIVE -> {
                drawLine(Color(0xFF282018), Offset(handPos.x - scale * 0.36f, handPos.y), Offset(handPos.x + scale * 0.58f, handPos.y), strokeWidth = scale * 0.045f, cap = StrokeCap.Round)
                draw3DSphere(Offset(handPos.x + scale * 0.58f, handPos.y), scale * 0.045f, hilt, Color.White)
                val bladePath = Path().apply {
                    moveTo(handPos.x + scale * 0.54f, handPos.y - scale * 0.02f)
                    quadraticTo(handPos.x + scale * 0.74f, handPos.y - scale * 0.16f, handPos.x + scale * 0.99f, handPos.y - scale * 0.06f)
                    quadraticTo(handPos.x + scale * 0.82f, handPos.y + scale * 0.14f, handPos.x + scale * 0.54f, handPos.y + scale * 0.03f)
                    close()
                }
                drawPath(bladePath, Color(0xFF090B10), style = Stroke(width = 4.5f))
                drawPath(bladePath, Brush.verticalGradient(listOf(Color.White, blade, Color(0xFF2A8A65)), handPos.y - scale * 0.15f, handPos.y + scale * 0.12f))
                drawLine(glow, Offset(handPos.x + scale * 0.60f, handPos.y + scale * 0.05f), Offset(handPos.x + scale * 0.93f, handPos.y - scale * 0.04f), strokeWidth = scale * 0.026f, cap = StrokeCap.Round)
            }
            WeaponType.ODACHI -> {
                drawLine(hilt, Offset(handPos.x - scale * 0.24f, handPos.y), handPos, strokeWidth = scale * 0.056f, cap = StrokeCap.Round)
                drawLine(Color(0xFFFFDE59), Offset(handPos.x, handPos.y - scale * 0.095f), Offset(handPos.x, handPos.y + scale * 0.095f), strokeWidth = scale * 0.044f, cap = StrokeCap.Round)
                val path = Path().apply {
                    moveTo(handPos.x, handPos.y - scale * 0.046f)
                    quadraticTo(handPos.x + scale * 0.50f, handPos.y - scale * 0.065f, handPos.x + scale * 0.96f, handPos.y - scale * 0.14f)
                    lineTo(handPos.x + scale * 0.88f, handPos.y + scale * 0.025f)
                    quadraticTo(handPos.x + scale * 0.46f, handPos.y + scale * 0.052f, handPos.x, handPos.y + scale * 0.046f)
                    close()
                }
                drawPath(path, Color(0xFF090B10), style = Stroke(width = 5f))
                drawPath(path, Brush.verticalGradient(listOf(Color.White, blade, Color(0xFF8C7D72)), handPos.y - scale * 0.12f, handPos.y + scale * 0.05f))
                drawLine(glow, Offset(handPos.x + scale * 0.06f, handPos.y + scale * 0.022f), Offset(handPos.x + scale * 0.88f, handPos.y - scale * 0.02f), strokeWidth = scale * 0.028f, cap = StrokeCap.Round)
            }
            WeaponType.BO_STAFF -> {
                drawLine(Color(0xFF0A0C10), Offset(handPos.x - scale * 0.48f, handPos.y), Offset(handPos.x + scale * 0.72f, handPos.y), strokeWidth = scale * 0.062f, cap = StrokeCap.Round)
                drawLine(blade, Offset(handPos.x - scale * 0.46f, handPos.y), Offset(handPos.x + scale * 0.70f, handPos.y), strokeWidth = scale * 0.042f, cap = StrokeCap.Round)
                drawLine(glow, Offset(handPos.x + scale * 0.52f, handPos.y), Offset(handPos.x + scale * 0.72f, handPos.y), strokeWidth = scale * 0.054f, cap = StrokeCap.Round)
                drawLine(glow, Offset(handPos.x - scale * 0.48f, handPos.y), Offset(handPos.x - scale * 0.30f, handPos.y), strokeWidth = scale * 0.054f, cap = StrokeCap.Round)
            }
        }
    }
}

private fun DrawScope.draw3DCrescentWave(
    center: Offset,
    radius: Float,
    dir: Float,
    glowColor: Color,
    edgeColor: Color,
    alpha: Float,
) {
    val startDeg = if (dir > 0) -65f else 115f
    val sweepDeg = 130f
    drawArc(
        color = glowColor.copy(alpha = alpha * 0.88f),
        startAngle = startDeg,
        sweepAngle = sweepDeg,
        useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius * 1.18f),
        size = Size(radius * 2f, radius * 2.36f),
        style = Stroke(width = radius * 0.38f, cap = StrokeCap.Round),
    )
    drawArc(
        color = glowColor.copy(alpha = alpha * 0.45f),
        startAngle = startDeg,
        sweepAngle = sweepDeg,
        useCenter = false,
        topLeft = Offset(center.x - radius - dir * radius * 0.35f, center.y - radius * 0.96f),
        size = Size(radius * 2f, radius * 1.92f),
        style = Stroke(width = radius * 0.16f, cap = StrokeCap.Round),
    )
    drawArc(
        color = edgeColor.copy(alpha = alpha),
        startAngle = startDeg + 8f,
        sweepAngle = sweepDeg - 16f,
        useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius * 1.18f),
        size = Size(radius * 2f, radius * 2.36f),
        style = Stroke(width = radius * 0.11f, cap = StrokeCap.Round),
    )
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val clamped = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * clamped,
        green = a.green + (b.green - a.green) * clamped,
        blue = a.blue + (b.blue - a.blue) * clamped,
        alpha = a.alpha + (b.alpha - a.alpha) * clamped,
    )
}
