package com.pelleetbalayette.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.pelleetbalayette.manuel.EcranManuel;
import com.pelleetbalayette.manuel.Scenes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Touche « mode d'emploi » dans les infobulles, comme la réflexion de Create ; et allure en balayant. */
public final class ClientEvents {

    private ClientEvents() {}

    /** Durée d'appui, en ticks. */
    private static final int APPUI = 10;

    private static String survole;
    private static long survoleA;
    private static int appui;

    /** Clé du mode d'emploi de cet objet, ou null. */
    public static String notice(ItemStack stack) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id == null || !id.getNamespace().equals("pelle_et_balayette")) return null;
        String cle = id.getPath().equals("poussiere") ? "mouton" : id.getPath();
        return Scenes.existe(cle) ? cle : null;
    }

    /** Simule la touche enfoncée (tests en jeu uniquement). */
    public static boolean simuler;

    private static boolean enfoncee(KeyMapping key) {
        if (simuler) return true;
        int code = key.getKey().getValue();
        if (code < 0 || key.getKey().getType() == InputConstants.Type.MOUSE) return false;
        //#if mc26
        //$$ return InputConstants.isKeyDown(code);
        //#else
        return InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), code);
        //#endif
    }

    private static Screen ecran() {
        //#if mc26
        //$$ return Minecraft.getInstance().gui.screen();
        //#else
        return Minecraft.getInstance().screen;
        //#endif
    }

    public static void ouvrir(Screen screen) {
        //#if mc26
        //$$ Minecraft.getInstance().gui.setScreen(screen);
        //#else
        Minecraft.getInstance().setScreen(screen);
        //#endif
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        String notice = notice(event.getItemStack());
        // Hors d'un écran, l'infobulle sert à remplir l'index de recherche : on n'y touche pas.
        if (notice == null || event.getEntity() == null || ecran() == null || ecran() instanceof EcranManuel) return;
        if (!notice.equals(survole)) appui = 0;
        survole = notice;
        survoleA = System.currentTimeMillis();
        KeyMapping key = Minecraft.getInstance().options.keyUp;
        MutableComponent ligne;
        if (appui > 0) {
            int plein = Math.min(20, appui * 20 / APPUI);
            ligne = Component.literal("|".repeat(plein)).withStyle(ChatFormatting.GOLD)
                .append(Component.literal("|".repeat(20 - plein)).withStyle(ChatFormatting.DARK_GRAY));
        } else {
            ligne = Component.translatable("manuel.pelle_et_balayette.touche",
                key.getTranslatedKeyMessage().copy().withStyle(ChatFormatting.YELLOW)).withStyle(ChatFormatting.DARK_GRAY);
        }
        event.getToolTip().add(Math.min(1, event.getToolTip().size()), ligne);
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        Screen screen = ecran();
        boolean actif = screen != null && !(screen instanceof EcranManuel) && survole != null
            && System.currentTimeMillis() - survoleA < 200 && enfoncee(mc.options.keyUp);
        if (!actif) {
            appui = Math.max(0, appui - 2);
            return;
        }
        if (++appui >= APPUI) {
            appui = 0;
            ouvrir(new EcranManuel(survole, screen));
        }
    }

    //#if mc1201
    //$$ @SubscribeEvent
    //$$ public static void onTick(TickEvent.ClientTickEvent event) {
    //$$     if (event.phase == TickEvent.Phase.END) tick();
    //$$ }
    //#else
    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent.Post event) {
        tick();
    }
    //#endif

    //#if !mc26
    /** Le jeu divise l'allure par cinq quand on utilise un objet ; en balayant, on garde 60 %. */
    @SubscribeEvent
    public static void onMove(net.minecraftforge.client.event.MovementInputUpdateEvent event) {
        var player = event.getEntity();
        if (player.isUsingItem() && !player.isPassenger() && player.getUseItem().getItem() instanceof com.pelleetbalayette.item.OutilMaintenu) {
            event.getInput().leftImpulse *= 3f;
            event.getInput().forwardImpulse *= 3f;
        }
    }
    //#endif
}
