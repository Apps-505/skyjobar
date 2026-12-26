# 0005. Essais sur téléphones simulés

- Statut : Acceptée
- Date : 2026-12-24

## Contexte

Les autres tests ne jouent pas une partie comme sur un téléphone : captures sur la JVM, test de fumée web limité au démarrage, tests sur émulateur limités à la base et aux fenêtres. Rien ne vérifie Safari sur iPhone. papayo-reloaded a mis au point ces essais, qui y ont trouvé deux défauts invisibles en CI.

## Décision

- Workflow « Téléphones simulés » (`phones.yml`), **lancé à la main** sur la branche d'une modification majeure. Il n'est pas exigé pour fusionner.
- Un seul scénario (`web/smoke/phones/scenario.mjs`) joué sur trois cibles (arrêté après l'ajout des joueurs dans Safari, [ADR 0006](0006-test-safari-minimal.md)) : partie complète, sauvegarde proposée, redémarrage avec données conservées et, sur le web, perte du réseau.

| Cible | Simulation | Pilotage |
|---|---|---|
| Safari sur iPhone | Simulateur d'Apple | `safaridriver`, fourni avec macOS |
| Chrome sur Android | Émulateur Android 16 avec services Google (Chrome 133) | Protocole d'inspection de Chrome, par `adb` |
| Appli Android | Même émulateur | `adb` et `uiautomator` |

- **iPhone moins souvent** (choix du propriétaire, 2026-12-25) : avant chaque publication seulement ([ADR 0006](0006-test-safari-minimal.md)) ; sinon, l'essai Android suffit.
- **Simulateur démarré pendant la compilation** : le job iPhone attend ensuite le site compilé (`wait-site.sh`).
- **Second essai réservé aux pannes du simulateur** : page non chargée en trois minutes, commande sans réponse, Safari ou son pilote arrêté. La partie est rejouée une fois, sans données, avec un avertissement à lire. Une erreur de l'appli reste un échec immédiat. `safaridriver` est gardé d'un essai à l'autre, car il redémarre mal.
- Le scénario lit l'arbre d'accessibilité et appuie aux positions indiquées : il vérifie aussi que l'écran est lisible par un lecteur d'écran.
- **Aucune dépendance ajoutée.** Écartés : Appium et Maestro (plus lourds) ; Playwright sur Android (lancement de Chrome bloqué à l'essai) ; WebKit sous Linux (n'est pas Safari).
- **Exception à la règle commune « machines standard `ubuntu-latest` uniquement »** : le job iPhone tourne sur macOS, seul système où le simulateur existe. Machine `macos-26-intel`, standard et gratuite pour un dépôt public ; les Mac ARM (`macos-latest`) n'ont pas été attribués par GitHub dans plusieurs essais. Les autres jobs restent sur `ubuntu-latest`.

## Conséquences

- Durée constatée dans papayo-reloaded : compilation 5 min, puis Android 6 min et iPhone 9 à 11 min en parallèle, dont la moitié pour démarrer le simulateur.
- Un texte d'interface modifié peut demander d'adapter le scénario.
- Limites : le texte est inséré dans le champ actif, le clavier affiché n'est pas touché ; sur iPhone et dans Chrome, la sauvegarde est proposée mais aucun fichier n'est enregistré.
- Non couvert : sur iPhone simulé, recharger la page avant que Safari ait commencé à installer la version hors ligne (jusqu'à 3 min) bloque cette installation. Le scénario attend donc qu'elle soit prête avant de recharger. Non vérifié sur un vrai iPhone.
- Un blocage passager de l'appli peut ressembler à une panne du simulateur : lire l'avertissement.
- Un défaut propre à l'iPhone, venu de la base ou d'une dépendance, peut n'apparaître qu'avant la publication.
- Un vrai téléphone reste nécessaire pour l'installation sur l'écran d'accueil, la fluidité et la conservation des données après plusieurs semaines.
