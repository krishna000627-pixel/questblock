package neth.iecal.questphone.app.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import neth.iecal.questphone.app.theme.customThemes.BaseTheme
import neth.iecal.questphone.app.theme.customThemes.MedievalRpgTheme
import neth.iecal.questphone.app.theme.customThemes.PitchBlackTheme
import nethical.questphone.core.core.utils.QuestLinkHooks

val medievalRpgTheme = MedievalRpgTheme()
val pitchBlackTheme = PitchBlackTheme()
val LocalCustomTheme = staticCompositionLocalOf<BaseTheme> { medievalRpgTheme }

@Composable
fun LauncherTheme(
    customTheme: BaseTheme,
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val unifiedSnap by QuestLinkHooks.unifiedState.collectAsState()
    val themeTypography = remember(customTheme) { typographyForTheme(customTheme) }

    val colorScheme = remember(customTheme, unifiedSnap.linked, unifiedSnap.theme) {
        val qb = unifiedSnap.theme
        if (unifiedSnap.linked && qb.primaryArgb != 0 && qb.bgArgb != 0) {
            val bg = Color(qb.bgArgb)
            val surface = Color(qb.surfaceArgb)
            val surfaceHigh = Color(qb.surfaceHighArgb)
            val card = Color(qb.cardArgb)
            val primary = Color(qb.primaryArgb)
            val text = Color(qb.textArgb)
            val muted = Color(qb.mutedArgb)
            val onPrimary = if (qb.isLight) Color.White else Color(0xFF0A0F0D)
            if (qb.isLight) {
                lightColorScheme(
                    primary = primary,
                    onPrimary = onPrimary,
                    primaryContainer = primary.copy(alpha = 0.16f),
                    onPrimaryContainer = primary,
                    secondary = primary.copy(alpha = 0.82f),
                    onSecondary = onPrimary,
                    secondaryContainer = surfaceHigh,
                    onSecondaryContainer = text,
                    tertiary = primary,
                    onTertiary = onPrimary,
                    background = bg,
                    onBackground = text,
                    surface = surface,
                    onSurface = text,
                    surfaceVariant = surfaceHigh,
                    onSurfaceVariant = muted,
                    surfaceContainerLowest = bg,
                    surfaceContainerLow = card,
                    surfaceContainer = surface,
                    surfaceContainerHigh = surfaceHigh,
                    surfaceContainerHighest = surfaceHigh,
                    outline = muted.copy(alpha = 0.45f),
                    outlineVariant = muted.copy(alpha = 0.25f),
                )
            } else {
                darkColorScheme(
                    primary = primary,
                    onPrimary = onPrimary,
                    primaryContainer = primary.copy(alpha = 0.2f),
                    onPrimaryContainer = text,
                    secondary = primary.copy(alpha = 0.85f),
                    onSecondary = onPrimary,
                    secondaryContainer = surfaceHigh,
                    onSecondaryContainer = text,
                    tertiary = primary,
                    onTertiary = onPrimary,
                    background = bg,
                    onBackground = text,
                    surface = surface,
                    onSurface = text,
                    surfaceVariant = surfaceHigh,
                    onSurfaceVariant = muted,
                    surfaceContainerLowest = bg,
                    surfaceContainerLow = card,
                    surfaceContainer = surface,
                    surfaceContainerHigh = surfaceHigh,
                    surfaceContainerHighest = surfaceHigh,
                    outline = muted.copy(alpha = 0.45f),
                    outlineVariant = muted.copy(alpha = 0.25f),
                )
            }
        } else {
            customTheme.getRootColorScheme()
        }
    }

    CompositionLocalProvider(
        LocalCustomTheme provides customTheme,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = themeTypography,
            content = content
        )
    }
}
