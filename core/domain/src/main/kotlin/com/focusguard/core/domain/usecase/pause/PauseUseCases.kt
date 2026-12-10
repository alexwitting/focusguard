package com.focusguard.core.domain.usecase.pause

import com.focusguard.core.domain.model.PausePolicy
import com.focusguard.core.domain.model.PauseStatus
import com.focusguard.core.domain.model.PinVerificationToken
import com.focusguard.core.domain.model.WebsitePause
import com.focusguard.core.domain.repository.CooldownRepository
import com.focusguard.core.domain.repository.PauseRepository
import com.focusguard.core.domain.repository.PinRepository
import com.focusguard.core.domain.repository.requireUnlocked
import com.focusguard.core.domain.repository.requireValidTokenIfEnabled
import com.focusguard.core.domain.time.ClockProvider
import com.focusguard.core.domain.time.todayStartMillis
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

private const val MINUTE_MILLIS = 60_000L

/** Recent pauses: enough history for today's count and the gap after the last pause. */
class GetWebsitePausesUseCase(
    private val repository: PauseRepository,
    private val clockProvider: ClockProvider,
) {
    operator fun invoke(): Flow<List<WebsitePause>> = repository.getPausesSince(historyStartMillis(clockProvider))
}

/** Each website's [PauseStatus] now, given the recent [pauses]. */
fun pauseStatusOf(
    domain: String,
    pauses: List<WebsitePause>,
    clockProvider: ClockProvider,
): PauseStatus = PausePolicy.statusOf(domain, pauses, clockProvider.epochMillis(), clockProvider.todayStartMillis())

/** Pauses [domain] for the set pause length. Needs no PIN, and works under cooldown. */
class StartWebsitePauseUseCase(
    private val repository: PauseRepository,
    private val clockProvider: ClockProvider,
) {
    suspend operator fun invoke(domain: String): WebsitePause {
        val pauses = repository.getPausesSince(historyStartMillis(clockProvider)).first()
        when (val status = pauseStatusOf(domain, pauses, clockProvider)) {
            PauseStatus.Available -> Unit
            is PauseStatus.Active -> error("$domain is already paused")
            PauseStatus.NoneLeftToday -> error("No pauses left today for $domain")
            is PauseStatus.Waiting -> error("$domain can't be paused again until ${status.availableAtMillis}")
        }
        val now = clockProvider.epochMillis()
        val length = repository.getPauseLengthMinutes().first()
        val pause = WebsitePause(domain, startedAtMillis = now, endsAtMillis = now + length * MINUTE_MILLIS)
        repository.addPause(pause)
        return pause
    }
}

class GetPauseLengthUseCase(
    private val repository: PauseRepository,
) {
    operator fun invoke(): Flow<Int> = repository.getPauseLengthMinutes()
}

/** Sets the pause length to one of [PausePolicy.LENGTH_PRESETS_MINUTES]. Locked under cooldown. */
class SetPauseLengthUseCase(
    private val repository: PauseRepository,
    private val pinRepository: PinRepository,
    private val cooldownRepository: CooldownRepository,
    private val clockProvider: ClockProvider,
) {
    suspend operator fun invoke(
        minutes: Int,
        token: PinVerificationToken?,
    ) {
        require(minutes in PausePolicy.LENGTH_PRESETS_MINUTES) { "Pause length must be one of ${PausePolicy.LENGTH_PRESETS_MINUTES}" }
        cooldownRepository.requireUnlocked(clockProvider)
        pinRepository.requireValidTokenIfEnabled(token, "change the pause length", clockProvider)
        repository.setPauseLengthMinutes(minutes)
    }
}

// Covers the start of today (for the daily count) and the gap after a pause that ended
// up to an hour after it started.
private fun historyStartMillis(clockProvider: ClockProvider): Long = minOf(clockProvider.todayStartMillis(), clockProvider.epochMillis() - PausePolicy.GAP_MILLIS - 60 * MINUTE_MILLIS)
