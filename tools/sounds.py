#!/usr/bin/env python3
"""Synthétise les bruitages du mod (aucun échantillon extérieur) et écrit sounds.json.

    python3 tools/sounds.py      # demande numpy, scipy et ffmpeg (libvorbis)

Un coup de balai = des centaines de brins qui frottent (bruit filtré, granuleux) + la réponse du sol
(résonance du bois, tintement du métal, grains de sable…) + quelques débris qui roulent.
"""
import json, os, subprocess
import numpy as np
from scipy.signal import butter, sosfilt, lfilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/pelle_et_balayette')
SR = 44100


def bande(x, lo, hi, ordre=2):
    return sosfilt(butter(ordre, [lo, hi], 'bandpass', fs=SR, output='sos'), x)


def passe_bas(x, f, ordre=2):
    return sosfilt(butter(ordre, f, 'lowpass', fs=SR, output='sos'), x)


def resonance(x, f, q):
    """Résonateur à deux pôles."""
    r = np.exp(-np.pi * f / q / SR)
    w = 2 * np.pi * f / SR
    return lfilter([1 - r], [1, -2 * r * np.cos(w), r * r], x)


def enveloppe(n, montee, pic=0.35, chute=1.6):
    t = np.linspace(0, 1, n)
    e = np.where(t < pic, (t / pic) ** montee, ((1 - t) / (1 - pic)) ** chute)
    return np.clip(e, 0, 1)


def grains(rng, n, densite, duree_ms, lo, hi):
    """Petits chocs aléatoires : gravillons, brins qui claquent."""
    out = np.zeros(n)
    for _ in range(rng.poisson(densite * n / SR)):
        i = rng.integers(0, n)
        m = max(8, int(SR * duree_ms / 1000 * rng.uniform(0.4, 1.6)))
        m = min(m, n - i)
        out[i:i + m] += rng.normal(size=m) * np.exp(-np.linspace(0, 6, m)) * rng.uniform(0.2, 1) ** 2
    return bande(out, lo, hi)


def norme(x, cible=0.13, crete=0.85):
    x = x - x.mean()
    actif = x[np.abs(x) > 0.02 * np.abs(x).max()]
    x = x * cible / np.sqrt((actif ** 2).mean())
    m = np.abs(x).max()
    return np.tanh(x / crete) * crete if m > crete else x


# brins : (bande du frottement, niveau) ; grains : (densité /s, durée ms, bande, niveau) ; résonances : (Hz, Q, niveau)
SOLS = {
    'pierre': dict(brins=((1400, 7200), 1.0), grains=(170, 3, (2200, 9000), 0.9), res=()),
    'bois': dict(brins=((700, 4600), 1.0), grains=(60, 4, (900, 4200), 0.45), res=((185, 7, 5.0), (410, 9, 2.6), (760, 10, 1.2))),
    'terre': dict(brins=((260, 1900), 1.0), grains=(110, 8, (300, 1900), 0.8), res=((120, 3, 0.35),)),
    'herbe': dict(brins=((1100, 5200), 0.8), grains=(240, 7, (1500, 6500), 1.1), res=()),
    'sable': dict(brins=((1900, 9500), 0.7), grains=(1300, 2, (2600, 12000), 1.6), res=()),
    'tissu': dict(brins=((260, 1700), 1.0), grains=(0, 5, (300, 1500), 0.0), res=((95, 2, 0.12),)),
    'metal': dict(brins=((2300, 9800), 1.0), grains=(60, 3, (3000, 11000), 0.7), res=((1240, 55, 7), (2310, 70, 6), (3870, 80, 4))),
    'verre': dict(brins=((3200, 12500), 0.8), grains=(30, 2, (5000, 14000), 0.4), res=((2650, 45, 1.3), (4980, 60, 1.0))),
    'neige': dict(brins=((420, 2700), 0.8), grains=(420, 9, (500, 3200), 1.3), res=()),
}


