package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.IOException

class FuturesRepository(
    private val cacheStore: FuturesCacheStore,
    private val primaryApi: YahooFinanceApi,
    private val fallbackApi: YahooFinanceApi,
) {
    val cachedSnapshotFlow: Flow<FuturesQuoteSnapshot?> = cacheStore.cachedSnapshotFlow
    val autoRefreshEnabledFlow: Flow<Boolean> = cacheStore.autoRefreshEnabledFlow
    val lastErrorFlow: Flow<String?> = cacheStore.lastErrorFlow

    suspend fun getCachedSnapshot(): FuturesQuoteSnapshot? = cacheStore.getCachedSnapshot()

    suspend fun isAutoRefreshEnabled(): Boolean = cacheStore.isAutoRefreshEnabled()

    suspend fun setAutoRefreshEnabled(enabled: Boolean) {
        cacheStore.setAutoRefreshEnabled(enabled)
    }

    suspend fun refreshQuote(): Result<FuturesQuoteSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val response = fetchWithFailover(ChartRange.ONE_DAY)
            val snapshot = mapToSnapshot(response, System.currentTimeMillis())
            cacheStore.saveSnapshot(snapshot)
            snapshot
        }.onFailure { error ->
            cacheStore.recordSyncError(friendlyErrorMessage(error))
        }
    }

    suspend fun fetchChartSeries(range: ChartRange): Result<List<PriceSample>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val response = fetchWithFailover(range)
                val result = extractChartResult(response)
                extractPriceSamples(result)
            }
        }

    private suspend fun fetchWithFailover(range: ChartRange): YahooChartResponse {
        return try {
            primaryApi.getChart(
                symbol = ES_SYMBOL,
                range = range.apiRange,
                interval = range.apiInterval,
                includePrePost = true,
            )
        } catch (primaryFailure: Throwable) {
            try {
                fallbackApi.getChart(
                    symbol = ES_SYMBOL,
                    range = range.apiRange,
                    interval = range.apiInterval,
                    includePrePost = true,
                )
            } catch (_: Throwable) {
                throw primaryFailure
            }
        }
    }

    private fun extractChartResult(response: YahooChartResponse): YahooChartResult {
        val body = response.chart
            ?: throw IOException("Empty response from futures market feed")
        body.error?.let { err ->
            throw IOException(err.description ?: err.code ?: "Market feed returned an error")
        }
        return body.result?.firstOrNull()
            ?: throw IOException("No /ES contract data returned by feed")
    }

    internal fun mapToSnapshot(
        response: YahooChartResponse,
        nowEpochMillis: Long,
    ): FuturesQuoteSnapshot {
        val result = extractChartResult(response)
        val meta = result.meta ?: throw IOException("Missing /ES quote metadata")
        val samples = extractPriceSamples(result)
        val quoteIndicator = result.indicators?.quote?.firstOrNull()

        val livePrice = meta.regularMarketPrice?.takeIf { it > 0.0 }
            ?: samples.lastOrNull()?.price
            ?: throw IOException("Missing live /ES price")

        // For 1D range, previousClose or chartPreviousClose represents prior day's settlement/close.
        val previousClose = meta.previousClose?.takeIf { it > 0.0 }
            ?: meta.chartPreviousClose?.takeIf { it > 0.0 }
            ?: samples.firstOrNull()?.price
            ?: livePrice

        val (pointChange, percentChange) = FuturesQuoteSnapshot.computeDeltas(
            price = livePrice,
            previousClose = previousClose,
        )

        val validHighs = quoteIndicator?.high?.filterNotNull()?.filter { it > 0.0 }.orEmpty()
        val validLows = quoteIndicator?.low?.filterNotNull()?.filter { it > 0.0 }.orEmpty()
        val validOpens = quoteIndicator?.open?.filterNotNull()?.filter { it > 0.0 }.orEmpty()

        val dayHigh = meta.regularMarketDayHigh?.takeIf { it > 0.0 }
            ?: validHighs.maxOrNull()
            ?: samples.maxOfOrNull { it.price }
            ?: livePrice

        val dayLow = meta.regularMarketDayLow?.takeIf { it > 0.0 }
            ?: validLows.minOrNull()
            ?: samples.minOfOrNull { it.price }
            ?: livePrice

        val openPrice = validOpens.firstOrNull()
            ?: samples.firstOrNull()?.price
            ?: previousClose

        val volume = meta.regularMarketVolume?.takeIf { it > 0L }
            ?: quoteIndicator?.volume?.filterNotNull()?.sum()
            ?: 0L

        val marketState = when (meta.marketState?.uppercase()) {
            "REGULAR" -> MarketSessionState.LIVE
            "PRE", "POST", "PREPRE", "POSTPOST" -> MarketSessionState.GLOBEX
            "CLOSED" -> MarketSessionState.CLOSED
            else -> if (samples.isNotEmpty()) MarketSessionState.GLOBEX else MarketSessionState.CLOSED
        }

        return FuturesQuoteSnapshot(
            symbol = "/ES",
            contractName = "S&P 500 E-Mini Futures",
            price = livePrice,
            previousClose = previousClose,
            pointChange = pointChange,
            percentChange = percentChange,
            dayHigh = maxOf(dayHigh, livePrice),
            dayLow = minOf(dayLow, livePrice),
            openPrice = openPrice,
            volume = volume,
            marketState = marketState,
            lastUpdatedEpochMillis = nowEpochMillis,
            intradayPoints = samples,
        )
    }

    private fun extractPriceSamples(result: YahooChartResult): List<PriceSample> {
        val timestamps = result.timestamp.orEmpty()
        val closes = result.indicators?.quote?.firstOrNull()?.close.orEmpty()
        val count = minOf(timestamps.size, closes.size)
        if (count == 0) return emptyList()

        val list = ArrayList<PriceSample>(count)
        for (i in 0 until count) {
            val price = closes[i] ?: continue
            if (price > 0.0 && price.isFinite()) {
                list.add(PriceSample(timestampSec = timestamps[i], price = price))
            }
        }
        return list
    }

    companion object {
        private const val ES_SYMBOL = "ES=F"

        @Volatile
        private var instance: FuturesRepository? = null

        fun getInstance(context: Context): FuturesRepository {
            return instance ?: synchronized(this) {
                instance ?: FuturesRepository(
                    cacheStore = FuturesCacheStore(context.applicationContext),
                    primaryApi = YahooFinanceClientFactory.createPrimaryApi(),
                    fallbackApi = YahooFinanceClientFactory.createFallbackApi(),
                ).also { instance = it }
            }
        }

        fun friendlyErrorMessage(error: Throwable): String {
            return when {
                error is java.net.UnknownHostException -> "No internet connection"
                error is java.net.SocketTimeoutException -> "Market feed timed out"
                error.message?.contains("429") == true -> "Rate limited — try again shortly"
                !error.message.isNullOrBlank() -> error.message!!
                else -> "Unable to refresh /ES quote"
            }
        }
    }
}
