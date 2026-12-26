# 🧹 Pelle & Balayette

Un mod Minecraft qui ajoute une **balayette** et une **pelle à poussière** en 3D, pour ranger les objets qui traînent.

![Modèles](curseforge/screenshots/modeles.png)

## 📦 Jars

| Minecraft | Loader | Fichier |
|---|---|---|
| 1.21 – 1.21.1 | Forge | `releases/pelle-et-balayette-latest-forge-1.21.1.jar` |
| 1.21 – 1.21.1 | NeoForge | `releases/pelle-et-balayette-latest-neoforge-1.21.1.jar` |
| 1.20.1 | Forge | `releases/pelle-et-balayette-latest-forge-1.20.1.jar` |
| 26.3 | NeoForge | `releases/pelle-et-balayette-latest-neoforge-26.3.jar` |

Le mod ajoute des objets : il doit être installé **sur le serveur et sur le client**.

## ✨ Utilisation

| Action | Effet |
|---|---|
| Balayette, clic droit | Rassemble les objets devant soi (5 blocs) en un tas |
| Balayette + pelle dans l'autre main | Balaie directement dans la pelle |
| Pelle, clic droit | Ramasse les objets visés |
| Pelle, accroupi + clic droit sur un coffre | Vide la pelle dedans |
| Pelle, accroupi + clic droit ailleurs | Renverse la pelle |

La pelle contient 9 piles (jauge sous l'icône, détail dans l'infobulle). La balayette dure 384 coups utiles.
Les protections sont respectées : coffres verrouillés, zone d'apparition, mode aventure.

## 🔨 Recettes

Ils sont dans l'onglet créatif *Outils*.

```
Balayette          Pelle
 . B .             . . B
 . P .             F F .
 H H H             F F .
B = bâton, P = planches, H = blé, F = lingot de fer
```

## 🛠️ Développement

- `src/main` : variante de référence Forge 1.21.1 (`./gradlew build`).
- Autres cibles : `python3 tools/port.py <cible>` puis `gradle build` dans `targets/<cible>/`.
- `python3 tools/assets.py --preview` : régénère textures, modèles, logo et aperçu.
- La CI compile les quatre cibles et les teste en jeu (branche `ci-logs`).
