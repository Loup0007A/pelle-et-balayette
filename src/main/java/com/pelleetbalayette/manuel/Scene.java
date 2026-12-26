package com.pelleetbalayette.manuel;

import java.util.List;

/** Un mode d'emploi animé : une boucle de {@link #duree} ticks, découpée en étapes légendées. */
public abstract class Scene {

    /** Geste à montrer à côté de la légende. */
    public enum Geste { AUCUN, CLIC, MAINTENIR, ACCROUPI }

    /** Légende {@code cle}.{@code numero}, de {@code debut} à l'étape suivante, pointée sur (x, y, z). */
    public record Etape(float debut, int numero, Geste geste, float x, float y, float z) {}

    public final String cle;
    public final float duree;
    public final List<Etape> etapes;
    /** Cadrage : centre, largeur visible et angle de départ. */
    public final float cx, cz, blocs, lacet;

    protected Scene(String cle, float duree, float cx, float cz, float blocs, float lacet, Etape... etapes) {
        this.cle = cle;
        this.duree = duree;
        this.cx = cx;
        this.cz = cz;
        this.blocs = blocs;
        this.lacet = lacet;
        this.etapes = List.of(etapes);
    }

    public abstract void dessiner(Plateau p, float t);

    /** Couleur du ciel (haut, bas) à cet instant. */
    public int[] ciel(float t) {
        return new int[]{0xFF2B3346, 0xFF161A24};
    }

    public int etape(float t) {
        int n = 0;
        for (int i = 0; i < etapes.size(); i++) if (t >= etapes.get(i).debut) n = i;
        return n;
    }

    // ── Outils d'animation ──

    /** 0 avant a, 1 après b, départ et arrivée en douceur. */
    static float doux(float t, float a, float b) {
        float k = lineaire(t, a, b);
        return k * k * (3 - 2 * k);
    }

    static float lineaire(float t, float a, float b) {
        return Math.max(0, Math.min(1, (t - a) / (b - a)));
    }

    static float va(float a, float b, float k) {
        return a + (b - a) * k;
    }

    static float sin(float a) {
        return (float) Math.sin(a);
    }

    static float cos(float a) {
        return (float) Math.cos(a);
    }

    static final float PI = (float) Math.PI;
}
