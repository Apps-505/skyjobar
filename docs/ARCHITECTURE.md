# Architecture de Skyjobar

L'architecture reprend celle de papayo-reloaded ([ADR 0001](adr/0001-reprise-de-papayo-reloaded.md)).

```
app (Android)    ──► shared (écrans, thème, textes) ──► domain (règles du jeu)
web (navigateur) ──►
```

- `domain` ne dépend de rien : ni Android, ni bibliothèque. Tests lancés sur la JVM et en WebAssembly.
- `shared` n'utilise aucune API d'Android ni de Java dans son code commun. L'interface entière part de `App()`.
- `web` ne contient que le point d'entrée du navigateur, la page et ses fichiers (voir « Version web »).
- `app` ne contient que le point d'entrée Android et les tests qui ont besoin d'Android (captures Roborazzi).

## Principe de calcul

La base n'enregistre que ce qui est saisi. Totaux, paliers, kits, éliminations et classement sont toujours recalculés par `domain` : corriger une manche corrige donc tout le reste.

## Contenu actuel de `domain`

| Élément | Rôle |
|---|---|
| `GameLimits` | Nombre de joueurs, limite de points valide, scores possibles d'une manche |
| `GameSettings`, `GameEnd`, `Variants` | Réglages d'une partie ; refusent une valeur invalide |
| `GameMode` | Modes prêts à jouer |
| `RoundInput` → `PlayerRound` | Saisie d'une manche, puis son résultat par joueur (score retenu, correction, élimination) |
| `RoundScorer` | Contrôle d'une saisie et calcul d'une manche, dans l'ordre des règles |
| `GameEngine` → `GameProgress` | Rejoue les manches et les changements de paramètres : totaux, éliminations, kits, fin de partie |
| `Ranking` | Classement, éliminés et ex æquo compris |
| `SavedGame`, `GameLifecycle` | Partie enregistrée, partie en cours, état de fin |
| `GameEditing` | Modification et reprise d'une partie : contrôles, changement à enregistrer |
| `PlayerStats`, `ValueSummary`, `RoundBins` | Statistiques d'un joueur, recalculées à partir des parties |

## Données