def balayage(sol, rng, duree=0.42):
    s = SOLS[sol]
    n = int(SR * duree * rng.uniform(0.92, 1.08))
    t = np.arange(n) / SR
    (lo, hi), niveau = s['brins']
    bruit = rng.normal(size=n)
    # les brins ne touchent pas tous en même temps : modulation rapide et irrégulière
    mod = 0.55 + 0.45 * np.abs(passe_bas(rng.normal(size=n), 45, 1)) / 0.03
    frotte = bande(bruit, lo, hi) * np.clip(mod, 0, 1.6)
    # la bande monte quand la brosse accélère
    clair = bande(bruit, min(lo * 1.6, 9000), min(hi * 1.35, 17000)) * np.sin(np.pi * np.clip(t / t[-1], 0, 1)) ** 2
    x = niveau * (frotte + 0.5 * clair) * enveloppe(n, 0.8)
    dens, ms, plage, ng = s['grains']
    if ng:
        g = grains(rng, n, dens, ms, *plage)
        x += g / (np.abs(g).max() + 1e-9) * np.abs(x).max() * 0.55 * ng * enveloppe(n, 0.5, 0.45, 1.0)
    base = x.copy()
    for f, q, k in s['res']:
        x += k * resonance(base, f * rng.uniform(0.97, 1.03), q)
    return norme(x, 0.12)


def bouclable(x, fondu=0.25):
    m = int(SR * fondu)
    a, b = x[:-m].copy(), x[-m:]
    r = np.linspace(0, 1, m)
    a[:m] = a[:m] * np.sqrt(r) + b * np.sqrt(1 - r)
    return a


def aspirateur(rng):
    n = int(SR * 2.25)
    t = np.arange(n) / SR
    f = 196.0  # nombre entier de périodes sur 2 s : la boucle est invisible
    x = sum(a * np.sin(2 * np.pi * f * k * t + p) for k, a, p in ((1, .5, 0), (2, .3, 1), (3, .2, 2), (5, .1, .5), (9, .06, 1.4)))
    x = x * (1 + 0.06 * np.sin(2 * np.pi * 7 * t))
    souffle = bande(rng.normal(size=n), 500, 5200)
    return norme(bouclable(0.6 * x + 1.4 * souffle), 0.07)


def moteur(rng):
    n = int(SR * 2.25)
    t = np.arange(n) / SR
    f = 24.0
    phase = (t * f) % 1
    coups = np.exp(-phase * 9) * np.sin(2 * np.pi * 78 * t)
    x = coups + 0.4 * np.exp(-((phase + 0.5) % 1) * 11) * np.sin(2 * np.pi * 112 * t)
    x += 0.10 * np.sin(2 * np.pi * 240 * t) + 0.35 * bande(rng.normal(size=n), 700, 3600) * (0.6 + 0.4 * np.exp(-phase * 5))
    return norme(bouclable(passe_bas(x, 5200)), 0.09)


def couvercle(rng, ouvre):
    n = int(SR * (0.34 if ouvre else 0.5))
    t = np.arange(n) / SR
    x = np.zeros(n)
    if ouvre:  # grincement bref puis petit choc de butée
        fr = 620 + 420 * t / t[-1]
        x += 0.25 * np.sin(2 * np.pi * np.cumsum(fr) / SR) * enveloppe(n, 0.6) * (0.6 + 0.4 * np.sin(2 * np.pi * 38 * t))
        x += 0.5 * bande(rng.normal(size=n), 900, 4800) * enveloppe(n, 0.6)
        i = int(n * 0.72)
        x[i:] += rng.normal(size=n - i) * np.exp(-np.arange(n - i) / SR * 90) * 0.7
        k = 0.5
    else:  # claquement de tôle
        x += rng.normal(size=n) * np.exp(-t * 130)
        i = int(SR * 0.075)
        x[i:] += 0.35 * rng.normal(size=n - i) * np.exp(-np.arange(n - i) / SR * 160)
        k = 1.0
    b = x.copy()
    for f, q, a in ((230, 14, 5), (540, 26, 4), (1130, 34, 2.4), (1980, 40, 1.4)):
        x += k * a * resonance(b, f, q)
    return norme(x * np.minimum(1, (t[-1] - t) * 40), 0.13)


