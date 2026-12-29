# Règles fonctionnelles de Skyjobar

Spécification de la v1, validée par le propriétaire le 2026-12-24. Ce fichier fait foi.

## 1. Périmètre

- Application qui **compte les points** : elle ne gère ni les cartes ni le déroulement des tours.
- Un seul téléphone pour toute la table.
- Android (12 minimum) et version web installable, y compris sur iPhone. Fonctionne hors ligne.
- Base technique reprise de papayo-reloaded : joueurs, historique, statistiques, graphe de progression, sauvegarde.
- Nombre de joueurs : 2 à 8.

### Icônes des joueurs

- Chaque joueur a une icône, affichée dans sa pastille partout dans l'appli : animaux, plantes et objets de Fluent Emoji (Microsoft).
- **À la création** : une icône est tirée au hasard parmi celles qu'aucun joueur n'a ; si toutes sont prises, parmi toutes. Elle peut être changée avant de valider.
- **Ensuite** : on touche l'icône pour en choisir une autre, même déjà prise. Recherche par nom ou mot-clé, en français ou en anglais.

## 2. Fin de partie

Au choix à la création :

- **Limite de points** : 100 par défaut, réglable par multiples de 10. Un nombre maximum de manches peut être ajouté en option.
- **Nombre de manches** : 5 par défaut, pas de limite de points. Sauvetage et Survie sont désactivés, Paliers reste disponible.

Avec une limite de points et sans Survie, la partie s'arrête dès qu'un total atteint ou dépasse la limite, après application du Sauvetage.

La partie peut aussi être arrêtée à tout moment ; le classement est alors celui du moment.

Le plus petit total gagne. Les ex æquo partagent leur place et la suivante est sautée (1, 1, 3).

## 3. Calcul d'une manche

L'application rappelle avant chaque manche que le joueur qui a la plus haute somme de ses deux cartes révélées commence.

Pour chaque manche, on saisit le score de chaque joueur en jeu (un total, sans le détail des cartes) et le joueur qui a fermé. Les étapes s'appliquent dans cet ordre :

1. **Fermeture** : voir § 4.
2. **Kit de secours** : attribué d'après les scores obtenus à l'étape 1.
3. **Cumul** : le score de l'étape 1 est ajouté au total.
4. **Correction du total** : Sauvetage ou Palier, une seule correction, sans enchaînement.
5. **Survie** : élimination des joueurs dont le total dépasse la limite.
6. **Fin de partie** : vérification et classement.

Un score saisi hors de l'intervalle −17 à 142 est impossible avec 12 cartes : l'application refuse la manche. Le contrôle porte sur le score avant bonus ou doublement.

## 4. Variantes calculées par l'application

Chaque variante s'active séparément.

### Fermeture et Coup double

- Le fermeur réussit s'il a **strictement** le plus petit score de la manche. Une égalité est un échec.
- Échec : son score est doublé s'il est positif. Un score nul ou négatif ne change pas (règle officielle, toujours active).
- Réussite, avec la variante **Coup double** : −5 points.

### Sauvetage

Un total **exactement égal à la limite** est divisé par deux (100 → 50). Il ne déclenche pas de palier.

### Paliers

- Un total exactement égal à un multiple de 25, positif et inférieur à la limite, donne un bonus : 25, 50, 75 pour une limite de 100.
- En mode « nombre de manches » : tous les multiples de 25 positifs.
- Bonus réglable, −10 par défaut, de −5 à −25 par pas de 5.
- Un même palier peut resservir. Une manche qui laisse le total inchangé ne le déclenche pas.

### Survie

- Un joueur dont le total **dépasse** la limite est éliminé. À la limite exacte, il reste en jeu.
- La partie s'arrête quand il reste un seul joueur, quand tous les derniers joueurs sont éliminés dans la même manche, ou au nombre maximum de manches s'il est fixé.
- Si tous les derniers joueurs sont éliminés ensemble, leur classement suit leur total final.
- Classement général : joueurs encore en jeu d'abord, puis éliminés, du dernier au premier sorti.

### Kit de secours

- Va au joueur en jeu qui a le plus haut score de la manche, après doublement. En cas d'égalité, chaque ex æquo en reçoit un.
- Si ce joueur vient d'être éliminé, le kit va au plus haut score parmi les joueurs restants.
- Utilisable quand il le souhaite pendant la manche suivante : il prend 1 carte dans la pioche et remplace la carte de son choix, ou la refuse.
- Non utilisé, il est perdu à la fin de cette manche.
- L'application indique qui possède un kit et permet de le cocher une fois utilisé.

## 5. Variantes rappelées, sans calcul

