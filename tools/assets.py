#!/usr/bin/env python3
"""Génère les textures, les modèles 3D, le logo et les aperçus de la pelle et de la balayette.

    python3 tools/assets.py            # ressources du mod
    python3 tools/assets.py --preview  # en plus : curseforge/screenshots/modeles.png
"""
import json, math, os, random, sys
from PIL import Image, ImageDraw, ImageEnhance

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ID = 'pelle_et_balayette'
ASSETS = os.path.join(ROOT, 'src/main/resources/assets', ID)


# ───────────── textures 16×16 ─────────────

BASES = {
    'bois': (168, 116, 66), 'bois_fonce': (112, 72, 40), 'crin': (224, 186, 98), 'crin_pointe': (190, 146, 66),
    'laiton': (214, 168, 70), 'email': (44, 128, 138), 'email_fonce': (30, 92, 104), 'acier': (176, 186, 192),
    'caoutchouc': (52, 52, 58), 'ficelle': (178, 48, 44),
    'jaune': (240, 180, 36), 'jaune_fonce': (198, 138, 22), 'chassis': (74, 80, 92), 'gyrophare': (255, 132, 30),
    'phare': (255, 246, 206), 'cuir': (92, 52, 40), 'plastique': (236, 238, 242), 'plastique_gris': (150, 158, 170),
    'led': (72, 232, 128), 'feutre': (214, 204, 186), 'poussiere': (150, 143, 134), 'vert': (62, 112, 74),
    'vert_fonce': (42, 80, 54), 'chenille': (40, 40, 44),
    # matières neutres, teintes en jeu
    'peinture': (240, 240, 240), 'peinture_fonce': (198, 198, 198), 'duvet': (236, 236, 236),
    'oeil': (24, 22, 30), 'rose': (238, 150, 160)}
TEIGNABLES = ('peinture', 'peinture_fonce', 'duvet')
# Couleurs d'origine : les mêmes que dans mesh/Modeles.java
COULEURS = {'robot': (0x35, 0xA7, 0xB5), 'balayeuse': (0xF7, 0xBC, 0x2C), 'mouton': (0xE2, 0xD6, 0xC6)}
TEXTURES = list(BASES)


def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


def texture(kind):
    rnd = random.Random(kind)
    im = Image.new('RGBA', (16, 16))
    base = BASES[kind]
    grain = [rnd.uniform(0.86, 1.12) for _ in range(16)]
    for y in range(16):
        for x in range(16):
            k = rnd.uniform(0.95, 1.05)
            if kind.startswith('bois'):
                k *= grain[(y + (1 if (x + y * 3) % 11 > 6 else 0)) % 16]
            elif kind.startswith('crin'):
                k *= grain[x] * (1.08 - y * 0.012)
            elif kind in ('laiton', 'acier', 'chassis'):
                k *= 1.22 if (x + y) % 9 in (0, 1) else (0.9 if y % 5 == 4 else 1.0)
            elif kind.startswith(('email', 'jaune', 'vert', 'plastique', 'peinture')):
                k *= 1.28 if (x - y) % 13 == 3 else 1.0
                if rnd.random() < 0.02:
                    k *= 1.35
            elif kind == 'chenille':
                k *= 1.45 if y % 4 == 0 else (0.8 if y % 4 == 2 else 1.0)
            elif kind == 'duvet':
                k *= rnd.uniform(0.88, 1.08)
            elif kind in ('feutre', 'poussiere'):
                k *= rnd.uniform(0.82, 1.16)
            elif kind == 'cuir':
                k *= 1.35 if (x % 5 == 0 or y % 5 == 0) else 1.0
            elif kind in ('phare', 'led', 'gyrophare'):
                k *= 1.12 if 3 < x < 12 and 3 < y < 12 else 0.9
            elif kind == 'caoutchouc':
                k *= 1.25 if (x % 3 == 0 and y % 3 == 0) else 1.0
            elif kind == 'ficelle':
                k *= 1.3 if (x + y) % 4 == 0 else (0.75 if (x + y) % 4 == 2 else 1.0)
            im.putpixel((x, y), shade(base, k) + (255,))
    return im




# ───────────── modèles ─────────────

def box(x1, y1, z1, x2, y2, z2, tex, rot=None):
    """Un pavé ; rot = (axe, angle, origine)."""
    return {'from': [x1, y1, z1], 'to': [x2, y2, z2], 'tex': tex, 'rot': rot}


def balayette():
    e = []
    # dos en bois, chanfreiné sur deux niveaux
    e.append(box(0, 6, 4.5, 12, 7.5, 11.5, 'bois'))
    e.append(box(0.5, 7.5, 5, 11.5, 8.25, 11, 'bois'))
    e.append(box(1.5, 8.25, 6, 10.5, 8.75, 10, 'bois_fonce'))
    # virole en laiton et ses rivets
    e.append(box(-0.25, 5, 4.25, 12.25, 6, 11.75, 'laiton'))
    for x in (1.5, 5.75, 10):
        e.append(box(x, 5.25, 4, x + 0.5, 5.75, 4.25, 'acier'))
        e.append(box(x, 5.25, 11.75, x + 0.5, 5.75, 12, 'acier'))
    # touffes de crin, évasées aux deux bouts et sur les flancs
    for col in range(6):
        for row in range(3):
            x = 0.2 + col * 2.0
            z = 4.7 + row * 2.3
            rot = None
            if col in (0, 5):
                rot = ('z', -22.5 if col == 0 else 22.5, [x + 0.8, 5, z + 1])
            elif row != 1:
                rot = ('x', 22.5 if row == 0 else -22.5, [x + 0.8, 5, z + 1])
            low = 1.0 + ((col * 7 + row * 3) % 3) * 0.2
            e.append(box(x, 2.4, z, x + 1.6, 5, z + 2.0, 'crin', rot))
            e.append(box(x + 0.25, low, z + 0.3, x + 1.35, 2.4, z + 1.7, 'crin_pointe', rot))
    # manche : col, poignée gainée, ligatures, anneau de suspension
    e.append(box(12, 6.25, 6.75, 13.5, 7.75, 9.25, 'bois'))
    e.append(box(13.5, 6.4, 7, 19, 7.6, 9, 'bois'))
    e.append(box(15, 6.2, 6.8, 19, 7.8, 9.2, 'bois_fonce'))
    for x in (14.25, 19):
        e.append(box(x, 6.05, 6.65, x + 0.6, 7.95, 9.35, 'ficelle'))
    e.append(box(19.6, 6.5, 6, 20.6, 7.5, 10, 'bois'))
    e.append(box(20.6, 6.5, 6, 22, 7.5, 7, 'bois'))
    e.append(box(20.6, 6.5, 9, 22, 7.5, 10, 'bois'))
    e.append(box(22, 6.5, 6.25, 22.8, 7.5, 9.75, 'bois'))
    # cordelette pendue à l'anneau
    e.append(box(21, 3.5, 7.75, 21.3, 6.5, 8.05, 'ficelle'))
    e.append(box(20.7, 2.7, 7.45, 21.6, 3.5, 8.35, 'ficelle'))
    return e


