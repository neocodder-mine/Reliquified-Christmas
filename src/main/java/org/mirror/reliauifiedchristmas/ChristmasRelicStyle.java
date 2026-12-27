package org.mirror.reliauifiedchristmas;

import it.hurts.octostudios.octolib.util.OctoColor;
import it.hurts.sskirillss.relics.client.style.base.RelicStyle;
import it.hurts.sskirillss.relics.init.RelicsRelicStyles;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

import java.util.List;

@EventBusSubscriber(modid = ReliauifiedChristmas.MOD_ID, value = Dist.CLIENT)
final class ChristmasRelicStyle extends RelicStyle {
    private static final String PATH = "textures/gui/tooltip/frame/reliquified_christmas/";
    private static final ResourceLocation FRAME = ResourceLocation.fromNamespaceAndPath("relics", PATH + "frame.png");
    private static final ResourceLocation STAR = ResourceLocation.fromNamespaceAndPath("relics", PATH + "star.png");
    private static final OctoColor GOLD = new OctoColor(0xFFFFBE36);
    private static final OctoColor BRONZE = new OctoColor(0xFFAC5520);
    private static final OctoColor PINE = new OctoColor(0xF0091B20);
    private static final List<OctoColor> NAME = List.of(
            new OctoColor(0xFFFFF5B4), new OctoColor(0xFFFFE069), GOLD);

    @SubscribeEvent
    static void register(FMLCommonSetupEvent event) {
        // Relics caches the registered styles during client setup.
        for (var item : List.of(
                ReliauifiedChristmas.SNOW_GLOBE.get(),
                ReliauifiedChristmas.SANTA_SACK.get(),
                ReliauifiedChristmas.ELF_BOOTS.get(),
                ReliauifiedChristmas.GINGERBREAD_BELT.get(),
                ReliauifiedChristmas.NEW_YEAR_AMULET.get(),
                ReliauifiedChristmas.NEW_YEAR_HAT.get(),
                ReliauifiedChristmas.FESTIVE_CANDY.get(),
                ReliauifiedChristmas.FESTIVE_SLED.get())) {
            RelicsRelicStyles.register(item, ChristmasRelicStyle::new);
        }
    }

    @Override
    public ResourceLocation getTooltipFrameTexture(LivingEntity entity, ItemStack stack) {
        return FRAME;
    }

    @Override
    public ResourceLocation getTooltipStarTexture(LivingEntity entity, ItemStack stack) {
        return STAR;
    }

    @Override
    public OctoColor getTopTooltipBorderColor(LivingEntity entity, ItemStack stack) {
        return GOLD;
    }

    @Override
    public OctoColor getBottomTooltipBorderColor(LivingEntity entity, ItemStack stack) {
        return BRONZE;
    }

    @Override
    public OctoColor getTopTooltipBackgroundColor(LivingEntity entity, ItemStack stack) {
        return PINE;
    }

    @Override
    public OctoColor getBottomTooltipBackgroundColor(LivingEntity entity, ItemStack stack) {
        return PINE;
    }

    @Override
    public List<OctoColor> getItemNameColors(LivingEntity entity, ItemStack stack) {
        return NAME;
    }
}
