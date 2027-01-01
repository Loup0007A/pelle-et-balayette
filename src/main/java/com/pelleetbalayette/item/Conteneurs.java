package com.pelleetbalayette.item;

import com.pelleetbalayette.bloc.PoubelleBlockEntity;
import com.pelleetbalayette.platform.Compat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Ranger des piles dans une liste (pelle, robot) ou dans un conteneur du monde (coffre, poubelle…). */
public final class Conteneurs {

    private Conteneurs() {}

    /** Le conteneur à cet endroit (coffre double compris), ou null. */
    private static Container a(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof Container simple)) return null;
        BlockState state = level.getBlockState(pos);
        // Renvoie null si le coffre est bloqué par un bloc ou un chat.
        if (state.getBlock() instanceof ChestBlock chest) return ChestBlock.getContainer(chest, state, level, pos, false);
        return simple;
    }

    /** Y a-t-il ici de quoi ranger (coffre, poubelle, rangement d'un autre mod) ? */
    public static boolean existe(Level level, BlockPos pos, Direction face) {
        BlockEntity be = level.getBlockEntity(pos);
        return be instanceof Container || be != null && Compat.rangement(level, pos, be, face);
    }

    /** Vide la liste dans ce qui se trouve là, par cette face ; ce qui ne rentre pas y reste. */
    public static boolean vider(List<ItemStack> contents, Level level, BlockPos pos, Direction face) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null) return false;
        if (be instanceof Container) {
            Container cible = a(level, pos);
            return cible != null && vider(contents, cible);
        }
        // Rangement d'un autre mod : on passe par l'interface commune du chargeur.
        boolean moved = false;
        for (ItemStack stack : contents) {
            int avant = stack.getCount();
            stack.setCount(Compat.ranger(level, pos, be, face, stack.copy()));
            moved |= stack.getCount() < avant;
        }
        contents.removeIf(ItemStack::isEmpty);
        return moved;
    }

    /** Vide la liste dans le conteneur ; ce qui ne rentre pas y reste. Renvoie vrai si quelque chose a bougé. */
    private static boolean vider(List<ItemStack> contents, Container target) {
        boolean moved = false;
        for (ItemStack stack : contents) moved |= poser(target, stack);
        contents.removeIf(ItemStack::isEmpty);
        if (moved) {
            target.setChanged();
            if (target instanceof PoubelleBlockEntity poubelle) poubelle.entrouvrir();
        }
        return moved;
    }

    /** D'abord compléter les piles existantes, puis les cases vides. */
    public static boolean poser(Container target, ItemStack stack) {
        int before = stack.getCount();
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < target.getContainerSize() && !stack.isEmpty(); i++) {
                if (!target.canPlaceItem(i, stack)) continue;
                ItemStack slot = target.getItem(i);
                int max = Math.min(stack.getMaxStackSize(), target.getMaxStackSize());
                if (pass == 0 && !slot.isEmpty() && Compat.sameItem(slot, stack)) {
                    int n = Math.max(0, Math.min(stack.getCount(), max - slot.getCount()));
                    slot.grow(n);
                    stack.shrink(n);
                } else if (pass == 1 && slot.isEmpty()) {
                    target.setItem(i, stack.split(max));
                }
            }
        }
        return stack.getCount() < before;
    }

    /** Range {@code stack} dans une liste de {@code capacite} piles au plus. Renvoie le nombre d'objets pris. */
    public static int ajouter(List<ItemStack> contents, ItemStack stack, int capacite) {
        // Ni pelle dans la pelle, ni boîte de Shulker.
        if (stack.getItem() instanceof PelleItem || !stack.getItem().canFitInsideContainerItems()) return 0;
        int before = stack.getCount();
        for (ItemStack held : contents) {
            if (stack.isEmpty()) break;
            if (!Compat.sameItem(held, stack)) continue;
            int n = Math.max(0, Math.min(stack.getCount(), held.getMaxStackSize() - held.getCount()));
            held.grow(n);
            stack.shrink(n);
        }
        while (!stack.isEmpty() && contents.size() < capacite) {
            contents.add(stack.split(stack.getMaxStackSize()));
        }
        return before - stack.getCount();
    }
}
