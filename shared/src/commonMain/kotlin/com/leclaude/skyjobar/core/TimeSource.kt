package com.leclaude.skyjobar.core

import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** Heure courante en millisecondes ; remplaçable dans les tests. */
fun interface TimeSource {
    fun now(): Long
}

/** Horloge du système. */
class SystemTimeSource : TimeSource {
    @OptIn(ExperimentalTime::class)
    override fun now(): Long = Clock.System.now().toEpochMilliseconds()
}
