package com.genoma.blokora.game.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.genoma.blokora.game.presentation.theme.Sizes
import kotlin.math.cos
import kotlin.math.sin

/** BLOKORA's own line icons, drawn on a 24-unit grid with rounded 2-unit strokes. */
enum class BlokoraIcon {
    Pause, Play, SoundOn, SoundOff, Settings, Home, Restart, Back, Crown, Close,
    Profile, SignOut, Calendar, Shield, Chevron, Moon, Vibrate, Check, Trash,
}

@Composable
fun Icon(
    icon: BlokoraIcon,
    contentDescription: String?,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val semantics = if (contentDescription != null) {
        Modifier.semantics {
            this.contentDescription = contentDescription
            role = Role.Image
        }
    } else {
        Modifier
    }
    Canvas(modifier = modifier.size(Sizes.icon).then(semantics)) { drawIcon(icon, tint) }
}

private fun DrawScope.drawIcon(icon: BlokoraIcon, tint: Color) {
    val u = size.minDimension / 24f
    fun p(x: Float, y: Float) = Offset(x * u, y * u)
    val stroke = Stroke(width = 2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
        drawLine(tint, p(x1, y1), p(x2, y2), strokeWidth = 2f * u, cap = StrokeCap.Round)
    fun path(build: Path.() -> Unit) = Path().apply(build)

    when (icon) {
        BlokoraIcon.Pause -> {
            drawRoundRect(tint, p(6.5f, 5f), Size(3.5f * u, 14f * u), CornerRadius(1.4f * u))
            drawRoundRect(tint, p(14f, 5f), Size(3.5f * u, 14f * u), CornerRadius(1.4f * u))
        }

        BlokoraIcon.Play -> {
            val triangle = path {
                moveTo(8.5f * u, 5.5f * u); lineTo(18.5f * u, 12f * u); lineTo(8.5f * u, 18.5f * u); close()
            }
            drawPath(triangle, tint)
            drawPath(triangle, tint, style = stroke)
        }

        BlokoraIcon.SoundOn, BlokoraIcon.SoundOff -> {
            val speaker = path {
                moveTo(3.5f * u, 9.5f * u); lineTo(7f * u, 9.5f * u); lineTo(11.5f * u, 5.5f * u)
                lineTo(11.5f * u, 18.5f * u); lineTo(7f * u, 14.5f * u); lineTo(3.5f * u, 14.5f * u); close()
            }
            drawPath(speaker, tint, style = stroke)
            if (icon == BlokoraIcon.SoundOn) {
                drawArc(tint, -45f, 90f, false, p(10f, 8.5f), Size(7f * u, 7f * u), style = stroke)
                drawArc(tint, -50f, 100f, false, p(9f, 4.5f), Size(13f * u, 15f * u), style = stroke)
            } else {
                line(15.5f, 9.5f, 20.5f, 14.5f)
                line(20.5f, 9.5f, 15.5f, 14.5f)
            }
        }

        BlokoraIcon.Settings -> {
            line(4f, 7f, 20f, 7f)
            line(4f, 12f, 20f, 12f)
            line(4f, 17f, 20f, 17f)
            drawCircle(tint, 2.6f * u, p(9f, 7f))
            drawCircle(tint, 2.6f * u, p(15f, 12f))
            drawCircle(tint, 2.6f * u, p(8f, 17f))
        }

        BlokoraIcon.Home -> {
            drawPath(path { moveTo(3.5f * u, 11f * u); lineTo(12f * u, 4f * u); lineTo(20.5f * u, 11f * u) }, tint, style = stroke)
            drawPath(
                path {
                    moveTo(6f * u, 9.5f * u); lineTo(6f * u, 19.5f * u); lineTo(18f * u, 19.5f * u); lineTo(18f * u, 9.5f * u)
                },
                tint,
                style = stroke,
            )
            line(10.5f, 19.5f, 10.5f, 15f)
            line(13.5f, 19.5f, 13.5f, 15f)
            line(10.5f, 15f, 13.5f, 15f)
        }

        BlokoraIcon.Restart -> {
            val start = 300f
            val sweep = 290f
            drawArc(tint, start, sweep, false, p(5f, 5f), Size(14f * u, 14f * u), style = stroke)
            // Arrowhead at the end of the arc, pointing along the direction of travel.
            val end = Math.toRadians((start + sweep).toDouble())
            val tip = Offset((12f + 7f * cos(end).toFloat()) * u, (12f + 7f * sin(end).toFloat()) * u)
            val travel = Offset(-sin(end).toFloat(), cos(end).toFloat())
            val back = Offset(-travel.x, -travel.y)
            val normal = Offset(-travel.y, travel.x)
            val len = 3.6f * u
            drawLine(tint, tip, tip + (back + normal) * (len * 0.7f), strokeWidth = 2f * u, cap = StrokeCap.Round)
            drawLine(tint, tip, tip + (back - normal) * (len * 0.7f), strokeWidth = 2f * u, cap = StrokeCap.Round)
        }

        BlokoraIcon.Back -> {
            drawPath(path { moveTo(14.5f * u, 5f * u); lineTo(7.5f * u, 12f * u); lineTo(14.5f * u, 19f * u) }, tint, style = stroke)
        }

        BlokoraIcon.Crown -> {
            val crown = path {
                moveTo(4f * u, 17f * u); lineTo(5f * u, 8f * u); lineTo(9.5f * u, 12f * u); lineTo(12f * u, 6f * u)
                lineTo(14.5f * u, 12f * u); lineTo(19f * u, 8f * u); lineTo(20f * u, 17f * u); close()
            }
            drawPath(crown, tint, style = stroke)
        }

        BlokoraIcon.Close -> {
            line(6f, 6f, 18f, 18f)
            line(18f, 6f, 6f, 18f)
        }

        BlokoraIcon.Profile -> {
            drawCircle(tint, 3.8f * u, p(12f, 8.5f), style = stroke)
            drawArc(tint, 200f, 140f, false, p(4.5f, 13.5f), Size(15f * u, 13f * u), style = stroke)
        }

        BlokoraIcon.SignOut -> {
            drawPath(
                path {
                    moveTo(10f * u, 4.5f * u); lineTo(5.5f * u, 4.5f * u); lineTo(5.5f * u, 19.5f * u); lineTo(10f * u, 19.5f * u)
                },
                tint,
                style = stroke,
            )
            line(10f, 12f, 19.5f, 12f)
            drawPath(path { moveTo(16f * u, 8.5f * u); lineTo(19.5f * u, 12f * u); lineTo(16f * u, 15.5f * u) }, tint, style = stroke)
        }

        BlokoraIcon.Calendar -> {
            drawRoundRect(tint, p(4f, 5.5f), Size(16f * u, 14.5f * u), CornerRadius(3f * u), style = stroke)
            line(4f, 10f, 20f, 10f)
            line(8.5f, 3.5f, 8.5f, 7f)
            line(15.5f, 3.5f, 15.5f, 7f)
            drawRoundRect(tint, p(13f, 13f), Size(3.5f * u, 3.5f * u), CornerRadius(0.8f * u))
        }

        BlokoraIcon.Shield -> {
            val shield = path {
                moveTo(12f * u, 3.5f * u); lineTo(19f * u, 6.5f * u); lineTo(19f * u, 11.5f * u)
                cubicTo(19f * u, 16f * u, 15.8f * u, 19.2f * u, 12f * u, 20.5f * u)
                cubicTo(8.2f * u, 19.2f * u, 5f * u, 16f * u, 5f * u, 11.5f * u)
                lineTo(5f * u, 6.5f * u); close()
            }
            drawPath(shield, tint, style = stroke)
            drawPath(path { moveTo(9f * u, 12f * u); lineTo(11.2f * u, 14.2f * u); lineTo(15f * u, 10f * u) }, tint, style = stroke)
        }

        BlokoraIcon.Chevron -> {
            drawPath(path { moveTo(9.5f * u, 5.5f * u); lineTo(16f * u, 12f * u); lineTo(9.5f * u, 18.5f * u) }, tint, style = stroke)
        }

        BlokoraIcon.Moon -> {
            val moon = path {
                moveTo(19.5f * u, 14.5f * u)
                cubicTo(15f * u, 16.5f * u, 9.5f * u, 13.5f * u, 9.5f * u, 8f * u)
                cubicTo(9.5f * u, 6.6f * u, 9.8f * u, 5.4f * u, 10.4f * u, 4.3f * u)
                cubicTo(6.6f * u, 5.3f * u, 4f * u, 8.6f * u, 4f * u, 12.5f * u)
                cubicTo(4f * u, 17f * u, 7.6f * u, 20.5f * u, 12f * u, 20.5f * u)
                cubicTo(15.3f * u, 20.5f * u, 18.2f * u, 18.1f * u, 19.5f * u, 14.5f * u)
                close()
            }
            drawPath(moon, tint, style = stroke)
        }

        BlokoraIcon.Vibrate -> {
            drawRoundRect(tint, p(8f, 4f), Size(8f * u, 16f * u), CornerRadius(2f * u), style = stroke)
            line(4.5f, 9f, 4.5f, 15f)
            line(19.5f, 9f, 19.5f, 15f)
        }

        BlokoraIcon.Check -> {
            drawPath(path { moveTo(5f * u, 12.5f * u); lineTo(10f * u, 17.5f * u); lineTo(19f * u, 7f * u) }, tint, style = stroke)
        }

        BlokoraIcon.Trash -> {
            line(4f, 7f, 20f, 7f)
            drawPath(path { moveTo(9f * u, 7f * u); lineTo(9.5f * u, 4f * u); lineTo(14.5f * u, 4f * u); lineTo(15f * u, 7f * u) }, tint, style = stroke)
            drawPath(path { moveTo(6f * u, 7f * u); lineTo(7f * u, 20f * u); lineTo(17f * u, 20f * u); lineTo(18f * u, 7f * u) }, tint, style = stroke)
            line(10f, 11f, 10f, 16f)
            line(14f, 11f, 14f, 16f)
        }
    }
}
