package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ChartRange
import com.example.data.FuturesFormatter
import com.example.data.FuturesQuoteSnapshot
import com.example.data.MarketSessionState
import com.example.data.PriceSample
import com.example.ui.components.InteractiveFuturesChartCard
import com.example.ui.components.WidgetStudioSection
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
import com.example.ui.theme.TerminalAmber
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalHeroPriceStyle
import com.example.ui.theme.TerminalMonoSmallStyle
import com.example.ui.theme.TerminalMonoValueStyle

@Composable
fun TerminalScreen(
    uiState: TerminalUiState,
    onRefresh: () -> Unit,
    onSelectRange: (ChartRange) -> Unit,
    onToggleAutoRefresh: (Boolean) -> Unit,
    onRequestPinWidget: () -> Unit,
    onDismissPinFeedback: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    val pinMessage = (uiState as? TerminalUiState.Ready)?.pinFeedbackMessage
    LaunchedEffect(pinMessage) {
        if (pinMessage != null) {
            snackbarHostState.showSnackbar(pinMessage)
            onDismissPinFeedback()
        }
    }

    val auraColor = when (uiState) {
        is TerminalUiState.Ready -> when {
            uiState.quote.isPositive -> ElectricEmerald
            uiState.quote.isNegative -> SignalCrimson
            else -> SubtleSteel
        }
        else -> ElectricEmerald
    }

    Scaffold(
        containerColor = ObsidianBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                auraColor.copy(alpha = 0.11f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.25f, size.height * 0.08f),
                            radius = size.maxDimension * 0.62f,
                        ),
                    )
                }
                .padding(innerPadding),
        ) {
            when (uiState) {
                is TerminalUiState.Loading -> TerminalLoadingView()
                is TerminalUiState.Error -> TerminalErrorView(
                    message = uiState.message,
                    onRetry = onRefresh,
                )
                is TerminalUiState.Ready -> TerminalReadyContent(
                    state = uiState,
                    onRefresh = onRefresh,
                    onSelectRange = onSelectRange,
                    onToggleAutoRefresh = onToggleAutoRefresh,
                    onRequestPinWidget = onRequestPinWidget,
                )
            }
        }
    }
}

@Composable
private fun TerminalReadyContent(
    state: TerminalUiState.Ready,
    onRefresh: () -> Unit,
    onSelectRange: (ChartRange) -> Unit,
    onToggleAutoRefresh: (Boolean) -> Unit,
    onRequestPinWidget: () -> Unit,
) {
    var scrubbedSample by remember(state.selectedRange) { mutableStateOf<PriceSample?>(null) }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isExpanded = maxWidth >= 740.dp

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = if (isExpanded) 1080.dp else 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TerminalTopBar(
                marketState = state.quote.marketState,
                isRefreshing = state.isRefreshing,
                onRefresh = onRefresh,
            )

            AnimatedVisibility(
                visible = state.errorBanner != null,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                state.errorBanner?.let { banner ->
                    StaleErrorBanner(message = banner, onRetry = onRefresh)
                }
            }

            if (isExpanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1.2f),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        HeroQuoteBlock(
                            quote = state.quote,
                            scrubbedSample = scrubbedSample,
                            selectedRange = state.selectedRange,
                        )
                        InteractiveFuturesChartCard(
                            samples = state.chartSeries,
                            previousClose = state.quote.previousClose,
                            isPositive = state.quote.isPositive,
                            isNegative = state.quote.isNegative,
                            selectedRange = state.selectedRange,
                            isLoading = state.isChartLoading,
                            onSelectRange = onSelectRange,
                            onScrubSample = { scrubbedSample = it },
                        )
                    }

                    Column(
                        modifier = Modifier.weight(0.95f),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        SessionMetricsCard(quote = state.quote)
                        WidgetStudioSection(
                            quote = state.quote,
                            autoRefreshEnabled = state.autoRefreshEnabled,
                            onToggleAutoRefresh = onToggleAutoRefresh,
                            onRequestPinWidget = onRequestPinWidget,
                        )
                    }
                }
            } else {
                HeroQuoteBlock(
                    quote = state.quote,
                    scrubbedSample = scrubbedSample,
                    selectedRange = state.selectedRange,
                )

                InteractiveFuturesChartCard(
                    samples = state.chartSeries,
                    previousClose = state.quote.previousClose,
                    isPositive = state.quote.isPositive,
                    isNegative = state.quote.isNegative,
                    selectedRange = state.selectedRange,
                    isLoading = state.isChartLoading,
                    onSelectRange = onSelectRange,
                    onScrubSample = { scrubbedSample = it },
                )

                SessionMetricsCard(quote = state.quote)

                WidgetStudioSection(
                    quote = state.quote,
                    autoRefreshEnabled = state.autoRefreshEnabled,
                    onToggleAutoRefresh = onToggleAutoRefresh,
                    onRequestPinWidget = onRequestPinWidget,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun TerminalTopBar(
    marketState: MarketSessionState,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "refresh_spin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "refresh_angle",
    )

    val statusColor = when (marketState) {
        MarketSessionState.LIVE -> ElectricEmerald
        MarketSessionState.GLOBEX -> TerminalAmber
        MarketSessionState.CLOSED -> SubtleSteel
    }
    val statusLabel = when (marketState) {
        MarketSessionState.LIVE -> stringResource(R.string.market_state_regular)
        MarketSessionState.GLOBEX -> stringResource(R.string.market_state_extended)
        MarketSessionState.CLOSED -> stringResource(R.string.market_state_closed)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.ticker_symbol),
                    style = MaterialTheme.typography.headlineMedium,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = CrispOffWhite,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(statusColor.copy(alpha = 0.14f))
                        .border(1.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(statusColor),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${stringResource(R.string.contract_label)}  •  ${stringResource(R.string.cme_globex_tag)}",
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate,
            )
        }

        IconButton(
            onClick = onRefresh,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(CharcoalSurface)
                .border(1.dp, TerminalBorder, RoundedCornerShape(12.dp))
                .testTag("refresh_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.cd_refresh_quote),
                tint = if (isRefreshing) ElectricEmerald else CrispOffWhite,
                modifier = Modifier
                    .size(22.dp)
                    .rotate(if (isRefreshing) spinAngle else 0f),
            )
        }
    }
}

