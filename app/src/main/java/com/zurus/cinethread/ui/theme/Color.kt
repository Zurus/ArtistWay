package com.zurus.cinethread.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Палитра «Kivora neo-brutalist light» (D23, docs/debugging.md; спека —
 * debugging/s1.html, блок «Требования при редактировании»: фиксированная
 * палитра, dynamic color выключен).
 *
 * Токены 1:1 повторяют CSS-переменные `:root` из debugging/s1.html.
 * Жёсткие offset-тени и рамки — всегда [Ink].
 */

/** Текст, рамки, тени. */
val Ink = Color(0xFF111111)

/** Фон экрана (кремовый). */
val BgPhone = Color(0xFFFDFBF7)

/** Карточки. */
val CardBg = Color(0xFFFFFFFF)

/** Второстепенный текст. */
val Muted = Color(0xFF555555)

/** Основной акцент: кнопки, старт. */
val Yellow = Color(0xFFFFD43B)

/** Второй акцент: цель, ok. */
val Green = Color(0xFF32D583)

/** Подсветка: метки «Старт»/«Цель», «Цель достигнута!». */
val Lime = Color(0xFFA6E22E)

/** Акцент: точка ошибки, бейдж «Цель». */
val Pink = Color(0xFFFF5C8A)

/** Постеры, текущий актёр. */
val Purple = Color(0xFF7A5CFF)

/** Постеры в цепочке (нечётные). */
val Coral = Color(0xFFFF6B6B)

/** Отключённые элементы. */
val Grey = Color(0xFFC9CDD2)

/** Предупреждения (vcard). */
val VcardBg = Color(0xFFFFE1E8)

/** Текст ошибок. */
val ErrorText = Color(0xFFC92A4A)

/** Текст отключённых кнопок. */
val DisabledText = Color(0xFF666666)

/** Рамка отключённых кнопок. */
val DisabledBorder = Color(0xFF888888)
