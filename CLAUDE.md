# Pelle & Balayette — consignes pour Claude

- Structure reprise de `fate-flip` : pousser directement sur `main`.
- Avant de pousser : compiler chaque cible. Ensuite, vérifier la CI sur la branche `ci-logs` (`main/status.txt`, `main/<test>/clienttest.log`, `main/<test>/screenshots/`).
- La CI ajoute un commit « Jars compilés … » : `git fetch` + rebase avant le push suivant.
- `src/main` = Forge 1.21.1 ; les autres cibles passent par `tools/port.py` (`//#if`), `target.json` et `overrides/`. Les différences entre versions vont dans `platform/Compat.java`.
- Textures, modèles, logo : générés par `tools/assets.py` (ne pas retoucher les JSON à la main).
- Réglages : `platform/Reglages.java` + `REGLAGES` dans `tools/data.py`. `updates.json` est écrit par `tools/data.py` : le relancer après avoir changé `mod_version`.
- Chaque défaut corrigé a sa vérification dans `debug/Verifications.java`.
- Données (recettes, déblocage dans le livre, succès, butin, langues) : `tools/data.py`, qui écrit les trois formats. Bruitages : `tools/sounds.py` (numpy, scipy, ffmpeg).
- Animations : `mesh/Modeles.java` pose les engins (même code dans le monde et dans le mode d'emploi), `client/HandAnimations.java` les gestes en main.
- Mode d'emploi : `manuel/Scenes.java` + textes `manuel.*` de `tools/data.py`. Rendu logiciel sans Minecraft, à prévisualiser avec `tools/apercu/Apercu.java`.
- Recettes : une copie par format (`src/main`, `targets/forge-1.20.1`, `targets/neoforge-26.3`).
- Le mod ajoute des objets : requis côté serveur et client.
- Nouvelle version = `mod_version` dans `gradle.properties` + section `## x.y.z` dans `CHANGELOG.md`.
- Images de présentation : `debug/Vitrine.java`, tournées par le job `vitrine` quand le message de commit contient `[vitrine]`. Vidéos dans `ci-logs/main/vitrine/*.mp4`, à convertir avec `tools/gifs.sh`.
