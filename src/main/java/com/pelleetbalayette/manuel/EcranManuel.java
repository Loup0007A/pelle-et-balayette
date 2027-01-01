package com.pelleetbalayette.manuel;

import com.mojang.blaze3d.platform.NativeImage;
import com.pelleetbalayette.PelleEtBalayette;
import com.pelleetbalayette.client.ClientEvents;
import com.pelleetbalayette.client.Dessin;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Le mode d'emploi : une scène 3D animée par outil, des légendes, une frise pour naviguer,
 * et la vue qu'on tourne à la souris.
 */
public class EcranManuel extends Screen {

    private static final ResourceLocation TEXTURE = PelleEtBalayette.id("manuel_ecran");
    private static final int PIXELS_MAX = 300_000;
    private static final int BAS = 74, HAUT = 30;

    private final Screen precedent;
    private final Plateau plateau = new Plateau(Dessin::lire);
    private final List<ItemStack> icones = new ArrayList<>();
    private Rendu.Texture planche;
    private Scene scene;

    private float temps;
    private boolean lecture = true;
    private long derniere, dernierRendu;
    private float lacet, tangage = 32;

    // Souris : lue directement, sans dépendre des signatures qui changent à chaque version.
    private boolean presse = true, tourne;
    private int sourisX, sourisY;

    private NativeImage image;
    private DynamicTexture texture;

    public EcranManuel(String cle, Screen precedent) {
        super(Component.translatable("manuel.pelle_et_balayette.titre"));
        this.precedent = precedent;
        for (Scene s : Scenes.toutes()) {
            //#if mc26
            //$$ icones.add(new ItemStack(BuiltInRegistries.ITEM.getValue(PelleEtBalayette.id(s.cle))));
            //#else
            icones.add(new ItemStack(BuiltInRegistries.ITEM.get(PelleEtBalayette.id(s.cle))));
            //#endif
        }
        choisir(Scenes.toutes().get(Scenes.numero(cle)));
    }

    private void choisir(Scene s) {
        scene = s;
        temps = 0;
        lecture = true;
        lacet = s.lacet;
        tangage = 32;
        dernierRendu = 0;
    }

    /** Se place à un instant précis, en pause (tests en jeu). */
    public void figer(String cle, float t) {
        choisir(Scenes.toutes().get(Scenes.numero(cle)));
        temps = t;
        lecture = false;
    }