def raclement(rng):
    """La pelle glisse au sol puis le contenu tombe dedans."""
    n = int(SR * 0.46)
    x = bande(rng.normal(size=n), 1500, 7000) * enveloppe(n, 0.6, 0.3, 2.2)
    b = x.copy()
    for f, q, a in ((680, 30, 2.6), (1490, 40, 2.0), (2720, 40, 1.2)):
        x += a * resonance(b, f, q)
    g = grains(rng, n, 90, 6, 800, 6000)
    r = np.clip(np.linspace(-1.2, 1, n), 0, 1)
    return norme(x + g / (np.abs(g).max() + 1e-9) * np.abs(x).max() * r, 0.12)


def deverse(rng):
    n = int(SR * 0.7)
    g = grains(rng, n, 330, 9, 350, 6500) * enveloppe(n, 0.7, 0.25, 1.4)
    b = g.copy()
    for f, q, a in ((260, 9, 2.4), (610, 16, 1.4)):
        g += a * resonance(b, f, q)
    return norme(g, 0.13)


def lissage(rng):
    n = int(SR * 0.62)
    t = np.arange(n) / SR
    x = bande(rng.normal(size=n), 260, 2300) * (0.7 + 0.3 * np.sin(2 * np.pi * 3.2 * t)) * enveloppe(n, 0.7, 0.45, 1.2)
    fr = 900 + 260 * np.sin(2 * np.pi * 1.6 * t)
    couine = np.sin(2 * np.pi * np.cumsum(fr) / SR) * enveloppe(n, 2.5, 0.6, 2.5)
    return norme(x + 0.035 * couine, 0.1)


def bips(notes):
    x = []
    for f, d in notes:
        n = int(SR * d)
        t = np.arange(n) / SR
        x.append((np.sin(2 * np.pi * f * t) + 0.25 * np.sin(4 * np.pi * f * t)) * np.minimum(1, t * 200) * np.exp(-t * 9) if f else np.zeros(n))
    return norme(np.concatenate(x + [np.zeros(int(SR * 0.05))]), 0.1)


def couinement(rng, notes=2):
    """Petite voix de la mascotte : notes brèves et rondes, qui montent puis retombent."""
    x = []
    for _ in range(notes):
        n = int(SR * rng.uniform(0.07, 0.12))
        t = np.linspace(0, 1, n)
        f = rng.uniform(900, 1250) * (1 + 0.35 * np.sin(np.pi * t))
        p = 2 * np.pi * np.cumsum(f) / SR
        x += [(np.sin(p) + 0.3 * np.sin(2 * p) + 0.12 * np.sin(3 * p)) * np.sin(np.pi * t) ** 0.7, np.zeros(int(SR * 0.03))]
    x = np.concatenate(x)
    return norme(x + 0.05 * bande(rng.normal(size=len(x)), 1500, 6000) * (np.abs(x) > 0.05), 0.09)


def eternuement(rng):
    """« Ah… tchi ! » : une inspiration qui monte, puis un souffle sec."""
    n1, n2, n3 = int(SR * 0.22), int(SR * 0.05), int(SR * 0.26)
    t = np.linspace(0, 1, n1)
    p = 2 * np.pi * np.cumsum(620 + 420 * t ** 2) / SR
    ah = (np.sin(p) + 0.35 * np.sin(2 * p)) * t ** 0.8 * np.minimum(1, (1 - t) * 12) * 0.5
    u = np.linspace(0, 1, n3)
    tchi = bande(rng.normal(size=n3), 2200, 9000) * np.exp(-u * 7) * 2.2
    q = 2 * np.pi * np.cumsum(1500 - 700 * u) / SR
    return norme(np.concatenate([ah, np.zeros(n2), tchi + 0.7 * np.sin(q) * np.exp(-u * 9)]), 0.11)


