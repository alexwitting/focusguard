package com.focusguard.feature.block

import com.focusguard.core.domain.model.AppWithRule
import com.focusguard.core.domain.model.BlockingStrategy
import com.focusguard.core.domain.model.ContentFilter
import com.focusguard.core.domain.model.CooldownState
import com.focusguard.core.domain.model.PausePolicy
import com.focusguard.core.domain.model.PauseStatus
import com.focusguard.core.domain.model.WebBlockRule
import com.focusguard.core.domain.model.WebsitePause
import com.focusguard.core.ui.formatClockAt
import com.focusguard.core.ui.formatCountdown

data class BlockState(
    val selectedTab: BlockTab = BlockTab.APPS,
    val apps: List<AppWithRule> = emptyList(),
    val webRules: List<WebBlockRule> = emptyList(),
    val activeFilters: Set<ContentFilter> = emptySet(),
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val isPinEnabled: Boolean = false,
    val pinRequired: Boolean = false,
    val pinInput: String = "",
    val pinError: String? = null,
    val usageByPackage: Map<String, Int> = emptyMap(),
    /** The accessibility service's browser scan — the main way websites get blocked. */
    val browserScanEnabled: Boolean = false,
    // Optimistic until the first health reading, so the "not blocked" prompt can't flash on load.
    val vpnActive: Boolean = true,
    val cooldown: CooldownState = CooldownState(),
    val pauses: List<WebsitePause> = emptyList(),
    /** The time the screen was last updated, for cooldown and pause countdowns. */
    val nowMillis: Long = 0,
    val todayStartMillis: Long = 0,
) {
    /** While cooldown is on, the block list can't be changed. */
    val isLocked: Boolean get() = cooldown.isLockedAt(nowMillis)

    /** Explains the lock, with the switch-off countdown when one is running; null when unlocked. */
    val cooldownNote: String?
        get() {
            val offAt = cooldown.switchOffAtMillis
            return when {
                !isLocked -> null
                offAt != null -> Copy.cooldownTurnsOff(formatCountdown(offAt - nowMillis))
                else -> Copy.COOLDOWN_ON
            }
        }

    fun pauseStatus(domain: String): PauseStatus = PausePolicy.statusOf(domain, pauses, nowMillis, todayStartMillis)

    /** The pause line under a website, or null when it can be paused. */
    fun pauseLabel(domain: String): String? =
        when (val status = pauseStatus(domain)) {
            PauseStatus.Available -> null
            is PauseStatus.Active -> Copy.Websites.paused(formatCountdown(status.endsAtMillis - nowMillis))
            PauseStatus.NoneLeftToday -> Copy.Websites.NONE_LEFT_TODAY
            is PauseStatus.Waiting -> Copy.Websites.nextPauseAt(formatClockAt(status.availableAtMillis))
        }

    /** Websites are listed but neither the browser scan nor the VPN is on to block them. */
    val websitesUnprotected: Boolean
        get() = !isLoading && webRules.any { it.enabled } && !browserScanEnabled && !vpnActive

    val filteredApps: List<AppWithRule>
        get() =
            if (searchQuery.isBlank()) {
                apps
            } else {
                apps.filter { it.label.contains(searchQuery, ignoreCase = true) }
            }

    val blockedApps: List<AppWithRule>
        get() = apps.filter { it.rule != null }

    val unblockedApps: List<AppWithRule>
        get() = apps.filter { it.rule == null }
}

enum class BlockTab(
    val label: String,
) {
    APPS(Copy.Tabs.APPS),
    WEBSITES(Copy.Tabs.WEBSITES),
    CONTENT(Copy.Tabs.CONTENT),
}

sealed interface BlockIntent {
    data class SelectTab(
        val tab: BlockTab,
    ) : BlockIntent

    data class SearchQueryChanged(
        val query: String,
    ) : BlockIntent

    data class SetAppStrategy(
        val packageName: String,
        val label: String,
        val strategy: BlockingStrategy,
    ) : BlockIntent

    data class RemoveAppRule(
        val packageName: String,
    ) : BlockIntent

    data class AddWebRule(
        val domain: String,
        val blockSubdomains: Boolean,
    ) : BlockIntent

    data class RemoveWebRule(
        val domain: String,
    ) : BlockIntent

    data class ToggleContentFilter(
        val filter: ContentFilter,
        val enabled: Boolean,
    ) : BlockIntent

    data class PinInputChanged(
        val value: String,
    ) : BlockIntent

    data object SubmitPin : BlockIntent

    data object DismissPinDialog : BlockIntent

    /** Turns on the browser scan. Tightens blocking, so it needs no PIN. */
    data object EnableBrowserScan : BlockIntent

    data class PauseWebsite(
        val domain: String,
    ) : BlockIntent
}

sealed interface BlockEffect {
    data class ShowSnackbar(
        val message: String,
    ) : BlockEffect
}
