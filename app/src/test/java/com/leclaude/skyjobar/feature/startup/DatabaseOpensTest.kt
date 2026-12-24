package com.leclaude.skyjobar.feature.startup

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

class DatabaseOpensTest {

    @Test
    fun `a slow database still opens`() = runTest {
        assertTrue(databaseOpens(75.seconds) { delay(60.seconds) })
    }

    @Test
    fun `an error is reported`() = runTest {
        assertFalse(databaseOpens(75.seconds) { error("OpfsDb is not a constructor") })
    }

    @Test
    fun `a database that never answers is reported`() = runTest {
        assertFalse(databaseOpens(75.seconds) { awaitCancellation() })
    }
}