def pelle():
    e = []
    # fond et bec biseauté, bordé de caoutchouc
    e.append(box(1, 0.3, 3, 15, 1, 12, 'email'))
    e.append(box(1, 0.15, 1.2, 15, 0.6, 3, 'acier'))
    e.append(box(1, 0, -0.2, 15, 0.35, 1.2, 'caoutchouc'))
    # nervures du fond
    for x in (4.5, 7.75, 11):
        e.append(box(x, 1, 4, x + 0.5, 1.2, 11, 'email_fonce'))
    # flancs : montent en marches vers l'arrière, avec un jonc d'acier
    for z1, z2, h in ((2, 4, 1.6), (4, 6, 2.6), (6, 8.5, 3.6), (8.5, 12, 4.6)):
        for x1, x2 in ((0.5, 1.5), (14.5, 15.5)):
            e.append(box(x1, 0.3, z1, x2, h, z2, 'email'))
            e.append(box(x1 - 0.1, h, z1, x2 + 0.1, h + 0.4, z2, 'acier'))
    # dos et auvent
    e.append(box(0.5, 0.3, 12, 15.5, 5, 13, 'email_fonce'))
    e.append(box(0.4, 5, 10.5, 15.6, 5.6, 13.1, 'email'))
    e.append(box(0.3, 4.9, 10.1, 15.7, 5.3, 10.5, 'acier'))
    # rivets
    for x in (2, 5, 10.5, 13.5):
        e.append(box(x, 2.2, 13, x + 0.5, 2.7, 13.25, 'acier'))
    # manche : platine, col, poignée caoutchouc, bague, anneau
    e.append(box(5.5, 1.5, 13, 10.5, 4.5, 13.5, 'acier'))
    e.append(box(7, 2.25, 13.5, 9, 3.75, 16, 'email_fonce'))
    e.append(box(6.75, 2, 16, 9.25, 4, 16.6, 'laiton'))
    e.append(box(6.9, 2.15, 16.6, 9.1, 3.85, 22, 'bois'))
    for z in (17.2, 18.4, 19.6, 20.8):
        e.append(box(6.7, 1.95, z, 9.3, 4.05, z + 0.6, 'caoutchouc'))
    e.append(box(6.75, 2, 22, 9.25, 4, 22.6, 'laiton'))
    e.append(box(6, 2.5, 22.6, 10, 3.5, 23.4, 'acier'))
    e.append(box(6, 2.5, 23.4, 7, 3.5, 25, 'acier'))
    e.append(box(9, 2.5, 23.4, 10, 3.5, 25, 'acier'))
    e.append(box(6.25, 2.5, 25, 9.75, 3.5, 25.8, 'acier'))
    return e


def roue(cx, cy, cz, r, w, tex='chenille', moyeu='acier'):
    """Roue ronde (axe x) : quatre pavés croisés par 22,5° et un moyeu."""
    e = []
    h = r * 0.4142
    for a in (0, 45, -45):
        e.append(box(cx - w / 2 + abs(a) * 0.0004, cy - r, cz - h, cx + w / 2 - abs(a) * 0.0004, cy + r, cz + h, tex,
                     ('x', a, [cx, cy, cz]) if a else None))
    e.append(box(cx - w / 2 + 0.01, cy - h, cz - r, cx + w / 2 - 0.01, cy + h, cz + r, tex))
    e.append(box(cx - w / 2 - 0.2, cy - r * 0.4, cz - r * 0.4, cx + w / 2 + 0.2, cy + r * 0.4, cz + r * 0.4, moyeu))
    return e


def disque(cx, y1, y2, cz, r, tex, eps=0.0):
    """Disque horizontal (octogone) : quatre pavés tournés, bords rabotés pour ne jamais scintiller."""
    h = r * 0.4142
    e = []
    for n, a in enumerate((0, 45, -45)):
        d = eps + n * 0.02
        e.append(box(cx - r, y1 + d, cz - h, cx + r, y2 - d, cz + h, tex, ('y', a, [cx, y1, cz]) if a else None))
    e.append(box(cx - h, y1 + 0.05, cz - r, cx + h, y2 - 0.05, cz + r, tex))
    return e


def brosse_disque(cx, y, cz, r):
    """Brosse ronde qui tourne à plat : moyeu, plateau et huit touffes évasées."""
    e = disque(cx, y + 1.6, y + 2.6, cz, r * 0.62, 'chassis')
    e.append(box(cx - 0.7, y + 2.5, cz - 0.7, cx + 0.7, y + 4, cz + 0.7, 'acier'))
    for a in (0, 45):
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            x, z = cx + dx * r * 0.68, cz + dz * r * 0.68
            e.append(box(x - 0.95, y, z - 0.95, x + 0.95, y + 1.7, z + 0.95, 'crin', ('y', a, [cx, y, cz]) if a else None))
            x, z = cx + dx * r * 0.88, cz + dz * r * 0.88
            e.append(box(x - 0.55, y, z - 0.55, x + 0.55, y + 0.9, z + 0.55, 'crin_pointe', ('y', a, [cx, y, cz]) if a else None))
    return e


