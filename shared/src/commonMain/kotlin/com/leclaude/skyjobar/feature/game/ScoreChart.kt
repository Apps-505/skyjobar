package com.leclaude.skyjobar.feature.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.game_chart_description
import com.leclaude.skyjobar.resources.game_chart_limit_above
import com.leclaude.skyjobar.ui.components.playerColor
import com.leclaude.skyjobar.ui.format.score
import org.jetbrains.compose.resources.stringResource
import kotlin.math.ceil
import kotlin.math.hypot

/** Repère du graphe : convertit manches et scores en pixels. */
private class ChartFrame(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val rounds: Int,
    values: IntRange,
) {
    private val minValue = values.first
    val maxValue = values.last

    fun x(round: Int): Float = left + width * round / rounds.coerceAtLeast(1)

    fun y(value: Int): Float = top + height * (maxValue - value) / (maxValue - minValue).coerceAtLeast(1)

    /** Points d'une courbe (voir [ScoreSeries.points]) ; null quand le joueur n'est pas dans la partie. */
    fun points(values: List<Int?>): List<Offset?> =
        values.mapIndexed { index, value -> value?.let { Offset(x(index), y(it)) } }
}

/**
 * Progression des scores cumulés, avec la ligne de la limite. Toucher une courbe sélectionne le joueur
 * (de nouveau : désélectionne) ; la courbe sélectionnée affiche son score à chaque manche.
 */
@Composable
fun ScoreChart(
    series: List<ScoreSeries>,
    limit: Int?,
    selected: Int?,
    onSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    wantsLimit: Boolean = false,
) {
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
    val valueStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp)
    val limitColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val description = stringResource(Res.string.game_chart_description)
    val rounds = (series.firstOrNull()?.points?.size ?: 1) - 1
    val highest = ChartScale.highest(series)
    val showsLimit = ChartScale.showsLimit(highest, limit, wantsLimit)
    val minValue = (series.flatMap { it.points.filterNotNull() } + 0).min()
    val maxValue = ChartScale.top(highest, limit, wantsLimit)
    val limitLabel = limit?.let { stringResource(Res.string.game_chart_limit_above, it) }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(CHART_HEIGHT.dp)
            .semantics { contentDescription = description }
            .pointerInput(series, selected) {
                detectTapGestures { tap ->
                    val frame = frame(size.width.toFloat(), size.height.toFloat(), rounds, minValue, maxValue)
                    onSelect(tappedSeries(frame, series, tap, TAP_RADIUS.dp.toPx(), selected))
                }
            },
    ) {
        val frame = frame(size.width, size.height, rounds, minValue, maxValue)
        if (showsLimit) {
            drawGrid(frame, limit, limitColor, gridColor, textMeasurer, labelStyle)
        } else {
            drawGrid(frame, null, limitColor, gridColor, textMeasurer, labelStyle)
            // Limite hors du cadre : simple rappel en haut à droite.
            limitLabel?.let {
                val label = textMeasurer.measure(it, labelStyle.copy(color = limitColor))
                drawText(label, topLeft = Offset(frame.left + frame.width - label.size.width, 0f))
            }
        }
        series.forEachIndexed { index, line ->
            val alpha = if (selected == null) 1f else FADED_ALPHA
            if (index != selected) drawSeries(frame, line, alpha = alpha, width = 2.5.dp.toPx())
        }
        selected?.let { drawSelected(frame, series[it], textMeasurer, valueStyle) }
    }
}

/** Courbe touchée (la plus proche, à moins de [radius]) ; toucher la courbe déjà sélectionnée la désélectionne. */
private fun tappedSeries(
    frame: ChartFrame,
    series: List<ScoreSeries>,
    tap: Offset,
    radius: Float,
    selected: Int?,
): Int? {
    val nearest = series.indices.minByOrNull { distance(frame.points(series[it].points), tap) }
    val hit = nearest?.takeIf { distance(frame.points(series[it].points), tap) < radius }
    return if (hit == null || hit == selected) null else hit
}

