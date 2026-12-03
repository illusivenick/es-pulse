package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.FuturesQuoteSnapshot
import com.example.data.MarketSessionState
import com.example.data.PriceSample
import com.example.widget.SparklineBitmapRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches ES Pulse`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("ES Pulse", appName)
    }

    @Test
    fun `sparkline renderer creates compact bitmap for intraday samples`() {
        val snapshot = FuturesQuoteSnapshot(
            price = 6048.25,
            previousClose = 6023.50,
            pointChange = 24.75,
            percentChange = 0.4109,
            dayHigh = 6054.00,
            dayLow = 6012.75,
            openPrice = 6025.00,
            volume = 1_240_000L,
            marketState = MarketSessionState.LIVE,
            lastUpdatedEpochMillis = 1_764_700_000_000L,
            intradayPoints = listOf(
                PriceSample(1_764_690_000L, 6024.00),
                PriceSample(1_764_693_000L, 6031.25),
                PriceSample(1_764_696_000L, 6029.50),
                PriceSample(1_764_699_000L, 6048.25),
            ),
        )

        val bitmap = SparklineBitmapRenderer.render(snapshot)
        assertNotNull(bitmap)
        assertTrue(bitmap!!.width == 340)
        assertTrue(bitmap.height == 104)
    }
}