def lisseuse():
    """Balai à feutre : semelle large, rotule en laiton, long manche."""
    e = [box(1, 0, 4.5, 15, 1.2, 11.5, 'feutre'), box(0.6, 1.2, 4.1, 15.4, 2.2, 11.9, 'bois'),
         box(1.6, 2.2, 5.2, 14.4, 2.8, 10.8, 'bois_fonce')]
    for x in (2.2, 12.8):
        for z in (5.8, 9.2):
            e.append(box(x, 2.8, z, x + 1, 3.1, z + 1, 'laiton'))
    e += [box(5.6, 2.8, 6.4, 6.6, 5, 9.6, 'laiton'), box(9.4, 2.8, 6.4, 10.4, 5, 9.6, 'laiton'),
          box(5.2, 3.6, 7.4, 10.8, 4.6, 8.6, 'acier'), box(7, 3.2, 7, 9, 7, 9, 'laiton'),
          box(7.25, 7, 7.25, 8.75, 27, 8.75, 'bois'), box(7, 9, 7, 9, 9.6, 9, 'ficelle'),
          box(7, 16, 7, 9, 23, 9, 'bois_fonce'), box(6.9, 15.6, 6.9, 9.1, 16.2, 9.1, 'ficelle'),
          box(6.9, 22.8, 6.9, 9.1, 23.4, 9.1, 'ficelle'), box(6.9, 27, 6.9, 9.1, 28.2, 9.1, 'laiton'),
          box(7.4, 28.2, 6.6, 8.6, 30.4, 7.4, 'ficelle'), box(7.4, 28.2, 8.6, 8.6, 30.4, 9.4, 'ficelle'),
          box(7.4, 30.4, 6.6, 8.6, 31.2, 9.4, 'ficelle')]
    return e


def poubelle_cuve():
    """Cuve hexagonale à nervures, cerclages, poignées et pédale (façade vers -z)."""
    e = [box(3, 0, 3, 13, 1, 13, 'vert_fonce'), box(3, 1, 3, 13, 12, 4, 'vert'), box(3, 1, 12, 13, 12, 13, 'vert'),
         box(3, 1, 4, 4, 12, 12, 'vert'), box(12, 1, 4, 13, 12, 12, 'vert'), box(4, 1, 4, 12, 1.4, 12, 'chassis')]
    # doublure intérieure sombre, visible couvercle ouvert
    e += [box(4, 1.4, 4, 12, 11.9, 4.1, 'chassis'), box(4, 1.4, 11.9, 12, 11.9, 12, 'chassis'),
          box(4, 1.4, 4.1, 4.1, 11.9, 11.9, 'chassis'), box(11.9, 1.4, 4.1, 12, 11.9, 11.9, 'chassis')]
    for x in (4.2, 7.4, 10.6):
        e.append(box(x, 1.6, 2.6, x + 1.2, 9.6, 3, 'vert_fonce'))
        e.append(box(x, 1.6, 13, x + 1.2, 9.6, 13.4, 'vert_fonce'))
        e.append(box(2.6, 1.6, x, 3, 9.6, x + 1.2, 'vert_fonce'))
        e.append(box(13, 1.6, x, 13.4, 9.6, x + 1.2, 'vert_fonce'))
    for y, h in ((0.6, 0.8), (10.4, 1.0)):
        e += [box(2.5, y, 2.5, 13.5, y + h, 3.02, 'acier'), box(2.5, y, 12.98, 13.5, y + h, 13.5, 'acier'),
              box(2.5, y, 3.02, 3.02, y + h, 12.98, 'acier'), box(12.98, y, 3.02, 13.5, y + h, 12.98, 'acier')]
    for x1, x2 in ((1.6, 2.5), (13.5, 14.4)):
        e += [box(x1, 8, 6, x2, 8.8, 6.8, 'acier'), box(x1, 8, 9.2, x2, 8.8, 10, 'acier')]
    e += [box(1.4, 7.8, 6, 2, 9, 10, 'chassis'), box(14, 7.8, 6, 14.6, 9, 10, 'chassis')]
    e += [box(6.4, 0.2, 1.2, 9.6, 0.8, 2.5, 'caoutchouc'), box(6.2, 6, 2.3, 9.8, 8.4, 2.65, 'plastique'),
          box(7.6, 6.4, 2.2, 8.4, 8, 2.35, 'vert_fonce'), box(6, 11.4, 13, 10, 12.4, 13.8, 'acier')]
    return e


def poubelle_couvercle():
    e = [box(2.4, 12, 2.4, 13.6, 12.8, 13.6, 'acier'), box(3, 12.8, 3, 13, 13.6, 13, 'vert'),
         box(4.2, 13.6, 4.2, 11.8, 14.2, 11.8, 'vert_fonce'), box(6, 14.2, 7.4, 6.8, 15.2, 8.6, 'acier'),
         box(9.2, 14.2, 7.4, 10, 15.2, 8.6, 'acier'), box(6, 15.2, 7.4, 10, 15.9, 8.6, 'chassis'),
         box(6.6, 12.1, 1.9, 9.4, 12.7, 2.4, 'chassis')]
    return e


def robot_corps():
    e = disque(8, 0.7, 2.8, 8, 6.4, 'plastique')
    e += disque(8, 2.8, 3.3, 8, 5.6, 'peinture')
    e += disque(8, 1.3, 2.1, 8, 6.55, 'chassis')
    # pare-chocs avant, capteurs, bouton
    e += [box(4.6, 1.0, 1.05, 11.4, 2.5, 1.6, 'caoutchouc'), box(5.4, 1.5, 0.95, 6.6, 2.1, 1.05, 'acier'),
          box(9.4, 1.5, 0.95, 10.6, 2.1, 1.05, 'acier'), box(7.5, 1.4, 0.95, 8.5, 2.2, 1.05, 'phare'),
          box(6.6, 3.3, 3.6, 9.4, 3.45, 5, 'chassis'), box(6, 3.3, 11.4, 10, 3.45, 11.8, 'chassis'), box(6, 3.3, 12.2, 10, 3.45, 12.6, 'chassis')]
    return e


