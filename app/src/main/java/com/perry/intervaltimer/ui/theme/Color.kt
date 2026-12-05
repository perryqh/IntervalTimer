package com.perry.intervaltimer.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import com.perry.intervaltimer.data.IntervalType

val AccentGreen = Color(0xFF00E5A8)
val AccentGreenDark = Color(0xFF00B387)

/*
 * Phase colours. Work and Rest are orange vs blue rather than green vs red: orange/blue stays
 * distinct for the common red-green colour-vision deficiencies, and the two also differ in
 * brightness. Each phase has a bright variant for the dark theme and a darker one for the light
 * theme, chosen so text in that colour has at least 4.5:1 contrast against the background.
 */
private val WorkColorDark = Color(0xFFFF8A3D)
private val RestColorDark = Color(0xFF4FA8FF)
private val WarmupColorDark = Color(0xFFFFD166)
private val CooldownColorDark = Color(0xFFB4A7FF)
private val PrepareColorDark = Color(0xFFAEB4BD)

private val WorkColorLight = Color(0xFFC2410C)
private val RestColorLight = Color(0xFF1D5FC4)
private val WarmupColorLight = Color(0xFF8A5A00)
private val CooldownColorLight = Color(0xFF6D28D9)
private val PrepareColorLight = Color(0xFF5F6670)

val DarkBackground = Color(0xFF121417)
val DarkSurface = Color(0xFF1B1F23)

@Composable
@ReadOnlyComposable
fun IntervalType.phaseColor(): Color {
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when (this) {
        IntervalType.PREPARE -> if (darkTheme) PrepareColorDark else PrepareColorLight
        IntervalType.WARMUP -> if (darkTheme) WarmupColorDark else WarmupColorLight
        IntervalType.WORK -> if (darkTheme) WorkColorDark else WorkColorLight
        IntervalType.REST -> if (darkTheme) RestColorDark else RestColorLight
        IntervalType.COOLDOWN -> if (darkTheme) CooldownColorDark else CooldownColorLight
    }
}

/** A per-phase icon, so the current phase can be told apart without relying on colour. */
fun IntervalType.phaseIcon(): ImageVector = when (this) {
    IntervalType.PREPARE -> Icons.Filled.HourglassTop
    IntervalType.WARMUP -> Icons.Filled.Whatshot
    IntervalType.WORK -> Icons.Filled.FitnessCenter
    IntervalType.REST -> Icons.Filled.SelfImprovement
    IntervalType.COOLDOWN -> Icons.Filled.AcUnit
}
