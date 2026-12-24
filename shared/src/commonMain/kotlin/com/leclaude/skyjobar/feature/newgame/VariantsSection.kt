package com.leclaude.skyjobar.feature.newgame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.Variants
import com.leclaude.skyjobar.feature.rules.VariantInfo
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.new_game_variants
import com.leclaude.skyjobar.resources.new_game_variants_counted
import com.leclaude.skyjobar.resources.new_game_variants_reminded
import com.leclaude.skyjobar.resources.variant_gambler_last_turn
import com.leclaude.skyjobar.resources.variant_needs_limit
import com.leclaude.skyjobar.ui.components.ChoiceRow
import com.leclaude.skyjobar.ui.components.SectionTitle
import com.leclaude.skyjobar.ui.format.score
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Variantes : celles que l'appli compte, puis celles qu'elle rappelle seulement. */
@Composable
fun VariantsSection(settings: GameSettings, onVariants: (Variants) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(Res.string.new_game_variants))
        GroupTitle(Res.string.new_game_variants_counted)
        CountedVariants(settings, onVariants)
        GroupTitle(Res.string.new_game_variants_reminded)
        RemindedVariants(settings.variants, onVariants)
    }
}

@Composable
private fun GroupTitle(text: StringResource) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun CountedVariants(settings: GameSettings, onVariants: (Variants) -> Unit) {
    val variants = settings.variants
    // Sauvetage et Survie dépendent de la limite de points.
    val hasLimit = settings.pointLimit != null
    Card(shape = RoundedCornerShape(16.dp)) {
        VariantRow(VariantInfo.CLOSING_BONUS, variants.closingBonus) { onVariants(variants.copy(closingBonus = it)) }
        HorizontalDivider()
        VariantRow(VariantInfo.RESCUE, variants.rescue, hasLimit) { onVariants(variants.copy(rescue = it)) }
        HorizontalDivider()
        VariantRow(VariantInfo.MILESTONES, variants.milestoneBonus != null) { on ->
            onVariants(variants.copy(milestoneBonus = if (on) Variants.DEFAULT_MILESTONE_BONUS else null))
        }
        variants.milestoneBonus?.let { bonus ->
            ChoiceRow(
                options = Variants.MILESTONE_BONUSES.map { it to score(it) },
                selected = bonus,
                onSelect = { onVariants(variants.copy(milestoneBonus = it)) },
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
            )
        }
        HorizontalDivider()
        VariantRow(VariantInfo.SURVIVAL, variants.survival, hasLimit) { onVariants(variants.copy(survival = it)) }
        HorizontalDivider()
        VariantRow(VariantInfo.RESCUE_KIT, variants.rescueKit) { onVariants(variants.copy(rescueKit = it)) }
    }
}

@Composable
private fun RemindedVariants(variants: Variants, onVariants: (Variants) -> Unit) {
    Card(shape = RoundedCornerShape(16.dp)) {
        VariantRow(VariantInfo.IDENTICAL_ROW, variants.identicalRow) { onVariants(variants.copy(identicalRow = it)) }
        HorizontalDivider()
        VariantRow(VariantInfo.STRAIGHT, variants.straight) { onVariants(variants.copy(straight = it)) }
        HorizontalDivider()
        VariantRow(VariantInfo.GAMBLER, variants.gambler) { onVariants(variants.copy(gambler = it)) }
        if (variants.gambler) {
            VariantSwitch(
                title = stringResource(Res.string.variant_gambler_last_turn),
                description = null,
                checked = variants.gamblerOnLastTurn,
                onChecked = { onVariants(variants.copy(gamblerOnLastTurn = it)) },
            )
        }
        HorizontalDivider()
        VariantRow(VariantInfo.DOUBLE_DISCARD, variants.doubleDiscard) {
            onVariants(variants.copy(doubleDiscard = it))
        }
    }
}

/** Interrupteur d'une variante ; [available] faux : sans effet dans cette partie, faute de limite de points. */
@Composable
private fun VariantRow(info: VariantInfo, checked: Boolean, available: Boolean = true, onChecked: (Boolean) -> Unit) {
    VariantSwitch(
        title = stringResource(info.title),
        description = stringResource(if (available) info.description else Res.string.variant_needs_limit),
        checked = checked && available,
        onChecked = onChecked,
        enabled = available,
    )
}

@Composable
internal fun VariantSwitch(
    title: String,
    description: String?,
    checked: Boolean,
    onChecked: (Boolean) -> Unit,
    enabled: Boolean = true,
    contentPadding: Dp = 14.dp,
) {
    Row(
        modifier = Modifier
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChecked)
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            description?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}
