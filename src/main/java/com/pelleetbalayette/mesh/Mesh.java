package com.pelleetbalayette.mesh;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Maillage découpé en pièces mobiles, produit par tools/assets.py (assets/…/meshes). Unité : le bloc ;
 * origine au centre du bas du modèle ; l'avant regarde −z. Aucune dépendance à Minecraft :
 * le même maillage sert dans le monde (client/MeshDraw) et dans le mode d'emploi (manuel/Rendu).
 */
public final class Mesh {

    /** Une face : quatre sommets (x, y, z), sa normale, et ses coordonnées dans la planche de matériaux. */
    public record Quad(float[] p, float nx, float ny, float nz, float[] uv, boolean teignable) {}

    public record Piece(float px, float py, float pz, Quad[] quads) {}

    /** Ce qui sait dessiner une face. */
    public interface Toile {
        void quad(Matrix4f m, Quad q, int argb);
    }

    private static final int COLONNES = 16, LIGNES = 2;
    /** Matières neutres « peinture », « peinture_fonce » et « duvet » de la planche (tools/assets.py). */
    private static final int TEIGNABLE_MIN = 24, TEIGNABLE_MAX = 26;
    private static final Map<String, Mesh> CACHE = new HashMap<>();

    private final Map<String, Piece> pieces = new LinkedHashMap<>();

    public static synchronized Mesh de(String nom) {
        return CACHE.computeIfAbsent(nom, Mesh::new);
    }

    private Mesh(String nom) {
        String path = "/assets/pelle_et_balayette/meshes/" + nom + ".json";
        try (Reader reader = new InputStreamReader(Mesh.class.getResourceAsStream(path), StandardCharsets.UTF_8)) {
            for (Map.Entry<String, JsonElement> e : JsonParser.parseReader(reader).getAsJsonObject().entrySet()) {
                pieces.put(e.getKey(), piece(e.getValue().getAsJsonObject()));
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Maillage illisible : " + path, e);
        }
    }

    private static Piece piece(JsonObject json) {
        JsonArray pivot = json.getAsJsonArray("pivot"), boites = json.getAsJsonArray("boites");
        Quad[] quads = new Quad[boites.size() * 6];
        for (int i = 0; i < boites.size(); i++) boite(boites.get(i).getAsJsonArray(), quads, i * 6);
        return new Piece((pivot.get(0).getAsFloat() - 8) / 16, pivot.get(1).getAsFloat() / 16, (pivot.get(2).getAsFloat() - 8) / 16, quads);
    }

    // Sommet i : bit 0 = x max, bit 1 = y max, bit 2 = z max. Ordre : haut-gauche, bas-gauche, bas-droite, haut-droite.
    private static final int[][] FACES = {{4, 0, 1, 5}, {2, 6, 7, 3}, {3, 1, 0, 2}, {6, 4, 5, 7}, {2, 0, 4, 6}, {7, 5, 1, 3}};
    private static final float[][] NORMALES = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};

    private static void boite(JsonArray b, Quad[] out, int at) {
        float[] v = new float[b.size()];
        for (int i = 0; i < v.length; i++) v[i] = b.get(i).getAsFloat();
        Matrix4f m = new Matrix4f();
        if (v.length > 7) {
            m.translate(v[9], v[10], v[11]);
            float a = (float) Math.toRadians(v[8]);
            if (v[7] == 0) m.rotateX(a);
            else if (v[7] == 1) m.rotateY(a);
            else m.rotateZ(a);
            m.translate(-v[9], -v[10], -v[11]);
        }
        float dx = v[3] - v[0], dy = v[4] - v[1], dz = v[5] - v[2];
        float[][] tailles = {{dx, dz}, {dx, dz}, {dx, dy}, {dx, dy}, {dz, dy}, {dz, dy}};
        int tex = (int) v[6];
        for (int f = 0; f < 6; f++) {
            float[] p = new float[12];
            for (int i = 0; i < 4; i++) {
                int c = FACES[f][i];
                Vector3f s = m.transformPosition(new Vector3f(v[(c & 1) != 0 ? 3 : 0], v[(c & 2) != 0 ? 4 : 1], v[(c & 4) != 0 ? 5 : 2]));
                p[i * 3] = (s.x - 8) / 16;
                p[i * 3 + 1] = s.y / 16;
                p[i * 3 + 2] = (s.z - 8) / 16;
            }
            Vector3f n = m.transformDirection(new Vector3f(NORMALES[f][0], NORMALES[f][1], NORMALES[f][2]));
            // Un cheveu en retrait des bords de la case, pour ne jamais déborder sur le matériau voisin.
            float w = Math.min(15.9f, tailles[f][0]), h = Math.min(15.9f, tailles[f][1]);
            float u0 = (tex % COLONNES * 16 + 0.05f) / (COLONNES * 16), v0 = (tex / COLONNES * 16 + 0.05f) / (LIGNES * 16);
            float u1 = u0 + w / (COLONNES * 16), v1 = v0 + h / (LIGNES * 16);
            out[at + f] = new Quad(p, n.x, n.y, n.z, new float[]{u0, v0, u0, v1, u1, v1, u1, v0},
                tex >= TEIGNABLE_MIN && tex <= TEIGNABLE_MAX);
        }
    }

    public Piece piece(String nom) {
        return pieces.get(nom);
    }

    /** Dessine une pièce ; {@code m} place le modèle entier. */
    public void dessiner(Toile toile, Matrix4f m, String nom, int argb) {
        for (Quad q : pieces.get(nom).quads) toile.quad(m, q, argb);
    }

    /** Pareil, mais les parties peintes prennent {@code couleur}. */
    public void dessiner(Toile toile, Matrix4f m, String nom, int argb, int couleur) {
        int peint = Rgb.mele(argb, couleur);
        for (Quad q : pieces.get(nom).quads) toile.quad(m, q, q.teignable() ? peint : argb);
    }

    /** Matrice qui étire une pièce depuis son pivot. */
    public Matrix4f etirer(Matrix4f m, String nom, float sx, float sy, float sz) {
        Piece p = pieces.get(nom);
        return new Matrix4f(m).translate(p.px, p.py, p.pz).scale(sx, sy, sz).translate(-p.px, -p.py, -p.pz);
    }

    /** Matrice qui fait tourner une pièce autour de son pivot (angles en degrés). */
    public Matrix4f tourner(Matrix4f m, String nom, float rx, float ry) {
        Piece p = pieces.get(nom);
        Matrix4f r = new Matrix4f(m).translate(p.px, p.py, p.pz);
        if (ry != 0) r.rotateY((float) Math.toRadians(ry));
        if (rx != 0) r.rotateX((float) Math.toRadians(rx));
        return r.translate(-p.px, -p.py, -p.pz);
    }

    /** Dessine toutes les pièces au repos. */
    public void dessiner(Toile toile, Matrix4f m) {
        for (String nom : pieces.keySet()) dessiner(toile, m, nom, -1);
    }
}