def tintement(rng):
    """Une trouvaille : trois notes de clochette, partiels inharmoniques."""
    n = int(SR * 0.9)
    x = np.zeros(n)
    for i, f in enumerate((1318.5, 1661.2, 1975.5)):
        d = int(SR * 0.075 * i)
        t = np.arange(n - d) / SR
        for k, a, c in ((1, 1, 5), (2.76, .35, 9), (5.4, .14, 15)):
            x[d:] += a * np.sin(2 * np.pi * f * k * t) * np.exp(-t * c) * np.minimum(1, t * 900)
    return norme(x * np.linspace(1, 0, n) ** 0.5, 0.08)


def ecrire(nom, x):
    d = os.path.join(ASSETS, 'sounds')
    os.makedirs(d, exist_ok=True)
    k = min(220, len(x) // 8)
    if not nom.endswith('_boucle'):
        x[:k] *= np.linspace(0, 1, k)
        x[-k:] *= np.linspace(1, 0, k)
    pcm = (np.clip(x, -1, 1) * 32767).astype('<i2').tobytes()
    # mono : indispensable pour que le son soit spatialisé
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', '-', '-map_metadata', '-1',
                    '-fflags', '+bitexact', '-flags', '+bitexact', '-c:a', 'libvorbis', '-q:a', '4', os.path.join(d, nom + '.ogg')], input=pcm, check=True)


def main():
    sons = {}

    def ajoute(evt, rendus, **extra):
        noms = []
        for i, x in enumerate(rendus):
            nom = evt if len(rendus) == 1 else f'{evt}{i + 1}'
            ecrire(nom, x)
            noms.append({'name': f'pelle_et_balayette:{nom}', **extra} if extra else f'pelle_et_balayette:{nom}')
        sons[evt] = {'subtitle': 'subtitles.pelle_et_balayette.' + ('balayer' if evt.startswith('balayer') else evt), 'sounds': noms}

    for i, sol in enumerate(SOLS):
        ajoute('balayer_' + sol, [balayage(sol, np.random.default_rng(100 * i + v)) for v in range(4)])
    ajoute('pelle_ramasse', [raclement(np.random.default_rng(900 + v)) for v in range(2)])
    ajoute('pelle_vide', [deverse(np.random.default_rng(910 + v)) for v in range(2)])
    ajoute('lisser', [lissage(np.random.default_rng(920 + v)) for v in range(3)])
    ajoute('poubelle_ouvre', [couvercle(np.random.default_rng(930), True)])
    ajoute('poubelle_ferme', [couvercle(np.random.default_rng(931), False)])
    ajoute('aspirateur_boucle', [aspirateur(np.random.default_rng(940))])
    ajoute('balayeuse_boucle', [moteur(np.random.default_rng(950))])
    ajoute('robot_marche', [bips(((784, .09), (0, .02), (1047, .09), (0, .02), (1319, .18)))])
    ajoute('robot_arret', [bips(((1319, .09), (0, .02), (1047, .09), (0, .02), (784, .18)))])
    ajoute('robot_fini', [bips(((1047, .12), (0, .04), (1047, .16)))])
    ajoute('mouton_couine', [couinement(np.random.default_rng(960 + v), 1 + v % 3) for v in range(4)])
    ajoute('mouton_eternue', [eternuement(np.random.default_rng(970 + v)) for v in range(2)])
    ajoute('trouvaille', [tintement(np.random.default_rng(980))])
    with open(os.path.join(ASSETS, 'sounds.json'), 'w', encoding='utf-8') as f:
        json.dump(sons, f, indent=1)
        f.write('\n')


if __name__ == '__main__':
    main()
