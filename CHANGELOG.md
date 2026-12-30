# Changelog

Toutes les évolutions notables du projet. Format : [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/), versions : [SemVer](https://semver.org/lang/fr/).

## [Non publié]

### Ajouté

- Calcul des scores : fermeture, Coup double, Sauvetage, Paliers, Survie, Kit de secours, fins de partie, classement et modes prêts à jouer.
- Enregistrement des joueurs et des parties, dans la base du téléphone.
- Icônes des joueurs : animaux, plantes et objets.
- Accueil : partie en cours, dernières parties, choix du thème.
- Nouvelle partie : joueurs, mode, fin de partie et variantes ; les derniers choix sont proposés de nouveau.
- Partie : classement, kits de secours, courbe de progression, tableau des manches et rappel des règles.
- Saisie d'une manche avec résultat calculé au fur et à mesure, correction et annulation de la dernière manche.
- Historique : recherche, filtres, reprise, copie et suppression d'une partie.
- Modification d'une partie en cours : joueurs, ordre, fin de partie et variantes, avec une trace dans le tableau des manches.
- Joueurs et statistiques, pour la partie en cours ou toutes les parties.
- Sauvegarde : export, partage, import (fusion ou remplacement), rappel, sauvegarde automatique en fin de partie et restauration au démarrage.
- Version web : installable sur l'écran d'accueil (Android et iPhone), utilisable hors ligne, avec un bandeau quand une nouvelle version est disponible.
- Version web : si le navigateur coupe l'affichage de la page (surtout sur iPhone), elle se recharge seule au bout de 3 secondes et rouvre le même écran.
- « À propos » : version, licences et politique de confidentialité.

### Corrigé

- Android : une sauvegarde coupée au milieu (application arrêtée, stockage plein) ne fait plus perdre la sauvegarde précédente.

### Projet

- Spécification de la v1 (`docs/REGLES.md`).
- Socle technique : modules `domain`, `shared` et `app`, thème prune et ambre, textes français et anglais, accueil provisoire, CI (ADR 0001).
- Base Room 3, Koin et tests sur émulateur dans la CI (ADR 0002).
- Format de sauvegarde JSON version 1 et schéma de base version 2 (ADR 0003).
- Module `web`, test de fumée et mise en ligne sur Cloudflare Pages (ADR 0004) ; essais sur téléphones simulés (ADR 0005).
- Publication par une Release GitHub (APK joints) et mises à jour des dépendances par Dependabot.
- Agents : le hook de rappel des règles leur donne aussi les pièges connus du code (fichier commun).
- Modèle de PR : un bug corrigé vient avec un test qui échouait avant la correction (fichier commun).
- Agents : le hook de rappel leur donne aussi la stratégie de test commune (`regles/tests.md`) (fichiers communs).
- Agents : le hook de rappel leur donne aussi les règles communes sur les variantes d'un jeu (`regles/variantes.md`) (fichier commun).
- Agents : le hook de rappel leur donne aussi les règles de design (`regles/design.md`, `regles/pages.md`) quand ils touchent à un écran, un widget, un texte ou une image (fichier commun).
- Site testé dans Chrome et mis en ligne par deux jobs séparés : une panne de Cloudflare ne bloque plus les fusions.
- Tests : 90 % des branches des règles couvertes au minimum, en plus des lignes (96,8 % aujourd'hui).
- Agents : le hook de rappel leur donne aussi les règles des variantes (`regles/variantes.md`) quand ils touchent aux réglages d'une partie (fichier commun).
