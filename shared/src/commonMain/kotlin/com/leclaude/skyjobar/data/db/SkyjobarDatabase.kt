package com.leclaude.skyjobar.data.db

import androidx.room3.AutoMigration
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor

/**
 * Base de l'application. Toute modification du schéma incrémente [version] et fournit une migration
 * (automatique quand Room sait la déduire), testée à partir des schémas exportés dans `shared/schemas/`.
 */
@Database(
    entities = [
        PlayerEntity::class,
        GameEntity::class,
        GamePlayerEntity::class,
        RoundEntity::class,
        RoundScoreEntity::class,
        UsedKitEntity::class,
        LastSettingsEntity::class,
        LastPlayerEntity::class,
        AppSettingsEntity::class,
        SetupChangeEntity::class,
        SetupChangePlayerEntity::class,
    ],
    version = 2,
    exportSchema = true,
    autoMigrations = [
        // 2 : suivi des sauvegardes et restauration au démarrage (colonnes ajoutées aux réglages).
        AutoMigration(from = 1, to = 2),
    ],
)
@ConstructedBy(SkyjobarDatabaseConstructor::class)
abstract class SkyjobarDatabase : RoomDatabase() {
    abstract fun playerDao(): PlayerDao

    abstract fun gameDao(): GameDao

    abstract fun lastSetupDao(): LastSetupDao

    abstract fun settingsDao(): SettingsDao

    companion object {
        const val NAME = "skyjobar.db"
    }
}

/** Constructeur de la base, généré par Room pour chaque plateforme. */
@Suppress("NO_ACTUAL_FOR_EXPECT", "KotlinNoActualForExpect")
expect object SkyjobarDatabaseConstructor : RoomDatabaseConstructor<SkyjobarDatabase> {
    override fun initialize(): SkyjobarDatabase
}
