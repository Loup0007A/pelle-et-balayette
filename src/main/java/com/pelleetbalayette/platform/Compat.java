package com.pelleetbalayette.platform;

import com.pelleetbalayette.PelleEtBalayette;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.ItemContainerContents;
//#endif

import java.util.ArrayList;
import java.util.List;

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
