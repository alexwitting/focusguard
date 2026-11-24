package com.focusguard.core.domain.model

/** One pause of a blocked website, from [startedAtMillis] until [endsAtMillis]. */
data class WebsitePause(
    val domain: String,
    val startedAtMillis: Long,
    val endsAtMillis: Long,
) {
    fun isActiveAt(nowMillis: Long): Boolean = nowMillis in startedAtMillis until endsAtMillis
}

/** Whether a website can be paused right now, and if not, why. */
sealed interface PauseStatus {
    data object Available : PauseStatus

    data class Active(
        val endsAtMillis: Long,
    ) : PauseStatus

    /** Both of today's pauses are used. */
    data object NoneLeftToday : PauseStatus

    /** Inside the gap after the last pause; can pause again at [availableAtMillis]. */
    data class Waiting(
        val availableAtMillis: Long,
    ) : PauseStatus
}

object PausePolicy {
    val LENGTH_PRESETS_MINUTES = listOf(5, 10, 15, 30, 45, 60)
    const val DEFAULT_LENGTH_MINUTES = 15
    const val MAX_PER_DAY = 2
    const val GAP_MILLIS = 4 * 60 * 60 * 1000L

    /**
     * Status of [domain] at [nowMillis], from its [pauses]. [todayStartMillis] is the start of the
     * current day, when the daily count resets.
     */
    fun statusOf(
        domain: String,
        pauses: List<WebsitePause>,
        nowMillis: Long,
        todayStartMillis: Long,
    ): PauseStatus {
        val forDomain = pauses.filter { it.domain == domain }
        forDomain.firstOrNull { it.isActiveAt(nowMillis) }?.let { return PauseStatus.Active(it.endsAtMillis) }
        if (forDomain.count { it.startedAtMillis >= todayStartMillis } >= MAX_PER_DAY) return PauseStatus.NoneLeftToday
        val nextAllowed = forDomain.maxOfOrNull { it.endsAtMillis }?.plus(GAP_MILLIS)
        return if (nextAllowed != null && nowMillis < nextAllowed) PauseStatus.Waiting(nextAllowed) else PauseStatus.Available
    }
}
