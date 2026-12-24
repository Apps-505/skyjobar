# Skyjobar

Application pour **compter les points au Skyjo**, avec des variantes maison. Android d'abord, puis version web installable, utilisable hors ligne.

> État actuel : une partie se joue de bout en bout (création, saisie, classement, correction, fin). L'historique complet, les statistiques et la modification en cours de partie arrivent ensuite.

## Avancement

| Étape | Contenu | État |
|---|---|---|
| 1. Socle | Structure, règles des agents, CI | En place |
| 2. Calcul des scores | Toutes les règles et leurs tests | En place |
| 3. Appli complète | Joueurs, parties, modes, saisie, classement, correction, rappel des règles, graphe, historique, statistiques | En cours (partie jouable ; restent historique, statistiques et modification en cours de partie) |
| 4. Sauvegarde et web | Export, import, version web hors ligne et installable | À faire |

## Prérequis

JDK 17, SDK Android 37.1. Appareil ou émulateur : Android 12 (API 31) minimum.

## Commandes

```bash
./gradlew assembleDebug                      # APK de debug : app/build/outputs/apk/debug/
./gradlew :domain:allTests                   # tests des règles (JVM et WebAssembly)
./gradlew :domain:koverHtmlReport            # couverture : domain/build/reports/kover/html/
./gradlew :app:verifyRoborazziDebug          # tests unitaires et d'écran (comparaison aux références)
./gradlew :app:recordRoborazziDebug          # tests d'écran (nouvelles références)
./gradlew connectedDebugAndroidTest          # tests de la base et de la fenêtre « Nouveau joueur » (appareil ou émulateur)
./gradlew :shared:compileKotlinWasmJs        # le code commun compile pour le web
./gradlew ktlintCheck detekt lintDebug       # style et analyse statique
CI=true ./gradlew assembleDebug              # comme la CI : les avertissements du compilateur sont bloquants
```

Sans ordinateur : chaque passage de la CI produit un APK de debug, dans l'onglet **Actions** de GitHub (artefact `skyjobar-debug-apk`).

## Organisation du code

```
domain/   Kotlin Multiplatform (JVM + WebAssembly) : règles du jeu
shared/   Kotlin Multiplatform (Android + WebAssembly), Compose Multiplatform : base Room, dépôts, écrans, thème, textes
app/      Application Android : point d'entrée, tests d'écran, tests de la base
tools/    Générateur des icônes de joueurs
```

Guide utilisateur : [docs/GUIDE.md](docs/GUIDE.md). Règles fonctionnelles, qui font foi : [docs/REGLES.md](docs/REGLES.md). Choix techniques : [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md). Règles de travail des agents : [AGENTS.md](AGENTS.md).

## Licence

Tous droits réservés : voir [`LICENSE`](LICENSE). Les polices Inter et Space Grotesk sont sous licence OFL, les icônes Fluent Emoji (Microsoft) et leurs mots-clés emojibase sous licence MIT ([docs/licenses/](docs/licenses/)).
