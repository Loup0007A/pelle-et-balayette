# 🧹 Pelle & Balayette

**Le ménage devient un jeu.** Balayez, trouvez des petits trésors, adoptez un mouton de poussière, et regardez votre chat faire le tour du salon sur l'aspirateur robot.

![Un chat se promène sur l'aspirateur robot](curseforge/screenshots/chat.gif)

| | |
|---|---|
| ![Moutons de poussière](curseforge/screenshots/moutons.gif) | ![Balayage](curseforge/screenshots/balayage.gif) |
| **Un compagnon tout en poussière.** Il vous suit, mange ce qui traîne et éternue des trouvailles. | **Un vrai coup de balai.** Bruit, miettes et poussière changent selon le sol. |
| ![Balayeuse](curseforge/screenshots/balayeuse.gif) | ![Mode d'emploi](curseforge/screenshots/manuel.gif) |
| **Une balayeuse à conduire.** Elle avale tout sur 3 blocs de large. | **Un mode d'emploi 3D animé** pour chaque outil, sans quitter le jeu. |

![Toutes les couleurs](curseforge/screenshots/couleurs.png)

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

### 🐰 Le mouton de poussière

En balayant, la poussière détale parfois sur ses pattes. Il fuit la balayette, alors rangez-la et tendez-lui une **boule de poussière** : en une à trois bouchées, il vous adopte.

- Il vous suit, et avale la poussière qui traîne. **Au neuvième repas, il éternue une trouvaille.**
- Clic droit à main vide : assis ou debout. Accroupi + clic droit à main vide : le reprendre en main.
- Les teintures lui vont très bien.

### 🐱 Taxi !

Un chat debout près d'un aspirateur robot en marche vient s'asseoir dessus et se laisse promener une minute environ. Un chat à qui vous avez dit « assis » reste à sa place.

### 🎨 Couleurs

Clic droit avec une teinture sur le robot, la balayeuse ou un mouton de poussière. La couleur, comme le nom donné à l'enclume, reste sur l'objet quand on le reprend.

### 💎 Trouvailles

Chaque coup de balai a 2 % de chance de déterrer quelque chose, différent selon le sol : graines dans l'herbe, coquillages dans le sable, pépites sous le tapis… Les créateurs de packs peuvent remplacer chaque table (`data/pelle_et_balayette/loot_table/balayage/<sol>.json`).

### ⚙️ Les engins

- **Robot** : un clic l'arrête ou le relance, un clic avec une pelle récupère ce qu'il a ramassé, accroupi + clic droit le reprend.
- **Balayeuse** : accroupi + clic droit, ou touche d'inventaire à bord, ouvre le bac. Garée au-dessus d'un entonnoir, elle se vide seule. Trois coups la récupèrent.
- **Poubelle** : un comparateur lit son remplissage.

### 🔧 Entretien

La balayette se répare à l'enclume avec du blé, la lisseuse avec du rayon de miel. Les deux acceptent Solidité et Raccommodage.

### 🌫️ Poussière

Chance par coup de balayette (aucune sur un sol lissé) :

| Laine | Sable | Terre | Herbe | Bois | Pierre | Verre | Métal | Neige |
|---|---|---|---|---|---|---|---|---|
| 45 % | 32 % | 28 % | 20 % | 18 % | 10 % | 6 % | 5 % | 4 % |

Neuf boules de poussière font un bloc de gravier. Chaque sol a aussi son propre bruit de balayage.

## 🎛️ Réglages

Sur NeoForge : liste des mods → Pelle & Balayette → Configuration. Sur Forge : fichiers `.toml` créés par le mod, celui du monde dans son dossier `serverconfig`.

| Réglage | Par défaut | Effet |
|---|---|---|
| `dustMultiplier` | 1 | Fréquence de la poussière (0 : jamais) |
| `findChance` | 0,02 | Chance de trouvaille par coup de balayette |
| `dustBunnyChance` | 0,04 | Chance que la poussière soit un mouton vivant |
| `polishDays` | 3 | Durée d'un sol lissé, en jours de jeu |
| `robotRange` | 12 | Rayon d'action du robot, en blocs |
| `catsRideRobots` | oui | Les chats montent sur le robot |
| `machineVolume` | 1 | Volume des moteurs (chaque joueur a le sien) |

Les autres réglages appartiennent au monde : sur un serveur, c'est lui qui décide.

**Blocs des autres mods** : pour choisir le bruit et la poussière d'un bloc, l'ajouter à l'une des étiquettes `pelle_et_balayette:sols/<sol>` (`pierre`, `bois`, `terre`, `herbe`, `sable`, `tissu`, `metal`, `verre`, `neige`).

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

Neuf, du premier **Coup de balai** au défi **Taxi !**. Ils ont leur propre onglet.

## 🛠️ Développement

- `src/main` : variante de référence Forge 1.21.1 (`./gradlew build`).
- Autres cibles : `python3 tools/port.py <cible>` puis `gradle build` dans `targets/<cible>/`.
- `python3 tools/assets.py --preview` : textures, modèles, maillages, logo et aperçu.
- `python3 tools/sounds.py` : bruitages, entièrement synthétisés. `python3 tools/data.py` : recettes, livre de craft, succès, langues.
- `tools/apercu/Apercu.java` : rend les scènes du mode d'emploi hors du jeu.
- La CI compile les quatre cibles et les teste en jeu (branche `ci-logs`).
- Un message de commit contenant `[vitrine]` refait le tournage des images de présentation (`debug/Vitrine.java`).
