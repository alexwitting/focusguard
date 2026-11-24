package com.focusguard.core.system.cooldown

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Alarms, clock changes and restarts, all handed to the coordinator. */
@AndroidEntryPoint
class CooldownPauseReceiver : BroadcastReceiver() {
    @Inject lateinit var coordinator: CooldownPauseCoordinator

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                coordinator.handle(intent.action)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_ALARM = "com.focusguard.action.COOLDOWN_PAUSE_ALARM"
    }
}
