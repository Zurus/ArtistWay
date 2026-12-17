package com.zurus.cinethread.feature.rules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.zurus.cinethread.R
import com.zurus.cinethread.ui.components.NeoAppbar
import com.zurus.cinethread.ui.components.NeoBox
import com.zurus.cinethread.ui.components.NeoButton
import com.zurus.cinethread.ui.components.NeoLabel
import com.zurus.cinethread.ui.theme.Ink
import com.zurus.cinethread.ui.theme.Muted
import com.zurus.cinethread.ui.theme.Yellow

/**
 * Экран правил (docs/01_concept.md, §2.2; D23 — debugging/s1.html,
 * секция «Rules»): шапка «← | Как играть», заголовок 17sp/900, блоки
 * .rcard (схема, цель, ограничение на 3 пункта, пример) и
 * «Начать игру» (жёлтая).
 */
@Composable
fun RulesScreen(
    navController: NavHostController,
) {
    Column(Modifier.fillMaxSize()) {
        NeoAppbar(
            title = stringResource(R.string.rules_title),
            onBack = { navController.popBackStack() },
            backDescription = stringResource(R.string.common_back),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Text(
                stringResource(R.string.rules_title),
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                color = Ink,
            )
            RuleCard(stringResource(R.string.rules_scheme))
            RuleCard(stringResource(R.string.rules_goal))
            RuleSection(
                title = stringResource(R.string.rules_limit_1),
                items = listOf(
                    stringResource(R.string.rules_limit_2),
                    stringResource(R.string.rules_limit_3),
                ),
            )
            RuleCard(stringResource(R.string.rules_example))
            Spacer(Modifier.weight(1f))
            NeoButton(
                text = stringResource(R.string.rules_start_game),
                onClick = { navController.popBackStack() },
                fullWidth = true,
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

/** Блок .rcard: 1px/ink, радиус 10dp, тень 2dp, текст 11.5sp/600. */
@Composable
private fun RuleCard(text: String) {
    NeoBox(modifier = Modifier.fillMaxWidth()) {
        Text(
            text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = Ink,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 9.dp),
        )
    }
}

/** Блок «Ограничения»: заголовок + маркированный список. */
@Composable
private fun RuleSection(title: String, items: List<String>) {
    NeoBox(modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(horizontal = 9.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                title,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ink,
            )
            items.forEach { item ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text("•", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text(
                        item,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Ink,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
