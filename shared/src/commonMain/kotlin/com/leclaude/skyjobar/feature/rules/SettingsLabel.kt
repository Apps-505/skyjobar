package com.leclaude.skyjobar.feature.rules

import androidx.compose.runtime.Composable
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.Variants
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.app_name
import com.leclaude.skyjobar.resources.mode_classic
import com.leclaude.skyjobar.resources.settings_no_variant
import com.leclaude.skyjobar.resources.variant_survival
import com.leclaude.skyjobar.ui.format.score
import org.jetbrains.compose.resources.stringResource

/** Nom d'une variante, avec le bonus choisi pour les paliers : « Paliers (−10) ». */
@Composable
fun variantLabel(info: VariantInfo, variants: Variants): String {
    val name = stringResource(info.title)
    val bonus = variants.milestoneBonus
    return if (info == VariantInfo.MILESTONES && bonus != null) "$name (${score(bonus)})" else name
}

/** Réglages en quelques mots : nom du mode, ou variantes actives d'un mode personnalisé. */
@Composable
fun settingsLabel(settings: GameSettings): String {
    val mode = GameMode.entries.firstOrNull { it.settings == settings }
    val variants = VariantInfo.active(settings)
    return when {
        mode != null -> modeName(mode)
        variants.isEmpty() -> stringResource(Res.string.settings_no_variant)
        else -> variants.map { variantLabel(it, settings.variants) }.joinToString(" · ")
    }
}

@Composable
fun modeName(mode: GameMode): String = stringResource(
    when (mode) {
        GameMode.CLASSIC -> Res.string.mode_classic
        GameMode.SKYJOBAR -> Res.string.app_name
        GameMode.SURVIVAL -> Res.string.variant_survival
    },
)
