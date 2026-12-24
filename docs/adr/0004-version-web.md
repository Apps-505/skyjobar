# 0004. Version web sur Cloudflare Pages

- Statut : Acceptée
- Date : 2026-12-24

## Contexte

L'appli doit aussi servir sur iPhone, sans passer par l'App Store, et sans réseau. papayo-reloaded a déjà une version web éprouvée ; le propriétaire demande d'en réutiliser le maximum.

## Décision

- Module `web` repris de papayo-reloaded : même interface Compose en WebAssembly, base SQLite dans le navigateur, site installable et complet hors ligne.
- Hébergement sur **Cloudflare Pages**, projet `skyjobar`, adresse `skyjobar.pages.dev` : il permet les en-têtes que la base exige (`_headers`), ce que GitHub Pages ne permet pas.
- Une Release va en production ; `main` et chaque PR ont leur adresse de test.
- Si la base ne s'ouvre pas, l'appli reste fermée : rien de ce qui serait saisi ne serait enregistré.

Différences avec papayo-reloaded :

- **Pas de police de symboles** : Inter contient tous les signes utilisés par Skyjobar.
- **Lien avec l'historique du navigateur établi après la création des écrans** : établi avant, il échouait au premier affichage, avec un avertissement dans la console, et le rechargement risquait de perdre l'écran ouvert.
- **Rechargement si le navigateur coupe l'affichage graphique** : vu sur iPhone simulé, reproduit dans Chrome. L'écran restait blanc jusqu'à un rechargement à la main.

## Conséquences

- Sans les secrets Cloudflare, le site est construit et testé mais pas mis en ligne.
- Les données d'un navigateur ne sont pas partagées avec l'appli Android ni avec un autre appareil : le passage se fait par une sauvegarde.
- Les versions des paquets npm sont figées dans `kotlin-js-store/`.
