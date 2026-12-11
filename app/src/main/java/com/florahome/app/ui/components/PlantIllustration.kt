package com.florahome.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.florahome.app.data.model.PlantVisualStyle

/**
 * Natural botanical Compose Canvas illustrations for each houseplant family:
 * organic Bezier leaves with veins, soft light gradients, soil mound, saucer, and shaded pot.
 */
@Composable
fun PlantPotIllustration(
    style: PlantVisualStyle,
    potColorHex: Long,
    modifier: Modifier = Modifier
) {
    val potBase = Color(potColorHex)
    val potHighlight = Color(
        red = (potBase.red * 1.16f).coerceAtMost(1f),
        green = (potBase.green * 1.16f).coerceAtMost(1f),
        blue = (potBase.blue * 1.16f).coerceAtMost(1f),
        alpha = 1f
    )
    val potDeep = Color(
        red = (potBase.red * 0.72f).coerceAtLeast(0f),
        green = (potBase.green * 0.72f).coerceAtLeast(0f),
        blue = (potBase.blue * 0.72f).coerceAtLeast(0f),
        alpha = 1f
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val potTopY = h * 0.62f
        val potBottomY = h * 0.91f

        // Soft ambient contact shadow
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color.Black.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.94f),
                radius = w * 0.34f
            ),
            topLeft = Offset(w * 0.16f, h * 0.89f),
            size = Size(w * 0.68f, h * 0.10f)
        )

        // Soil mound peeking above rim
        drawOval(
            color = Color(0xFF4B382A),
            topLeft = Offset(w * 0.26f, potTopY - h * 0.025f),
            size = Size(w * 0.48f, h * 0.07f)
        )

        // Natural foliage behind pot rim
        when (style) {
            PlantVisualStyle.ZAMIOCULCAS -> drawZamioculcasNatural(w, h, potTopY)
            PlantVisualStyle.MONSTERA -> drawMonsteraNatural(w, h, potTopY)
            PlantVisualStyle.SUCCULENT -> drawSucculentNatural(w, h, potTopY)
            PlantVisualStyle.CACTUS -> drawCactusNatural(w, h, potTopY)
            PlantVisualStyle.FICUS -> drawFicusNatural(w, h, potTopY)
            PlantVisualStyle.ORCHID -> drawOrchidNatural(w, h, potTopY)
            PlantVisualStyle.FERN -> drawFernNatural(w, h, potTopY)
            PlantVisualStyle.FLOWERING -> drawFloweringNatural(w, h, potTopY)
            PlantVisualStyle.PALM -> drawPalmNatural(w, h, potTopY)
            PlantVisualStyle.TRAILING -> drawTrailingBackNatural(w, h, potTopY)
        }

        // Ceramic saucer at base
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(potHighlight, potBase, potDeep)),
            topLeft = Offset(w * 0.27f, potBottomY - h * 0.01f),
            size = Size(w * 0.46f, h * 0.045f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )

        // Tapered pot body with soft 3D horizontal light gradient
        val potBody = Path().apply {
            moveTo(w * 0.25f, potTopY + h * 0.045f)
            lineTo(w * 0.75f, potTopY + h * 0.045f)
            quadraticTo(w * 0.72f, (potTopY + potBottomY) * 0.55f, w * 0.66f, potBottomY)
            lineTo(w * 0.34f, potBottomY)
            quadraticTo(w * 0.28f, (potTopY + potBottomY) * 0.55f, w * 0.25f, potTopY + h * 0.045f)
            close()
        }
        drawPath(
            path = potBody,
            brush = Brush.horizontalGradient(
                colors = listOf(potHighlight, potBase, potDeep),
                startX = w * 0.24f,
                endX = w * 0.76f
            )
        )

        // Subtle rim under-shadow
        drawLine(
            color = potDeep.copy(alpha = 0.45f),
            start = Offset(w * 0.25f, potTopY + h * 0.055f),
            end = Offset(w * 0.75f, potTopY + h * 0.055f),
            strokeWidth = h * 0.016f
        )

        // Pot rim with specular highlight
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(potHighlight, potBase, potDeep),
                startX = w * 0.21f,
                endX = w * 0.79f
            ),
            topLeft = Offset(w * 0.21f, potTopY),
            size = Size(w * 0.58f, h * 0.058f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )

        // Trailing vines draping naturally over front of pot
        if (style == PlantVisualStyle.TRAILING) {
            drawTrailingFrontNatural(w, h, potTopY)
        }
    }
}

