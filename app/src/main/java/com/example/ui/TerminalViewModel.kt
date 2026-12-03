package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChartRange
import com.example.data.FuturesQuoteSnapshot
import com.example.data.FuturesRepository
import com.example.data.PriceSample
import com.example.widget.EsFuturesWidget
import com.example.widget.EsWidgetScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface TerminalUiState {
    data object Loading : TerminalUiState

    data class Ready(
        val quote: FuturesQuoteSnapshot,
        val selectedRange: ChartRange,
        val chartSeries: List<PriceSample>,
        val isChartLoading: Boolean,
        val isRefreshing: Boolean,
        val autoRefreshEnabled: Boolean,
        val errorBanner: String?,
        val pinFeedbackMessage: String?,
    ) : TerminalUiState

    data class Error(
        val message: String,
        val isRetrying: Boolean,
    ) : TerminalUiState
}

class TerminalViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FuturesRepository.getInstance(application)

    private val selectedRangeFlow = MutableStateFlow(ChartRange.ONE_DAY)
    private val multiRangeSeriesFlow = MutableStateFlow<Map<ChartRange, List<PriceSample>>>(emptyMap())
    private val isRefreshingFlow = MutableStateFlow(false)
    private val isChartLoadingFlow = MutableStateFlow(false)
    private val errorMessageFlow = MutableStateFlow<String?>(null)
    private val pinFeedbackFlow = MutableStateFlow<String?>(null)

    private val _uiState = MutableStateFlow<TerminalUiState>(TerminalUiState.Loading)
    val uiState: StateFlow<TerminalUiState> = _uiState.asStateFlow()

    init {
        observeState()
        viewModelScope.launch {
            if (repository.isAutoRefreshEnabled()) {
                EsWidgetScheduler.schedulePeriodicRefresh(getApplication())
            }
            refresh()
        }
    }

    private fun observeState() {
        viewModelScope.launch {
            combine(
                repository.cachedSnapshotFlow,
                repository.autoRefreshEnabledFlow,
                selectedRangeFlow,
                multiRangeSeriesFlow,
                isRefreshingFlow,
                isChartLoadingFlow,
                errorMessageFlow,
                pinFeedbackFlow,
            ) { values ->
                val snapshot = values[0] as FuturesQuoteSnapshot?
                val autoRefresh = values[1] as Boolean
                val range = values[2] as ChartRange
                @Suppress("UNCHECKED_CAST")
                val seriesMap = values[3] as Map<ChartRange, List<PriceSample>>
                val isRefreshing = values[4] as Boolean
                val isChartLoading = values[5] as Boolean
                val errorMessage = values[6] as String?
                val pinFeedback = values[7] as String?

                if (snapshot == null) {
                    if (errorMessage != null && !isRefreshing) {
                        TerminalUiState.Error(
                            message = errorMessage,
                            isRetrying = false,
                        )
                    } else {
                        TerminalUiState.Loading
                    }
                } else {
                    val activeSeries = when (range) {
                        ChartRange.ONE_DAY -> snapshot.intradayPoints
                        else -> seriesMap[range] ?: snapshot.intradayPoints
                    }
                    TerminalUiState.Ready(
                        quote = snapshot,
                        selectedRange = range,
                        chartSeries = activeSeries,
                        isChartLoading = isChartLoading,
                        isRefreshing = isRefreshing,
                        autoRefreshEnabled = autoRefresh,
                        errorBanner = errorMessage,
                        pinFeedbackMessage = pinFeedback,
                    )
                }
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun refresh() {
        if (isRefreshingFlow.value) return
        viewModelScope.launch {
            isRefreshingFlow.value = true
            errorMessageFlow.value = null

            val result = repository.refreshQuote()
            result.onSuccess { snapshot ->
                multiRangeSeriesFlow.update { current ->
                    current + (ChartRange.ONE_DAY to snapshot.intradayPoints)
                }
                EsFuturesWidget.updateAllWidgets(getApplication())

                val activeRange = selectedRangeFlow.value
                if (activeRange != ChartRange.ONE_DAY) {
                    loadSeriesForRange(activeRange)
                }
            }.onFailure { error ->
                errorMessageFlow.value = FuturesRepository.friendlyErrorMessage(error)
            }
            isRefreshingFlow.value = false
        }
    }

    fun selectRange(range: ChartRange) {
        if (selectedRangeFlow.value == range) return
        selectedRangeFlow.value = range
        if (range != ChartRange.ONE_DAY && !multiRangeSeriesFlow.value.containsKey(range)) {
            viewModelScope.launch {
                loadSeriesForRange(range)
            }
        }
    }

    private suspend fun loadSeriesForRange(range: ChartRange) {
        isChartLoadingFlow.value = true
        repository.fetchChartSeries(range)
            .onSuccess { samples ->
                if (samples.isNotEmpty()) {
                    multiRangeSeriesFlow.update { current -> current + (range to samples) }
                }
            }
            .onFailure { error ->
                errorMessageFlow.value = FuturesRepository.friendlyErrorMessage(error)
            }
        isChartLoadingFlow.value = false
    }

    fun setAutoRefreshEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoRefreshEnabled(enabled)
            if (enabled) {
                EsWidgetScheduler.schedulePeriodicRefresh(getApplication())
            } else {
                EsWidgetScheduler.cancelPeriodicRefresh(getApplication())
            }
        }
    }

    fun showPinFeedback(message: String) {
        pinFeedbackFlow.value = message
    }

    fun dismissPinFeedback() {
        pinFeedbackFlow.value = null
    }
}
