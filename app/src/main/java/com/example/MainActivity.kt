package com.example

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.TerminalScreen
import com.example.ui.TerminalViewModel
import com.example.ui.theme.EsPulseTheme
import com.example.widget.EsFuturesWidgetReceiver

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            EsPulseTheme {
                val viewModel: TerminalViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                TerminalScreen(
                    uiState = uiState,
                    onRefresh = viewModel::refresh,
                    onSelectRange = viewModel::selectRange,
                    onToggleAutoRefresh = viewModel::setAutoRefreshEnabled,
                    onRequestPinWidget = { requestPinEsWidget(viewModel) },
                    onDismissPinFeedback = viewModel::dismissPinFeedback,
                )
            }
        }
    }

    private fun requestPinEsWidget(viewModel: TerminalViewModel) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val appWidgetManager = AppWidgetManager.getInstance(this)
            val provider = ComponentName(this, EsFuturesWidgetReceiver::class.java)
            if (appWidgetManager.isRequestPinAppWidgetSupported) {
                val requested = appWidgetManager.requestPinAppWidget(provider, null, null)
                if (requested) {
                    viewModel.showPinFeedback(getString(R.string.widget_pin_requested))
                    return
                }
            }
        }
        viewModel.showPinFeedback(getString(R.string.widget_pin_unsupported))
    }
}
