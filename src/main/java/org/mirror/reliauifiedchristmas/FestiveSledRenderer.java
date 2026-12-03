package org.mirror.reliauifiedchristmas;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

final class FestiveSledRenderer extends EntityRenderer<FestiveSledEntity> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(ReliauifiedChristmas.MOD_ID, "festive_sled"), "main");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ReliauifiedChristmas.MOD_ID, "textures/entity/festive_sled.png");

    private final ModelPart sled;

    FestiveSledRenderer(EntityRendererProvider.Context context) {
        super(context);
        sled = context.bakeLayer(LAYER).getChild("sled");
        shadowRadius = 0.65F;
    }

    static LayerDefinition createLayer() {
        var mesh = new MeshDefinition();
        // Geometry and box UVs from sani_vanilla_snow.bbmodel.
        var cubes = CubeListBuilder.create()
                .texOffs(0, 17).addBox(-7, -2, -11, 2, 2, 19)
                .texOffs(0, 38).addBox(5, -2, -11, 2, 2, 19)
                .texOffs(42, 58).addBox(5, -4, -11, 2, 2, 2)
                .texOffs(50, 58).addBox(-7, -4, -11, 2, 2, 2)
                .texOffs(58, 58).addBox(-7, -4, -5, 2, 2, 2)
                .texOffs(0, 59).addBox(-7, -4, 4, 2, 2, 2)
                .texOffs(8, 59).addBox(5, -4, 4, 2, 2, 2)
                .texOffs(16, 59).addBox(5, -4, -5, 2, 2, 2)
                .texOffs(0, 0).addBox(-8, -6, -7, 16, 2, 15)
                .texOffs(42, 55).addBox(-7, -8, 6, 14, 2, 1)
                .texOffs(42, 29).addBox(6, -8, -5, 1, 2, 11)
                .texOffs(42, 42).addBox(-7, -8, -5, 1, 2, 11)
                .texOffs(42, 17).addBox(-5, -7, -6, 10, 1, 11);
        mesh.getRoot().addOrReplaceChild("sled", cubes, PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void render(FestiveSledEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        pose.scale(-1, -1, 1);
        sled.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(FestiveSledEntity entity) {
        return TEXTURE;
    }
}
