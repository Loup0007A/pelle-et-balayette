# Journal des versions

## 1.3.0

**FR**

Corrigé :
- La pelle, la balayette, le robot et la balayeuse n'attrapent plus les objets à travers les murs.
- Raviver un sol lissé lui rend bien toute sa durée.
- Une flèche ne démonte plus les engins à distance ; une commande `/kill` ne fait plus perdre leur contenu.
- L'aspirateur robot bloqué loin de sa base retente de rentrer tout seul, au lieu d'attendre pour toujours.
- Les engins ne montent plus dans les barques et les wagonnets.
- Le bruit des moteurs revient après un changement de pack de ressources, et un engin à l'arrêt n'occupe plus de canal sonore.
- La poubelle garde son nom quand on la casse. Le bouton du milieu garde la couleur et le nom des engins.

Nouveau :
- **Réglages** : poussière, trouvailles, moutons de poussière, rayon du robot, durée du sol lissé, chats, volume des moteurs. Écran de configuration sur NeoForge, fichiers `.toml` sur Forge.
- **Balayeuse** : la touche d'inventaire ouvre le bac à bord, un entonnoir placé dessous la vide, et elle prévient quand le bac est plein.
- **Aspirateur robot** : clic avec une pelle pour récupérer ce qu'il a ramassé, sans le démonter. Il affiche le remplissage de son bac.
- **Balayette et lisseuse** : réparables à l'enclume (blé, rayon de miel) et enchantables (Solidité, Raccommodage).
- **Poubelle** : lisible par un comparateur.
- **Autres mods** : la pelle et le robot se vident dans leurs rangements, leurs tuyaux accèdent à la poubelle, et leurs blocs sonnent plus juste sous la balayette (étiquettes `pelle_et_balayette:sols/…`).
- **Mode d'emploi** au clavier : flèches, espace, touche d'inventaire pour fermer.
- Un mouton de poussière adopté ne meurt plus : il se roule en boule et on le ramasse.
- La liste des mods signale les nouvelles versions.

**EN**

Fixed:
- The dustpan, hand brush, robot and sweeper no longer grab items through walls.
- Polishing a worn floor again gives it its full duration back.
- Arrows no longer dismantle machines from afar, and `/kill` no longer destroys their contents.
- A robot vacuum stuck away from its base now tries to get home again instead of waiting forever.
- Machines no longer climb into boats and minecarts.
- Engine sounds come back after changing resource packs, and a stopped machine no longer uses a sound channel.
- The trash can keeps its name when broken. Pick-block keeps a machine's colour and name.

New:
- **Settings**: dust, finds, dust bunnies, robot range, polish duration, cats, engine volume. Config screen on NeoForge, `.toml` files on Forge.
- **Sweeper**: the inventory key opens the hopper while driving, a hopper block underneath empties it, and it tells you when it is full.
- **Robot vacuum**: click it with a dustpan to take what it picked up, without dismantling it. It shows how full its bin is.
- **Hand brush and polisher**: repairable on an anvil (wheat, honeycomb) and enchantable (Unbreaking, Mending).
- **Trash can**: readable by a comparator.
- **Other mods**: the dustpan and robot empty into their storage, their pipes reach the trash can, and their blocks sound right when swept (tags `pelle_et_balayette:sols/…`).
- **Manual** with the keyboard: arrows, space, inventory key to close.
- An adopted dust bunny no longer dies: it curls up into a ball for you to pick up.
- The mod list tells you about new versions.

## 1.2.1

**FR**
- Corrigé : le jeu ou le serveur pouvait planter quand un mouton de poussière mangeait une boule au sol. **Ne gardez pas la 1.2.0.**
- Le mouton de poussière tient mieux dans la main.

**EN**
- Fixed: the game or server could crash when a dust bunny ate a dust ball off the floor. **Please replace 1.2.0.**
- The dust bunny sits better in your hand.

## 1.2.0

