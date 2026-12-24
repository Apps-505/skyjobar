package com.leclaude.skyjobar.feature.newgame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameLimits
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.app_name
import com.leclaude.skyjobar.resources.game_rounds
import com.leclaude.skyjobar.resources.mode_classic
import com.leclaude.skyjobar.resources.mode_classic_desc
import com.leclaude.skyjobar.resources.mode_custom_desc
import com.leclaude.skyjobar.resources.mode_skyjobar_desc
import com.leclaude.skyjobar.resources.mode_survival_desc
import com.leclaude.skyjobar.resources.new_game_end
import com.leclaude.skyjobar.resources.new_game_end_limit
import com.leclaude.skyjobar.resources.new_game_end_rounds
import com.leclaude.skyjobar.resources.new_game_limit_error
import com.leclaude.skyjobar.resources.new_game_limit_points
import com.leclaude.skyjobar.resources.new_game_max_rounds
import com.leclaude.skyjobar.resources.new_game_mode
import com.leclaude.skyjobar.resources.new_game_rounds_error
import com.leclaude.skyjobar.resources.variant_survival
import com.leclaude.skyjobar.ui.components.ChoiceRow
import com.leclaude.skyjobar.ui.components.NumberDialogTexts
import com.leclaude.skyjobar.ui.components.NumberOptions
import com.leclaude.skyjobar.ui.components.SectionTitle
import org.jetbrains.compose.resources.stringResource

/** Modes prêts à jouer ; aucun n'est coché dès qu'un réglage s'en écarte. */
@Composable
fun ModeSection(settings: GameSettings, onSettings: (GameSettings) -> Unit, modifier: Modifier = Modifier) {
    val mode = GameMode.entries.firstOrNull { it.settings == settings }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(Res.string.new_game_mode))
        ChoiceRow(
            options = listOf(
                GameMode.CLASSIC to stringResource(Res.string.mode_classic),
                GameMode.SKYJOBAR to stringResource(Res.string.app_name),
                GameMode.SURVIVAL to stringResource(Res.string.variant_survival),
            ),
            selected = mode,
            onSelect = { onSettings(it.settings) },
        )
        Text(
            text = stringResource(
                when (mode) {
                    GameMode.CLASSIC -> Res.string.mode_classic_desc
                    GameMode.SKYJOBAR -> Res.string.mode_skyjobar_desc
                    GameMode.SURVIVAL -> Res.string.mode_survival_desc
                    null -> Res.string.mode_custom_desc
                },
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Fin de partie : limite de points (avec un nombre maximum de manches facultatif) ou nombre de manches. */
@Composable
fun EndSection(end: GameEnd, onEnd: (GameEnd) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(stringResource(Res.string.new_game_end))
        ChoiceRow(
            options = listOf(
                false to stringResource(Res.string.new_game_end_limit),
                true to stringResource(Res.string.new_game_end_rounds),
            ),
            selected = end is GameEnd.RoundCount,
            onSelect = { byRounds ->
                if (byRounds != end is GameEnd.RoundCount) {
                    onEnd(if (byRounds) GameEnd.RoundCount(GameLimits.DEFAULT_ROUND_COUNT) else GameEnd.PointLimit())
                }
            },
        )
        when (end) {
            is GameEnd.RoundCount -> RoundOptions(EndChoices.ROUNDS, end.rounds) { onEnd(GameEnd.RoundCount(it)) }

            is GameEnd.PointLimit -> {
                NumberOptions(
                    presets = EndChoices.LIMITS,
                    value = end.limit,
                    onValue = { onEnd(end.copy(limit = it)) },
                    texts = NumberDialogTexts(
                        title = stringResource(Res.string.new_game_end_limit),
                        label = stringResource(Res.string.new_game_limit_points),
                        error = stringResource(Res.string.new_game_limit_error),
                    ),
                    parse = EndChoices::parseLimit,
                )
                VariantSwitch(
                    title = stringResource(Res.string.new_game_max_rounds),
                    description = null,
                    checked = end.maxRounds != null,
                    onChecked = { on ->
                        onEnd(end.copy(maxRounds = if (on) EndChoices.DEFAULT_MAX_ROUNDS else null))
                    },
                    contentPadding = 0.dp,
                )
                end.maxRounds?.let { max ->
                    RoundOptions(EndChoices.MAX_ROUNDS, max) { onEnd(end.copy(maxRounds = it)) }
                }
            }
        }
    }
}

@Composable
private fun RoundOptions(presets: List<Int>, value: Int, onValue: (Int) -> Unit) {
    NumberOptions(
        presets = presets,
        value = value,
        onValue = onValue,
        texts = NumberDialogTexts(
            title = stringResource(Res.string.new_game_end_rounds),
            label = stringResource(Res.string.game_rounds),
            error = stringResource(Res.string.new_game_rounds_error),
        ),
        parse = EndChoices::parseRounds,
    )
}
