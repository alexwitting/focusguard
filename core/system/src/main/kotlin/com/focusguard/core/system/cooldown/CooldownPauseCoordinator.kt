package com.focusguard.core.system.cooldown

import android.content.Intent
import android.util.Log
import com.focusguard.core.domain.time.ClockProvider
import com.focusguard.core.domain.usecase.cooldown.CompleteCooldownOffUseCase
import com.focusguard.core.domain.usecase.cooldown.GetCooldownStateUseCase
import com.focusguard.core.domain.usecase.cooldown.RestartCooldownWaitUseCase
import com.focusguard.core.domain.usecase.pause.GetWebsitePausesUseCase
import com.focusguard.core.system.cooldown.CooldownPauseAlarms.Kind
import com.focusguard.core.system.service.FocusGuardAccessibilityService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps alarms and notifications in step with cooldown and pauses: completes a due switch-off,
 * arms the alarms for the next switch-off and pause end, and shows the countdowns.
 */
@Singleton
class CooldownPauseCoordinator
    @Inject
    constructor(
        private val getCooldown: GetCooldownStateUseCase,
        private val completeCooldownOff: CompleteCooldownOffUseCase,
        private val restartCooldownWait: RestartCooldownWaitUseCase,
        private val getPauses: GetWebsitePausesUseCase,
        private val clock: ClockProvider,
        private val alarms: CooldownPauseAlarms,
        private val notifier: CooldownPauseNotifier,
        private val clockJumps: ClockJumpDetector,
    ) {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        private val mutex = Mutex()

        /** Starts following cooldown and pause changes. Called once when the app process starts. */
        fun start() {
            clockJumps.recordIfMissing()
            scope.launch {
                combine(getCooldown(), getPauses()) { _, _ -> }
                    .catch { Log.e(TAG, "Following cooldown and pauses failed", it) }
                    .collect { refresh() }
            }
        }

        /** Brings alarms and notifications up to date. [recheckBrowser] re-scans an open browser. */
        suspend fun refresh(recheckBrowser: Boolean = false) =
            mutex.withLock {
                if (completeCooldownOff()) notifier.showCooldownOff()

                val cooldown = getCooldown().first()
                val offAt = cooldown.switchOffAtMillis
                if (cooldown.isSwitchingOff && offAt != null) {
                    alarms.set(Kind.COOLDOWN_OFF, offAt)
                    notifier.showSwitchOffCountdown(offAt)
                } else {
                    alarms.cancel(Kind.COOLDOWN_OFF)
                    notifier.cancelSwitchOffCountdown()
                }

                val now = clock.epochMillis()
                val active = getPauses().first().filter { it.isActiveAt(now) }
                notifier.showPauses(active)
                val nextEnd = active.minOfOrNull { it.endsAtMillis }
                if (nextEnd != null) alarms.set(Kind.PAUSE_END, nextEnd) else alarms.cancel(Kind.PAUSE_END)

                if (recheckBrowser) FocusGuardAccessibilityService.instance?.recheckBrowser()
            }

        /** Handles a broadcast [action] for [CooldownPauseReceiver]. */
        suspend fun handle(action: String?) {
            when (action) {
                CooldownPauseReceiver.ACTION_ALARM -> refresh(recheckBrowser = true)
                Intent.ACTION_TIME_CHANGED -> onClockChanged()
                Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> onRestart()
            }
        }

        /** After the phone's clock changes: a forward jump restarts a pending switch-off's wait. */
        suspend fun onClockChanged() {
            if (clockJumps.jumpedForward()) restartCooldownWait()
            clockJumps.record()
            refresh()
        }

        /** After a restart or app update, when alarms are cleared. */
        suspend fun onRestart() {
            clockJumps.record()
            refresh(recheckBrowser = true)
        }

        private companion object {
            const val TAG = "CooldownPause"
        }
    }
