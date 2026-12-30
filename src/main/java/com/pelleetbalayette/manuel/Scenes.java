package com.pelleetbalayette.manuel;

import com.pelleetbalayette.mesh.Mesh;
import com.pelleetbalayette.mesh.Modeles;
import org.joml.Matrix4f;

import java.util.List;

/** Les modes d'emploi. */
public final class Scenes {

    private Scenes() {}

    private static final String[] OBJETS = {"cobblestone*", "apple", "iron_ingot", "bread", "gold_ingot", "coal", "diamond", "stick"};
    private static final List<Scene> TOUTES = List.of(new Balayette(), new Pelle(), new Lisseuse(), new Poubelle(), new Robot(), new Balayeuse(), new Mouton());

    public static List<Scene> toutes() {
        return TOUTES;
    }

    public static boolean existe(String cle) {
        return TOUTES.stream().anyMatch(s -> s.cle.equals(cle));
    }

    public static int numero(String cle) {
        for (int i = 0; i < TOUTES.size(); i++) if (TOUTES.get(i).cle.equals(cle)) return i;
        return 0;
    }

    /** Flottement d'un objet au sol. */
    private static float flotte(float t, int i) {
        return 0.06f + 0.05f * Scene.sin(t * 0.12f + i * 1.7f);
    }

    /** Un objet qui saute de A à B ; il rapetisse en arrivant si {@code avale}. */
    private static void saute(Plateau p, String nom, float k, float ax, float ay, float az, float bx, float by, float bz, float haut, boolean avale) {
        if (k <= 0 || k >= 1 && avale) return;
        float s = avale ? 0.5f * (1 - Scene.lineaire(k, 0.75f, 1)) : 0.5f;
        p.objet(nom, Scene.va(ax, bx, k), Scene.va(ay, by, k) + haut * 4 * k * (1 - k), Scene.va(az, bz, k), s);
    }

    /** Balayette en (x, z), brins au sol, manche vers le joueur (+z), tournée de {@code angle} degrés. */
    private static void balayette(Plateau p, float x, float leve, float z, float angle, float penche) {
        p.ombre(x, z, 0.42f);
        p.maillage("balayette", new Matrix4f().translate(x, leve - 0.02f, z).rotateY((float) Math.toRadians(-90 + angle))
            .rotateZ((float) Math.toRadians(penche)).scale(1.15f).translate(0.125f, -0.06f, 0));
    }

    private static void pelle(Plateau p, float x, float y, float z, float lacet, float tangage) {
        p.maillage("pelle", new Matrix4f().translate(x, y, z).rotateY((float) Math.toRadians(lacet)).rotateX((float) Math.toRadians(tangage)).scale(1.25f));
    }

    // ───────────────────────── Balayette ─────────────────────────

    private static final class Balayette extends Scene {

        private static final float[][] EPARS = {{1.0f, 1.0f}, {2.2f, 0.7f}, {3.6f, 0.8f}, {5.0f, 1.1f}, {5.4f, 2.2f}, {0.8f, 2.3f}, {2.0f, 2.4f}, {4.2f, 2.3f}};

        Balayette() {
            super("balayette", 480, 3, 2.4f, 9f, 152,
                new Etape(0, 1, Geste.AUCUN, 2.2f, 0.4f, 0.7f), new Etape(80, 2, Geste.MAINTENIR, 3, 0.4f, 1.6f),
                new Etape(220, 3, Geste.MAINTENIR, 3, 0.4f, 1.7f), new Etape(350, 4, Geste.MAINTENIR, 3, 0.6f, 2.2f));
        }

