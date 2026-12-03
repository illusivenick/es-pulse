package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface YahooFinanceApi {
    @GET("v8/finance/chart/{symbol}")
    suspend fun getChart(
        @Path("symbol", encoded = true) symbol: String = "ES=F",
        @Query("range") range: String = "1d",
        @Query("interval") interval: String = "5m",
        @Query("includePrePost") includePrePost: Boolean = true,
    ): YahooChartResponse
}

@JsonClass(generateAdapter = true)
data class YahooChartResponse(
    @Json(name = "chart") val chart: YahooChartBody? = null,
)

@JsonClass(generateAdapter = true)
data class YahooChartBody(
    @Json(name = "result") val result: List<YahooChartResult>? = null,
    @Json(name = "error") val error: YahooChartError? = null,
)

@JsonClass(generateAdapter = true)
data class YahooChartError(
    @Json(name = "code") val code: String? = null,
    @Json(name = "description") val description: String? = null,
)

@JsonClass(generateAdapter = true)
data class YahooChartResult(
    @Json(name = "meta") val meta: YahooChartMeta? = null,
    @Json(name = "timestamp") val timestamp: List<Long>? = null,
    @Json(name = "indicators") val indicators: YahooIndicators? = null,
)

@JsonClass(generateAdapter = true)
data class YahooChartMeta(
    @Json(name = "symbol") val symbol: String? = null,
    @Json(name = "shortName") val shortName: String? = null,
    @Json(name = "longName") val longName: String? = null,
    @Json(name = "regularMarketPrice") val regularMarketPrice: Double? = null,
    @Json(name = "chartPreviousClose") val chartPreviousClose: Double? = null,
    @Json(name = "previousClose") val previousClose: Double? = null,
    @Json(name = "regularMarketDayHigh") val regularMarketDayHigh: Double? = null,
    @Json(name = "regularMarketDayLow") val regularMarketDayLow: Double? = null,
    @Json(name = "regularMarketVolume") val regularMarketVolume: Long? = null,
    @Json(name = "regularMarketTime") val regularMarketTime: Long? = null,
    @Json(name = "marketState") val marketState: String? = null,
)

@JsonClass(generateAdapter = true)
data class YahooIndicators(
    @Json(name = "quote") val quote: List<YahooQuoteIndicator>? = null,
)

@JsonClass(generateAdapter = true)
data class YahooQuoteIndicator(
    @Json(name = "open") val open: List<Double?>? = null,
    @Json(name = "high") val high: List<Double?>? = null,
    @Json(name = "low") val low: List<Double?>? = null,
    @Json(name = "close") val close: List<Double?>? = null,
    @Json(name = "volume") val volume: List<Long?>? = null,
)

object YahooFinanceClientFactory {
    private const val PRIMARY_BASE_URL = "https://query1.finance.yahoo.com/"
    private const val FALLBACK_BASE_URL = "https://query2.finance.yahoo.com/"

    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"

    private val sharedClient: OkHttpClient by lazy {
        val headerInterceptor = Interceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            chain.proceed(request)
        }
        OkHttpClient.Builder()
            .addInterceptor(headerInterceptor)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    fun createPrimaryApi(): YahooFinanceApi = buildApi(PRIMARY_BASE_URL)

    fun createFallbackApi(): YahooFinanceApi = buildApi(FALLBACK_BASE_URL)

    private fun buildApi(baseUrl: String): YahooFinanceApi {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(sharedClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(YahooFinanceApi::class.java)
    }
}
