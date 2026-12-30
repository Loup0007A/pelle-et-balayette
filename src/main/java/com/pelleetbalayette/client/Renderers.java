package com.pelleetbalayette.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pelleetbalayette.bloc.PoubelleBlock;
import com.pelleetbalayette.bloc.PoubelleBlockEntity;
import com.pelleetbalayette.entite.BalayeuseEntity;
import com.pelleetbalayette.entite.MoutonEntity;
import com.pelleetbalayette.entite.RobotEntity;
import com.pelleetbalayette.mesh.Mesh;
import com.pelleetbalayette.mesh.Modeles;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
//#if mc26
//$$ import net.minecraft.client.renderer.SubmitNodeCollector;
//$$ import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
//$$ import net.minecraft.client.renderer.entity.state.EntityRenderState;
//$$ import net.minecraft.client.renderer.rendertype.RenderTypes;
//$$ import net.minecraft.client.renderer.state.level.CameraRenderState;
//#else
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
//#endif

import java.util.function.Consumer;

/** Dessin des engins, de la mascotte et du couvercle de la poubelle. */
public final class Renderers {

    private Renderers() {}

    /** Fige la pose d'un engin pour cette image ; le dessin se fait ensuite, à partir de ces seules valeurs. */
    static Consumer<Mesh.Toile> pose(Mob machine, float pt) {
        if (machine instanceof RobotEntity r) {
            float yaw = Mth.rotLerp(pt, r.yBodyRotO, r.yBodyRot);
            float brosse = Mth.lerp(pt, r.brosseAvant, r.brosse), tourelle = Mth.lerp(pt, r.tourelleAvant, r.tourelle);
            int etat = r.etat(), couleur = r.couleur() < 0 ? Modeles.ROBOT : r.couleur();
            // Voyant « plein » clignotant.
            int voyant = etat == RobotEntity.PLEIN && r.tickCount / 8 % 2 == 0 ? RobotEntity.ARRET : etat;
            return t -> Modeles.robot(t, Modeles.place(0, 0, 0, yaw), brosse, tourelle, voyant, couleur);
        }
        if (machine instanceof MoutonEntity m) {
            // Tout son corps est sa tête : il se tourne vers ce qu'il regarde.
            float yaw = Mth.rotLerp(pt, m.yHeadRotO, m.yHeadRot);
            float saut = m.saut(pt), elan = m.elan(pt), tasse = m.tasse(pt), yeux = m.yeux(pt);
            int argb = m.hurtTime > 0 ? 0xFFFF8A80 : -1, couleur = m.couleur() < 0 ? Modeles.MOUTON : m.couleur();
            return t -> Modeles.mouton(t, Modeles.place(0, 0, 0, yaw), saut, elan, tasse, yeux, argb, couleur);
        }
        BalayeuseEntity b = (BalayeuseEntity) machine;
        int couleur = b.couleur() < 0 ? Modeles.BALAYEUSE : b.couleur();
        float yaw = Mth.rotLerp(pt, b.yRotO, b.getYRot());
        float roue = Mth.lerp(pt, b.roueAvant, b.roue), brosse = Mth.lerp(pt, b.brosseAvant, b.brosse);
        float braquage = Mth.lerp(pt, b.braquageAvant, b.braquage), phare = Mth.lerp(pt, b.phareAvant, b.phare);
        float temps = b.tickCount + pt;
        float choc = Math.max(0, b.secousse - pt * 0.1f);
        // Ronron du moteur : un frémissement de moins d'un millimètre ; un coup fait tanguer la caisse.
        float saut = b.regime * 0.006f * Mth.sin(temps * 2.4f);
        float roulis = choc * 5f * Mth.sin(temps * 1.6f);
        return t -> Modeles.balayeuse(t, Modeles.place(0, saut, 0, yaw).rotateZ((float) Math.toRadians(roulis)), roue, brosse, braquage, phare, couleur);
    }

