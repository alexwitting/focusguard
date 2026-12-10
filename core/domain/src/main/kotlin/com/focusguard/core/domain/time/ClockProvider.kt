package com.focusguard.core.domain.time

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * The current date and time for business logic. Use this instead of `LocalDate.now()`,
 * `LocalDateTime.now()` or `System.currentTimeMillis()` so tests can control time.
 */
interface ClockProvider {
    fun today(): LocalDate

    fun now(): LocalDateTime

    fun epochMillis(): Long
}

/** Epoch millis at the start of [ClockProvider.today], in the device's time zone. */
fun ClockProvider.todayStartMillis(): Long = today().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
