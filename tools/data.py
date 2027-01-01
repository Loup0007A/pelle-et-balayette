#!/usr/bin/env python3
"""Génère les données du mod pour chaque format : recettes, déblocage dans le livre de craft, succès, butin, langues.

    python3 tools/data.py

Référence 1.21.1 dans src/main ; 1.20.1 et 26.3 dans targets/<cible>/overrides.
"""
import json, os, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ID = 'pelle_et_balayette'
SRC = os.path.join(ROOT, 'src/main/resources')
O120 = os.path.join(ROOT, 'targets/forge-1.20.1/overrides/resources')
O263 = os.path.join(ROOT, 'targets/neoforge-26.3/overrides/resources')


def w(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write('\n')


BAL = f'{ID}:balayette'
# nom : (motif, clés, catégorie, objet qui débloque la recette)
RECETTES = {
    'balayette': ([' S ', ' P ', 'WWW'], {'S': 'minecraft:stick', 'P': '#minecraft:planks', 'W': 'minecraft:wheat'}, 'equipment', 'minecraft:wheat'),
    'pelle': (['  S', 'II ', 'II '], {'S': 'minecraft:stick', 'I': 'minecraft:iron_ingot'}, 'equipment', 'minecraft:iron_ingot'),
    'lisseuse': ([' S ', ' H ', 'WWW'], {'S': 'minecraft:stick', 'H': 'minecraft:honeycomb', 'W': '#minecraft:wool'}, 'equipment', 'minecraft:honeycomb'),
    'poubelle': (['I I', 'ICI', 'III'], {'I': 'minecraft:iron_ingot', 'C': 'minecraft:chest'}, 'misc', 'minecraft:iron_ingot'),
    'robot': (['IOI', 'BDB', 'RHR'], {'I': 'minecraft:iron_ingot', 'O': 'minecraft:observer', 'B': BAL, 'D': 'minecraft:diamond',
                                       'R': 'minecraft:redstone_block', 'H': 'minecraft:hopper'}, 'misc', BAL),
    'balayeuse': (['ISI', 'IFI', 'BMB'], {'I': 'minecraft:iron_block', 'S': 'minecraft:saddle', 'F': 'minecraft:blast_furnace', 'B': BAL,
                                           'M': 'minecraft:minecart'}, 'misc', BAL),
}
SANS_FORME = {'gravier': (['%s:poussiere' % ID] * 9, 'minecraft:gravel', 'building', '%s:poussiere' % ID)}


def objet(v):
    return {'tag': v[1:]} if v[0] == '#' else {'item': v}


def recettes():
    for nom, (motif, cles, cat, _) in RECETTES.items():
        r = {'type': 'minecraft:crafting_shaped', 'category': cat, 'pattern': motif}
        res = f'{ID}:{nom}'
        w(f'{SRC}/data/{ID}/recipe/{nom}.json', {**r, 'key': {k: objet(v) for k, v in cles.items()}, 'result': {'id': res, 'count': 1}})
        w(f'{O120}/data/{ID}/recipes/{nom}.json', {**r, 'key': {k: objet(v) for k, v in cles.items()}, 'result': {'item': res, 'count': 1}})
        w(f'{O263}/data/{ID}/recipe/{nom}.json', {**r, 'key': cles, 'result': {'id': res, 'count': 1}})
    for nom, (ing, res, cat, _) in SANS_FORME.items():
        r = {'type': 'minecraft:crafting_shapeless', 'category': cat}
        w(f'{SRC}/data/{ID}/recipe/{nom}.json', {**r, 'ingredients': [objet(i) for i in ing], 'result': {'id': res, 'count': 1}})
        w(f'{O120}/data/{ID}/recipes/{nom}.json', {**r, 'ingredients': [objet(i) for i in ing], 'result': {'item': res, 'count': 1}})
        w(f'{O263}/data/{ID}/recipe/{nom}.json', {**r, 'ingredients': ing, 'result': {'id': res, 'count': 1}})


def livre():
    """Un « succès » caché par recette : c'est lui qui fait apparaître la recette dans le livre de craft."""
    cles = {**{n: r[3] for n, r in RECETTES.items()}, **{n: r[3] for n, r in SANS_FORME.items()}}
    for nom, item in cles.items():
        rid = f'{ID}:{nom}'

        def adv(items, cle_recette):
            return {'parent': 'minecraft:recipes/root',
                    'criteria': {'a_l_ingredient': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': items}]}},
                                 'a_la_recette': {'trigger': 'minecraft:recipe_unlocked', 'conditions': {cle_recette: rid}}},
                    'requirements': [['a_la_recette', 'a_l_ingredient']],
                    'rewards': {'recipes': [rid]}}
        w(f'{SRC}/data/{ID}/advancement/recipes/{nom}.json', adv(item, 'recipe'))
        w(f'{O120}/data/{ID}/advancements/recipes/{nom}.json', adv([item], 'recipe'))
        w(f'{O263}/data/{ID}/advancement/recipes/{nom}.json', adv(item, 'recipes'))


# nom : (icône, parent, cadre)
SUCCES = {
    'coup_de_balai': ('balayette', None, 'task'),
    'grand_menage': ('poubelle', 'coup_de_balai', 'goal'),
    'miroir': ('lisseuse', 'coup_de_balai', 'task'),
    'trouvaille': ('pelle', 'coup_de_balai', 'task'),
    'adopte': ('mouton', 'trouvaille', 'goal'),
    'employe_du_mois': ('robot', 'grand_menage', 'goal'),
    'taxi': ('robot', 'employe_du_mois', 'challenge'),
    'permis': ('balayeuse', 'grand_menage', 'goal'),
    'sur_mesure': ('balayeuse', 'permis', 'task'),
}


def succes():
    for nom, (icone, parent, cadre) in SUCCES.items():
        def adv(cle_icone, fond):
            a = {'criteria': {'fait': {'trigger': 'minecraft:impossible'}},
                 'display': {'icon': {cle_icone: f'{ID}:{icone}'}, 'frame': cadre,
                             'title': {'translate': f'advancements.{ID}.{nom}.title'},
                             'description': {'translate': f'advancements.{ID}.{nom}.description'}}}
            if parent:
                a['parent'] = f'{ID}:{parent}'
            else:
                a['display']['background'] = fond
            return a
        w(f'{SRC}/data/{ID}/advancement/{nom}.json', adv('id', 'minecraft:textures/block/smooth_stone.png'))
        w(f'{O120}/data/{ID}/advancements/{nom}.json', adv('item', 'minecraft:textures/block/smooth_stone.png'))
        w(f'{O263}/data/{ID}/advancement/{nom}.json', adv('id', 'minecraft:block/smooth_stone'))


# Ce qu'on trouve en balayant, selon le sol : objet → poids. Un pack de données peut remplacer chaque table.
COMMUN = {'iron_nugget': 14, 'gold_nugget': 8, 'string': 10, 'paper': 8, 'stick': 6}
TROUVAILLES = {
    'pierre': {'flint': 14, 'coal': 12, 'raw_copper': 8, 'lapis_lazuli': 3, 'redstone': 5, 'emerald': 1},
    'bois': {'stick': 10, 'oak_button': 10, 'candle': 5, 'book': 3, 'gold_nugget': 6, 'emerald': 1},
    'terre': {'bone_meal': 12, 'flint': 10, 'beetroot_seeds': 8, 'clay_ball': 8, 'bone': 6, 'emerald': 1},
    'herbe': {'wheat_seeds': 14, 'pumpkin_seeds': 5, 'melon_seeds': 5, 'sweet_berries': 6, 'feather': 8, 'honeycomb': 1},
    'sable': {'nautilus_shell': 2, 'prismarine_crystals': 4, 'gold_nugget': 12, 'cactus': 5, 'bone': 8, 'emerald': 2},
    'tissu': {'string': 20, 'gold_nugget': 12, 'cookie': 8, 'emerald': 3, 'name_tag': 1, 'lead': 2},
    'metal': {'iron_nugget': 24, 'redstone': 10, 'gold_nugget': 8, 'iron_ingot': 3},
    'verre': {'glowstone_dust': 10, 'amethyst_shard': 8, 'glass_bottle': 10, 'quartz': 5},
    'neige': {'snowball': 16, 'carrot': 6, 'stick': 8, 'rabbit_foot': 1},
}
ETERNUEMENT = {'string': 14, 'gold_nugget': 14, 'feather': 10, 'cookie': 10, 'slime_ball': 8, 'amethyst_shard': 7, 'glowstone_dust': 7,
               'gold_ingot': 5, 'emerald': 5, 'experience_bottle': 5, 'name_tag': 2, 'diamond': 1}


def table(poids, prefixe='minecraft:'):
    return {'type': 'minecraft:empty', 'pools': [{'rolls': 1, 'entries': [
        {'type': 'minecraft:item', 'name': prefixe + k, 'weight': v} for k, v in poids.items() if v]}]}


def trouvailles():
    tables = {sol: table({**COMMUN, **p}) for sol, p in TROUVAILLES.items()}
    tables['eternuement'] = table(ETERNUEMENT)
    for nom, t in tables.items():
        w(f'{SRC}/data/{ID}/loot_table/balayage/{nom}.json', t)
        w(f'{O120}/data/{ID}/loot_tables/balayage/{nom}.json', t)
    corps = {**table({'poussiere': 1}, ID + ':'), 'type': 'minecraft:entity'}
    w(f'{SRC}/data/{ID}/loot_table/entities/mouton.json', corps)
    w(f'{O120}/data/{ID}/loot_tables/entities/mouton.json', corps)


def blocs():
    # La poubelle cassée garde le nom donné à l'enclume : chaque format l'écrit à sa façon.
    def table(nom):
        return {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{ID}:poubelle', **nom}]}]}
    copie = {'source': 'block_entity', 'include': ['minecraft:custom_name']}
    w(f'{SRC}/data/{ID}/loot_table/blocks/poubelle.json', table({'functions': [{'function': 'minecraft:copy_components', **copie}]}))
    w(f'{O120}/data/{ID}/loot_tables/blocks/poubelle.json', table({'functions': [{'function': 'minecraft:copy_name', 'source': 'block_entity'}]}))
    w(f'{O263}/data/{ID}/loot_table/blocks/poubelle.json', table({'modifier': {'type': 'minecraft:copy_components', **copie}}))
    # Solidité et Raccommodage (en 1.20.1, tout objet qui s'use y a droit).
    w(f'{SRC}/data/minecraft/tags/item/enchantable/durability.json', {'replace': False, 'values': [f'{ID}:balayette', f'{ID}:lisseuse']})
    tag = {'replace': False, 'values': [f'{ID}:poubelle']}
    w(f'{SRC}/data/minecraft/tags/block/mineable/pickaxe.json', tag)
    w(f'{O120}/data/minecraft/tags/blocks/mineable/pickaxe.json', tag)


# Réglages (platform/Reglages.java) : clé, nom, explication
REGLAGES = [
    ('dustMultiplier', ('Poussière', 'Dust'), ('Fréquence de la poussière. 1 : normale. 0 : jamais.', 'How often sweeping lifts dust. 1: normal. 0: never.')),
    ('findChance', ('Trouvailles', 'Finds'), ('Chance de trouvaille à chaque coup de balayette.', 'Chance per brush stroke to turn up a find.')),
    ('dustBunnyChance', ('Moutons de poussière', 'Dust bunnies'), ('Chance que la poussière soulevée détale sur ses pattes.', 'Chance that lifted dust runs off on its own feet.')),
    ('polishDays', ("Durée d'un sol lissé", 'Polished floor duration'), ('En jours de jeu.', 'In in-game days.')),
    ('robotRange', ('Rayon du robot', 'Robot range'), ('Distance de travail autour de la base, en blocs.', 'Working distance around its base, in blocks.')),
    ('catsRideRobots', ('Chats sur le robot', 'Cats on the robot'), ('Les chats peuvent monter sur le robot.', 'Cats may ride the robot vacuum.')),
    ('machineVolume', ('Volume des moteurs', 'Engine volume'), ('Robot et balayeuse.', 'Robot and sweeper.')),
]
C = f'{ID}.configuration.'

# clé : (français, anglais)
I, B, E, S, A, M = f'item.{ID}.', f'block.{ID}.', f'entity.{ID}.', f'subtitles.{ID}.', f'advancements.{ID}.', f'manuel.{ID}.'
LANG = {
    f'itemGroup.{ID}': ('Pelle & Balayette', 'Pelle & Balayette'),
    I + 'balayette': ('Balayette', 'Hand Brush'),
    I + 'balayette.usage': ('Maintenir le clic droit : balayer en tas', 'Hold right-click: sweep into a pile'),
    I + 'balayette.duo': ("Pelle dans l'autre main : balayer dedans", 'Dustpan in the other hand: sweep into it'),
    I + 'pelle': ('Pelle à poussière', 'Dustpan'),
    I + 'pelle.fill': ('Piles : %s / %s', 'Stacks: %s / %s'),
    I + 'pelle.scoop': ('Clic droit : ramasser les objets', 'Right-click: scoop up items'),
    I + 'pelle.unload': ('Accroupi + clic droit sur un conteneur : vider dedans', 'Sneak + right-click a container: empty into it'),
    I + 'pelle.dump': ('Accroupi + clic droit ailleurs : renverser', 'Sneak + right-click elsewhere: tip it out'),
    I + 'lisseuse': ('Lisseuse', 'Floor Polisher'),
    I + 'lisseuse.usage': ('Maintenir le clic droit : lisser le sol visé', 'Hold right-click: polish the floor'),
    I + 'lisseuse.effet': ('%s jour(s) sans poussière, et on marche plus vite', '%s day(s) without dust, and you walk faster'),
    I + 'poussiere': ('Boule de poussière', 'Dust Ball'),
    I + 'poussiere.usage': ('9 boules font un bloc de gravier', '9 balls make a block of gravel'),
    I + 'poussiere.mouton': ('Les moutons de poussière en raffolent', 'Dust bunnies love it'),
    I + 'mouton': ('Mouton de poussière', 'Dust Bunny'),
    I + 'mouton.usage': ('Clic droit au sol : le poser, il vous suit', 'Right-click the floor: put it down, it follows you'),
    I + 'mouton.nourrir': ('Mange la poussière et éternue des trouvailles', 'Eats dust and sneezes out finds'),
    I + 'mouton.reprendre': ('Accroupi + clic droit à main vide : le reprendre', 'Sneak + right-click empty-handed: pick it up'),
    I + 'robot': ('Aspirateur robot', 'Robot Vacuum'),
    I + 'robot.usage': ("Se pose au sol : c'est sa base", 'Place it on the floor: that is its base'),
    I + 'robot.vide': ('Un conteneur collé à la base : il s\'y vide seul', 'Container next to the base: it empties itself'),
    I + 'robot.pelle': ('Clic droit avec une pelle : récupérer son contenu', 'Right-click with a dustpan: take what it picked up'),
    I + 'robot.reprendre': ('Accroupi + clic droit : le reprendre', 'Sneak + right-click: pick it up'),
    I + 'balayeuse': ('Balayeuse autoportée', 'Ride-On Sweeper'),
    I + 'balayeuse.usage': ('Clic droit : monter à bord', 'Right-click: climb aboard'),
    I + 'balayeuse.coffre': ("Accroupi + clic droit, ou touche d'inventaire à bord : ouvrir le bac", 'Sneak + right-click, or inventory key aboard: open the hopper'),
    I + 'balayeuse.reprendre': ('Trois coups : la récupérer', 'Three hits: take it back'),
    B + 'poubelle': ('Poubelle', 'Trash Can'),
    B + 'poubelle.ouvrir': ('Clic droit : ouvrir', 'Right-click: open'),
    B + 'poubelle.vider': ('Accroupi + clic droit à main vide, deux fois : tout jeter', 'Sneak + right-click empty-handed, twice: throw it all away'),
    B + 'poubelle.confirmer': ('Encore une fois pour jeter %s piles pour de bon', 'Once more to throw away %s stacks for good'),
    B + 'poubelle.vide': ('La poubelle est vide', 'The trash can is empty'),
    B + 'poubelle.jete': ('Poubelle vidée', 'Trash can emptied'),
    B + 'sol_lisse': ('Sol lissé', 'Polished Floor'),
    E + 'robot': ('Aspirateur robot', 'Robot Vacuum'),
    E + 'robot.marche': ('Aspirateur robot : en marche (bac %s/%s)', 'Robot vacuum: on (bin %s/%s)'),
    E + 'robot.arret': ("Aspirateur robot : à l'arrêt (bac %s/%s)", 'Robot vacuum: off (bin %s/%s)'),
    E + 'robot.vide': ("Le bac de l'aspirateur est vide", "The robot's bin is empty"),
    E + 'robot.pelle_pleine': ('La pelle est pleine', 'The dustpan is full'),
    E + 'balayeuse.plein': ('Le bac de la balayeuse est plein', "The sweeper's hopper is full"),
    E + 'mouton': ('Mouton de poussière', 'Dust Bunny'),
    E + 'mouton.adopte': ('Il vous adopte !', 'It has adopted you!'),
    E + 'mouton.reste': ('Il vous attend ici', 'It waits here'),
    E + 'mouton.suit': ('Il vous suit', 'It follows you'),
    E + 'balayeuse': ('Balayeuse autoportée', 'Ride-On Sweeper'),
    S + 'balayer': ('Coup de balayette', 'Brush sweeps'),
    S + 'pelle_ramasse': ('Pelle qui racle', 'Dustpan scrapes'),
    S + 'pelle_vide': ('Pelle vidée', 'Dustpan empties'),
    S + 'lisser': ('Sol lissé', 'Floor polished'),
    S + 'poubelle_ouvre': ('Poubelle ouverte', 'Trash can opens'),
    S + 'poubelle_ferme': ('Poubelle fermée', 'Trash can closes'),
    S + 'aspirateur_boucle': ('Aspirateur robot', 'Robot vacuum hums'),
    S + 'balayeuse_boucle': ('Moteur de balayeuse', 'Sweeper engine'),
    S + 'robot_marche': ('Robot mis en marche', 'Robot starts'),
    S + 'robot_arret': ('Robot arrêté', 'Robot stops'),
    S + 'robot_fini': ('Robot de retour', 'Robot is back'),
    S + 'mouton_couine': ('Mouton de poussière qui couine', 'Dust bunny squeaks'),
    S + 'mouton_eternue': ('Mouton de poussière qui éternue', 'Dust bunny sneezes'),
    S + 'trouvaille': ('Trouvaille', 'Something turns up'),
    A + 'coup_de_balai.title': ('Coup de balai', 'Clean Sweep'),
    A + 'coup_de_balai.description': ('Balayer pour la première fois', 'Sweep for the first time'),
    A + 'grand_menage.title': ('Grand ménage', 'Spring Cleaning'),
    A + 'grand_menage.description': ('Vider sa pelle dans une poubelle', 'Empty your dustpan into a trash can'),
    A + 'miroir.title': ('Miroir, mon beau miroir', 'You Could Eat Off It'),
    A + 'miroir.description': ('Lisser un sol', 'Polish a floor'),
    A + 'trouvaille.title': ('Ça peut servir', 'Might Come in Handy'),
    A + 'trouvaille.description': ("Trouver un petit trésor en balayant", 'Find a little treasure while sweeping'),
    A + 'adopte.title': ('Adopté !', 'Finders Keepers'),
    A + 'adopte.description': ('Apprivoiser un mouton de poussière en lui offrant de la poussière', 'Tame a dust bunny by offering it dust'),
    A + 'employe_du_mois.title': ('Employé du mois', 'Employee of the Month'),
    A + 'employe_du_mois.description': ("Avoir un aspirateur robot qui rentre se vider tout seul", 'Own a robot vacuum that goes home to empty itself'),
    A + 'taxi.title': ('Taxi !', 'Taxi!'),
    A + 'taxi.description': ("Voir un chat se promener sur un aspirateur robot", 'Watch a cat ride a robot vacuum'),
    A + 'permis.title': ('Permis de balayer', 'Licence to Sweep'),
    A + 'permis.description': ('Prendre le volant de la balayeuse', 'Take the wheel of the sweeper'),
    A + 'sur_mesure.title': ('Sur mesure', 'Custom Paint Job'),
    A + 'sur_mesure.description': ('Repeindre un engin ou une mascotte avec une teinture', 'Dye a machine or a dust bunny'),
    # réglages (écran de configuration de NeoForge)
    C + 'title': ('Pelle & Balayette : réglages', 'Pelle & Balayette: settings'),
    C + 'section.pelle.et.balayette.server.toml': ('Monde', 'World'),
    C + 'section.pelle.et.balayette.synced.toml': ('Monde', 'World'),
    C + 'section.pelle.et.balayette.client.toml': ('Son', 'Sound'),
    C + 'section.pelle.et.balayette.server.toml.title': ('Réglages du monde', 'World settings'),
    C + 'section.pelle.et.balayette.synced.toml.title': ('Réglages du monde', 'World settings'),
    C + 'section.pelle.et.balayette.client.toml.title': ('Réglages du son', 'Sound settings'),
    **{C + k: v for nom, titre, aide in REGLAGES for k, v in ((nom, titre), (nom + '.tooltip', aide))},
    # mode d'emploi
    M + 'touche': ("Maintenir [%s] : mode d'emploi", 'Hold [%s]: how to use'),
    M + 'titre': ("Mode d'emploi", 'How to use'),
    M + 'tourner': ('Glisser : tourner la vue', 'Drag: rotate the view'),
    M + 'clavier': ('Glisser : tourner · Flèches : étapes · Espace : pause', 'Drag: rotate · Arrows: steps · Space: pause'),
    M + 'clic': ('Clic droit', 'Right-click'),
    M + 'maintenir': ('Maintenir le clic droit', 'Hold right-click'),
    M + 'accroupi': ('Accroupi + clic droit', 'Sneak + right-click'),
    M + 'balayette.1': ('Des objets traînent partout ? La balayette les rassemble.', 'Items lying around? The hand brush gathers them.'),
    M + 'balayette.2': ('Chaque coup les pousse vers un seul tas, juste devant vous.', 'Each stroke pushes them into a single pile right in front of you.'),
    M + 'balayette.3': ('Balayer décolle de la poussière, surtout sur la laine. Et de temps en temps, une vraie trouvaille !', 'Sweeping lifts dust, especially off wool. And now and then, a real find!'),
    M + 'balayette.4': ("Avec la pelle dans l'autre main, tout part directement dedans.", 'With the dustpan in your other hand, everything goes straight in.'),
    M + 'pelle.1': ("La pelle ramasse les objets visés, jusqu'à 9 piles.", 'The dustpan scoops up the items you aim at, up to 9 stacks.'),
    M + 'pelle.2': ("La jauge sous l'icône montre la place qui reste.", 'The bar under its icon shows how full it is.'),
    M + 'pelle.3': ('Sur un coffre ou une poubelle, elle se vide dedans.', 'On a chest or a trash can, it empties into it.'),
    M + 'pelle.4': ('Ailleurs, elle se renverse au sol.', 'Anywhere else, it tips out onto the floor.'),
    M + 'lisseuse.1': ('La lisseuse fait briller le sol, sur 3 blocs de côté.', 'The polisher makes the floor shine, 3 blocks across.'),
    M + 'lisseuse.2': ('Sur un sol lisse, plus de poussière, et on marche un peu plus vite.', 'A polished floor makes no dust, and you walk a little faster.'),
    M + 'lisseuse.3': ("L'éclat faiblit chaque jour et finit par disparaître. Repassez pour le raviver.", 'The shine fades each day and finally disappears. Polish again to renew it.'),
    M + 'poubelle.1': ("La poubelle garde 27 piles, comme un coffre. Le couvercle s'ouvre tout seul.", 'The trash can holds 27 stacks, like a chest. The lid opens by itself.'),
    M + 'poubelle.2': ("La pelle, l'aspirateur robot et les entonnoirs peuvent s'y vider.", 'The dustpan, the robot vacuum and hoppers can empty into it.'),
    M + 'poubelle.3': ('À main vide, deux fois de suite : tout est jeté pour de bon.', 'Empty-handed, twice in a row: everything is thrown away for good.'),
    M + 'balayeuse.1': ('La balayeuse se conduit : avancer, reculer, tourner.', 'Drive the sweeper: forward, back, turn.'),
    M + 'balayeuse.2': ('Ses brosses avalent tout sur 3 blocs de large, et gardent 27 piles.', 'Its brushes swallow everything 3 blocks wide and hold 27 stacks.'),
    M + 'balayeuse.3': ("Son bac s'ouvre comme un coffre. Garée au-dessus d'un entonnoir, elle se vide toute seule.", 'Its hopper opens like a chest. Parked over a hopper block, it empties itself.'),
    M + 'robot.1': ('Posez le robot : cet endroit devient sa base.', 'Place the robot: that spot becomes its base.'),
    M + 'robot.2': ('Il cherche seul les objets et la poussière, tout autour de sa base.', 'It finds items and dust by itself, all around its base.'),
    M + 'robot.3': ('Une poubelle ou un coffre collé à la base ? Il rentre s\'y vider.', 'A trash can or chest next to the base? It goes home to empty itself.'),
    M + 'robot.4': ("Un clic l'arrête ou le relance. Avec une pelle en main, le clic récupère ce qu'il a ramassé.", 'A click stops or restarts it. With a dustpan in hand, the click takes what it picked up.'),
    M + 'robot.5': ('Une teinture en main, un clic le repeint. Et les chats adorent monter dessus.', 'Click with a dye to repaint it. And cats love riding on it.'),
    M + 'mouton.1': ('En balayant, il arrive que la poussière détale sur ses pattes.', 'While you sweep, the dust sometimes runs off on its own feet.'),
    M + 'mouton.2': ("Offrez-lui une boule de poussière ou deux : il vous adopte et vous suit.", 'Offer it a dust ball or two: it adopts you and follows you.'),
    M + 'mouton.3': ('Il avale la poussière qui traîne. À la neuvième, il éternue une trouvaille !', 'It gobbles up dust lying around. After the ninth, it sneezes out a find!'),
    M + 'mouton.4': ('Les teintures lui vont bien. À main vide : assis, ou debout.', 'Dyes suit it. Empty-handed: sit, or stand up.'),
}


def langues():
    w(f'{SRC}/assets/{ID}/lang/fr_fr.json', {k: v[0] for k, v in LANG.items()})
    w(f'{SRC}/assets/{ID}/lang/en_us.json', {k: v[1] for k, v in LANG.items()})


def mise_a_jour():
    """Fichier lu par Forge et NeoForge pour signaler une nouvelle version dans la liste des mods."""
    with open(os.path.join(ROOT, 'gradle.properties'), encoding='utf-8') as f:
        version = next(l.split('=')[1].strip() for l in f if l.startswith('mod_version'))
    promos = {f'{mc}-{etat}': version for mc in ('1.20.1', '1.21', '1.21.1', '26.3') for etat in ('latest', 'recommended')}
    w(f'{ROOT}/updates.json', {'homepage': 'https://github.com/Loup0007A/pelle-et-balayette/releases', 'promos': promos})


if __name__ == '__main__':
    for d in (f'{SRC}/data', f'{O120}/data', f'{O263}/data'):
        shutil.rmtree(d, ignore_errors=True)
    recettes(); livre(); succes(); trouvailles(); blocs(); langues(); mise_a_jour()
