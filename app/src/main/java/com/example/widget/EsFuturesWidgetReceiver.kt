package com.example.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.example.data.FuturesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class EsFuturesWidgetReceiver : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = EsFuturesWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            val autoRefresh = FuturesRepository.getInstance(appContext).isAutoRefreshEnabled()
            if (autoRefresh) {
                EsWidgetScheduler.schedulePeriodicRefresh(appContext)
            }
        }
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        EsWidgetScheduler.cancelPeriodicRefresh(context.applicationContext)
    }
}
