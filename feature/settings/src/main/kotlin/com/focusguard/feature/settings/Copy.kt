package com.focusguard.feature.settings

/** Every piece of text the Settings screen and its dialogs show. */
object Copy {
    const val TITLE = "Settings"
    const val PROTECTION = "Protection"
    const val SYSTEM = "System"
    const val ON = "On"
    const val OFF = "Off"
    const val TURN_ON = "Turn on"
    const val TURN_OFF = "Turn off"
    const val CANCEL = "Cancel"
    const val SET_UP = "Set up"
    const val MANAGE = "Manage"
    const val EDIT = "Edit"
    const val FIX = "Fix"
    const val COOLDOWN_ON = "Cooldown is on"

    object Summary {
        const val ALL_GRANTED = "All permissions granted"

        fun issues(count: Int) = "$count issues"
    }

    object Pin {
        const val ROW = "PIN lock"
        const val CHANGE = "Change PIN"
        const val TURN_OFF = "Turn off PIN"
        const val ENTER = "Enter PIN"
        const val NEW = "New PIN"
        const val NEW_HINT = "6 digits"
        const val CONFIRM = "Confirm PIN"
    }

    object Cooldown {
        const val ROW = "Cooldown"
        const val OFF_SUBTITLE = "24hr delay for changes to apply"
        const val CONFIRM_TITLE = "Turn on cooldown?"
        const val CONFIRM_BODY = "Locks the block list and pause length. Turning it off takes 24 hours."

        fun turnsOffIn(countdown: String) = "Turns off in $countdown"
    }

    object Bedtime {
        const val ROW = "Bedtime"
        const val NOT_SET = "Not set"
        const val TURN_OFF = "Turn off bedtime"
        const val DIALOG_SUBTITLE = "Blocks every app with a rule"
        const val STARTS = "Starts"
        const val ENDS = "Ends"
        const val NIGHTS = "Nights"
        const val SAVE = "Save bedtime"
        const val SAME_TIME = "Starts and ends at the same time"
        const val ONE_HOUR = "1 hour"

        fun hours(hours: Int) = "$hours hours"

        fun minutes(minutes: Int) = "$minutes min"

        fun hoursAndMinutes(
            hours: Int,
            minutes: Int,
        ) = "$hours h $minutes min"

        fun overnight(length: String) = "$length · overnight"

        fun window(
            start: String,
            end: String,
            days: String,
        ) = "$start – $end · $days"
    }

    object Pause {
        const val ROW = "Default pause length"
        const val LOCKED = "Locked by cooldown"
        const val DAILY_LIMIT = "2 pauses daily limit"

        fun minutes(minutes: Int) = "$minutes min"
    }

    const val BROWSER_SCAN = "Browser scan"

    object Health {
        const val ACCESSIBILITY = "Accessibility service"
        const val ACCESSIBILITY_ISSUE = "App blocking is off"
        const val VPN = "Website blocking (VPN)"
        const val VPN_ISSUE = "Website blocking (VPN) is off"
        const val VPN_ISSUE_BODY = "Optional"
        const val USAGE = "Usage access"
        const val USAGE_ISSUE = "Usage access is off"
        const val USAGE_ISSUE_BODY = "Needed for limits and reports"
        const val BATTERY = "Battery optimisation"
        const val BATTERY_ISSUE = "Battery optimisation is on"
        const val ALARMS = "Exact alarms"
        const val ALARMS_ISSUE = "Exact alarms are off"
        const val ALARMS_ISSUE_BODY = "Limits may block late"
        const val RUNNING = "Running"
        const val GRANTED = "Granted"
        const val NOT_GRANTED = "Not granted"
        const val UNRESTRICTED = "Unrestricted"
        const val RESTRICTED = "Restricted"
        const val ALLOWED = "Allowed"
        const val NOT_ALLOWED = "Not allowed"

        fun statusAndFix(
            status: String,
            fix: String,
        ) = "$status · $fix"
    }

    object Errors {
        const val COOLDOWN_ON_FAILED = "Couldn't turn on cooldown"
        const val CANCEL_FAILED = "Couldn't cancel switch-off"
        const val COOLDOWN_OFF_FAILED = "Couldn't start turning cooldown off"
        const val PAUSE_LENGTH_FAILED = "Couldn't change the pause length"
        const val BEDTIME_OFF_FAILED = "Couldn't turn off bedtime"
        const val SCAN_FAILED = "Couldn't turn on the browser scan"
        const val PIN_LENGTH = "Enter a 6-digit PIN"
        const val PIN_CHECK_FAILED = "Couldn't check PIN"
        const val PIN_OFF_FAILED = "Couldn't turn off the PIN"
        const val BEDTIME_SAVE_FAILED = "Couldn't save bedtime"
        const val PINS_DIFFER = "PINs didn't match"
        const val PIN_SAVE_FAILED = "Couldn't save the PIN"
        const val TIMES_MATCH = "Start and end can't match"
        const val BEDTIME_INVALID = "That bedtime isn't valid"
    }
}
