package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.game.GemType
import com.example.game.SpecialType
import com.example.ui.theme.AmberCore
import com.example.ui.theme.AmberDark
import com.example.ui.theme.AmberLight
import com.example.ui.theme.AmethystCore
import com.example.ui.theme.AmethystDark
import com.example.ui.theme.AmethystLight
import com.example.ui.theme.BrightGold
import com.example.ui.theme.EmeraldCore
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.PearlCore
import com.example.ui.theme.PearlDark
import com.example.ui.theme.PearlLight
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RubyCore
import com.example.ui.theme.RubyDark
import com.example.ui.theme.RubyLight
import com.example.ui.theme.SapphireCore
import com.example.ui.theme.SapphireDark
import com.example.ui.theme.SapphireLight
import com.example.ui.theme.TopazCore
import com.example.ui.theme.TopazDark
import com.example.ui.theme.TopazLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GemCanvas(
    gemType: GemType,
    specialType: SpecialType,
    isSelected: Boolean = false,
    isHinted: Boolean = false,
    isMatched: Boolean = false,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "gem_fx")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val spin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )

    val scale by animateFloatAsState(
        targetValue = when {
            isMatched -> 0.15f
            isSelected -> 1.12f
            else -> 1f
        },
        animationSpec = tween(160),
        label = "gem_scale"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = (minOf(size.width, size.height) * 0.39f) * scale

        // Hint glow
        if (isHinted) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xAA6CF0FF),
                        Color(0x442B95FF),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = r * 1.45f * pulse
                ),
                center = Offset(cx, cy),
                radius = r * 1.45f * pulse
            )
            drawCircle(
                color = Color(0xFF9DF7FF),
                radius = r * 1.18f * pulse,
                center = Offset(cx, cy),
                style = Stroke(width = 2.5f)
            )
        }

        // Special aura behind gem
        when (specialType) {
            SpecialType.FLAME -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xEEFFCC33),
                            Color(0xCCFF5500),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = r * 1.38f * pulse
                    ),
                    center = Offset(cx, cy),
                    radius = r * 1.38f * pulse
                )
            }
            SpecialType.STAR -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xEEFFFFFF),
                            Color(0xBB48D6FF),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = r * 1.35f * pulse
                    ),
                    center = Offset(cx, cy),
                    radius = r * 1.35f * pulse
                )
                drawStarRays(cx, cy, r * 1.25f, spin)
            }
            SpecialType.HYPERCUBE -> {
                drawHypercube(cx, cy, r, spin, pulse)
            }
            SpecialType.NONE -> Unit
        }

        if (specialType != SpecialType.HYPERCUBE) {
            when (gemType) {
                GemType.RUBY -> drawRuby(cx, cy, r)
                GemType.SAPPHIRE -> drawSapphire(cx, cy, r)
                GemType.EMERALD -> drawEmerald(cx, cy, r)
                GemType.TOPAZ -> drawTopaz(cx, cy, r)
                GemType.AMETHYST -> drawAmethyst(cx, cy, r)
                GemType.AMBER -> drawAmber(cx, cy, r)
                GemType.PEARL -> drawPearl(cx, cy, r)
            }
        }

        // Selection brackets
        if (isSelected) {
            val b = minOf(size.width, size.height) * 0.44f
            val corner = b * 0.36f
            val stroke = Stroke(width = 4f, cap = StrokeCap.Round)
            val corners = listOf(
                Offset(cx - b, cy - b) to Pair(Offset(corner, 0f), Offset(0f, corner)),
                Offset(cx + b, cy - b) to Pair(Offset(-corner, 0f), Offset(0f, corner)),
                Offset(cx - b, cy + b) to Pair(Offset(corner, 0f), Offset(0f, -corner)),
                Offset(cx + b, cy + b) to Pair(Offset(-corner, 0f), Offset(0f, -corner))
            )
            corners.forEach { (origin, dirs) ->
                val p = Path().apply {
                    moveTo(origin.x + dirs.first.x, origin.y + dirs.first.y)
                    lineTo(origin.x, origin.y)
                    lineTo(origin.x + dirs.second.x, origin.y + dirs.second.y)
                }
                drawPath(p, color = BrightGold, style = stroke)
            }
        }
    }
}

