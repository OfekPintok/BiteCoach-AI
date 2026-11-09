package com.ofekpintok.bitecoach.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview

public object BiteCoachColors {
    public val PrimaryEmerald: Color = Color(0xFF10B981)
    public val PrimaryEmeraldDark: Color = Color(0xFF059669)
    public val PrimaryEmeraldLight: Color = Color(0xFFD1FAE5)
    public val PrimaryEmeraldSurface: Color = Color(0xFFECFDF5)

    public val BackgroundSlate: Color = Color(0xFFF8FAFC)
    public val SurfaceWhite: Color = Color(0xFFFFFFFF)
    public val SurfaceSubtle: Color = Color(0xFFF1F5F9)
    public val BorderSlate: Color = Color(0xFFE2E8F0)

    public val TextPrimary: Color = Color(0xFF0F172A)
    public val TextSecondary: Color = Color(0xFF64748B)
    public val TextMuted: Color = Color(0xFF94A3B8)

    public val MacroProteinBlue: Color = Color(0xFF3B82F6)
    public val MacroCarbsAmber: Color = Color(0xFFF59E0B)
    public val MacroFatRose: Color = Color(0xFFEC4899)
    public val HydrationCyan: Color = Color(0xFF06B6D4)
    public val HydrationCyanLight: Color = Color(0xFFCFFAFE)

    public val ErrorRed: Color = Color(0xFFEF4444)
    public val WarningAmber: Color = Color(0xFFF59E0B)

    public val StreakGold: Color = Color(0xFFF59E0B)
    public val StreakSilver: Color = Color(0xFF94A3B8)
    public val StreakBronze: Color = Color(0xFFB45309)
}

private val BiteCoachLightScheme = lightColorScheme(
    primary = BiteCoachColors.PrimaryEmerald,
    onPrimary = Color.White,
    primaryContainer = BiteCoachColors.PrimaryEmeraldLight,
    onPrimaryContainer = BiteCoachColors.PrimaryEmeraldDark,
    secondary = BiteCoachColors.MacroProteinBlue,
    onSecondary = Color.White,
    background = BiteCoachColors.BackgroundSlate,
    onBackground = BiteCoachColors.TextPrimary,
    surface = BiteCoachColors.SurfaceWhite,
    onSurface = BiteCoachColors.TextPrimary,
    surfaceVariant = BiteCoachColors.SurfaceSubtle,
    onSurfaceVariant = BiteCoachColors.TextSecondary,
    outline = BiteCoachColors.BorderSlate,
    error = BiteCoachColors.ErrorRed
)

@Composable
public fun BiteCoachTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BiteCoachLightScheme,
        content = content
    )
}

@Preview
@Composable
private fun BiteCoachThemePreview() {
    BiteCoachTheme {
        Text(text = "BiteCoach Theme Sample", color = BiteCoachColors.TextPrimary)
    }
}
