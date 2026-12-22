package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.game.WeaponType

/**
 * Flat 2D icon glyph representing each melee weapon (no guns!).
 */
@Composable
fun WeaponGlyph(
    weapon: WeaponType,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val unit = minOf(w, h)

        rotate(degrees = -42f, pivot = Offset(cx, cy)) {
            when (weapon) {
                WeaponType.KATANA -> {
                    drawLine(weapon.hiltColor, Offset(cx - unit * 0.42f, cy), Offset(cx - unit * 0.14f, cy), strokeWidth = unit * 0.11f, cap = StrokeCap.Round)
                    drawLine(weapon.hiltColor, Offset(cx - unit * 0.14f, cy - unit * 0.18f), Offset(cx - unit * 0.14f, cy + unit * 0.18f), strokeWidth = unit * 0.08f, cap = StrokeCap.Round)
                    val path = Path().apply {
                        moveTo(cx - unit * 0.12f, cy - unit * 0.06f)
                        quadraticTo(cx + unit * 0.18f, cy - unit * 0.12f, cx + unit * 0.46f, cy - unit * 0.16f)
                        lineTo(cx + unit * 0.36f, cy + unit * 0.03f)
                        quadraticTo(cx + unit * 0.14f, cy + unit * 0.07f, cx - unit * 0.12f, cy + unit * 0.06f)
                        close()
                    }
                    drawPath(path, weapon.bladeColor)
                    drawLine(weapon.edgeGlow, Offset(cx - unit * 0.08f, cy + unit * 0.04f), Offset(cx + unit * 0.38f, cy - unit * 0.02f), strokeWidth = unit * 0.035f, cap = StrokeCap.Round)
                }
                WeaponType.DUAL_DAGGERS -> {
                    // Crossed twin daggers
                    for (angle in listOf(-20f, 70f)) {
                        rotate(degrees = angle, pivot = Offset(cx, cy)) {
                            drawLine(weapon.hiltColor, Offset(cx - unit * 0.34f, cy), Offset(cx - unit * 0.10f, cy), strokeWidth = unit * 0.10f, cap = StrokeCap.Round)
                            val p = Path().apply {
                                moveTo(cx - unit * 0.08f, cy - unit * 0.07f)
                                lineTo(cx + unit * 0.36f, cy)
                                lineTo(cx - unit * 0.08f, cy + unit * 0.07f)
                                close()
                            }
                            drawPath(p, weapon.bladeColor)
                            drawLine(weapon.edgeGlow, Offset(cx - unit * 0.06f, cy), Offset(cx + unit * 0.34f, cy), strokeWidth = unit * 0.035f, cap = StrokeCap.Round)
                        }
                    }
                }
                WeaponType.WAR_GLAIVE -> {
                    drawLine(weapon.hiltColor, Offset(cx - unit * 0.46f, cy), Offset(cx + unit * 0.18f, cy), strokeWidth = unit * 0.08f, cap = StrokeCap.Round)
                    val p = Path().apply {
                        moveTo(cx + unit * 0.12f, cy - unit * 0.04f)
                        quadraticTo(cx + unit * 0.28f, cy - unit * 0.28f, cx + unit * 0.48f, cy - unit * 0.08f)
                        quadraticTo(cx + unit * 0.32f, cy + unit * 0.18f, cx + unit * 0.12f, cy + unit * 0.05f)
                        close()
                    }
                    drawPath(p, weapon.bladeColor)
                    drawLine(weapon.edgeGlow, Offset(cx + unit * 0.16f, cy + unit * 0.05f), Offset(cx + unit * 0.44f, cy - unit * 0.05f), strokeWidth = unit * 0.04f, cap = StrokeCap.Round)
                }
                WeaponType.ODACHI -> {
                    drawLine(weapon.hiltColor, Offset(cx - unit * 0.48f, cy), Offset(cx - unit * 0.20f, cy), strokeWidth = unit * 0.11f, cap = StrokeCap.Round)
                    drawLine(weapon.edgeGlow, Offset(cx - unit * 0.20f, cy - unit * 0.20f), Offset(cx - unit * 0.20f, cy + unit * 0.20f), strokeWidth = unit * 0.09f, cap = StrokeCap.Round)
                    val p = Path().apply {
                        moveTo(cx - unit * 0.18f, cy - unit * 0.09f)
                        quadraticTo(cx + unit * 0.18f, cy - unit * 0.14f, cx + unit * 0.50f, cy - unit * 0.16f)
                        lineTo(cx + unit * 0.40f, cy + unit * 0.08f)
                        quadraticTo(cx + unit * 0.14f, cy + unit * 0.11f, cx - unit * 0.18f, cy + unit * 0.09f)
                        close()
                    }
                    drawPath(p, weapon.bladeColor)
                    drawLine(weapon.edgeGlow, Offset(cx - unit * 0.12f, cy + unit * 0.05f), Offset(cx + unit * 0.42f, cy + unit * 0.01f), strokeWidth = unit * 0.045f, cap = StrokeCap.Round)
                }
                WeaponType.BO_STAFF -> {
                    drawLine(weapon.bladeColor, Offset(cx - unit * 0.46f, cy), Offset(cx + unit * 0.46f, cy), strokeWidth = unit * 0.11f, cap = StrokeCap.Round)
                    drawLine(weapon.edgeGlow, Offset(cx + unit * 0.28f, cy), Offset(cx + unit * 0.46f, cy), strokeWidth = unit * 0.13f, cap = StrokeCap.Round)
                    drawLine(weapon.edgeGlow, Offset(cx - unit * 0.46f, cy), Offset(cx - unit * 0.28f, cy), strokeWidth = unit * 0.13f, cap = StrokeCap.Round)
                }
            }
        }
    }
}