def robot_tourelle():
    return disque(8, 3.3, 4.2, 8.6, 1.9, 'chassis') + disque(8, 4.2, 4.6, 8.6, 2.1, 'plastique') + [box(7.6, 3.5, 6.5, 8.4, 4.0, 6.75, 'phare')]


def robot_brosse(cx, cz):
    e = [box(cx - 0.5, 0.35, cz - 0.5, cx + 0.5, 0.8, cz + 0.5, 'acier')]
    for a in (0, 45):
        e.append(box(cx - 2.4, 0.1, cz - 0.22, cx + 2.4, 0.42, cz + 0.22, 'crin', ('y', a, [cx, 0.2, cz]) if a else None))
        e.append(box(cx - 0.22, 0.12, cz - 2.4, cx + 0.22, 0.4, cz + 2.4, 'crin_pointe', ('y', a, [cx, 0.2, cz]) if a else None))
    return e


def balayeuse_corps():
    """Balayeuse autoportée, avant vers -z. Unités modèle (16 = un bloc), au sol y = 0."""
    e = [box(-1, 4, -6, 17, 7, 22, 'chassis'),
         # nez et trémie
         box(0, 7, -7, 16, 11, 1, 'peinture'), box(1, 11, -6, 15, 12.5, 0, 'peinture_fonce'), box(-0.4, 5, -8, 16.4, 7.4, -6.8, 'caoutchouc'),
         box(2, 8, -7.4, 5, 10, -7, 'phare'), box(11, 8, -7.4, 14, 10, -7, 'phare'), box(6.2, 7.9, -7.3, 9.8, 10.1, -7, 'chassis'),
         # plancher et marchepieds
         box(0, 7, 1, 16, 7.6, 10, 'caoutchouc'), box(-2.4, 5, 2, -1, 5.8, 9, 'acier'), box(17, 5, 2, 18.4, 5.8, 9, 'acier'),
         # capot moteur
         box(0, 7, 12, 16, 14, 23, 'peinture'), box(1, 14, 13, 15, 15.4, 22, 'peinture_fonce'), box(-0.3, 9, 12.6, 16.3, 10, 23.3, 'chassis'),
         # siège
         box(3, 14.6, 9.4, 13, 15.4, 12, 'chassis'), box(3, 12.6, 6.4, 13, 14.4, 14, 'cuir'), box(3.4, 14.4, 12.4, 12.6, 22, 14.2, 'cuir'),
         box(5, 7.6, 9, 11, 12.6, 12, 'chassis'),
         # colonne de direction
         box(7, 7.6, 0.2, 9, 14.4, 1.6, 'chassis'), box(5.4, 12.4, -0.4, 10.6, 14, 1.2, 'peinture_fonce'),
         # pot d'échappement, mât
         box(14, 15.4, 18, 15.2, 20.5, 19.2, 'acier'), box(13.7, 20.5, 17.7, 15.5, 21.1, 19.5, 'chassis'),
         box(1.2, 15.4, 19.6, 1.9, 23, 20.3, 'acier')]
    for x in (3.4, 6, 8.6, 11.2):
        e.append(box(x, 9.9 + 0.9, 23, x + 1.4, 13, 23.25, 'chassis'))
    # garde-boue
    for x1, x2 in ((-2.6, 0), (16, 18.6)):
        e.append(box(x1, 8.4, 13.4, x2, 9.4, 21.6, 'chassis'))
    # bras des brosses
    e += [box(-2.4, 5.4, -7, -0.9, 6.4, -4.6, 'acier'), box(16.9, 5.4, -7, 18.4, 6.4, -4.6, 'acier')]
    return e


def balayeuse_volant():
    e = [box(7.6, 14, -0.1, 8.4, 15.4, 0.7, 'acier')]
    e += [box(4.6, 15.2, -3, 11.4, 16, -2.2, 'caoutchouc'), box(4.6, 15.2, 2.8, 11.4, 16, 3.6, 'caoutchouc'),
          box(4.6, 15.21, -2.2, 5.4, 15.99, 2.8, 'caoutchouc'), box(10.6, 15.21, -2.2, 11.4, 15.99, 2.8, 'caoutchouc'),
          box(5.4, 15.35, 0, 10.6, 15.85, 0.6, 'acier'), box(7.7, 15.36, -2.2, 8.3, 15.84, 2.8, 'acier'),
          box(7.1, 15.3, -0.6, 8.9, 16.1, 1.2, 'peinture_fonce')]
    return e


def rouleau(cy, cz, r, x1, x2):
    """Brosse cylindrique (axe x)."""
    e = [box(x1 - 0.5, cy - 0.6, cz - 0.6, x2 + 0.5, cy + 0.6, cz + 0.6, 'acier')]
    for n, a in enumerate((0, 22.5, 45, -22.5)):
        d = n * 0.07
        e.append(box(x1 + d, cy - r, cz - 0.6, x2 - d, cy + r, cz + 0.6, 'crin', ('x', a, [8, cy, cz]) if a else None))
        e.append(box(x1 + d + 0.03, cy - 0.6, cz - r, x2 - d - 0.03, cy + 0.6, cz + r, 'crin_pointe', ('x', a, [8, cy, cz]) if a else None))
    return e


