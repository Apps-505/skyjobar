package com.leclaude.skyjobar.feature.game

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.game_at_limit
import com.leclaude.skyjobar.resources.game_eliminated
import com.leclaude.skyjobar.resources.game_kit_hint
import com.leclaude.skyjobar.resources.game_kit_used
import com.leclaude.skyjobar.resources.game_player_stats
import com.leclaude.skyjobar.resources.points_remaining
import com.leclaude.skyjobar.resources.variant_rescue_kit
import com.leclaude.skyjobar.ui.components.PlayerAvatar
import com.leclaude.skyjobar.ui.format.score
import com.leclaude.skyjobar.ui.format.signed
import com.leclaude.skyjobar.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun RankingCard(ranking: List<GameRankingRow>, onPlayer: (PlayerId) -> Unit) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
            ranking.forEachIndexed { index, row ->
                if (index > 0) HorizontalDivider()
                RankingLine(row, onClick = { onPlayer(row.playerId) })
            }
        }
    }
}

@Composable
private fun RankingLine(row: GameRankingRow, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clickable(onClickLabel = stringResource(Res.string.game_player_stats), onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("${row.place}.", style = ScoreTextStyle, modifier = Modifier.width(22.dp))
        PlayerAvatar(name = row.name, colorIndex = row.colorIndex, size = 28.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(row.name, style = MaterialTheme.typography.titleSmall)
            status(row)?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (row.eliminatedAt == null) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                )
            }
        }
        row.lastRound?.let {
            Text(
                text = signed(it),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = score(row.total),
            style = ScoreTextStyle.copy(fontSize = 20.sp),
            textAlign = TextAlign.End,
            modifier = Modifier.width(52.dp),
        )
    }
}

/** Élimination, ou points avant la limite ; rien si la limite est dépassée ou s'il n'y en a pas. */
@Composable
private fun status(row: GameRankingRow): String? {
    val remaining = row.remaining
    return when {
        row.eliminatedAt != null -> stringResource(Res.string.game_eliminated, row.eliminatedAt)
        remaining == null || remaining < 0 -> null
        remaining == 0 -> stringResource(Res.string.game_at_limit)
        else -> pluralStringResource(Res.plurals.points_remaining, remaining, remaining)
    }
}

/** Kits de secours de la manche en cours, à cocher une fois utilisés. */
@Composable
internal fun KitsCard(kits: List<KitRow>, onUsed: (PlayerId, Boolean) -> Unit) {
    Card(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(Res.string.variant_rescue_kit), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(Res.string.game_kit_hint), style = MaterialTheme.typography.bodySmall)
            kits.forEach { kit ->
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .toggleable(kit.used, role = Role.Checkbox, onValueChange = { onUsed(kit.playerId, it) }),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PlayerAvatar(name = kit.name, colorIndex = kit.colorIndex, size = 28.dp)
                    Text(kit.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Text(stringResource(Res.string.game_kit_used), style = MaterialTheme.typography.bodyMedium)
                    Checkbox(checked = kit.used, onCheckedChange = null)
                }
            }
        }
    }
}
