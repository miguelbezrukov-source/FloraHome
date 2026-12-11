package com.florahome.app.widget

import android.content.Context
import androidx.glance.appwidget.updateAll

object WidgetRefresher {
    suspend fun refreshAll(context: Context) {
        runCatching { CareListWidget().updateAll(context) }
        runCatching { CareCounterWidget().updateAll(context) }
    }
}
