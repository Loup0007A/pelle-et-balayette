package com.pelleetbalayette.mesh;

import org.joml.Matrix4f;

/** Pose des engins : la même dans le monde et dans le mode d'emploi. */
public final class Modeles {

    private Modeles() {}

    /** Échelle et recentrage de la balayeuse : la boîte de collision de 1,6 bloc couvre toute la carrosserie. */
    public static final float BALAYEUSE_ECHELLE = 0.85f;

    /** Couleurs d'origine des engins et de la mascotte (reprises dans tools/assets.py). */
    public static final int ROBOT = 0x35A7B5, BALAYEUSE = 0xF7BC2C, MOUTON = 0xE2D6C6;

    /** Couleurs du voyant du robot selon son état : arrêt, ménage, retour, plein. */
    private static final int[] VOYANT = {0xFF4A4E58, 0xFFFFFFFF, 0xFF7FB8FF, 0xFFFF5A48};

    /** Matrice d'un engin posé en (x, y, z) et tourné comme une entité (yaw 0 = vers +z). */
    public static Matrix4f place(float x, float y, float z, float yaw) {
        return new Matrix4f().translate(x, y, z).rotateY((float) Math.toRadians(180 - yaw));
    }

    /** {@code brosse} et {@code tourelle} en degrés. */
    public static void robot(Mesh.Toile toile, Matrix4f m, float brosse, float tourelle, int etat, int couleur) {
        Mesh mesh = Mesh.de("robot");
        mesh.dessiner(toile, m, "corps", -1, couleur);
        mesh.dessiner(toile, m, "voyant", VOYANT[Math.max(0, Math.min(3, etat))]);
        mesh.dessiner(toile, mesh.tourner(m, "tourelle", 0, tourelle), "tourelle", -1);
        mesh.dessiner(toile, mesh.tourner(m, "brosse_g", 0, -brosse), "brosse_g", -1);
        mesh.dessiner(toile, mesh.tourner(m, "brosse_d", 0, brosse), "brosse_d", -1);
    }

    /** Tous les angles en degrés ; {@code braquage} positif = vers la droite. */
    public static void balayeuse(Mesh.Toile toile, Matrix4f place, float roue, float brosse, float braquage, float phare, int couleur) {
        Matrix4f m = new Matrix4f(place).scale(BALAYEUSE_ECHELLE).translate(0, 0, 0.0625f);
        Mesh mesh = Mesh.de("balayeuse");
        mesh.dessiner(toile, m, "corps", -1, couleur);
        mesh.dessiner(toile, mesh.tourner(m, "volant", 0, -braquage * 2.4f), "volant", -1, couleur);
        mesh.dessiner(toile, mesh.tourner(m, "gyrophare", 0, phare), "gyrophare", -1);
        // Vers l'avant (−z), une roue tourne dans le sens négatif autour de x.
        for (String r : new String[]{"roue_arg", "roue_ard"}) mesh.dessiner(toile, mesh.tourner(m, r, -roue, 0), r, -1);
        for (String r : new String[]{"roue_avg", "roue_avd"}) mesh.dessiner(toile, mesh.tourner(m, r, -roue * 4 / 3f, -braquage), r, -1);
        mesh.dessiner(toile, mesh.tourner(m, "brosse_g", 0, -brosse), "brosse_g", -1);
        mesh.dessiner(toile, mesh.tourner(m, "brosse_d", 0, brosse), "brosse_d", -1);
        mesh.dessiner(toile, mesh.tourner(m, "rouleau", brosse * 1.5f, 0), "rouleau", -1);
    }

    /**
     * Le mouton de poussière. {@code saut} : hauteur en blocs ; {@code elan} : −1 il retombe, 1 il s'élance (étire le corps,
     * plaque ou dresse les oreilles) ; {@code tasse} : 0 debout, 1 assis ; {@code yeux} : 0 fermés, 1 ouverts.
     */
    public static void mouton(Mesh.Toile toile, Matrix4f place, float saut, float elan, float tasse, float yeux, int argb, int couleur) {
        float haut = 1 + 0.16f * elan - 0.16f * tasse, large = 1 - 0.09f * elan + 0.09f * tasse;
        Matrix4f m = new Matrix4f(place).translate(0, saut, 0).scale(large, haut, large);
        Mesh mesh = Mesh.de("mouton");
        mesh.dessiner(toile, m, "corps", argb, couleur);
        mesh.dessiner(toile, mesh.etirer(m, "yeux", 1, Math.max(0.12f, yeux), 1), "yeux", argb);
        float oreilles = 26 * elan + 18 * tasse;
        mesh.dessiner(toile, mesh.tourner(m, "oreille_g", oreilles, 0), "oreille_g", argb, couleur);
        mesh.dessiner(toile, mesh.tourner(m, "oreille_d", oreilles, 0), "oreille_d", argb, couleur);
    }

    /** {@code ouverture} : 0 fermé, 1 grand ouvert. */
    public static void couvercle(Mesh.Toile toile, Matrix4f m, float ouverture) {
        Mesh mesh = Mesh.de("poubelle");
        mesh.dessiner(toile, mesh.tourner(m, "couvercle", ouverture * 82, 0), "couvercle", -1);
    }

    public static void poubelle(Mesh.Toile toile, Matrix4f m, float ouverture) {
        Mesh.de("poubelle").dessiner(toile, m, "corps", -1);
        couvercle(toile, m, ouverture);
    }
}