        @Override
        public void dessiner(Plateau p, float t) {
            for (int x = 0; x < 6; x++) {
                String sol = x < 2 ? "oak_planks" : x < 4 ? "smooth_stone" : "red_wool";
                p.sol(sol, x, 0, x + 1, 5);
            }
            // Trois coups de balai, puis un balayage continu.
            boolean brosse = t > 84 && t < 340 || t > 372 && t < 440;
            float debut = t < 350 ? 90 : 372, coup = (t - debut) / 20f;
            float entree = t < 350 ? doux(t, 70, 90) * (1 - doux(t, 326, 344)) : doux(t, 356, 372) * (1 - doux(t, 440, 460));

            // Le tas se resserre à chaque coup.
            for (int i = 0; i < 8; i++) {
                float k = 0;
                for (int c = 0; c < 4; c++) k += doux(t, 94 + c * 20, 104 + c * 20) * (c == 0 ? 0.4f : c == 1 ? 0.3f : 0.15f);
                float a = i * 0.785f;
                float x = va(EPARS[i][0], 3 + cos(a) * 0.32f, k), z = va(EPARS[i][1], 1.75f + sin(a) * 0.26f, k);
                float bond = 0;
                for (int c = 0; c < 3; c++) bond += 0.12f * sin(PI * lineaire(t, 94 + c * 20, 104 + c * 20));
                float avale = lineaire(t, 380 + i * 6, 394 + i * 6);
                if (avale > 0) saute(p, OBJETS[i], avale, x, 0.06f, z, 3, 0.18f, 3.0f, 0.25f, true);
                else {
                    p.ombre(x, z, 0.16f);
                    p.objet(OBJETS[i], x, flotte(t, i) + bond, z, 0.5f);
                }
            }
            // Moutons de poussière : un sur la pierre, deux sur la moquette.
            float[][] moutons = {{2.6f, 1.2f, 236}, {4.8f, 1.4f, 262}, {4.4f, 0.9f, 288}};
            for (float[] m : moutons) {
                float k = lineaire(t, m[2], m[2] + 14);
                p.bouffee(m[0], 0.05f, m[1], lineaire(t, m[2] - 4, m[2] + 20), 10, 0.5f, 0xC8C0B4);
                if (k <= 0) continue;
                float avale = lineaire(t, 384 + m[2] * 0.12f, 398 + m[2] * 0.12f);
                if (avale >= 1) continue;
                float x = va(m[0], 3.2f, doux(t, m[2] + 8, m[2] + 40)), z = va(m[1], 1.9f, doux(t, m[2] + 8, m[2] + 40));
                if (avale > 0) saute(p, "poussiere", avale, x, 0.04f, z, 3, 0.2f, 3.0f, 0.25f, true);
                else p.objet("poussiere", x, 0.03f + 0.25f * sin(PI * k), z, 0.45f * k);
            }
            // La pelle attend le tas.
            float arrive = doux(t, 350, 372), part = doux(t, 446, 470);
            if (arrive > 0 && part < 1) {
                float z = va(6.2f, 3.15f, arrive) + part * 0.3f;
                p.ombre(3, z, 0.5f * (1 - part));
                pelle(p, 3, part * 1.2f, z, 0, 0);
                p.jauge(3, 0.95f + part * 1.2f, z, lineaire(t, 384, 440), 0xE8B94A);
            }
            if (entree > 0) {
                float phase = coup * 2 * PI, x = cos(phase), leve = Math.max(0, -sin(phase));
                float bx = t < 350 ? 3 + 1.5f * x : 3 + 0.55f * x, bz = t < 350 ? 1.55f + 0.35f * sin(phase) : 1.15f + 0.35f * sin(phase);
                if (!brosse) { bx = t < 350 ? 4.5f : 3.55f; leve = 0; }
                float y = (1 - entree) * 1.8f + leve * 0.28f;
                balayette(p, bx, y, bz + (1 - entree) * 1.5f, 18 * x, leve * 14);
                if (brosse && leve == 0) {
                    float k = (phase / PI % 2 + 2) % 2;
                    p.bouffee(bx - 0.3f, 0.02f, bz, Math.min(0.99f, k), 8, 0.45f, 0xB9B2A6);
                }
            }
        }
    }

    // ───────────────────────── Pelle ─────────────────────────

    private static final class Pelle extends Scene {

        Pelle() {
            super("pelle", 460, 3, 2.4f, 9f, 205,
                new Etape(0, 1, Geste.CLIC, 1.6f, 0.3f, 1.6f), new Etape(120, 2, Geste.AUCUN, 1.8f, 1.6f, 1.9f),
                new Etape(200, 3, Geste.ACCROUPI, 4.7f, 1, 1.5f), new Etape(340, 4, Geste.ACCROUPI, 2, 0.4f, 2));
        }

