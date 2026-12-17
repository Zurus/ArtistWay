package com.zurus.cinethread.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/**
 * Тема приложения (D23, docs/debugging.md): фиксированная светлая схема
 * «Kivora neo-brutalist light».
 *
 * Dynamic color выключен, тёмной темы нет — решение пользователя зафиксировано
 * в спеке debugging/s1.html (блок «Требования при редактировании»):
 * палитра фиксированная, токены — в [Color.kt].
 */
private val ColorScheme = lightColorScheme(
    primary = Yellow,
    onPrimary = Ink,
    secondary = Green,
    onSecondary = Ink,
    tertiary = Lime,
    onTertiary = Ink,
    background = BgPhone,
    onBackground = Ink,
    surface = CardBg,
    onSurface = Ink,
    surfaceVariant = Grey,
    onSurfaceVariant = Muted,
    error = ErrorText,
    errorContainer = VcardBg,
    onErrorContainer = Ink,
    outline = Ink,
    outlineVariant = DisabledBorder,
)

@Composable
fun CineThreadTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ColorScheme,
        typography = Typography,
        content = content,
    )
}