def poussiere():
    """Mouton de poussière."""
    return [box(4, 0, 5, 12, 3, 11, 'poussiere'), box(5, 0, 3.6, 10.6, 2.2, 12.4, 'poussiere', ('y', 22.5, [8, 0, 8])),
            box(5.4, 3, 6, 10.4, 5, 10, 'poussiere', ('y', -22.5, [8, 0, 8])), box(3, 0, 7, 5, 1.6, 9.4, 'poussiere'),
            box(11, 0, 6, 13.2, 1.3, 8.4, 'poussiere'), box(6.8, 5, 7.2, 8.6, 6, 8.8, 'poussiere'),
            box(9.4, 2.6, 5.6, 11, 4, 7, 'poussiere', ('z', 22.5, [10, 3, 6])), box(4.4, 2.8, 9, 6, 4, 10.4, 'poussiere', ('x', 22.5, [5, 3, 9.6]))]


def mouton_corps():
    """Le mouton de poussière vivant : une boule de duvet, avant vers -z."""
    e = [box(4.6, 1.2, 4.8, 11.4, 6.8, 11.2, 'duvet'),
         box(5.4, 0.8, 4.2, 10.6, 6.2, 11.9, 'duvet'), box(4.0, 1.7, 5.6, 12.0, 5.9, 10.6, 'duvet'),
         box(5.6, 6.2, 5.6, 10.4, 7.6, 10.4, 'duvet', ('y', 22.5, [8, 6, 8])),
         box(5.4, 1.4, 5.4, 10.6, 6.7, 10.6, 'duvet', ('y', 45, [8, 4, 8])),
         box(5.0, 1.5, 5.2, 11.0, 6.5, 10.8, 'duvet', ('z', 22.5, [8, 4, 8])),
         # houppe, mèches et queue
         box(7.3, 7.2, 5.4, 8.7, 8.7, 6.6, 'duvet', ('z', 22.5, [8, 7, 6])), box(6.5, 7.2, 6.6, 7.7, 8.3, 7.8, 'duvet', ('x', -22.5, [7, 7, 7])),
         box(6.7, 2.6, 11.4, 9.3, 5.2, 13.4, 'duvet', ('x', 22.5, [8, 4, 12])),
         # museau et joues
         box(7.4, 3.2, 3.75, 8.6, 4.0, 4.25, 'rose'), box(4.9, 2.5, 4.0, 6.1, 3.1, 4.85, 'rose'), box(9.9, 2.5, 4.0, 11.1, 3.1, 4.85, 'rose')]
    for x in (5.6, 8.8):
        e += [box(x, 0, 4.4, x + 1.6, 1.3, 6.6, 'duvet'), box(x, 0, 9.0, x + 1.6, 1.3, 11.2, 'duvet')]
    return e


def mouton_yeux():
    e = []
    for x in (5.2, 9.0):
        e += [box(x, 3.3, 3.9, x + 1.8, 5.6, 4.85, 'oeil'), box(x + 0.2, 4.6, 3.8, x + 0.95, 5.35, 4.0, 'plastique'),
              box(x + 1.2, 3.6, 3.8, x + 1.55, 3.95, 4.0, 'plastique')]
    return e


def mouton_oreille(x, a):
    o = [x, 6.6, 8]
    return [box(x - 1.0, 6.4, 7.2, x + 1.0, 10.2, 8.7, 'duvet', ('z', a, o)), box(x - 0.55, 7.0, 7.0, x + 0.55, 9.8, 7.3, 'rose', ('z', a, o)),
            box(x - 0.6, 10.2, 7.45, x + 0.6, 10.9, 8.45, 'duvet', ('z', a, o))]


def deplacer(els, dx, dy, dz):
    out = []
    for el in els:
        d = (dx, dy, dz)
        r = el['rot'] and (el['rot'][0], el['rot'][1], [a + b for a, b in zip(el['rot'][2], d)])
        out.append({**el, 'from': [a + b for a, b in zip(el['from'], d)], 'to': [a + b for a, b in zip(el['to'], d)], 'rot': r})
    return out


# Pièces mobiles : nom → (pivot en unités modèle, éléments). « corps » ne bouge pas.
MESHES = {
    'balayette': {'corps': ([8, 8, 8], balayette())},
    'pelle': {'corps': ([8, 8, 8], pelle())},
    'lisseuse': {'corps': ([8, 0, 8], lisseuse()[:9]), 'manche': ([8, 4.1, 8], lisseuse()[9:])},
    'poussiere': {'corps': ([8, 0, 8], poussiere())},
    'poubelle': {'corps': ([8, 0, 8], poubelle_cuve()), 'couvercle': ([8, 12, 13.4], poubelle_couvercle())},
    'robot': {'corps': ([8, 0, 8], robot_corps()), 'tourelle': ([8, 0, 8.6], robot_tourelle()),
              'voyant': ([8, 3.4, 4.3], [box(7.6, 3.45, 3.9, 8.4, 3.62, 4.7, 'led')]),
              'brosse_g': ([3.4, 0, 3.4], robot_brosse(3.4, 3.4)), 'brosse_d': ([12.6, 0, 3.4], robot_brosse(12.6, 3.4))},
    'mouton': {'corps': ([8, 0, 8], mouton_corps()), 'yeux': ([8, 4.4, 4.1], mouton_yeux()),
               'oreille_g': ([6.0, 6.8, 8], mouton_oreille(6.0, 22.5)), 'oreille_d': ([10.0, 6.8, 8], mouton_oreille(10.0, -22.5))},
    'balayeuse': {'corps': ([8, 0, 8], balayeuse_corps()), 'volant': ([8, 15.4, 0.3], balayeuse_volant()),
                  'gyrophare': ([1.55, 23, 19.95], [box(0.4, 23, 18.8, 2.7, 23.5, 21.1, 'chassis'),
                                                   box(0.65, 23.5, 19.05, 2.45, 25.6, 20.85, 'gyrophare'),
                                                   box(0.6, 23.9, 19.6, 1.0, 25.2, 20.3, 'phare')]),
                  'roue_avg': ([-0.2, 3, 5.4], roue(-0.6, 3, 5.4, 3, 2.4)), 'roue_avd': ([16.2, 3, 5.4], roue(16.6, 3, 5.4, 3, 2.4)),
                  'roue_arg': ([-0.6, 4, 17.5], roue(-1.2, 4, 17.5, 4, 2.6)), 'roue_ard': ([16.6, 4, 17.5], roue(17.2, 4, 17.5, 4, 2.6)),
                  'brosse_g': ([-1.6, 0, -7.6], brosse_disque(-1.6, 0.1, -7.6, 4.4)),
                  'brosse_d': ([17.6, 0, -7.6], brosse_disque(17.6, 0.1, -7.6, 4.4)),
                  'rouleau': ([8, 2.6, 0], rouleau(2.6, 0, 2.5, 1, 15))},
}