        @Override
        public void dessiner(Plateau p, float t) {
            p.sol("spruce_planks", 0, 0, 6, 5);
            // Au bout de la glissade, tout est dans la pelle.
            float glisse = doux(t, 30, 90), leve = doux(t, 104, 134), trajet = doux(t, 200, 236);
            float verse = doux(t, 240, 258) * (1 - doux(t, 290, 306)), retour = doux(t, 306, 336);
            float verse2 = doux(t, 356, 374) * (1 - doux(t, 418, 434));
            float x = va(1.7f, 4.75f, trajet) - retour * 2.7f;
            float y = 1.15f * leve - retour * 0.55f;
            float z = va(4.3f, 1.35f, glisse) + leve * 0.35f + trajet * 0.95f - retour * 0.15f;
            float plein = t < 200 ? lineaire(t, 52, 90) : t < 300 ? 1 - lineaire(t, 250, 290) : t < 340 ? doux(t, 326, 340) : 1 - lineaire(t, 364, 410);
            for (int i = 0; i < 8; i++) {
                float a = i * 0.785f, ox = 1.7f + cos(a) * 0.36f, oz = 1.35f + sin(a) * 0.3f;
                float seuil = 52 + i * 4.5f;
                if (t < seuil) {
                    p.ombre(ox, oz, 0.16f);
                    p.objet(OBJETS[i], ox, flotte(t, i), oz, 0.5f);
                } else {
                    saute(p, OBJETS[i], lineaire(t, seuil, seuil + 12), ox, 0.06f, oz, x, 0.15f, z - 0.1f, 0.3f, true);
                }
                saute(p, OBJETS[i], lineaire(t, 250 + i * 4, 264 + i * 4), x, y - 0.1f, z - 0.55f, 4.75f, 0.75f, 1.5f, 0.12f, true);
                float k = lineaire(t, 364 + i * 5, 378 + i * 5);
                float bx = 2.05f + cos(a) * 0.4f, bz = 1.15f + sin(a) * 0.35f;
                if (k > 0) saute(p, OBJETS[i], k, x, y, z - 0.6f, bx, k >= 1 ? flotte(t, i) : 0.05f, bz, 0.1f, false);
            }
            float ouvre = doux(t, 226, 238) * (1 - doux(t, 296, 304));
            p.ombre(4.75f, 1.5f, 0.5f);
            Modeles.poubelle(p.r, Modeles.place(4.75f, 0, 1.5f, 180), ouvre);
            p.ombre(x, z, 0.5f);
            pelle(p, x, y, z, 0, -38 * Math.max(verse, verse2) + 4 * leve * (1 - Math.max(verse, verse2)));
            if (t > 46) p.jauge(x, y + 0.95f, z, plein, plein >= 0.99f ? 0xE0503C : 0xE8B94A);
        }
    }

    // ───────────────────────── Lisseuse ─────────────────────────

    private static final class Lisseuse extends Scene {

        Lisseuse() {
            super("lisseuse", 480, 2.5f, 2.5f, 8.4f, 32,
                new Etape(0, 1, Geste.MAINTENIR, 2.5f, 0.1f, 2.5f), new Etape(170, 2, Geste.AUCUN, 2.5f, 0.3f, 2.5f),
                new Etape(310, 3, Geste.AUCUN, 2.5f, 0.1f, 2.5f));
        }

        private static final int[][] ORDRE = {{0, 0}, {1, 0}, {0, 1}, {-1, 0}, {0, -1}, {1, 1}, {-1, 1}, {-1, -1}, {1, -1}};

        /** 1 = plein midi, 0 = nuit, pendant les trois jours qui défilent. */
        private float jour(float t) {
            return t < 320 ? 1 : 0.5f + 0.5f * cos((t - 320) / 48f * 2 * PI);
        }

        @Override
        public int[] ciel(float t) {
            float j = jour(t);
            return new int[]{Rendu.melange(0xFF0A0D1C, t < 320 ? 0xFF2B3346 : 0xFF5C86C4, j), Rendu.melange(0xFF05060C, t < 320 ? 0xFF161A24 : 0xFF2A3E66, j)};
        }

