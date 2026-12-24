package com.leclaude.skyjobar.data.db

import androidx.room3.ColumnInfo
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(tableName = "players", indices = [Index(value = ["name"], unique = true)])
data class PlayerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    /** Identifiant de l'icône (catalogue `PlayerIcons`). */
    val icon: String,
)

/** Réglages d'une partie, intégrés dans une partie, un changement et les derniers choix (voir `SettingsMapper`). */
data class SettingsColumns(
    /** Limite de points ; null pour une partie en nombre de manches. */
    @ColumnInfo(name = "point_limit") val pointLimit: Int?,
    /** Nombre de manches, facultatif avec une limite de points. */
    @ColumnInfo(name = "max_rounds") val maxRounds: Int?,
    @ColumnInfo(name = "closing_bonus") val closingBonus: Boolean,
    val rescue: Boolean,
    /** Bonus de palier ; null si la variante est désactivée. */
    @ColumnInfo(name = "milestone_bonus") val milestoneBonus: Int?,
    val survival: Boolean,
    @ColumnInfo(name = "rescue_kit") val rescueKit: Boolean,
    @ColumnInfo(name = "identical_row") val identicalRow: Boolean,
    val straight: Boolean,
    val gambler: Boolean,
    @ColumnInfo(name = "gambler_on_last_turn") val gamblerOnLastTurn: Boolean,
    @ColumnInfo(name = "double_discard") val doubleDiscard: Boolean,
)

@Entity(
    tableName = "games",
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["id"],
            childColumns = ["source_game_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("source_game_id")],
)
data class GameEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    /** Dernière utilisation (millisecondes). */
    @ColumnInfo(name = "last_activity_at") val lastActivityAt: Long,
    @ColumnInfo(name = "finished_at") val finishedAt: Long?,
    @ColumnInfo(name = "finished_manually") val finishedManually: Boolean,
    @ColumnInfo(name = "source_game_id") val sourceGameId: Long?,
    @Embedded(prefix = "setting_") val settings: SettingsColumns,
)

/** Place d'un joueur autour de la table. */
@Entity(
    tableName = "game_players",
    primaryKeys = ["game_id", "seat"],
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["id"],
            childColumns = ["game_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PlayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["player_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index(value = ["game_id", "player_id"], unique = true), Index("player_id")],
)
data class GamePlayerEntity(
    @ColumnInfo(name = "game_id") val gameId: Long,
    val seat: Int,
    @ColumnInfo(name = "player_id") val playerId: Long,
)

@Entity(
    tableName = "rounds",
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["id"],
            childColumns = ["game_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PlayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["closer_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index(value = ["game_id", "number"], unique = true), Index("closer_id")],
)
data class RoundEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "game_id") val gameId: Long,
    val number: Int,
    val inherited: Boolean,
    /** Joueur qui a fermé la manche. */
    @ColumnInfo(name = "closer_id") val closerId: Long,
)

/** Score des cartes d'un joueur pour une manche, avant bonus ou doublement. */
@Entity(
    tableName = "round_scores",
    primaryKeys = ["round_id", "player_id"],
    foreignKeys = [
        ForeignKey(
            entity = RoundEntity::class,
            parentColumns = ["id"],
            childColumns = ["round_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PlayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["player_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("player_id")],
)
data class RoundScoreEntity(
    @ColumnInfo(name = "round_id") val roundId: Long,
    @ColumnInfo(name = "player_id") val playerId: Long,
    val cards: Int,
)

/** Kit de secours utilisé pendant la manche en cours. */
@Entity(
    tableName = "used_kits",
    primaryKeys = ["game_id", "player_id"],
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["id"],
            childColumns = ["game_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PlayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["player_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("player_id")],
)
data class UsedKitEntity(
    @ColumnInfo(name = "game_id") val gameId: Long,
    @ColumnInfo(name = "player_id") val playerId: Long,
)

/** Une seule ligne (id 0) : réglages de la dernière partie créée. */
@Entity(tableName = "last_settings")
data class LastSettingsEntity(
    @PrimaryKey val id: Int = SINGLE_ROW_ID,
    @Embedded(prefix = "setting_") val settings: SettingsColumns,
)

/** Joueurs de la dernière partie créée, dans l'ordre. */
@Entity(
    tableName = "last_players",
    foreignKeys = [
        ForeignKey(
            entity = PlayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["player_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("player_id")],
)
data class LastPlayerEntity(@PrimaryKey val seat: Int, @ColumnInfo(name = "player_id") val playerId: Long)

/** Une seule ligne (id 0) : réglages de l'application. */
@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = SINGLE_ROW_ID,
    /** Thème choisi (`ThemeMode`) ; null : suivre le téléphone. */
    @ColumnInfo(name = "theme_mode") val themeMode: String?,
    /** Date de la dernière sauvegarde réussie ; null : aucune. */
    @ColumnInfo(name = "last_export_at") val lastExportAt: Long? = null,
    /** Rappel de sauvegarde reporté jusqu'à cette date. */
    @ColumnInfo(name = "backup_snoozed_until") val backupSnoozedUntil: Long? = null,
    /** Fichier de la sauvegarde automatique de fin de partie (adresse propre à la plateforme) ; null : pas choisi. */
    @ColumnInfo(name = "auto_backup_uri") val autoBackupUri: String? = null,
    /** Sauvegarde proposée en fin de partie (navigateur sans sauvegarde automatique) ; false : « Ne plus proposer ». */
    @ColumnInfo(name = "propose_backup", defaultValue = "1") val proposeBackup: Boolean = true,
    /** La proposition de restaurer une sauvegarde au démarrage a reçu une réponse : elle ne revient plus. */
    @ColumnInfo(name = "restore_offer_done", defaultValue = "0") val restoreOfferDone: Boolean = false,
    /** Le message « Pensez à sauvegarder » (données non protégées par le navigateur) a été montré. */
    @ColumnInfo(name = "storage_warning_shown", defaultValue = "0") val storageWarningShown: Boolean = false,
)

/** Identifiant des tables qui n'ont qu'une ligne. */
const val SINGLE_ROW_ID = 0

/**
 * Changement de paramètres d'une partie commencée, valable à partir de la manche `before_round`
 * (voir `SetupChange`). Les joueurs présents ensuite sont dans `setup_change_players`.
 */
@Entity(
    tableName = "setup_changes",
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["id"],
            childColumns = ["game_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["game_id", "before_round"], unique = true)],
)
data class SetupChangeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "game_id") val gameId: Long,
    @ColumnInfo(name = "before_round") val beforeRound: Int,
    @Embedded(prefix = "setting_") val settings: SettingsColumns,
)

/** Joueur présent après un changement, à sa place autour de la table ; `arrival_score` s'il arrive ou revient. */
@Entity(
    tableName = "setup_change_players",
    primaryKeys = ["change_id", "seat"],
    foreignKeys = [
        ForeignKey(
            entity = SetupChangeEntity::class,
            parentColumns = ["id"],
            childColumns = ["change_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PlayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["player_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index(value = ["change_id", "player_id"], unique = true), Index("player_id")],
)
data class SetupChangePlayerEntity(
    @ColumnInfo(name = "change_id") val changeId: Long,
    val seat: Int,
    @ColumnInfo(name = "player_id") val playerId: Long,
    @ColumnInfo(name = "arrival_score") val arrivalScore: Int?,
)