    static Consumer<Mesh.Toile> pose(PoubelleBlockEntity be, float pt) {
        float ouverture = be.couvercle(pt);
        float yaw = be.getBlockState().getValue(PoubelleBlock.FACING).toYRot();
        return t -> Modeles.couvercle(t, Modeles.place(0.5f, 0, 0.5f, yaw), ouverture);
    }

    //#if mc26
    //$$ public static final class EtatMachine extends EntityRenderState {
    //$$     Consumer<Mesh.Toile> pose = t -> {};
    //$$ }
    //$$
    //$$ public static final class EtatPoubelle extends BlockEntityRenderState {
    //$$     Consumer<Mesh.Toile> pose = t -> {};
    //$$ }
    //$$
    //$$ public static final class DeMachine<T extends Mob> extends EntityRenderer<T, EtatMachine> {
    //$$
    //$$     public DeMachine(EntityRendererProvider.Context context, float ombre) {
    //$$         super(context);
    //$$         shadowRadius = ombre;
    //$$     }
    //$$
    //$$     @Override
    //$$     public EtatMachine createRenderState() {
    //$$         return new EtatMachine();
    //$$     }
    //$$
    //$$     @Override
    //$$     public void extractRenderState(T machine, EtatMachine etat, float pt) {
    //$$         super.extractRenderState(machine, etat, pt);
    //$$         etat.pose = pose(machine, pt);
    //$$     }
    //$$
    //$$     @Override
    //$$     public void submit(EtatMachine etat, PoseStack stack, SubmitNodeCollector out, CameraRenderState camera) {
    //$$         super.submit(etat, stack, out, camera);
    //$$         Consumer<Mesh.Toile> pose = etat.pose;
    //$$         int light = etat.lightCoords;
    //$$         out.submitCustomGeometry(stack, RenderTypes.entityCutout(MeshDraw.PLANCHE), (p, vc) -> pose.accept(new MeshDraw(p, vc, light)));
    //$$     }
    //$$ }
    //$$
    //$$ public static final class DePoubelle implements BlockEntityRenderer<PoubelleBlockEntity, EtatPoubelle> {
    //$$
    //$$     @Override
    //$$     public EtatPoubelle createRenderState() {
    //$$         return new EtatPoubelle();
    //$$     }
    //$$
    //$$     @Override
    //$$     public void extractRenderState(PoubelleBlockEntity be, EtatPoubelle etat, float pt, net.minecraft.world.phys.Vec3 camera, net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay casse) {
    //$$         BlockEntityRenderer.super.extractRenderState(be, etat, pt, camera, casse);
    //$$         etat.pose = pose(be, pt);
    //$$     }
    //$$
    //$$     @Override
    //$$     public void submit(EtatPoubelle etat, PoseStack stack, SubmitNodeCollector out, CameraRenderState camera) {
    //$$         Consumer<Mesh.Toile> pose = etat.pose;
    //$$         int light = etat.lightCoords;
    //$$         out.submitCustomGeometry(stack, RenderTypes.entityCutout(MeshDraw.PLANCHE), (p, vc) -> pose.accept(new MeshDraw(p, vc, light)));
    //$$     }
    //$$ }
    //#else
    public static final class DeMachine<T extends Mob> extends EntityRenderer<T> {

        public DeMachine(EntityRendererProvider.Context context, float ombre) {
            super(context);
            shadowRadius = ombre;
        }

        @Override
        public void render(T machine, float yaw, float pt, PoseStack stack, MultiBufferSource buffers, int light) {
            pose(machine, pt).accept(new MeshDraw(stack.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(MeshDraw.PLANCHE)), light));
            super.render(machine, yaw, pt, stack, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(T machine) {
            return MeshDraw.PLANCHE;
        }
    }

    public static final class DePoubelle implements BlockEntityRenderer<PoubelleBlockEntity> {

        @Override
        public void render(PoubelleBlockEntity be, float pt, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
            pose(be, pt).accept(new MeshDraw(stack.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(MeshDraw.PLANCHE)), light));
        }
    }
    //#endif
}
