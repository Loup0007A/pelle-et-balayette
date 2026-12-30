package com.pelleetbalayette.debug;

import com.pelleetbalayette.PelleEtBalayette;
import com.pelleetbalayette.manuel.EcranManuel;
import net.minecraft.client.CameraType;

import java.util.Locale;

import static com.pelleetbalayette.debug.ClientSelfTest.camera;
import static com.pelleetbalayette.debug.ClientSelfTest.commande;
import static com.pelleetbalayette.debug.ClientSelfTest.look;
import static com.pelleetbalayette.debug.ClientSelfTest.mc;
import static com.pelleetbalayette.debug.ClientSelfTest.open;
import static com.pelleetbalayette.debug.ClientSelfTest.select;
import static com.pelleetbalayette.debug.ClientSelfTest.shot;
import static com.pelleetbalayette.debug.ClientSelfTest.step;

/**
 * Tournage des images de présentation (CI uniquement, -Dpelleetbalayette.vitrine=true, NeoForge 1.21.1) :
 * construit un salon et une rue, puis filme chaque scène image par image, le temps ralenti.
 */
final class Vitrine {

    private Vitrine() {}

    /** Vrai pendant un plan à la première personne : on cache l'interface mais pas la main. */
    static boolean sansInterface;

    private static void champ(int fov) {
        mc().options.fov().set(fov);
    }

    private static void cacher(boolean oui) {
        //#if !mc26
        mc().options.hideGui = oui;
        //#endif
    }

    /** Filme {@code n} images, une tous les deux ticks (dix par seconde de jeu). */
    private static void filmer(String nom, int n) {
        for (int i = 0; i < n; i++) {
            String image = String.format(Locale.ROOT, "%s_%03d", nom, i);
            step(2, () -> shot(image));
        }
    }

    private static void c(String commande) {
        step(1, () -> commande(commande));
    }

    private static void objet(String id, double x, double z) {
        c(String.format(Locale.ROOT, "summon item %.2f -59.8 %.2f {Item:{id:\"%s\",count:1},PickupDelay:0}", x, z, id.contains(":") ? id : "minecraft:" + id));
    }

    private static void salon() {
        for (String s : new String[]{
            "fill 197 -61 -8 215 -61 18 grass_block", "fill 197 -60 -8 215 -52 18 air",
            "fill 199 -61 -1 213 -61 11 spruce_planks", "fill 202 -61 2 210 -61 8 white_wool", "fill 203 -61 3 209 -61 7 light_blue_wool",
            "fill 199 -60 11 213 -56 11 white_terracotta", "fill 199 -60 -1 199 -56 11 white_terracotta", "fill 213 -60 -1 213 -56 11 white_terracotta",
            "fill 199 -60 11 213 -60 11 dark_oak_planks", "fill 199 -60 -1 199 -60 11 dark_oak_planks", "fill 213 -60 -1 213 -60 11 dark_oak_planks",
            "fill 199 -56 11 213 -56 11 dark_oak_log[axis=x]", "fill 199 -56 -1 199 -56 11 dark_oak_log[axis=z]", "fill 213 -56 -1 213 -56 11 dark_oak_log[axis=z]",
            "fill 199 -60 11 199 -56 11 dark_oak_log", "fill 213 -60 11 213 -56 11 dark_oak_log", "fill 199 -60 -1 199 -56 -1 dark_oak_log", "fill 213 -60 -1 213 -56 -1 dark_oak_log",
            "fill 201 -59 11 203 -57 11 glass_pane", "fill 209 -59 11 211 -57 11 glass_pane",
            "fill 213 -59 3 213 -57 6 glass_pane", "fill 199 -59 1 199 -57 3 glass_pane",
            "fill 198 -60 15 214 -57 16 cherry_leaves[persistent=true]", "fill 216 -60 0 217 -57 9 cherry_leaves[persistent=true]",
            "fill 205 -60 10 207 -58 10 bookshelf", "setblock 204 -60 10 barrel", "setblock 208 -60 10 barrel",
            "setblock 204 -59 10 potted_pink_tulip", "setblock 208 -59 10 lantern", "setblock 206 -57 10 potted_fern",
            "fill 212 -60 4 212 -60 6 stripped_spruce_wood", "fill 212 -60 3 212 -60 7 spruce_stairs[facing=east]",
            "setblock 212 -60 8 potted_flowering_azalea_bush", "setblock 212 -60 9 loom",
            "setblock 200 -60 6 pelle_et_balayette:poubelle[facing=east]", "setblock 200 -60 9 potted_oak_sapling", "setblock 200 -60 1 barrel[facing=up]", "setblock 200 -59 1 lantern"}) c(s);
    }

