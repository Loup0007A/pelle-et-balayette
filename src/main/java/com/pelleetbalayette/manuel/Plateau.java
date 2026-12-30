package com.pelleetbalayette.manuel;

import com.pelleetbalayette.mesh.Mesh;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/** Le plateau de tournage d'une scène : sol, objets, engins, poussière. Le dessus du sol est à y = 0. */
public final class Plateau {

    private static final Rendu.Texture GRIS = new Rendu.Texture(1, 1, new int[]{0xFF9A9A9A});

    private static final Rendu.Texture COEUR = coeur();

    private static Rendu.Texture coeur() {
        String[] forme = {".XX.XX.", "XXXXXXX", "XXXXXXX", "XXXXXXX", ".XXXXX.", "..XXX..", "...X..."};
        int[] px = new int[49];
        for (int i = 0; i < 49; i++) px[i] = forme[i / 7].charAt(i % 7) == 'X' ? (i == 8 ? 0xFFFFC2C8 : 0xFFE8364A) : 0;
        return new Rendu.Texture(7, 7, px);
    }

    private final Function<String, Rendu.Texture> chargeur;
    private final Map<String, Rendu.Texture> textures = new HashMap<>();
    public Rendu r;

    /** {@code chargeur} : « espace:chemin » → image, ou null si elle manque. */
    public Plateau(Function<String, Rendu.Texture> chargeur) {
        this.chargeur = chargeur;
    }

    private Rendu.Texture texture(String id) {
        return textures.computeIfAbsent(id, k -> {
            Rendu.Texture t = chargeur.apply(k);
            if (t == null) return GRIS;
            // Texture animée : on ne garde que la première image.
            return t.h() > t.w() ? new Rendu.Texture(t.w(), t.w(), t.px()) : t;
        });
    }

    private Rendu.Texture bloc(String nom) {
        return texture("minecraft:textures/block/" + nom + ".png");
    }

    // ── Décor ──

    public void bloc(String nom, float x, float y, float z) {
        cube(bloc(nom), x, y, z, 1);
    }

    private void cube(Rendu.Texture t, float x, float y, float z, float s) {
        float a = x + s, b = y + s, c = z + s;
        r.rect(t, -1, false, 1.0f, x, b, z, x, b, c, a, b, c, a, b, z);
        r.rect(t, -1, false, 0.76f, x, b, c, x, y, c, a, y, c, a, b, c);
        r.rect(t, -1, false, 0.76f, a, b, z, a, y, z, x, y, z, x, b, z);
        r.rect(t, -1, false, 0.60f, a, b, c, a, y, c, a, y, z, a, b, z);
        r.rect(t, -1, false, 0.60f, x, b, z, x, y, z, x, y, c, x, b, c);
    }

    /** Dalle de blocs, de (x0, z0) inclus à (x1, z1) exclu, dont le dessus est à y = 0. */
    public void sol(String nom, int x0, int z0, int x1, int z1) {
        for (int x = x0; x < x1; x++) for (int z = z0; z < z1; z++) bloc(nom, x, -1, z);
    }

    /** Reflet de la lisseuse sur une case. {@code force} de 0 à 1. */
    public void vernis(int x, int z, float force) {
        if (force <= 0.01f) return;
        int alpha = (int) (255 * Math.min(1, force));
        float y = 0.012f;
        r.rect(texture("pelle_et_balayette:textures/block/sol_lisse_0.png"), alpha << 24 | 0xFFFFFF, true, 1, x, y, z, x, y, z + 1, x + 1, y, z + 1, x + 1, y, z);
        r.rect(null, (int) (alpha * 0.16f) << 24 | 0xFFFFFF, true, 1, x, y + 0.004f, z, x, y + 0.004f, z + 1, x + 1, y + 0.004f, z + 1, x + 1, y + 0.004f, z);
    }

    /** Ombre douce, posée au sol. */
    public void ombre(float x, float z, float rayon) {
        for (int i = 0; i < 3; i++) {
            float k = rayon * (1 - i * 0.28f), y = 0.02f + i * 0.004f;
            r.rect(null, 0x22000000, true, 1, x - k, y, z - k * 0.7f, x - k, y, z + k * 0.7f, x + k, y, z + k * 0.7f, x + k, y, z - k * 0.7f);
            r.rect(null, 0x18000000, true, 1, x - k * 0.7f, y, z - k, x - k * 0.7f, y, z + k, x + k * 0.7f, y, z + k, x + k * 0.7f, y, z - k);
        }
    }

    // ── Objets ──

    /** Objet au sol, face à la caméra. Un nom finissant par « * » est un bloc, dessiné en petit cube. */
    public void objet(String nom, float x, float y, float z, float taille) {
        if (taille <= 0.01f) return;
        if (nom.equals("poussiere")) {
            maillage("poussiere", new Matrix4f().translate(x, y, z).scale(taille * 1.1f));
        } else if (nom.endsWith("*")) {
            float s = taille * 0.62f;
            cube(bloc(nom.substring(0, nom.length() - 1)), x - s / 2, y, z - s / 2, s);
        } else {
            r.panneau(texture("minecraft:textures/item/" + nom + ".png"), -1, false, x, y + taille * 0.45f, z, taille, 0.02f);
        }
    }

    public void maillage(String nom, Matrix4f m) {
        Mesh.de(nom).dessiner(r, m);
    }

    /** Grain de poussière, face à la caméra. */
    public void grain(float x, float y, float z, float taille, int argb) {
        r.panneau(null, argb, true, x, y, z, taille, 0.05f);
    }

    /** Petit cœur rouge, face à la caméra. */
    public void coeur(float x, float y, float z, float taille) {
        r.panneau(COEUR, -1, false, x, y, z, taille, 0.4f);
    }

    /** Bouffée de {@code n} grains, à l'âge {@code k} (0 naît, 1 disparaît). */
    public void bouffee(float x, float y, float z, float k, int n, float rayon, int rgb) {
        if (k <= 0 || k >= 1) return;
        for (int i = 0; i < n; i++) {
            double a = i * 2.399963;
            float d = rayon * (0.35f + 0.65f * ((i * 37 % 100) / 100f)) * (float) Math.sqrt(k);
            grain(x + (float) Math.cos(a) * d, y + 0.05f + k * 0.35f * ((i * 53 % 100) / 100f), z + (float) Math.sin(a) * d,
                0.07f + 0.07f * k, (int) (190 * (1 - k)) << 24 | rgb & 0xFFFFFF);
        }
    }

    /** Petite jauge flottante, face à la caméra. */
    public void jauge(float x, float y, float z, float remplie, int rgb) {
        r.panneau(null, 0, true, x, y, z, 0.01f, 0);
        int n = 9;
        for (int i = 0; i < n; i++) {
            float dx = (i - (n - 1) / 2f) * 0.13f;
            // Décalage horizontal à l'écran : axe x de la caméra ramené dans la scène.
            float cx = r.vue().m00(), cz = r.vue().m20();
            r.panneau(null, i < remplie * n - 0.01f ? 0xFF000000 | rgb : 0xFF3A3D46, false, x + dx * cx, y, z + dx * cz, 0.105f, 2f);
        }
    }
}
