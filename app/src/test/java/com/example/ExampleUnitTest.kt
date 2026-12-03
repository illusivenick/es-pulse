package com.example

import com.example.data.FuturesCacheStore
import com.example.data.FuturesFormatter
import com.example.data.FuturesQuoteSnapshot
import com.example.data.PriceSample
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun computeDeltas_positiveGain_calculatesExactPointsAndPercent() {
        val (points, percent) = FuturesQuoteSnapshot.computeDeltas(
            price = 6048.25,
            previousClose = 6023.50,
        )
        assertEquals(24.75, points, 0.0001)
        assertEquals(0.41089, percent, 0.001)
    }

    @Test
    fun computeDeltas_negativeLoss_calculatesExactPointsAndPercent() {
        val (points, percent) = FuturesQuoteSnapshot.computeDeltas(
            price = 5990.00,
            previousClose = 6020.00,
        )
        assertEquals(-30.00, points, 0.0001)
        assertEquals(-0.49834, percent, 0.001)
    }

    @Test
    fun formatter_formatsPricePointsAndPercentWithSigns() {
        assertEquals("6,048.25", FuturesFormatter.formatPrice(6048.25))
        assertEquals("+24.75 pts", FuturesFormatter.formatPointChangeWithUnit(24.75))
        assertEquals("-14.50 pts", FuturesFormatter.formatPointChangeWithUnit(-14.5))
        assertEquals("+0.41%", FuturesFormatter.formatPercentChange(0.4109))
        assertEquals("-0.24%", FuturesFormatter.formatPercentChange(-0.241))
        assertEquals("1.42M", FuturesFormatter.formatVolume(1_420_000L))
    }

    @Test
    fun cacheStore_encodesAndDecodesIntradaySamplesLosslessly() {
        val samples = listOf(
            PriceSample(1_764_690_000L, 6020.50),
            PriceSample(1_764_690_300L, 6024.75),
            PriceSample(1_764_690_600L, 6031.00),
        )
        val encoded = FuturesCacheStore.encodeSamples(samples)
        val decoded = FuturesCacheStore.decodeSamples(encoded)
        assertEquals(samples, decoded)
    }
}
