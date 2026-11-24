package com.focusguard.feature.home

/** Every piece of text the Today screen shows. */
object Copy {
    const val TITLE = "Today"
    const val LOAD_FAILED = "Couldn't load usage data"
    const val PROTECTED = "Protected"
    const val CHECK_SETUP = "Check setup"
    const val OPEN_SETTINGS = "Open settings"
    const val APP_BLOCKING_OFF = "App blocking is off"
    const val ACCESSIBILITY_OFF = "Accessibility service is off"
    const val FIX = "Fix"

    object Summary {
        const val SCREEN_TIME = "Screen time"
        const val BLOCK_TODAY = "block today"
        const val BLOCKS_TODAY = "blocks today"
        const val LIMITS_REACHED = "limits reached"
        const val DAILY_AVERAGE = "daily average"

        fun reachedOf(
            reached: Int,
            total: Int,
        ) = "$reached of $total"

        fun underAverage(time: String) = "$time under avg"

        fun overAverage(time: String) = "$time over avg"
    }

    object Sections {
        const val DAILY_LIMITS = "Daily limits"
        const val MOST_USED = "Most used today"
        const val NO_USAGE = "No usage yet today"
        const val TOP_APPS = "Top apps this week"
        const val THIS_WEEK = "This week"
        const val LIMIT_REACHED = "Limit reached"

        fun left(time: String) = "$time left"

        fun average(time: String) = "avg $time"

        fun dayTotal(
            day: String,
            time: String,
        ) = "$day: $time"
    }
}
