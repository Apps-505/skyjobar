package com.leclaude.skyjobar.feature.rules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.unit.dp
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.action_ok
import com.leclaude.skyjobar.resources.rules_bonus
import com.leclaude.skyjobar.resources.rules_closing
import com.leclaude.skyjobar.resources.rules_closing_desc
import com.leclaude.skyjobar.resources.rules_end
import com.leclaude.skyjobar.resources.rules_last_turn_no
import com.leclaude.skyjobar.resources.rules_last_turn_yes
import com.leclaude.skyjobar.resources.rules_lowest_wins
import com.leclaude.skyjobar.resources.rules_start
import com.leclaude.skyjobar.resources.rules_start_desc
import com.leclaude.skyjobar.resources.rules_title
import com.leclaude.skyjobar.ui.format.endLabel
import com.leclaude.skyjobar.ui.format.score
import org.jetbrains.compose.resources.stringResource

/** Rappel des règles d'une partie : ce qui vaut toujours, puis les variantes actives et leurs réglages. */
@Composable
fun RulesDialog(settings: GameSettings, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.rules_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RuleItem(stringResource(Res.string.rules_start), stringResource(Res.string.rules_start_desc))
                RuleItem(stringResource(Res.string.rules_closing), stringResource(Res.string.rules_closing_desc))
                RuleItem(stringResource(Res.string.rules_end), endDescription(settings))
                VariantInfo.active(settings).forEach { info ->
                    RuleItem(stringResource(info.title), description(info, settings))
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_ok)) } },
    )
}

@Composable
private fun RuleItem(title: String, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun endDescription(settings: GameSettings): String {
    val label = endLabel(settings.end).replaceFirstChar(Char::uppercase)
    return "$label. " + stringResource(Res.string.rules_lowest_wins)
}

@Composable
private fun description(info: VariantInfo, settings: GameSettings): String {
    val variants = settings.variants
    val details = when (info) {
        VariantInfo.MILESTONES -> variants.milestoneBonus?.let { stringResource(Res.string.rules_bonus, score(it)) }

        VariantInfo.GAMBLER -> stringResource(
            if (variants.gamblerOnLastTurn) Res.string.rules_last_turn_yes else Res.string.rules_last_turn_no,
        )

        else -> null
    }
    return listOfNotNull(stringResource(info.description), details).joinToString(" ")
}
