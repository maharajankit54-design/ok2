package com.vedicpanchang.feature.kundali

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.res.ResourcesCompat
import com.vedicpanchang.core.designsystem.R as DesignR
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vedicpanchang.core.astrology.PlanetPosition
import com.vedicpanchang.core.astrology.VedicConstants
import com.vedicpanchang.core.designsystem.VedicColors
import kotlin.math.abs

/**
 * Parashara-Grade Pure Jetpack Compose Vector North Indian Kundali Canvas:
 * - Strict 1:1 Square
 * - Double royal border (2.2dp #7A1C1C outer + 4dp ivory gap + 1.0dp #C59B27 inner) + 10dp vector corner lotus/bindu ornaments
 * - Exact 1.2dp #8C6D46 diamond lines, #FFFDF7 fill, #FDF4DF subtle tint on House 1 (Lagna)
 * - Zero-collision fixed-vertex Rashi numbers (11sp SemiBold #7A1C1C)
 * - Dynamic 1-row (1-2, 13.5sp), 2x2 (3-4, 12.5sp), or 2x3 (5-6+, 11sp) planet sub-grid inside safe house centroid
 * - Interactive tap-on-house gold highlight + 1-line Hindi explanation below chart
 */
@Composable
fun NorthIndianKundaliCanvas(
    titleHi: String,
    lagnaRashi1To12: Int,
    planetsByHouse: Map<Int, List<PlanetPosition>>,
    modifier: Modifier = Modifier
) {
    var selectedHouse by remember { mutableIntStateOf(1) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(titleHi, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val nx = offset.x / size.width.toFloat()
                            val ny = offset.y / size.height.toFloat()
                            selectedHouse = hitTestNorthIndianHouse(nx, ny)
                        }
                    }
            ) {
                val outerPad = 2.2.dp.toPx()
                val gap = 4.dp.toPx()
                val innerInset = outerPad + gap + 1.dp.toPx()
                val w = size.width - innerInset * 2f
                val ox = innerInset
                val oy = innerInset

                drawRect(color = VedicColors.KundaliCanvasFill)

                // Double Royal Border
                drawRect(
                    color = VedicColors.TempleMaroon,
                    topLeft = Offset(outerPad, outerPad),
                    size = Size(size.width - outerPad * 2f, size.height - outerPad * 2f),
                    style = Stroke(width = 2.2.dp.toPx())
                )
                drawRect(
                    color = VedicColors.AntiqueGold,
                    topLeft = Offset(innerInset, innerInset),
                    size = Size(w, w),
                    style = Stroke(width = 1.0.dp.toPx())
                )

                // 4 subtle 10dp vector corner lotus/bindu ornaments in #C59B27
                val ornHalf = 5.dp.toPx()
                listOf(
                    Offset(outerPad + ornHalf, outerPad + ornHalf),
                    Offset(size.width - outerPad - ornHalf, outerPad + ornHalf),
                    Offset(outerPad + ornHalf, size.height - outerPad - ornHalf),
                    Offset(size.width - outerPad - ornHalf, size.height - outerPad - ornHalf)
                ).forEach { c ->
                    drawCornerLotusOrnament(c, ornHalf)
                }

                // House 1 Lagna subtle tint + tapped house gold highlight
                drawHousePolygon(ox, oy, w, 1, VedicColors.KundaliLagnaTint)
                if (selectedHouse in 1..12) {
                    drawHousePolygon(ox, oy, w, selectedHouse, VedicColors.AntiqueGold.copy(alpha = 0.20f))
                }

                // Exact North Indian Diamond Lines (1.2dp #8C6D46)
                val lineStroke = 1.2.dp.toPx()
                val lineColor = VedicColors.KundaliLineBrown
                drawLine(lineColor, Offset(ox, oy), Offset(ox + w, oy + w), lineStroke)
                drawLine(lineColor, Offset(ox + w, oy), Offset(ox, oy + w), lineStroke)
                drawLine(lineColor, Offset(ox + w / 2f, oy), Offset(ox + w, oy + w / 2f), lineStroke)
                drawLine(lineColor, Offset(ox + w, oy + w / 2f), Offset(ox + w / 2f, oy + w), lineStroke)
                drawLine(lineColor, Offset(ox + w / 2f, oy + w), Offset(ox, oy + w / 2f), lineStroke)
                drawLine(lineColor, Offset(ox, oy + w / 2f), Offset(ox + w / 2f, oy), lineStroke)

                drawIntoCanvas { canvas ->
                    val rashiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = VedicColors.TempleMaroon.toArgb()
                        textAlign = Paint.Align.CENTER
                        textSize = 11.sp.toPx()
                        typeface = devBold
                    }
                    val planetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = VedicColors.DeepCharcoal.toArgb()
                        textAlign = Paint.Align.CENTER
                        typeface = devRegular
                    }

                    for (house in 1..12) {
                        val rashiNum = ((lagnaRashi1To12 + house - 2) % 12) + 1
                        val (rx, ry) = rashiVertexNormalized(house)
                        canvas.nativeCanvas.drawText(
                            rashiNum.toString(),
                            ox + rx * w,
                            oy + ry * w + rashiPaint.textSize * 0.35f,
                            rashiPaint
                        )

                        val plist = planetsByHouse[house].orEmpty()
                        if (plist.isNotEmpty()) {
                            val (cx, cy) = houseCentroidNormalized(house)
                            val isVerticalTri = house in setOf(3, 5, 9, 11)
                            val (cols, textSp) = when {
                                plist.size <= 2 -> (if (isVerticalTri) 1 else plist.size) to 13.5f
                                plist.size <= 4 -> 2 to 12.5f
                                else -> (if (isVerticalTri) 2 else 3) to 11.0f
                            }
                            planetPaint.textSize = textSp.sp.toPx()
                            val rows = (plist.size + cols - 1) / cols
                            // Compact safe-centroid pitch guaranteed strictly inside every triangle & diamond
                            val colGap = w * if (isVerticalTri) 0.052f else 0.072f
                            val rowGap = w * if (isVerticalTri) 0.068f else 0.052f
                            val centerX = ox + cx * w
                            val centerY = oy + cy * w

                            plist.forEachIndexed { idx, p ->
                                val r = idx / cols
                                val c = idx % cols
                                val px = centerX + (c - (cols - 1) / 2f) * colGap
                                val py = centerY + (r - (rows - 1) / 2f) * rowGap + planetPaint.textSize * 0.35f
                                planetPaint.color = when {
                                    p.isRetrograde && p.planet.shortHi != "रा" && p.planet.shortHi != "के" ->
                                        VedicColors.SavdhaniText.toArgb()
                                    p.isCombust -> VedicColors.KundaliCombustAmber.toArgb()
                                    else -> VedicColors.DeepCharcoal.toArgb()
                                }
                                canvas.nativeCanvas.drawText(p.shortChartLabel(), px, py, planetPaint)
                            }
                        }
                    }
                }
            }
        }

        // Interactive 1-line Hindi explanation below chart
        val selRashiIdx = ((lagnaRashi1To12 + selectedHouse - 2) % 12) + 1
        val selRashiHi = VedicConstants.RASHI_NAMES_HI[selRashiIdx - 1]
        val selPlanets = planetsByHouse[selectedHouse].orEmpty()
        val planetText = if (selPlanets.isEmpty()) "कोई ग्रह नहीं"
        else selPlanets.joinToString(", ") {
            val st = buildString {
                if (it.isRetrograde) append(" वक्री")
                if (it.isCombust) append(" अस्त")
                if (it.dignity.labelHi != "सामान्य") append(" ${it.dignity.labelHi}")
            }
            "${it.planet.hindiName} ${it.formatDms()}$st"
        }

        Text(
            text = "${VedicConstants.HOUSE_NAMES_HI[selectedHouse - 1]} • $selRashiHi राशि • ग्रह: $planetText",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun DrawScope.drawCornerLotusOrnament(center: Offset, radius: Float) {
    val petal = Path().apply {
        moveTo(center.x, center.y - radius * 0.7f)
        lineTo(center.x + radius * 0.55f, center.y)
        lineTo(center.x, center.y + radius * 0.7f)
        lineTo(center.x - radius * 0.55f, center.y)
        close()
    }
    drawPath(petal, color = VedicColors.AntiqueGold)
    drawCircle(color = VedicColors.TempleMaroon, radius = radius * 0.24f, center = center)
}

private fun DrawScope.drawHousePolygon(ox: Float, oy: Float, w: Float, house: Int, fill: Color) {
    val pts = housePolygonNormalized(house)
    val path = Path().apply {
        moveTo(ox + pts.first().first * w, oy + pts.first().second * w)
        pts.drop(1).forEach { lineTo(ox + it.first * w, oy + it.second * w) }
        close()
    }
    drawPath(path, color = fill)
}

internal fun housePolygonNormalized(house: Int): List<Pair<Float, Float>> = when (house) {
    1 -> listOf(0.5f to 0f, 0.75f to 0.25f, 0.5f to 0.5f, 0.25f to 0.25f)
    2 -> listOf(0f to 0f, 0.5f to 0f, 0.25f to 0.25f)
    3 -> listOf(0f to 0f, 0.25f to 0.25f, 0f to 0.5f)
    4 -> listOf(0f to 0.5f, 0.25f to 0.25f, 0.5f to 0.5f, 0.25f to 0.75f)
    5 -> listOf(0f to 0.5f, 0.25f to 0.75f, 0f to 1f)
    6 -> listOf(0f to 1f, 0.25f to 0.75f, 0.5f to 1f)
    7 -> listOf(0.5f to 0.5f, 0.75f to 0.75f, 0.5f to 1f, 0.25f to 0.75f)
    8 -> listOf(0.5f to 1f, 0.75f to 0.75f, 1f to 1f)
    9 -> listOf(1f to 0.5f, 0.75f to 0.75f, 1f to 1f)
    10 -> listOf(0.5f to 0.5f, 0.75f to 0.25f, 1f to 0.5f, 0.75f to 0.75f)
    11 -> listOf(1f to 0f, 1f to 0.5f, 0.75f to 0.25f)
    else -> listOf(0.5f to 0f, 1f to 0f, 0.75f to 0.25f)
}

internal fun rashiVertexNormalized(house: Int): Pair<Float, Float> = when (house) {
    1 -> 0.50f to 0.43f
    2 -> 0.25f to 0.19f
    3 -> 0.19f to 0.25f
    4 -> 0.43f to 0.50f
    5 -> 0.19f to 0.75f
    6 -> 0.25f to 0.81f
    7 -> 0.50f to 0.57f
    8 -> 0.75f to 0.81f
    9 -> 0.81f to 0.75f
    10 -> 0.57f to 0.50f
    11 -> 0.81f to 0.25f
    else -> 0.75f to 0.19f
}

internal fun houseCentroidNormalized(house: Int): Pair<Float, Float> = when (house) {
    1 -> 0.50f to 0.22f
    2 -> 0.25f to 0.08f
    3 -> 0.08f to 0.25f
    4 -> 0.22f to 0.50f
    5 -> 0.08f to 0.75f
    6 -> 0.25f to 0.92f
    7 -> 0.50f to 0.78f
    8 -> 0.75f to 0.92f
    9 -> 0.92f to 0.75f
    10 -> 0.78f to 0.50f
    11 -> 0.92f to 0.25f
    else -> 0.75f to 0.08f
}

private fun hitTestNorthIndianHouse(nx: Float, ny: Float): Int {
    val dCenter = abs(nx - 0.5f) + abs(ny - 0.5f)
    if (dCenter <= 0.5f) {
        return when {
            ny < 0.5f && abs(nx - 0.5f) <= (0.5f - ny) -> 1
            nx < 0.5f && abs(ny - 0.5f) <= (0.5f - nx) -> 4
            ny >= 0.5f && abs(nx - 0.5f) <= (ny - 0.5f) -> 7
            else -> 10
        }
    }
    return when {
        nx < 0.5f && ny < 0.5f -> if (nx > ny) 2 else 3
        nx < 0.5f && ny >= 0.5f -> if (nx < (1f - ny)) 5 else 6
        nx >= 0.5f && ny >= 0.5f -> if ((1f - nx) > (1f - ny)) 8 else 9
        else -> if ((1f - nx) < ny) 11 else 12
    }
}