for _nom, _rgb in COULEURS.items():
    for _, _els in MESHES[_nom].values():
        for _el in _els:
            if _el['tex'] in TEIGNABLES:
                _el['teinte'] = _rgb


def tout(nom):
    return [el for _, els in MESHES[nom].values() for el in els]


# ───────────── rendu (même convention que Minecraft) ─────────────

def rot(p, axis, deg):
    a = math.radians(deg)
    c, s = math.cos(a), math.sin(a)
    x, y, z = p
    if axis == 'x':
        return (x, y * c - z * s, y * s + z * c)
    if axis == 'y':
        return (x * c + z * s, y, -x * s + z * c)
    return (x * c - y * s, x * s + y * c, z)


FACES = {'down': [0, 4, 5, 1], 'up': [2, 3, 7, 6], 'north': [0, 1, 3, 2], 'south': [4, 6, 7, 5],
         'west': [0, 2, 6, 4], 'east': [1, 5, 7, 3]}
NORMALS = {'down': (0, -1, 0), 'up': (0, 1, 0), 'north': (0, 0, -1), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0)}


def polygons(elements, angles):
    """Faces visibles, dans le repère écran (unités modèle, centrées sur 8,8,8)."""
    colors = {t: texture(t).resize((1, 1), Image.BOX).getpixel((0, 0))[:3] for t in TEXTURES}

    def view(v):
        v = rot(v, 'z', angles[2])
        v = rot(v, 'y', angles[1])
        return rot(v, 'x', angles[0])

    out = []
    for el in elements:
        f, t = el['from'], el['to']
        verts = [(t[0] if i & 1 else f[0], t[1] if i & 2 else f[1], t[2] if i & 4 else f[2]) for i in range(8)]
        normals = dict(NORMALS)
        if el['rot']:
            axis, deg, o = el['rot']
            verts = [tuple(a + b for a, b in zip(rot(tuple(a - b for a, b in zip(v, o)), axis, deg), o)) for v in verts]
            normals = {k: rot(n, axis, deg) for k, n in normals.items()}
        verts = [view(tuple(a - 8 for a in v)) for v in verts]
        for face, idx in FACES.items():
            n = view(normals[face])
            if n[2] <= 1e-6:
                continue
            light = 0.55 + 0.45 * max(0.0, (n[0] * -0.3 + n[1] * 0.8 + n[2] * 0.52))
            c = colors[el['tex']]
            if el.get('teinte'):
                c = tuple(a * b // 255 for a, b in zip(c, el['teinte']))
            out.append(([verts[i] for i in idx], shade(c, light)))
    return out


def render(elements, angles, size=512):
    """Image transparente du modèle, avec tampon de profondeur."""
    polys = polygons(elements, angles)
    xs = [p[0] for q, _ in polys for p in q]
    ys = [p[1] for q, _ in polys for p in q]
    cx, cy = (min(xs) + max(xs)) / 2, (min(ys) + max(ys)) / 2
    scale = size * 0.92 / max(max(xs) - min(xs), max(ys) - min(ys))
    img = bytearray(size * size * 4)
    depth = [-1e9] * (size * size)
    for quad, color in polys:
        pts = [((p[0] - cx) * scale + size / 2, size / 2 - (p[1] - cy) * scale, p[2]) for p in quad]
        for a, b, c in ((pts[0], pts[1], pts[2]), (pts[0], pts[2], pts[3])):
            area = (b[0] - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (b[1] - a[1])
            if abs(area) < 1e-9:
                continue
            for y in range(max(0, int(min(a[1], b[1], c[1]))), min(size, int(max(a[1], b[1], c[1])) + 1)):
                for x in range(max(0, int(min(a[0], b[0], c[0]))), min(size, int(max(a[0], b[0], c[0])) + 1)):
                    px, py = x + 0.5, y + 0.5
                    w0 = ((b[0] - px) * (c[1] - py) - (c[0] - px) * (b[1] - py)) / area
                    w1 = ((c[0] - px) * (a[1] - py) - (a[0] - px) * (c[1] - py)) / area
                    w2 = 1 - w0 - w1
                    if w0 < -1e-6 or w1 < -1e-6 or w2 < -1e-6:
                        continue
                    z = w0 * a[2] + w1 * b[2] + w2 * c[2]
                    i = y * size + x
                    if z > depth[i]:
                        depth[i] = z
                        img[i * 4:i * 4 + 4] = bytes(color + (255,))
    return Image.frombytes('RGBA', (size, size), bytes(img))


def fitted(elements, angles, size):
    """Transformation d'affichage qui cadre le modèle dans « size » unités."""
    polys = polygons(elements, angles)
    xs = [p[0] for q, _ in polys for p in q]
    ys = [p[1] for q, _ in polys for p in q]
    s = size / max(max(xs) - min(xs), max(ys) - min(ys))
    return {'rotation': list(angles),
            'translation': [round(-(min(xs) + max(xs)) / 2 * s, 2), round(-(min(ys) + max(ys)) / 2 * s, 2), 0],
            'scale': [round(s, 3)] * 3}


def t(rotation, translation, scale):
    return {'rotation': rotation, 'translation': translation, 'scale': [scale] * 3}


MODELS = {
    'balayette': {
        'elements': balayette(), 'gui': (32, -30, 22.5), 'fixed': (90, 180, 45), 'particle': 'crin',
        # le manche (+x) revient vers le joueur. Main gauche : Minecraft inverse lui-même y, z et le décalage x.
        'hands': {
            'thirdperson_righthand': t([0, -90, 0], [0, 1.5, -4], 0.6),
            'thirdperson_lefthand': t([0, 90, 0], [0, 1.5, -4], 0.6),
            'firstperson_righthand': t([10, -68, 0], [-0.5, 5.5, -1.5], 0.42),
            'firstperson_lefthand': t([10, 112, 0], [-0.5, 5.5, -1.5], 0.42),
        }},
    'pelle': {
        'elements': pelle(), 'gui': (35, 135, 0), 'fixed': (90, 180, 45), 'particle': 'email',
        # le manche est déjà en +z, côté joueur
        'hands': {
            'thirdperson_righthand': t([0, 0, 0], [0, 1.5, -5.5], 0.55),
            'thirdperson_lefthand': t([0, 0, 0], [0, 1.5, -5.5], 0.55),
            'firstperson_righthand': t([14, 18, 0], [-0.5, 5.5, -2], 0.4),
            'firstperson_lefthand': t([14, 18, 0], [-0.5, 5.5, -2], 0.4),
        }},
}


def bloc_en_main(s, y=2.5):
    return {'thirdperson_righthand': t([75, 45, 0], [0, y, 0], s), 'thirdperson_lefthand': t([75, 45, 0], [0, y, 0], s),
            'firstperson_righthand': t([0, 135, 0], [0, y, 0], s), 'firstperson_lefthand': t([0, 135, 0], [0, y, 0], s)}


MODELS['lisseuse'] = {
    'elements': tout('lisseuse'), 'gui': (30, 35, -40), 'fixed': (0, 0, -45), 'particle': 'feutre',
    # semelle devant, manche vers l'épaule du joueur
    'hands': {
        'thirdperson_righthand': t([65, 0, 0], [0, 2, -4], 0.62), 'thirdperson_lefthand': t([65, 0, 0], [0, 2, -4], 0.62),
        'firstperson_righthand': t([50, 10, -4], [-1, 2, -9], 0.52), 'firstperson_lefthand': t([50, 10, -4], [-1, 2, -9], 0.52),
    }}
MODELS['poussiere'] = {'elements': tout('poussiere'), 'gui': (30, 30, 0), 'fixed': (0, 180, 0), 'particle': 'poussiere',
                       'hands': bloc_en_main(0.4)}
MODELS['poubelle'] = {'elements': tout('poubelle'), 'gui': (30, 225, 0), 'fixed': (0, 180, 0), 'particle': 'vert',
                      'hands': bloc_en_main(0.4, 4)}
MODELS['robot'] = {'elements': tout('robot'), 'gui': (40, 205, 0), 'fixed': (90, 180, 0), 'particle': 'plastique',
                   'hands': bloc_en_main(0.5, 6)}
MODELS['balayeuse'] = {'elements': tout('balayeuse'), 'gui': (25, 215, 0), 'fixed': (0, 90, 0), 'particle': 'jaune',
                       'hands': bloc_en_main(0.3)}


MODELS['mouton'] = {'elements': tout('mouton'), 'gui': (18, 205, 0), 'fixed': (0, 0, 0), 'particle': 'poussiere',
                    'hands': bloc_en_main(0.42, 4.5)}


def model_json(spec):
    elements = []
    for el in spec['elements']:
        f, to = el['from'], el['to']
        dx, dy, dz = (min(16.0, round(b - a, 3)) for a, b in zip(f, to))
        sizes = {'north': (dx, dy), 'south': (dx, dy), 'east': (dz, dy), 'west': (dz, dy), 'up': (dx, dz), 'down': (dx, dz)}
        out = {'from': [round(v, 3) for v in f], 'to': [round(v, 3) for v in to],
               'faces': {k: {'uv': [0, 0, w, h], 'texture': '#' + el['tex'], **({'tintindex': 0} if el.get('teinte') else {})}
                         for k, (w, h) in sizes.items()}}
        if el['rot']:
            axis, angle, origin = el['rot']
            out['rotation'] = {'angle': angle, 'axis': axis, 'origin': [round(v, 3) for v in origin]}
        assert all(-16 <= v <= 32 for v in out['from'] + out['to']), out
        elements.append(out)
    display = dict(spec['hands'])
    display['gui'] = fitted(spec['elements'], spec['gui'], 15.5)
    ys = [el['from'][1] for el in spec['elements']]
    display['ground'] = t([0, 0, 0], [0, round(2 + (8 - min(ys)) * 0.4 - 3, 2), 0], 0.4)
    display['fixed'] = fitted(spec['elements'], spec['fixed'], 22)
    used = sorted({el['tex'] for el in spec['elements']})
    textures = {n: f'{ID}:item/{n}' for n in used}
    textures['particle'] = f'{ID}:item/{spec["particle"]}'
    return {'textures': textures, 'elements': elements, 'display': display}


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(data, f, indent=1, ensure_ascii=False)
        f.write('\n')


def logo(size):
    """La mascotte juchée sur le robot, sous une balayette, sur fond ensoleillé."""
    im = Image.new('RGBA', (size, size))
    d = ImageDraw.Draw(im)
    for y in range(size):
        k = y / size
        d.line([(0, y), (size, y)], fill=tuple(int(a + (b - a) * k) for a, b in zip((255, 214, 92), (246, 142, 62))) + (255,))
    halo = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    h = ImageDraw.Draw(halo)
    for a in range(0, 360, 30):
        h.pieslice([-size * 0.4, -size * 0.34, size * 1.4, size * 1.46], a, a + 15, fill=(255, 255, 255, 34))
    im.alpha_composite(halo)
    d.ellipse([size * 0.13, size * 0.76, size * 0.87, size * 0.95], fill=(168, 78, 40, 255))
    groupe = tout('robot') + deplacer(tout('mouton'), 0, 4.6, 0.4)
    part = int(size * 0.84)
    clair = lambda i: ImageEnhance.Brightness(i).enhance(1.22)
    im.alpha_composite(clair(render(groupe, (20, 202, 0), part)), ((size - part) // 2, int(size * 0.14)))
    brosse = int(size * 0.44)
    im.alpha_composite(clair(render(MODELS['balayette']['elements'], (30, -32, 40), brosse)), (int(size * 0.02), int(size * 0.02)))
    return im


PALETTE = {n: i for i, n in enumerate(TEXTURES)}


def mesh_json(parts):
    """Forme compacte lue par mesh/Mesh.java : [x1,y1,z1,x2,y2,z2,texture] + éventuellement [axe,angle,ox,oy,oz]."""
    out = {}
    for nom, (pivot, els) in parts.items():
        rows = []
        for el in els:
            row = [round(v, 3) for v in el['from'] + el['to']] + [PALETTE[el['tex']]]
            if el['rot']:
                a, deg, o = el['rot']
                row += ['xyz'.index(a), deg] + [round(v, 3) for v in o]
            rows.append(row)
        out[nom] = {'pivot': pivot, 'boites': rows}
    return out


def sol_lisse(age):
    """Vernis translucide : reflets en diagonale, de plus en plus discrets."""
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    force = (1.0, 0.6, 0.3)[age]
    for y in range(16):
        for x in range(16):
            d = (x + y) % 16
            a = 26 + (70 if d in (3, 4) else 40 if d in (2, 5) else 22 if d == 10 else 0)
            im.putpixel((x, y), (236, 246, 255, int(a * force)))
    return im


def blocs():
    """Modèles et états des blocs."""
    d = MODELS['poubelle']
    cuve = model_json({**d, 'elements': MESHES['poubelle']['corps'][1]})
    cuve.pop('display')
    # 26.x : un modèle de bloc ne peut prendre ses textures que dans l'atlas des blocs
    os.makedirs(os.path.join(ASSETS, 'textures/block'), exist_ok=True)
    for k, v in cuve['textures'].items():
        nom = v.split('/')[-1]
        texture(nom).save(os.path.join(ASSETS, 'textures/block', nom + '.png'))
        cuve['textures'][k] = f'{ID}:block/{nom}'
    write(os.path.join(ASSETS, 'models/block/poubelle.json'), cuve)
    tours = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
    write(os.path.join(ASSETS, 'blockstates/poubelle.json'),
          {'variants': {f'facing={f}': {'model': f'{ID}:block/poubelle', **({'y': a} if a else {})} for f, a in tours.items()}})
    os.makedirs(os.path.join(ASSETS, 'textures/block'), exist_ok=True)
    for age in range(3):
        sol_lisse(age).save(os.path.join(ASSETS, 'textures/block', f'sol_lisse_{age}.png'))
        write(os.path.join(ASSETS, 'models/block', f'sol_lisse_{age}.json'), {
            'render_type': 'minecraft:translucent', 'ambientocclusion': False,
            'textures': {'all': f'{ID}:block/sol_lisse_{age}', 'particle': f'{ID}:block/sol_lisse_{age}'},
            'elements': [{'from': [0, 0.2, 0], 'to': [16, 0.2, 16],
                          'faces': {'up': {'uv': [0, 0, 16, 16], 'texture': '#all'}}}]})
    write(os.path.join(ASSETS, 'blockstates/sol_lisse.json'),
          {'variants': {f'usure={a}': {'model': f'{ID}:block/sol_lisse_{a}'} for a in range(3)}})


def teintes(nom):
    if nom not in COULEURS:
        return {}
    r, g, b = COULEURS[nom]
    return {'tints': [{'type': 'minecraft:dye', 'default': (0xFF << 24 | r << 16 | g << 8 | b) - (1 << 32)}]}


def main():
    os.makedirs(os.path.join(ASSETS, 'textures/item'), exist_ok=True)
    for name in TEXTURES:
        texture(name).save(os.path.join(ASSETS, 'textures/item', name + '.png'))
    for name, spec in MODELS.items():
        write(os.path.join(ASSETS, 'models/item', name + '.json'), model_json(spec))
        # définition d'item (Minecraft 1.21.4 et plus ; ignorée avant)
        write(os.path.join(ASSETS, 'items', name + '.json'),
              {'model': {'type': 'minecraft:model', 'model': f'{ID}:item/{name}', **teintes(name)}})
    atlas = Image.new('RGBA', (256, 32), (0, 0, 0, 0))
    for name, i in PALETTE.items():
        atlas.paste(texture(name), (i % 16 * 16, i // 16 * 16))
    os.makedirs(os.path.join(ASSETS, 'textures/entity'), exist_ok=True)
    atlas.save(os.path.join(ASSETS, 'textures/entity/materiaux.png'))
    for name, parts in MESHES.items():
        path = os.path.join(ASSETS, 'meshes', name + '.json')
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, 'w', encoding='utf-8') as f:
            json.dump(mesh_json(parts), f, separators=(',', ':'))
    blocs()
    logo(400).save(os.path.join(ROOT, 'curseforge/avatar.png'))
    logo(256).save(os.path.join(ROOT, 'src/main/resources', ID + '_logo.png'))
    if '--preview' in sys.argv:
        noms = ('balayette', 'pelle', 'lisseuse', 'poubelle', 'robot', 'balayeuse', 'mouton', 'poussiere')
        sheet = Image.new('RGBA', (2000, 1000), (198, 198, 198, 255))
        for n, name in enumerate(noms):
            sheet.alpha_composite(render(MODELS[name]['elements'], MODELS[name]['gui'], 470), (15 + n % 4 * 500, 15 + n // 4 * 500))
        os.makedirs(os.path.join(ROOT, 'curseforge/screenshots'), exist_ok=True)
        sheet.save(os.path.join(ROOT, 'curseforge/screenshots/modeles.png'))


if __name__ == '__main__':
    main()