    private static void rue() {
        for (String s : new String[]{
            "fill 236 -61 -8 300 -61 18 grass_block", "fill 236 -60 -8 300 -52 18 air",
            "fill 236 -61 1 300 -61 9 gray_concrete", "fill 236 -61 0 300 -61 0 smooth_stone", "fill 236 -61 10 300 -61 10 smooth_stone",
            "fill 236 -61 -2 300 -61 -1 stone_bricks", "fill 236 -61 11 300 -61 13 stone_bricks"}) c(s);
        for (int x = 238; x < 300; x += 6) c("fill " + x + " -61 5 " + (x + 2) + " -61 5 white_concrete");
        String[] murs = {"white_terracotta", "yellow_terracotta", "pink_terracotta", "light_blue_terracotta"};
        for (int i = 0; i < 6; i++) {
            int x = 238 + i * 10;
            c("fill " + x + " -60 14 " + (x + 8) + " -53 14 " + murs[i % 4]);
            c("fill " + x + " -52 14 " + (x + 8) + " -52 14 dark_oak_planks");
            c("fill " + (x + 1) + " -59 14 " + (x + 2) + " -57 14 glass_pane");
            c("fill " + (x + 6) + " -59 14 " + (x + 7) + " -57 14 glass_pane");
            c("fill " + (x + 4) + " -60 14 " + (x + 4) + " -58 14 spruce_planks");
            c("fill " + x + " -56 13 " + (x + 8) + " -56 13 " + (i % 2 == 0 ? "red_wool" : "green_wool"));
            c("setblock " + (x + 9) + " -60 13 oak_fence");
            c("setblock " + (x + 9) + " -59 13 oak_fence");
            c("setblock " + (x + 9) + " -58 13 lantern");
            c("place feature minecraft:cherry " + (x + 3) + " -60 -5");
            c("place feature minecraft:cherry " + (x + 8) + " -60 17");
        }
    }

