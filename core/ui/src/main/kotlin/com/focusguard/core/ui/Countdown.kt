package com.focusguard.core.ui

import java.time.Instant
import java.time.ZoneId

private const val MINUTE_MILLIS = 60_000L
private const val HOUR_MILLIS = 60 * MINUTE_MILLIS

/** Time left, rounded up: "18 h" from an hour up, otherwise "45 min" (never "0 min"). */
fun formatCountdown(millis: Long): String =
    if (millis >= HOUR_MILLIS) {
        "${(millis + HOUR_MILLIS - 1) / HOUR_MILLIS} h"
    } else {
        "${maxOf(1, (millis + MINUTE_MILLIS - 1) / MINUTE_MILLIS)} min"
    }

/** The device-local clock time of [epochMillis], e.g. "16:40". */
fun formatClockAt(epochMillis: Long): String {
    val time = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalTime()
    return formatClock(time.hour, time.minute)
}
