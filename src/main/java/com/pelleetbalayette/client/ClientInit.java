package com.pelleetbalayette.client;

import com.pelleetbalayette.PelleEtBalayette;
import com.pelleetbalayette.entite.Machine;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.IEventBus;

/** Branchements côté client. */
public final class ClientInit {

    private ClientInit() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(ClientInit::renderers);
        //#if neoforge
        //$$ modBus.addListener(ClientInit::extensions);
        //$$ net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(ClientEvents.class);
        //#if mc26
        //$$ // En 26.x le jeu n'existe pas encore ici : le test s'inscrit au démarrage du client.
        //$$ modBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e) ->
        //$$     net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(com.pelleetbalayette.debug.ClientSelfTest.class));
        //#endif
        //#else
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(ClientEvents.class);
        //#endif
        Machine.surApparition = m -> Minecraft.getInstance().getSoundManager().play(new MoteurSound(m));
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(PelleEtBalayette.ROBOT_TYPE.get(), c -> new Renderers.DeMachine<>(c, 0.35f));
        event.registerEntityRenderer(PelleEtBalayette.BALAYEUSE_TYPE.get(), c -> new Renderers.DeMachine<>(c, 0.9f));
        event.registerBlockEntityRenderer(PelleEtBalayette.POUBELLE_ENTITE.get(), c -> new Renderers.DePoubelle());
    }

    //#if neoforge
    //$$ private static void extensions(net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent event) {
    //$$     event.registerItem(new HandAnimations(), PelleEtBalayette.BALAYETTE.get());
    //$$     event.registerItem(new HandAnimations(), PelleEtBalayette.PELLE.get());
    //$$     event.registerItem(new HandAnimations(), PelleEtBalayette.LISSEUSE.get());
    //$$ }
    //#endif
}