@Composable
private fun HeroQuoteBlock(
    quote: FuturesQuoteSnapshot,
    scrubbedSample: PriceSample?,
    selectedRange: ChartRange,
) {
    val activePrice = scrubbedSample?.price ?: quote.price
    val (activePointChange, activePercentChange) = if (scrubbedSample != null) {
        FuturesQuoteSnapshot.computeDeltas(scrubbedSample.price, quote.previousClose)
    } else {
        quote.pointChange to quote.percentChange
    }

    val isPos = activePointChange > 0.0001
    val isNeg = activePointChange < -0.0001
    val deltaColor = when {
        isPos -> ElectricEmerald
        isNeg -> SignalCrimson
        else -> MutedSlate
    }
    val badgeBg = when {
        isPos -> ElectricEmeraldContainer
        isNeg -> SignalCrimsonContainer
        else -> NeutralSlateContainer
    }
    val badgeBorder = when {
        isPos -> ElectricEmeraldBorder
        isNeg -> SignalCrimsonBorder
        else -> NeutralSlateBorder
    }
    val trendIcon = when {
        isPos -> Icons.AutoMirrored.Rounded.TrendingUp
        isNeg -> Icons.AutoMirrored.Rounded.TrendingDown
        else -> Icons.AutoMirrored.Rounded.TrendingFlat
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Text(
            text = FuturesFormatter.formatPrice(activePrice),
            style = TerminalHeroPriceStyle,
            color = CrispOffWhite,
            modifier = Modifier.testTag("hero_price_text"),
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.testTag("hero_points_text"),
            ) {
                Icon(
                    imageVector = trendIcon,
                    contentDescription = null,
                    tint = deltaColor,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = FuturesFormatter.formatPointChangeWithUnit(activePointChange),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = deltaColor,
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(badgeBg)
                    .border(1.dp, badgeBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .testTag("hero_percent_badge"),
            ) {
                Text(
                    text = FuturesFormatter.formatPercentChange(activePercentChange),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = deltaColor,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val subtitle = if (scrubbedSample != null) {
            "At ${FuturesFormatter.formatSampleTime(scrubbedSample.timestampSec, selectedRange)} • ${
                stringResource(R.string.vs_prior_close)
            } (${FuturesFormatter.formatPrice(quote.previousClose)})"
        } else {
            "${stringResource(R.string.vs_prior_close)} ${FuturesFormatter.formatPrice(quote.previousClose)}  •  Updated ${
                FuturesFormatter.formatUpdatedFull(quote.lastUpdatedEpochMillis)
            }"
        }
        Text(
            text = subtitle,
            style = TerminalMonoSmallStyle,
            color = SubtleSteel,
        )
    }
}

@Composable
private fun SessionMetricsCard(quote: FuturesQuoteSnapshot) {
    val rangeSpan = (quote.dayHigh - quote.dayLow).coerceAtLeast(0.01)
    val rangeProgress = ((quote.price - quote.dayLow) / rangeSpan).toFloat().coerceIn(0f, 1f)
    val accent = when {
        quote.isPositive -> ElectricEmerald
        quote.isNegative -> SignalCrimson
        else -> MutedSlate
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.dp, TerminalBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Day range visual gauge
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.session_range_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = SubtleSteel,
                    )
                    Text(
                        text = "${FuturesFormatter.formatPrice(quote.dayLow)} — ${
                            FuturesFormatter.formatPrice(quote.dayHigh)
                        }",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate,
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(GraphiteSurfaceVariant),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(rangeProgress.coerceAtLeast(0.03f))
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(accent.copy(alpha = 0.45f), accent),
                                ),
                            ),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MetricCell(
                    label = stringResource(R.string.prior_close_label),
                    value = FuturesFormatter.formatPrice(quote.previousClose),
                    modifier = Modifier.weight(1f),
                )
                MetricCell(
                    label = stringResource(R.string.session_open_label),
                    value = FuturesFormatter.formatPrice(quote.openPrice),
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MetricCell(
                    label = stringResource(R.string.session_high_label),
                    value = FuturesFormatter.formatPrice(quote.dayHigh),
                    modifier = Modifier.weight(1f),
                )
                MetricCell(
                    label = stringResource(R.string.session_low_label),
                    value = FuturesFormatter.formatPrice(quote.dayLow),
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MetricCell(
                    label = stringResource(R.string.volume_label),
                    value = FuturesFormatter.formatVolume(quote.volume),
                    modifier = Modifier.weight(1f),
                )
                MetricCell(
                    label = "LAST SYNC",
                    value = FuturesFormatter.formatUpdatedClock(quote.lastUpdatedEpochMillis),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(GraphiteSurfaceVariant.copy(alpha = 0.65f))
            .border(1.dp, TerminalBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SubtleSteel,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = TerminalMonoValueStyle,
            color = CrispOffWhite,
        )
    }
}

@Composable
private fun StaleErrorBanner(
    message: String,
    onRetry: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = SignalCrimsonContainer,
        border = BorderStroke(1.dp, SignalCrimsonBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = stringResource(R.string.cd_status_indicator),
                tint = SignalCrimson,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${stringResource(R.string.offline_banner_prefix)}$message",
                style = MaterialTheme.typography.bodyMedium,
                color = CrispOffWhite,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onRetry,
                modifier = Modifier.testTag("retry_button"),
            ) {
                Text(
                    text = stringResource(R.string.retry_action),
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricEmerald,
                )
            }
        }
    }
}

@Composable
private fun TerminalLoadingView() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CircularProgressIndicator(
                color = ElectricEmerald,
                trackColor = GraphiteSurfaceVariant,
                strokeWidth = 3.dp,
            )
            Text(
                text = stringResource(R.string.loading_quote_title),
                style = MaterialTheme.typography.titleMedium,
                color = CrispOffWhite,
            )
            Text(
                text = stringResource(R.string.loading_quote_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSlate,
            )
        }
    }
}

@Composable
private fun TerminalErrorView(
    message: String,
    onRetry: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 420.dp),
            shape = RoundedCornerShape(18.dp),
            color = CharcoalSurface,
            border = BorderStroke(1.dp, TerminalBorder),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = stringResource(R.string.cd_status_indicator),
                    tint = SignalCrimson,
                    modifier = Modifier.size(36.dp),
                )
                Text(
                    text = stringResource(R.string.error_empty_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = CrispOffWhite,
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSlate,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("retry_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricEmerald,
                        contentColor = ObsidianBackground,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.retry_action),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
