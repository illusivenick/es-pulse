package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChartRange
import com.example.data.FuturesFormatter
import com.example.data.PriceSample
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrispOffWhite
import com.example.ui.theme.ElectricEmerald
import com.example.ui.theme.GraphiteSurfaceVariant
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.SubtleSteel
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalGridLine
import com.example.ui.theme.TerminalMonoSmallStyle
import kotlin.math.roundToInt

@Composable
fun InteractiveFuturesChartCard(
    samples: List<PriceSample>,
    previousClose: Double,
    isPositive: Boolean,
    isNegative: Boolean,
    selectedRange: ChartRange,
    isLoading: Boolean,
    onSelectRange: (ChartRange) -> Unit,
    onScrubSample: (PriceSample?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lineColor = when {
        isPositive -> ElectricEmerald
        isNegative -> SignalCrimson
        else -> MutedSlate
    }

    var scrubbedIndex by remember(samples, selectedRange) { mutableStateOf<Int?>(null) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.dp, TerminalBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChartRange.entries.forEach { range ->
                        TimeframePill(
                            range = range,
                            selected = range == selectedRange,
                            accentColor = lineColor,
                            onClick = {
                                scrubbedIndex = null
                                onScrubSample(null)
                                onSelectRange(range)
                            },
                        )
                    }
                }

                Text(
                    text = if (scrubbedIndex != null && samples.isNotEmpty()) {
                        FuturesFormatter.formatSampleTime(
                            samples[scrubbedIndex!!.coerceIn(0, samples.lastIndex)].timestampSec,
                            selectedRange,
                        )
                    } else {
                        stringResource(R.string.chart_hint_scrub)
                    },
                    style = TerminalMonoSmallStyle,
                    color = if (scrubbedIndex != null) CrispOffWhite else SubtleSteel,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = lineColor,
                    trackColor = TerminalGridLine,
                )
            } else {
                Spacer(modifier = Modifier.height(2.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (samples.size < 2) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.loading_quote_title),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate,
                    )
                }
            } else {
                val minPrice = remember(samples, previousClose, selectedRange) {
                    val seriesMin = samples.minOf { it.price }
                    if (selectedRange == ChartRange.ONE_DAY) minOf(seriesMin, previousClose) else seriesMin
                }
                val maxPrice = remember(samples, previousClose, selectedRange) {
                    val seriesMax = samples.maxOf { it.price }
                    if (selectedRange == ChartRange.ONE_DAY) maxOf(seriesMax, previousClose) else seriesMax
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                ) {
                    val chartDescription = stringResource(R.string.cd_sparkline_chart)
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(end = 62.dp)
                            .semantics { contentDescription = chartDescription }
                            .testTag("futures_price_chart")
                            .pointerInput(samples) {
                                detectTapGestures(
                                    onPress = { offset ->
                                        val idx = mapXToIndex(offset.x, size.width.toFloat(), samples.size)
                                        scrubbedIndex = idx
                                        onScrubSample(samples.getOrNull(idx))
                                        tryAwaitRelease()
                                        scrubbedIndex = null
                                        onScrubSample(null)
                                    },
                                )
                            }
                            .pointerInput(samples) {
                                detectHorizontalDragGestures(
                                    onDragStart = { offset ->
                                        val idx = mapXToIndex(offset.x, size.width.toFloat(), samples.size)
                                        scrubbedIndex = idx
                                        onScrubSample(samples.getOrNull(idx))
                                    },
                                    onHorizontalDrag = { change, _ ->
                                        change.consume()
                                        val idx = mapXToIndex(
                                            change.position.x,
                                            size.width.toFloat(),
                                            samples.size,
                                        )
                                        scrubbedIndex = idx
                                        onScrubSample(samples.getOrNull(idx))
                                    },
                                    onDragEnd = {
                                        scrubbedIndex = null
                                        onScrubSample(null)
                                    },
                                    onDragCancel = {
                                        scrubbedIndex = null
                                        onScrubSample(null)
                                    },
                                )
                            },
                    ) {
                        val padTop = 12.dp.toPx()
                        val padBottom = 12.dp.toPx()
                        val drawHeight = (size.height - padTop - padBottom).coerceAtLeast(1f)
                        val drawWidth = size.width.coerceAtLeast(1f)

                        val rawSpan = maxPrice - minPrice
                        val span = if (rawSpan < 0.25) 1.0 else rawSpan * 1.12
                        val mid = (maxPrice + minPrice) / 2.0
                        val lowBound = mid - span / 2.0
                        val highBound = mid + span / 2.0

                        fun yFor(price: Double): Float {
                            val norm = ((price - lowBound) / (highBound - lowBound)).toFloat()
                            return (padTop + drawHeight * (1f - norm)).coerceIn(padTop, padTop + drawHeight)
                        }

                        // Horizontal terminal grid lines
                        listOf(0.0f, 0.5f, 1.0f).forEach { fraction ->
                            val y = padTop + drawHeight * fraction
                            drawLine(
                                color = TerminalGridLine,
                                start = Offset(0f, y),
                                end = Offset(drawWidth, y),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }

                        // Dashed prior-day close baseline (when within visible scale)
                        if (previousClose in lowBound..highBound) {
                            val prevY = yFor(previousClose)
                            drawLine(
                                color = SubtleSteel,
                                start = Offset(0f, prevY),
                                end = Offset(drawWidth, prevY),
                                strokeWidth = 1.25.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
                            )
                        }

                        val linePath = Path()
                        val fillPath = Path()
                        val stepX = drawWidth / (samples.size - 1).coerceAtLeast(1)

                        var lastX = 0f
                        var lastY = yFor(samples.first().price)

                        samples.forEachIndexed { index, sample ->
                            val x = index * stepX
                            val y = yFor(sample.price)
                            if (index == 0) {
                                linePath.moveTo(x, y)
                                fillPath.moveTo(x, padTop + drawHeight)
                                fillPath.lineTo(x, y)
                            } else {
                                linePath.lineTo(x, y)
                                fillPath.lineTo(x, y)
                            }
                            lastX = x
                            lastY = y
                        }
                        fillPath.lineTo(lastX, padTop + drawHeight)
                        fillPath.close()

                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    lineColor.copy(alpha = 0.24f),
                                    lineColor.copy(alpha = 0.0f),
                                ),
                                startY = padTop,
                                endY = padTop + drawHeight,
                            ),
                        )

                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style = Stroke(
                                width = 2.4.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )

                        val activeIdx = scrubbedIndex?.coerceIn(0, samples.lastIndex)
                        if (activeIdx != null) {
                            val activeX = activeIdx * stepX
                            val activeY = yFor(samples[activeIdx].price)
                            drawLine(
                                color = CrispOffWhite.copy(alpha = 0.45f),
                                start = Offset(activeX, padTop),
                                end = Offset(activeX, padTop + drawHeight),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
                            )
                            drawCircle(
                                color = lineColor.copy(alpha = 0.28f),
                                radius = 10.dp.toPx(),
                                center = Offset(activeX, activeY),
                            )
                            drawCircle(
                                color = CrispOffWhite,
                                radius = 4.5.dp.toPx(),
                                center = Offset(activeX, activeY),
                            )
                        } else {
                            drawCircle(
                                color = lineColor.copy(alpha = 0.26f),
                                radius = 8.dp.toPx(),
                                center = Offset(lastX, lastY),
                            )
                            drawCircle(
                                color = lineColor,
                                radius = 3.8.dp.toPx(),
                                center = Offset(lastX, lastY),
                            )
                        }
                    }

                    // Right-side terminal price axis labels
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .widthIn(min = 56.dp)
                            .height(196.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(
                            text = FuturesFormatter.formatPrice(maxPrice),
                            style = MaterialTheme.typography.labelSmall,
                            color = SubtleSteel,
                        )
                        Text(
                            text = FuturesFormatter.formatPrice(previousClose),
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSlate,
                        )
                        Text(
                            text = FuturesFormatter.formatPrice(minPrice),
                            style = MaterialTheme.typography.labelSmall,
                            color = SubtleSteel,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeframePill(
    range: ChartRange,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) accentColor.copy(alpha = 0.18f) else GraphiteSurfaceVariant,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "timeframe_pill_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accentColor.copy(alpha = 0.6f) else TerminalBorder,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "timeframe_pill_border",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) accentColor else MutedSlate,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "timeframe_pill_text",
    )

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag("range_${range.shortLabel.lowercase()}")
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = range.shortLabel,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
        )
    }
}

private fun mapXToIndex(x: Float, width: Float, count: Int): Int {
    if (count <= 1 || width <= 0f) return 0
    val fraction = (x / width).coerceIn(0f, 1f)
    return (fraction * (count - 1)).roundToInt().coerceIn(0, count - 1)
}
