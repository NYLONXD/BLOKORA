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
enum class BlokoraIcon { Pause, Play, SoundOn, SoundOff, Settings, Home, Restart, Back, Crown, Close }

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
    }
}