private fun DrawScope.drawPointedLeaf(
    base: Offset,
    length: Float,
    width: Float,
    angleDeg: Float,
    colorDark: Color,
    colorLight: Color,
    drawVein: Boolean = true
) {
    rotate(angleDeg, pivot = base) {
        val path = Path().apply {
            moveTo(base.x, base.y)
            cubicTo(
                base.x - width * 0.58f, base.y - length * 0.35f,
                base.x - width * 0.44f, base.y - length * 0.78f,
                base.x, base.y - length
            )
            cubicTo(
                base.x + width * 0.44f, base.y - length * 0.78f,
                base.x + width * 0.58f, base.y - length * 0.35f,
                base.x, base.y
            )
            close()
        }
        drawPath(
            path = path,
            brush = Brush.linearGradient(
                colors = listOf(colorLight, colorDark),
                start = Offset(base.x - width * 0.3f, base.y - length),
                end = Offset(base.x + width * 0.3f, base.y)
            )
        )
        if (drawVein) {
            drawLine(
                color = Color.White.copy(alpha = 0.24f),
                start = Offset(base.x, base.y - length * 0.12f),
                end = Offset(base.x, base.y - length * 0.85f),
                strokeWidth = (width * 0.07f).coerceAtLeast(1.1f),
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawZamioculcasNatural(w: Float, h: Float, baseY: Float) {
    val stems = listOf(
        Triple(-0.20f, 0.44f, -14f),
        Triple(-0.07f, 0.54f, -4f),
        Triple(0.08f, 0.52f, 6f),
        Triple(0.21f, 0.42f, 16f)
    )
    stems.forEachIndexed { idx, (dx, heightFrac, tilt) ->
        val start = Offset(w * (0.5f + dx * 0.32f), baseY + h * 0.01f)
        val end = Offset(w * (0.5f + dx), baseY - h * heightFrac)
        val ctrl = Offset((start.x + end.x) * 0.5f + w * dx * 0.15f, (start.y + end.y) * 0.5f)
        val stemPath = Path().apply {
            moveTo(start.x, start.y)
            quadraticTo(ctrl.x, ctrl.y, end.x, end.y)
        }
        drawPath(stemPath, color = Color(0xFF1F4E30), style = Stroke(width = w * 0.028f, cap = StrokeCap.Round))

        // Glossy opposing leaflets
        for (i in 1..4) {
            val t = i / 4.3f
            val px = (1 - t) * (1 - t) * start.x + 2 * (1 - t) * t * ctrl.x + t * t * end.x
            val py = (1 - t) * (1 - t) * start.y + 2 * (1 - t) * t * ctrl.y + t * t * end.y
            val lfLen = w * (0.14f - i * 0.008f)
            val lfW = w * 0.072f
            val dark = if (idx % 2 == 0) Color(0xFF1A4B2E) else Color(0xFF215B38)
            val light = Color(0xFF3E8C59)
            drawPointedLeaf(Offset(px, py), lfLen, lfW, tilt - 52f, dark, light)
            drawPointedLeaf(Offset(px, py), lfLen, lfW, tilt + 52f, dark, light)
        }
        // Terminal top leaflet
        drawPointedLeaf(end, w * 0.13f, w * 0.068f, tilt, Color(0xFF1E5634), Color(0xFF4BA068))
    }
}

private fun DrawScope.drawMonsteraNatural(w: Float, h: Float, baseY: Float) {
    val leaves = listOf(
        Triple(Offset(w * 0.26f, baseY - h * 0.30f), -32f, 0.88f),
        Triple(Offset(w * 0.74f, baseY - h * 0.32f), 30f, 0.90f),
        Triple(Offset(w * 0.50f, baseY - h * 0.45f), -2f, 1.05f)
    )
    leaves.forEachIndexed { idx, (center, angle, s) ->
        val stem = Path().apply {
            moveTo(w * 0.5f, baseY + h * 0.02f)
            quadraticTo(w * 0.5f, baseY - h * 0.16f, center.x, center.y)
        }
        drawPath(stem, color = Color(0xFF215233), style = Stroke(width = w * 0.024f, cap = StrokeCap.Round))

        rotate(angle, pivot = center) {
            val rx = w * 0.17f * s
            val ry = w * 0.19f * s
            val leafPath = Path().apply {
                // Heart-shaped broad leaf silhouette
                moveTo(center.x, center.y - ry)
                cubicTo(center.x + rx * 1.15f, center.y - ry * 0.85f, center.x + rx * 1.2f, center.y + ry * 0.45f, center.x, center.y + ry * 0.78f)
                cubicTo(center.x - rx * 1.2f, center.y + ry * 0.45f, center.x - rx * 1.15f, center.y - ry * 0.85f, center.x, center.y - ry)
                close()
            }
            val dark = if (idx == 2) Color(0xFF25643D) else Color(0xFF1D5231)
            val light = if (idx == 2) Color(0xFF4AA167) else Color(0xFF398754)
            drawPath(
                leafPath,
                brush = Brush.linearGradient(
                    colors = listOf(light, dark),
                    start = Offset(center.x - rx, center.y - ry),
                    end = Offset(center.x + rx, center.y + ry)
                )
            )
            // Midrib vein
            drawLine(
                color = Color(0xFF7FD198).copy(alpha = 0.55f),
                start = Offset(center.x, center.y + ry * 0.65f),
                end = Offset(center.x, center.y - ry * 0.82f),
                strokeWidth = w * 0.015f,
                cap = StrokeCap.Round
            )
            // Characteristic fenestration slits
            val slitColor = Color(0xFFF3F6F1).copy(alpha = 0.68f)
            for (row in listOf(-0.26f, 0.12f)) {
                drawLine(slitColor, Offset(center.x - rx * 0.92f, center.y + ry * row), Offset(center.x - rx * 0.32f, center.y + ry * (row + 0.08f)), strokeWidth = w * 0.022f, cap = StrokeCap.Round)
                drawLine(slitColor, Offset(center.x + rx * 0.92f, center.y + ry * row), Offset(center.x + rx * 0.32f, center.y + ry * (row + 0.08f)), strokeWidth = w * 0.022f, cap = StrokeCap.Round)
            }
        }
    }
}

private fun DrawScope.drawSucculentNatural(w: Float, h: Float, baseY: Float) {
    val pivot = Offset(w * 0.5f, baseY + h * 0.01f)
    // Outer rosette petals
    listOf(-68f, -44f, -22f, 0f, 22f, 44f, 68f).forEach { a ->
        drawPointedLeaf(pivot, w * 0.30f, w * 0.14f, a, Color(0xFF4D866E), Color(0xFF83BDA3), drawVein = false)
    }
    // Middle rosette layer
    listOf(-46f, -20f, 18f, 46f).forEach { a ->
        drawPointedLeaf(Offset(w * 0.5f, baseY - h * 0.01f), w * 0.23f, w * 0.12f, a, Color(0xFF639D83), Color(0xFFA7DAC2), drawVein = false)
    }
    // Inner rosette with subtle rosy-coral tip tint
    listOf(-22f, 0f, 22f).forEach { a ->
        drawPointedLeaf(Offset(w * 0.5f, baseY - h * 0.02f), w * 0.15f, w * 0.09f, a, Color(0xFF8BC7AA), Color(0xFFD6A8A0), drawVein = false)
    }
}

private fun DrawScope.drawCactusNatural(w: Float, h: Float, baseY: Float) {
    val bodyTop = baseY - h * 0.38f
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF63A675), Color(0xFF2D653F)),
            center = Offset(w * 0.44f, bodyTop + h * 0.15f),
            radius = w * 0.30f
        ),
        topLeft = Offset(w * 0.27f, bodyTop),
        size = Size(w * 0.46f, h * 0.42f)
    )
    // Vertical ribs & golden areole dots
    for (dx in listOf(-0.13f, -0.05f, 0.05f, 0.13f)) {
        val x = w * (0.5f + dx)
        drawLine(
            color = Color(0xFF1F4C2E).copy(alpha = 0.55f),
            start = Offset(x, bodyTop + h * 0.04f),
            end = Offset(x, baseY),
            strokeWidth = w * 0.012f
        )
        for (row in 1..4) {
            drawCircle(
                color = Color(0xFFF3D58D),
                radius = w * 0.011f,
                center = Offset(x, bodyTop + h * (row * 0.08f))
            )
        }
    }
    // Small terracotta-pink cactus crown flower
    val crown = Offset(w * 0.5f, bodyTop + h * 0.01f)
    listOf(-30f, 0f, 30f).forEach { a ->
        drawPointedLeaf(crown, w * 0.09f, w * 0.055f, a, Color(0xFFD95B43), Color(0xFFFFA07A), drawVein = false)
    }
    drawCircle(Color(0xFFFFE066), radius = w * 0.024f, center = Offset(crown.x, crown.y - w * 0.03f))
}

