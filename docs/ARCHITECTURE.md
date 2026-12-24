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

La base n'enregistrera que ce qui est saisi. Totaux, paliers, kits, éliminations et classement sont toujours recalculés par `domain` : corriger une manche corrige donc tout le reste.

## Contenu actuel de `domain`

| Élément | Rôle |
|---|---|
| `GameLimits` | Nombre de joueurs, limite de points valide, scores possibles d'une manche |
| `GameSettings`, `GameEnd`, `Variants` | Réglages d'une partie ; refusent une valeur invalide |
| `GameMode` | Modes prêts à jouer |
| `RoundInput` → `RoundResult` | Saisie d'une manche, puis son résultat par joueur (score retenu, correction, élimination, kits) |
| `RoundScorer` | Calcul d'une manche, dans l'ordre des règles |
| `GameEngine` | Rejoue toutes les manches : totaux, éliminations, fin de partie |
| `Ranking` | Classement, ex æquo, gagnants |

Une correction peut rendre une manche suivante incalculable : joueur de nouveau en jeu sans score saisi, ou partie finie plus tôt. `GameEngine` s'arrête alors à cette manche et la signale (`GameState.invalidRound`), sans rien deviner.

## Interface

- Thème (`shared/ui/theme`) : palette propre, prune et ambre, claire ou sombre selon le téléphone. Les couleurs dynamiques d'Android ne sont pas utilisées : elles remplaceraient cette palette.
- Polices : Space Grotesk pour les titres et les scores, Inter pour le reste.
- Textes : ressources Compose (`composeResources/values` en anglais, `values-fr` en français), contrôlées par `StringResourcesTest`.

## Ajouté plus tard

- Étape 3 : base Room, Koin, navigation, tests sur émulateur dans la CI.
- Étape 4 : module `web`, sauvegarde, mise en ligne.
