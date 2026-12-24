# Architecture de Skyjobar

L'architecture reprend celle de papayo-reloaded ([ADR 0001](adr/0001-reprise-de-papayo-reloaded.md)).

```
app (Android) ──► shared (écrans, thème, textes) ──► domain (règles du jeu)
web (étape 4) ──►
```

- `domain` ne dépend de rien : ni Android, ni bibliothèque. Tests lancés sur la JVM et en WebAssembly.
- `shared` n'utilise aucune API d'Android ni de Java dans son code commun. L'interface entière part de `App()`.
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

## Données

- Base **Room 3** dans `shared/data/db`, commune à Android et au web ([ADR 0002](adr/0002-room-3-et-koin.md)). Schéma version 1, exporté dans `shared/schemas/` et enregistré dans le dépôt : la CI échoue s'il n'est pas à jour.
- Les dépôts (`shared/data/repository`) sont la seule entrée des écrans. Chaque écriture se fait dans une transaction, après contrôle par `domain` ; une opération refusée lève une `IllegalArgumentException` et ne laisse rien.
- Une modification en cours de partie est une ligne de `setup_changes`, valable à partir d'une manche. Les réglages de départ et les manches jouées ne sont jamais réécrits.
- Kits utilisés (`used_kits`) : seulement ceux de la manche en cours, effacés quand elle est validée.
- Derniers réglages et derniers joueurs : `last_settings` et `last_players`.
- Injection par Koin : `repositoryModule` (commun) et `dataModule` (base Android) ; `KoinModulesTest` vérifie le câblage.
- Tests : conversions sur la JVM (`app/src/test`), base réelle sur émulateur (`app/src/androidTest`, job `instrumented` de la CI).

## Interface

- Thème (`shared/ui/theme`) : palette propre, prune et ambre, claire ou sombre selon le téléphone. Les couleurs dynamiques d'Android ne sont pas utilisées : elles remplaceraient cette palette.
- Polices : Space Grotesk pour les titres et les scores, Inter pour le reste.
- Icônes des joueurs (`shared/ui/icons`) : images et catalogue générés par `tools/player-icons`. Un identifiant d'icône est enregistré avec le joueur : ne jamais le renommer ni le retirer.
- Textes : ressources Compose (`composeResources/values` en anglais, `values-fr` en français), contrôlées par `StringResourcesTest`.

## Ajouté plus tard

- Étape 3 (suite) : navigation, écrans, statistiques.
- Étape 4 : module `web`, sauvegarde, mise en ligne.
