package com.leclaude.skyjobar.data.backup

import com.leclaude.skyjobar.data.settings.BackupSettings
import com.leclaude.skyjobar.domain.rules.SavedGame

/**
 * Rappel de sauvegarde, affiché sur l'accueil quand :
 * - il y a des parties, et du nouveau depuis le dernier export (ou aucun export) ;
 * - [INTERVAL_DAYS] jours se sont écoulés depuis le dernier export (ou depuis la première partie) ;
 * - le rappel n'est pas reporté (« Plus tard » le reporte de [SNOOZE_DAYS] jours) ;
 * - la sauvegarde automatique de fin de partie n'est pas active (fichier choisi, sur une plateforme qui la permet).
 */
object BackupReminder {
    const val INTERVAL_DAYS = 30
    const val SNOOZE_DAYS = 7
    const val DAY_MS = 86_400_000L

    /** Jours écoulés depuis le dernier export (null : jamais exporté) si le rappel doit s'afficher, sinon null. */
    fun check(
        now: Long,
        settings: BackupSettings,
        games: List<SavedGame>,
        autoBackupActive: Boolean = false,
    ): Reminder? {
        val lastExport = settings.lastExportAt
        val snoozed = settings.snoozedUntil != null && now < settings.snoozedUntil
        val latestChange = games.maxOfOrNull { maxOf(it.lastActivityAt, it.finish?.at ?: 0L) }
        val since = lastExport ?: games.minOfOrNull { it.createdAt }
        val days = since?.let { ((now - it) / DAY_MS).toInt() } ?: 0
        val nothingNew = latestChange == null || (lastExport != null && latestChange <= lastExport)
        return when {
            autoBackupActive || snoozed || nothingNew || days < INTERVAL_DAYS -> null
            else -> Reminder(daysSinceExport = lastExport?.let { days })
        }
    }

    fun snoozeUntil(now: Long): Long = now + SNOOZE_DAYS * DAY_MS

    /** [daysSinceExport] : null si aucune sauvegarde n'a jamais été faite. */
    data class Reminder(val daysSinceExport: Int?)
}
