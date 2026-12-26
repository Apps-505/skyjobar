# 0006. Test Safari minimal

- Statut : Acceptée (complète l'[ADR 0005](0005-telephones-simules.md))
- Date : 2026-12-26

## Contexte

Safari 27.2 empêchait la version web de dessiner et la faisait planter à « Nouveau joueur ». Le Safari de l'iPhone simulé (26.2) ne le montre pas ; celui des Mac de GitHub, si. Mais y jouer une partie complète coûte trop : les Mac ARM manquent souvent, et le pilote n'arrive pas à faire défiler un long écran.

## Décision

Accord du propriétaire (2026-12-26) :

- **Safari sur iPhone simulé et sur Mac** : l'essai ouvre l'appli, ajoute trois joueurs et s'arrête. Aucune partie complète. Sur Mac, à chaque capture, il lit les points dessinés et échoue si l'écran est vide.
- **Quand** : les deux avant une publication seulement (case « Avant publication » de `phones.yml`, décochée par défaut). Avant de fusionner une PR à risque, l'essai Android suffit ; Chrome est testé à chaque PR qui touche le web.
- **Aucun Mac disponible** : une relance, puis on continue en le signalant au propriétaire. Un échec de l'essai, lui, bloque.
- **À la main, sur un vrai iPhone si possible** : courte liste dans le `README.md`, « Versions et Releases ».

## Conséquences

- Un défaut propre à Safari peut n'apparaître qu'avant la publication.
- Non couvert dans Safari : saisie d'une manche, sauvegarde, rechargement, hors ligne. À vérifier à la main.
- Machine `macos-26` : sur les Mac Intel, l'affichage de Safari est coupé en boucle.
- Pour lire l'image, l'essai demande au navigateur de garder le dessin (`preserveDrawingBuffer`), ce que le site publié ne fait pas.
