package dev.vic41148.somn.core.domain.usecase

import dev.vic41148.somn.core.domain.model.DebtTrend
import dev.vic41148.somn.core.domain.model.SleepDebt

/**
 * Daily Outlook sentence engine, WHOOP-Daily-Outlook voice, zero LLM. One short
 * template-built paragraph, different morning vs evening, from numbers already in the
 * DB. Pure function so the copy variants stay unit-tested.
 *
 * Copy guardrails (orthosomnia row): trend framing over nightly judgment, never a
 * verdict on the person, "perfection is not the goal" tone. Never blank, every
 * null combination falls back to a generic line rather than crashing or emptying
 * the widget.
 */
fun buildOutlook(
    readiness: ReadinessResult?,
    debt: SleepDebt?,
    /** Strongest settled correlation insight, or null when the engine has none yet. */
    correlationInsight: String?,
    /** Extra sleep minutes/night from the debt recovery plan, when one exists. */
    recoveryMinutesHint: Int? = null,
    isMorning: Boolean = true,
    /** Rest Mode: the math stays honest, the voice switches to recovery framing. */
    restMode: Boolean = false,
    /** R5 luteal coaching sentence, appended when the cycle is in its luteal window. */
    cycleCoaching: String? = null,
    /** R6: prior-day movement, adds an activity sentence in the morning when present. */
    activity: ActivityDeviation? = null,
    text: OutlookText = OutlookText.Default
): String {
    if (readiness == null) {
        return text.get(if (isMorning) OutlookMessage.BASELINE_MORNING else OutlookMessage.BASELINE_EVENING)
    }
    if (restMode && isMorning) {
        return text.get(OutlookMessage.REST_MODE)
    }
    val debtWord = when {
        debt == null -> null
        debt.totalDebtMinutes < 30 -> text.get(OutlookMessage.NO_DEBT)
        else -> {
            val hours = debt.totalDebtMinutes / 60
            val minutes = debt.totalDebtMinutes % 60
            val duration = if (hours > 0) text.get(OutlookMessage.DURATION_HOURS_MINUTES, hours, minutes)
                else text.get(OutlookMessage.DURATION_MINUTES, minutes)
            val trend = text.get(when (debt.trend) {
                DebtTrend.IMPROVING -> OutlookMessage.DEBT_IMPROVING
                DebtTrend.STABLE -> OutlookMessage.DEBT_STABLE
                DebtTrend.WORSENING -> OutlookMessage.DEBT_WORSENING
            })
            text.get(OutlookMessage.DEBT, duration, trend)
        }
    }
    return if (isMorning) {
        val (leadMessage, adviceMessage) = when (readiness.zone) {
            ReadinessZone.READY -> OutlookMessage.READY to OutlookMessage.READY_ADVICE
            ReadinessZone.STEADY -> OutlookMessage.STEADY to OutlookMessage.STEADY_ADVICE
            ReadinessZone.REST -> OutlookMessage.RECOVERY to OutlookMessage.RECOVERY_ADVICE
        }
        val lead = text.get(leadMessage)
        val advice = text.get(adviceMessage)
        val first = if (debtWord == null) text.get(OutlookMessage.MORNING, lead, advice)
            else text.get(OutlookMessage.MORNING_WITH_DEBT, lead, debtWord, advice)
        listOfNotNull(first, correlationInsight, activitySentence(activity, text), cycleCoaching)
            .joinToString(" ")
    } else {
        val opener = text.get(if (readiness.zone == ReadinessZone.REST) OutlookMessage.EVENING_REST
            else OutlookMessage.EVENING_DEFAULT)
        val advice = if (recoveryMinutesHint != null && recoveryMinutesHint > 0) {
            text.get(OutlookMessage.EXTRA_SLEEP, recoveryMinutesHint)
        } else {
            text.get(OutlookMessage.CONSISTENT_BEDTIME)
        }
        "$opener $advice"
    }
}

/**
 * R6 morning-only activity copy. Movement framing, never a verdict on the person,
 * a quiet yesterday gets a nudge ("a short walk"), a busy one gets a "backs readiness".
 */
private fun activitySentence(activity: ActivityDeviation?, text: OutlookText): String? {
    val steps = activity?.priorDaySteps ?: return null
    return text.get(when {
        steps >= 10_000 -> OutlookMessage.ACTIVITY_HIGH
        steps >= 5_000 -> OutlookMessage.ACTIVITY_MODERATE
        else -> OutlookMessage.ACTIVITY_LOW
    })
}
