package com.focusguard.feature.onboarding

import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusguard.core.ui.FocusCard
import com.focusguard.core.ui.SectionLabel

@Composable
fun OnboardingScreen(
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Re-check permissions immediately whenever the user returns from system settings.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.forceRefresh()
    }

    val vpnLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.StartActivityForResult(),
        ) {
            // VPN consent result — forceRefresh will fire on the subsequent ON_RESUME.
        }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                OnboardingEffect.NavigateToMain -> onComplete()

                OnboardingEffect.OpenAccessibilitySettings ->
                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

                OnboardingEffect.OpenUsageAccessSettings ->
                    context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))

                OnboardingEffect.RequestBatteryOptimization ->
                    context.startActivity(
                        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                            data = Uri.parse("package:${context.packageName}")
                        },
                    )

                OnboardingEffect.RequestVpnPrepare -> {
                    val prepareIntent = VpnService.prepare(context)
                    if (prepareIntent != null) vpnLauncher.launch(prepareIntent)
                    // If null the permission is already granted; ON_RESUME recheck will confirm.
                }

                OnboardingEffect.OpenExactAlarmSettings -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                    }
                }

                OnboardingEffect.OpenAppDetailsSettings ->
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.parse("package:${context.packageName}")
                        },
                    )
            }
        }
    }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            StepProgress(currentStep = state.step)

            Spacer(Modifier.height(28.dp))

            AnimatedContent(
                targetState = state.step,
                transitionSpec = {
                    (slideInHorizontally { it } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it } + fadeOut())
                },
                label = "onboarding-step",
                modifier = Modifier.weight(1f),
            ) { step ->
                // Per-step, so the page animating out keeps its own granted flag.
                StepContent(
                    step = step,
                    isGranted = state.isGranted(step),
                    hasAttempted = step in state.attemptedSteps,
                    onGrant = viewModel::onGrant,
                    onNext = viewModel::onNext,
                    onSkip = viewModel::onSkip,
                    onOpenAppInfo = viewModel::onOpenAppInfo,
                )
            }
        }
    }
}

@Composable
private fun StepContent(
    step: OnboardingStep,
    isGranted: Boolean,
    hasAttempted: Boolean,
    onGrant: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onOpenAppInfo: () -> Unit,
) {
    val meta = stepMeta(step)
    val isPermissionStep = step != OnboardingStep.WELCOME && step != OnboardingStep.DONE

    Column(Modifier.fillMaxSize()) {
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            StepIcon(icon = meta.icon, granted = isPermissionStep && isGranted)

            Text(text = meta.title, style = MaterialTheme.typography.displaySmall)

            Text(
                text = meta.description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (meta.privacyNote != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = meta.privacyNote,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }

            if (isPermissionStep && !isGranted && meta.guide.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                GuideCard(steps = meta.guide, note = meta.guideNote)
            }

            // Android 13+ blocks a sideloaded app's accessibility switch as a "restricted
            // setting" until the user allows it from App info. Explain this after a failed try.
            if (needsRestrictedSettingsHelp(step, hasAttempted, isGranted)) {
                RestrictedSettingHelp(onOpenAppInfo = onOpenAppInfo)
            }
        }

        Spacer(Modifier.height(16.dp))
        StepActions(
            step = step,
            isGranted = isGranted,
            hasAttempted = hasAttempted,
            optional = meta.optional,
            onGrant = onGrant,
            onNext = onNext,
            onSkip = onSkip,
        )
    }
}

private fun needsRestrictedSettingsHelp(
    step: OnboardingStep,
    hasAttempted: Boolean,
    isGranted: Boolean,
): Boolean {
    val restrictedSettingsExist = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    return restrictedSettingsExist && step == OnboardingStep.ACCESSIBILITY && hasAttempted && !isGranted
}

@Composable
private fun StepIcon(
    icon: ImageVector,
    granted: Boolean,
) {
    Box(contentAlignment = Alignment.BottomEnd) {
        Box(
            modifier =
                Modifier
                    .size(64.dp)
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(30.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        if (granted) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = Copy.GRANTED,
                tint = MaterialTheme.colorScheme.secondary,
                modifier =
                    Modifier
                        .size(24.dp)
                        .background(MaterialTheme.colorScheme.background, CircleShape),
            )
        }
    }
}

