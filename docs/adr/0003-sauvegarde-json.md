# 0003. Sauvegarde dans un fichier JSON

- Statut : Acceptée
- Date : 2026-12-24

## Contexte

Les parties ne sont que sur l'appareil. Le propriétaire demande les mêmes règles de sauvegarde que papayo-reloaded, sans changement, et le refus des fichiers de papayo-reloaded.

## Décision

- Un fichier **JSON** contient tous les joueurs et toutes les parties (`BackupFile`), avec un format (`skyjobar`) et un numéro de version. Il ne contient que ce qui est saisi : les totaux sont recalculés à l'import.
- Le format et la version sont lus **avant le reste**. Un fichier d'une autre appli ou d'une version plus récente est donc reconnu, même si son contenu est illisible.
- À l'import, chaque partie est rejouée par `domain` avant toute écriture. Une seule erreur refuse le fichier entier.
- Un fichier de référence par version publiée (`app/src/test/resources/backups`) garantit que les anciennes sauvegardes restent importables.
- Les choix de fichier et le partage passent par les fenêtres d'Android : aucune permission demandée. Le code commun ne connaît que `BackupFileStore`, `BackupLaunchers` et `PlatformFeatures`.
- Le suivi (dernier export, report, fichier automatique) est dans `app_settings` : schéma version 2, migration automatique.

## Conséquences

- Tout changement incompatible du format incrémente `BackupFile.CURRENT_VERSION` et ajoute un fichier de référence. Un fichier publié n'est jamais modifié.
- Côté web, le code Kotlin est écrit et compile ; la partie JavaScript (`skyjobar-web.js`) arrive avec le module `web`.
- Alternative écartée : accepter les joueurs d'un fichier de papayo-reloaded (choix du propriétaire).
