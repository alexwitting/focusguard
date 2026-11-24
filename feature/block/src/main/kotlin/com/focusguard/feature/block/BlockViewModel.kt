package com.focusguard.feature.block

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusguard.core.domain.model.AppBlockRule
import com.focusguard.core.domain.model.AppWithRule
import com.focusguard.core.domain.model.ContentFilter
import com.focusguard.core.domain.model.PinAttemptResult
import com.focusguard.core.domain.model.PinVerificationToken
import com.focusguard.core.domain.model.WebBlockRule
import com.focusguard.core.domain.model.WebDomain
import com.focusguard.core.domain.time.ClockProvider
import com.focusguard.core.domain.time.todayStartMillis
import com.focusguard.core.domain.usecase.block.DeleteAppBlockRuleUseCase
import com.focusguard.core.domain.usecase.block.DeleteWebBlockRuleUseCase
import com.focusguard.core.domain.usecase.block.GetAllAppsWithRulesUseCase
import com.focusguard.core.domain.usecase.block.GetContentFiltersUseCase
import com.focusguard.core.domain.usecase.block.GetWebBlockRulesUseCase
import com.focusguard.core.domain.usecase.block.SetContentFilterUseCase
import com.focusguard.core.domain.usecase.block.UpsertAppBlockRuleUseCase
import com.focusguard.core.domain.usecase.block.UpsertWebBlockRuleUseCase
import com.focusguard.core.domain.usecase.cooldown.GetCooldownStateUseCase
import com.focusguard.core.domain.usecase.pause.GetWebsitePausesUseCase
import com.focusguard.core.domain.usecase.pause.StartWebsitePauseUseCase
import com.focusguard.core.domain.usecase.pin.GetPinEnabledUseCase
import com.focusguard.core.domain.usecase.pin.VerifyPinUseCase
import com.focusguard.core.domain.usecase.settings.EnableWebContentBlockingUseCase
import com.focusguard.core.domain.usecase.settings.GetSystemHealthUseCase
import com.focusguard.core.domain.usecase.settings.GetWebContentBlockingEnabledUseCase
import com.focusguard.core.domain.usecase.usage.GetDailyUsageUseCase
import com.focusguard.core.ui.errorMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BlockViewModel
    @Inject
    constructor(
        private val getAllAppsWithRules: GetAllAppsWithRulesUseCase,
        private val getWebBlockRules: GetWebBlockRulesUseCase,
        private val getContentFilters: GetContentFiltersUseCase,
        private val upsertAppBlockRule: UpsertAppBlockRuleUseCase,
        private val deleteAppBlockRule: DeleteAppBlockRuleUseCase,
        private val upsertWebBlockRule: UpsertWebBlockRuleUseCase,
        private val deleteWebBlockRule: DeleteWebBlockRuleUseCase,
        private val setContentFilter: SetContentFilterUseCase,
        private val verifyPin: VerifyPinUseCase,
        private val getPinEnabled: GetPinEnabledUseCase,
        private val getDailyUsage: GetDailyUsageUseCase,
        private val clockProvider: ClockProvider,
        private val getWebContentBlockingEnabled: GetWebContentBlockingEnabledUseCase,
        private val enableWebContentBlocking: EnableWebContentBlockingUseCase,
        private val getSystemHealth: GetSystemHealthUseCase,
        private val getCooldownState: GetCooldownStateUseCase,
        private val getWebsitePauses: GetWebsitePausesUseCase,
        private val startWebsitePause: StartWebsitePauseUseCase,
    ) : ViewModel() {
        private val _state = MutableStateFlow(BlockState())
        val state: StateFlow<BlockState> = _state.asStateFlow()

        private val _effects = MutableSharedFlow<BlockEffect>()
        val effects: SharedFlow<BlockEffect> = _effects.asSharedFlow()

        // Stored lambda to execute after PIN is verified. Not in state (can't serialize a lambda).
        private var pendingOp: (suspend (PinVerificationToken?) -> Unit)? = null

        // Ignores repeat submits while a PIN check runs, so one entry can't count twice.
        private var verifyingPin = false

        init {
            viewModelScope.launch {
                dateTicker()
                    .flatMapLatest { date -> getDailyUsage(date) }
                    .catch { e -> Log.e(TAG, "Failed to load today's usage", e) }
                    .collect { usage ->
                        _state.update {
                            it.copy(usageByPackage = usage.associate { s -> s.packageName to s.totalMinutes })
                        }
                    }
            }
            viewModelScope.launch {
                combine(
                    getAllAppsWithRules(),
                    getWebBlockRules(),
                    getContentFilters(),
                    getPinEnabled(),
                    getWebContentBlockingEnabled(),
                    ::BlockScreenData,
                ).catch { e ->
                    // Ends the spinner and reports the error instead of leaving the flow dead.
                    Log.e(TAG, "Failed to load block list", e)
                    _state.update { it.copy(isLoading = false) }
                    _effects.emit(BlockEffect.ShowSnackbar(Copy.Errors.LOAD_FAILED))
                }.collect { data ->
                    _state.update {
                        it.copy(
                            apps = data.apps,
                            webRules = data.webRules,
                            activeFilters = data.filters,
                            isPinEnabled = data.pinEnabled,
                            browserScanEnabled = data.browserScanEnabled,
                            isLoading = false,
                        )
                    }
                }
            }
        }

        init {
            viewModelScope.launch {
                combine(getCooldownState(), getWebsitePauses(), clockTicker(), ::Triple)
                    .catch { e -> Log.e(TAG, "Failed to load cooldown and pauses", e) }
                    .collect { (cooldown, pauses, _) ->
                        _state.update {
                            it.copy(
                                cooldown = cooldown,
                                pauses = pauses,
                                nowMillis = clockProvider.epochMillis(),
                                todayStartMillis = clockProvider.todayStartMillis(),
                            )
                        }
                    }
            }
            viewModelScope.launch {
                getSystemHealth
                    .observeSystemHealth()
                    .catch { e -> Log.e(TAG, "observeSystemHealth failed", e) }
                    .collect { health -> _state.update { it.copy(vpnActive = health.vpnServiceActive) } }
            }
        }

        private data class BlockScreenData(
            val apps: List<AppWithRule>,
            val webRules: List<WebBlockRule>,
            val filters: Set<ContentFilter>,
            val pinEnabled: Boolean,
            val browserScanEnabled: Boolean,
        )

        // Re-checks the date every minute so a screen left open past midnight moves to the new
        // day. Runs on Dispatchers.Default so delay() uses real time even in tests, where
        // Dispatchers.Main is a test dispatcher.
        private fun dateTicker(): Flow<LocalDate> =
            flow {
                while (true) {
                    emit(clockProvider.today())
                    delay(DATE_CHECK_INTERVAL_MS)
                }
            }.flowOn(Dispatchers.Default)
                .distinctUntilChanged()

        // Ticks now, then every 30 seconds, so countdowns and lock state stay current.
        private fun clockTicker(): Flow<Unit> =
            flow {
                while (true) {
                    delay(CLOCK_TICK_MS)
                    emit(Unit)
                }
            }.flowOn(Dispatchers.Default)
                .onStart { emit(Unit) }

        fun onIntent(intent: BlockIntent) {
            when (intent) {
                is BlockIntent.SelectTab -> _state.update { it.copy(selectedTab = intent.tab) }
                is BlockIntent.SearchQueryChanged -> _state.update { it.copy(searchQuery = intent.query) }
                is BlockIntent.SetAppStrategy ->
                    withPin { token ->
                        upsertAppBlockRule(
                            AppBlockRule(packageName = intent.packageName, label = intent.label, strategy = intent.strategy),
                            token = token,
                        )
                    }
                is BlockIntent.RemoveAppRule ->
                    withPin { token ->
                        deleteAppBlockRule(intent.packageName, token = token)
                    }
                is BlockIntent.AddWebRule -> addWeb(intent.domain, intent.blockSubdomains)
                is BlockIntent.RemoveWebRule ->
                    withPin { token ->
                        deleteWebBlockRule(intent.domain, token = token)
                    }
                is BlockIntent.ToggleContentFilter ->
                    withPin { token ->
                        setContentFilter(intent.filter, intent.enabled, token = token)
                    }
                is BlockIntent.PinInputChanged ->
                    _state.update { it.copy(pinInput = intent.value.take(6), pinError = null) }
                is BlockIntent.SubmitPin -> handleSubmitPin()
                BlockIntent.EnableBrowserScan ->
                    viewModelScope.launch {
                        runCatching { enableWebContentBlocking() }.onFailure { e ->
                            Log.e(TAG, "Failed to enable browser scan", e)
                            _effects.emit(BlockEffect.ShowSnackbar(Copy.Errors.SCAN_FAILED))
                        }
                    }
                is BlockIntent.PauseWebsite ->
                    viewModelScope.launch {
                        runCatching { startWebsitePause(intent.domain) }.onFailure { e ->
                            Log.e(TAG, "Failed to pause ${intent.domain}", e)
                            _effects.emit(BlockEffect.ShowSnackbar(Copy.Errors.pauseFailed(intent.domain)))
                        }
                    }
                is BlockIntent.DismissPinDialog -> {
                    pendingOp = null
                    _state.update { it.copy(pinRequired = false, pinInput = "", pinError = null) }
                }
            }
        }

        private fun addWeb(
            domain: String,
            blockSubdomains: Boolean,
        ) {
            val cleaned = WebDomain.normalize(domain)
            if (cleaned == null) {
                viewModelScope.launch {
                    _effects.emit(BlockEffect.ShowSnackbar(Copy.Websites.INVALID_DOMAIN))
                }
                return
            }
            withPin { token ->
                upsertWebBlockRule(
                    WebBlockRule(domain = cleaned, blockSubdomains = blockSubdomains),
                    token = token,
                )
            }
        }

        private fun withPin(op: suspend (PinVerificationToken?) -> Unit) {
            if (_state.value.copy(nowMillis = clockProvider.epochMillis()).isLocked) {
                viewModelScope.launch { _effects.emit(BlockEffect.ShowSnackbar(COOLDOWN_LOCKED)) }
                return
            }
            if (!_state.value.isPinEnabled) {
                viewModelScope.launch {
                    runCatching { op(null) }.onFailure { e ->
                        Log.e(TAG, "Operation failed", e)
                        _effects.emit(BlockEffect.ShowSnackbar(Copy.Errors.SAVE_FAILED))
                    }
                }
            } else {
                pendingOp = op
                _state.update { it.copy(pinRequired = true, pinInput = "", pinError = null) }
            }
        }

        private fun handleSubmitPin() {
            val pin = _state.value.pinInput
            if (pin.length != 6) {
                _state.update { it.copy(pinError = Copy.Errors.PIN_LENGTH) }
                return
            }
            if (verifyingPin) return
            verifyingPin = true
            viewModelScope.launch {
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
                    val op = pendingOp
                    pendingOp = null
                    _state.update { it.copy(pinRequired = false, pinInput = "", pinError = null) }
                    if (op != null) {
                        runCatching { op(token) }.onFailure { e ->
                            Log.e(TAG, "Operation failed after PIN", e)
                            _effects.emit(BlockEffect.ShowSnackbar(Copy.Errors.SAVE_FAILED))
                        }
                    }
                }
            }
        }

        private companion object {
            const val TAG = "BlockViewModel"
            const val DATE_CHECK_INTERVAL_MS = 60_000L
            const val CLOCK_TICK_MS = 30_000L
            const val COOLDOWN_LOCKED = Copy.COOLDOWN_ON
        }
    }
