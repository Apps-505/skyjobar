# Changelog

Toutes les évolutions notables du projet. Format : [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/), versions : [SemVer](https://semver.org/lang/fr/).

## [Non publié]

### Ajouté

- Calcul des scores : fermeture, Coup double, Sauvetage, Paliers, Survie, Kit de secours, fins de partie, classement et modes prêts à jouer.
- Enregistrement des joueurs et des parties, dans la base du téléphone (reprise, copie et modification en cours de partie : pas encore reliées à l'écran).
- Icônes des joueurs : animaux, plantes et objets.
- Accueil : partie en cours, dernières parties, choix du thème.
- Nouvelle partie : joueurs, mode, fin de partie et variantes ; les derniers choix sont proposés de nouveau.
- Partie : classement, kits de secours, courbe de progression, tableau des manches et rappel des règles.
- Saisie d'une manche avec résultat calculé au fur et à mesure, correction et annulation de la dernière manche.

### Projet

- Spécification de la v1 (`docs/REGLES.md`).
- Socle technique : modules `domain`, `shared` et `app`, thème prune et ambre, textes français et anglais, accueil provisoire, CI (ADR 0001).
- Base Room 3, Koin et tests sur émulateur dans la CI (ADR 0002).
