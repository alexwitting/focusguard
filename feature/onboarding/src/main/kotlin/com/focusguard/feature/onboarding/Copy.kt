package com.focusguard.feature.onboarding

/** Every piece of text the first-run setup shows. */
object Copy {
    const val GRANTED = "Granted"
    const val ON_NEXT_SCREEN = "On the next screen"
    const val GET_STARTED = "Get started"
    const val START = "Start using FocusGuard"
    const val CONTINUE = "Continue"
    const val TRY_AGAIN = "Try again"
    const val OPEN_SETTINGS = "Open settings"
    const val SKIP = "Skip for now"
    const val CONTINUE_ANYWAY = "Continue anyway"
    const val FIND_IN_LIST = "Find FocusGuard in the list"
    const val OPTIONAL = "Optional"

    fun step(
        current: Int,
        total: Int,
    ) = "Step $current of $total"

    fun progress(
        current: Int,
        total: Int,
    ) = "$current of $total"

    object Restricted {
        const val TITLE = "Switch greyed out?"
        const val BODY =
            "Android restricts this for apps installed outside an app store. " +
                "In App info, tap ⋮ › Allow restricted settings, then try again."
        const val OPEN_APP_INFO = "Open app info"
    }

    object Welcome {
        const val TITLE = "Welcome to FocusGuard"
        const val BODY = "Blocks apps, websites and short-video feeds."
    }

    object Accessibility {
        const val TITLE = "Turn on the accessibility service"
        const val BODY = "Detects which app is open"
        const val PRIVACY = "Reads only the open app and the address bar"
        const val OPEN_INSTALLED_APPS = "Open \"Installed apps\" (or \"Downloaded apps\")"
        const val TAP_APP = "Tap FocusGuard"
        const val SWITCH_ON = "Turn the switch on, then tap Allow"
    }

    object Usage {
        const val TITLE = "Allow usage access"
        const val BODY = "Tracks time in each app for limits and reports"
        const val PRIVACY = "Stays on this phone"
        const val TURN_ON = "Turn on \"Permit usage access\""
        const val PRESS_BACK = "Press back to return here"
    }

    object Battery {
        const val TITLE = "Keep FocusGuard running"
        const val BODY = "Stops Android pausing FocusGuard"
        const val TAP_ALLOW = "Tap Allow in the dialog that appears"
        const val NO_DIALOG =
            "No dialog? Go to Settings › Battery › Battery optimisation, find " +
                "FocusGuard and choose \"Don't optimise\"."
    }

    object Vpn {
        const val TITLE = "Block websites"
        const val BODY = "A local VPN blocks lookups for listed sites. Other lookups go to Cloudflare DNS (1.1.1.1)."
        const val PRIVACY = "Only lookups pass through it, not traffic"
        const val TAP_OK = "Tap OK in the dialog that appears"
    }

    object Alarms {
        const val TITLE = "Allow exact alarms"
        const val BODY = "Blocks an app the moment its limit runs out"
        const val TURN_ON = "Turn on \"Allow setting alarms and reminders\""
    }

    object Done {
        const val TITLE = "All set"
        const val BODY = "Add rules in Block. Set a PIN or cooldown in Settings."
    }
}
