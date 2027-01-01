package com.pelleetbalayette.item;

import com.pelleetbalayette.platform.Compat;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
//#if !mc26
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.UseAnim;
//#endif

import java.util.List;
import java.util.function.Consumer;

/** Outil qu'on utilise en maintenant le clic droit : un geste toutes les {@link #RYTHME} ticks. */
public abstract class OutilMaintenu extends Item {

    /** Durée d'un aller-retour ; l'animation (client/HandAnimations) suit le même rythme. */
    public static final int RYTHME = 10;
    private static final int DUREE = 72000;

    protected OutilMaintenu(Properties properties) {
        super(properties);
    }

    /** Un geste, côté serveur. */
    protected abstract void geste(ServerLevel level, Player player, InteractionHand hand, ItemStack stack);

    /** Lignes de l'infobulle. */
    protected abstract List<Component> infobulle();

    //#if !mc26
    /** Enchantable comme un outil en fer : Solidité, Raccommodage. (En 26.x : Compat.outil.) */
    @Override
    public int getEnchantmentValue() {
        return Compat.ENCHANTABILITE;
    }
    //#endif

    private boolean commencer(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (Compat.coolingDown(player, stack)) return false;
        // Marteler le clic ne va pas plus vite que le maintenir.
        Compat.cooldown(player, stack, RYTHME - 2);
        player.startUsingItem(hand);
        if (level instanceof ServerLevel server) geste(server, player, hand, stack);
        return true;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        int ticks = DUREE - remaining;
        if (ticks > 0 && ticks % RYTHME == 0 && level instanceof ServerLevel server && entity instanceof Player player) {
            geste(server, player, player.getUsedItemHand(), stack);
        }
    }

    // Pas d'animation d'usage du jeu : HandAnimations (première personne) et PosesBras (vu de l'extérieur) font tout.

    //#if mc26
    //$$ @Override
    //$$ public InteractionResult use(Level level, Player player, InteractionHand hand) {
    //$$     return commencer(level, player, hand) ? InteractionResult.CONSUME : InteractionResult.PASS;
    //$$ }
    //$$
    //$$ @Override
    //$$ public net.minecraft.world.item.ItemUseAnimation getUseAnimation(ItemStack stack) {
    //$$     return net.minecraft.world.item.ItemUseAnimation.NONE;
    //$$ }
    //#else
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        return commencer(level, player, hand) ? InteractionResultHolder.consume(stack) : InteractionResultHolder.pass(stack);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }
    //#endif

    //#if mc1201
    //$$ @Override
    //$$ public int getUseDuration(ItemStack stack) {
    //$$     return DUREE;
    //$$ }
    //#else
    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return DUREE;
    }
    //#endif

    /** L'usure ou le remplissage ne doivent pas faire « replonger » l'objet dans la main. */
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

    private void lignes(Consumer<Component> out) {
        for (Component ligne : infobulle()) out.accept(ligne.copy().withStyle(ChatFormatting.GRAY));
    }

    //#if mc26
    //$$ @Override
    //$$ public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
    //$$     lignes(out);
    //$$ }
    //#elif mc1201
    //$$ @Override
    //$$ public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
    //$$     lignes(lines::add);
    //$$ }
    //#else
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lignes(lines::add);
    }
    //#endif
}