**FR**
- **Mouton de poussière** : en balayant, la poussière détale parfois sur ses pattes. Offrez-lui de la poussière et il vous adopte, vous suit, avale ce qui traîne… et éternue une trouvaille au neuvième repas. On peut le faire asseoir, le teindre et le reprendre en main.
- **Taxi !** Les chats montent s'asseoir sur l'aspirateur robot et se font promener.
- **Couleurs** : clic avec une teinture sur le robot, la balayeuse ou un mouton de poussière. La couleur et le nom restent sur l'objet quand on le reprend.
- **Trouvailles** : balayer déterre de temps en temps un petit trésor, différent selon le sol. Tables modifiables par pack de données (`balayage/…`).
- **Sept nouveaux succès**, dont un défi.
- Mode d'emploi : scènes plus grandes, un chapitre sur le mouton de poussière, une étape de plus pour le robot.
- L'ancien objet « Mouton de poussière » s'appelle maintenant « Boule de poussière ».
- L'aspirateur robot reste à son étage et contourne les meubles au lieu de grimper dessus.
- Corrigé : le nom donné à un engin se perdait quand on le reposait.

**EN**
- **Dust bunny**: while you sweep, the dust sometimes runs off on its own feet. Offer it dust and it adopts you, follows you, gobbles up what's lying around… and sneezes out a find after its ninth meal. Make it sit, dye it, pick it up.
- **Taxi!** Cats climb onto the robot vacuum and go for a ride.
- **Colours**: click the robot, the sweeper or a dust bunny with a dye. Colour and name stay on the item when you pick it up.
- **Finds**: sweeping now and then turns up a little treasure, depending on the floor. Tables can be changed by data packs (`balayage/…`).
- **Seven new advancements**, including a challenge.
- Manual: larger scenes, a chapter on the dust bunny, one more step for the robot.
- The old "Dust Bunny" item is now called "Dust Ball".
- The robot vacuum stays on its floor and goes around furniture instead of climbing it.
- Fixed: a machine lost its custom name when placed again.

## 1.1.0

**FR**
- **Mode d'emploi animé en 3D** pour chaque outil : maintenir la touche Avancer sur l'objet. On peut tourner la vue, mettre en pause et passer d'une étape à l'autre.
- **Balayer** se fait en maintenant le clic, avec une vraie animation. Le bruit change selon le sol (9 familles) et on décolle parfois un mouton de poussière : 45 % sur la laine, 10 % sur la pierre, 5 % sur le métal.
- **Lisseuse** : sol lisse pendant 3 jours, sans poussière et un peu plus rapide.
- **Poubelle** : 27 cases, couvercle animé. Accroupi + clic à main vide, deux fois, pour tout jeter.
- **Aspirateur robot** : nettoie seul autour de sa base et se vide dans le conteneur voisin.
- **Balayeuse autoportée** : on la conduit, elle avale tout sur 3 blocs de large.
- Deux succès, et toutes les recettes se débloquent dans le livre de craft.
- Les objets ne « replongent » plus dans la main quand ils se remplissent ou s'usent.

**EN**
- **Animated 3D manual** for every tool: hold the Forward key over the item. Rotate the view, pause, jump between steps.
- **Sweeping** is now hold-to-use, with a proper animation. The sound depends on the floor (9 kinds) and dust bunnies sometimes come off: 45% on wool, 10% on stone, 5% on metal.
- **Floor polisher**: the floor stays smooth for 3 days, dust-free and slightly faster.
- **Trash can**: 27 slots, animated lid. Sneak + click empty-handed, twice, to throw everything away.
- **Robot vacuum**: cleans around its base by itself and empties into the container next to it.
- **Ride-on sweeper**: drive it, it swallows everything 3 blocks wide.
- Two advancements, and every recipe unlocks in the recipe book.
- Items no longer dip in your hand when they fill up or wear out.

## 1.0.0

**FR**
- Balayette : clic droit pour rassembler les objets tombés en un tas ; avec la pelle dans l'autre main, on balaie directement dedans.
- Pelle à poussière : garde jusqu'à 9 piles, les vide dans un coffre (accroupi + clic droit) ou les renverse.
- Modèles 3D détaillés, textures, recettes, français et anglais.

**EN**
- Hand brush: right-click to sweep dropped items into a pile; with the dustpan in the other hand, sweep straight into it.
- Dustpan: holds up to 9 stacks, empties into a container (sneak + right-click) or tips them out.
- Detailed 3D models, textures, recipes, English and French.
