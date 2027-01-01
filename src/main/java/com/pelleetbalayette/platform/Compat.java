package com.pelleetbalayette.platform;

import com.pelleetbalayette.PelleEtBalayette;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
//#if mc26
//$$ import net.minecraft.core.registries.Registries;
//$$ import net.minecraft.resources.Identifier;
//$$ import net.minecraft.resources.ResourceKey;
//#endif
//#if forge
import net.minecraft.nbt.CompoundTag;
//#endif
//#if mc1201
//$$ import net.minecraft.nbt.ListTag;
//#else
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemContainerContents;
//#endif

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

/** Tout ce qui change d'une version de Minecraft à l'autre. Référence : 1.21.1. */
public final class Compat {

    private Compat() {}

    public static Item.Properties properties(String name) {
        //#if mc26
        //$$ return new Item.Properties().setId(ResourceKey.create(Registries.ITEM,
        //$$     Identifier.fromNamespaceAndPath(PelleEtBalayette.MOD_ID, name)));
        //#else
        return new Item.Properties();
        //#endif
    }

    public static BlockBehaviour.Properties blockProperties(String name) {
        //#if mc26
        //$$ return BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, PelleEtBalayette.id(name)));
        //#else
        return BlockBehaviour.Properties.of();
        //#endif
    }

    public static Item.Properties blockItemProperties(String name) {
        //#if mc26
        //$$ return properties(name).useBlockDescriptionPrefix();
        //#else
        return properties(name);
        //#endif
    }

    public static BlockBehaviour.Properties passThrough(BlockBehaviour.Properties p) {
        //#if mc26
        //$$ return p.noCollision();
        //#else
        return p.noCollission();
        //#endif
    }

    public static final int ENCHANTABILITE = 14;

    /** Outil qu'on garde en main : allure correcte, réparation à l'enclume et enchantements (avant 26.x : voir OutilMaintenu). */
    public static Item.Properties outil(Item.Properties p, Item materiau) {
        //#if mc26
        //$$ return sweepSpeed(p).repairable(materiau).enchantable(ENCHANTABILITE);
        //#else
        return p;
        //#endif
    }

    /** On garde un pas correct en balayant (avant 26.x : voir ClientEvents.onMove). */
    private static Item.Properties sweepSpeed(Item.Properties p) {
        //#if mc26
        //$$ return p.component(DataComponents.USE_EFFECTS, new net.minecraft.world.item.component.UseEffects(false, true, 0.6f));
        //#else
        return p;
        //#endif
    }

    public static <T extends BlockEntity> BlockEntityType<T> blockEntityType(BiFunction<BlockPos, BlockState, T> factory, Block block) {
        //#if mc26
        //$$ return new BlockEntityType<>(factory::apply, java.util.Set.of(block));
        //#else
        return BlockEntityType.Builder.of(factory::apply, block).build(null);
        //#endif
    }

    public static <T extends Entity> EntityType<T> entityType(String name, EntityType.EntityFactory<T> factory, float width, float height) {
        EntityType.Builder<T> b = EntityType.Builder.of(factory, MobCategory.MISC).sized(width, height).clientTrackingRange(8).updateInterval(2);
        //#if mc26
        //$$ return b.build(ResourceKey.create(Registries.ENTITY_TYPE, PelleEtBalayette.id(name)));
        //#else
        return b.build(PelleEtBalayette.MOD_ID + ":" + name);
        //#endif
    }

    /** Geste du bras, montré aussi au joueur lui-même. */
    public static void swing(LivingEntity entity, InteractionHand hand) {
        //#if mc26
        //$$ entity.swing(hand, entity.getItemInHand(hand).getInteractAnimation(), true);
        //#else
        entity.swing(hand, true);
        //#endif
    }

    /** Petit message au-dessus de la barre d'objets. */
    public static void overlay(Player player, Component message) {
        //#if mc26
        //$$ player.sendOverlayMessage(message);
        //#else
        player.displayClientMessage(message, true);
        //#endif
    }

