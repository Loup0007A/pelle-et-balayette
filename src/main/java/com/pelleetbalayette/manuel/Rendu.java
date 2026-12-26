package com.pelleetbalayette.manuel;

import com.pelleetbalayette.mesh.Mesh;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Arrays;

/**
 * Petit moteur 3D logiciel (projection orthographique, tampon de profondeur) pour le mode d'emploi.
 * Il dessine dans un simple tableau de pixels : même image sur toutes les versions du jeu, en OpenGL comme en Vulkan.
 */
public final class Rendu implements Mesh.Toile {

    /** Image ARGB. */
    public record Texture(int w, int h, int[] px) {}

    public final int w, h;
    public final int[] pixels;
    private final float[] profondeur;
    private final Texture planche;

    private final Matrix4f vue = new Matrix4f(), vueModele = new Matrix4f();
    private float echelle;
    private final Vector3f v = new Vector3f();
    private final float[] sx = new float[4], sy = new float[4], sz = new float[4];

    public Rendu(int w, int h, Texture planche) {
        this.w = w;
        this.h = h;
        this.planche = planche;
        pixels = new int[w * h];
        profondeur = new float[w * h];
    }

    /** Fond en dégradé, et profondeur remise à zéro. */
    public void effacer(int haut, int bas) {
        for (int y = 0; y < h; y++) Arrays.fill(pixels, y * w, y * w + w, melange(haut, bas, y / (float) h) | 0xFF000000);
        Arrays.fill(profondeur, -1.0e9f);
    }

    /** Vue orbitale autour de (cx, cy, cz) ; {@code blocs} = largeur visible, en blocs. */
    public void camera(float cx, float cy, float cz, float lacet, float tangage, float blocs) {
        echelle = Math.min(w / blocs, h / (blocs * 0.62f));
        vue.identity().rotateX((float) Math.toRadians(tangage)).rotateY((float) Math.toRadians(lacet)).translate(-cx, -cy, -cz);
    }

    public Matrix4f vue() {
        return vue;
    }

    /** Position à l'écran d'un point de la scène, en pixels du rendu. */
    public float[] projeter(float x, float y, float z) {
        vue.transformPosition(v.set(x, y, z));
        return new float[]{w * 0.5f + v.x * echelle, h * 0.5f - v.y * echelle};
    }

    public static int melange(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int out = 0;
        for (int s = 0; s < 32; s += 8) {
            int ca = a >>> s & 255, cb = b >>> s & 255;
            out |= Math.round(ca + (cb - ca) * t) << s;
        }
        return out;
    }

    private static int teinte(int px, int argb, float l) {
        int r = Math.min(255, (int) ((px >> 16 & 255) * (argb >> 16 & 255) / 255f * l));
        int g = Math.min(255, (int) ((px >> 8 & 255) * (argb >> 8 & 255) / 255f * l));
        int b = Math.min(255, (int) ((px & 255) * (argb & 255) / 255f * l));
        return (px >>> 24) * (argb >>> 24) / 255 << 24 | r << 16 | g << 8 | b;
    }

    private static float lumiere(float nx, float ny, float nz) {
        return 0.56f + 0.46f * Math.max(0, nx * -0.34f + ny * 0.84f + nz * 0.42f);
    }

    @Override
    public void quad(Matrix4f m, Mesh.Quad q, int argb) {
        m.transformDirection(v.set(q.nx(), q.ny(), q.nz())).normalize();
        float l = lumiere(v.x, v.y, v.z);
        vue.transformDirection(v);
        if (v.z <= 0.001f) return; // dos tourné
        vue.mul(m, vueModele);
        float[] p = q.p();
        for (int i = 0; i < 4; i++) {
            vueModele.transformPosition(v.set(p[i * 3], p[i * 3 + 1], p[i * 3 + 2]));
            sommet(i);
        }
        face(q.uv(), planche, argb, l, false);
    }

    private void sommet(int i) {
        sx[i] = w * 0.5f + v.x * echelle;
        sy[i] = h * 0.5f - v.y * echelle;
        sz[i] = v.z;
    }

    private static final float[] UV_PLEIN = {0, 0, 0, 1, 1, 1, 1, 0};

