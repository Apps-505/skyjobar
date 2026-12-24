package com.leclaude.skyjobar.feature.rules

import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.variant_closing_bonus
import com.leclaude.skyjobar.resources.variant_closing_bonus_desc
import com.leclaude.skyjobar.resources.variant_double_discard
import com.leclaude.skyjobar.resources.variant_double_discard_desc
import com.leclaude.skyjobar.resources.variant_gambler
import com.leclaude.skyjobar.resources.variant_gambler_desc
import com.leclaude.skyjobar.resources.variant_identical_row
import com.leclaude.skyjobar.resources.variant_identical_row_desc
import com.leclaude.skyjobar.resources.variant_milestones
import com.leclaude.skyjobar.resources.variant_milestones_desc
import com.leclaude.skyjobar.resources.variant_rescue
import com.leclaude.skyjobar.resources.variant_rescue_desc
import com.leclaude.skyjobar.resources.variant_rescue_kit
import com.leclaude.skyjobar.resources.variant_rescue_kit_desc
import com.leclaude.skyjobar.resources.variant_straight
import com.leclaude.skyjobar.resources.variant_straight_desc
import com.leclaude.skyjobar.resources.variant_survival
import com.leclaude.skyjobar.resources.variant_survival_desc
import org.jetbrains.compose.resources.StringResource

/** Nom et description de chaque variante, pour la création d'une partie et le rappel des règles. */
enum class VariantInfo(val title: StringResource, val description: StringResource) {
    CLOSING_BONUS(Res.string.variant_closing_bonus, Res.string.variant_closing_bonus_desc),
    RESCUE(Res.string.variant_rescue, Res.string.variant_rescue_desc),
    MILESTONES(Res.string.variant_milestones, Res.string.variant_milestones_desc),
    SURVIVAL(Res.string.variant_survival, Res.string.variant_survival_desc),
    RESCUE_KIT(Res.string.variant_rescue_kit, Res.string.variant_rescue_kit_desc),
    IDENTICAL_ROW(Res.string.variant_identical_row, Res.string.variant_identical_row_desc),
    STRAIGHT(Res.string.variant_straight, Res.string.variant_straight_desc),
    GAMBLER(Res.string.variant_gambler, Res.string.variant_gambler_desc),
    DOUBLE_DISCARD(Res.string.variant_double_discard, Res.string.variant_double_discard_desc),
    ;

    companion object {
        /** Variantes qui ont un effet dans une partie jouée avec [settings]. */
        fun active(settings: GameSettings): List<VariantInfo> {
            val variants = settings.variants
            return entries.filter { info ->
                when (info) {
                    CLOSING_BONUS -> variants.closingBonus
                    RESCUE -> settings.rescueActive
                    MILESTONES -> variants.milestoneBonus != null
                    SURVIVAL -> settings.survivalActive
                    RESCUE_KIT -> variants.rescueKit
                    IDENTICAL_ROW -> variants.identicalRow
                    STRAIGHT -> variants.straight
                    GAMBLER -> variants.gambler
                    DOUBLE_DISCARD -> variants.doubleDiscard
                }
            }
        }
    }
}
