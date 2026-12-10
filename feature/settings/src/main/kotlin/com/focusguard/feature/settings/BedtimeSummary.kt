package com.focusguard.feature.settings

/** "9 hours · overnight", "1 h 30 min". */
internal fun bedtimeSummary(edit: BedtimeEdit): String {
    val start = edit.startHour * MINUTES_PER_HOUR + edit.startMinute
    val end = edit.endHour * MINUTES_PER_HOUR + edit.endMinute
    val minutes = (end - start + MINUTES_PER_DAY) % MINUTES_PER_DAY
    val hours = minutes / MINUTES_PER_HOUR
    val rest = minutes % MINUTES_PER_HOUR
    val length =
        when {
            minutes == 0 -> Copy.Bedtime.SAME_TIME
            rest == 0 -> if (hours == 1) Copy.Bedtime.ONE_HOUR else Copy.Bedtime.hours(hours)
            hours == 0 -> Copy.Bedtime.minutes(rest)
            else -> Copy.Bedtime.hoursAndMinutes(hours, rest)
        }
    if (minutes == 0) return length
    return if (end <= start) Copy.Bedtime.overnight(length) else length
}

private const val MINUTES_PER_HOUR = 60
private const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR
