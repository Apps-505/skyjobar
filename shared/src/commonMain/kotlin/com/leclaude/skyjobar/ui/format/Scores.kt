package com.leclaude.skyjobar.ui.format

import androidx.compose.runtime.Composable
import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.end_limit
import com.leclaude.skyjobar.resources.end_max_rounds
import com.leclaude.skyjobar.resources.end_rounds
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Nombre avec un vrai signe moins (−10). */
fun score(value: Int): String = if (value < 0) "−${-value}" else value.toString()

/** Nombre avec son signe (+12, −10, 0). */
fun signed(value: Int): String = if (value > 0) "+$value" else score(value)

/** Fin de partie en quelques mots : « limite 100 », « limite 100, 15 manches max », « en 5 manches ». */
@Composable
fun endLabel(end: GameEnd): String = when (end) {
    is GameEnd.RoundCount -> pluralStringResource(Res.plurals.end_rounds, end.rounds, end.rounds)

    is GameEnd.PointLimit -> {
        val limit = stringResource(Res.string.end_limit, end.limit)
        end.maxRounds?.let { limit + pluralStringResource(Res.plurals.end_max_rounds, it, it) } ?: limit
    }
}
