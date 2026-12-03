package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.R
import com.example.data.FuturesFormatter
import com.example.data.FuturesQuoteSnapshot
import com.example.data.FuturesRepository

class EsFuturesWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_SIZE, WIDE_SIZE),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = FuturesRepository.getInstance(context)
        val snapshot = repository.getCachedSnapshot() ?: repository.refreshQuote().getOrNull()

        // Render the downsampled sparkline Bitmap once before provideContent so all responsive
        // size buckets share a single memory-safe bitmap instance.
        val sparklineBitmap = snapshot?.let { SparklineBitmapRenderer.render(it) }

        provideContent {
            val size = LocalSize.current
            val isWide = size.width >= WIDE_BREAKPOINT
            EsWidgetRoot(
                snapshot = snapshot,
                sparklineBitmap = sparklineBitmap,
                isWide = isWide,
            )
        }
    }

    @Composable
    private fun EsWidgetRoot(
        snapshot: FuturesQuoteSnapshot?,
        sparklineBitmap: Bitmap?,
        isWide: Boolean,
    ) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ImageProvider(R.drawable.es_widget_background))
                .clickable(actionStartActivity<MainActivity>())
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            if (snapshot == null) {
                EmptyWidgetContent()
            } else if (isWide) {
                WideSparklineWidgetContent(
                    snapshot = snapshot,
                    sparklineBitmap = sparklineBitmap,
                )
            } else {
                CompactWidgetContent(snapshot = snapshot)
            }
        }
    }

    @Composable
    private fun CompactWidgetContent(snapshot: FuturesQuoteSnapshot) {
        val deltaColor = deltaColorFor(snapshot)
        val badgeDrawable = badgeDrawableFor(snapshot)

        Column(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "/ES",
                    style = TextStyle(
                        color = ColorProvider(ColorTextPrimary),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    ),
                )
                Spacer(modifier = GlanceModifier.width(5.dp))
                Text(
                    text = "S&P",
                    style = TextStyle(
                        color = ColorProvider(ColorTextMuted),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                RefreshIconButton()
            }

            Spacer(modifier = GlanceModifier.height(4.dp))

            Text(
                text = FuturesFormatter.formatPrice(snapshot.price),
                maxLines = 1,
                style = TextStyle(
                    color = ColorProvider(ColorTextPrimary),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                ),
            )

            Spacer(modifier = GlanceModifier.height(4.dp))

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = FuturesFormatter.formatPointChange(snapshot.pointChange),
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(deltaColor),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    ),
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                Box(
                    modifier = GlanceModifier
                        .background(ImageProvider(badgeDrawable))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = FuturesFormatter.formatPercentChange(snapshot.percentChange),
                        maxLines = 1,
                        style = TextStyle(
                            color = ColorProvider(deltaColor),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                        ),
                    )
                }
            }

            Spacer(modifier = GlanceModifier.defaultWeight())

            Text(
                text = "Prev ${FuturesFormatter.formatPrice(snapshot.previousClose)} • ${
                    FuturesFormatter.formatUpdatedClock(snapshot.lastUpdatedEpochMillis)
                }",
                maxLines = 1,
                style = TextStyle(
                    color = ColorProvider(ColorTextSubtle),
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                ),
            )
        }
    }

    @Composable
    private fun WideSparklineWidgetContent(
        snapshot: FuturesQuoteSnapshot,
        sparklineBitmap: Bitmap?,
    ) {
        val deltaColor = deltaColorFor(snapshot)
        val badgeDrawable = badgeDrawableFor(snapshot)

        Row(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "/ES",
                        style = TextStyle(
                            color = ColorProvider(ColorTextPrimary),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                        ),
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Text(
                        text = "E-MINI S&P 500",
                        maxLines = 1,
                        style = TextStyle(
                            color = ColorProvider(ColorTextMuted),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }

                Spacer(modifier = GlanceModifier.height(4.dp))

                Text(
                    text = FuturesFormatter.formatPrice(snapshot.price),
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(ColorTextPrimary),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    ),
                )

                Spacer(modifier = GlanceModifier.height(5.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = FuturesFormatter.formatPointChangeWithUnit(snapshot.pointChange),
                        maxLines = 1,
                        style = TextStyle(
                            color = ColorProvider(deltaColor),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                        ),
                    )
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Box(
                        modifier = GlanceModifier
                            .background(ImageProvider(badgeDrawable))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = FuturesFormatter.formatPercentChange(snapshot.percentChange),
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(deltaColor),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                            ),
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.defaultWeight())

                Text(
                    text = "Prior ${FuturesFormatter.formatPrice(snapshot.previousClose)} • ${
                        FuturesFormatter.formatUpdatedClock(snapshot.lastUpdatedEpochMillis)
                    }",
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(ColorTextSubtle),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                    ),
                )
            }

            Spacer(modifier = GlanceModifier.width(10.dp))

            Column(
                modifier = GlanceModifier
                    .width(126.dp)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = snapshot.marketState.name,
                        style = TextStyle(
                            color = ColorProvider(deltaColor),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                        ),
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    RefreshIconButton()
                }

                Spacer(modifier = GlanceModifier.height(4.dp))

                if (sparklineBitmap != null) {
                    Image(
                        provider = ImageProvider(sparklineBitmap),
                        contentDescription = "Intraday /ES futures sparkline chart",
                        contentScale = ContentScale.Fit,
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(50.dp),
                    )
                } else {
                    Box(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(50.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "INTRADAY",
                            style = TextStyle(
                                color = ColorProvider(ColorTextSubtle),
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                            ),
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.defaultWeight())

                Text(
                    text = "H ${FuturesFormatter.formatPrice(snapshot.dayHigh)}",
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(ColorTextSubtle),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                    ),
                )
            }
        }
    }

    @Composable
    private fun EmptyWidgetContent() {
        Column(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "/ES",
                    style = TextStyle(
                        color = ColorProvider(ColorPositive),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    ),
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                RefreshIconButton()
            }
            Spacer(modifier = GlanceModifier.height(8.dp))
            Text(
                text = "Tap refresh to load /ES",
                style = TextStyle(
                    color = ColorProvider(ColorTextMuted),
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                ),
            )
        }
    }

    @Composable
    private fun RefreshIconButton() {
        Box(
            modifier = GlanceModifier
                .size(28.dp)
                .clickable(actionRunCallback<RefreshEsWidgetAction>()),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_refresh),
                contentDescription = "Refresh /ES futures quote",
                modifier = GlanceModifier.size(18.dp),
            )
        }
    }

    private fun deltaColorFor(snapshot: FuturesQuoteSnapshot): Color {
        return when {
            snapshot.isPositive -> ColorPositive
            snapshot.isNegative -> ColorNegative
            else -> ColorTextMuted
        }
    }

    private fun badgeDrawableFor(snapshot: FuturesQuoteSnapshot): Int {
        return when {
            snapshot.isPositive -> R.drawable.es_badge_positive
            snapshot.isNegative -> R.drawable.es_badge_negative
            else -> R.drawable.es_badge_neutral
        }
    }

    companion object {
        private val COMPACT_SIZE = DpSize(120.dp, 96.dp)
        private val WIDE_SIZE = DpSize(240.dp, 96.dp)
        private val WIDE_BREAKPOINT = 225.dp

        private val ColorTextPrimary = Color(0xFFF1F5F9)
        private val ColorTextMuted = Color(0xFF94A3B8)
        private val ColorTextSubtle = Color(0xFF64748B)
        private val ColorPositive = Color(0xFF10B981)
        private val ColorNegative = Color(0xFFEF4444)

        suspend fun updateAllWidgets(context: Context) {
            runCatching {
                EsFuturesWidget().updateAll(context.applicationContext)
            }
        }
    }
}

class RefreshEsWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val repository = FuturesRepository.getInstance(context.applicationContext)
        repository.refreshQuote()
        EsFuturesWidget.updateAllWidgets(context.applicationContext)
    }
}
