# Skyjobar

Application pour **compter les points au Skyjo**, avec des variantes maison. Android d'abord, puis version web installable, utilisable hors ligne.

> **En stand-by depuis le 2026-12-26** : l'appli n'évolue plus et ses dépendances ne sont plus mises à jour chaque semaine (Dependabot en pause, sauf correctif de sécurité). Pour reprendre, supprimer les lignes `open-pull-requests-limit: 0` de `.github/dependabot.yml` et ce paragraphe.

> État actuel : une partie se joue de bout en bout (création, saisie, classement, correction, fin). Historique, statistiques et modification en cours de partie sont en place. La sauvegarde et la version web aussi. Aucune version n'est encore publiée.

## Avancement

| Étape | Contenu | État |
|---|---|---|
| 1. Socle | Structure, règles des agents, CI | En place |
| 2. Calcul des scores | Toutes les règles et leurs tests | En place |
| 3. Appli complète | Joueurs, parties, modes, saisie, classement, correction, rappel des règles, graphe, historique, statistiques | En place |
| 4. Sauvegarde et web | Export, import, sauvegarde automatique en fin de partie | En place |
| | Version web hors ligne et installable | En place |
| | Publication des versions par une Release GitHub | En place |

## Prérequis

JDK 17, SDK Android 37.1. Appareil ou émulateur : Android 12 (API 31) minimum.

## Commandes

```bash
./gradlew assembleDebug                      # APK de debug : app/build/outputs/apk/debug/
./gradlew :domain:allTests                   # tests des règles (JVM et WebAssembly)
./gradlew :domain:koverHtmlReport            # couverture : domain/build/reports/kover/html/
./gradlew :app:verifyRoborazziDebug          # tests unitaires et d'écran (comparaison aux références)
./gradlew :app:recordRoborazziDebug          # tests d'écran (nouvelles références)
./gradlew connectedDebugAndroidTest          # tests de la base et des fenêtres avec saisie (appareil ou émulateur)
./gradlew :web:wasmJsBrowserDistribution     # site : web/build/dist/wasmJs/productionExecutable/
(cd web/smoke && npm ci && npm run smoke)     # test de fumée du site compilé (Chrome installé)
(cd web/smoke/phones && node run.mjs local)  # partie complète, Chrome réglé comme un téléphone
./gradlew kotlinWasmUpgradeYarnLock          # après un changement de dépendance web : versions npm figées
./gradlew ktlintCheck detekt lintDebug       # style et analyse statique
CI=true ./gradlew assembleDebug              # comme la CI : les avertissements du compilateur sont bloquants
```

Sans ordinateur : chaque passage de la CI produit un APK de debug, dans l'onglet **Actions** de GitHub (artefact `skyjobar-debug-apk`).

## Version web

`web.yml` construit et teste le site à chaque PR (job `web`), puis le met en ligne sur Cloudflare Pages (job `deploy`, à relancer seul si Cloudflare est en panne) : <https://skyjobar.pages.dev> pour une Release, <https://main.skyjobar.pages.dev> pour `main`, `https://pr-<numéro>.skyjobar.pages.dev` pour une PR.

La mise en ligne demande deux secrets du dépôt (*Settings › Secrets and variables › Actions*) : `CLOUDFLARE_API_TOKEN` (permission *Account › Cloudflare Pages › Edit*) et `CLOUDFLARE_ACCOUNT_ID`. Sans eux, le site est seulement construit et testé ; il reste téléchargeable dans l'onglet **Actions** (artefact `skyjobar-web`).

`phones.yml` (« Téléphones simulés ») joue une partie complète dans Chrome et dans l'appli sur Android. Avant une publication, la case du même nom ajoute un essai court de Safari (ouverture, ajout de joueurs) sur iPhone et sur Mac. Onglet Actions → *Téléphones simulés* → *Run workflow*, sur la branche de la PR (ADR [0005](docs/adr/0005-telephones-simules.md) et [0006](docs/adr/0006-test-safari-minimal.md)).

## Organisation du code

```
domain/   Kotlin Multiplatform (JVM + WebAssembly) : règles du jeu
shared/   Kotlin Multiplatform (Android + WebAssembly), Compose Multiplatform : base Room, dépôts, écrans, thème, textes
app/      Application Android : point d'entrée, tests d'écran, tests de la base
web/      Version web : point d'entrée, page, mode hors ligne, tests dans le navigateur
tools/    Générateur des icônes de joueurs
```

Guide utilisateur : [docs/GUIDE.md](docs/GUIDE.md). Règles fonctionnelles, qui font foi : [docs/REGLES.md](docs/REGLES.md). Choix techniques : [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md). Règles de travail des agents : [AGENTS.md](AGENTS.md).

## Versions et Releases

- `versionCode` : nombre de commits, calculé par la CI. `versionName` : l'étiquette de la Release ; entre deux Releases, `skyjobar.version` dans `gradle.properties`.

1. Un agent prépare la version : section « Non publié » du CHANGELOG passée sous son numéro, `skyjobar.version` mis à ce numéro.
2. Sur GitHub, *Releases* → *Draft a new release* : créer l'étiquette `vX.Y.Z`, *Generate release notes*, puis *Publish release*. `release.yml` vérifie, compile et joint les APK ; `web.yml` met la version web en production. Une pré-version (*Set as a pre-release*) reçoit les APK mais n'est pas mise en ligne.

Avant de publier, l'agent lance `phones.yml` sur `main` avec la case « Avant publication ». Puis, sur un vrai iPhone si possible (5 minutes, version de test) :

- ajouter des joueurs au clavier, faire défiler « Nouvelle partie » et saisir une manche ;
- ajouter l'appli à l'écran d'accueil, puis l'ouvrir en mode avion : la partie est toujours là ;
- enregistrer la sauvegarde proposée en fin de partie.

Procédure détaillée : [README du repo standards](https://github.com/Apps-505/standards#publier-une-version-depuis-un-téléphone).

### Signature

- **Clé de test** : secrets de l'organisation `DEBUG_KEYSTORE_BASE64` et `DEBUG_KEYSTORE_PASSWORD`, à rendre accessibles à ce dépôt. Un nouvel APK s'installe alors par-dessus le précédent sans perdre les données. Sans eux, la CI de `main` et `release.yml` échouent ; une PR est compilée avec une clé jetable.
- **Clé de publication** : secrets du dépôt `RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`. Sans eux, seul l'APK de test est joint à la Release.

### Dépendances

Dependabot propose chaque semaine une PR pour Gradle, une pour les actions GitHub et une par dossier npm (`web/worker`, `web/smoke`). Sans version majeure, elle est fusionnée quand la CI est verte (`dependabot-automerge.yml`), puis `dependabot-apres-fusion.yml` relance la CI et la version de test web sur `main`. Avec une majeure, ou rouge, elle attend le propriétaire.

## Confidentialité

Aucune donnée collectée : [PRIVACY.md](PRIVACY.md).

## Licence

Tous droits réservés : voir [`LICENSE`](LICENSE). Les polices Inter et Space Grotesk sont sous licence OFL, les icônes Fluent Emoji (Microsoft) et leurs mots-clés emojibase sous licence MIT ([docs/licenses/](docs/licenses/)).
