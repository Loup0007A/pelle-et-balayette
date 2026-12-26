package com.pelleetbalayette.item;

import com.pelleetbalayette.platform.Compat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Ce que la pelle et la balayette ont en commun : les objets posés au sol. */
final class Floor {

    private Floor() {}

    /** Direction horizontale du regard (même si le joueur regarde ses pieds). */
    static Vec3 forward(Player player) {
        double yaw = Math.toRadians(player.getYRot());
        return new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
    }

    static List<ItemEntity> around(Level level, Vec3 center, double radius) {
        AABB box = new AABB(center.x - radius, center.y - 1.5, center.z - radius,
            center.x + radius, center.y + 1.5, center.z + radius);
        return level.getEntitiesOfClass(ItemEntity.class, box,
            e -> e.isAlive() && !e.getItem().isEmpty()
                && (e.getX() - center.x) * (e.getX() - center.x) + (e.getZ() - center.z) * (e.getZ() - center.z) <= radius * radius);
    }

    /** Ramasse dans la pelle. Renvoie le nombre d'objets pris. */
    static int scoop(Player player, net.minecraft.world.item.ItemStack pan, List<ItemEntity> items) {
        List<net.minecraft.world.item.ItemStack> contents = Compat.contents(pan);
        int taken = 0;
        for (ItemEntity entity : items) {
            // Un objet tout juste lâché, ou réservé à un autre joueur, reste par terre.
            if (entity.hasPickUpDelay()) continue;
            if (Compat.reservedForOther(entity, player)) continue;
            net.minecraft.world.item.ItemStack rest = entity.getItem().copy();
            int moved = PelleItem.insert(contents, rest);
            if (moved == 0) continue;
            taken += moved;
            if (rest.isEmpty()) entity.discard();
            else entity.setItem(rest);
        }
        if (taken > 0) Compat.setContents(pan, contents);
        return taken;
    }
}
