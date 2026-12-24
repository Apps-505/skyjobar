package com.leclaude.skyjobar.data.db

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface SettingsDao {
    @Query("SELECT * FROM app_settings WHERE id = $SINGLE_ROW_ID")
    fun observe(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = $SINGLE_ROW_ID")
    suspend fun get(): AppSettingsEntity?

    @Upsert
    suspend fun save(settings: AppSettingsEntity)
}
