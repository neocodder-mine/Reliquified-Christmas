package org.mirror.reliauifiedchristmas;

import com.mojang.blaze3d.vertex.PoseStack;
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

final class FestiveCandyRenderer extends EntityRenderer<FestiveCandyEntity> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(ReliauifiedChristmas.MOD_ID, "festive_candy"), "main");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ReliauifiedChristmas.MOD_ID, "textures/entity/festive_candy.png");

    private final ModelPart candy;

    FestiveCandyRenderer(EntityRendererProvider.Context context) {
        super(context);
        candy = context.bakeLayer(LAYER).getChild("bone");
    }

    static LayerDefinition createLayer() {
        var mesh = new MeshDefinition();
        var cubes = CubeListBuilder.create();
        for (var cube : FestiveCandyModel.CUBES) {
            cubes.texOffs(cube.u(), cube.v()).addBox(-cube.maxX(), -cube.maxY(), cube.minZ(),
                    cube.maxX() - cube.minX(), cube.maxY() - cube.minY(), cube.maxZ() - cube.minZ());
        }
        mesh.getRoot().addOrReplaceChild("bone", cubes, PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void render(FestiveCandyEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        pose.pushPose();
        pose.mulPose(FestiveCandyModel.pose(yaw, entity.animationTicks(partialTick)));
        pose.scale(-1, -1, 1);
        candy.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(FestiveCandyEntity entity) {
        return TEXTURE;
    }
}
