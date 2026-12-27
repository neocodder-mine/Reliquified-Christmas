package org.mirror.reliauifiedchristmas;

import com.mojang.blaze3d.vertex.PoseStack;
import it.hurts.sskirillss.relics.api.relics.IRelicItem;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.renderable.BakedModelRenderable;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

import java.util.function.Supplier;

@EventBusSubscriber(modid = ReliauifiedChristmas.MOD_ID, value = Dist.CLIENT)
enum ChristmasCurioRenderer implements ICurioRenderer {
    AMULET(ReliauifiedChristmas.NEW_YEAR_AMULET, "new_year_amulet"),
    BELT(ReliauifiedChristmas.GINGERBREAD_BELT, "gingerbread_belt"),
    SACK(ReliauifiedChristmas.SANTA_SACK, "santa_sack"),
    BOOTS(ReliauifiedChristmas.ELF_BOOTS, "elf_boots"),
    HAT(ReliauifiedChristmas.NEW_YEAR_HAT, "new_year_hat");

    private final Supplier<? extends Item> item;
    private final ModelResourceLocation model;
    private final ModelResourceLocation flawlessModel;
    private final BakedModelRenderable.Context modelContext = new BakedModelRenderable.Context(ModelData.EMPTY);

    ChristmasCurioRenderer(Supplier<? extends Item> item, String id) {
        this.item = item;
        this.model = model(id);
        this.flawlessModel = model(id + "_flawless");
    }

    private static ModelResourceLocation model(String id) {
        return ModelResourceLocation.standalone(
                ResourceLocation.fromNamespaceAndPath(ReliauifiedChristmas.MOD_ID, "curio/" + id));
    }

    @SubscribeEvent
    public static void registerModels(ModelEvent.RegisterAdditional event) {
        for (var renderer : values()) {
            event.register(renderer.model);
            event.register(renderer.flawlessModel);
        }
    }

    @SubscribeEvent
    public static void registerRenderers(FMLClientSetupEvent event) {
        for (var renderer : values()) {
            CuriosRendererRegistry.register(renderer.item.get(), () -> renderer);
        }
    }

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(
            ItemStack stack, SlotContext slot, PoseStack pose, RenderLayerParent<T, M> parent,
            MultiBufferSource buffers, int light, float limbSwing, float limbSwingAmount, float partialTick,
            float ageInTicks, float headYaw, float headPitch) {
        if (!(parent.getModel() instanceof HumanoidModel<?> humanoid)) {
            return;
        }

        var wearer = slot.entity();
        boolean flawless = stack.getItem() instanceof IRelicItem relic
                && relic.getRelicData(wearer, stack).isVisuallyFlawless();
        var mesh = BakedModelRenderable.of(flawless ? flawlessModel : model);
        switch (this) {
            case AMULET, BELT, SACK -> {
                float offset = 0;
                if (wearer.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof ArmorItem) {
                    if (this == AMULET) offset = -1F / 16F;
                    if (this == SACK) offset = 1F / 16F;
                }
                renderPart(humanoid.body, mesh, pose, buffers, light, partialTick, offset);
            }
            case BOOTS -> {
                renderPart(humanoid.leftLeg, mesh, pose, buffers, light, partialTick, 0);
                renderPart(humanoid.rightLeg, mesh, pose, buffers, light, partialTick, 0);
            }
            case HAT -> renderPart(humanoid.head, mesh, pose, buffers, light, partialTick, 0);
        }
    }

    private void renderPart(ModelPart part, BakedModelRenderable mesh, PoseStack pose,
                            MultiBufferSource buffers, int light, float partialTick, float offset) {
        pose.pushPose();
        part.translateAndRotate(pose);
        pose.translate(0, 0, offset);
        mesh.render(pose, buffers, RenderType::entityCutout, light, OverlayTexture.NO_OVERLAY, partialTick, modelContext);
        pose.popPose();
    }
}