/** Courbe sélectionnée : trait épais, points et score à chaque manche. */
private fun DrawScope.drawSelected(frame: ChartFrame, line: ScoreSeries, textMeasurer: TextMeasurer, style: TextStyle) {
    drawSeries(frame, line, alpha = 1f, width = 4.dp.toPx())
    frame.points(line.points).forEachIndexed { index, point ->
        val value = line.points[index]
        if (index == 0 || point == null || value == null) return@forEachIndexed
        drawCircle(playerColor(line.colorIndex), radius = 4.dp.toPx(), center = point)
        val label = textMeasurer.measure(score(value), style)
        drawText(label, topLeft = Offset(point.x - label.size.width / 2f, point.y - label.size.height - 4.dp.toPx()))
    }
}

private fun Density.frame(width: Float, height: Float, rounds: Int, minValue: Int, maxValue: Int) = ChartFrame(
    left = LEFT_MARGIN.dp.toPx(),
    top = TOP_MARGIN.dp.toPx(),
    width = width - (LEFT_MARGIN + RIGHT_MARGIN).dp.toPx(),
    height = height - (TOP_MARGIN + BOTTOM_MARGIN).dp.toPx(),
    rounds = rounds,
    values = minValue..maxValue,
)

private fun distance(points: List<Offset?>, tap: Offset): Float =
    points.filterNotNull().minOfOrNull { hypot(it.x - tap.x, it.y - tap.y) } ?: Float.MAX_VALUE

@Suppress("LongParameterList")
private fun DrawScope.drawGrid(
    frame: ChartFrame,
    limit: Int?,
    limitColor: Color,
    gridColor: Color,
    textMeasurer: TextMeasurer,
    labelStyle: TextStyle,
) {
    val right = frame.left + frame.width
    drawLine(gridColor, Offset(frame.left, frame.y(0)), Offset(right, frame.y(0)), strokeWidth = 1.dp.toPx())
    if (limit != null) {
        drawLine(
            limitColor,
            Offset(frame.left, frame.y(limit)),
            Offset(right, frame.y(limit)),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
        )
    }
    // Graduations : 0, et la limite ou le haut du cadre.
    listOf(0, limit ?: frame.maxValue).forEach { value ->
        val label = textMeasurer.measure(value.toString(), labelStyle)
        drawText(
            label,
            topLeft = Offset(
                frame.left - label.size.width - 4.dp.toPx(),
                frame.y(value) - label.size.height / 2f,
            ),
        )
    }
    val step = ceil(frame.rounds / MAX_ROUND_LABELS.toFloat()).toInt().coerceAtLeast(1)
    for (round in 0..frame.rounds step step) {
        val label = textMeasurer.measure(round.toString(), labelStyle)
        drawText(
            label,
            topLeft = Offset(frame.x(round) - label.size.width / 2f, frame.top + frame.height + 4.dp.toPx()),
        )
    }
}

private fun DrawScope.drawSeries(frame: ChartFrame, series: ScoreSeries, alpha: Float, width: Float) {
    // Une absence (joueur parti puis revenu, ou arrivé en cours de partie) interrompt la courbe.
    val path = Path().apply {
        var previous: Offset? = null
        frame.points(series.points).forEach { point ->
            when {
                point == null -> Unit
                previous == null -> moveTo(point.x, point.y)
                else -> lineTo(point.x, point.y)
            }
            previous = point
        }
    }
    drawPath(
        path,
        color = playerColor(series.colorIndex).copy(alpha = alpha),
        style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

private const val CHART_HEIGHT = 220
private const val LEFT_MARGIN = 36
private const val RIGHT_MARGIN = 12
private const val TOP_MARGIN = 20
private const val BOTTOM_MARGIN = 22
private const val TAP_RADIUS = 24
private const val FADED_ALPHA = 0.2f
private const val MAX_ROUND_LABELS = 10