private fun DrawScope.drawFicusNatural(w: Float, h: Float, baseY: Float) {
    // Organic curved woody trunk + branches
    val trunk = Path().apply {
        moveTo(w * 0.5f, baseY + h * 0.02f)
        quadraticTo(w * 0.47f, baseY - h * 0.14f, w * 0.51f, baseY - h * 0.28f)
    }
    drawPath(trunk, color = Color(0xFF6B4E3B), style = Stroke(width = w * 0.046f, cap = StrokeCap.Round))
    drawLine(Color(0xFF6B4E3B), Offset(w * 0.49f, baseY - h * 0.18f), Offset(w * 0.35f, baseY - h * 0.28f), strokeWidth = w * 0.024f, cap = StrokeCap.Round)
    drawLine(Color(0xFF6B4E3B), Offset(w * 0.50f, baseY - h * 0.20f), Offset(w * 0.65f, baseY - h * 0.29f), strokeWidth = w * 0.024f, cap = StrokeCap.Round)

    // Layered pointed ficus leaves forming a natural canopy
    val leafSpecs = listOf(
        Triple(Offset(w * 0.34f, baseY - h * 0.26f), -62f, 0.19f),
        Triple(Offset(w * 0.36f, baseY - h * 0.30f), -32f, 0.20f),
        Triple(Offset(w * 0.66f, baseY - h * 0.27f), 62f, 0.19f),
        Triple(Offset(w * 0.63f, baseY - h * 0.31f), 32f, 0.20f),
        Triple(Offset(w * 0.46f, baseY - h * 0.32f), -18f, 0.22f),
        Triple(Offset(w * 0.55f, baseY - h * 0.33f), 16f, 0.22f),
        Triple(Offset(w * 0.50f, baseY - h * 0.35f), 0f, 0.21f),
        Triple(Offset(w * 0.42f, baseY - h * 0.25f), -44f, 0.17f),
        Triple(Offset(w * 0.58f, baseY - h * 0.25f), 44f, 0.17f)
    )
    leafSpecs.forEachIndexed { idx, (pos, angle, len) ->
        val dark = if (idx % 2 == 0) Color(0xFF215B36) else Color(0xFF2B6E43)
        val light = if (idx % 3 == 0) Color(0xFF56A86E) else Color(0xFF42915A)
        drawPointedLeaf(pos, w * len, w * 0.105f, angle, dark, light)
    }
}

