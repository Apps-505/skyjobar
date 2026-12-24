# 0001. Reprise de l'architecture de papayo-reloaded

- Statut : Acceptée
- Date : 2026-12-24

## Contexte

Skyjobar est un compteur de points pour Android et le web, comme papayo-reloaded. Le propriétaire a demandé la même base technique, les mêmes règles de travail et le même style, avec une palette propre.

## Décision

- Kotlin Multiplatform et Compose Multiplatform, modules `domain`, `shared`, `app`, puis `web` à l'étape 4. Mêmes versions des outils.
- Identifiant Android `com.leclaude.skyjobar`, choisi par le propriétaire : il ne pourra plus changer après une publication.
- Le code commun est compilé pour WebAssembly par la CI dès le socle, pour que la version web reste possible à tout moment.
- Bibliothèques, base de données, Koin et tests sur émulateur ajoutés seulement quand une étape s'en sert.
- Pas de couleurs dynamiques d'Android, contrairement à papayo-reloaded : elles masqueraient la palette propre.

## Conséquences

- Le code de papayo-reloaded se reprend facilement, mais il est copié : une correction commune est à faire dans les deux repos.
- La CI n'a pas encore de job d'émulateur. Il sera ajouté avec la base de données, puis exigé par la protection de `main`.
