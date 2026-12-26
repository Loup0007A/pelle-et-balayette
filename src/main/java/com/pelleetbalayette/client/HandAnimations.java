package com.pelleetbalayette.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pelleetbalayette.item.LisseuseItem;
import com.pelleetbalayette.item.OutilMaintenu;
import com.pelleetbalayette.item.PelleItem;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Gestes à la première personne : va-et-vient de la balayette, cercles de la lisseuse, coup de pelle. */
public class HandAnimations implements IClientItemExtensions {

    /** Fondu entre repos et travail, par bras : on entre et on sort du geste sans à-coup. */
    private final float[] fondu = new float[2];
    private final float[] phase = new float[2];
    private final long[] vu = new long[2];

    //#if mc26
    //$$ @Override
    //$$ public boolean applyForgeHandTransform(PoseStack pose, net.minecraft.client.renderer.state.level.PlayerRenderState etat, HumanoidArm arm, ItemStack stack, float pt, float equip, float swing) {
    //$$     return Minecraft.getInstance().player != null && geste(pose, Minecraft.getInstance().player, arm, stack, pt, equip, swing);
    //$$ }
    //#else
    @Override
    public boolean applyForgeHandTransform(PoseStack pose, net.minecraft.client.player.LocalPlayer player, HumanoidArm arm, ItemStack stack, float pt, float equip, float swing) {
        return geste(pose, player, arm, stack, pt, equip, swing);
    }
    //#endif

    /** Vu de l'extérieur : le bras balaie ou lisse vraiment. */
    @Override
    public net.minecraft.client.model.HumanoidModel.ArmPose getArmPose(net.minecraft.world.entity.LivingEntity entity, InteractionHand hand, ItemStack stack) {
        return PosesBras.de(entity, hand, stack);
    }

    private boolean geste(PoseStack pose, Player player, HumanoidArm arm, ItemStack stack, float pt, float equip, float swing) {
        int cote = arm == HumanoidArm.RIGHT ? 1 : -1;
        int i = cote > 0 ? 0 : 1;
        InteractionHand hand = arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        boolean actif = stack.getItem() instanceof OutilMaintenu && player.isUsingItem() && player.getUsedItemHand() == hand;

        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - vu[i]) / 1.0e9f);
        vu[i] = now;
        fondu[i] += ((actif ? 1 : 0) - fondu[i]) * (1 - (float) Math.exp(-dt * 14));
        if (fondu[i] < 0.001f) fondu[i] = 0;
        if (actif) phase[i] = player.getTicksUsingItem() + pt;
        else phase[i] += dt * 20;
        float k = fondu[i];
        float a = phase[i] / OutilMaintenu.RYTHME * Mth.TWO_PI;

        pose.translate(cote * 0.56f, -0.52f - equip * 0.6f, -0.72f);

        if (stack.getItem() instanceof LisseuseItem) {
            // Petits cercles au sol, le manche suit.
            pose.translate(cote * k * (-0.26f + 0.10f * Mth.cos(a)), k * 0.03f, k * (-0.10f + 0.10f * Mth.sin(a)));
            pose.mulPose(Axis.ZP.rotationDegrees(cote * k * 7 * Mth.cos(a)));
            pose.mulPose(Axis.XP.rotationDegrees(k * 5 * Mth.sin(a)));
        } else if (stack.getItem() instanceof OutilMaintenu) {
            // Coup franc de l'extérieur vers l'intérieur, retour brosse levée.
            float x = Mth.cos(a), leve = Math.max(0, -Mth.sin(a));
            pose.translate(cote * k * (-0.30f + 0.26f * x), k * (-0.03f + 0.11f * leve), k * (-0.10f - 0.05f * Mth.sin(a)));
            pose.mulPose(Axis.YP.rotationDegrees(cote * k * (14 - 20 * x)));
            pose.mulPose(Axis.ZP.rotationDegrees(cote * k * (10 * x - 16 * leve)));
        }
        if (swing > 0 && !(stack.getItem() instanceof OutilMaintenu && k > 0.05f)) {
            float s = Mth.sin(swing * Mth.PI), s2 = Mth.sin(swing * Mth.TWO_PI);
            if (stack.getItem() instanceof PelleItem) {
                // La pelle plonge, racle vers l'avant, puis remonte le nez en l'air.
                pose.translate(cote * -0.18f * s, -0.12f * s2, -0.32f * s);
                pose.mulPose(Axis.XP.rotationDegrees(-22 * s2));
            } else {
                pose.translate(cote * -0.2f * s, 0.05f * s2, -0.2f * s);
                pose.mulPose(Axis.YP.rotationDegrees(cote * 25 * s));
                pose.mulPose(Axis.XP.rotationDegrees(-20 * s));
            }
        }
        return true;
    }
}