private fun DrawScope.drawStarRays(cx: Float, cy: Float, len: Float, angle: Float) {
    rotate(degrees = angle * 0.25f, pivot = Offset(cx, cy)) {
        val rayColor = Color(0xCCFFFFFF)
        drawLine(rayColor, Offset(cx - len, cy), Offset(cx + len, cy), strokeWidth = 3.2f, cap = StrokeCap.Round)
        drawLine(rayColor, Offset(cx, cy - len), Offset(cx, cy + len), strokeWidth = 3.2f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawHypercube(cx: Float, cy: Float, r: Float, spin: Float, pulse: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xDDFFFFFF), Color(0x88FF6DF0), Color.Transparent),
            center = Offset(cx, cy),
            radius = r * 1.4f * pulse
        ),
        center = Offset(cx, cy),
        radius = r * 1.4f * pulse
    )
    rotate(spin, pivot = Offset(cx, cy)) {
        val outer = polygonPath(cx, cy, r * 0.96f, 8, 22.5f)
        drawPath(
            outer,
            brush = Brush.sweepGradient(
                colors = listOf(
                    RubyCore, AmberCore, TopazCore, EmeraldCore,
                    SapphireCore, AmethystCore, RubyCore
                ),
                center = Offset(cx, cy)
            )
        )
        drawPath(outer, color = Color.White.copy(alpha = 0.85f), style = Stroke(width = 2.4f))
    }
    rotate(-spin * 1.4f, pivot = Offset(cx, cy)) {
        val inner = polygonPath(cx, cy, r * 0.56f, 4, 45f)
        drawPath(
            inner,
            brush = Brush.radialGradient(
                colors = listOf(Color.White, RoyalGold, Color(0xFF7B2FFF)),
                center = Offset(cx, cy),
                radius = r * 0.6f
            )
        )
        drawPath(inner, color = Color.White, style = Stroke(width = 1.8f))
    }
}

private fun DrawScope.drawRuby(cx: Float, cy: Float, r: Float) {
    val cut = r * 0.88f
    val chamfer = r * 0.28f
    val outer = Path().apply {
        moveTo(cx - cut + chamfer, cy - cut)
        lineTo(cx + cut - chamfer, cy - cut)
        lineTo(cx + cut, cy - cut + chamfer)
        lineTo(cx + cut, cy + cut - chamfer)
        lineTo(cx + cut - chamfer, cy + cut)
        lineTo(cx - cut + chamfer, cy + cut)
        lineTo(cx - cut, cy + cut - chamfer)
        lineTo(cx - cut, cy - cut + chamfer)
        close()
    }
    drawPath(
        outer,
        brush = Brush.linearGradient(
            colors = listOf(RubyLight, RubyCore, RubyDark),
            start = Offset(cx - r, cy - r),
            end = Offset(cx + r, cy + r)
        )
    )
    val table = cut * 0.52f
    val inner = Path().apply {
        moveTo(cx - table, cy - table)
        lineTo(cx + table, cy - table)
        lineTo(cx + table, cy + table)
        lineTo(cx - table, cy + table)
        close()
    }
    drawPath(
        inner,
        brush = Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = 0.5f), RubyCore, RubyLight.copy(alpha = 0.4f)),
            start = Offset(cx - table, cy - table),
            end = Offset(cx + table, cy + table)
        )
    )
    drawPath(outer, color = Color.White.copy(alpha = 0.45f), style = Stroke(width = 1.8f))
    drawSparkle(cx - r * 0.35f, cy - r * 0.35f, r * 0.22f)
}

private fun DrawScope.drawSapphire(cx: Float, cy: Float, r: Float) {
    // Inverted kite/shield diamond matching classic blue sapphire
    val outer = Path().apply {
        moveTo(cx - r * 0.58f, cy - r * 0.84f)
        lineTo(cx + r * 0.58f, cy - r * 0.84f)
        lineTo(cx + r * 0.92f, cy - r * 0.22f)
        lineTo(cx, cy + r * 0.96f)
        lineTo(cx - r * 0.92f, cy - r * 0.22f)
        close()
    }
    drawPath(
        outer,
        brush = Brush.linearGradient(
            colors = listOf(SapphireLight, SapphireCore, SapphireDark),
            start = Offset(cx - r, cy - r),
            end = Offset(cx + r, cy + r)
        )
    )
    val table = Path().apply {
        moveTo(cx - r * 0.36f, cy - r * 0.55f)
        lineTo(cx + r * 0.36f, cy - r * 0.55f)
        lineTo(cx + r * 0.52f, cy - r * 0.18f)
        lineTo(cx, cy + r * 0.56f)
        lineTo(cx - r * 0.52f, cy - r * 0.18f)
        close()
    }
    drawPath(table, color = SapphireLight.copy(alpha = 0.42f))
    drawLine(Color.White.copy(alpha = 0.55f), Offset(cx - r * 0.58f, cy - r * 0.84f), Offset(cx + r * 0.58f, cy - r * 0.84f), strokeWidth = 2f)
    drawPath(outer, color = Color.White.copy(alpha = 0.45f), style = Stroke(width = 1.8f))
    drawSparkle(cx - r * 0.3f, cy - r * 0.42f, r * 0.2f)
}

