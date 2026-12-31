package org.mirror.reliauifiedchristmas;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

@EventBusSubscriber(modid = ReliauifiedChristmas.MOD_ID, value = Dist.CLIENT)
final class IcePrisonRenderer {
    @SubscribeEvent
    static void render(RenderLivingEvent.Post<?, ?> event) {
        var entity = event.getEntity();
        if (!Permafrost.encased(entity)) {
            return;
        }

        var pose = event.getPoseStack();
        float width = entity.getBbWidth() + 0.35F;
        pose.pushPose();
        pose.translate(-width / 2, -0.02, -width / 2);
        pose.scale(width, entity.getBbHeight() + 0.18F, width);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(Blocks.ICE.defaultBlockState(), pose,
                event.getMultiBufferSource(), event.getPackedLight(), OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
        pose.popPose();
    }
}