private fun DrawScope.drawOrchidNatural(w: Float, h: Float, baseY: Float) {
    // Broad glossy basal leaves
    drawPointedLeaf(Offset(w * 0.48f, baseY + h * 0.01f), w * 0.28f, w * 0.13f, -64f, Color(0xFF1E5634), Color(0xFF3E8C59))
    drawPointedLeaf(Offset(w * 0.52f, baseY + h * 0.01f), w * 0.28f, w * 0.13f, 64f, Color(0xFF1E5634), Color(0xFF479963))

    // Graceful arching flower spike
    val spike = Path().apply {
        moveTo(w * 0.48f, baseY)
        cubicTo(w * 0.42f, baseY - h * 0.34f, w * 0.56f, baseY - h * 0.54f, w * 0.72f, baseY - h * 0.38f)
    }
    drawPath(spike, color = Color(0xFF2C6B41), style = Stroke(width = w * 0.020f, cap = StrokeCap.Round))

    // Multi-petal butterfly orchid blooms
    val blooms = listOf(
        Offset(w * 0.52f, baseY - h * 0.40f) to 1.0f,
        Offset(w * 0.63f, baseY - h * 0.45f) to 0.92f,
        Offset(w * 0.71f, baseY - h * 0.36f) to 0.80f
    )
    blooms.forEach { (c, s) ->
        val r = w * 0.058f * s
        // 5 petals
        drawOval(Color(0xFFFFF7FA), Offset(c.x - r * 1.45f, c.y - r * 0.75f), Size(r * 1.35f, r * 1.25f))
        drawOval(Color(0xFFFFF7FA), Offset(c.x + r * 0.10f, c.y - r * 0.75f), Size(r * 1.35f, r * 1.25f))
        drawOval(Color(0xFFF9E6EE), Offset(c.x - r * 0.55f, c.y - r * 1.35f), Size(r * 1.1f, r * 1.1f))
        drawOval(Color(0xFFF6DDE7), Offset(c.x - r * 0.95f, c.y + r * 0.05f), Size(r * 0.95f, r * 0.95f))
        drawOval(Color(0xFFF6DDE7), Offset(c.x + r * 0.02f, c.y + r * 0.05f), Size(r * 0.95f, r * 0.95f))
        // Contrasting magenta-gold lip
        drawCircle(Color(0xFFD65A8C), radius = r * 0.42f, center = c)
        drawCircle(Color(0xFFF6C851), radius = r * 0.18f, center = Offset(c.x, c.y - r * 0.06f))
    }
}

