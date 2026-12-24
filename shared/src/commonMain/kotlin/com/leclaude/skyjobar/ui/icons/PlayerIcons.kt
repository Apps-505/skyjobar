package com.leclaude.skyjobar.ui.icons

import androidx.compose.runtime.compositionLocalOf
import org.jetbrains.compose.resources.DrawableResource
import kotlin.random.Random

/** Catégories du sélecteur d'icônes, dans l'ordre des onglets. */
enum class PlayerIconCategory { ANIMALS, PLANTS, OBJECTS }

/**
 * Une icône de joueur (Fluent Emoji, style Flat).
 *
 * @property id identifiant enregistré avec le joueur et dans les sauvegardes : ne change jamais.
 * @property keywords noms et mots-clés français et anglais, pour la recherche.
 */
data class PlayerIcon(
    val id: String,
    val category: PlayerIconCategory,
    val nameFr: String,
    val nameEn: String,
    val keywords: String,
    val drawable: DrawableResource,
)

/** Icônes de joueurs : recherche et tirage au hasard (voir docs/REGLES.md, « Icônes des joueurs »). */
object PlayerIcons {
    val all: List<PlayerIcon> get() = playerIconCatalog

    private val byId: Map<String, PlayerIcon> by lazy { all.associateBy { it.id } }
    private val searchText: Map<String, String> by lazy { all.associate { it.id to normalize(it.keywords) } }

    fun find(id: String?): PlayerIcon? = id?.let(byId::get)

    /** Tirage au hasard parmi les icônes qu'aucun joueur n'a ; si toutes sont prises, parmi toutes. */
    fun randomId(used: Collection<String?>, random: Random = Random.Default): String {
        val taken = used.filterNotNull().toSet()
        val free = all.filter { it.id !in taken }
        return free.ifEmpty { all }.random(random).id
    }

    /**
     * Icônes d'une catégorie ; avec une recherche, icônes de toutes les catégories dont les noms ou mots-clés
     * (français et anglais) contiennent chaque mot cherché, sans tenir compte des majuscules ni des accents.
     */
    fun search(query: String, category: PlayerIconCategory): List<PlayerIcon> {
        val words = normalize(query).split(' ').filter { it.isNotEmpty() }
        return if (words.isEmpty()) {
            all.filter { it.category == category }
        } else {
            all.filter { icon -> words.all { it in searchText.getValue(icon.id) } }
        }
    }

    /** Minuscules sans accents ni ponctuation. */
    fun normalize(text: String): String = text.lowercase()
        .map { accents[it] ?: it.toString() }
        .joinToString("")
        .map { if (it.isLetterOrDigit()) it else ' ' }
        .joinToString("")

    private val accents: Map<Char, String> = mapOf(
        'à' to "a", 'â' to "a", 'ä' to "a", 'á' to "a", 'ã' to "a",
        'é' to "e", 'è' to "e", 'ê' to "e", 'ë' to "e",
        'î' to "i", 'ï' to "i", 'í' to "i",
        'ô' to "o", 'ö' to "o", 'ó' to "o", 'õ' to "o",
        'ù' to "u", 'û' to "u", 'ü' to "u", 'ú' to "u",
        'ç' to "c", 'ñ' to "n", 'ÿ' to "y", 'œ' to "oe", 'æ' to "ae",
    )
}

/** Icône de chaque joueur, par nom (les noms sont uniques) : fournie par l'application à toutes les pastilles. */
val LocalPlayerIcons = compositionLocalOf<Map<String, String>> { emptyMap() }
