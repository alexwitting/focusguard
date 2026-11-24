package com.focusguard.feature.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.GppGood
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusguard.core.domain.model.PausePolicy
import com.focusguard.core.ui.FocusCard
import com.focusguard.core.ui.ListRow
import com.focusguard.core.ui.RowDivider
import com.focusguard.core.ui.ScreenGutter
import com.focusguard.core.ui.ScreenTitle
import com.focusguard.core.ui.SectionLabel
import com.focusguard.core.ui.describeDays
import com.focusguard.core.ui.formatClock

/** One row of the System section, with the action that fixes it when it isn't healthy. */
private data class HealthItem(
    val label: String,
    val ok: Boolean,
    val okText: String,
    val badText: String,
    val fixLabel: String,
    val issueTitle: String,
    val onFix: () -> Unit,
    val issueBody: String? = null,
    /** Optional extras (the VPN) show as neutral when off and never count as a problem. */
    val optional: Boolean = false,
)

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    val viewModel: SettingsViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarState = remember { SnackbarHostState() }
    val context = LocalContext.current

    // Re-check health whenever the user returns from system settings.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.forceRefresh()
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is SettingsEffect.ShowSnackbar -> snackbarState.showSnackbar(effect.message)
            }
        }
    }

    val vpnLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.StartActivityForResult(),
        ) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                startVpnService(context)
                viewModel.forceRefresh(afterDelayMs = VPN_TOGGLE_REFRESH_DELAY_MS)
            }
        }

    val health =
        buildList {
            add(
                HealthItem(
                    label = Copy.Health.ACCESSIBILITY,
                    ok = state.systemHealth.accessibilityServiceActive,
                    okText = Copy.Health.RUNNING,
                    badText = Copy.OFF,
                    fixLabel = Copy.TURN_ON,
                    issueTitle = Copy.Health.ACCESSIBILITY_ISSUE,
                    onFix = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                ),
            )
            add(
                HealthItem(
                    label = Copy.Health.VPN,
                    ok = state.systemHealth.vpnServiceActive,
                    okText = Copy.Health.RUNNING,
                    badText = Copy.OFF,
                    fixLabel = Copy.TURN_ON,
                    issueTitle = Copy.Health.VPN_ISSUE,
                    issueBody = Copy.Health.VPN_ISSUE_BODY,
                    optional = true,
                    onFix = {
                        val consent = VpnService.prepare(context)
                        if (consent != null) {
                            vpnLauncher.launch(consent)
                        } else {
                            startVpnService(context)
                            viewModel.forceRefresh(afterDelayMs = VPN_TOGGLE_REFRESH_DELAY_MS)
                        }
                    },
                ),
            )
            add(
                HealthItem(
                    label = Copy.Health.USAGE,
                    ok = state.permissions.usageStatsGranted,
                    okText = Copy.Health.GRANTED,
                    badText = Copy.Health.NOT_GRANTED,
                    fixLabel = Copy.FIX,
                    issueTitle = Copy.Health.USAGE_ISSUE,
                    issueBody = Copy.Health.USAGE_ISSUE_BODY,
                    onFix = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                ),
            )
            add(
                HealthItem(
                    label = Copy.Health.BATTERY,
                    ok = state.permissions.batteryOptimizationIgnored,
                    okText = Copy.Health.UNRESTRICTED,
                    badText = Copy.Health.RESTRICTED,
                    fixLabel = Copy.FIX,
                    issueTitle = Copy.Health.BATTERY_ISSUE,
                    onFix = {
                        context.startActivity(
                            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = "package:${context.packageName}".toUri()
                            },
                        )
                    },
                ),
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(
                    HealthItem(
                        label = Copy.Health.ALARMS,
                        ok = state.permissions.exactAlarmAllowed,
                        okText = Copy.Health.ALLOWED,
                        badText = Copy.Health.NOT_ALLOWED,
                        fixLabel = Copy.FIX,
                        issueTitle = Copy.Health.ALARMS_ISSUE,
                        issueBody = Copy.Health.ALARMS_ISSUE_BODY,
                        onFix = { context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)) },
                    ),
                )
            }
        }

    Box(modifier = modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = ScreenGutter, end = ScreenGutter, top = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item { ScreenTitle(title = Copy.TITLE) }

            // Every flag reads false until the first load; don't show the summary before then.
            if (!state.isLoading) {
                item { StatusSummary(issues = health.filterNot { it.ok || it.optional }) }
            }

            item {
                Section(Copy.PROTECTION) {
                    PinRow(
                        enabled = state.isPinEnabled,
                        onSetUp = { viewModel.onIntent(SettingsIntent.RequestSetPin) },
                        onChange = { viewModel.onIntent(SettingsIntent.RequestChangePin) },
                        onDisable = { viewModel.onIntent(SettingsIntent.RequestDisablePin) },
                    )
                    RowDivider()
                    CooldownRow(state = state, onIntent = viewModel::onIntent)
                    RowDivider()
                    val bedtime = state.bedtime
                    ManageRow(
                        icon = Icons.Outlined.Bedtime,
                        title = Copy.Bedtime.ROW,
                        subtitle =
                            bedtime?.let {
                                Copy.Bedtime.window(
                                    formatClock(it.startHour, it.startMinute),
                                    formatClock(it.endHour, it.endMinute),
                                    describeDays(it.days),
                                )
                            } ?: Copy.Bedtime.NOT_SET,
                        configured = bedtime != null,
                        setUpLabel = Copy.SET_UP,
                        menu =
                            listOf(
                                Copy.EDIT to { viewModel.onIntent(SettingsIntent.ShowBedtimeDialog) },
                                Copy.Bedtime.TURN_OFF to { viewModel.onIntent(SettingsIntent.ClearBedtime) },
                            ),
                        onSetUp = { viewModel.onIntent(SettingsIntent.ShowBedtimeDialog) },
                    )
                    RowDivider()
                    PauseLengthRow(state = state, onIntent = viewModel::onIntent)
                    RowDivider()
                    ListRow(
                        title = Copy.BROWSER_SCAN,
                        leading = { RowIcon(Icons.Outlined.TravelExplore) },
                        trailing = {
                            when {
                                state.isEnablingWebContentBlocking ->
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                state.webContentBlockingEnabled ->
                                    Text(Copy.ON, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                                else ->
                                    OutlinedButton(onClick = { viewModel.onIntent(SettingsIntent.EnableWebContentBlocking) }) {
                                        Text(Copy.TURN_ON)
                                    }
                            }
                        },
                    )
                }
            }

            item {
                Section(Copy.SYSTEM) {
                    health.forEachIndexed { index, item ->
                        if (index > 0) RowDivider()
                        HealthRow(item)
                    }
                }
            }
        }
        SnackbarHost(snackbarState, modifier = Modifier.align(Alignment.BottomCenter))
    }

    if (state.pinStep != PinStep.Hidden) {
        PinDialog(state = state, onIntent = viewModel::onIntent)
    }

    if (state.showBedtimeDialog) {
        BedtimeDialog(state = state, onIntent = viewModel::onIntent)
    }

    if (state.showCooldownConfirm) {
        AlertDialog(
            onDismissRequest = { viewModel.onIntent(SettingsIntent.DismissCooldownConfirm) },
            title = { Text(Copy.Cooldown.CONFIRM_TITLE) },
            text = {
                Text(Copy.Cooldown.CONFIRM_BODY)
            },
            confirmButton = {
                TextButton(onClick = { viewModel.onIntent(SettingsIntent.ConfirmCooldownOn) }) { Text(Copy.TURN_ON) }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onIntent(SettingsIntent.DismissCooldownConfirm) }) { Text(Copy.CANCEL) }
            },
        )
    }
}

