import io.gitlab.arturbosch.detekt.extensions.DetektExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask
import org.jlleitschuh.gradle.ktlint.KtlintExtension

// Fichier de build racine : déclare les plugins sans les appliquer,
// puis applique les outils de qualité (ktlint, detekt) à tous les modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room3) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.kover) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.detekt) apply false
}

val detektKotlinVersion = libs.versions.detektKotlin.get()
val ktlintVersion = libs.versions.ktlint.get()

// En CI (variable CI=true), un avertissement du compilateur est une erreur ; pas en compilation locale.
val compilerWarningsAsErrors = providers.environmentVariable("CI").map(String::toBoolean).orElse(false)

subprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
    apply(plugin = "io.gitlab.arturbosch.detekt")

    tasks.withType<KotlinCompilationTask<*>>().configureEach {
        compilerOptions.allWarningsAsErrors.set(compilerWarningsAsErrors)
    }

    extensions.configure<KtlintExtension> {
        version.set(ktlintVersion)
        // Le code généré (Room, KSP) n'est pas vérifié.
        filter {
            exclude { it.file.path.contains("${File.separator}build${File.separator}") }
        }
    }

    extensions.configure<DetektExtension> {
        buildUponDefaultConfig = true
        config.setFrom(rootProject.file("config/detekt/detekt.yml"))
        // Tous les jeux de sources, y compris ceux des modules multiplateformes (commonMain, wasmJsMain…).
        source.setFrom(fileTree("src") { include("*/kotlin/**", "*/java/**") })
    }

    // detekt embarque son propre compilateur Kotlin : on lui fournit la version
    // avec laquelle il a été compilé, et non celle du projet.
    configurations.matching { it.name == "detekt" }.configureEach {
        resolutionStrategy.eachDependency {
            if (requested.group == "org.jetbrains.kotlin") {
                useVersion(detektKotlinVersion)
            }
        }
    }
}