        @Override
        public void dessiner(Plateau p, float t) {
            p.sol("stone_bricks", 0, 0, 5, 5);
            float usure = t < 320 ? 1 : t < 368 ? 1 : t < 416 ? 0.6f : t < 464 ? 0.3f : 0;
            for (int i = 0; i < 9; i++) {
                float k = doux(t, 40 + i * 12, 54 + i * 12);
                p.vernis(2 + ORDRE[i][0], 2 + ORDRE[i][1], k * usure);
                float e = lineaire(t, 44 + i * 12, 66 + i * 12);
                if (e > 0 && e < 1) for (int n = 0; n < 4; n++) {
                    float a = n * 1.9f + i;
                    p.grain(2.5f + ORDRE[i][0] + cos(a) * 0.35f, 0.1f + e * 0.5f, 2.5f + ORDRE[i][1] + sin(a) * 0.35f, 0.07f, (int) (255 * (1 - e)) << 24 | 0xFFF2B0);
                }
            }
            // La lisseuse décrit de petits cercles en parcourant les neuf cases.
            float entree = doux(t, 14, 36), sortie = doux(t, 152, 174);
            if (sortie < 1) {
                float s = lineaire(t, 36, 150) * 8.99f;
                int i = (int) s;
                int[] a = ORDRE[Math.min(8, i)], b = ORDRE[Math.min(8, i + 1)];
                float k = doux(s - i, 0.4f, 1);
                float x = 2.5f + va(a[0], b[0], k) + 0.18f * cos(t * 0.55f), z = 2.5f + va(a[1], b[1], k) + 0.18f * sin(t * 0.55f);
                float y = (1 - entree) * 2 + sortie * 2.4f;
                p.ombre(x, z, 0.5f * entree * (1 - sortie));
                Mesh mesh = Mesh.de("lisseuse");
                Matrix4f m = new Matrix4f().translate(x, y, z).rotateY((float) Math.toRadians(8 * cos(t * 0.55f)));
                mesh.dessiner(p.r, m, "corps", -1);
                // Le manche penche vers le joueur et suit le mouvement autour de la rotule.
                mesh.dessiner(p.r, mesh.tourner(m, "manche", 32 + 5 * sin(t * 0.55f), 0), "manche", -1);
            }
            // Étape 2 : la poussière retombe à côté, jamais sur le sol lisse.
            if (t > 176 && t < 312) {
                float[][] chutes = {{0.5f, 1.5f, 184}, {4.5f, 3.4f, 200}, {2.5f, 2.4f, 216}, {0.6f, 4.4f, 236}, {3.2f, 1.6f, 252}};
                float fin = 1 - lineaire(t, 300, 312);
                for (float[] c : chutes) {
                    float k = lineaire(t, c[2], c[2] + 18);
                    if (k <= 0) continue;
                    boolean lisse = c[0] > 1 && c[0] < 4;
                    float y = 1.8f * (1 - k * k);
                    if (!lisse) p.objet("poussiere", c[0], y, c[1], 0.5f * Math.min(1, fin));
                    else if (k < 1) p.objet("poussiere", c[0], y, c[1], 0.5f);
                    else p.bouffee(c[0], 0.05f, c[1], lineaire(t, c[2] + 18, c[2] + 40), 12, 0.55f, 0xFFF2B0);
                }
            }
        }
    }

    // ───────────────────────── Poubelle ─────────────────────────

    private static final class Poubelle extends Scene {

        Poubelle() {
            super("poubelle", 440, 2.5f, 2.5f, 8.2f, 28,
                new Etape(0, 1, Geste.CLIC, 2.5f, 0.9f, 2.3f), new Etape(150, 2, Geste.AUCUN, 2.5f, 0.9f, 2.3f), new Etape(300, 3, Geste.ACCROUPI, 2.5f, 0.9f, 2.3f));
        }

