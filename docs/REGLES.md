# Règles fonctionnelles de Skyjobar

Spécification de la v1, validée par le propriétaire le 2026-12-24. Ce fichier fait foi.

## 1. Périmètre

- Application qui **compte les points** : elle ne gère ni les cartes ni le déroulement des tours.
- Un seul téléphone pour toute la table.
- Android (12 minimum) et version web installable, y compris sur iPhone. Fonctionne hors ligne.
- Base technique reprise de papayo-reloaded : joueurs, historique, statistiques, graphe de progression, sauvegarde.
- Nombre de joueurs : 2 à 8.

## 2. Fin de partie

Au choix à la création :

- **Limite de points** : 100 par défaut, réglable par multiples de 10. Un nombre maximum de manches peut être ajouté en option.
- **Nombre de manches** : pas de limite de points. Sauvetage et Survie sont désactivés, Paliers reste disponible.

Avec une limite de points et sans Survie, la partie s'arrête dès qu'un total atteint ou dépasse la limite, après application du Sauvetage.

Le plus petit total gagne.

## 3. Calcul d'une manche

Pour chaque manche, on saisit le score de chaque joueur en jeu et le joueur qui a fermé. Les étapes s'appliquent dans cet ordre :

1. **Fermeture** : voir § 4.
2. **Kit de secours** : attribué d'après les scores obtenus à l'étape 1.
3. **Cumul** : le score de l'étape 1 est ajouté au total.
4. **Correction du total** : Sauvetage ou Palier, une seule correction, sans enchaînement.
5. **Survie** : élimination des joueurs dont le total dépasse la limite.
6. **Fin de partie** : vérification et classement.

Un score saisi hors de l'intervalle −17 à 142 est impossible avec 12 cartes : l'application affiche une alerte. Le contrôle porte sur le score avant bonus ou doublement.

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

Les derniers réglages utilisés (fin de partie, variantes et leurs options) sont conservés et proposés pour la partie suivante.

## 7. Correction et sauvegarde

- Toute manche passée peut être corrigée : l'application recalcule totaux, paliers, sauvetages, kits et éliminations.
- Sauvegarde automatique au fil de la partie.

## 8. Exemples de référence (limite 100)

| Total avant | Situation | Score retenu | Total après |
|---|---|---|---|
| 60 | Ferme avec 20, pas le meilleur | 40 | 100 → **50** |
| 30 | Ferme avec 5, strictement meilleur | 0 | **30** |
| 40 | Ferme avec 8, à égalité | 16 | **56** |
| 40 | Ferme avec −2, pas le meilleur | −2 | **38** |
| 63 | Ne ferme pas, fait 12 | 12 | 75 → **65** |
| 90 | Ne ferme pas, fait 11 | 11 | **101**, éliminé en Survie |

## 9. Prévu pour la v2

Contrat et objectifs secrets.
