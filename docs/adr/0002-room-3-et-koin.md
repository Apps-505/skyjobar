# 0002. Room 3 et Koin

- Statut : Acceptée
- Date : 2026-12-24

## Contexte

Les parties doivent être enregistrées sur Android et, à l'étape 4, dans le navigateur. Le propriétaire demande de réutiliser au maximum papayo-reloaded.

## Décision

- **Room 3** (AndroidX, multiplateforme) dans `shared`, avec le pilote SQLite d'Android. Le pilote du navigateur viendra à l'étape 4.
- **Koin** pour l'injection de dépendances, dans le code commun.
- Dépôts, structure des tables, icônes et tests repris de papayo-reloaded, sans ce qui est propre au Papayoo.
- Le schéma part de la version 1, avec les réglages de Skyjobar. Il contient dès maintenant les changements en cours de partie, pour éviter une migration à la fin de l'étape 3.

## Conséquences

- La CI lance les tests de la base sur un émulateur, sauf quand la PR ne peut pas l'affecter (`.github/portee-ci.txt`).
- Tout changement du schéma demande une migration testée.
- Alternative écartée : n'enregistrer que les réglages en vigueur. Les manches déjà jouées changeraient alors de règles après une modification.
