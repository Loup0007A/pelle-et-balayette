package com.pelleetbalayette.item;

import com.pelleetbalayette.platform.Compat;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
//#if !mc26
import net.minecraft.world.InteractionResultHolder;
//#endif

import java.util.List;
import java.util.function.Consumer;

/** La balayette : un coup, et les objets éparpillés devant soi filent en un petit tas. */
public class BalayetteItem extends Item {

    /** Portée du coup de balayette. */
    public static final double REACH = 5.0;
    /** Distance du tas devant le joueur : hors de portée du ramassage automatique. */
    public static final double PILE_DISTANCE = 2.2;

    public BalayetteItem(Properties properties) {
        super(properties);
    }

    //#if mc26
    //$$ @Override
    //$$ public InteractionResult use(Level level, Player player, InteractionHand hand) {
    //$$     sweep(level, player, hand);
    //$$     return InteractionResult.SUCCESS;
    //$$ }
    //#else
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        sweep(level, player, hand);
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }
    //#endif

    private void sweep(Level level, Player player, InteractionHand hand) {
        ItemStack brush = player.getItemInHand(hand);
        if (Compat.coolingDown(player, brush)) return;
        Compat.cooldown(player, brush, 10);
        if (!(level instanceof ServerLevel server)) return;

        Vec3 forward = Floor.forward(player);
        Vec3 pile = player.position().add(forward.scale(PILE_DISTANCE));
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND
            ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);

        List<ItemEntity> swept = Floor.around(level, player.position(), REACH);
        swept.removeIf(e -> {
            Vec3 to = new Vec3(e.getX() - player.getX(), 0, e.getZ() - player.getZ());
            return to.lengthSqr() > 1.0e-4 && to.normalize().dot(forward) < 0.5;
        });

        int touched = swept.size();
        // Pelle dans l'autre main : on balaie directement dedans.
        if (other.getItem() instanceof PelleItem) {
            Floor.scoop(player, other, swept);
            swept.removeIf(e -> !e.isAlive());
        }
        for (ItemEntity item : swept) {
            Vec3 delta = new Vec3(pile.x - item.getX(), 0, pile.z - item.getZ()).scale(0.12);
            if (delta.length() > 0.6) delta = delta.normalize().scale(0.6);
            item.setDeltaMovement(delta.x, 0.16, delta.z);
            Compat.markMoved(item);
        }

        Vec3 side = new Vec3(-forward.z, 0, forward.x);
        for (int i = -3; i <= 3; i++) {
            Vec3 at = player.position().add(forward.scale(2.4 - Math.abs(i) * 0.15)).add(side.scale(i * 0.35));
            server.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.1, at.z, 1, 0.05, 0.02, 0.05, 0.01);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            SoundEvents.BRUSH_GENERIC, SoundSource.PLAYERS, 1.0f, 1.1f);
        // La balayette ne s'use que lorsqu'elle pousse vraiment quelque chose.
        if (touched > 0) Compat.wear(brush, player, hand);
    }

    private void tooltip(Consumer<Component> out) {
        out.accept(Component.translatable("item.pelle_et_balayette.balayette.usage").withStyle(net.minecraft.ChatFormatting.GRAY));
        out.accept(Component.translatable("item.pelle_et_balayette.balayette.duo").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
    }

    //#if mc26
    //$$ @Override
    //$$ public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
    //$$     tooltip(out);
    //$$ }
    //#elif mc1201
    //$$ @Override
    //$$ public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
    //$$     tooltip(lines::add);
    //$$ }
    //#else
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        tooltip(lines::add);
    }
    //#endif
}
