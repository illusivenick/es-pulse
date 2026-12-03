package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.esPulseDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "es_pulse_cache",
)

class FuturesCacheStore(private val context: Context) {

    private val dataStore: DataStore<Preferences>
        get() = context.applicationContext.esPulseDataStore

    val cachedSnapshotFlow: Flow<FuturesQuoteSnapshot?> = dataStore.data.map { prefs ->
        decodeSnapshot(prefs)
    }

    val autoRefreshEnabledFlow: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_AUTO_REFRESH] ?: true
    }

    val lastErrorFlow: Flow<String?> = dataStore.data.map { prefs ->
        prefs[KEY_LAST_ERROR]
    }

    suspend fun getCachedSnapshot(): FuturesQuoteSnapshot? {
        return decodeSnapshot(dataStore.data.first())
    }

    suspend fun isAutoRefreshEnabled(): Boolean {
        return dataStore.data.first()[KEY_AUTO_REFRESH] ?: true
    }

    suspend fun saveSnapshot(snapshot: FuturesQuoteSnapshot) {
        dataStore.edit { prefs ->
            prefs[KEY_HAS_QUOTE] = true
            prefs[KEY_SYMBOL] = snapshot.symbol
            prefs[KEY_CONTRACT_NAME] = snapshot.contractName
            prefs[KEY_PRICE] = snapshot.price
            prefs[KEY_PREV_CLOSE] = snapshot.previousClose
            prefs[KEY_POINT_CHANGE] = snapshot.pointChange
            prefs[KEY_PERCENT_CHANGE] = snapshot.percentChange
            prefs[KEY_DAY_HIGH] = snapshot.dayHigh
            prefs[KEY_DAY_LOW] = snapshot.dayLow
            prefs[KEY_OPEN_PRICE] = snapshot.openPrice
            prefs[KEY_VOLUME] = snapshot.volume
            prefs[KEY_MARKET_STATE] = snapshot.marketState.name
            prefs[KEY_UPDATED_MILLIS] = snapshot.lastUpdatedEpochMillis
            prefs[KEY_INTRADAY_SERIES] = encodeSamples(snapshot.intradayPoints)
            prefs.remove(KEY_LAST_ERROR)
        }
    }

    suspend fun setAutoRefreshEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_AUTO_REFRESH] = enabled
        }
    }

    suspend fun recordSyncError(message: String?) {
        dataStore.edit { prefs ->
            if (message.isNullOrBlank()) {
                prefs.remove(KEY_LAST_ERROR)
            } else {
                prefs[KEY_LAST_ERROR] = message
            }
        }
    }

    private fun decodeSnapshot(prefs: Preferences): FuturesQuoteSnapshot? {
        if (prefs[KEY_HAS_QUOTE] != true) return null
        val price = prefs[KEY_PRICE] ?: return null
        val previousClose = prefs[KEY_PREV_CLOSE] ?: return null
        val pointChange = prefs[KEY_POINT_CHANGE] ?: (price - previousClose)
        val percentChange = prefs[KEY_PERCENT_CHANGE] ?: FuturesQuoteSnapshot.computeDeltas(
            price = price,
            previousClose = previousClose,
        ).second

        val marketState = prefs[KEY_MARKET_STATE]?.let { raw ->
            runCatching { MarketSessionState.valueOf(raw) }.getOrNull()
        } ?: MarketSessionState.GLOBEX

        return FuturesQuoteSnapshot(
            symbol = prefs[KEY_SYMBOL] ?: "/ES",
            contractName = prefs[KEY_CONTRACT_NAME] ?: "S&P 500 E-Mini Futures",
            price = price,
            previousClose = previousClose,
            pointChange = pointChange,
            percentChange = percentChange,
            dayHigh = prefs[KEY_DAY_HIGH] ?: price,
            dayLow = prefs[KEY_DAY_LOW] ?: price,
            openPrice = prefs[KEY_OPEN_PRICE] ?: previousClose,
            volume = prefs[KEY_VOLUME] ?: 0L,
            marketState = marketState,
            lastUpdatedEpochMillis = prefs[KEY_UPDATED_MILLIS] ?: 0L,
            intradayPoints = decodeSamples(prefs[KEY_INTRADAY_SERIES].orEmpty()),
        )
    }

    companion object {
        private val KEY_HAS_QUOTE = booleanPreferencesKey("has_quote")
        private val KEY_SYMBOL = stringPreferencesKey("symbol")
        private val KEY_CONTRACT_NAME = stringPreferencesKey("contract_name")
        private val KEY_PRICE = doublePreferencesKey("price")
        private val KEY_PREV_CLOSE = doublePreferencesKey("prev_close")
        private val KEY_POINT_CHANGE = doublePreferencesKey("point_change")
        private val KEY_PERCENT_CHANGE = doublePreferencesKey("percent_change")
        private val KEY_DAY_HIGH = doublePreferencesKey("day_high")
        private val KEY_DAY_LOW = doublePreferencesKey("day_low")
        private val KEY_OPEN_PRICE = doublePreferencesKey("open_price")
        private val KEY_VOLUME = longPreferencesKey("volume")
        private val KEY_MARKET_STATE = stringPreferencesKey("market_state")
        private val KEY_UPDATED_MILLIS = longPreferencesKey("updated_millis")
        private val KEY_INTRADAY_SERIES = stringPreferencesKey("intraday_series")
        private val KEY_AUTO_REFRESH = booleanPreferencesKey("auto_refresh_enabled")
        private val KEY_LAST_ERROR = stringPreferencesKey("last_error")

        private const val MAX_PERSISTED_POINTS = 140

        internal fun encodeSamples(samples: List<PriceSample>): String {
            if (samples.isEmpty()) return ""
            val downsampled = downsample(samples, MAX_PERSISTED_POINTS)
            return downsampled.joinToString(";") { "${it.timestampSec}:${it.price}" }
        }

        internal fun decodeSamples(serialized: String): List<PriceSample> {
            if (serialized.isBlank()) return emptyList()
            return serialized.split(";").mapNotNull { token ->
                val idx = token.indexOf(':')
                if (idx <= 0 || idx >= token.lastIndex) return@mapNotNull null
                val ts = token.substring(0, idx).toLongOrNull() ?: return@mapNotNull null
                val price = token.substring(idx + 1).toDoubleOrNull() ?: return@mapNotNull null
                PriceSample(timestampSec = ts, price = price)
            }
        }

        internal fun downsample(samples: List<PriceSample>, maxCount: Int): List<PriceSample> {
            if (samples.size <= maxCount || maxCount <= 2) return samples
            val step = (samples.size - 1).toDouble() / (maxCount - 1).toDouble()
            return List(maxCount) { index ->
                val sourceIndex = (index * step).toInt().coerceIn(0, samples.lastIndex)
                samples[sourceIndex]
            }
        }
    }
}