        @Override
        public void dessiner(Plateau p, float t) {
            p.sol("bricks", 0, 0, 5, 5);
            float pose = lineaire(t, 0, 14);
            float y = 1.4f * (1 - pose) * (1 - pose);
            float ouvre = Math.max(doux(t, 36, 46) * (1 - chute(t, 128)), doux(t, 176, 186) * (1 - chute(t, 280)));
            ouvre = Math.max(ouvre, doux(t, 366, 374) * (1 - chute(t, 404)));
            p.ombre(2.5f, 2.3f, 0.5f);
            for (int i = 0; i < 8; i++) {
                float a = i * 0.785f + 0.4f;
                saute(p, OBJETS[i], lineaire(t, 50 + i * 8, 68 + i * 8), 2.5f + cos(a) * 1.7f, 0.1f, 2.3f + sin(a) * 1.5f, 2.5f, 0.6f, 2.3f, 0.6f, true);
                if (t < 50 + i * 8) {
                    float ax = 2.5f + cos(a) * 1.7f, az = 2.3f + sin(a) * 1.5f, s = 0.5f * doux(t, 6 + i * 2, 16 + i * 2);
                    p.ombre(ax, az, 0.16f);
                    p.objet(OBJETS[i], ax, flotte(t, i), az, s);
                }
                saute(p, OBJETS[(i + 3) % 8], lineaire(t, 200 + i * 6, 214 + i * 6), 2.5f, 1.2f, 3.05f, 2.5f, 0.6f, 2.35f, 0.12f, true);
            }
            Modeles.poubelle(p.r, Modeles.place(2.5f, y, 2.3f, 0), ouvre);
            // La pelle vient se vider.
            float vient = doux(t, 156, 190), part = doux(t, 262, 290);
            if (vient > 0 && part < 1) {
                float z = va(5.4f, 3.6f, vient) + part * 1.8f, h = 1.2f + 0.6f * (1 - vient) + part * 0.6f;
                pelle(p, 2.5f, h, z, 0, -36 * doux(t, 190, 204) * (1 - doux(t, 252, 264)));
                p.jauge(2.5f, h + 0.9f, z, 1 - lineaire(t, 200, 252), 0xE8B94A);
            }
            // Deux clics, puis tout disparaît.
            p.bouffee(2.5f, 1.0f, 2.3f, lineaire(t, 372, 402), 26, 0.95f, 0xD8D8D8);
            p.jauge(2.5f, 1.75f, 2.3f, t < 300 ? lineaire(t, 60, 130) * 0.45f + lineaire(t, 206, 256) * 0.45f : 0.9f * (1 - lineaire(t, 368, 380)), 0x7FBF6A);
        }

        /** Le couvercle retombe d'un coup sec. */
        private static float chute(float t, float a) {
            float k = lineaire(t, a, a + 8);
            return k * k;
        }
    }

    // ───────────────────────── Robot ─────────────────────────

    private static final class Robot extends Scene {

        /** Trajet : x, z, instant d'arrivée. La base est la case (1, 1). */
        private static final float[][] ROUTE = {{1.5f, 1.5f, 70}, {1.5f, 1.5f, 80}, {3.2f, 1.2f, 112}, {5.4f, 1.6f, 150}, {5.6f, 3.4f, 184}, {3.6f, 3.9f, 220},
            {2.4f, 3.0f, 246}, {1.5f, 1.5f, 290}, {1.5f, 1.5f, 600}};
        private static final float[][] TRESORS = {{3.2f, 1.2f, 112}, {4.4f, 1.4f, 132}, {5.4f, 1.6f, 150}, {5.6f, 3.4f, 184}, {4.6f, 3.65f, 202}, {3.6f, 3.9f, 220}, {2.4f, 3.0f, 246}};

        Robot() {
            super("robot", 580, 3.5f, 2.5f, 10f, 30,
                new Etape(0, 1, Geste.CLIC, 1.5f, 0.3f, 1.5f), new Etape(80, 2, Geste.AUCUN, 4.4f, 0.3f, 1.4f),
                new Etape(250, 3, Geste.AUCUN, 1.5f, 0.9f, 0.5f), new Etape(380, 4, Geste.CLIC, 1.5f, 0.3f, 1.5f), new Etape(465, 5, Geste.CLIC, 1.5f, 0.3f, 1.5f));
        }

        private static float[] position(float t) {
            for (int i = 1; i < ROUTE.length; i++) {
                if (t <= ROUTE[i][2]) {
                    float k = lineaire(t, ROUTE[i - 1][2], ROUTE[i][2]);
                    return new float[]{va(ROUTE[i - 1][0], ROUTE[i][0], k), va(ROUTE[i - 1][1], ROUTE[i][1], k)};
                }
            }
            return new float[]{1.5f, 1.5f};
        }

        /** Cap lissé : on moyenne la direction sur quelques instants, le robot arrondit ses virages. */
        private static float cap(float t) {
            float dx = 0, dz = 0;
            for (int i = -6; i < 6; i++) {
                float[] a = position(Math.max(82, Math.min(286, t + i * 1.6f))), b = position(Math.max(83, Math.min(287, t + i * 1.6f + 1)));
                dx += b[0] - a[0];
                dz += b[1] - a[1];
            }
            return (float) Math.toDegrees(Math.atan2(-dx, dz));
        }

        private static final int[] TEINTES = {Modeles.ROBOT, 0xF38BAA, 0xFED83D, 0x80C71F, 0x8932B8};

