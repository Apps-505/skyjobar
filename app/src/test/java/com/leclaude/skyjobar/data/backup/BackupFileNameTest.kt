package com.leclaude.skyjobar.data.backup

import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import org.junit.Test
import kotlin.test.assertEquals

class BackupFileNameTest {
    @Test
    fun nameContainsTheLocalDate() {
        // 21/12/2026 23:30 UTC : déjà le 22 à Paris.
        val now = 1_797_895_800_000L
        assertEquals("skyjobar-2026-12-21.json", backupFileName(now, TimeZone.UTC))
        val paris = TimeZoneContext.System.get("Europe/Paris")
        assertEquals("skyjobar-2026-12-22.json", backupFileName(now, paris))
    }
}
