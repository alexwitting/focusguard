package com.focusguard.feature.block

/** Every piece of text the Block screen and its rule sheet show. */
object Copy {
    const val TITLE = "Block"
    const val PIN_PROTECTED = "PIN protected"
    const val ENTER_PIN = "Enter PIN"
    const val COOLDOWN_ON = "Cooldown is on"

    fun cooldownTurnsOff(countdown: String) = "Cooldown turns off in $countdown."

    object Tabs {
        const val APPS = "Apps"
        const val WEBSITES = "Websites"
        const val CONTENT = "Content"
    }

    object Apps {
        const val SEARCH = "Search apps"
        const val CLEAR_SEARCH = "Clear search"
        const val NO_APPS = "No apps found"
        const val ALL_APPS = "All apps"
        const val OTHER_APPS = "Other apps"
        const val EVERY_APP_HAS_RULE = "Every app has a rule"
        const val ADD_RULE = "Add rule"
        const val EDIT_RULE = "Edit rule"
        const val BLOCKED_ALL_DAY = "Blocked all day"
        const val NO_ALLOWED_HOURS = "No allowed hours"
        const val BADGE_ALWAYS = "Always"
        const val BADGE_LIMIT = "Limit"
        const val BADGE_HOURS = "Hours"

        fun noResults(query: String) = "No results for \"$query\""

        fun rules(count: Int) = "Rules · $count"

        fun usedToday(time: String) = "$time today"

        fun perDay(limit: String) = "$limit / day"

        fun limitReached(limit: String) = "Limit reached · $limit / day"

        fun perDayLeft(
            limit: String,
            left: String,
        ) = "$limit / day · $left left"

        fun allowed(
            start: String,
            end: String,
            days: String,
            more: Int,
        ) = "Allowed $start–$end · $days" + if (more > 0) " +$more" else ""
    }

    object RuleSheet {
        const val ALWAYS = "Always block"
        const val TIME_LIMIT = "Daily time limit"
        const val ALLOWED_HOURS = "Allowed hours"
        const val FROM = "From"
        const val UNTIL = "Until"
        const val TIMES_MATCH = "Start and end can't match"
        const val SAVE = "Save rule"
        const val REMOVE = "Remove rule"
        const val LESS_TIME = "Less time"
        const val MORE_TIME = "More time"
        const val PER_DAY = "per day"

        fun usedToday(time: String) = "$time used today"
    }

    object Websites {
        const val PLACEHOLDER = "e.g. instagram.com"
        const val INVALID_DOMAIN = "Not a valid domain"
        const val BLOCK = "Block"
        const val INCLUDE_SUBDOMAINS = "Include subdomains"
        const val INCLUDES_SUBDOMAINS = "Includes subdomains"
        const val THIS_DOMAIN_ONLY = "This domain only"
        const val SCAN_OFF = "Browser scan is off"
        const val TURN_ON = "Turn on"
        const val NO_WEBSITES = "No websites blocked"
        const val NONE_LEFT_TODAY = "No pauses left today"

        fun blockedSites(count: Int) = "Blocked sites · $count"

        fun paused(left: String) = "Paused · $left left"

        fun nextPauseAt(time: String) = "Next pause at $time"

        fun pause(domain: String) = "Pause $domain"

        fun remove(domain: String) = "Remove $domain"
    }

    object Content {
        const val REELS = "Instagram Reels"
        const val SHORTS = "YouTube Shorts"
        const val TIKTOK = "TikTok For You"
    }

    object Errors {
        const val LOAD_FAILED = "Couldn't load block list"
        const val SCAN_FAILED = "Couldn't turn on the browser scan"
        const val SAVE_FAILED = "Couldn't save the change"
        const val PIN_LENGTH = "Enter a 6-digit PIN"
        const val PIN_CHECK_FAILED = "Couldn't check PIN"

        fun pauseFailed(domain: String) = "Couldn't pause $domain"
    }
}