        @Override
        public void dessiner(Plateau p, float t) {
            p.sol("birch_planks", 0, 0, 7, 5);
            // Base marquée au sol, poubelle collée derrière.
            float marque = doux(t, 30, 44);
            if (marque > 0) p.r.rect(null, (int) (70 * marque) << 24 | 0x48E880, true, 1, 1, 0.012f, 1, 1, 0.012f, 2, 2, 0.012f, 2, 2, 0.012f, 1);
            float ouvre = doux(t, 292, 302) * (1 - lineaire(t, 350, 358));
            p.ombre(1.5f, 0.5f, 0.5f);
            Modeles.poubelle(p.r, Modeles.place(1.5f, 0, 0.5f, 0), ouvre);

            for (int i = 0; i < TRESORS.length; i++) {
                float[] o = TRESORS[i];
                String nom = i % 3 == 2 ? "poussiere" : OBJETS[i];
                float quand = o[2] - 9;
                float[] r = position(t);
                if (t < quand) {
                    p.ombre(o[0], o[1], 0.16f);
                    p.objet(nom, o[0], i % 3 == 2 ? 0.02f : flotte(t, i), o[1], 0.48f);
                } else {
                    saute(p, nom, lineaire(t, quand, quand + 9), o[0], 0.05f, o[1], r[0], 0.02f, r[1], 0.08f, true);
                }
                saute(p, nom, lineaire(t, 302 + i * 6, 318 + i * 6), 1.5f, 0.2f, 1.5f, 1.5f, 0.75f, 0.5f, 0.55f, true);
            }

            float[] pos = position(t);
            float chute = lineaire(t, 8, 30), y = 1.8f * (1 - chute * chute);
            boolean pause = t > 396 && t < 436;
            float tourne = t < 60 ? 0 : (t - 60) * 34;
            if (t > 396) tourne = 336 * 34 + Math.max(0, t - 436) * 34;
            int etat = t < 60 || pause ? 0 : t > 250 && t < 300 ? 2 : 1;
            float cap = t < 82 ? -90 : t > 286 ? cap(286) : cap(t);
            p.ombre(pos[0], pos[1], 0.42f * chute);
            int n = t < 482 ? 0 : Math.min(4, 1 + (int) ((t - 482) / 22));
            int couleur = TEINTES[n];
            if (n > 0) p.bouffee(pos[0], 0.25f, pos[1], (t - 482 - (n - 1) * 22) / 14f, 14, 0.7f, couleur);
            Modeles.robot(p.r, Modeles.place(pos[0], y, pos[1], cap), tourne, tourne * 0.4f, etat, couleur);
            if (etat != 0 && t > 82 && t < 288) {
                for (int i = 1; i < 5; i++) {
                    float[] q = position(t - i * 2.2f);
                    p.grain(q[0] + sin(i * 2.1f + t) * 0.12f, 0.06f + i * 0.02f, q[1] + cos(i * 1.7f + t) * 0.12f, 0.06f, (120 - i * 24) << 24 | 0xD8D2C8);
                }
            }
        }
    }

    // ───────────────────────── Balayeuse ─────────────────────────

    private static final class Balayeuse extends Scene {

        Balayeuse() {
            super("balayeuse", 460, 5, 2.5f, 12, 28,
                new Etape(0, 1, Geste.CLIC, 1.6f, 1.1f, 2.5f), new Etape(110, 2, Geste.AUCUN, 5.4f, 0.4f, 2.5f), new Etape(290, 3, Geste.ACCROUPI, 7.4f, 1.1f, 2.5f));
        }

        private static float avance(float t) {
            // Petit créneau d'essai, puis la traversée.
            return 1.7f + 0.8f * doux(t, 24, 54) - 0.8f * doux(t, 66, 100) + 5.7f * doux(t, 112, 260);
        }

        private static float derive(float t) {
            return 2.5f + 0.35f * sin(lineaire(t, 112, 260) * 2 * PI);
        }

