package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FuturesFormatter
import com.example.data.FuturesQuoteSnapshot
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrispOffWhite
import com.example.ui.theme.ElectricEmerald
import com.example.ui.theme.ElectricEmeraldBorder
import com.example.ui.theme.ElectricEmeraldContainer
import com.example.ui.theme.GraphiteSurfaceVariant
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NeutralSlateBorder
import com.example.ui.theme.NeutralSlateContainer
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.SignalCrimsonBorder
import com.example.ui.theme.SignalCrimsonContainer
import com.example.ui.theme.SubtleSteel
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalGridLine

@Composable
fun WidgetStudioSection(
    quote: FuturesQuoteSnapshot,
    autoRefreshEnabled: Boolean,
    onToggleAutoRefresh: (Boolean) -> Unit,
    onRequestPinWidget: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var previewWide by rememberSaveable { mutableStateOf(true) }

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
                Text(
                    text = stringResource(R.string.widget_section_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSlate,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PreviewSizeChip(
                        label = stringResource(R.string.widget_preview_wide),
                        selected = previewWide,
                        testTag = "preview_wide_chip",
                        onClick = { previewWide = true },
                    )
                    PreviewSizeChip(
                        label = stringResource(R.string.widget_preview_compact),
                        selected = !previewWide,
                        testTag = "preview_compact_chip",
                        onClick = { previewWide = false },
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Simulated home-screen dark wallpaper canvas framing the live widget preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF070A0F), Color(0xFF101824)),
                        ),
                    )
                    .border(1.dp, TerminalGridLine, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (previewWide) {
                    WideWidgetLivePreview(quote = quote)
                } else {
                    CompactWidgetLivePreview(quote = quote)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onRequestPinWidget,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("pin_widget_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricEmerald,
                    contentColor = ObsidianBackground,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddToHomeScreen,
                    contentDescription = stringResource(R.string.cd_pin_widget),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.add_widget_cta),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = TerminalGridLine, thickness = 1.dp)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.auto_refresh_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = CrispOffWhite,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.auto_refresh_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = autoRefreshEnabled,
                    onCheckedChange = onToggleAutoRefresh,
                    modifier = Modifier.testTag("auto_refresh_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianBackground,
                        checkedTrackColor = ElectricEmerald,
                        uncheckedThumbColor = MutedSlate,
                        uncheckedTrackColor = GraphiteSurfaceVariant,
                        uncheckedBorderColor = TerminalBorder,
                    ),
                )
            }
        }
    }
}

@Composable
private fun PreviewSizeChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) GraphiteSurfaceVariant else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) ElectricEmeraldBorder else TerminalBorder,
                shape = RoundedCornerShape(8.dp),
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) CrispOffWhite else SubtleSteel,
        )
    }
}

@Composable
private fun WideWidgetLivePreview(quote: FuturesQuoteSnapshot) {
    val (deltaColor, badgeBg, badgeBorder) = directionalPalette(quote)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(114.dp),
        shape = RoundedCornerShape(20.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.dp, TerminalBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "/ES",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = CrispOffWhite,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "E-MINI S&P 500",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = FuturesFormatter.formatPrice(quote.price),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = CrispOffWhite,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = FuturesFormatter.formatPointChangeWithUnit(quote.pointChange),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = deltaColor,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(badgeBg)
                            .border(1.dp, badgeBorder, RoundedCornerShape(7.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = FuturesFormatter.formatPercentChange(quote.percentChange),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = deltaColor,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                modifier = Modifier.width(114.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = quote.marketState.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = deltaColor,
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = MutedSlate,
                        modifier = Modifier.size(14.dp),
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                MiniSparklineCanvas(
                    quote = quote,
                    lineColor = deltaColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Prior ${FuturesFormatter.formatPrice(quote.previousClose)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SubtleSteel,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun CompactWidgetLivePreview(quote: FuturesQuoteSnapshot) {
    val (deltaColor, badgeBg, badgeBorder) = directionalPalette(quote)

    Surface(
        modifier = Modifier
            .width(164.dp)
            .height(114.dp),
        shape = RoundedCornerShape(20.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.dp, TerminalBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "/ES",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = CrispOffWhite,
                )
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = MutedSlate,
                    modifier = Modifier.size(15.dp),
                )
            }

            Text(
                text = FuturesFormatter.formatPrice(quote.price),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                color = CrispOffWhite,
                maxLines = 1,
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = FuturesFormatter.formatPointChange(quote.pointChange),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = deltaColor,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.width(5.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeBg)
                        .border(1.dp, badgeBorder, RoundedCornerShape(6.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = FuturesFormatter.formatPercentChange(quote.percentChange),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = deltaColor,
                        maxLines = 1,
                    )
                }
            }

            Text(
                text = "Prev ${FuturesFormatter.formatPrice(quote.previousClose)}",
                style = MaterialTheme.typography.labelSmall,
                color = SubtleSteel,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MiniSparklineCanvas(
    quote: FuturesQuoteSnapshot,
    lineColor: Color,
    modifier: Modifier = Modifier,
) {
    val samples = quote.intradayPoints
    Canvas(modifier = modifier) {
        if (samples.size < 2) return@Canvas
        val minVal = minOf(samples.minOf { it.price }, quote.previousClose)
        val maxVal = maxOf(samples.maxOf { it.price }, quote.previousClose)
        val span = (maxVal - minVal).takeIf { it >= 0.2 } ?: 1.0
        val low = minVal - span * 0.08
        val high = maxVal + span * 0.08

        fun yFor(price: Double): Float {
            val norm = ((price - low) / (high - low)).toFloat()
            return (size.height * (1f - norm)).coerceIn(2f, size.height - 2f)
        }

        val prevY = yFor(quote.previousClose)
        drawLine(
            color = SubtleSteel,
            start = Offset(0f, prevY),
            end = Offset(size.width, prevY),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f),
        )

        val stepX = size.width / (samples.size - 1)
        val path = Path()
        val fill = Path()
        samples.forEachIndexed { i, s ->
            val x = i * stepX
            val y = yFor(s.price)
            if (i == 0) {
                path.moveTo(x, y)
                fill.moveTo(x, size.height)
                fill.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fill.lineTo(x, y)
            }
        }
        fill.lineTo(size.width, size.height)
        fill.close()

        drawPath(
            path = fill,
            brush = Brush.verticalGradient(
                listOf(lineColor.copy(alpha = 0.25f), Color.Transparent),
            ),
        )
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

private fun directionalPalette(quote: FuturesQuoteSnapshot): Triple<Color, Color, Color> {
    return when {
        quote.isPositive -> Triple(ElectricEmerald, ElectricEmeraldContainer, ElectricEmeraldBorder)
        quote.isNegative -> Triple(SignalCrimson, SignalCrimsonContainer, SignalCrimsonBorder)
        else -> Triple(MutedSlate, NeutralSlateContainer, NeutralSlateBorder)
    }
}
