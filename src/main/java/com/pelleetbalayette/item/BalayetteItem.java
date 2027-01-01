package com.pelleetbalayette.item;

import com.pelleetbalayette.PelleEtBalayette;
import com.pelleetbalayette.entite.MoutonEntity;
import com.pelleetbalayette.platform.Compat;
import com.pelleetbalayette.sol.Sol;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** La balayette : à chaque coup, les objets devant soi filent vers un petit tas, et le sol rend parfois sa poussière. */
public class BalayetteItem extends OutilMaintenu {

    /** Portée du coup de balayette. */
    public static final double REACH = 5.0;
    /** Distance du tas devant le joueur : hors de portée du ramassage automatique. */
    public static final double PILE_DISTANCE = 2.2;

    public BalayetteItem(Properties properties) {
        super(properties);
    }

    @Override
    protected List<Component> infobulle() {
        return List.of(Component.translatable("item.pelle_et_balayette.balayette.usage"), Component.translatable("item.pelle_et_balayette.balayette.duo"));
    }

    //#if !mc26
    @Override
    public boolean isValidRepairItem(ItemStack outil, ItemStack materiau) {
        return materiau.is(net.minecraft.world.item.Items.WHEAT);
    }
    //#endif

    @Override
    protected void geste(ServerLevel level, Player player, InteractionHand hand, ItemStack brush) {
        if (player.isSpectator()) return;
        Vec3 forward = Floor.forward(player.getYRot());
        Vec3 pile = player.position().add(forward.scale(PILE_DISTANCE));
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND
            ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        boolean duo = other.getItem() instanceof PelleItem;

        List<ItemEntity> swept = Floor.around(level, player.position(), REACH);
        swept.removeIf(e -> {
            Vec3 to = new Vec3(e.getX() - player.getX(), 0, e.getZ() - player.getZ());
            return to.lengthSqr() > 1.0e-4 && to.normalize().dot(forward) < 0.5 || !Floor.visible(player, e);
        });
        int touched = swept.size();

        // Pelle dans l'autre main : on balaie directement dedans.
        if (duo) {
            if (Floor.scoop(player, other, swept) > 0) PelleItem.play(level, player, PelleEtBalayette.SON_PELLE.get(), 1.05f);
            swept.removeIf(e -> !e.isAlive());
        }
        for (ItemEntity item : swept) {
            Vec3 delta = new Vec3(pile.x - item.getX(), 0, pile.z - item.getZ());
            // Déjà dans le tas : on le laisse tranquille, sinon il sautillerait à chaque coup.
            if (delta.lengthSqr() < 0.09) continue;
            delta = delta.scale(0.12);
            if (delta.length() > 0.6) delta = delta.normalize().scale(0.6);
            item.setDeltaMovement(delta.x, 0.16, delta.z);
            Compat.markMoved(item);
        }

        // Le sol balayé : bruit, miettes et peut-être un mouton de poussière.
        Vec3 side = new Vec3(-forward.z, 0, forward.x);
        Vec3 at = player.position().add(forward.scale(1.5)).add(side.scale((level.getRandom().nextFloat() - 0.5) * 1.6));
        Sol sol = Sol.sous(level, at);
        boolean dust = false;
        if (sol != null) {
            sol.bruit(level, at, 0.9f);
            for (int i = -1; i <= 1; i++) sol.miettes(level, player.position().add(forward.scale(1.6)).add(side.scale(i * 0.5)), 3);
            dust = sol.poussiere(level, 1f);
            Vec3 surface = new Vec3(at.x, sol.pos().getY() + 1.1, at.z);
            ItemStack pan = duo ? other : ItemStack.EMPTY;
            if (dust && !MoutonEntity.peutEtre(level, surface)) {
                level.sendParticles(ParticleTypes.POOF, surface.x, surface.y, surface.z, 2, 0.1, 0.05, 0.15, 0.01);
                sortir(level, new ItemStack(PelleEtBalayette.POUSSIERE.get()), surface, pile, pan);
            }
            ItemStack found = sol.trouvaille(level, surface, 1f);
            if (!found.isEmpty()) {
                dust = true;
                sortir(level, found, surface, pile, pan);
                Compat.award(player, "trouvaille");
            }
        }

        // La balayette ne s'use que lorsqu'elle sert vraiment.
        if (touched > 0 || dust) {
            Compat.wear(brush, player, hand);
            Compat.award(player, "coup_de_balai");
        }
    }

    /** Ce qui sort du sol : dans la pelle s'il y en a une, sinon vers le tas. */
    private static void sortir(ServerLevel level, ItemStack dust, Vec3 at, Vec3 pile, ItemStack pan) {
        if (!pan.isEmpty()) {
            List<ItemStack> contents = Compat.contents(pan);
            if (Conteneurs.ajouter(contents, dust, PelleItem.CAPACITY) > 0) Compat.setContents(pan, contents);
            if (dust.isEmpty()) return;
        }
        ItemEntity entity = new ItemEntity(level, at.x, at.y, at.z, dust);
        entity.setDeltaMovement((pile.x - at.x) * 0.12, 0.14, (pile.z - at.z) * 0.12);
        entity.setPickUpDelay(10);
        level.addFreshEntity(entity);
    }
}
