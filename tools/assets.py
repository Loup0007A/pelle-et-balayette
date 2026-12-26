#!/usr/bin/env python3
"""Génère les textures, les modèles 3D, le logo et les aperçus de la pelle et de la balayette.

    python3 tools/assets.py            # ressources du mod
    python3 tools/assets.py --preview  # en plus : curseforge/screenshots/modeles.png
"""
import json, math, os, random, sys
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ID = 'pelle_et_balayette'
ASSETS = os.path.join(ROOT, 'src/main/resources/assets', ID)


# ───────────── textures 16×16 ─────────────

def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


def texture(kind):
    rnd = random.Random(kind)
    im = Image.new('RGBA', (16, 16))
    base = {'bois': (168, 116, 66), 'bois_fonce': (112, 72, 40), 'crin': (224, 186, 98), 'crin_pointe': (190, 146, 66),
            'laiton': (214, 168, 70), 'email': (44, 128, 138), 'email_fonce': (30, 92, 104), 'acier': (176, 186, 192),
            'caoutchouc': (52, 52, 58), 'ficelle': (178, 48, 44)}[kind]
    grain = [rnd.uniform(0.86, 1.12) for _ in range(16)]
    for y in range(16):
        for x in range(16):
            k = rnd.uniform(0.95, 1.05)
            if kind.startswith('bois'):
                k *= grain[(y + (1 if (x + y * 3) % 11 > 6 else 0)) % 16]
            elif kind.startswith('crin'):
                k *= grain[x] * (1.08 - y * 0.012)
            elif kind in ('laiton', 'acier'):
                k *= 1.22 if (x + y) % 9 in (0, 1) else (0.9 if y % 5 == 4 else 1.0)
            elif kind.startswith('email'):
                k *= 1.28 if (x - y) % 13 == 3 else 1.0
                if rnd.random() < 0.02:
                    k *= 1.35
            elif kind == 'caoutchouc':
                k *= 1.25 if (x % 3 == 0 and y % 3 == 0) else 1.0
            elif kind == 'ficelle':
                k *= 1.3 if (x + y) % 4 == 0 else (0.75 if (x + y) % 4 == 2 else 1.0)
            im.putpixel((x, y), shade(base, k) + (255,))
    return im


TEXTURES = ['bois', 'bois_fonce', 'crin', 'crin_pointe', 'laiton', 'email', 'email_fonce', 'acier', 'caoutchouc', 'ficelle']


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
            out.append(([verts[i] for i in idx], shade(colors[el['tex']], light)))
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


def model_json(spec):
    elements = []
    for el in spec['elements']:
        f, to = el['from'], el['to']
        dx, dy, dz = (min(16.0, round(b - a, 3)) for a, b in zip(f, to))
        sizes = {'north': (dx, dy), 'south': (dx, dy), 'east': (dz, dy), 'west': (dz, dy), 'up': (dx, dz), 'down': (dx, dz)}
        out = {'from': [round(v, 3) for v in f], 'to': [round(v, 3) for v in to],
               'faces': {k: {'uv': [0, 0, w, h], 'texture': '#' + el['tex']} for k, (w, h) in sizes.items()}}
        if el['rot']:
            axis, angle, origin = el['rot']
            out['rotation'] = {'angle': angle, 'axis': axis, 'origin': [round(v, 3) for v in origin]}
        assert all(-16 <= v <= 32 for v in out['from'] + out['to']), out
        elements.append(out)
    display = dict(spec['hands'])
    display['gui'] = fitted(spec['elements'], spec['gui'], 15.5)
    display['ground'] = t([0, 0, 0], [0, 2, 0], 0.4)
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
    im = Image.new('RGBA', (size, size), (38, 44, 58, 255))
    d = ImageDraw.Draw(im)
    d.ellipse([size * 0.06, size * 0.06, size * 0.94, size * 0.94], fill=(58, 68, 90, 255))
    part = int(size * 0.68)
    im.alpha_composite(render(MODELS['pelle']['elements'], MODELS['pelle']['gui'], part), (int(size * 0.04), int(size * 0.30)))
    im.alpha_composite(render(MODELS['balayette']['elements'], MODELS['balayette']['gui'], part), (int(size * 0.28), int(size * 0.02)))
    return im


def main():
    os.makedirs(os.path.join(ASSETS, 'textures/item'), exist_ok=True)
    for name in TEXTURES:
        texture(name).save(os.path.join(ASSETS, 'textures/item', name + '.png'))
    for name, spec in MODELS.items():
        write(os.path.join(ASSETS, 'models/item', name + '.json'), model_json(spec))
        # définition d'item (Minecraft 1.21.4 et plus ; ignorée avant)
        write(os.path.join(ASSETS, 'items', name + '.json'),
              {'model': {'type': 'minecraft:model', 'model': f'{ID}:item/{name}'}})
    logo(400).save(os.path.join(ROOT, 'curseforge/avatar.png'))
    logo(256).save(os.path.join(ROOT, 'src/main/resources', ID + '_logo.png'))
    if '--preview' in sys.argv:
        sheet = Image.new('RGBA', (1600, 1200), (198, 198, 198, 255))
        for row, name in enumerate(('balayette', 'pelle')):
            for col, angles in enumerate((MODELS[name]['gui'], (15, -20 if row == 0 else 110, 0), (90, 0, 0) if row else (0, 0, 0))):
                sheet.alpha_composite(render(MODELS[name]['elements'], angles, 520), (10 + col * 530, 40 + row * 600))
        os.makedirs(os.path.join(ROOT, 'curseforge/screenshots'), exist_ok=True)
        sheet.save(os.path.join(ROOT, 'curseforge/screenshots/modeles.png'))


if __name__ == '__main__':
    main()
