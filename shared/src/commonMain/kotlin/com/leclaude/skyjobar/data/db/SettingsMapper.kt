package com.leclaude.skyjobar.data.db

import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.Variants

/** Conversion des réglages d'une partie en colonnes, et inversement. */
object SettingsMapper {

    fun toColumns(settings: GameSettings): SettingsColumns {
        val variants = settings.variants
        return SettingsColumns(
            pointLimit = settings.pointLimit,
            maxRounds = settings.end.maxRounds,
            closingBonus = variants.closingBonus,
            rescue = variants.rescue,
            milestoneBonus = variants.milestoneBonus,
            survival = variants.survival,
            rescueKit = variants.rescueKit,
            identicalRow = variants.identicalRow,
            straight = variants.straight,
            gambler = variants.gambler,
            gamblerOnLastTurn = variants.gamblerOnLastTurn,
            doubleDiscard = variants.doubleDiscard,
        )
    }

    fun toDomain(columns: SettingsColumns): GameSettings = GameSettings(
        end = columns.pointLimit?.let { GameEnd.PointLimit(it, columns.maxRounds) }
            ?: GameEnd.RoundCount(checkNotNull(columns.maxRounds) { "Ni limite de points ni nombre de manches" }),
        variants = Variants(
            closingBonus = columns.closingBonus,
            rescue = columns.rescue,
            milestoneBonus = columns.milestoneBonus,
            survival = columns.survival,
            rescueKit = columns.rescueKit,
            identicalRow = columns.identicalRow,
            straight = columns.straight,
            gambler = columns.gambler,
            gamblerOnLastTurn = columns.gamblerOnLastTurn,
            doubleDiscard = columns.doubleDiscard,
        ),
    )
}
