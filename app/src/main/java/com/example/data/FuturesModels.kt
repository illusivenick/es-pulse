package com.example.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

enum class ChartRange(
    val apiRange: String,
    val apiInterval: String,
    val shortLabel: String,
) {
    ONE_DAY("1d", "5m", "1D"),
    FIVE_DAYS("5d", "15m", "5D"),
    ONE_MONTH("1mo", "1d", "1M"),
}

enum class MarketSessionState {
    LIVE,
    GLOBEX,
    CLOSED,
}

data class PriceSample(
    val timestampSec: Long,
    val price: Double,
)

data class FuturesQuoteSnapshot(
    val symbol: String = "/ES",
    val contractName: String = "S&P 500 E-Mini Futures",
    val price: Double,
    val previousClose: Double,
    val pointChange: Double,
    val percentChange: Double,
    val dayHigh: Double,
    val dayLow: Double,
    val openPrice: Double,
    val volume: Long,
    val marketState: MarketSessionState,
    val lastUpdatedEpochMillis: Long,
    val intradayPoints: List<PriceSample>,
) {
    val isPositive: Boolean get() = pointChange > 0.0001
    val isNegative: Boolean get() = pointChange < -0.0001
    val isFlat: Boolean get() = !isPositive && !isNegative

    companion object {
        fun computeDeltas(price: Double, previousClose: Double): Pair<Double, Double> {
            val pointDelta = price - previousClose
            val pctDelta = if (previousClose > 0.0) {
                (pointDelta / previousClose) * 100.0
            } else {
                0.0
            }
            return pointDelta to pctDelta
        }
    }
}

object FuturesFormatter {
    fun formatPrice(price: Double): String {
        return String.format(Locale.US, "%,.2f", price)
    }

    fun formatPointChange(delta: Double): String {
        val sign = when {
            delta > 0.0001 -> "+"
            delta < -0.0001 -> "-"
            else -> ""
        }
        return "$sign${String.format(Locale.US, "%.2f", abs(delta))}"
    }

    fun formatPointChangeWithUnit(delta: Double): String {
        return "${formatPointChange(delta)} pts"
    }

    fun formatPercentChange(pct: Double): String {
        val sign = when {
            pct > 0.0001 -> "+"
            pct < -0.0001 -> "-"
            else -> ""
        }
        return "$sign${String.format(Locale.US, "%.2f", abs(pct))}%"
    }

    fun formatVolume(volume: Long): String {
        return when {
            volume <= 0L -> "—"
            volume >= 1_000_000L -> String.format(Locale.US, "%.2fM", volume / 1_000_000.0)
            volume >= 1_000L -> String.format(Locale.US, "%.1fK", volume / 1_000.0)
            else -> volume.toString()
        }
    }

    fun formatUpdatedClock(epochMillis: Long): String {
        if (epochMillis <= 0L) return "--:--"
        val formatter = SimpleDateFormat("HH:mm", Locale.US)
        return formatter.format(Date(epochMillis))
    }

    fun formatUpdatedFull(epochMillis: Long): String {
        if (epochMillis <= 0L) return "Not synced yet"
        val formatter = SimpleDateFormat("MMM d, HH:mm:ss", Locale.US)
        return formatter.format(Date(epochMillis))
    }

    fun formatSampleTime(timestampSec: Long, range: ChartRange): String {
        val pattern = when (range) {
            ChartRange.ONE_DAY -> "HH:mm"
            ChartRange.FIVE_DAYS -> "MMM d, HH:mm"
            ChartRange.ONE_MONTH -> "MMM d"
        }
        return SimpleDateFormat(pattern, Locale.US).format(Date(timestampSec * 1000L))
    }
}
