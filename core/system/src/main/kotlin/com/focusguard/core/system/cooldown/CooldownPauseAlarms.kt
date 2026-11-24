package com.focusguard.core.system.cooldown

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Wake-ups for the cooldown switch-off and the next pause ending. One alarm of each kind. */
@Singleton
class CooldownPauseAlarms
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        enum class Kind(
            val requestCode: Int,
        ) {
            COOLDOWN_OFF(4001),
            PAUSE_END(4002),
        }

        private val alarmManager get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        /** Sets [kind]'s alarm for [atMillis], replacing any earlier one of that kind. */
        fun set(
            kind: Kind,
            atMillis: Long,
        ) {
            val pi = pendingIntent(kind, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
            }
        }

        fun cancel(kind: Kind) {
            pendingIntent(kind, PendingIntent.FLAG_NO_CREATE)?.let(alarmManager::cancel)
        }

        private fun pendingIntent(
            kind: Kind,
            flags: Int,
        ): PendingIntent? =
            PendingIntent.getBroadcast(
                context,
                kind.requestCode,
                Intent(context, CooldownPauseReceiver::class.java).setAction(CooldownPauseReceiver.ACTION_ALARM),
                flags or PendingIntent.FLAG_IMMUTABLE,
            )
    }