    /** Vrai du côté qui décide du mouvement (le client du conducteur). */
    public static boolean pilots(Entity entity) {
        //#if mc26
        //$$ return entity.isLocalInstanceAuthoritative();
        //#else
        return entity.isControlledByLocalInstance();
        //#endif
    }

    /** Donne un succès du mod. */
    public static void award(Player player, String name) {
        if (!(player instanceof ServerPlayer sp)) return;
        net.minecraft.server.MinecraftServer server = sp.createCommandSourceStack().getServer();
        //#if mc1201
        //$$ var advancement = server.getAdvancements().getAdvancement(PelleEtBalayette.id(name));
        //#else
        var advancement = server.getAdvancements().get(PelleEtBalayette.id(name));
        //#endif
        if (advancement != null) sp.getAdvancements().award(advancement, "fait");
    }

    /** Copie modifiable de ce que contient la pelle (piles non vides). */
    public static List<ItemStack> contents(ItemStack pan) {
        List<ItemStack> out = new ArrayList<>();
        //#if mc1201
        //$$ CompoundTag tag = pan.getTag();
        //$$ if (tag != null) {
        //$$     ListTag list = tag.getList("Contenu", 10);
        //$$     for (int i = 0; i < list.size(); i++) {
        //$$         ItemStack stack = ItemStack.of(list.getCompound(i));
        //$$         if (!stack.isEmpty()) out.add(stack);
        //$$     }
        //$$ }
        //#else
        ItemContainerContents data = pan.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        //#if mc26
        //$$ data.nonEmptyItemCopyStream().forEach(out::add);
        //#else
        data.nonEmptyItemsCopy().forEach(out::add);
        //#endif
        //#endif
        return out;
    }