private fun DrawScope.drawFernNatural(w: Float, h: Float, baseY: Float) {
    val fronds = listOf(-62f, -40f, -18f, 4f, 24f, 46f, 66f)
    fronds.forEachIndexed { idx, angle ->
        val pivot = Offset(w * 0.5f, baseY + h * 0.01f)
        val frondLen = h * (if (idx in 2..4) 0.46f else 0.38f)
        rotate(angle, pivot = pivot) {
            drawLine(
                color = Color(0xFF28633C),
                start = pivot,
                end = Offset(pivot.x, pivot.y - frondLen),
                strokeWidth = w * 0.015f,
                cap = StrokeCap.Round
            )
            // Feathery pairs of pinnae along each frond
            val steps = 6
            for (i in 1..steps) {
                val t = i.toFloat() / (steps + 0.5f)
                val py = pivot.y - frondLen * t
                val pLen = w * (0.095f * (1f - t * 0.45f))
                val pW = w * 0.036f
                val dark = if (idx % 2 == 0) Color(0xFF2D7344) else Color(0xFF3C8A55)
                val light = Color(0xFF6CC083)
                drawPointedLeaf(Offset(pivot.x, py), pLen, pW, -64f, dark, light, drawVein = false)
                drawPointedLeaf(Offset(pivot.x, py), pLen, pW, 64f, dark, light, drawVein = false)
            }
        }
    }
}