@Composable
private fun CooldownRow(
    state: SettingsState,
    onIntent: (SettingsIntent) -> Unit,
) {
    ListRow(
        title = Copy.Cooldown.ROW,
        subtitle = state.cooldownSubtitle,
        leading = { RowIcon(Icons.Outlined.HourglassTop) },
        trailing = {
            when {
                !state.cooldown.enabled ->
                    OutlinedButton(onClick = { onIntent(SettingsIntent.RequestCooldownOn) }) { Text(Copy.TURN_ON) }
                state.cooldown.isSwitchingOff ->
                    TextButton(onClick = { onIntent(SettingsIntent.CancelCooldownOff) }) { Text(Copy.CANCEL) }
                else ->
                    TextButton(onClick = { onIntent(SettingsIntent.RequestCooldownOff) }) { Text(Copy.TURN_OFF) }
            }
        },
    )
}

@Composable
private fun PauseLengthRow(
    state: SettingsState,
    onIntent: (SettingsIntent) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ListRow(
        title = Copy.Pause.ROW,
        subtitle = if (state.isLocked) Copy.Pause.LOCKED else Copy.Pause.DAILY_LIMIT,
        leading = { RowIcon(Icons.Outlined.PauseCircle) },
        trailing = {
            Box {
                TextButton(onClick = { expanded = true }, enabled = !state.isLocked) {
                    Text(Copy.Pause.minutes(state.pauseLengthMinutes))
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    PausePolicy.LENGTH_PRESETS_MINUTES.forEach { minutes ->
                        DropdownMenuItem(
                            text = { Text(Copy.Pause.minutes(minutes)) },
                            onClick = {
                                expanded = false
                                if (minutes != state.pauseLengthMinutes) onIntent(SettingsIntent.SetPauseLength(minutes))
                            },
                        )
                    }
                }
            }
        },
    )
}

