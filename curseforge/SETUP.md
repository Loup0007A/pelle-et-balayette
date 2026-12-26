# Mettre Pelle & Balayette sur CurseForge

1. **Créer le projet** (une fois) sur <https://authors.curseforge.com/> : Minecraft → Mods. Textes dans [`description.md`](description.md), avatar [`avatar.png`](avatar.png), licence MIT.
2. **Premier fichier** : un jar de `releases/`, environnement **Client** et **Server**. Envoyer en modération.
3. **Envoi automatique** : créer un jeton sur <https://www.curseforge.com/account/api-tokens>, puis dans le dépôt GitHub (*Settings → Secrets and variables → Actions*) le secret `CURSEFORGE_TOKEN` et la variable `CURSEFORGE_PROJECT_ID`.
4. **Nouvelle version** : augmenter `mod_version`, ajouter la section dans `CHANGELOG.md`, pousser sur `main`.

Sans le secret ou la variable, l'étape CurseForge est ignorée.
