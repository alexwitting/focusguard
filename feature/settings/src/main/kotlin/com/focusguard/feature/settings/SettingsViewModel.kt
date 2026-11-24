package com.focusguard.feature.settings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusguard.core.domain.model.PermissionsHealth
import com.focusguard.core.domain.model.PinAttemptResult
import com.focusguard.core.domain.model.PinVerificationToken
import com.focusguard.core.domain.model.SystemHealth
import com.focusguard.core.domain.model.TimeWindow
import com.focusguard.core.domain.time.ClockProvider
import com.focusguard.core.domain.usecase.cooldown.CancelCooldownOffUseCase
import com.focusguard.core.domain.usecase.cooldown.GetCooldownStateUseCase
import com.focusguard.core.domain.usecase.cooldown.RequestCooldownOffUseCase
import com.focusguard.core.domain.usecase.cooldown.TurnOnCooldownUseCase
import com.focusguard.core.domain.usecase.pause.GetPauseLengthUseCase
import com.focusguard.core.domain.usecase.pause.SetPauseLengthUseCase
import com.focusguard.core.domain.usecase.pin.DisablePinUseCase
import com.focusguard.core.domain.usecase.pin.GetPinEnabledUseCase
import com.focusguard.core.domain.usecase.pin.SetPinUseCase
import com.focusguard.core.domain.usecase.pin.VerifyPinUseCase
import com.focusguard.core.domain.usecase.settings.EnableWebContentBlockingUseCase
import com.focusguard.core.domain.usecase.settings.GetBedtimeUseCase
import com.focusguard.core.domain.usecase.settings.GetSystemHealthUseCase
import com.focusguard.core.domain.usecase.settings.GetWebContentBlockingEnabledUseCase
import com.focusguard.core.domain.usecase.settings.SetBedtimeUseCase
import com.focusguard.core.ui.errorMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel
    @Inject
    constructor(
        private val getSystemHealth: GetSystemHealthUseCase,
        private val getBedtime: GetBedtimeUseCase,
        private val setBedtime: SetBedtimeUseCase,
        private val verifyPin: VerifyPinUseCase,
        private val setPin: SetPinUseCase,
        private val disablePin: DisablePinUseCase,
        private val getPinEnabled: GetPinEnabledUseCase,
        private val getWebContentBlockingEnabled: GetWebContentBlockingEnabledUseCase,
        private val enableWebContentBlocking: EnableWebContentBlockingUseCase,
        private val getCooldownState: GetCooldownStateUseCase,
        private val turnOnCooldown: TurnOnCooldownUseCase,
        private val requestCooldownOff: RequestCooldownOffUseCase,
        private val cancelCooldownOff: CancelCooldownOffUseCase,
        private val getPauseLength: GetPauseLengthUseCase,
        private val setPauseLength: SetPauseLengthUseCase,
        private val clockProvider: ClockProvider,
    ) : ViewModel() {
        private val _state = MutableStateFlow(SettingsState())
        val state: StateFlow<SettingsState> = _state.asStateFlow()

        private val _effects = MutableSharedFlow<SettingsEffect>()
        val effects: SharedFlow<SettingsEffect> = _effects.asSharedFlow()

        init {
            viewModelScope.launch {
                combine(getCooldownState(), getPauseLength(), clockTicker(), ::Triple)
                    .catch { e -> Log.e(TAG, "Failed to load cooldown", e) }
                    .collect { (cooldown, pauseLength, _) ->
                        _state.update {
                            it.copy(cooldown = cooldown, pauseLengthMinutes = pauseLength, nowMillis = clockProvider.epochMillis())
                        }
                    }
            }
            viewModelScope.launch {
                combine(
                    getSystemHealth.observeSystemHealth(),
                    getSystemHealth.observePermissionsHealth(),
                    getPinEnabled(),
                    getBedtime(),
                    getWebContentBlockingEnabled(),
                    ::SettingsScreenData,
                )
                    // Keeps the screen out of a dead, stale state if loading fails.
                    .catch { e ->
                        Log.e(TAG, "Failed to load settings", e)
                        _state.update { it.copy(isLoading = false) }
                    }.collect { data ->
                        _state.update {
                            it.copy(
                                systemHealth = data.health,
                                permissions = data.permissions,
                                isPinEnabled = data.pinEnabled,
                                bedtime = data.bedtime,
                                webContentBlockingEnabled = data.webContentBlockingEnabled,
                                isLoading = false,
                            )
                        }
                    }
            }
        }

        private data class SettingsScreenData(
            val health: SystemHealth,
            val permissions: PermissionsHealth,
            val pinEnabled: Boolean,
            val bedtime: TimeWindow?,
            val webContentBlockingEnabled: Boolean,
        )

        /**
         * Re-reads health now rather than waiting for the 30-second poll. [afterDelayMs] gives the
         * VPN service time to start or stop after a toggle.
         */
        fun forceRefresh(afterDelayMs: Long = 0) {
            viewModelScope.launch(Dispatchers.IO) {
                if (afterDelayMs > 0) delay(afterDelayMs)
                val health = getSystemHealth.checkSystemHealthNow()
                val permissions = getSystemHealth.checkPermissionsNow()
                _state.update { it.copy(systemHealth = health, permissions = permissions) }
            }
        }

        fun onIntent(intent: SettingsIntent) {
            when (intent) {
                SettingsIntent.RequestSetPin ->
                    _state.update { it.copy(pinStep = PinStep.EnterNew, pendingPinAction = PinAction.None, pinInput = "", pinError = null) }

                SettingsIntent.RequestChangePin ->
                    _state.update { it.copy(pinStep = PinStep.VerifyOld, pendingPinAction = PinAction.Change, pinInput = "", pinError = null) }

                SettingsIntent.RequestDisablePin ->
                    _state.update { it.copy(pinStep = PinStep.VerifyOld, pendingPinAction = PinAction.Disable, pinInput = "", pinError = null) }

                is SettingsIntent.PinInputChanged ->
                    _state.update { it.copy(pinInput = intent.value.take(6), pinError = null) }

                SettingsIntent.SubmitPin -> handleSubmitPin()

                SettingsIntent.DismissPinDialog -> {
                    newPinDraft = null
                    _state.update { it.copy(pinStep = PinStep.Hidden, pinInput = "", pinError = null, pendingToken = null) }
                }

                is SettingsIntent.Bedtime -> handleBedtimeIntent(intent)

                SettingsIntent.EnableWebContentBlocking -> handleEnableWebContentBlocking()

                is SettingsIntent.Cooldown -> handleCooldownIntent(intent)

                is SettingsIntent.SetPauseLength -> handleSetPauseLength(intent.minutes)
            }
        }

        private fun handleBedtimeIntent(intent: SettingsIntent.Bedtime) {
            when (intent) {
                SettingsIntent.ShowBedtimeDialog -> {
                    val existing = _state.value.bedtime
                    _state.update {
                        it.copy(
                            showBedtimeDialog = true,
                            bedtimeEdit =
                                if (existing != null) {
                                    BedtimeEdit(existing.startHour, existing.startMinute, existing.endHour, existing.endMinute, existing.days)
                                } else {
                                    BedtimeEdit()
                                },
                        )
                    }
                }

                SettingsIntent.DismissBedtimeDialog ->
                    _state.update { it.copy(showBedtimeDialog = false) }

                is SettingsIntent.BedtimeStartChanged ->
                    _state.update { it.copy(bedtimeEdit = it.bedtimeEdit.copy(startHour = intent.hour, startMinute = intent.minute)) }

                is SettingsIntent.BedtimeEndChanged ->
                    _state.update { it.copy(bedtimeEdit = it.bedtimeEdit.copy(endHour = intent.hour, endMinute = intent.minute)) }

                is SettingsIntent.BedtimeDayToggled -> {
                    val current = _state.value.bedtimeEdit.days
                    val updated = if (intent.day in current) current - intent.day else current + intent.day
                    if (updated.isNotEmpty()) {
                        _state.update { it.copy(bedtimeEdit = it.bedtimeEdit.copy(days = updated)) }
                    }
                }

                SettingsIntent.SaveBedtime -> handleSaveBedtime()

                SettingsIntent.ClearBedtime -> handleClearBedtime()
            }
        }

        private fun handleCooldownIntent(intent: SettingsIntent.Cooldown) {
            when (intent) {
                SettingsIntent.RequestCooldownOn -> _state.update { it.copy(showCooldownConfirm = true) }

                SettingsIntent.DismissCooldownConfirm -> _state.update { it.copy(showCooldownConfirm = false) }

                SettingsIntent.ConfirmCooldownOn -> {
                    _state.update { it.copy(showCooldownConfirm = false) }
                    viewModelScope.launch {
                        runCatching { turnOnCooldown() }.onFailure {
                            Log.e(TAG, "Failed to turn on cooldown", it)
                            emit(SettingsEffect.ShowSnackbar(Copy.Errors.COOLDOWN_ON_FAILED))
                        }
                    }
                }

                SettingsIntent.RequestCooldownOff -> handleRequestCooldownOff()

                SettingsIntent.CancelCooldownOff ->
                    viewModelScope.launch {
                        runCatching { cancelCooldownOff() }.onFailure {
                            Log.e(TAG, "Failed to cancel turning cooldown off", it)
                            emit(SettingsEffect.ShowSnackbar(Copy.Errors.CANCEL_FAILED))
                        }
                    }
            }
        }

        // Ticks now, then every 30 seconds, so the switch-off countdown stays current.
        private fun clockTicker(): Flow<Unit> =
            flow {
                while (true) {
                    delay(CLOCK_TICK_MS)
                    emit(Unit)
                }
            }.flowOn(Dispatchers.Default)
                .onStart { emit(Unit) }

        private fun isLockedNow(): Boolean = _state.value.cooldown.isLockedAt(clockProvider.epochMillis())

        private fun handleRequestCooldownOff() {
            if (_state.value.isPinEnabled) {
                _state.update {
                    it.copy(pinStep = PinStep.VerifyOld, pendingPinAction = PinAction.TurnOffCooldown, pinInput = "", pinError = null)
                }
                return
            }
            viewModelScope.launch {
                runCatching { requestCooldownOff(null) }.onFailure {
                    Log.e(TAG, "Failed to request turning cooldown off", it)
                    emit(SettingsEffect.ShowSnackbar(Copy.Errors.COOLDOWN_OFF_FAILED))
                }
            }
        }

        /** Pending pause length for a PIN-gated change; read back once the PIN checks out. */
        private var pendingPauseLength: Int? = null

        private fun handleSetPauseLength(minutes: Int) {
            if (isLockedNow()) {
                viewModelScope.launch { emit(SettingsEffect.ShowSnackbar(COOLDOWN_LOCKED)) }
                return
            }
            if (_state.value.isPinEnabled) {
                pendingPauseLength = minutes
                _state.update {
                    it.copy(pinStep = PinStep.VerifyOld, pendingPinAction = PinAction.SetPauseLength, pinInput = "", pinError = null)
                }
                return
            }
            viewModelScope.launch {
                runCatching { setPauseLength(minutes, null) }.onFailure {
                    Log.e(TAG, "Failed to change pause length", it)
                    emit(SettingsEffect.ShowSnackbar(Copy.Errors.PAUSE_LENGTH_FAILED))
                }
            }
        }

        /** The first entry of a new PIN, held only until it's re-typed on [PinStep.ConfirmNew]. */
        private var newPinDraft: String? = null

        // Ignores repeat submits while a PIN check runs, so one entry can't count twice.
        private var verifyingPin = false

        private fun handleClearBedtime() {
            if (_state.value.isPinEnabled) {
                _state.update {
                    it.copy(
                        pinStep = PinStep.VerifyOld,
                        pendingPinAction = PinAction.ClearBedtime,
                        pinInput = "",
                        pinError = null,
                    )
                }
            } else {
                viewModelScope.launch {
                    runCatching { setBedtime(null, null) }
                        .onFailure { emit(SettingsEffect.ShowSnackbar(Copy.Errors.BEDTIME_OFF_FAILED)) }
                }
            }
        }

        private fun handleEnableWebContentBlocking() {
            _state.update { it.copy(isEnablingWebContentBlocking = true) }
            viewModelScope.launch {
                runCatching { enableWebContentBlocking() }
                    .onFailure { emit(SettingsEffect.ShowSnackbar(Copy.Errors.SCAN_FAILED)) }
                _state.update { it.copy(isEnablingWebContentBlocking = false) }
            }
        }

        private fun handleSubmitPin() {
            val s = _state.value
            val pin = s.pinInput
            if (pin.length != 6) {
                _state.update { it.copy(pinError = Copy.Errors.PIN_LENGTH) }
                return
            }

            viewModelScope.launch {
                when (s.pinStep) {
                    PinStep.VerifyOld -> {
                        if (verifyingPin) return@launch
                        verifyingPin = true
                        val result =
                            runCatching { verifyPin(pin) }
                                .onFailure { e -> Log.e(TAG, "PIN check failed", e) }
                                .getOrNull()
                        verifyingPin = false
                        val token = (result as? PinAttemptResult.Success)?.token
                        if (result == null) {
                            _state.update { it.copy(pinError = Copy.Errors.PIN_CHECK_FAILED, pinInput = "") }
                        } else if (token == null) {
                            _state.update { it.copy(pinError = result.errorMessage(), pinInput = "") }
                        } else {
                            runPendingAction(s, token)
                        }
                    }

                    PinStep.EnterNew, PinStep.ConfirmNew -> handleNewPinEntry(s.pinStep, pin)

                    PinStep.Hidden -> Unit
                }
            }
        }

        /** Carries out the change the PIN prompt was opened for, now that [token] is in hand. */
        private suspend fun runPendingAction(
            s: SettingsState,
            token: PinVerificationToken,
        ) {
            when (s.pendingPinAction) {
                PinAction.Disable -> {
                    runCatching { disablePin(token) }
                        .onSuccess { _state.update { it.copy(pinStep = PinStep.Hidden, pinInput = "", pendingToken = null) } }
                        .onFailure { emit(SettingsEffect.ShowSnackbar(Copy.Errors.PIN_OFF_FAILED)) }
                }
                PinAction.Change ->
                    _state.update { it.copy(pinStep = PinStep.EnterNew, pinInput = "", pinError = null, pendingToken = token) }
                PinAction.None ->
                    _state.update { it.copy(pinStep = PinStep.Hidden) }
                PinAction.SaveBedtime -> {
                    val edit = s.bedtimeEdit
                    runCatching {
                        val window = TimeWindow(edit.startHour, edit.startMinute, edit.endHour, edit.endMinute, edit.days)
                        setBedtime(window, token)
                    }.onSuccess { _state.update { it.copy(pinStep = PinStep.Hidden, pinInput = "", pendingToken = null, showBedtimeDialog = false) } }
                        .onFailure { emit(SettingsEffect.ShowSnackbar(Copy.Errors.BEDTIME_SAVE_FAILED)) }
                }
                PinAction.TurnOffCooldown -> {
                    runCatching { requestCooldownOff(token) }
                        .onSuccess { _state.update { it.copy(pinStep = PinStep.Hidden, pinInput = "", pendingToken = null) } }
                        .onFailure { emit(SettingsEffect.ShowSnackbar(Copy.Errors.COOLDOWN_OFF_FAILED)) }
                }
                PinAction.SetPauseLength -> {
                    val minutes = pendingPauseLength ?: s.pauseLengthMinutes
                    pendingPauseLength = null
                    runCatching { setPauseLength(minutes, token) }
                        .onSuccess { _state.update { it.copy(pinStep = PinStep.Hidden, pinInput = "", pendingToken = null) } }
                        .onFailure { emit(SettingsEffect.ShowSnackbar(Copy.Errors.PAUSE_LENGTH_FAILED)) }
                }
                PinAction.ClearBedtime -> {
                    runCatching { setBedtime(null, token) }
                        .onSuccess { _state.update { it.copy(pinStep = PinStep.Hidden, pinInput = "", pendingToken = null) } }
                        .onFailure { emit(SettingsEffect.ShowSnackbar(Copy.Errors.BEDTIME_OFF_FAILED)) }
                }
            }
        }

        /** First entry of a new PIN, then its confirmation; only a matching pair is saved. */
        private suspend fun handleNewPinEntry(
            step: PinStep,
            pin: String,
        ) {
            if (step == PinStep.EnterNew) {
                newPinDraft = pin
                _state.update { it.copy(pinStep = PinStep.ConfirmNew, pinInput = "", pinError = null) }
                return
            }
            val draft = newPinDraft
            newPinDraft = null
            if (pin != draft) {
                _state.update { it.copy(pinStep = PinStep.EnterNew, pinInput = "", pinError = Copy.Errors.PINS_DIFFER) }
                return
            }
            runCatching { setPin(pin) }
                .onSuccess { _state.update { it.copy(pinStep = PinStep.Hidden, pinInput = "", pendingToken = null) } }
                .onFailure {
                    _state.update { it.copy(pinStep = PinStep.EnterNew, pinInput = "") }
                    emit(SettingsEffect.ShowSnackbar(Copy.Errors.PIN_SAVE_FAILED))
                }
        }

        private fun handleSaveBedtime() {
            val edit = _state.value.bedtimeEdit
            if (edit.startHour == edit.endHour && edit.startMinute == edit.endMinute) {
                viewModelScope.launch { emit(SettingsEffect.ShowSnackbar(Copy.Errors.TIMES_MATCH)) }
                return
            }
            runCatching {
                TimeWindow(edit.startHour, edit.startMinute, edit.endHour, edit.endMinute, edit.days)
            }.onFailure {
                viewModelScope.launch { emit(SettingsEffect.ShowSnackbar(Copy.Errors.BEDTIME_INVALID)) }
                return
            }
            // With a PIN set, the save happens in handleSubmitPin once the PIN is verified.
            if (_state.value.isPinEnabled) {
                _state.update {
                    it.copy(
                        pinStep = PinStep.VerifyOld,
                        pendingPinAction = PinAction.SaveBedtime,
                        pinInput = "",
                        pinError = null,
                    )
                }
                return
            }
            viewModelScope.launch {
                val window = TimeWindow(edit.startHour, edit.startMinute, edit.endHour, edit.endMinute, edit.days)
                runCatching { setBedtime(window, null) }
                    .onSuccess { _state.update { it.copy(showBedtimeDialog = false) } }
                    .onFailure { emit(SettingsEffect.ShowSnackbar(Copy.Errors.BEDTIME_SAVE_FAILED)) }
            }
        }

        private suspend fun emit(effect: SettingsEffect) = _effects.emit(effect)

        private companion object {
            const val TAG = "SettingsViewModel"
            const val CLOCK_TICK_MS = 30_000L
            const val COOLDOWN_LOCKED = Copy.COOLDOWN_ON
        }
    }