private fun DrawScope.drawEmerald(cx: Float, cy: Float, r: Float) {
    val outer = polygonPath(cx, cy, r * 0.95f, 6, 30f)
    drawPath(
        outer,
        brush = Brush.linearGradient(
            colors = listOf(EmeraldLight, EmeraldCore, EmeraldDark),
            start = Offset(cx - r, cy - r),
            end = Offset(cx + r, cy + r)
        )
    )
    val inner = polygonPath(cx, cy, r * 0.54f, 6, 30f)
    drawPath(inner, color = EmeraldLight.copy(alpha = 0.45f))
    drawPath(outer, color = Color.White.copy(alpha = 0.45f), style = Stroke(width = 1.8f))
    drawSparkle(cx - r * 0.28f, cy - r * 0.32f, r * 0.2f)
}

private fun DrawScope.drawTopaz(cx: Float, cy: Float, r: Float) {
    val outer = polygonPath(cx, cy, r * 0.98f, 4, 0f)
    drawPath(
        outer,
        brush = Brush.linearGradient(
            colors = listOf(TopazLight, TopazCore, TopazDark),
            start = Offset(cx - r, cy - r),
            end = Offset(cx + r, cy + r)
        )
    )
    val inner = polygonPath(cx, cy, r * 0.52f, 4, 0f)
    drawPath(inner, color = TopazLight.copy(alpha = 0.52f))
    drawPath(outer, color = Color.White.copy(alpha = 0.55f), style = Stroke(width = 1.8f))
    drawSparkle(cx - r * 0.18f, cy - r * 0.38f, r * 0.2f)
}

private fun DrawScope.drawAmethyst(cx: Float, cy: Float, r: Float) {
    val outer = Path().apply {
        moveTo(cx, cy - r * 0.92f)
        lineTo(cx + r * 0.90f, cy + r * 0.78f)
        lineTo(cx - r * 0.90f, cy + r * 0.78f)
        close()
    }
    drawPath(
        outer,
        brush = Brush.linearGradient(
            colors = listOf(AmethystLight, AmethystCore, AmethystDark),
            start = Offset(cx - r, cy - r),
            end = Offset(cx + r, cy + r)
        )
    )
    val inner = Path().apply {
        moveTo(cx, cy - r * 0.42f)
        lineTo(cx + r * 0.45f, cy + r * 0.50f)
        lineTo(cx - r * 0.45f, cy + r * 0.50f)
        close()
    }
    drawPath(inner, color = AmethystLight.copy(alpha = 0.42f))
    drawPath(outer, color = Color.White.copy(alpha = 0.45f), style = Stroke(width = 1.8f))
    drawSparkle(cx - r * 0.05f, cy - r * 0.36f, r * 0.18f)
}

private fun DrawScope.drawAmber(cx: Float, cy: Float, r: Float) {
    val outer = polygonPath(cx, cy, r * 0.93f, 8, 22.5f)
    drawPath(
        outer,
        brush = Brush.linearGradient(
            colors = listOf(AmberLight, AmberCore, AmberDark),
            start = Offset(cx - r, cy - r),
            end = Offset(cx + r, cy + r)
        )
    )
    val inner = polygonPath(cx, cy, r * 0.50f, 8, 22.5f)
    drawPath(inner, color = AmberLight.copy(alpha = 0.45f))
    drawPath(outer, color = Color.White.copy(alpha = 0.48f), style = Stroke(width = 1.8f))
    drawSparkle(cx - r * 0.25f, cy - r * 0.28f, r * 0.19f)
}

private fun DrawScope.drawPearl(cx: Float, cy: Float, r: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(PearlLight, PearlCore, PearlDark),
            center = Offset(cx - r * 0.28f, cy - r * 0.28f),
            radius = r * 1.25f
        ),
        center = Offset(cx, cy),
        radius = r * 0.88f
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.6f),
        radius = r * 0.88f,
        center = Offset(cx, cy),
        style = Stroke(width = 1.6f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.88f),
        radius = r * 0.22f,
        center = Offset(cx - r * 0.32f, cy - r * 0.32f)
    )
}

private fun DrawScope.drawSparkle(x: Float, y: Float, size: Float) {
    drawLine(Color.White.copy(alpha = 0.85f), Offset(x - size, y), Offset(x + size, y), strokeWidth = 1.8f, cap = StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.85f), Offset(x, y - size), Offset(x, y + size), strokeWidth = 1.8f, cap = StrokeCap.Round)
}

private fun polygonPath(cx: Float, cy: Float, radius: Float, sides: Int, rotationDeg: Float): Path {
    val path = Path()
    for (i in 0 until sides) {
        val angleRad = ((360.0 / sides) * i + rotationDeg) * PI / 180.0
        val px = cx + (radius * cos(angleRad)).toFloat()
        val py = cy + (radius * sin(angleRad)).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    return path
}