        @Override
        public void dessiner(Plateau p, float t) {
            p.sol("gray_concrete", 0, 1, 10, 4);
            p.sol("light_gray_concrete", 0, 0, 10, 1);
            p.sol("light_gray_concrete", 0, 4, 10, 5);
            float x = avance(t), z = derive(t);
            float vx = avance(t + 0.5f) - avance(t - 0.5f), vz = derive(t + 0.5f) - derive(t - 0.5f);
            float cap = t > 112 && t < 260 ? (float) Math.toDegrees(Math.atan2(-Math.max(vx, 0.012f), vz)) : -90;
            // Objets sur toute la largeur, avalés quand le nez arrive.
            for (int i = 0; i < 15; i++) {
                float ox = 3.6f + i * 0.33f, oz = 1.35f + (i * 7 % 5) * 0.58f;
                String nom = i % 4 == 3 ? "poussiere" : OBJETS[i % 8];
                float nez = x + 1.0f;
                if (t < 112 || nez < ox) {
                    p.ombre(ox, oz, 0.14f);
                    p.objet(nom, ox, i % 4 == 3 ? 0.02f : flotte(t, i), oz, 0.45f);
                } else {
                    float k = Math.min(1, (nez - ox) / 0.45f);
                    saute(p, nom, k, ox, 0.05f, oz, x + 0.35f, 0.15f, z, 0.1f, true);
                }
                if (i < 8) saute(p, OBJETS[i], lineaire(t, 330 + i * 8, 352 + i * 8), 7.0f, 0.9f, 2.5f, 7.4f, 0.75f, 0.55f, 0.9f, true);
            }
            float roue = (float) Math.toDegrees((x - 1.7f) / 0.2125f);
            float marche = t < 270 ? t * 24 : 270 * 24;
            float braquage = t > 112 && t < 260 ? Math.max(-26, Math.min(26, 26 * sin(lineaire(t, 112, 260) * 2 * PI))) : 0;
            p.ombre(x, z, 0.95f);
            float ronron = t < 270 ? 0.006f * sin(t * 2.4f) : 0;
            Modeles.balayeuse(p.r, Modeles.place(x, ronron, z, cap), roue, marche, braquage, t < 270 ? t * 11 : 270 * 11, Modeles.BALAYEUSE);
            if (t < 270) for (int i = 0; i < 4; i++) {
                float k = (t / 24f + i / 4f) % 1;
                p.grain(x - 0.62f - k * 0.3f, 1.2f + k * 0.8f, z + 0.35f, 0.09f + 0.1f * k, (int) (120 * (1 - k)) << 24 | 0x8A8A8A);
            }
            if (Math.abs(vx) > 0.01f && t > 112) p.bouffee(x + 1.0f, 0.02f, z, (t / 9f) % 1, 12, 0.8f, 0xB9B2A6);
            // Une poubelle attend au bord, le bac s'y vide.
            float pose = doux(t, 292, 310);
            if (pose > 0) {
                p.ombre(7.4f, 0.55f, 0.5f * pose);
                Modeles.poubelle(p.r, Modeles.place(7.4f, 1.5f * (1 - pose), 0.55f, 0), doux(t, 320, 332) * (1 - lineaire(t, 412, 420)));
                p.jauge(x, 1.75f, z, 1 - lineaire(t, 330, 408), 0xE8B94A);
            }
        }
    }

    // ───────────────────────── Mouton de poussière ─────────────────────────

    private static final class Mouton extends Scene {

        /** Bonds : instant de départ, d'arrivée, puis position visée. */
        private static final float[][] BONDS = {{44, 58, 3.2f, 1.6f}, {58, 72, 4.1f, 2.0f}, {72, 86, 4.6f, 3.0f}, {150, 164, 4.0f, 2.9f}, {164, 178, 3.4f, 2.8f},
            {236, 248, 2.6f, 2.4f}, {254, 266, 1.8f, 2.0f}, {272, 284, 1.2f, 2.7f}, {290, 302, 1.8f, 3.5f}, {308, 320, 2.7f, 3.3f}};
        private static final int[] TEINTES = {Modeles.MOUTON, 0xF38BAA, 0x3AB3DA, 0xFED83D, 0x80C71F};

        Mouton() {
            super("mouton", 520, 3, 2.5f, 8.6f, 26,
                new Etape(0, 1, Geste.MAINTENIR, 2.4f, 0.3f, 1.6f), new Etape(110, 2, Geste.CLIC, 4.6f, 0.6f, 3.0f),
                new Etape(230, 3, Geste.AUCUN, 2.7f, 0.6f, 3.3f), new Etape(400, 4, Geste.CLIC, 2.7f, 0.6f, 3.3f));
        }

