package com.pelleetbalayette.client;

import com.pelleetbalayette.item.LisseuseItem;
import com.pelleetbalayette.item.OutilMaintenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.IArmPoseTransformer;
//#if neoforge
//$$ import net.neoforged.fml.common.asm.enumextension.EnumProxy;
//#endif
//#if mc26
//$$ import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
//#endif

/** Gestes vus de l'extérieur : bras tendu vers le sol qui balaie, ou deux mains sur le manche de la lisseuse. */
public final class PosesBras {

    private PosesBras() {}

    //#if neoforge
    //$$ // NeoForge : déclarées dans META-INF/enumextensions.json
    //#if mc26
    //$$ public static final EnumProxy<HumanoidModel.ArmPose> BALAYER = new EnumProxy<>(HumanoidModel.ArmPose.class, false, false, (IArmPoseTransformer) PosesBras::balayer);
    //$$ public static final EnumProxy<HumanoidModel.ArmPose> LISSER = new EnumProxy<>(HumanoidModel.ArmPose.class, true, true, (IArmPoseTransformer) PosesBras::lisser);
    //#else
    //$$ public static final EnumProxy<HumanoidModel.ArmPose> BALAYER = new EnumProxy<>(HumanoidModel.ArmPose.class, false, (IArmPoseTransformer) PosesBras::balayer);
    //$$ public static final EnumProxy<HumanoidModel.ArmPose> LISSER = new EnumProxy<>(HumanoidModel.ArmPose.class, true, (IArmPoseTransformer) PosesBras::lisser);
    //#endif
    //#else
    private static final HumanoidModel.ArmPose BALAYER = HumanoidModel.ArmPose.create("PELLE_ET_BALAYETTE_BALAYER", false, PosesBras::balayer);
    private static final HumanoidModel.ArmPose LISSER = HumanoidModel.ArmPose.create("PELLE_ET_BALAYETTE_LISSER", true, PosesBras::lisser);
    //#endif

    /** Pose de cet objet dans cette main, ou null pour celle du jeu. */
    public static HumanoidModel.ArmPose de(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        if (!(stack.getItem() instanceof OutilMaintenu) || !entity.isUsingItem() || entity.getUsedItemHand() != hand) return null;
        //#if neoforge
        //$$ return (stack.getItem() instanceof LisseuseItem ? LISSER : BALAYER).getValue();
        //#else
        return stack.getItem() instanceof LisseuseItem ? LISSER : BALAYER;
        //#endif
    }

    //#if mc26
    //$$ private static void balayer(HumanoidModel<?> model, HumanoidRenderState state, HumanoidArm arm) {
    //$$     balayer(model, state.ticksUsingItem(arm), arm);
    //$$ }
    //$$
    //$$ private static void lisser(HumanoidModel<?> model, HumanoidRenderState state, HumanoidArm arm) {
    //$$     lisser(model, state.ticksUsingItem(arm), arm);
    //$$ }
    //#else
    private static float ticks(LivingEntity entity) {
        //#if mc1201
        //$$ return entity.getTicksUsingItem() + Minecraft.getInstance().getFrameTime();
        //#else
        return entity.getTicksUsingItem() + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        //#endif
    }

    private static void balayer(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        balayer(model, ticks(entity), arm);
    }

    private static void lisser(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        lisser(model, ticks(entity), arm);
    }
    //#endif

    /** Même rythme que HandAnimations : coup de l'extérieur vers l'intérieur, retour brosse levée. */
    private static void balayer(HumanoidModel<?> model, float t, HumanoidArm arm) {
        int cote = arm == HumanoidArm.RIGHT ? 1 : -1;
        var bras = cote > 0 ? model.rightArm : model.leftArm;
        float a = t / OutilMaintenu.RYTHME * Mth.TWO_PI, k = Math.min(1, t / 4);
        bras.xRot = Mth.lerp(k, bras.xRot, -0.50f - 0.22f * Math.max(0, -Mth.sin(a)));
        bras.yRot = Mth.lerp(k, bras.yRot, cote * (-0.18f + 0.45f * Mth.cos(a)));
        bras.zRot = Mth.lerp(k, bras.zRot, cote * 0.05f);
    }

    private static void lisser(HumanoidModel<?> model, float t, HumanoidArm arm) {
        int cote = arm == HumanoidArm.RIGHT ? 1 : -1;
        var bras = cote > 0 ? model.rightArm : model.leftArm;
        var autre = cote > 0 ? model.leftArm : model.rightArm;
        float a = t / OutilMaintenu.RYTHME * Mth.TWO_PI, k = Math.min(1, t / 4);
        float avance = 0.16f * Mth.sin(a), cercle = 0.16f * Mth.cos(a);
        bras.xRot = Mth.lerp(k, bras.xRot, -0.62f - avance);
        bras.yRot = Mth.lerp(k, bras.yRot, cote * (-0.30f + cercle));
        autre.xRot = Mth.lerp(k, autre.xRot, -0.88f - avance);
        autre.yRot = Mth.lerp(k, autre.yRot, cote * (0.62f + cercle));
    }
}
