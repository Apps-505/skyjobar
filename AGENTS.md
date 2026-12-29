# Règles de travail des agents (Claude et autres assistants de code)

## Règles communes : à lire en premier

Avant tout travail, lire les règles communes des projets Apps-505 : le sommaire [`RULES.md`](https://github.com/Apps-505/standards/blob/main/RULES.md) ([texte brut](https://raw.githubusercontent.com/Apps-505/standards/main/RULES.md)), puis les fichiers de `regles/` qu'il indique selon le travail. Elles s'appliquent ici : façon de travailler avec le propriétaire, PR et fusion automatique, tests, données, documentation, pièges connus.

- Dans Claude Code, le hook de démarrage `.claude/hooks/regles-communes.sh` charge `RULES.md` et `regles/travail.md` dans le contexte à chaque session, copie les autres fichiers en local, et avertit s'ils sont inaccessibles. `.claude/hooks/rappel-regles.sh` suspend une fois l'action qui relève de l'un d'eux et en donne le texte : l'appliquer, puis relancer l'action.
- Dans une session cloud, le hook `.claude/hooks/maven-central.sh` fait passer Gradle par un miroir de Maven Central (`regles/ci.md` § 9). S'il n'a pas tourné, le lancer avant de compiler.
- **Si `RULES.md` est inaccessible**, commencer la réponse par un avertissement au propriétaire (« ⚠️ Règles communes inaccessibles : … ») et ne pas deviner leur contenu.
- Ce fichier ne contient que ce qui est propre à skyjobar. Si une règle d'ici contredit une règle commune, le signaler et demander au propriétaire laquelle suivre.

## Propre à skyjobar

- Règles du jeu : [docs/REGLES.md](docs/REGLES.md), qui fait foi (règles communes, § 11).
- Les règles du jeu restent dans le module `domain` (Kotlin pur, fonctions pures, testées) ; les écrans n'en contiennent pas.
- Couverture Kover de `domain` : au moins 90 % des lignes et 90 % des branches (la CI échoue en dessous).
- Le code commun (`domain`, `shared`) doit toujours compiler pour Android et pour le web (WebAssembly).
- **Essais sur téléphones simulés** (`phones.yml`, [ADR 0005](docs/adr/0005-telephones-simules.md)) : l'agent les lance lui-même (*Run workflow*) et attend leur réussite avant de fusionner une PR qui touche la base, les sauvegardes, la version web (`web/`, `wasmJsMain`) ou une dépendance en version majeure, et avant chaque publication (sur `main`). Avant une publication, cocher « Avant publication » (`-F inputs[safari]=true`), qui ajoute l'iPhone et Safari sur Mac ([ADR 0006](docs/adr/0006-test-safari-minimal.md)), et rappeler au propriétaire l'essai sur un vrai iPhone (`README.md`). « Safari sur Mac » annulé faute de machine : relancer une fois, puis continuer et le signaler au propriétaire ; essai en échec : corriger d'abord. Avertissement « panne du simulateur, partie rejouée » : lire l'échec du premier essai avant de publier, et le signaler au propriétaire.
- Modèle à suivre pour les données, les écrans et la version web : papayo-reloaded ([ADR 0001](docs/adr/0001-reprise-de-papayo-reloaded.md)).

## Où trouver quoi

- Présentation, commandes et avancement : [README.md](README.md).
- Architecture : [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).
- Décisions techniques : [docs/adr/](docs/adr/README.md).
- Guide utilisateur : [docs/GUIDE.md](docs/GUIDE.md).