    static void tourner() {
        //#if neoforge
        //#if mc1211
        //$$ net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderGuiEvent.Pre e) -> { if (sansInterface) e.setCanceled(true); });
        //$$ net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderHighlightEvent.Block e) -> e.setCanceled(true));
        //#endif
        //#endif
        for (String s : new String[]{"gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamerule doDaylightCycle false", "gamerule announceAdvancements false",
            "time set 3500", "weather clear 999999", "gamemode spectator", "tp @s 206 -56 -3 0 28", "clear @s"}) c(s);
        step(100, () -> {});
        c("kill @e[type=!player]");
        step(30, () -> commande("kill @e[type=!player]"));
        step(30, () -> {});
        salon();
        step(40, () -> { champ(42); cacher(true); champ(45); });

        // 1. Le chat en taxi
        c("summon pelle_et_balayette:robot 201.5 -60 6.5");
        c("summon cat 202.5 -60 6.5 {variant:\"minecraft:red\"}");
        String[] trainent = {"apple", "bread", "cookie", "carrot", "diamond", "melon_slice"};
        double[][] ou = {{203.6, 4.4}, {205.2, 6.9}, {206.9, 4.2}, {208.8, 6.6}, {209.9, 3.4}, {207.2, 2.2}};
        for (int i = 0; i < ou.length; i++) objet(trainent[i], ou[i][0], ou[i][1]);
        c("ride @e[type=cat,limit=1] mount @e[type=pelle_et_balayette:robot,limit=1]");
        c("tp @s 206 -58.3 -2.6 0 25");
        c("tick rate 6");
        step(6, () -> {});
        filmer("chat", 110);
        c("tick rate 20");
        c("kill @e[type=!player]");
        step(30, () -> commande("kill @e[type=!player]"));
        step(30, () -> {});

        // 2. Les moutons de poussière
        String maitre = mc().player.getUUID().toString();
        int[] teintes = {-1, 0xF38BAA, 0x3AB3DA, 0xFED83D, 0x80C71F};
        for (int i = 0; i < 5; i++) {
            c(String.format(Locale.ROOT, "summon pelle_et_balayette:mouton %.1f -60 %.1f {Couleur:%d,Repas:%d,Maitre:\"%s\"}", 203.5 + i * 1.5, 6.8 - (i % 2) * 0.9, teintes[i], i == 2 ? 7 : 2, maitre));
        }
        c("tp @s 206.3 -60.0 -0.6 0 15");
        step(20, () -> {});
        c("tick rate 6");
        double[][] miettes = {{204.4, 4.2}, {206.6, 3.4}, {208.6, 4.4}, {205.4, 3.0}, {207.4, 5.0}, {206.4, 4.4}};
        for (double[] m : miettes) objet("pelle_et_balayette:poussiere", m[0], m[1]);
        filmer("moutons", 100);
        c("tick rate 20");
        c("kill @e[type=!player]");
        step(30, () -> commande("kill @e[type=!player]"));
        step(30, () -> {});

        // 3. Balayer, à la première personne
        for (int i = 0; i < 10; i++) objet(new String[]{"apple", "bread", "gold_ingot", "carrot", "diamond", "cookie", "emerald", "coal", "iron_ingot", "sweet_berries"}[i],
            204.2 + (i * 7 % 10) * 0.5, 3.1 + (i % 4) * 0.95);
        c("gamemode creative");
        c("item replace entity @s hotbar.0 with pelle_et_balayette:balayette");
        c("item replace entity @s weapon.offhand with air");
        c("tp @s 206.5 -60 1.4 0 36");
        step(30, () -> { select(0); champ(62); cacher(false); sansInterface = true; });
        c("tick rate 6");
        filmer("balayage", 8);
        step(1, () -> mc().options.keyUse.setDown(true));
        for (int i = 8; i < 60; i++) {
            String image = String.format(Locale.ROOT, "balayage_%03d", i);
            step(2, () -> shot(image));
        }
        step(1, () -> mc().options.keyUse.setDown(false));
        c("tick rate 20");
        c("kill @e[type=!player]");
        step(30, () -> commande("kill @e[type=!player]"));
        step(30, () -> {});

        // 4. La gamme de couleurs
        int[] gamme = {0xB02E26, 0xF9801D, 0xFED83D, 0x80C71F, 0x3AB3DA, 0x8932B8, 0xF38BAA};
        for (int i = 0; i < gamme.length; i++) {
            c(String.format(Locale.ROOT, "summon pelle_et_balayette:robot %.1f -60 3.9 {Etat:0b,Couleur:%d,Rotation:[180f,0f]}", 202.7 + i * 1.12, gamme[i]));
            c(String.format(Locale.ROOT, "summon pelle_et_balayette:mouton %.1f -60 2.6 {Couleur:%d,Assis:1,Maitre:\"%s\",Rotation:[180f,0f]}", 203.0 + i * 1.02, gamme[(i + 3) % 7], maitre));
        }
        for (int i = 0; i < 3; i++) c(String.format(Locale.ROOT, "summon pelle_et_balayette:balayeuse %.1f -60 6.2 {Couleur:%d,Rotation:[%df,0f]}", 203.6 + i * 2.9, new int[]{0xF38BAA, 0x3AB3DA, 0x80C71F}[i], 160 + i * 20));
        c("gamemode spectator");
        c("tp @s 206.1 -57.9 -3.0 0 30");
        step(40, () -> { cacher(true); sansInterface = false; });
        step(40, () -> {});
        filmer("couleurs", 1);
        c("kill @e[type=!player]");
        step(30, () -> commande("kill @e[type=!player]"));
        step(30, () -> {});

        // 5. La balayeuse dans la rue
        c("tp @s 268 -56 5 -90 20");
        step(60, () -> {});
        rue();
        c("kill @e[type=!player]");
        step(30, () -> commande("kill @e[type=!player]"));
        step(30, () -> {});
        for (int i = 0; i < 44; i++) objet(trainent[i % 6], 247 + i * 0.95, 3.7 + (i * 7 % 5) * 0.65);
        c("gamemode creative");
        c("tp @s 241.5 -60 5 -90 10");
        c("summon pelle_et_balayette:balayeuse 241.5 -60 5 {Rotation:[-90f,0f]}");
        step(30, () -> commande("ride @s mount @e[type=pelle_et_balayette:balayeuse,limit=1]"));
        step(20, () -> { look(-124, 12); champ(58); camera(CameraType.THIRD_PERSON_FRONT); mc().options.keyUp.setDown(true); });
        c("tick rate 6");
        step(4, () -> {});
        filmer("balayeuse", 70);
        step(1, () -> { mc().options.keyUp.setDown(false); camera(CameraType.FIRST_PERSON); });
        c("tick rate 20");

        // 6. Le mode d'emploi
        step(20, () -> open(new EcranManuel("mouton", null)));
        for (int i = 0; i < 125; i++) {
            float t = 20 + i * 4;
            String image = String.format(Locale.ROOT, "manuel_%03d", i);
            step(1, () -> { if (ClientSelfTest.ecran() instanceof EcranManuel m) m.figer("mouton", t); });
            step(2, () -> shot(image));
        }
        step(20, () -> {
            PelleEtBalayette.LOGGER.info("[CLIENTTEST] RESULT: OK");
            mc().stop();
        });
    }
}
