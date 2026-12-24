package com.leclaude.skyjobar.testing

import com.leclaude.skyjobar.ui.format.DateNames

/** Noms des mois et des jours pour les tests, sans lire les ressources. */
object TestDateNames {
    val ENGLISH = DateNames(
        monthsShort = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"),
        weekdaysShort = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"),
    )
}