- Base **Room 3** dans `shared/data/db`, commune à Android et au web ([ADR 0002](adr/0002-room-3-et-koin.md)). Schéma version 2, exporté dans `shared/schemas/` et enregistré dans le dépôt : la CI échoue s'il n'est pas à jour.
- Les dépôts (`shared/data/repository`) sont la seule entrée des écrans. Chaque écriture se fait dans une transaction, après contrôle par `domain` ; une opération refusée lève une `IllegalArgumentException` et ne laisse rien.
- Une modification en cours de partie est une ligne de `setup_changes`, valable à partir d'une manche. Les réglages de départ et les manches jouées ne sont jamais réécrits.
- Kits utilisés (`used_kits`) : seulement ceux de la manche en cours, effacés quand elle est validée.
- Derniers réglages et derniers joueurs : `last_settings` et `last_players`.
- Sauvegarde (`shared/data/backup`, [ADR 0003](adr/0003-sauvegarde-json.md)) : `BackupMapper` lit et vérifie un fichier, `BackupWriter` le construit, `BackupRepository` exporte et importe en une transaction. `GameRepository.finishedGames` signale chaque fin de partie enregistrée.
- Ce qui dépend de la plateforme : `BackupFileStore` (lecture et écriture), `rememberBackupLaunchers` (choix d'un fichier, partage) et `PlatformFeatures` (type de sauvegarde possible).
- Android vide un document avant de l'écrire : `BackupFiles` garde donc d'abord la nouvelle sauvegarde dans l'appli (`PendingBackup`). Écriture refusée : la précédente est remise ; appli arrêtée au milieu : `MainActivity` termine l'écriture au démarrage suivant.
- Injection par Koin : `repositoryModule` (commun) et `dataModule` (base, fichiers et particularités d'Android) ; `KoinModulesTest` vérifie le câblage.
- Tests : conversions sur la JVM (`app/src/test`), base réelle sur émulateur (`app/src/androidTest`, job `instrumented` de la CI).

## Interface

- Navigation (`shared/ui/navigation`) : trois onglets (Accueil, Historique, Joueurs), puis Nouvelle partie, Partie, Saisie d'une manche (la même destination sert à corriger), Modifier la partie et Statistiques d'un joueur.
- Un dossier par écran dans `shared/feature` (`home`, `newgame`, `game`, `round`, `editgame`, `history`, `players`, `stats`, `rules`) : un ViewModel qui publie un état, un écran sans logique qui reçoit cet état et ses actions. La conversion d'une partie en état affiché est une fonction pure (`HomeUiMapper`, `GameUiMapper`), de même que la lecture d'une saisie (`RoundEntryLogic`, `EditGameLogic`), qui s'appuie sur `RoundScorer` et `GameEditing`.
- `feature/backup` : sauvegarde de fin de partie, affichée par `App()` par-dessus tous les écrans. Le menu, le rappel et l'import sont dans `feature/home`.
- `feature/seats` : joueurs autour de la table, commun à Nouvelle partie et à Modifier la partie.
- `EndRequest` décide ce qu'il faut demander avant de reprendre ou de copier une partie dont la fin est atteinte.
- Injection des ViewModels : `viewModelModule`.
- Thème (`shared/ui/theme`) : palette propre, prune et ambre, claire ou sombre selon le choix fait dans l'appli (par défaut, celui du téléphone). Les couleurs dynamiques d'Android ne sont pas utilisées : elles remplaceraient cette palette.
- Polices : Space Grotesk pour les titres et les scores, Inter pour le reste.
- Icônes des joueurs (`shared/ui/icons`) : images et catalogue générés par `tools/player-icons`. Un identifiant d'icône est enregistré avec le joueur : ne jamais le renommer ni le retirer.
- Textes : ressources Compose (`composeResources/values` en anglais, `values-fr` en français), contrôlées par `StringResourcesTest`.

## Tests des écrans

- Captures Roborazzi de chaque écran, et `AppFlowTest` : un parcours complet dans la vraie application, base comprise, sur la JVM.
- Un champ de saisie dans une fenêtre bloque Robolectric : l'outil de test redemande sans fin une mise en page. Une telle fenêtre se teste donc sur l'émulateur (`NewPlayerDialogTest`, `EndDialogTest`), et la capture porte sur son contenu seul.

## Version web

Décisions : [ADR 0004](adr/0004-version-web.md) et [ADR 0005](adr/0005-telephones-simules.md).

- **Démarrage** (`web/…/Main.kt`) : `DatabaseGate` ouvre la base avant l'appli, ou affiche `DatabaseErrorScreen`.
- **Base** : même Room que sur Android, avec SQLite en WebAssembly dans un worker (`web/worker`), enregistrée dans le stockage privé du site (OPFS). Le site doit être servi avec les en-têtes de `_headers`, sinon la base ne s'ouvre pas.
- **Navigateur** : `skyjobar-web.js` regroupe ce qui passe par ses API (fichiers, installation, protection des données, mise à jour). Kotlin l'appelle par `SkyjobarWebApi` ; `WebPlatformFeatures` en fait un `PlatformFeatures`.
- **Affichage perdu** : Compose ne rétablit pas un contexte WebGL coupé par le navigateur, et l'écran resterait blanc. `skyjobar-web.js` recharge alors la page.
- **Hors ligne** (`sw.js`) : à la compilation, la liste des fichiers et une empreinte de leur contenu sont écrites dans le site. Une nouvelle empreinte signale une nouvelle version, donc le bandeau.
- **Adresse** : `bindToBrowserNavigation` relie la navigation à l'historique du navigateur. Il est appelé une fois le graphe créé, sinon l'écran indiqué par l'adresse est perdu au rechargement.
- **Version** : `AppInfo.VERSION`, générée depuis `skyjobar.version` (`gradle.properties`).
- **Tests** : `web/smoke/smoke.mjs` (démarrage, base gardée, fichiers hors ligne, base refusée, affichage coupé) à chaque passage de `web.yml` ; `web/smoke/phones` joue une partie complète sur téléphones simulés, à la demande.
- **Mise en ligne** (`web.yml`) : Cloudflare Pages. Release : `skyjobar.pages.dev` ; `main` : `main.skyjobar.pages.dev` ; PR : `pr-<numéro>.skyjobar.pages.dev`. Deux jobs : `web` construit et teste le site, `deploy` met en ligne ce même site.

## Publication

`release.yml` appelle le workflow commun `release-android.yml` du repo standards à la publication d'une Release. Lancé à la main, ou par une PR qui le modifie, c'est un essai à blanc : les APK sont dans les artefacts. Procédure, clés de signature et Dependabot : [README](../README.md#versions-et-releases).
