package com.focusguard.core.system

/** Every piece of text this module shows: notifications, their channels and the feed toast. */
object Copy {
    object Cooldown {
        const val CHANNEL = "Cooldown"
        const val TURNING_OFF = "Cooldown is turning off"
        const val OFF = "Cooldown is off"
    }

    object Pause {
        const val CHANNEL = "Website pauses"

        fun paused(domain: String) = "$domain is paused"
    }

    object Watchdog {
        const val CHANNEL = "Blocking alerts"
        const val BLOCKING_OFF = "App blocking is off"
    }

    object Vpn {
        const val CHANNEL = "Website blocking"
        const val SESSION = "FocusGuard"
        const val RUNNING = "Website blocking is on"
    }

    object TimeLimit {
        const val CHANNEL = "Time limit warnings"

        fun minutesLeft(minutes: Int) = "$minutes min left today"
    }

    object ContentFilters {
        const val REELS = "Instagram Reels"
        const val SHORTS = "YouTube Shorts"
        const val TIKTOK = "TikTok"

        fun blocked(filter: String) = "$filter is blocked"
    }
}