@Composable
private fun GuideCard(
    steps: List<String>,
    note: String?,
) {
    FocusCard {
        SectionLabel(Copy.ON_NEXT_SCREEN)
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            steps.forEachIndexed { index, text ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier =
                            Modifier
                                .size(26.dp)
                                .background(MaterialTheme.colorScheme.onSurface, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.surface,
                        )
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
        if (note != null) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RestrictedSettingHelp(onOpenAppInfo: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(Copy.Restricted.TITLE, style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = Copy.Restricted.BODY,
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(onClick = onOpenAppInfo) {
                Text(Copy.Restricted.OPEN_APP_INFO)
            }
        }
    }
}

@Composable
private fun StepActions(
    step: OnboardingStep,
    isGranted: Boolean,
    hasAttempted: Boolean,
    optional: Boolean,
    onGrant: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
) {
    val primaryModifier = Modifier.fillMaxWidth().height(56.dp)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        when {
            step == OnboardingStep.WELCOME ->
                Button(onClick = onNext, modifier = primaryModifier) { Text(Copy.GET_STARTED) }

            step == OnboardingStep.DONE ->
                Button(onClick = onNext, modifier = primaryModifier) { Text(Copy.START) }

            isGranted ->
                Button(onClick = onNext, modifier = primaryModifier) { Text(Copy.CONTINUE) }

            else -> {
                Button(onClick = onGrant, modifier = primaryModifier) {
                    Text(if (hasAttempted) Copy.TRY_AGAIN else Copy.OPEN_SETTINGS)
                }
                // After a first try, or on optional steps, offer a way past.
                if (hasAttempted || optional) {
                    TextButton(
                        onClick = if (optional) onSkip else onNext,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors =
                            ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                    ) {
                        Text(if (optional) Copy.SKIP else Copy.CONTINUE_ANYWAY)
                    }
                }
            }
        }
    }
}

@Composable
private fun StepProgress(currentStep: OnboardingStep) {
    val allSteps =
        buildList {
            add(OnboardingStep.WELCOME)
            add(OnboardingStep.ACCESSIBILITY)
            add(OnboardingStep.USAGE_ACCESS)
            add(OnboardingStep.BATTERY)
            add(OnboardingStep.VPN)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(OnboardingStep.EXACT_ALARM)
            add(OnboardingStep.DONE)
        }
    val currentIndex = allSteps.indexOf(currentStep)

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics { contentDescription = Copy.step(currentIndex + 1, allSteps.size) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            allSteps.forEachIndexed { index, _ ->
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    index < currentIndex -> MaterialTheme.colorScheme.onSurface
                                    index == currentIndex -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                            ),
                )
            }
        }
        Text(
            text = Copy.progress(currentIndex + 1, allSteps.size),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private data class StepMeta(
    val icon: ImageVector,
    val title: String,
    val description: String,
    val guide: List<String> = emptyList(),
    val guideNote: String? = null,
    val privacyNote: String? = null,
    val optional: Boolean = false,
)

private val STEP_META: Map<OnboardingStep, StepMeta> =
    mapOf(
        OnboardingStep.WELCOME to
            StepMeta(icon = Icons.Default.Shield, title = Copy.Welcome.TITLE, description = Copy.Welcome.BODY),
        OnboardingStep.ACCESSIBILITY to
            StepMeta(
                icon = Icons.Default.Accessibility,
                title = Copy.Accessibility.TITLE,
                description = Copy.Accessibility.BODY,
                privacyNote = Copy.Accessibility.PRIVACY,
                guide = listOf(Copy.Accessibility.OPEN_INSTALLED_APPS, Copy.Accessibility.TAP_APP, Copy.Accessibility.SWITCH_ON),
            ),
        OnboardingStep.USAGE_ACCESS to
            StepMeta(
                icon = Icons.Default.QueryStats,
                title = Copy.Usage.TITLE,
                description = Copy.Usage.BODY,
                privacyNote = Copy.Usage.PRIVACY,
                guide = listOf(Copy.FIND_IN_LIST, Copy.Usage.TURN_ON, Copy.Usage.PRESS_BACK),
            ),
        OnboardingStep.BATTERY to
            StepMeta(
                icon = Icons.Default.BatteryFull,
                title = Copy.Battery.TITLE,
                description = Copy.Battery.BODY,
                guide = listOf(Copy.Battery.TAP_ALLOW),
                guideNote = Copy.Battery.NO_DIALOG,
            ),
        OnboardingStep.VPN to
            StepMeta(
                icon = Icons.Default.VpnKey,
                title = Copy.Vpn.TITLE,
                description = Copy.Vpn.BODY,
                privacyNote = Copy.Vpn.PRIVACY,
                guide = listOf(Copy.Vpn.TAP_OK),
                guideNote = Copy.OPTIONAL,
                optional = true,
            ),
        OnboardingStep.EXACT_ALARM to
            StepMeta(
                icon = Icons.Default.Schedule,
                title = Copy.Alarms.TITLE,
                description = Copy.Alarms.BODY,
                guide = listOf(Copy.FIND_IN_LIST, Copy.Alarms.TURN_ON),
                guideNote = Copy.OPTIONAL,
                optional = true,
            ),
        OnboardingStep.DONE to
            StepMeta(icon = Icons.Default.Lock, title = Copy.Done.TITLE, description = Copy.Done.BODY),
    )

private fun stepMeta(step: OnboardingStep): StepMeta = STEP_META.getValue(step)
