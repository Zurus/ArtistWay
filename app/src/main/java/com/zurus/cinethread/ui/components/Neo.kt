package com.zurus.cinethread.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.zurus.cinethread.R
import com.zurus.cinethread.ui.theme.BgPhone
import com.zurus.cinethread.ui.theme.CardBg
import com.zurus.cinethread.ui.theme.DisabledBorder
import com.zurus.cinethread.ui.theme.DisabledText
import com.zurus.cinethread.ui.theme.Grey
import com.zurus.cinethread.ui.theme.Green
import com.zurus.cinethread.ui.theme.Ink
import com.zurus.cinethread.ui.theme.Lime
import com.zurus.cinethread.ui.theme.Muted
import com.zurus.cinethread.ui.theme.Pink
import com.zurus.cinethread.ui.theme.Purple
import com.zurus.cinethread.ui.theme.VcardBg
import com.zurus.cinethread.ui.theme.Yellow
import java.util.Locale

/**
 * Neo-brutalist-примитивы «Kivora» (D23, docs/debugging.md; спека —
 * debugging/s1.html): белые карточки с рамками [Ink] и жёсткими offset-тенями
 * (аналог CSS `box-shadow: 2px 2px 0 #111111`), фиксированная яркая палитра,
 * жирный системный шрифт. 1px = 1dp / 1sp.
 *
 * Анимации (разметка `/* anim: */` в спеке):
 * - нажатие кнопки — сдвиг на 2dp, 80ms ease; тень стоит на месте,
 *   тело «прижимается» к ней (аналог `.btn:active`);
 * - спиннер — вращение 360°, 900ms linear, повторяется (`.spin16`).
 */

private const val PRESS_MS = 80
private const val SPIN_MS = 900

/**
 * Состояние нажатия neo-элемента: источник интеракции + анимированный сдвиг
 * 0 → 2dp за 80ms.
 */
@Composable
private fun rememberNeoPress(enabled: Boolean): Pair<MutableInteractionSource, Dp> {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (enabled && pressed) 2.dp else 0.dp,
        animationSpec = tween(PRESS_MS),
        label = "neo-press-offset",
    )
    return interaction to pressOffset
}

/**
 * Базовый neo-блок: фон [color], рамка [borderWidth] [Ink], жёсткая тень
 * [shadow] без размытия. Padding задаёт вызывающий код.
 */
@Composable
fun NeoBox(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(10.dp),
    color: Color = CardBg,
    borderWidth: Dp = 2.dp,
    shadow: Dp = 2.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier) {
        Box(
            Modifier
                .matchParentSize()
                .offset(x = shadow, y = shadow)
                .clip(shape)
                .background(Ink),
        )
        // Тело — sizing-child (matchParentSize нет): контент задаёт размер
        // блока; тень тянется за ним через matchParentSize.
        Box(
            Modifier
                .clip(shape)
                .background(color)
                .border(borderWidth, Ink, shape),
        ) {
            content()
        }
    }
}

/**
 * Нажимаемое neo-тело: тень [baseShadow] стоит на месте, при нажатии блок
 * сдвигается на 2dp (80ms). Отключённый вид — серый, без тени, alpha 0.75
 * (spec `.btn:disabled`). [bodyModifier] даёт телу размер (fillMaxWidth/
 * fillMaxSize); по умолчанию размер задаёт контент.
 */
@Composable
internal fun NeoPressable(
    modifier: Modifier,
    onClick: () -> Unit,
    enabled: Boolean,
    baseShadow: Dp,
    background: Color,
    radius: Dp,
    contentPadding: PaddingValues,
    bodyModifier: Modifier = Modifier,
    contentDescription: String? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val (interaction, pressOffset) = rememberNeoPress(enabled)
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (enabled) {
            Box(
                Modifier
                    .matchParentSize()
                    .offset(x = baseShadow, y = baseShadow)
                    .clip(RoundedCornerShape(radius))
                    .background(Ink),
            )
        }
        Box(
            bodyModifier
                .offset(x = pressOffset, y = pressOffset)
                .clip(RoundedCornerShape(radius))
                .background(if (enabled) background else Grey)
                .border(2.dp, if (enabled) Ink else DisabledBorder, RoundedCornerShape(radius))
                .alpha(if (enabled) 1f else 0.75f)
                .clickable(
                    interactionSource = interaction,
                    enabled = enabled,
                    indication = null,
                    onClick = onClick,
                )
                .then(
                    if (contentDescription != null) {
                        Modifier.semantics { this.contentDescription = contentDescription }
                    } else {
                        Modifier
                    },
                )
                .padding(contentPadding),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

/** Основная neo-кнопка (spec `.btn`): жёлтая, 13sp/800, тень 3dp. */
@Composable
fun NeoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = Yellow,
    small: Boolean = false,
    fullWidth: Boolean = false,
    icon: String? = null,
) {
    NeoPressable(
        modifier = if (fullWidth) modifier.fillMaxWidth() else modifier,
        onClick = onClick,
        enabled = enabled,
        baseShadow = if (small) 2.dp else 3.dp,
        background = color,
        radius = 10.dp,
        contentPadding = if (small) {
            PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        } else {
            PaddingValues(horizontal = 14.dp, vertical = 11.dp)
        },
        bodyModifier = if (fullWidth) Modifier.fillMaxWidth() else Modifier,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Text(
                    text = icon,
                    fontSize = if (small) 12.sp else 13.sp,
                    fontWeight = FontWeight.Black,
                    color = if (enabled) Ink else DisabledText,
                    modifier = Modifier.padding(end = 6.dp),
                )
            }
            Text(
                text = text,
                fontSize = if (small) 12.sp else 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (enabled) Ink else DisabledText,
            )
        }
    }
}

/** Кнопка-контур (spec `.btn-out`): белая, 12sp/700, тень 2dp. */
@Composable
fun NeoOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fullWidth: Boolean = false,
) {
    NeoPressable(
        modifier = if (fullWidth) modifier.fillMaxWidth() else modifier,
        onClick = onClick,
        enabled = enabled,
        baseShadow = 2.dp,
        background = CardBg,
        radius = 10.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        bodyModifier = if (fullWidth) Modifier.fillMaxWidth() else Modifier,
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (enabled) Ink else DisabledText,
        )
    }
}

/** Текстовая neo-кнопка (spec `.textbtn`): белая, 11sp/700, тень 2dp. */
@Composable
fun NeoTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    background: Color = CardBg,
    textColor: Color = Ink,
    verticalPadding: Dp = 5.dp,
    fullWidth: Boolean = false,
) {
    NeoPressable(
        modifier = if (fullWidth) modifier.fillMaxWidth() else modifier,
        onClick = onClick,
        enabled = enabled,
        baseShadow = 2.dp,
        background = background,
        radius = 8.dp,
        contentPadding = PaddingValues(horizontal = 9.dp, vertical = verticalPadding),
        bodyModifier = if (fullWidth) Modifier.fillMaxWidth() else Modifier,
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (enabled) textColor else DisabledText,
        )
    }
}

/**
 * Верхняя панель (spec `.appbar`): фон экрана, заголовок 14sp/800, нижняя
 * рамка 2dp [Ink], опциональная кнопка «Назад» 26×26 и жёлтое действие.
 */
@Composable
fun NeoAppbar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    backDescription: String? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BgPhone)
                .padding(start = 12.dp, end = 10.dp, top = 9.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (onBack != null) {
                NeoPressable(
                    modifier = Modifier.size(26.dp),
                    onClick = onBack,
                    enabled = true,
                    baseShadow = 2.dp,
                    background = CardBg,
                    radius = 8.dp,
                    contentPadding = PaddingValues(0.dp),
                    bodyModifier = Modifier.fillMaxSize(),
                    contentDescription = backDescription,
                ) {
                    Text(
                        text = "←",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink,
                    )
                }
            }
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.2).sp,
                color = Ink,
            )
            if (action != null && onAction != null) {
                NeoPressable(
                    modifier = Modifier,
                    onClick = onAction,
                    enabled = true,
                    baseShadow = 2.dp,
                    background = Yellow,
                    radius = 8.dp,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = action,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink,
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(Ink))
    }
}

/** Жёлтый баннер-предупреждение (spec `.banner`). */
@Composable
fun NeoBanner(
    text: String,
    modifier: Modifier = Modifier,
) {
    NeoBox(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = Yellow,
        shadow = 2.dp,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            fontSize = (10.5).sp,
            fontWeight = FontWeight.Bold,
            color = Ink,
        )
    }
}

/** Кнопка-чип с выбором (spec `.fchip`): жёлтая + «✓» при выборе. */
@Composable
fun NeoChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // spec `.fchip`/`.fchip.sel`: выбранный — жёлтый (знака «✓» в спеке нет).
    NeoPressable(
        modifier = modifier,
        onClick = onClick,
        enabled = true,
        baseShadow = 2.dp,
        background = if (selected) Yellow else CardBg,
        radius = 8.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Ink,
        )
    }
}

/**
 * Корпус ненажимаемого neo-чипа: фон, рамка, жёсткая тень; размер задаёт
 * контент.
 */
@Composable
internal fun NeoChipShell(
    modifier: Modifier,
    background: Color,
    radius: Dp,
    borderWidth: Dp,
    shadow: Dp,
    contentPadding: PaddingValues,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier) {
        Box(
            Modifier
                .matchParentSize()
                .offset(x = shadow, y = shadow)
                .clip(RoundedCornerShape(radius))
                .background(Ink),
        )
        Box(
            Modifier
                .clip(RoundedCornerShape(radius))
                .background(background)
                .border(borderWidth, Ink, RoundedCornerShape(radius))
                .padding(contentPadding),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

/** Бейдж (spec `.badge`): фиолетовый, 9sp/800, капс. */
@Composable
fun NeoBadge(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Purple,
    textColor: Color = Color.White,
) {
    NeoChipShell(
        modifier = modifier,
        background = color,
        radius = 6.dp,
        borderWidth = 1.5.dp,
        shadow = 1.5.dp,
        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 3.dp),
    ) {
        Text(
            text = text.uppercase(Locale.getDefault()),
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            color = textColor,
        )
    }
}

/** Метка «Старт»/«Цель» в цепочке (spec `.mark`): лаймовая. */
@Composable
fun NeoMark(
    text: String,
    modifier: Modifier = Modifier,
) {
    NeoChipShell(
        modifier = modifier,
        background = Lime,
        radius = 6.dp,
        borderWidth = 1.5.dp,
        shadow = 1.5.dp,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = text.uppercase(Locale.getDefault()),
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Ink,
        )
    }
}

/** Чип-таймер (spec `.timer`): моноширинный, 12sp/800. */
@Composable
fun NeoTimerChip(
    text: String,
    modifier: Modifier = Modifier,
) {
    NeoChipShell(
        modifier = modifier,
        background = CardBg,
        radius = 6.dp,
        borderWidth = 1.5.dp,
        shadow = 1.5.dp,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Ink,
        )
    }
}

/**
 * Метрика результата (spec `.mchip`): жёлтая/зелёная, 11sp/800.
 * [expand] — чип тянется на всю доступную ширину (row с weight),
 * текст по центру.
 */
@Composable
fun NeoStatChip(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Yellow,
    expand: Boolean = false,
) {
    NeoChipShell(
        modifier = modifier,
        background = color,
        radius = 8.dp,
        borderWidth = 2.dp,
        shadow = 2.dp,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
    ) {
        Column(
            modifier = if (expand) Modifier.fillMaxWidth() else Modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = text,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
            )
        }
    }
}

/** Розовый vcard-предупреждение (spec `.vcard`). */
@Composable
fun NeoVcard(
    text: String,
    modifier: Modifier = Modifier,
) {
    NeoBox(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = VcardBg,
        shadow = 2.dp,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            fontSize = (10.5).sp,
            fontWeight = FontWeight.Bold,
            color = Ink,
        )
    }
}

/** Метка-заголовок секции (spec `.lbl`): 10sp/800. */
@Composable
fun NeoLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    // Капс задаётся строкой в strings.xml (определённо для UI-тестов).
    Text(
        text = text,
        modifier = modifier,
        fontSize = 10.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.4.sp,
        color = Ink,
    )
}

/** Чип «Цель в шаге!» (spec `.tnear`): лаймовый, 10sp/800, без капса. */
@Composable
fun NeoNearChip(
    text: String,
    modifier: Modifier = Modifier,
) {
    NeoChipShell(
        modifier = modifier,
        background = Lime,
        radius = 6.dp,
        borderWidth = 1.5.dp,
        shadow = 1.5.dp,
        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Ink,
        )
    }
}

/** Точка статуса (spec `.dot`): зелёная ok / розовая err. */
@Composable
fun NeoDot(
    ok: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(if (ok) Green else Pink)
            .border(1.5.dp, Ink, CircleShape),
    )
}

/**
 * Спиннер (spec `/* anim: */ .spin16`): серое кольцо + дуга [Ink] сверху +
 * жёлтая справа; вращение 360° за 900ms linear, повторяется.
 */
@Composable
fun NeoSpinner(
    modifier: Modifier = Modifier,
    diameter: Dp = 32.dp,
    strokeWidth: Dp = 4.dp,
) {
    val transition = rememberInfiniteTransition(label = "neo-spinner")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(SPIN_MS), RepeatMode.Restart),
        label = "neo-spinner-rotation",
    )
    Canvas(
        modifier = modifier
            .size(diameter)
            .graphicsLayer { rotationZ = rotation },
    ) {
        val sw = strokeWidth.toPx()
        drawArc(Grey, 0f, 359.9f, false, style = Stroke(sw))
        drawArc(Ink, -135f, 90f, false, style = Stroke(sw))
        drawArc(Yellow, -45f, 90f, false, style = Stroke(sw))
    }
}

/**
 * Аватар актёра (spec `.avatar`): круг, рамка 2dp [Ink], жёсткая тень 2dp;
 * placeholder «👤» на фоне [color] при отсутствии фото.
 */
@Composable
fun NeoAvatar(
    photoUrl: String?,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    color: Color = Yellow,
) {
    Box(modifier = modifier.size(size)) {
        Box(
            Modifier
                .matchParentSize()
                .offset(2.dp, 2.dp)
                .clip(CircleShape)
                .background(Ink),
        )
        if (photoUrl.isNullOrBlank()) {
            Box(
                Modifier
                    .matchParentSize()
                    .clip(CircleShape)
                    .background(color)
                    .border(2.dp, Ink, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "👤",
                    fontSize = (size.value * 0.42f).sp,
                )
            }
        } else {
            AsyncImage(
                model = photoUrl,
                contentDescription = stringResource(R.string.content_description_photo),
                modifier = Modifier
                    .matchParentSize()
                    .clip(CircleShape),
                contentScale = ContentScale.Crop,
            )
            Box(
                Modifier
                    .matchParentSize()
                    .clip(CircleShape)
                    .border(2.dp, Ink, CircleShape),
            )
        }
    }
}

/**
 * Постер фильма (spec `.poster`): рамка 2dp [Ink], жёсткая тень 2dp;
 * placeholder «▦» на фоне [color] при отсутствии изображения.
 */
@Composable
fun NeoPoster(
    posterUrl: String?,
    modifier: Modifier,
    width: Dp,
    height: Dp,
    color: Color = Purple,
    placeholderGlyphSize: Float = 16f,
) {
    Box(modifier = modifier.size(width = width, height = height)) {
        Box(
            Modifier
                .matchParentSize()
                .offset(2.dp, 2.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Ink),
        )
        if (posterUrl.isNullOrBlank()) {
            Box(
                Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(color)
                    .border(2.dp, Ink, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "▦",
                    fontSize = placeholderGlyphSize.sp,
                    color = Color.White,
                )
            }
        } else {
            AsyncImage(
                model = posterUrl,
                contentDescription = stringResource(R.string.content_description_poster),
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop,
            )
            Box(
                Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .border(2.dp, Ink, RoundedCornerShape(8.dp)),
            )
        }
    }
}

/**
 * Вкладка-папка (spec `.hdr-card::before`): 36×7dp, рамка 2dp [Ink]
 * сверху/слева/справа (без низа), цвет — цвет карточки.
 */
@Composable
private fun NeoTab(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(width = 36.dp, height = 7.dp)
            .background(color)
            .drawWithContent {
                drawContent()
                val w = 2.dp.toPx()
                drawLine(Ink, Offset(0f, w / 2), Offset(size.width, w / 2), w)
                drawLine(Ink, Offset(w / 2, 0f), Offset(w / 2, size.height), w)
                drawLine(Ink, Offset(size.width - w / 2, 0f), Offset(size.width - w / 2, size.height), w)
            },
    )
}

/**
 * Карточка «Старт»/«Цель» (spec `.hdr-card`): вкладка-папка [tabColor]
 * сверху, метка [label] 10sp/800 капс, контент по центру.
 */
/**
 * Карточка «Старт»/«Цель» (spec `.hdr-card`): вкладка-папка [tabColor]
 * сверху, метка [label] 10sp/800, контент по центру. [contentPadding]
 * — отступы карточки (spec: 8/5 в игре, 7/5 в результате).
 */
@Composable
fun NeoHeaderCard(
    label: String,
    tabColor: Color,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 5.dp, vertical = 8.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier) {
        NeoTab(
            color = tabColor,
            modifier = Modifier.padding(start = 10.dp),
        )
        NeoBox(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(contentPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                NeoLabel(label)
                content()
            }
        }
    }
}

/** Кнопка диалога: подпись, действие, фон и цвет текста. */
data class NeoDialogButton(
    val label: String,
    val onClick: () -> Unit,
    val background: Color = CardBg,
    val textColor: Color = Ink,
)

/**
 * Диалог (spec `.overlay` + `.modal`): затемнение 55% [Ink], карточка
 * 16dp/рамка 2.5dp/тень 4dp, заголовок 14sp/800, текст 11.5sp/600,
 * кнопки в столбец.
 */
@Composable
fun NeoDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    buttons: List<NeoDialogButton>,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x8C111111)),
            contentAlignment = Alignment.Center,
        ) {
            NeoBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                color = BgPhone,
                borderWidth = 2.5.dp,
                shadow = 4.dp,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink,
                    )
                    if (message.isNotEmpty()) {
                        Text(
                            text = message,
                            fontSize = (11.5).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Muted,
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        buttons.forEach { button ->
                            NeoTextButton(
                                text = button.label,
                                onClick = button.onClick,
                                background = button.background,
                                textColor = button.textColor,
                                verticalPadding = 7.dp,
                                fullWidth = true,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Логотип приложения (spec home-hero): 84×36dp, вектор. */
@Composable
fun CineThreadLogo(
    modifier: Modifier = Modifier,
    width: Dp = 84.dp,
) {
    Image(
        painter = painterResource(R.drawable.logo_kinonit),
        contentDescription = stringResource(R.string.app_name),
        modifier = modifier.size(width = width, height = width * (36f / 84f)),
    )
}
