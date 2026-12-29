import kotlinx.kover.gradle.plugin.dsl.CoverageUnit
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

// Module domaine : Kotlin multiplateforme, sans dépendance à une plateforme.
// Contient les règles de calcul des scores, partagées par l'appli Android et la version web.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kover)
}

kotlin {
    jvmToolchain(17)

    // JVM : consommé par l'appli Android, tests et couverture.
    jvm()

    // Navigateur (WebAssembly) : tests lancés avec Node.js.
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        nodejs()
    }

    sourceSets {
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

kover {
    reports {
        verify {
            rule {
                // Les règles du jeu doivent rester presque entièrement couvertes : lignes, et branches de chaque condition.
                minBound(90)
                minBound(90, CoverageUnit.BRANCH)
            }
        }
    }
}