        @Override
        public void dessiner(Plateau p, float t) {
            for (int x = 0; x < 6; x++) for (int z = 0; z < 5; z++) p.sol(x > 0 && x < 5 && z > 0 && z < 4 ? "light_blue_wool" : "oak_planks", x, z, x + 1, z + 1);
            // La balayette le débusque.
            float part = doux(t, 48, 66);
            if (part < 1) {
                float a = t * 0.314f, x = cos(a), leve = Math.max(0, -sin(a));
                balayette(p, 2.4f + 0.7f * x, leve * 0.25f + part * 2, 1.7f + 0.3f * sin(a) + part, 18 * x, leve * 14);
            }
            p.bouffee(2.4f, 0.05f, 1.6f, lineaire(t, 34, 62), 18, 0.8f, 0xC8C0B4);

            float x = 2.4f, z = 1.6f, saut = 0, elan = 0.12f * sin(t * 0.12f), cap = 200;
            for (float[] b : BONDS) {
                float k = lineaire(t, b[0], b[1]);
                if (k <= 0) break;
                if (k < 1) {
                    saut = 0.42f * 4 * k * (1 - k);
                    elan = 0.9f * cos(PI * 2 * k - 0.9f);
                }
                cap = (float) Math.toDegrees(Math.atan2(-(b[2] - x), b[3] - z));
                x = va(x, b[2], k);
                z = va(z, b[3], k);
            }
            // Offrande, cœurs.
            float don = lineaire(t, 122, 146);
            if (don < 1 && t > 112) saute(p, "poussiere", don, 5.6f, 0.9f, 4.4f, x, 0.3f, z, 0.35f, true);
            for (int i = 0; i < 5; i++) {
                float k = lineaire(t, 150 + i * 5, 186 + i * 5);
                if (k > 0 && k < 1) p.coeur(x + 0.42f * cos(i * 2.4f), 0.75f + k * 0.8f, z + 0.42f * sin(i * 2.4f), 0.26f * (1 - k * 0.5f));
            }
            // Repas : cinq boules semées sur le parcours.
            for (int i = 5; i < BONDS.length; i++) {
                float[] b = BONDS[i];
                float vient = lineaire(t, 226 - (10 - i) * 3, 238 - (10 - i) * 3), mange = lineaire(t, b[1] - 3, b[1] + 3);
                if (vient > 0 && mange < 1) p.objet("poussiere", b[2], 0.03f + (1 - vient) * 1.2f, b[3], 0.42f * (1 - mange));
                p.bouffee(b[2], 0.1f, b[3], lineaire(t, b[1] - 2, b[1] + 14), 7, 0.35f, 0xC8C0B4);
            }
            // Il gonfle, puis éternue.
            float gonfle = doux(t, 326, 344) * (1 - lineaire(t, 344, 347));
            float recul = lineaire(t, 344, 358);
            if (t > 322) cap = 24;
            if (recul > 0) {
                x += 0.14f * doux(t, 344, 358);
                z -= 0.35f * doux(t, 344, 358);
                saut += 0.3f * 4 * recul * (1 - recul);
            }
            p.bouffee(x - 0.3f, 0.3f, z + 0.6f, lineaire(t, 344, 372), 22, 0.9f, 0xF0F0F0);
            float jet = lineaire(t, 345, 366);
            if (jet > 0 && t < 505) saute(p, "diamond", jet, x, 0.35f, z, 1.7f, jet >= 1 ? flotte(t, 1) : 0.05f, 4.3f, 0.35f, false);
            for (int i = 0; i < 6; i++) {
                float k = (t / 30f + i / 6f) % 1;
                if (t > 366 && t < 505) p.grain(1.7f + 0.35f * cos(i * 2.1f), 0.15f + k * 0.7f, 4.3f + 0.35f * sin(i * 2.1f), 0.06f, (int) (255 * (1 - k)) << 24 | 0x7CF07C);
            }

            int n = t < 412 ? 0 : Math.min(4, 1 + (int) ((t - 412) / 20));
            if (n > 0) p.bouffee(x, 0.3f, z, (t - 412 - (n - 1) * 20) / 14f, 14, 0.7f, TEINTES[n]);
            float tasse = doux(t, 492, 498) * (1 - doux(t, 512, 518));
            float c = t % 83;
            p.ombre(x, z, 0.36f);
            if (t > 34) {
                float s = 1.7f * doux(t, 34, 40) * (1 + 0.14f * gonfle);
                Modeles.mouton(p.r, Modeles.place(x, saut, z, cap).scale(s), 0, elan + gonfle * 0.5f, tasse,
                    gonfle > 0.4f || recul > 0 && recul < 0.6f ? 0 : c < 4 ? Math.abs(c - 2) / 2 : 1, -1, TEINTES[n]);
            }
        }
    }
}