// ── Summary ───────────────────────────────────────────────────────────────────

@Composable
private fun StatusSummary(issues: List<HealthItem>) {
    val ok = issues.isEmpty()
    val container = if (ok) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.tertiaryContainer
    val content = if (ok) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
    Surface(shape = MaterialTheme.shapes.large, color = container, contentColor = content) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                imageVector = if (ok) Icons.Outlined.GppGood else Icons.Outlined.WarningAmber,
                contentDescription = null,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val first = issues.firstOrNull()
                Text(
                    text =
                        when {
                            first == null -> Copy.Summary.ALL_GRANTED
                            issues.size == 1 -> first.issueTitle
                            else -> Copy.Summary.issues(issues.size)
                        },
                    style = MaterialTheme.typography.titleMedium,
                )
                first?.issueBody?.takeIf { issues.size == 1 }?.let { body ->
                    Text(text = body, style = MaterialTheme.typography.bodySmall)
                }
            }
            issues.firstOrNull()?.let { first ->
                Button(
                    onClick = first.onFix,
                    colors = ButtonDefaults.buttonColors(containerColor = content, contentColor = container),
                ) { Text(Copy.FIX) }
            }
        }
    }
}

// ── Sections & rows ───────────────────────────────────────────────────────────

@Composable
private fun Section(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(title)
        FocusCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp)) { content() }
    }
}

@Composable
private fun RowIcon(icon: ImageVector) {
    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun PinRow(
    enabled: Boolean,
    onSetUp: () -> Unit,
    onChange: () -> Unit,
    onDisable: () -> Unit,
) {
    ManageRow(
        icon = Icons.Outlined.Lock,
        title = Copy.Pin.ROW,
        subtitle = if (enabled) Copy.ON else Copy.OFF,
        configured = enabled,
        setUpLabel = Copy.SET_UP,
        menu = listOf(Copy.Pin.CHANGE to onChange, Copy.Pin.TURN_OFF to onDisable),
        onSetUp = onSetUp,
    )
}

/** A setting that is either unset (shows a "Set up" button) or set (shows a "Manage" menu). */
@Composable
private fun ManageRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    configured: Boolean,
    setUpLabel: String,
    menu: List<Pair<String, () -> Unit>>,
    onSetUp: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ListRow(
        title = title,
        subtitle = subtitle,
        leading = { RowIcon(icon) },
        trailing = {
            if (!configured) {
                OutlinedButton(onClick = onSetUp) { Text(setUpLabel) }
            } else {
                Box {
                    OutlinedButton(onClick = { expanded = true }) { Text(Copy.MANAGE) }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        menu.forEach { (label, action) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    expanded = false
                                    action()
                                },
                            )
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun HealthRow(item: HealthItem) {
    val dot: Color =
        when {
            item.ok -> MaterialTheme.colorScheme.secondary
            item.optional -> MaterialTheme.colorScheme.outline
            else -> MaterialTheme.colorScheme.tertiary
        }
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(8.dp).background(dot, CircleShape))
        Text(item.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        when {
            item.ok -> Text(item.okText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            // Optional and off: say so plainly and offer to turn it on, without warning styling.
            item.optional -> {
                Text(item.badText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = item.onFix) { Text(item.fixLabel) }
            }
            else -> TextButton(onClick = item.onFix) { Text(Copy.Health.statusAndFix(item.badText, item.fixLabel)) }
        }
    }
}

// ── VPN helpers (string-based to avoid cross-module dependency) ───────────────

/** Gives DnsVpnService a moment to finish starting/stopping before we re-check system health. */
private const val VPN_TOGGLE_REFRESH_DELAY_MS = 300L

private fun startVpnService(context: Context) {
    val intent =
        Intent().apply {
            setClassName(context, "com.focusguard.core.system.vpn.DnsVpnService")
        }
    context.startForegroundService(intent)
}
