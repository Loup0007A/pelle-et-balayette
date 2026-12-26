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
        run(server, "gamemode creative " + name);
        run(server, "time set 6000");
        run(server, "weather clear 999999");
        run(server, "tp " + name + " 0.5 -60 0.5 0 35");
        run(server, "fill -6 -60 -4 6 -55 10 air");
        run(server, "fill -6 -61 -4 6 -61 10 smooth_stone");
        run(server, "fill -4 -60 7 4 -57 7 spruce_planks");
        run(server, "setblock -3 -60 1 chest");
        frame(server, -1, "pelle_et_balayette:balayette");
        frame(server, 1, "pelle_et_balayette:pelle");
        String[] items = {"cobblestone", "apple", "iron_ingot", "bread", "coal", "gold_ingot", "stick", "diamond"};
        for (int i = 0; i < items.length; i++) {
            double x = -1.2 + (i % 4) * 0.95;
            double z = 3.2 + (i / 4) * 1.1;
            run(server, "summon item " + x + " -59.8 " + z + " {Item:{id:\"minecraft:" + items[i] + "\",Count:1b,count:1}}");
        }
        run(server, "give " + name + " pelle_et_balayette:balayette");
        run(server, "give " + name + " pelle_et_balayette:pelle");
        PelleEtBalayette.LOGGER.info("[SELFTEST] scène prête pour {}", name);
    }

    private static void frame(MinecraftServer server, int x, String item) {
        run(server, "summon item_frame " + x + " -59 6 {Facing:2b,Fixed:1b,Item:{id:\"" + item + "\",Count:1b,count:1}}");
    }
}