    /** Rectangle quelconque : quatre points (haut-gauche, bas-gauche, bas-droite, haut-droite), normale pour la lumière. */
    public void rect(Texture tex, int argb, boolean transparent, float l, float... p) {
        for (int i = 0; i < 4; i++) {
            vue.transformPosition(v.set(p[i * 3], p[i * 3 + 1], p[i * 3 + 2]));
            sommet(i);
        }
        face(UV_PLEIN, tex, argb, l, transparent);
    }

    /** Image toujours face à la caméra, centrée sur (x, y, z). */
    public void panneau(Texture tex, int argb, boolean transparent, float x, float y, float z, float taille, float avance) {
        vue.transformPosition(v.set(x, y, z));
        float cx = w * 0.5f + v.x * echelle, cy = h * 0.5f - v.y * echelle, r = taille * echelle / 2;
        for (int i = 0; i < 4; i++) {
            sx[i] = cx + (i < 2 ? -r : r);
            sy[i] = cy + (i == 0 || i == 3 ? -r : r);
            sz[i] = v.z + avance;
        }
        face(UV_PLEIN, tex, argb, 1, transparent);
    }

    private void face(float[] uv, Texture tex, int argb, float l, boolean transparent) {
        triangle(0, 1, 2, uv, tex, argb, l, transparent);
        triangle(0, 2, 3, uv, tex, argb, l, transparent);
    }

    private void triangle(int a, int b, int c, float[] uv, Texture tex, int argb, float l, boolean transparent) {
        float x0 = sx[a], y0 = sy[a], x1 = sx[b], y1 = sy[b], x2 = sx[c], y2 = sy[c];
        float aire = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0);
        if (Math.abs(aire) < 1.0e-4f) return;
        int ymin = Math.max(0, (int) Math.floor(Math.min(y0, Math.min(y1, y2)))), ymax = Math.min(h - 1, (int) Math.ceil(Math.max(y0, Math.max(y1, y2))));
        int xmin = Math.max(0, (int) Math.floor(Math.min(x0, Math.min(x1, x2)))), xmax = Math.min(w - 1, (int) Math.ceil(Math.max(x0, Math.max(x1, x2))));
        if (xmin > xmax) return;
        float inv = 1 / aire;
        // Coordonnées barycentriques, linéaires en x : pas à pas le long de chaque ligne.
        float d1 = (y2 - y0) * inv, d2 = -(y1 - y0) * inv;
        float u0 = uv[a * 2], v0 = uv[a * 2 + 1];
        float du1 = uv[b * 2] - u0, dv1 = uv[b * 2 + 1] - v0, du2 = uv[c * 2] - u0, dv2 = uv[c * 2 + 1] - v0;
        float z0 = sz[a], dz1 = sz[b] - z0, dz2 = sz[c] - z0;
        final float e = -1.0e-4f;
        for (int y = ymin; y <= ymax; y++) {
            float py = y + 0.5f - y0, px = xmin + 0.5f - x0;
            float w1 = (px * (y2 - y0) - (x2 - x0) * py) * inv, w2 = ((x1 - x0) * py - px * (y1 - y0)) * inv;
            int i = y * w + xmin;
            for (int x = xmin; x <= xmax; x++, i++, w1 += d1, w2 += d2) {
                if (w1 < e || w2 < e || w1 + w2 > 1 - e) continue;
                float z = z0 + w1 * dz1 + w2 * dz2;
                if (z <= profondeur[i]) continue;
                int color;
                if (tex == null) {
                    color = teinte(-1, argb, l);
                } else {
                    int tx = (int) ((u0 + w1 * du1 + w2 * du2) * tex.w), ty = (int) ((v0 + w1 * dv1 + w2 * dv2) * tex.h);
                    tx = tx < 0 ? 0 : tx >= tex.w ? tex.w - 1 : tx;
                    ty = ty < 0 ? 0 : ty >= tex.h ? tex.h - 1 : ty;
                    color = teinte(tex.px[ty * tex.w + tx], argb, l);
                }
                int alpha = color >>> 24;
                if (transparent) {
                    if (alpha > 2) pixels[i] = melange(pixels[i], color, alpha / 255f) | 0xFF000000;
                } else if (alpha > 100) {
                    pixels[i] = color | 0xFF000000;
                    profondeur[i] = z;
                }
            }
        }
    }
}