    public static void setContents(ItemStack pan, List<ItemStack> stacks) {
        //#if mc1201
        //$$ if (stacks.isEmpty()) {
        //$$     pan.removeTagKey("Contenu");
        //$$     return;
        //$$ }
        //$$ ListTag list = new ListTag();
        //$$ for (ItemStack stack : stacks) list.add(stack.save(new CompoundTag()));
        //$$ pan.getOrCreateTag().put("Contenu", list);
        //#else
        if (stacks.isEmpty()) pan.remove(DataComponents.CONTAINER);
        else pan.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(stacks));
        //#endif
    }

    public static boolean sameItem(ItemStack a, ItemStack b) {
        //#if mc1201
        //$$ return ItemStack.isSameItemSameTags(a, b);
        //#else
        return ItemStack.isSameItemSameComponents(a, b);
        //#endif
    }

    /** Détache et rend la laisse avant de faire disparaître l'animal. */
    public static void lacher(net.minecraft.world.entity.Mob mob) {
        if (!mob.isLeashed()) return;
        //#if mc26
        //$$ mob.dropLeash();
        //#else
        mob.dropLeash(true, true);
        //#endif
    }

    // ── Rangements des autres mods ──

    //#if neoforge
    //#if mc26
    //$$ /** Les tuyaux des autres mods peuvent remplir et vider la poubelle et la balayeuse. */
    //$$ public static void capacites(net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) {
    //$$     event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, PelleEtBalayette.POUBELLE_ENTITE.get(),
    //$$         (be, face) -> net.neoforged.neoforge.transfer.item.VanillaContainerWrapper.of(be));
    //$$     event.registerEntity(net.neoforged.neoforge.capabilities.Capabilities.Item.ENTITY_AUTOMATION, PelleEtBalayette.BALAYEUSE_TYPE.get(),
    //$$         (b, face) -> net.neoforged.neoforge.transfer.item.VanillaContainerWrapper.of(b.bac()));
    //$$ }
    //$$
    //$$ private static net.neoforged.neoforge.transfer.ResourceHandler<net.neoforged.neoforge.transfer.item.ItemResource> handler(net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.core.Direction face) {
    //$$     return level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, pos, face);
    //$$ }
    //#else
    //$$ /** Les tuyaux des autres mods peuvent remplir et vider la poubelle et la balayeuse. */
    //$$ public static void capacites(net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) {
    //$$     event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, PelleEtBalayette.POUBELLE_ENTITE.get(),
    //$$         (be, face) -> new net.neoforged.neoforge.items.wrapper.InvWrapper(be));
    //$$     event.registerEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.ENTITY_AUTOMATION, PelleEtBalayette.BALAYEUSE_TYPE.get(),
    //$$         (b, face) -> new net.neoforged.neoforge.items.wrapper.InvWrapper(b.bac()));
    //$$ }
    //$$
    //$$ private static net.neoforged.neoforge.items.IItemHandler handler(net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.core.Direction face) {
    //$$     return level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, pos, face);
    //$$ }
    //#endif
    //#endif

    /** Ce bloc expose-t-il un inventaire par l'interface commune du chargeur ? */
    public static boolean rangement(net.minecraft.world.level.Level level, BlockPos pos, BlockEntity be, net.minecraft.core.Direction face) {
        //#if neoforge
        //$$ return handler(level, pos, face) != null;
        //#else
        return be.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER, face).isPresent();
        //#endif
    }

    /** Range la pile par cette interface. Renvoie le nombre d'objets restants. */
    public static int ranger(net.minecraft.world.level.Level level, BlockPos pos, BlockEntity be, net.minecraft.core.Direction face, ItemStack stack) {
        //#if mc26
        //$$ var handler = handler(level, pos, face);
        //$$ if (handler == null) return stack.getCount();
        //$$ try (var transaction = net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()) {
        //$$     int n = net.neoforged.neoforge.transfer.ResourceHandlerUtil.insertStacking(handler, net.neoforged.neoforge.transfer.item.ItemResource.of(stack), stack.getCount(), transaction);
        //$$     transaction.commit();
        //$$     return stack.getCount() - n;
        //$$ }
        //#elif neoforge
        //$$ var handler = handler(level, pos, face);
        //$$ return handler == null ? stack.getCount() : net.neoforged.neoforge.items.ItemHandlerHelper.insertItemStacked(handler, stack, false).getCount();
        //#else
        var handler = be.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER, face).resolve();
        return handler.isEmpty() ? stack.getCount() : net.minecraftforge.items.ItemHandlerHelper.insertItemStacked(handler.get(), stack, false).getCount();
        //#endif
    }

    // ── Couleurs ──

    /** Couleur de cette teinture (0xRRGGBB), ou −1 si ce n'en est pas une. */
    public static int dye(ItemStack stack) {
        //#if mc26
        //$$ net.minecraft.world.item.DyeColor dye = stack.get(DataComponents.DYE);
        //$$ return dye == null ? -1 : dye.getTextureDiffuseColor() & 0xFFFFFF;
        //#else
        if (!(stack.getItem() instanceof net.minecraft.world.item.DyeItem dye)) return -1;
        //#if mc1201
        //$$ float[] c = dye.getDyeColor().getTextureDiffuseColors();
        //$$ return (int) (c[0] * 255) << 16 | (int) (c[1] * 255) << 8 | (int) (c[2] * 255);
        //#else
        return dye.getDyeColor().getTextureDiffuseColor() & 0xFFFFFF;
        //#endif
        //#endif
    }

    /** Couleur gardée par l'objet, ou −1. */
    public static int color(ItemStack stack) {
        //#if mc1201
        //$$ CompoundTag tag = stack.getTag();
        //$$ return tag != null && tag.contains("Couleur") ? tag.getInt("Couleur") : -1;
        //#else
        var color = stack.get(DataComponents.DYED_COLOR);
        return color == null ? -1 : color.rgb() & 0xFFFFFF;
        //#endif
    }

    public static void setColor(ItemStack stack, int rgb) {
        //#if mc1201
        //$$ stack.getOrCreateTag().putInt("Couleur", rgb);
        //#elif mc26
        //$$ stack.set(DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(rgb));
        //#else
        stack.set(DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(rgb, false));
        //#endif
    }

    /** Tire une trouvaille dans une table de butin du mod (vide si elle ne donne rien). */
    public static ItemStack loot(net.minecraft.server.level.ServerLevel level, String table) {
        var id = PelleEtBalayette.id(table);
        //#if mc1201
        //$$ var loot = level.getServer().getLootData().getLootTable(id);
        //#else
        var loot = level.getServer().reloadableRegistries().getLootTable(
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, id));
        //#endif
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
            .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.EMPTY);
        List<ItemStack> found = loot.getRandomItems(params);
        return found.isEmpty() ? ItemStack.EMPTY : found.get(0);
    }

    /** Nom donné à l'enclume, ou null. */
    public static Component customName(ItemStack stack) {
        //#if mc1201
        //$$ return stack.hasCustomHoverName() ? stack.getHoverName() : null;
        //#else
        return stack.get(DataComponents.CUSTOM_NAME);
        //#endif
    }

    public static void name(ItemStack stack, Component name) {
        //#if mc1201
        //$$ stack.setHoverName(name);
        //#else
        stack.set(DataComponents.CUSTOM_NAME, name);
        //#endif
    }

    //#if !mc26
    public static net.minecraft.nbt.CompoundTag saveStack(ItemStack stack, net.minecraft.world.level.Level level) {
        //#if mc1201
        //$$ return stack.save(new CompoundTag());
        //#else
        return (net.minecraft.nbt.CompoundTag) stack.save(level.registryAccess());
        //#endif
    }

    public static ItemStack loadStack(net.minecraft.nbt.CompoundTag tag, net.minecraft.world.level.Level level) {
        //#if mc1201
        //$$ return ItemStack.of(tag);
        //#else
        return ItemStack.parseOptional(level.registryAccess(), tag);
        //#endif
    }
    //#endif

    /** Vrai si l'objet au sol est réservé à un joueur, quel qu'il soit. */
    public static boolean reserved(ItemEntity entity) {
        //#if neoforge
        //$$ return entity.getTarget() != null;
        //#else
        return entity.saveWithoutId(new CompoundTag()).hasUUID("Owner");
        //#endif
    }

    /** Vrai si l'objet au sol est réservé à un autre joueur. */
    public static boolean reservedForOther(ItemEntity entity, Player player) {
        //#if neoforge
        //$$ return entity.getTarget() != null && !entity.getTarget().equals(player.getUUID());
        //#else
        // Forge n'expose pas le destinataire : on le lit dans les données sauvegardées.
        CompoundTag saved = entity.saveWithoutId(new CompoundTag());
        return saved.hasUUID("Owner") && !saved.getUUID("Owner").equals(player.getUUID());
        //#endif
    }

    public static boolean coolingDown(Player player, ItemStack stack) {
        //#if mc26
        //$$ return player.getCooldowns().isOnCooldown(stack);
        //#else
        return player.getCooldowns().isOnCooldown(stack.getItem());
        //#endif
    }

    public static void cooldown(Player player, ItemStack stack, int ticks) {
        //#if mc26
        //$$ player.getCooldowns().addCooldown(stack, ticks);
        //#else
        player.getCooldowns().addCooldown(stack.getItem(), ticks);
        //#endif
    }

    /** Use un point de durabilité. */
    public static void wear(ItemStack stack, Player player, InteractionHand hand) {
        //#if mc1201
        //$$ stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        //#elif mc26
        //$$ stack.hurtAndBreak(1, player, hand);
        //#else
        stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        //#endif
    }

    /** Signale au client que la vitesse de l'entité vient de changer. */
    public static void markMoved(Entity entity) {
        //#if mc26
        //$$ entity.needsSync = true;
        //#else
        entity.hasImpulse = true;
        entity.hurtMarked = true;
        //#endif
    }
}
