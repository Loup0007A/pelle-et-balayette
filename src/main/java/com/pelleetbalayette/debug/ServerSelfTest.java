package com.pelleetbalayette.debug;

import com.pelleetbalayette.PelleEtBalayette;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Mise en scène pour l'intégration continue uniquement (-Dpelleetbalayette.selftest=true),
 * sur un monde plat. Sans cette propriété, cette classe ne fait rien.
 */
@Mod.EventBusSubscriber(modid = PelleEtBalayette.MOD_ID)
public final class ServerSelfTest {

    private ServerSelfTest() {}

    private static final boolean ENABLED = Boolean.getBoolean("pelleetbalayette.selftest");

    private static void run(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
    }

    @SubscribeEvent
    public static void onStarted(ServerStartedEvent event) {
        if (ENABLED) PelleEtBalayette.LOGGER.info("[SELFTEST] READY");
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!ENABLED || !(event.getEntity() instanceof ServerPlayer player)) return;
        MinecraftServer server = player.createCommandSourceStack().getServer();
        String name = player.getGameProfile()
            //#if mc26
            //$$ .name();
            //#else
            .getName();
            //#endif
        run(server, "op " + name);
        run(server, "gamemode creative " + name);
        if (Boolean.getBoolean("pelleetbalayette.vitrine")) return;
        run(server, "time set 6000");
        // Le nom de la règle a changé en 26.x ; l'autre commande est simplement refusée.
        run(server, "gamerule sendCommandFeedback false");
        run(server, "gamerule send_command_feedback false");
        run(server, "weather clear 999999");
        run(server, "tp " + name + " 0.5 -60 0.5 0 35");
        run(server, "fill -10 -60 -8 44 -53 16 air");
        run(server, "fill -10 -61 -8 12 -61 16 smooth_stone");
        run(server, "fill 13 -61 -8 44 -61 16 gray_concrete");
        run(server, "fill -4 -60 7 4 -57 7 spruce_planks");
        run(server, "setblock -3 -60 1 chest");
        run(server, "setblock 3 -60 1 pelle_et_balayette:poubelle[facing=west]");
        Verifications.preparer(server.overworld());
        frame(server, -3, "pelle_et_balayette:balayette");
        frame(server, -1, "pelle_et_balayette:pelle");
        frame(server, 1, "pelle_et_balayette:lisseuse");
        frame(server, 3, "pelle_et_balayette:robot");
        String[] items = {"cobblestone", "apple", "iron_ingot", "bread", "coal", "gold_ingot", "stick", "diamond"};
        for (int i = 0; i < items.length; i++) {
            double x = -1.2 + (i % 4) * 0.95;
            double z = 3.2 + (i / 4) * 1.1;
            run(server, "summon item " + x + " -59.8 " + z + " {Item:{id:\"minecraft:" + items[i] + "\",Count:1b,count:1}}");
        }
        for (String item : new String[]{"balayette", "pelle", "lisseuse", "poubelle", "robot", "balayeuse", "poussiere"}) {
            run(server, "give " + name + " pelle_et_balayette:" + item);
        }
        // Les ingrédients qui débloquent les recettes dans le livre de craft.
        for (String item : new String[]{"wheat", "iron_ingot", "honeycomb"}) run(server, "give " + name + " minecraft:" + item);
        PelleEtBalayette.LOGGER.info("[SELFTEST] scène prête pour {}", name);
    }

    private static int echecs;

    private static void verifie(boolean ok, String quoi) {
        if (!ok) echecs++;
        PelleEtBalayette.LOGGER.info("[SELFTEST] {} : {}", ok ? "ok" : "ÉCHEC", quoi);
    }

    /** Bilan côté serveur, quand le client de test s'en va. */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!ENABLED || !(event.getEntity() instanceof ServerPlayer player)) return;
        MinecraftServer server = player.createCommandSourceStack().getServer();
        for (String recette : new String[]{"balayette", "pelle", "lisseuse", "poubelle", "robot", "balayeuse", "gravier"}) {
            //#if mc26
            //$$ boolean connue = player.getRecipeBook().contains(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, PelleEtBalayette.id(recette)));
            //#else
            boolean connue = player.getRecipeBook().contains(PelleEtBalayette.id(recette));
            //#endif
            verifie(connue, "recette « " + recette + " » dans le livre de craft");
        }
        for (String succes : new String[]{"coup_de_balai", "grand_menage", "miroir", "adopte", "employe_du_mois", "taxi", "permis", "sur_mesure"}) {
            //#if mc1201
            //$$ var adv = server.getAdvancements().getAdvancement(PelleEtBalayette.id(succes));
            //#else
            var adv = server.getAdvancements().get(PelleEtBalayette.id(succes));
            //#endif
            verifie(adv != null && player.getAdvancements().getOrStartProgress(adv).isDone(), "succès « " + succes + " »");
        }
        var level = server.overworld();
        for (com.pelleetbalayette.sol.TypeSol sol : com.pelleetbalayette.sol.TypeSol.values()) table(level, sol.name().toLowerCase(java.util.Locale.ROOT));
        table(level, "eternuement");
        int piles = 0;
        if (level.getBlockEntity(new net.minecraft.core.BlockPos(-6, -60, 11)) instanceof net.minecraft.world.Container c) {
            for (int i = 0; i < c.getContainerSize(); i++) if (!c.getItem(i).isEmpty()) piles++;
        }
        verifie(piles >= 4, "le robot s'est vidé dans son coffre (" + piles + " piles)");
        try {
            Verifications.tout(level, player, ServerSelfTest::verifie);
        } catch (RuntimeException e) {
            echecs++;
            PelleEtBalayette.LOGGER.error("[SELFTEST] ÉCHEC : vérifications interrompues", e);
        }
        PelleEtBalayette.LOGGER.info("[SELFTEST] RESULT: {}", echecs == 0 ? "OK" : "ÉCHEC (" + echecs + ")");
    }

    /** Une table de trouvailles doit toujours donner quelque chose. */
    private static void table(net.minecraft.server.level.ServerLevel level, String nom) {
        java.util.Set<String> vus = new java.util.TreeSet<>();
        for (int i = 0; i < 60; i++) {
            var stack = com.pelleetbalayette.platform.Compat.loot(level, "balayage/" + nom);
            vus.add(stack.isEmpty() ? "RIEN" : stack.getItem().toString());
        }
        verifie(!vus.contains("RIEN") && vus.size() >= 4, "trouvailles « " + nom + " » : " + vus);
    }

    private static void frame(MinecraftServer server, int x, String item) {
        run(server, "summon item_frame " + x + " -59 6 {Facing:2b,Fixed:1b,Item:{id:\"" + item + "\",Count:1b,count:1}}");
    }
}
