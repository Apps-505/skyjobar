package com.leclaude.skyjobar.data.db

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert

/** Joueurs et réglages de la dernière partie créée, proposés pour la suivante. */
@Dao
abstract class LastSetupDao {
    @Query("SELECT * FROM last_settings WHERE id = $SINGLE_ROW_ID")
    abstract suspend fun settings(): LastSettingsEntity?

    @Query("SELECT player_id FROM last_players ORDER BY seat")
    abstract suspend fun players(): List<Long>

    @Upsert
    abstract suspend fun saveSettings(entity: LastSettingsEntity)

    @Query("DELETE FROM last_players")
    abstract suspend fun deletePlayers()

    @Insert
    abstract suspend fun insertPlayers(players: List<LastPlayerEntity>)

    @Transaction
    open suspend fun save(settings: SettingsColumns, players: List<Long>) {
        saveSettings(LastSettingsEntity(settings = settings))
        deletePlayers()
        insertPlayers(players.mapIndexed(::LastPlayerEntity))
    }
}
