package com.focusguard.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import com.focusguard.Copy
import kotlinx.serialization.Serializable

@Serializable data object OnboardingRoute

@Serializable data object HomeRoute

@Serializable data object BlockRoute

@Serializable data object SettingsRoute

data class TopLevelDestination(
    val route: Any,
    val icon: ImageVector,
    val label: String,
)

val TOP_LEVEL_DESTINATIONS =
    listOf(
        TopLevelDestination(HomeRoute, Icons.Outlined.BarChart, Copy.Nav.TODAY),
        TopLevelDestination(BlockRoute, Icons.Outlined.Block, Copy.Nav.BLOCK),
        TopLevelDestination(SettingsRoute, Icons.Outlined.Tune, Copy.Nav.SETTINGS),
    )
