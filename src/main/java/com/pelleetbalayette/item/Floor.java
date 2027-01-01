package com.pelleetbalayette.item;

import com.pelleetbalayette.platform.Compat;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Les objets posés au sol. */
public final class Floor {

    private Floor() {}

    /** Direction horizontale du regard (même si le joueur regarde ses pieds). */
    public static Vec3 forward(float yRot) {
        double yaw = Math.toRadians(yRot);
        return new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
    }

    public static List<ItemEntity> around(Level level, Vec3 center, double radius) {
        AABB box = new AABB(center.x - radius, center.y - 1.5, center.z - radius,
            center.x + radius, center.y + 1.5, center.z + radius);
        return level.getEntitiesOfClass(ItemEntity.class, box,
            e -> e.isAlive() && !e.getItem().isEmpty()
                && (e.getX() - center.x) * (e.getX() - center.x) + (e.getZ() - center.z) * (e.getZ() - center.z) <= radius * radius);
    }

    /** Un objet tout juste lâché, caché par un mur, ou réservé à un autre joueur, reste par terre. */
    public static boolean prenable(ItemEntity entity, Player player, Entity depuis) {
        return entity.isAlive() && !entity.hasPickUpDelay() && visible(depuis, entity) && !Compat.reservedForOther(entity, player);
    }

    /** Rien de solide entre les deux, à hauteur des yeux ou au ras du sol (pour balayer sous une table). */
    public static boolean visible(Entity depuis, ItemEntity objet) {
        return libre(depuis, depuis.getEyePosition(), objet) || libre(depuis, depuis.position().add(0, 0.3, 0), objet);
    }

    private static boolean libre(Entity depuis, Vec3 oeil, ItemEntity objet) {
        return depuis.level().clip(new ClipContext(oeil, objet.position().add(0, 0.12, 0),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, depuis)).getType() == HitResult.Type.MISS;
    }

    /** Fait entrer l'objet au sol dans la liste. Renvoie le nombre d'objets pris. */
    public static int prendre(ItemEntity entity, List<ItemStack> contents, int capacite) {
        ItemStack rest = entity.getItem().copy();
        int moved = Conteneurs.ajouter(contents, rest, capacite);
        reste(entity, rest, moved);
        return moved;
    }

    static void reste(ItemEntity entity, ItemStack rest, int moved) {
        if (moved == 0) return;
        if (rest.isEmpty()) entity.discard();
        else entity.setItem(rest);
    }

    /** Ramasse dans la pelle. Renvoie le nombre d'objets pris. */
    static int scoop(Player player, ItemStack pan, List<ItemEntity> items) {
        List<ItemStack> contents = Compat.contents(pan);
        int taken = 0;
        for (ItemEntity entity : items) {
            if (prenable(entity, player, player)) taken += prendre(entity, contents, PelleItem.CAPACITY);
        }
        if (taken > 0) Compat.setContents(pan, contents);
        return taken;
    }
}
