package com.leclaude.skyjobar.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.inter
import com.leclaude.skyjobar.resources.space_grotesk
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.FontResource

@Composable
private fun variableFont(resource: FontResource, weight: FontWeight) = Font(
    resource = resource,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

/** Titres et scores (police variable, graisses 300 à 700). */
val SpaceGrotesk: FontFamily
    @Composable get() = FontFamily(
        variableFont(Res.font.space_grotesk, FontWeight.Normal),
        variableFont(Res.font.space_grotesk, FontWeight.Medium),
        variableFont(Res.font.space_grotesk, FontWeight.Bold),
    )

/** Texte courant (police variable, graisses 100 à 900). */
val Inter: FontFamily
    @Composable get() = FontFamily(
        variableFont(Res.font.inter, FontWeight.Normal),
        variableFont(Res.font.inter, FontWeight.Medium),
        variableFont(Res.font.inter, FontWeight.SemiBold),
        variableFont(Res.font.inter, FontWeight.Bold),
    )

/** Échelle typographique : Space Grotesk pour les titres, Inter pour le reste. */
@Composable
fun skyjobarTypography(): Typography {
    val base = Typography()
    val display = SpaceGrotesk
    val text = Inter

    fun TextStyle.display(weight: FontWeight = FontWeight.Bold) = copy(fontFamily = display, fontWeight = weight)

    fun TextStyle.text(weight: FontWeight? = null) = copy(fontFamily = text, fontWeight = weight ?: fontWeight)
    return Typography(
        displayLarge = base.displayLarge.display(),
        displayMedium = base.displayMedium.display(),
        displaySmall = base.displaySmall.display(),
        headlineLarge = base.headlineLarge.display(),
        headlineMedium = base.headlineMedium.display(),
        headlineSmall = base.headlineSmall.display(),
        titleLarge = base.titleLarge.display(),
        titleMedium = base.titleMedium.display(FontWeight.Medium),
        titleSmall = base.titleSmall.text(FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.text(),
        bodyMedium = base.bodyMedium.text(),
        bodySmall = base.bodySmall.text(),
        labelLarge = base.labelLarge.text(FontWeight.SemiBold),
        labelMedium = base.labelMedium.text(FontWeight.Medium),
        labelSmall = base.labelSmall.text(FontWeight.Medium),
    )
}

/** Chiffres des scores. */
val ScoreTextStyle: TextStyle
    @Composable get() = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold)