    private static void clic() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f));
    }

    // ── Clavier : flèches pour les étapes et les chapitres, espace pour la pause ──

    /** Renvoie vrai si la touche a servi. */
    public boolean touche(int code) {
        if (code == InputConstants.KEY_SPACE) lecture = !lecture;
        else if (code == InputConstants.KEY_RIGHT) allerEtape(1);
        else if (code == InputConstants.KEY_LEFT) allerEtape(-1);
        else if (code == InputConstants.KEY_DOWN) allerChapitre(1);
        else if (code == InputConstants.KEY_UP) allerChapitre(-1);
        else return false;
        return true;
    }

    private void allerEtape(int sens) {
        int n = scene.etape(temps);
        // En arrière, on revient d'abord au début de l'étape en cours.
        if (sens < 0 && temps - scene.etapes.get(n).debut() > 20) sens = 0;
        temps = scene.etapes.get(Math.floorMod(n + sens, scene.etapes.size())).debut();
    }

    private void allerChapitre(int sens) {
        clic();
        choisir(Scenes.toutes().get(Math.floorMod(Scenes.numero(scene.cle) + sens, icones.size())));
    }

    /** Où l'on en est : « chapitre/étape » (tests en jeu). */
    public String position() {
        return scene.cle + "/" + (scene.etape(temps) + 1);
    }

    //#if mc26
    //$$ @Override
    //$$ public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
    //$$     if (Minecraft.getInstance().options.keyInventory.matches(event)) {
    //$$         onClose();
    //$$         return true;
    //$$     }
    //$$     return touche(event.key()) || super.keyPressed(event);
    //$$ }
    //#else
    @Override
    public boolean keyPressed(int code, int scan, int modificateurs) {
        if (Minecraft.getInstance().options.keyInventory.matches(code, scan)) {
            onClose();
            return true;
        }
        return touche(code) || super.keyPressed(code, scan, modificateurs);
    }
    //#endif

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        ClientEvents.ouvrir(precedent);
    }

    @Override
    public void removed() {
        liberer();
    }

    private void liberer() {
        if (texture == null) return;
        Minecraft.getInstance().getTextureManager().release(TEXTURE);
        texture = null;
        image = null;
        plateau.r = null;
    }

    // ── Rendu de la scène ──

    private void preparer(int w, int h) {
        float k = Math.min(2f, (float) Math.sqrt(PIXELS_MAX / (double) (w * h)));
        int tw = Math.max(16, (int) (w * k)), th = Math.max(16, (int) (h * k));
        if (plateau.r != null && plateau.r.w == tw && plateau.r.h == th) return;
        liberer();
        if (planche == null) planche = Dessin.lire("pelle_et_balayette:textures/entity/materiaux.png");
        plateau.r = new Rendu(tw, th, planche);
        image = new NativeImage(tw, th, false);
        texture = Dessin.texture(image);
        Minecraft.getInstance().getTextureManager().register(TEXTURE, texture);
        dernierRendu = 0;
    }

    private void dessinerScene(long now) {
        if (now - dernierRendu < 30_000_000L) return; // 33 images par seconde suffisent
        dernierRendu = now;
        Rendu r = plateau.r;
        int[] ciel = scene.ciel(temps);
        r.effacer(ciel[0], ciel[1]);
        r.camera(scene.cx, -0.35f, scene.cz, lacet, tangage, scene.blocs);
        scene.dessiner(plateau, temps);
        Dessin.copier(r.pixels, image);
        texture.upload();
    }

    // ── Interface ──

    //#if mc26
    //$$ @Override
    //$$ public void extractBackground(GuiGraphics g, int mouseX, int mouseY, float pt) {}
    //$$
    //$$ @Override
    //$$ public void extractRenderState(GuiGraphics g, int mouseX, int mouseY, float pt) {
    //$$     dessiner(g, mouseX, mouseY);
    //$$ }
    //#else
    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
        dessiner(g, mouseX, mouseY);
    }
    //#endif

    private void dessiner(GuiGraphics g, int mx, int my) {
        long now = System.nanoTime();
        float dt = derniere == 0 ? 0 : Math.min(0.1f, (now - derniere) / 1.0e9f);
        derniere = now;
        if (lecture) temps = (temps + dt * 20) % scene.duree;

        int vh = Math.max(40, height - HAUT - BAS);
        preparer(width, vh);
        souris(mx, my, vh);
        dessinerScene(now);

        g.fill(0, 0, width, height, 0xFF11141C);
        Dessin.image(g, TEXTURE, 0, HAUT, width, vh, plateau.r.w, plateau.r.h);
        g.fill(0, HAUT - 1, width, HAUT, 0xFF3C4559);
        g.fill(0, HAUT + vh, width, HAUT + vh + 1, 0xFF3C4559);

        onglets(g, mx, my);
        legende(g, vh);
        frise(g, mx, my);
    }

    private int ongletX(int i) {
        return width / 2 - icones.size() * 12 + i * 24;
    }

    private void onglets(GuiGraphics g, int mx, int my) {
        for (int i = 0; i < icones.size(); i++) {
            int x = ongletX(i);
            boolean actif = Scenes.toutes().get(i) == scene, survol = dans(mx, my, x, 4, 22, 22);
            g.fill(x, 4, x + 22, 26, actif ? 0xFF4A6A8C : survol ? 0xFF39435A : 0xFF222836);
            if (actif) g.fill(x, 25, x + 22, 26, 0xFFFFD75E);
            Dessin.objet(g, icones.get(i), x + 3, 7);
        }
        int largeurCote = ongletX(0) - 14;
        ligne(g, Component.translatable("manuel.pelle_et_balayette.titre").withStyle(ChatFormatting.GRAY), 8, 5, largeurCote);
        ligne(g, icones.get(Scenes.numero(scene.cle)).getHoverName().copy().withStyle(ChatFormatting.WHITE), 8, 16, largeurCote);
        Component aide = Component.translatable("manuel.pelle_et_balayette.tourner").withStyle(ChatFormatting.DARK_GRAY);
        // La version longue si l'écran est assez large, la courte sinon.
        Component complete = Component.translatable("manuel.pelle_et_balayette.clavier").withStyle(ChatFormatting.DARK_GRAY);
        if (width - 30 - font.width(complete) > ongletX(icones.size()) + 8) aide = complete;
        int fin = width - 30, w = font.width(aide);
        if (fin - w > ongletX(icones.size()) + 8) Dessin.texte(g, aide.getVisualOrderText(), fin - w, 11, -1);
        boolean survol = dans(mx, my, width - 24, 6, 18, 18);
        g.fill(width - 24, 6, width - 6, 24, survol ? 0xFF9A3B34 : 0xFF222836);
        for (int i = 0; i < 8; i++) {
            g.fill(width - 19 + i, 11 + i, width - 17 + i, 12 + i, 0xFFFFFFFF);
            g.fill(width - 12 - i, 11 + i, width - 10 - i, 12 + i, 0xFFFFFFFF);
        }
    }

    private void ligne(GuiGraphics g, Component c, int x, int y, int max) {
        List<FormattedCharSequence> l = font.split(c, Math.max(30, max));
        if (!l.isEmpty()) Dessin.texte(g, l.get(0), x, y, -1);
    }

    private void legende(GuiGraphics g, int vh) {
        Scene.Etape e = scene.etapes.get(scene.etape(temps));
        float age = temps - e.debut();
        float fondu = Mth.clamp(age / 8f, 0.05f, 1);
        int alpha = (int) (255 * fondu) << 24;

        // Repère sur ce dont on parle, relié à la légende.
        float[] p = plateau.r.projeter(e.x(), e.y(), e.z());
        int px = Math.round(p[0] * width / plateau.r.w), py = HAUT + Math.round(p[1] * vh / plateau.r.h);
        int bas = HAUT + vh;
        if (age < 70 && px > 4 && px < width - 4 && py > HAUT && py < bas - 4) {
            int a = (int) (170 * fondu * Mth.clamp((70 - age) / 12f, 0, 1));
            g.fill(px, py, px + 1, bas, a << 24 | 0xFFD75E);
            int r = 2 + (int) (1.5f * Mth.sin(temps * 0.3f) + 0.5f);
            g.fill(px - r, py - r, px + r + 1, py + r + 1, a << 24 | 0xFFD75E);
        }

        int largeur = Math.min(width - 24, 360);
        List<FormattedCharSequence> lignes = font.split(Component.translatable("manuel.pelle_et_balayette." + scene.cle + "." + e.numero()), largeur);
        int y = bas + 7;
        if (e.geste() != Scene.Geste.AUCUN) {
            Component geste = Component.translatable("manuel.pelle_et_balayette." + switch (e.geste()) {
                case CLIC -> "clic";
                case MAINTENIR -> "maintenir";
                default -> "accroupi";
            });
            int w = font.width(geste) + 16, x = (width - w) / 2;
            sourisIcone(g, x, y - 2, e.geste() == Scene.Geste.MAINTENIR || (int) (temps / 9) % 2 == 0);
            Dessin.texte(g, geste.getVisualOrderText(), x + 16, y, alpha | 0xFFD75E);
            y += 12;
        }
        for (FormattedCharSequence l : lignes) {
            Dessin.texte(g, l, (width - font.width(l)) / 2, y, alpha | 0xF2F4F8);
            y += 10;
        }
    }

    /** Petite souris, bouton droit allumé pendant le clic. */
    private static void sourisIcone(GuiGraphics g, int x, int y, boolean appuye) {
        g.fill(x + 1, y, x + 9, y + 12, 0xFFD8DCE6);
        g.fill(x, y + 1, x + 10, y + 11, 0xFFD8DCE6);
        g.fill(x + 1, y + 1, x + 9, y + 11, 0xFF2A3040);
        g.fill(x + 5, y + 1, x + 9, y + 5, appuye ? 0xFFFFD75E : 0xFF59637A);
        g.fill(x + 1, y + 1, x + 4, y + 5, 0xFF59637A);
    }

    // ── Frise : lecture, étapes ──

    private int friseX() {
        return 34;
    }

    private int friseL() {
        return width - 34 - 14;
    }

    private int friseY() {
        return height - 15;
    }

    private void frise(GuiGraphics g, int mx, int my) {
        int x = friseX(), w = friseL(), y = friseY();
        boolean survol = dans(mx, my, 10, y - 6, 16, 16);
        g.fill(10, y - 6, 26, y + 10, survol ? 0xFF39435A : 0xFF222836);
        if (lecture) {
            g.fill(14, y - 2, 17, y + 6, -1);
            g.fill(19, y - 2, 22, y + 6, -1);
        } else {
            for (int i = 0; i < 5; i++) g.fill(15 + i, y - 2 + i, 16 + i, y + 7 - i, -1);
        }
        g.fill(x, y, x + w, y + 4, 0xFF2A3142);
        g.fill(x, y, x + Math.round(w * temps / scene.duree), y + 4, 0xFF5B9BD5);
        for (int i = 0; i < scene.etapes.size(); i++) {
            int ex = x + Math.round(w * scene.etapes.get(i).debut() / scene.duree);
            boolean passe = temps >= scene.etapes.get(i).debut();
            g.fill(ex - 1, y - 3, ex + 2, y + 7, passe ? 0xFFFFD75E : 0xFF7C879C);
        }
        int cx = x + Math.round(w * temps / scene.duree);
        g.fill(cx - 2, y - 2, cx + 2, y + 6, 0xFFFFFFFF);
    }

    private static boolean dans(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void souris(int mx, int my, int vh) {
        boolean bas = Minecraft.getInstance().mouseHandler.isLeftPressed();
        if (bas && !presse) {
            tourne = false;
            if (dans(mx, my, width - 24, 6, 18, 18)) {
                presse = true;
                // Après cette image : fermer l'écran pendant qu'on le dessine serait dangereux.
                Minecraft.getInstance().execute(this::onClose);
                return;
            }
            for (int i = 0; i < icones.size(); i++) {
                if (!dans(mx, my, ongletX(i), 4, 22, 22)) continue;
                clic();
                choisir(Scenes.toutes().get(i));
            }
            if (dans(mx, my, 10, friseY() - 6, 16, 16)) lecture = !lecture;
            tourne = dans(mx, my, 0, HAUT, width, vh);
        }
        if (bas && !tourne && dans(mx, my, friseX() - 4, friseY() - 6, friseL() + 8, 16)) {
            temps = Mth.clamp((mx - friseX()) / (float) friseL(), 0, 0.999f) * scene.duree;
        }
        if (bas && presse && tourne && (mx != sourisX || my != sourisY)) {
            lacet += (mx - sourisX) * 0.8f;
            tangage = Mth.clamp(tangage + (my - sourisY) * 0.5f, 8, 85);
        }
        presse = bas;
        sourisX = mx;
        sourisY = my;
    }
}
