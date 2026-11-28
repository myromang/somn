package dev.vic41148.somn.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import android.widget.RemoteViews
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import dev.vic41148.somn.app.MainActivity
import dev.vic41148.somn.app.R
import dev.vic41148.somn.core.data.repository.AlarmRepository
import dev.vic41148.somn.core.domain.model.Alarm
import dev.vic41148.somn.feature.tracking.service.SleepTrackingService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * 2x1 smart-alarm glance (spec §4.5): next enabled alarm large, its smart
 * window as a subtle range underneath. No enabled alarm shows a set-one CTA
 * instead of an empty box. Tap opens the app. Re-renders on tracking-state
 * changes plus the 30-minute system tick, so Today/Tomorrow stays honest.
 */
class AlarmGlanceWidget : AppWidgetProvider() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface AlarmEntryPoint {
        fun alarmRepository(): AlarmRepository
    }

    private val widgetScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAlarm(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == SleepTrackingService.ACTION_TRACKING_STATE_CHANGED) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, AlarmGlanceWidget::class.java)
            )
            onUpdate(context, manager, ids)
        } else {
            super.onReceive(context, intent)
        }
    }

    private fun updateAlarm(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ) {
        widgetScope.launch {
            val views = RemoteViews(context.packageName, R.layout.widget_alarm_glance)
            try {
                val entryPoint = EntryPointAccessors.fromApplication(
                    context.applicationContext,
                    AlarmEntryPoint::class.java
                )
                val next = nextEnabled(entryPoint.alarmRepository().getEnabledAlarms())
                if (next == null) {
                    views.setTextViewText(
                        R.id.widget_alarm_time,
                        context.getString(R.string.widget_alarm_none)
                    )
                    views.setTextViewText(
                        R.id.widget_alarm_window,
                        context.getString(R.string.widget_alarm_none_hint)
                    )
                } else {
                    val alarmMinutes = next.alarm.hour * 60 + next.alarm.minute
                    views.setTextViewText(R.id.widget_alarm_time, formatClock(context, alarmMinutes))
                    views.setTextViewText(
                        R.id.widget_alarm_window,
                        windowLabel(context, next)
                    )
                }
            } catch (e: Exception) {
                views.setTextViewText(R.id.widget_alarm_time, "--")
                views.setTextViewText(
                    R.id.widget_alarm_window,
                    context.getString(R.string.widget_no_data)
                )
            }

            val launch = Intent(context, MainActivity::class.java)
            val pending = PendingIntent.getActivity(
                context,
                13,
                launch,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_alarm_root, pending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    companion object {
        data class NextAlarm(val alarm: Alarm, val isToday: Boolean)

        /** Same wrap math as AlarmRepository.getNextAlarm, plus the Today/Tomorrow flag. */
        fun nextEnabled(alarms: List<Alarm>, nowMinutes: Int = nowMinutes()): NextAlarm? {
            val next = alarms.filter { it.isEnabled }.minByOrNull {
                ((it.hour * 60 + it.minute - nowMinutes) + 1440) % 1440
            } ?: return null
            return NextAlarm(next, next.hour * 60 + next.minute > nowMinutes)
        }

        fun windowLabel(context: Context, next: NextAlarm): String {
            val end = next.alarm.hour * 60 + next.alarm.minute
            val start = (end - next.alarm.wakeWindowMinutes + 1440) % 1440
            val day = context.getString(if (next.isToday) R.string.widget_alarm_today else R.string.widget_alarm_tomorrow)
            val window = context.getString(
                R.string.widget_alarm_window, day, formatClock(context, start), formatClock(context, end)
            )
            return if (next.alarm.label.isBlank()) window else "$window · ${next.alarm.label}"
        }

        private fun formatClock(context: Context, minutes: Int): String {
            val time = Calendar.getInstance().apply {
                clear()
                set(2000, Calendar.JANUARY, 1, minutes / 60, minutes % 60)
            }
            return DateFormat.getTimeFormat(context).format(time.time)
        }

        private fun nowMinutes(): Int {
            val now = Calendar.getInstance()
            return now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        }
    }
}
