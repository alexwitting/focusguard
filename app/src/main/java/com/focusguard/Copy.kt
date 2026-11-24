package com.focusguard

/** Every piece of text the app module shows: the navigation bar and the block screen. */
object Copy {
    object Nav {
        const val TODAY = "Today"
        const val BLOCK = "Block"
        const val SETTINGS = "Settings"
    }

    object Blocked {
        const val GO_HOME = "Go home"
        const val THIS_APP = "This app"
        const val LIMIT_RESETS = "Resets at midnight"
        const val OUTSIDE_HOURS = "Outside allowed hours"
        const val FEED_BLOCKED = "This feed is blocked"
        const val WEBSITE_BLOCKED = "This website is blocked"
        const val BEDTIME = "Bedtime"
        const val UNTIL_BEDTIME_ENDS = "Blocked until bedtime ends"

        fun limitReached(name: String) = "$name limit reached"

        fun isBlocked(name: String) = "$name is blocked"
    }
}
