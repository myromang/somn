package dev.vic41148.somn.core.domain.usecase

import java.util.Locale

fun interface OutlookText {
    fun get(message: OutlookMessage, vararg args: Any): String

    companion object {
        val Default = OutlookText { message, args ->
            String.format(Locale.ROOT, message.english, *args)
        }
    }
}

enum class OutlookMessage(internal val english: String) {
    BASELINE_MORNING("Track tonight and tomorrow starts with a plan."),
    BASELINE_EVENING("Wind down early tonight for a better morning."),
    REST_MODE("Rest Mode is on. Only rest counts today. Nights logged now will not move the streak or baselines."),
    NO_DEBT("no sleep debt"),
    DEBT("%1\$s of sleep debt (%2\$s)"),
    DEBT_IMPROVING("improving"),
    DEBT_STABLE("stable"),
    DEBT_WORSENING("worsening"),
    DURATION_HOURS_MINUTES("%1\$dh %2\$dm"),
    DURATION_MINUTES("%1\$dm"),
    READY("You are primed today"),
    STEADY("A steady day ahead"),
    RECOVERY("Recovery day"),
    READY_ADVICE("a good day to push."),
    STEADY_ADVICE("normal load is fine."),
    RECOVERY_ADVICE("keep it light."),
    MORNING("%1\$s: %2\$s"),
    MORNING_WITH_DEBT("%1\$s with %2\$s: %3\$s"),
    EVENING_REST("Today took its toll. Protect tonight."),
    EVENING_DEFAULT("Close out the day well."),
    EXTRA_SLEEP("About %1\$d extra minutes would keep the debt plan on track."),
    CONSISTENT_BEDTIME("A consistent bedtime matters more than a perfect one."),
    ACTIVITY_HIGH("Yesterday's movement backs readiness. Keep the pace."),
    ACTIVITY_MODERATE("Yesterday's movement feeds today's outlook."),
    ACTIVITY_LOW("Yesterday was quiet. A short walk pays back tonight."),
}
