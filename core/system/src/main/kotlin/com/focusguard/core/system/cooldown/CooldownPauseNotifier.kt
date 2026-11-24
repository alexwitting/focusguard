package com.focusguard.core.system.cooldown

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.focusguard.core.domain.model.WebsitePause
import com.focusguard.core.system.Copy
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Notifications for cooldown switching off and for running website pauses. */
@Singleton
class CooldownPauseNotifier
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        private val nm get() = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        fun showSwitchOffCountdown(offAtMillis: Long) {
            ensureChannels()
            val notification =
                NotificationCompat
                    .Builder(context, CHANNEL_COOLDOWN)
                    .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
                    .setContentTitle(Copy.Cooldown.TURNING_OFF)
                    .setWhen(offAtMillis)
                    .setShowWhen(true)
                    .setUsesChronometer(true)
                    .setChronometerCountDown(true)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setContentIntent(openApp(OPEN_SETTINGS))
                    .build()
            nm.notify(TAG_SWITCH_OFF, ID, notification)
        }

        fun cancelSwitchOffCountdown() = nm.cancel(TAG_SWITCH_OFF, ID)

        fun showCooldownOff() {
            ensureChannels()
            val notification =
                NotificationCompat
                    .Builder(context, CHANNEL_COOLDOWN)
                    .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
                    .setContentTitle(Copy.Cooldown.OFF)
                    .setAutoCancel(true)
                    .setContentIntent(openApp(OPEN_SETTINGS))
                    .build()
            nm.notify(TAG_COOLDOWN_OFF, ID, notification)
        }

        /** Shows one notification per running pause and removes those for pauses that ended. */
        fun showPauses(active: List<WebsitePause>) {
            val activeTags = active.map { pauseTag(it.domain) }.toSet()
            nm.activeNotifications
                .filter { it.tag?.startsWith(TAG_PAUSE_PREFIX) == true && it.tag !in activeTags }
                .forEach { nm.cancel(it.tag, it.id) }
            if (active.isEmpty()) return
            ensureChannels()
            active.forEach { pause ->
                val notification =
                    NotificationCompat
                        .Builder(context, CHANNEL_PAUSE)
                        .setSmallIcon(android.R.drawable.ic_media_pause)
                        .setContentTitle(Copy.Pause.paused(pause.domain))
                        .setWhen(pause.endsAtMillis)
                        .setShowWhen(true)
                        .setUsesChronometer(true)
                        .setChronometerCountDown(true)
                        .setOngoing(true)
                        .setOnlyAlertOnce(true)
                        .build()
                nm.notify(pauseTag(pause.domain), ID, notification)
            }
        }

        private fun openApp(destination: String): PendingIntent? {
            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
            launch.putExtra(EXTRA_OPEN, destination).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            return PendingIntent.getActivity(context, destination.hashCode(), launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        private fun ensureChannels() {
            nm.createNotificationChannel(NotificationChannel(CHANNEL_COOLDOWN, Copy.Cooldown.CHANNEL, NotificationManager.IMPORTANCE_DEFAULT))
            nm.createNotificationChannel(NotificationChannel(CHANNEL_PAUSE, Copy.Pause.CHANNEL, NotificationManager.IMPORTANCE_LOW))
        }

        private fun pauseTag(domain: String) = TAG_PAUSE_PREFIX + domain

        companion object {
            /** Launch-intent extra naming the screen to open; [OPEN_SETTINGS] opens Settings. */
            const val EXTRA_OPEN = "com.focusguard.extra.OPEN"
            const val OPEN_SETTINGS = "settings"

            private const val CHANNEL_COOLDOWN = "focusguard_cooldown"
            private const val CHANNEL_PAUSE = "focusguard_pause"
            private const val TAG_SWITCH_OFF = "cooldown_switch_off"
            private const val TAG_COOLDOWN_OFF = "cooldown_off"
            private const val TAG_PAUSE_PREFIX = "pause:"
            private const val ID = 3001
        }
    }