- **Ligne** : une ligne de cartes identiques est éliminée, même réduite à 3 cartes.
- **Suite!** : une colonne ou une ligne de 3 ou 4 cartes qui se suivent est éliminée. Ordre strict, croissant ou décroissant. Les négatifs comptent (−1, 0, 1).
- **Gambler** : une fois par manche, à la fin de son tour, chaque joueur peut imposer un chi-fu-mi à un autre. Le gagnant prend une carte du perdant contre la carte de son choix. Les cartes face cachée sont autorisées, pour prendre comme pour donner. Option « autorisé au dernier tour », désactivée par défaut.
- **Double défausse** : deux piles de défausse ; on prend et on pose sur celle de son choix. Désactivée par défaut.

## 6. Modes prêts à jouer

| Mode | Fin de partie | Variantes |
|---|---|---|
| Classique | 100 points | Aucune |
| Skyjobar | 100 points | Toutes sauf Survie et Double défausse |
| Survie | 100 points, 15 manches maximum | Toutes sauf Double défausse |

Tout mode peut être modifié avant de lancer la partie.

À la première partie, le mode Skyjobar est proposé. Ensuite, l'application propose les derniers réglages utilisés (fin de partie, variantes et leurs options) et les derniers joueurs, dans le même ordre ; tout reste modifiable.

## 7. Correction

- Seule la **dernière manche terminée** peut être corrigée ou supprimée : l'application recalcule totaux, paliers, sauvetages, kits, éliminations et fin de partie.
- La manche corrigée garde ses propres règles, même si la partie a été modifiée depuis.
- Supprimer la dernière manche annule aussi une modification prévue après elle.
- Corriger ou supprimer une manche remet les kits de secours à « non utilisé ».
- Chaque manche est enregistrée dès sa validation.

## 8. Vie d'une partie

### Parties en cours

- Plusieurs parties peuvent être en cours. L'accueil propose la dernière utilisée.
- Une partie peut être supprimée, après confirmation.

### Reprendre ou dupliquer

- **Reprendre** rouvre une partie terminée. **Dupliquer** crée une copie en cours, avec toutes ses manches ; l'originale ne change pas.
- Si une règle de fin est déjà remplie, il faut d'abord la repousser :
  - limite de points : une nouvelle limite, assez haute pour que la partie continue ;
  - nombre de manches : 1, 3 ou 5 manches de plus, ou une valeur libre.
- Avec Survie, un éliminé dont le total ne dépasse pas la nouvelle limite **revient en jeu**.
- Les manches d'une copie ne comptent pas une seconde fois dans les statistiques. Si l'originale est supprimée, elles comptent dans la copie.

### Modifier une partie en cours

- On peut changer les joueurs, leur ordre, la fin de partie et les variantes. Les manches jouées gardent leurs règles : tout changement vaut **à partir de la prochaine manche**.
- **Fin de partie** : elle doit laisser la partie continuer. La limite doit dépasser tous les totaux ; avec Survie, elle peut leur être égale. Le nombre de manches doit dépasser celui des manches jouées.
- **Arrivée** d'un joueur : il démarre avec un score d'arrivée, proposé à la moyenne des totaux des joueurs en jeu (arrondie) et modifiable. Ce score ne déclenche ni palier ni sauvetage et ne compte pas dans ses statistiques.
- **Départ** : ses manches restent, il sort du classement et il est affiché à part avec son total au départ. Son kit de secours est perdu.
- **Retour** d'un joueur parti : comme une arrivée.
- **Survie** : la désactiver fait revenir tous les éliminés en jeu.
- Une ligne du tableau des manches garde la trace de chaque modification.
- Deux modifications avant la même manche n'en font qu'une ; revenir aux paramètres d'avant la supprime.

## 9. Statistiques

Par joueur, avec deux portées :