private fun DrawScope.drawFloweringNatural(w: Float, h: Float, baseY: Float) {
    val pivot = Offset(w * 0.5f, baseY + h * 0.01f)
    listOf(-64f, -34f, 0f, 34f, 64f).forEach { a ->
        drawPointedLeaf(pivot, w * 0.25f, w * 0.14f, a, Color(0xFF1F5834), Color(0xFF3E8B58))
    }
    // Delicate multi-petal violet blooms
    val blooms = listOf(
        Offset(w * 0.36f, baseY - h * 0.24f),
        Offset(w * 0.51f, baseY - h * 0.30f),
        Offset(w * 0.64f, baseY - h * 0.23f)
    )
    blooms.forEach { c ->
        val r = w * 0.044f
        for (deg in listOf(0f, 72f, 144f, 216f, 288f)) {
            rotate(deg, pivot = c) {
                drawOval(
                    brush = Brush.radialGradient(listOf(Color(0xFFC884D6), Color(0xFF8C469E))),
                    topLeft = Offset(c.x - r * 0.7f, c.y - r * 1.45f),
                    size = Size(r * 1.4f, r * 1.4f)
                )
            }
        }
        drawCircle(Color(0xFFFFD84D), radius = r * 0.38f, center = c)
    }
}

private fun DrawScope.drawPalmNatural(w: Float, h: Float, baseY: Float) {
    val pivot = Offset(w * 0.5f, baseY + h * 0.01f)
    val blades = listOf(-62f, -40f, -18f, 2f, 22f, 42f, 64f)
    blades.forEachIndexed { idx, a ->
        val len = h * (if (idx in 2..4) 0.48f else 0.40f)
        rotate(a, pivot = pivot) {
            val blade = Path().apply {
                moveTo(pivot.x, pivot.y)
                cubicTo(pivot.x - w * 0.055f, pivot.y - len * 0.45f, pivot.x - w * 0.03f, pivot.y - len * 0.80f, pivot.x + w * 0.02f, pivot.y - len)
                cubicTo(pivot.x + w * 0.04f, pivot.y - len * 0.72f, pivot.x + w * 0.055f, pivot.y - len * 0.40f, pivot.x, pivot.y)
                close()
            }
            drawPath(
                blade,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF72C287), Color(0xFF28693E)),
                    startY = pivot.y - len,
                    endY = pivot.y
                )
            )
            // Soft variegated cream center line
            drawLine(
                color = Color(0xFFEAF7E4).copy(alpha = 0.52f),
                start = Offset(pivot.x, pivot.y - len * 0.14f),
                end = Offset(pivot.x + w * 0.01f, pivot.y - len * 0.82f),
                strokeWidth = w * 0.013f,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawTrailingBackNatural(w: Float, h: Float, baseY: Float) {
    val pivot = Offset(w * 0.5f, baseY)
    listOf(-50f, -18f, 16f, 48f).forEach { a ->
        drawPointedLeaf(pivot, w * 0.22f, w * 0.13f, a, Color(0xFF235F38), Color(0xFF52A86C))
    }
}

private fun DrawScope.drawTrailingFrontNatural(w: Float, h: Float, potTopY: Float) {
    val vine = Path().apply {
        moveTo(w * 0.36f, potTopY + h * 0.02f)
        cubicTo(w * 0.20f, potTopY + h * 0.12f, w * 0.22f, potTopY + h * 0.24f, w * 0.30f, potTopY + h * 0.33f)
    }
    drawPath(vine, color = Color(0xFF245D38), style = Stroke(width = w * 0.018f, cap = StrokeCap.Round))
    drawPointedLeaf(Offset(w * 0.28f, potTopY + h * 0.09f), w * 0.14f, w * 0.09f, -140f, Color(0xFF2A6E42), Color(0xFF63BC7C))
    drawPointedLeaf(Offset(w * 0.24f, potTopY + h * 0.19f), w * 0.13f, w * 0.085f, -165f, Color(0xFF225D36), Color(0xFF54AD6E))
    drawPointedLeaf(Offset(w * 0.29f, potTopY + h * 0.28f), w * 0.12f, w * 0.08f, 160f, Color(0xFF2E7546), Color(0xFF72C98A))
}
