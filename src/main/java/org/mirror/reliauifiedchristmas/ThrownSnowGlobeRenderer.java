package org.mirror.reliauifiedchristmas;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ModelEvent;

@EventBusSubscriber(modid = ReliauifiedChristmas.MOD_ID, value = Dist.CLIENT)
final class ThrownSnowGlobeRenderer extends EntityRenderer<ThrownSnowGlobe> {
    private static final ModelResourceLocation MODEL = ModelResourceLocation.standalone(
            ResourceLocation.fromNamespaceAndPath(ReliauifiedChristmas.MOD_ID, "item/snow_globe_hand"));
    private static final ResourceLocation COOLDOWN_PROPERTY =
            ResourceLocation.fromNamespaceAndPath(ReliauifiedChristmas.MOD_ID, "snow_globe_cooldown");
    private static final float SCALE = 0.28F;

    private final ItemRenderer itemRenderer;

    ThrownSnowGlobeRenderer(EntityRendererProvider.Context context) {
        super(context);
        itemRenderer = context.getItemRenderer();
    }

    @SubscribeEvent
    public static void registerModel(ModelEvent.RegisterAdditional event) {
        event.register(MODEL);
    }

    @SubscribeEvent
    public static void registerItemProperty(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ReliauifiedChristmas.SNOW_GLOBE.get(), COOLDOWN_PROPERTY,
                (stack, level, entity, seed) -> entity instanceof Player player && isRecharging(player) ? 1F : 0F));
    }

    private static boolean isRecharging(Player player) {
        if (player.isLocalPlayer()) {
            return player.getCooldowns().isOnCooldown(ReliauifiedChristmas.SNOW_GLOBE.get());
        }
        Long cooldownEnd = player.getExistingDataOrNull(ReliauifiedChristmas.SNOW_GLOBE_COOLDOWN_END.get());
        return cooldownEnd != null && player.level().getGameTime() < cooldownEnd;
    }

    @Override
    public void render(ThrownSnowGlobe entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        pose.pushPose();
        pose.translate(0, entity.getBbHeight() * 0.5F, 0);
        pose.mulPose(Axis.YP.rotationDegrees(180F - yaw));
        pose.scale(SCALE, SCALE, SCALE);
        var model = Minecraft.getInstance().getModelManager().getModel(MODEL);
        itemRenderer.render(entity.getItem(), ItemDisplayContext.NONE, false, pose, buffers, packedLight,
                OverlayTexture.NO_OVERLAY, model);
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(ThrownSnowGlobe entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
