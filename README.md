# 🧹 Pelle & Balayette

Un mod Minecraft pour faire le ménage pour de vrai : balayette, pelle, lisseuse, poubelle, aspirateur robot et balayeuse à conduire.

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

**Mode d'emploi en jeu** : dans l'inventaire, maintenir la touche Avancer (Z ou W) sur un objet du mod. Une scène 3D animée montre comment s'en servir.

| Objet | Comment | Effet |
|---|---|---|
| Balayette | Maintenir clic droit | Rassemble les objets devant soi (5 blocs), et décolle parfois de la poussière |
| Balayette + pelle dans l'autre main | Maintenir clic droit | Balaie directement dans la pelle |
| Pelle | Clic droit | Ramasse les objets visés (9 piles) |
| Pelle | Accroupi + clic droit sur un conteneur | Se vide dedans (ailleurs : se renverse) |
| Lisseuse | Maintenir clic droit sur le sol | Lisse 3 × 3 blocs pendant 3 jours : pas de poussière, marche plus rapide |
| Poubelle | Clic droit | 27 cases ; accroupi + clic à main vide, deux fois : tout jeter |
| Aspirateur robot | Clic droit au sol | Nettoie seul à 12 blocs autour, se vide dans le conteneur collé à sa base |
| Balayeuse | Clic droit pour monter | Se conduit, avale tout sur 3 blocs de large (27 piles) |

Un clic sur le robot l'arrête ou le relance ; accroupi + clic droit le reprend. Accroupi + clic droit ouvre le bac de la balayeuse ; trois coups la récupèrent.

### 🌫️ Poussière

Chance par coup de balayette (aucune sur un sol lissé) :

| Laine | Sable | Terre | Herbe | Bois | Pierre | Verre | Métal | Neige |
|---|---|---|---|---|---|---|---|---|
| 45 % | 32 % | 28 % | 20 % | 18 % | 10 % | 6 % | 5 % | 4 % |

Neuf moutons de poussière font un bloc de gravier. Chaque sol a aussi son propre bruit de balayage.

## 🔨 Recettes

Elles se débloquent dans le livre de craft dès qu'on a l'ingrédient principal.

```
Balayette    Pelle        Lisseuse     Poubelle     Robot        Balayeuse
 . b .        . . b        . b .        F . F        F O F        # S #
 . P .        F F .        . R .        F C F        B D B        # H #
 H H H        F F .        L L L        F F F        r E r        B W B
```

b bâton · P planches · H blé (balayette) · F lingot de fer · R rayon de miel · L laine · C coffre · O observateur · B balayette · D diamant · r bloc de redstone · E entonnoir · # bloc de fer · S selle · H haut fourneau (balayeuse) · W wagonnet

## 🏆 Succès

**Coup de balai** : balayer pour la première fois. **Grand ménage** : vider sa pelle dans une poubelle.

## 🛠️ Développement

- `src/main` : variante de référence Forge 1.21.1 (`./gradlew build`).
- Autres cibles : `python3 tools/port.py <cible>` puis `gradle build` dans `targets/<cible>/`.
- `python3 tools/assets.py --preview` : textures, modèles, maillages, logo et aperçu.
- `python3 tools/sounds.py` : bruitages, entièrement synthétisés. `python3 tools/data.py` : recettes, livre de craft, succès, langues.
- `tools/apercu/Apercu.java` : rend les scènes du mode d'emploi hors du jeu.
- La CI compile les quatre cibles et les teste en jeu (branche `ci-logs`).
