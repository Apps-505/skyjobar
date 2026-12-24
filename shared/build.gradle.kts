import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

// Code commun à l'appli Android et à la version web : thème et écrans (Compose Multiplatform).
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    jvmToolchain(17)

    android {
        namespace = "com.leclaude.skyjobar.shared"
        compileSdk {
            version = release(37) {
                minorApiLevel = 1
            }
        }
        minSdk = 31
        // Ressources Compose (textes, polices, icônes) empaquetées pour Android.
        androidResources.enable = true
    }

    // Navigateur (WebAssembly) : la version web arrive à l'étape 4 ; le code commun doit déjà compiler pour cette cible.
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":domain"))
            implementation(libs.compose.mp.runtime)
            implementation(libs.compose.mp.foundation)
            implementation(libs.compose.mp.ui)
            implementation(libs.compose.mp.material3)
            implementation(libs.compose.mp.resources)
        }
    }
}

compose.resources {
    // Classe Res publique : utilisée aussi par les tests de l'appli Android.
    packageOfResClass = "com.leclaude.skyjobar.resources"
    publicResClass = true
}
