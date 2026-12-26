# 0006. Essai dans Safari sur Mac

- Statut : Acceptée (complète l'[ADR 0005](0005-telephones-simules.md))
- Date : 2026-12-26

## Contexte

Dans Safari 27.2, la version web plantait à « Nouveau joueur ». Les essais étaient verts : l'iPhone simulé des machines de GitHub a Safari 26.2, plus ancien. Le Safari de leurs Mac est, lui, à jour. Essai mis au point dans papayo-reloaded (son ADR 0028).

## Décision

Accord du propriétaire (2026-12-26) :

- **Un essai de plus dans `phones.yml`** : la même partie complète dans Safari sur Mac (job « Safari sur Mac », `web/smoke/phones/mac.mjs`), fenêtre étroite et souris. Case « Essai dans Safari sur Mac ».
- **Quand** : comme l'iPhone, qu'il complète sans le remplacer.
- **Contrôle de l'image** : à chaque capture, l'essai lit les points dessinés par l'appli et échoue si l'écran est vide. Le scénario seul lit l'arbre d'accessibilité, présent même quand rien n'est dessiné.
- **Pas bloquant sans machine** : si GitHub n'attribue aucun Mac, l'agent relance une fois, puis continue et le signale. Un échec de la partie, lui, bloque.

## Conséquences

- Pas de simulateur à démarrer.
- Machine `macos-26` (ARM) : dans papayo-reloaded, l'affichage de Safari était coupé en boucle sur les Mac Intel. Ces Mac ARM manquent parfois.
- Pour lire l'image, l'essai demande au navigateur de garder le dessin (`preserveDrawingBuffer`), ce que le site publié ne fait pas.
- Non couvert : le toucher, le clavier de l'iPhone et l'installation sur l'écran d'accueil.
