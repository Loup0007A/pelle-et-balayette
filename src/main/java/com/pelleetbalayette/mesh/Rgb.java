package com.pelleetbalayette.mesh;

/** Petits calculs de couleur, sans dépendance à Minecraft. */
public final class Rgb {

    private Rgb() {}

    /** Produit de deux couleurs, opaque. */
    public static int mele(int a, int b) {
        int r = (a >> 16 & 255) * (b >> 16 & 255) / 255, g = (a >> 8 & 255) * (b >> 8 & 255) / 255, u = (a & 255) * (b & 255) / 255;
        return 0xFF000000 | r << 16 | g << 8 | u;
    }
}
