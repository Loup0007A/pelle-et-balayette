package com.pelleetbalayette;

import com.pelleetbalayette.bloc.PoubelleBlock;
import com.pelleetbalayette.bloc.PoubelleBlockEntity;
import com.pelleetbalayette.bloc.SolLisseBlock;
import com.pelleetbalayette.entite.BalayeuseEntity;
import com.pelleetbalayette.entite.MoutonEntity;
import com.pelleetbalayette.entite.RobotEntity;
import com.pelleetbalayette.item.BalayetteItem;
import com.pelleetbalayette.item.LisseuseItem;
import com.pelleetbalayette.item.MachineItem;
import com.pelleetbalayette.item.PelleItem;
import com.pelleetbalayette.item.PoubelleItem;
import com.pelleetbalayette.item.PoussiereItem;
import com.pelleetbalayette.platform.Compat;
import com.pelleetbalayette.platform.Reglages;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.DeferredRegister;
//#if forge
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
//#endif
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.function.Supplier;

/**
 * Pelle &amp; Balayette : tout pour faire le ménage, de la balayette au robot.
 */
@Mod(PelleEtBalayette.MOD_ID)
public class PelleEtBalayette {

    public static final String MOD_ID = "pelle_et_balayette";
    public static final Logger LOGGER = LoggerFactory.getLogger("PelleEtBalayette");

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, MOD_ID);
    private static final DeferredRegister<Block> BLOCS = DeferredRegister.create(Registries.BLOCK, MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCS_ENTITES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITES = DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);
    private static final DeferredRegister<SoundEvent> SONS = DeferredRegister.create(Registries.SOUND_EVENT, MOD_ID);
    private static final DeferredRegister<CreativeModeTab> ONGLETS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    // ── Blocs ──
    public static final Supplier<Block> POUBELLE = BLOCS.register("poubelle", () -> new PoubelleBlock(
        Compat.blockProperties("poubelle").mapColor(MapColor.COLOR_GREEN).strength(2.0f, 6.0f).sound(SoundType.METAL).noOcclusion()));
    public static final Supplier<Block> SOL_LISSE = BLOCS.register("sol_lisse", () -> new SolLisseBlock(
        Compat.passThrough(Compat.blockProperties("sol_lisse")).replaceable().instabreak().noOcclusion().noLootTable()
            .sound(SoundType.GLASS).pushReaction(PushReaction.DESTROY).speedFactor(SolLisseBlock.VITESSE)));

    public static final Supplier<BlockEntityType<PoubelleBlockEntity>> POUBELLE_ENTITE =
        BLOCS_ENTITES.register("poubelle", () -> Compat.blockEntityType(PoubelleBlockEntity::new, POUBELLE.get()));

    // ── Machines ──
    public static final Supplier<EntityType<RobotEntity>> ROBOT_TYPE =
        ENTITES.register("robot", () -> Compat.entityType("robot", RobotEntity::new, 0.72f, 0.28f));
    public static final Supplier<EntityType<BalayeuseEntity>> BALAYEUSE_TYPE =
        ENTITES.register("balayeuse", () -> Compat.entityType("balayeuse", BalayeuseEntity::new, 1.6f, 1.35f));

    public static final Supplier<EntityType<MoutonEntity>> MOUTON_TYPE =
        ENTITES.register("mouton", () -> Compat.entityType("mouton", MoutonEntity::new, 0.5f, 0.5f));

    // ── Objets ──
    public static final Supplier<Item> BALAYETTE =
        ITEMS.register("balayette", () -> new BalayetteItem(Compat.outil(Compat.properties("balayette").durability(384), Items.WHEAT)));
    public static final Supplier<Item> PELLE =
        ITEMS.register("pelle", () -> new PelleItem(Compat.properties("pelle").stacksTo(1)));
    public static final Supplier<Item> LISSEUSE =
        ITEMS.register("lisseuse", () -> new LisseuseItem(Compat.outil(Compat.properties("lisseuse").durability(512), Items.HONEYCOMB)));
    public static final Supplier<Item> POUBELLE_ITEM =
        ITEMS.register("poubelle", () -> new PoubelleItem(POUBELLE.get(), Compat.blockItemProperties("poubelle")));
    public static final Supplier<Item> ROBOT =
        ITEMS.register("robot", () -> new MachineItem(Compat.properties("robot").stacksTo(1), "robot", "usage", "vide", "pelle", "reprendre"));
    public static final Supplier<Item> BALAYEUSE =
        ITEMS.register("balayeuse", () -> new MachineItem(Compat.properties("balayeuse").stacksTo(1), "balayeuse", "usage", "coffre", "reprendre"));
    public static final Supplier<Item> POUSSIERE =
        ITEMS.register("poussiere", () -> new PoussiereItem(Compat.properties("poussiere")));

    public static final Supplier<Item> MOUTON =
        ITEMS.register("mouton", () -> new MachineItem(Compat.properties("mouton").stacksTo(1), "mouton", "usage", "nourrir", "reprendre"));

    // ── Sons ──
    public static final Supplier<SoundEvent> SON_PELLE = son("pelle_ramasse");
    public static final Supplier<SoundEvent> SON_VIDER = son("pelle_vide");
    public static final Supplier<SoundEvent> SON_LISSER = son("lisser");
    public static final Supplier<SoundEvent> SON_OUVRE = son("poubelle_ouvre");
    public static final Supplier<SoundEvent> SON_FERME = son("poubelle_ferme");
    public static final Supplier<SoundEvent> SON_ASPIRATEUR = son("aspirateur_boucle");
    public static final Supplier<SoundEvent> SON_MOTEUR = son("balayeuse_boucle");
    public static final Supplier<SoundEvent> SON_ROBOT_MARCHE = son("robot_marche");
    public static final Supplier<SoundEvent> SON_ROBOT_ARRET = son("robot_arret");
    public static final Supplier<SoundEvent> SON_ROBOT_FINI = son("robot_fini");
    public static final Supplier<SoundEvent> SON_COUINE = son("mouton_couine");
    public static final Supplier<SoundEvent> SON_ETERNUE = son("mouton_eternue");
    public static final Supplier<SoundEvent> SON_TROUVAILLE = son("trouvaille");

    public static final Supplier<CreativeModeTab> ONGLET = ONGLETS.register("principal", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup." + MOD_ID))
        .icon(() -> new ItemStack(BALAYETTE.get()))
        .displayItems((params, out) -> tousLesObjets().forEach(o -> out.accept(o.get())))
        .build());

    public static List<Supplier<Item>> tousLesObjets() {
        return List.of(BALAYETTE, PELLE, LISSEUSE, POUBELLE_ITEM, ROBOT, BALAYEUSE, MOUTON, POUSSIERE);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    /** Enregistre un bruitage (voir sounds.json, généré par tools/sounds.py). */
    public static Supplier<SoundEvent> son(String name) {
        return SONS.register(name, () -> SoundEvent.createVariableRangeEvent(id(name)));
    }

    //#if neoforge
    //$$ public PelleEtBalayette(IEventBus modBus, net.neoforged.fml.ModContainer mod) {
    //$$     init(modBus);
    //$$     modBus.addListener(Compat::capacites);
    //$$     mod.registerConfig(ModConfig.Type.SERVER, Reglages.SERVEUR);
    //$$     if (FMLEnvironment.dist.isClient()) {
    //$$         mod.registerConfig(ModConfig.Type.CLIENT, Reglages.CLIENT);
    //$$         com.pelleetbalayette.client.ClientInit.ecranReglages(mod);
    //$$     }
    //$$ }
    //#else
    public PelleEtBalayette() {
        init(FMLJavaModLoadingContext.get().getModEventBus());
        var mod = net.minecraftforge.fml.ModLoadingContext.get();
        mod.registerConfig(ModConfig.Type.SERVER, Reglages.SERVEUR);
        if (FMLEnvironment.dist.isClient()) mod.registerConfig(ModConfig.Type.CLIENT, Reglages.CLIENT);
    }
    //#endif

    private static void init(IEventBus modBus) {
        com.pelleetbalayette.sol.TypeSol.charger();
        SONS.register(modBus);
        BLOCS.register(modBus);
        ENTITES.register(modBus);
        ITEMS.register(modBus);
        BLOCS_ENTITES.register(modBus);
        ONGLETS.register(modBus);
        modBus.addListener(PelleEtBalayette::attributs);
        if (FMLEnvironment.dist.isClient()) com.pelleetbalayette.client.ClientInit.init(modBus);
    }

    private static void attributs(EntityAttributeCreationEvent event) {
        event.put(ROBOT_TYPE.get(), RobotEntity.attributs().build());
        event.put(BALAYEUSE_TYPE.get(), BalayeuseEntity.attributs().build());
        event.put(MOUTON_TYPE.get(), MoutonEntity.attributs().build());
    }
}
