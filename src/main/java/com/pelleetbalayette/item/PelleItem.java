package com.pelleetbalayette.item;

import com.pelleetbalayette.PelleEtBalayette;
import com.pelleetbalayette.bloc.PoubelleBlockEntity;
import com.pelleetbalayette.platform.Compat;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
//#if !mc26
import net.minecraft.world.InteractionResultHolder;
//#endif

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * La pelle à poussière : elle garde jusqu'à {@value #CAPACITY} piles.
 * Clic droit : ramasser. Accroupi sur un coffre : vider dedans. Accroupi ailleurs : vider par terre.
 */
public class PelleItem extends Item {

    public static final int CAPACITY = 9;
    private static final double RADIUS = 1.8;

    public PelleItem(Properties properties) {
        super(properties);
    }

    //#if mc26
    //$$ @Override
    //$$ public InteractionResult use(Level level, Player player, InteractionHand hand) {
    //$$     return act(level, player, hand) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    //$$ }
    //#else
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack pan = player.getItemInHand(hand);
        return act(level, player, hand)
            ? InteractionResultHolder.sidedSuccess(pan, level.isClientSide())
            : InteractionResultHolder.pass(pan);
    }
    //#endif

    /** Clic dans le vide : ramasser devant soi, ou tout renverser si l'on est accroupi. */
    private boolean act(Level level, Player player, InteractionHand hand) {
        ItemStack pan = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) return dump(level, player, pan);
        if (!level.isClientSide()) {
            Vec3 center = player.position().add(Floor.forward(player.getYRot()).scale(1.8));
            scoopAt(level, player, pan, center);
        }
        return true;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        Level level = context.getLevel();
        ItemStack pan = context.getItemInHand();
        BlockPos pos = context.getClickedPos();

        if (player.isShiftKeyDown()) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof Container) {
                if (!level.isClientSide()) unload(context, player, pan, be);
                return InteractionResult.SUCCESS;
            }
            return dump(level, player, pan) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (!level.isClientSide()) scoopAt(level, player, pan, context.getClickLocation());
        return InteractionResult.SUCCESS;
    }

    private void scoopAt(Level level, Player player, ItemStack pan, Vec3 center) {
        if (player.isSpectator()) return;
        if (Floor.scoop(player, pan, Floor.around(level, center, RADIUS)) > 0) {
            play(level, player, PelleEtBalayette.SON_PELLE.get(), 1.0f);
        }
    }

    private boolean dump(Level level, Player player, ItemStack pan) {
        List<ItemStack> contents = Compat.contents(pan);
        if (contents.isEmpty()) return false;
        if (level.isClientSide()) return true;
        Vec3 forward = Floor.forward(player.getYRot());
        Vec3 at = player.position().add(forward.scale(1.2));
        // Nez contre un mur : on renverse à ses pieds plutôt que dans le mur.
        BlockPos devant = BlockPos.containing(at.x, at.y + 0.5, at.z);
        if (!level.getBlockState(devant).getCollisionShape(level, devant).isEmpty()) at = player.position();
        for (ItemStack stack : contents) {
            ItemEntity entity = new ItemEntity(level, at.x, at.y + 0.5, at.z, stack);
            entity.setDeltaMovement(forward.x * 0.08, 0.1, forward.z * 0.08);
            entity.setPickUpDelay(40);
            level.addFreshEntity(entity);
        }
        Compat.setContents(pan, new ArrayList<>());
        play(level, player, PelleEtBalayette.SON_VIDER.get(), 0.95f);
        return true;
    }

    private void unload(UseOnContext context, Player player, ItemStack pan, BlockEntity be) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        // Protection de l'apparition, mode aventure, coffre verrouillé : on respecte tout.
        if (player.isSpectator() || !player.mayUseItemAt(pos, context.getClickedFace(), pan)) return;
        //#if mc26
        //$$ if (!player.mayInteract((net.minecraft.server.level.ServerLevel) level, pos)) return;
        //#else
        if (!level.mayInteract(player, pos)) return;
        //#endif
        if (be instanceof BaseContainerBlockEntity locked && !locked.canOpen(player)) return;

        Container target = Conteneurs.a(level, pos);
        if (target == null) return;
        List<ItemStack> contents = Compat.contents(pan);
        if (Conteneurs.vider(contents, target)) {
            Compat.setContents(pan, contents);
            play(level, player, PelleEtBalayette.SON_VIDER.get(), 1.0f);
            Compat.swing(player, context.getHand());
            if (be instanceof PoubelleBlockEntity) Compat.award(player, "grand_menage");
        }
    }

    static void play(Level level, Player player, SoundEvent sound, float pitch) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 0.8f, pitch);
    }

    /** Le remplissage ne doit pas faire « replonger » la pelle dans la main. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean slotChanged) {
        return slotChanged || before.getItem() != after.getItem();
    }

    //#if forge
    @Override
    public void initializeClient(Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new com.pelleetbalayette.client.HandAnimations());
    }
    //#endif

    // ── Jauge de remplissage sous l'icône ──

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return !Compat.contents(stack).isEmpty();
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13f * Compat.contents(stack).size() / CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Compat.contents(stack).size() >= CAPACITY ? 0xE0503C : 0xE8B94A;
    }

    private void tooltip(ItemStack stack, Consumer<Component> out) {
        List<ItemStack> contents = Compat.contents(stack);
        out.accept(Component.translatable("item.pelle_et_balayette.pelle.fill", contents.size(), CAPACITY)
            .withStyle(ChatFormatting.GOLD));
        for (ItemStack held : contents) {
            out.accept(Component.literal(" " + held.getCount() + " × ").append(held.getHoverName())
                .withStyle(ChatFormatting.WHITE));
        }
        for (String key : new String[]{"scoop", "unload", "dump"}) {
            out.accept(Component.translatable("item.pelle_et_balayette.pelle." + key).withStyle(ChatFormatting.GRAY));
        }
    }

    //#if mc26
    //$$ @Override
    //$$ public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
    //$$     tooltip(stack, out);
    //$$ }
    //#elif mc1201
    //$$ @Override
    //$$ public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
    //$$     tooltip(stack, lines::add);
    //$$ }
    //#else
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        tooltip(stack, lines::add);
    }
    //#endif
}
