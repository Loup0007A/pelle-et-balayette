package com.pelleetbalayette;

import com.pelleetbalayette.item.BalayetteItem;
import com.pelleetbalayette.item.PelleItem;
import com.pelleetbalayette.platform.Compat;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
//#if forge
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
//#endif
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Supplier;

/**
 * Pelle &amp; Balayette : la balayette rassemble les objets tombés au sol, la pelle
 * les ramasse et les vide dans un coffre.
 */
@Mod(PelleEtBalayette.MOD_ID)
public class PelleEtBalayette {

    public static final String MOD_ID = "pelle_et_balayette";
    public static final Logger LOGGER = LoggerFactory.getLogger("PelleEtBalayette");

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, MOD_ID);

    public static final Supplier<Item> BALAYETTE =
        ITEMS.register("balayette", () -> new BalayetteItem(Compat.properties("balayette").durability(384)));
    public static final Supplier<Item> PELLE =
        ITEMS.register("pelle", () -> new PelleItem(Compat.properties("pelle").stacksTo(1)));

    //#if neoforge
    //$$ public PelleEtBalayette(IEventBus modBus) {
    //$$     init(modBus);
    //$$ }
    //#else
    public PelleEtBalayette() {
        init(FMLJavaModLoadingContext.get().getModEventBus());
    }
    //#endif

    private static void init(IEventBus modBus) {
        ITEMS.register(modBus);
        //#if mc26
        //$$ if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) {
        //$$     modBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e) ->
        //$$         net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(com.pelleetbalayette.debug.ClientSelfTest.class));
        //$$ }
        //#endif
        modBus.addListener(PelleEtBalayette::onCreativeTab);
    }

    private static void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(BALAYETTE.get());
            event.accept(PELLE.get());
        }
    }
}
