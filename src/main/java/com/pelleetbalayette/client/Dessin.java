package com.pelleetbalayette.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.pelleetbalayette.manuel.Rendu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.io.InputStream;

/** Dessin 2D dans une interface, identique d'une version du jeu à l'autre. */
public final class Dessin {

    private Dessin() {}

    public static void texte(GuiGraphics g, FormattedCharSequence texte, int x, int y, int argb) {
        //#if mc26
        //$$ g.text(Minecraft.getInstance().font, texte, x, y, argb, true);
        //#else
        g.drawString(Minecraft.getInstance().font, texte, x, y, argb, true);
        //#endif
    }

    public static void objet(GuiGraphics g, ItemStack stack, int x, int y) {
        //#if mc26
        //$$ g.item(stack, x, y);
        //#else
        g.renderItem(stack, x, y);
        //#endif
    }

    /** Texture entière étirée sur un rectangle. */
    public static void image(GuiGraphics g, ResourceLocation id, int x, int y, int w, int h, int tw, int th) {
        //#if mc26
        //$$ g.blit(id, x, y, x + w, y + h, 0f, 1f, 0f, 1f);
        //#else
        g.blit(id, x, y, w, h, 0f, 0f, tw, th, tw, th);
        //#endif
    }

    public static DynamicTexture texture(NativeImage image) {
        //#if mc26
        //$$ return new DynamicTexture(() -> "pelle_et_balayette manuel", image);
        //#else
        return new DynamicTexture(image);
        //#endif
    }

    /** Copie des pixels ARGB dans l'image. */
    public static void copier(int[] argb, NativeImage image) {
        int w = image.getWidth(), h = image.getHeight();
        for (int y = 0, i = 0; y < h; y++) {
            for (int x = 0; x < w; x++, i++) {
                int c = argb[i];
                //#if mc26
                //$$ image.setPixel(x, y, c);
                //#else
                image.setPixelRGBA(x, y, c & 0xFF00FF00 | c >> 16 & 255 | (c & 255) << 16);
                //#endif
            }
        }
    }

    /** Lit une image des packs de ressources, ou null si elle manque. */
    public static Rendu.Texture lire(String id) {
        var resource = Minecraft.getInstance().getResourceManager().getResource(ResourceLocation.parse(id));
        if (resource.isEmpty()) return null;
        try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
            int w = image.getWidth(), h = image.getHeight();
            int[] px = new int[w * h];
            for (int y = 0, i = 0; y < h; y++) {
                for (int x = 0; x < w; x++, i++) {
                    //#if mc26
                    //$$ px[i] = image.getPixel(x, y);
                    //#else
                    int c = image.getPixelRGBA(x, y);
                    px[i] = c & 0xFF00FF00 | c >> 16 & 255 | (c & 255) << 16;
                    //#endif
                }
            }
            return new Rendu.Texture(w, h, px);
        } catch (java.io.IOException e) {
            return null;
        }
    }
}
