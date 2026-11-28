package dev.vic41148.somn.core.ui.text

import android.content.Context
import dev.vic41148.somn.core.domain.usecase.OutlookMessage
import dev.vic41148.somn.core.domain.usecase.OutlookText
import dev.vic41148.somn.core.ui.R

fun Context.outlookText(): OutlookText = OutlookText { message, args ->
    val resource = when (message) {
        OutlookMessage.BASELINE_MORNING -> R.string.outlook_baseline_morning
        OutlookMessage.BASELINE_EVENING -> R.string.outlook_baseline_evening
        OutlookMessage.REST_MODE -> R.string.outlook_rest_mode
        OutlookMessage.NO_DEBT -> R.string.outlook_no_debt
        OutlookMessage.DEBT -> R.string.outlook_debt
        OutlookMessage.DEBT_IMPROVING -> R.string.outlook_debt_improving
        OutlookMessage.DEBT_STABLE -> R.string.outlook_debt_stable
        OutlookMessage.DEBT_WORSENING -> R.string.outlook_debt_worsening
        OutlookMessage.DURATION_HOURS_MINUTES -> R.string.outlook_duration_hours_minutes
        OutlookMessage.DURATION_MINUTES -> R.string.outlook_duration_minutes
        OutlookMessage.READY -> R.string.outlook_ready
        OutlookMessage.STEADY -> R.string.outlook_steady
        OutlookMessage.RECOVERY -> R.string.outlook_recovery
        OutlookMessage.READY_ADVICE -> R.string.outlook_ready_advice
        OutlookMessage.STEADY_ADVICE -> R.string.outlook_steady_advice
        OutlookMessage.RECOVERY_ADVICE -> R.string.outlook_recovery_advice
        OutlookMessage.MORNING -> R.string.outlook_morning
        OutlookMessage.MORNING_WITH_DEBT -> R.string.outlook_morning_with_debt
        OutlookMessage.EVENING_REST -> R.string.outlook_evening_rest
        OutlookMessage.EVENING_DEFAULT -> R.string.outlook_evening_default
        OutlookMessage.EXTRA_SLEEP -> R.string.outlook_extra_sleep
        OutlookMessage.CONSISTENT_BEDTIME -> R.string.outlook_consistent_bedtime
        OutlookMessage.ACTIVITY_HIGH -> R.string.outlook_activity_high
        OutlookMessage.ACTIVITY_MODERATE -> R.string.outlook_activity_moderate
        OutlookMessage.ACTIVITY_LOW -> R.string.outlook_activity_low
    }
    if (args.isEmpty()) getString(resource) else getString(resource, *args)
}
