# Pelle & Balayette — consignes pour Claude

- Structure reprise de `fate-flip` : pousser directement sur `main`.
- Avant de pousser : compiler chaque cible. Ensuite, vérifier la CI sur la branche `ci-logs` (`main/status.txt`, `main/<test>/clienttest.log`, `main/<test>/screenshots/`).
- La CI ajoute un commit « Jars compilés … » : `git fetch` + rebase avant le push suivant.
- `src/main` = Forge 1.21.1 ; les autres cibles passent par `tools/port.py` (`//#if`), `target.json` et `overrides/`. Les différences entre versions vont dans `platform/Compat.java`.
- Textures, modèles, logo : générés par `tools/assets.py` (ne pas retoucher les JSON à la main).
- Recettes : une copie par format (`src/main`, `targets/forge-1.20.1`, `targets/neoforge-26.3`).
- Le mod ajoute des objets : requis côté serveur et client.
- Nouvelle version = `mod_version` dans `gradle.properties` + section `## x.y.z` dans `CHANGELOG.md`.
