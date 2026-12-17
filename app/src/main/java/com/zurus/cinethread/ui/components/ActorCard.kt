package com.zurus.cinethread.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zurus.cinethread.domain.model.Actor
import com.zurus.cinethread.ui.theme.CardBg
import com.zurus.cinethread.ui.theme.Ink
import com.zurus.cinethread.ui.theme.Purple
import com.zurus.cinethread.ui.theme.Yellow

/**
 * Карточка актёра в списке (docs/05_roadmap.md, пункт 4, компонент ActorCard;
 * D23 — neo-стиль по debugging/s1.html, кадр «actor_picker · список»):
 * фото 72dp (D21), имя 12sp/700, у цели — жёлтая карточка + бейдж «Цель».
 *
 * @param isTarget цель — карточка жёлтая (spec: `background:var(--yellow)`),
 *   с бейджем [badge].
 */
@Composable
fun ActorCard(
    actor: Actor,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
    isTarget: Boolean = false,
) {
    NeoPressable(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        enabled = true,
        baseShadow = 2.dp,
        background = if (isTarget) Yellow else CardBg,
        radius = 12.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
        bodyModifier = Modifier.fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NeoAvatar(
                photoUrl = actor.photoUrl,
                modifier = Modifier.size(72.dp),
                size = 72.dp,
                color = if (isTarget) Purple else Yellow,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = actor.name,
                fontSize = 12.sp,
                fontWeight = if (isTarget) FontWeight.ExtraBold else FontWeight.Bold,
                color = Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (badge != null) {
                NeoBadge(text = badge)
            }
        }
    }
}
