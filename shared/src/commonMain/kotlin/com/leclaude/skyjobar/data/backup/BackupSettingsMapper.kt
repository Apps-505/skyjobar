package com.leclaude.skyjobar.data.backup

import com.leclaude.skyjobar.data.db.SettingsColumns
import com.leclaude.skyjobar.data.db.SettingsMapper
import com.leclaude.skyjobar.domain.model.GameSettings

/** Réglages d'une partie, dans le fichier et dans le domaine. */
internal object BackupSettingsMapper {

    fun toBackup(settings: GameSettings): BackupGameSettings {
        val columns = SettingsMapper.toColumns(settings)
        return BackupGameSettings(
            pointLimit = columns.pointLimit,
            maxRounds = columns.maxRounds,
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
        )
    }

    fun toDomain(settings: BackupGameSettings): GameSettings = SettingsMapper.toDomain(
        SettingsColumns(
            pointLimit = settings.pointLimit,
            maxRounds = settings.maxRounds,
            closingBonus = settings.closingBonus,
            rescue = settings.rescue,
            milestoneBonus = settings.milestoneBonus,
            survival = settings.survival,
            rescueKit = settings.rescueKit,
            identicalRow = settings.identicalRow,
            straight = settings.straight,
            gambler = settings.gambler,
            gamblerOnLastTurn = settings.gamblerOnLastTurn,
            doubleDiscard = settings.doubleDiscard,
        ),
    )
}