- **toutes les parties** : les manches copiées dans une partie dupliquée ne comptent qu'une fois ;
- **partie en cours** (celle de l'accueil) : toutes ses manches, copiées comprises. Indisponible si le joueur n'y figure pas.

| Statistique | Calcul |
|---|---|
| Moyenne, médiane, écart type, meilleure et pire manche, répartition | Sur le **score retenu** : après Coup double ou doublement, avant Sauvetage et Palier. Tranches : ≤ 0, 1–10, 11–20, 21–30, 31–40, 41–60, 61 et plus |
| Fermetures réussies | Fermetures avec strictement le plus petit score, sur toutes ses fermetures |
| Sauvetages, Paliers, Éliminations | Nombre de fois ; une élimination compte même si le joueur revient ensuite |
| Kits de secours reçus | Pas de kit après la dernière manche. L'utilisation n'est pas comptée |
| Victoires, place moyenne, score final moyen, places des 10 dernières parties | Parties **terminées** où le joueur est encore présent. Une première place ex æquo est une victoire |

Pour un joueur arrivé ou parti en cours de partie, seules les manches qu'il a jouées comptent.

## 10. Sauvegarde

- Menu ⋮ de l'accueil : **Exporter dans un dossier** ou **Partager une sauvegarde** (mail, messagerie, Drive…). Le fichier JSON contient tous les joueurs et toutes les parties.
- **Importer une sauvegarde** : le fichier est entièrement vérifié avant tout changement. Un fichier abîmé, d'une autre appli (papayo-reloaded compris, même pour les seuls joueurs) ou d'une version plus récente est refusé, et rien n'est importé.
  - Une sauvegarde faite par une version précédente reste toujours importable.
  - Application vide : import direct.
  - Données déjà présentes, au choix :
    - **Fusionner** : les joueurs sont rapprochés par leur nom, sans tenir compte des majuscules, et les autres sont créés. Une partie déjà présente (même date de création, mêmes joueurs aux mêmes places) est ignorée, même si le fichier en contient une version plus avancée ;
    - **Remplacer** : les joueurs et les parties actuels sont effacés, puis le fichier est importé. Les réglages (thème, dernières variantes) sont gardés.
- **Rappel** sur l'accueil : 30 jours après la dernière sauvegarde, ou après la première partie s'il n'y en a jamais eu, et seulement s'il y a du nouveau. « Plus tard » le reporte de 7 jours. Partager compte comme une sauvegarde. Pas de rappel quand la sauvegarde automatique est active.

### En fin de partie

- Une sauvegarde complète est faite ou proposée à chaque fin de partie (fin atteinte ou arrêt manuel).
- **Appli Android, Chrome et Edge** : sauvegarde **automatique**, qui réécrit toujours le même fichier.
  - Le fichier est choisi à la première fin de partie, puis modifiable dans le menu ⋮ ; le choisir là écrit une sauvegarde tout de suite.
  - « Plus tard » : la question revient à la fin de partie suivante.
  - Sur le web, après chaque rechargement de la page, le navigateur redemande une fois l'autorisation d'écrire.
  - Si l'écriture échoue : « Sauvegarde impossible », avec un bouton pour choisir un autre fichier.
  - Écriture qui échoue : la sauvegarde précédente n'est pas perdue. Écriture coupée par l'arrêt de l'application : terminée à la prochaine ouverture (Android).
- **Safari et Firefox** : fenêtre « Enregistrer une sauvegarde ? ». Chaque enregistrement télécharge un nouveau fichier. La case « Ne plus proposer » s'annule dans le menu ⋮.
- Message bref après chaque sauvegarde : « Sauvegarde enregistrée ».

### Au démarrage

- Si l'application ne contient ni joueur ni partie, elle propose de restaurer une sauvegarde ou de commencer sans.
- « Commencer sans » : la proposition ne revient plus ; l'import reste dans le menu ⋮.

## 11. Version web, versions et À propos

- **Installation** sur l'écran d'accueil (Android et iPhone) : entrée « Installer l'appli » du menu ⋮ (sur iPhone : mode d'emploi « Partager › Sur l'écran d'accueil »), masquée une fois l'appli installée. Orientation libre.
- **Hors ligne** : une fois chargé, le site fonctionne sans réseau, icônes des joueurs comprises (toutes téléchargées à la première visite).
- **Protection des données** : le site demande au navigateur de ne pas effacer ses données ; s'il refuse, un message discret, une seule fois sur l'accueil : « Pensez à sauvegarder régulièrement ». Il reste affiché jusqu'à l'appui sur OK, puis ne revient plus.
- **Base impossible à ouvrir** (erreur, ou pas de réponse après 75 secondes) : l'appli est remplacée par le message « Impossible d'ouvrir vos parties », avec un bouton **Réessayer** qui recharge la page. Rien ne serait enregistré autrement.
- **Affichage coupé par le navigateur** (mémoire insuffisante, retour d'arrière-plan, surtout sur iPhone) : la page se recharge seule et rouvre le même écran. Une saisie de manche non validée est perdue.
- **Adresse** : recharger la page garde l'écran ouvert ; les boutons Précédent et Suivant du navigateur fonctionnent.
- **Nouvelle version** : bandeau « Nouvelle version disponible » avec un bouton Recharger, refermable ; la nouvelle version s'applique de toute façon à la prochaine ouverture.
- **À propos** (menu ⋮, web et Android) : version, licences et politique de confidentialité ([`PRIVACY.md`](../PRIVACY.md)), ouverte dans le navigateur. Une fonction qui change les données utilisées, les autorisations ou l'accès à Internet met à jour `PRIVACY.md`, en français et en anglais, avec sa date.

## 12. Exemples de référence (limite 100)

| Total avant | Situation | Score retenu | Total après |
|---|---|---|---|
| 60 | Ferme avec 20, pas le meilleur | 40 | 100 → **50** |
| 30 | Ferme avec 5, strictement meilleur | 0 | **30** |
| 40 | Ferme avec 8, à égalité | 16 | **56** |
| 40 | Ferme avec −2, pas le meilleur | −2 | **38** |
| 63 | Ne ferme pas, fait 12 | 12 | 75 → **65** |
| 90 | Ne ferme pas, fait 11 | 11 | **101**, éliminé en Survie |

## 13. Prévu pour la v2

Contrat et objectifs secrets.
