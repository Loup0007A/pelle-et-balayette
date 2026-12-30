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
        //#if !mc26
        modBus.addListener(ClientInit::couleurs);
        //#endif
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
        event.registerEntityRenderer(PelleEtBalayette.MOUTON_TYPE.get(), c -> new Renderers.DeMachine<>(c, 0.25f));
        event.registerBlockEntityRenderer(PelleEtBalayette.POUBELLE_ENTITE.get(), c -> new Renderers.DePoubelle());
    }

    //#if !mc26
    /** L'icône prend la couleur de l'engin (en 26.x : « tints » dans assets/…/items). */
    private static void couleurs(net.minecraftforge.client.event.RegisterColorHandlersEvent.Item event) {
        teinte(event, com.pelleetbalayette.mesh.Modeles.ROBOT, PelleEtBalayette.ROBOT.get());
        teinte(event, com.pelleetbalayette.mesh.Modeles.BALAYEUSE, PelleEtBalayette.BALAYEUSE.get());
        teinte(event, com.pelleetbalayette.mesh.Modeles.MOUTON, PelleEtBalayette.MOUTON.get());
    }

    private static void teinte(net.minecraftforge.client.event.RegisterColorHandlersEvent.Item event, int origine, net.minecraft.world.item.Item item) {
        event.register((stack, i) -> {
            int c = com.pelleetbalayette.platform.Compat.color(stack);
            return 0xFF000000 | (c < 0 ? origine : c);
        }, item);
    }
    //#endif

    //#if neoforge
    //$$ private static void extensions(net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent event) {
    //$$     event.registerItem(new HandAnimations(), PelleEtBalayette.BALAYETTE.get());
    //$$     event.registerItem(new HandAnimations(), PelleEtBalayette.PELLE.get());
    //$$     event.registerItem(new HandAnimations(), PelleEtBalayette.LISSEUSE.get());
    //$$ }
    //#endif
}
