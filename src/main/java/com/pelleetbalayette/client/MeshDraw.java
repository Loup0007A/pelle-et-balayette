package com.pelleetbalayette.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.pelleetbalayette.PelleEtBalayette;
import com.pelleetbalayette.mesh.Mesh;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Envoie un maillage à la carte graphique, dans une couche de rendu d'entité. */
public final class MeshDraw implements Mesh.Toile {

    public static final ResourceLocation PLANCHE = PelleEtBalayette.id("textures/entity/materiaux.png");

    private final PoseStack.Pose pose;
    private final VertexConsumer sortie;
    private final int light;
    private final Vector3f v = new Vector3f();

    public MeshDraw(PoseStack.Pose pose, VertexConsumer sortie, int light) {
        this.pose = pose;
        this.sortie = sortie;
        this.light = light;
    }

    @Override
    public void quad(Matrix4f m, Mesh.Quad q, int argb) {
        m.transformDirection(v.set(q.nx(), q.ny(), q.nz())).normalize();
        float nx = v.x, ny = v.y, nz = v.z;
        for (int i = 0; i < 4; i++) {
            m.transformPosition(v.set(q.p()[i * 3], q.p()[i * 3 + 1], q.p()[i * 3 + 2]));
            float u = q.uv()[i * 2], w = q.uv()[i * 2 + 1];
            //#if mc1201
            //$$ sortie.vertex(pose.pose(), v.x, v.y, v.z).color(argb >> 16 & 255, argb >> 8 & 255, argb & 255, 255).uv(u, w)
            //$$     .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.normal(), nx, ny, nz).endVertex();
            //#else
            sortie.addVertex(pose, v.x, v.y, v.z).setColor(argb | 0xFF000000).setUv(u, w)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
            //#endif
        }
    }
}
