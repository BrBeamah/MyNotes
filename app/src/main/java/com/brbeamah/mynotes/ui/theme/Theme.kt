package com.brbeamah.mynotes.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@Immutable
data class SemanticStatusColors(
    val overdue: Color,
    val overdueContainer: Color,
    val onOverdueContainer: Color,
    val dueSoon: Color,
    val dueSoonContainer: Color,
    val onDueSoonContainer: Color,
    val onTrack: Color,
    val onTrackContainer: Color,
    val onOnTrackContainer: Color
)

private val LightStatusColors = SemanticStatusColors(
    overdue = Color(0xFFB3261E),
    overdueContainer = Color(0xFFFCE8E6),
    onOverdueContainer = Color(0xFF8C1D18),
    dueSoon = Color(0xFFB26A00),
    dueSoonContainer = Color(0xFFFFF3E0),
    onDueSoonContainer = Color(0xFF7A4800),
    onTrack = Color(0xFF1E7E34),
    onTrackContainer = Color(0xFFE6F4EA),
    onOnTrackContainer = Color(0xFF135523)
)

private val DarkStatusColors = SemanticStatusColors(
    overdue = Color(0xFFF2B8B5),
    overdueContainer = Color(0xFF5C1916),
    onOverdueContainer = Color(0xFFFFDAD6),
    dueSoon = Color(0xFFFFCC80),
    dueSoonContainer = Color(0xFF4D3200),
    onDueSoonContainer = Color(0xFFFFE0B2),
    onTrack = Color(0xFF81C995),
    onTrackContainer = Color(0xFF114021),
    onOnTrackContainer = Color(0xFFC4EED0)
)

val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }

private val FallbackLightColors = lightColorScheme(
    primary = Color(0xFF2E6B3E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB1F1BC),
    onPrimaryContainer = Color(0xFF00210B),
    secondary = Color(0xFF516351),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD4E8D1),
    onSecondaryContainer = Color(0xFF0F1F11),
    tertiary = Color(0xFF39656B),
    onTertiary = Color.White
)

private val FallbackDarkColors = darkColorScheme(
    primary = Color(0xFF95D5A1),
    onPrimary = Color(0xFF003917),
    primaryContainer = Color(0xFF125228),
    onPrimaryContainer = Color(0xFFB1F1BC),
    secondary = Color(0xFFB8CCB6),
    onSecondary = Color(0xFF243425),
    secondaryContainer = Color(0xFF3A4B3A),
    onSecondaryContainer = Color(0xFFD4E8D1),
    tertiary = Color(0xFFA1CED5),
    onTertiary = Color(0xFF00363C)
)

@Composable
fun MyNotesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> FallbackDarkColors
        else -> FallbackLightColors
    }

    val statusColors = if (darkTheme) DarkStatusColors else LightStatusColors

    CompositionLocalProvider(LocalStatusColors provides statusColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
