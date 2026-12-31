package org.mirror.reliauifiedchristmas;

import com.mojang.serialization.Codec;
import it.hurts.sskirillss.relics.api.scaling_models.ScalingModel;
import it.hurts.sskirillss.relics.init.RelicsRegistries;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.LootEntry;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.LootTemplate;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.misc.LootEntries;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

@Mod(ReliauifiedChristmas.MOD_ID)
public final class ReliauifiedChristmas {
    public static final String MOD_ID = "reliauified_christmas";

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MOD_ID);
    static final Supplier<DataComponentType<Integer>> NICE_LIST_COUNT = DATA_COMPONENTS.registerComponentType(
            "nice_list_count", builder -> builder.persistent(Codec.intRange(0, 4)).networkSynchronized(ByteBufCodecs.VAR_INT));
    static final Supplier<DataComponentType<SledSnowCharge>> SLED_SNOW_CHARGE = DATA_COMPONENTS.registerComponentType(
            "sled_snow_charge", builder -> builder.persistent(SledSnowCharge.CODEC));
    static final Supplier<DataComponentType<GingerbreadBeltState>> GINGERBREAD_BELT_STATE = DATA_COMPONENTS.registerComponentType(
            "gingerbread_belt_state", builder -> builder.persistent(GingerbreadBeltState.CODEC));
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, MOD_ID);
    static final Supplier<AttachmentType<Map<UUID, Long>>> CANDY_HIT_TIMES = ATTACHMENTS.register(
            "candy_hit_times", () -> AttachmentType.<Map<UUID, Long>>builder(() -> new HashMap<>()).build());
    static final Supplier<AttachmentType<Long>> SNOW_GLOBE_COOLDOWN_END = ATTACHMENTS.register(
            "snow_globe_cooldown_end", () -> AttachmentType.builder(() -> 0L).sync(ByteBufCodecs.VAR_LONG).build());
    static final Supplier<AttachmentType<NewYearHatItem.Feast>> FEAST = ATTACHMENTS.register(
            "festive_feast", () -> AttachmentType.builder(() -> new NewYearHatItem.Feast(ItemStack.EMPTY, 0)).build());
    static final Supplier<AttachmentType<Permafrost>> FROST = ATTACHMENTS.register(
            "permafrost", () -> AttachmentType.builder(Permafrost::new).build());
    static final Supplier<AttachmentType<Long>> ICE_UNTIL = ATTACHMENTS.register(
            "ice_until", () -> AttachmentType.builder(() -> 0L).sync(ByteBufCodecs.VAR_LONG).build());
    static final Supplier<AttachmentType<GingerbreadBeltItem.AppliedShield>> GINGERBREAD_SHIELD = ATTACHMENTS.register(
            "gingerbread_shield", () -> AttachmentType.builder(() -> GingerbreadBeltItem.AppliedShield.EMPTY)
                    .serialize(GingerbreadBeltItem.AppliedShield.CODEC, shield -> shield.points() > 0).build());
    private static final DeferredRegister<ScalingModel> SCALING_MODELS =
            DeferredRegister.create(RelicsRegistries.SCALING_MODEL_REGISTRY, MOD_ID);

    static final Supplier<SnowGlobeItem> SNOW_GLOBE = ITEMS.register("snow_globe", SnowGlobeItem::new);
    static final Supplier<SantaSackItem> SANTA_SACK = ITEMS.register("santa_sack", SantaSackItem::new);
    static final Supplier<ElfBootsItem> ELF_BOOTS = ITEMS.register("elf_boots", ElfBootsItem::new);
    static final Supplier<GingerbreadBeltItem> GINGERBREAD_BELT = ITEMS.register("gingerbread_belt", GingerbreadBeltItem::new);
    static final Supplier<NewYearAmuletItem> NEW_YEAR_AMULET = ITEMS.register("new_year_amulet", NewYearAmuletItem::new);
    static final Supplier<NewYearHatItem> NEW_YEAR_HAT = ITEMS.register("new_year_hat", NewYearHatItem::new);
    static final Supplier<FestiveCandyItem> FESTIVE_CANDY = ITEMS.register("festive_candy", FestiveCandyItem::new);
    static final Supplier<FestiveSledItem> FESTIVE_SLED = ITEMS.register("festive_sled", FestiveSledItem::new);
    static final Supplier<ScalingModel> SNOW_GLOBE_DAMAGE =
            SCALING_MODELS.register("snow_globe_damage", () -> new SnowGlobeCurve(0.137805));
    static final Supplier<ScalingModel> SNOW_GLOBE_DURATION =
            SCALING_MODELS.register("snow_globe_duration", () -> new SnowGlobeCurve(0.146927));

    static final Supplier<EntityType<ThrownSnowGlobe>> THROWN_SNOW_GLOBE = ENTITIES.register("thrown_snow_globe",
            () -> EntityType.Builder.<ThrownSnowGlobe>of(ThrownSnowGlobe::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(4).noSummon()
                    .build(MOD_ID + ":thrown_snow_globe"));

    static final Supplier<EntityType<SnowCloud>> SNOW_CLOUD = ENTITIES.register("snow_cloud",
            () -> EntityType.Builder.<SnowCloud>of(SnowCloud::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(4).noSummon()
                    .build(MOD_ID + ":snow_cloud"));

    static final Supplier<EntityType<FestiveSledEntity>> FESTIVE_SLED_ENTITY = ENTITIES.register("festive_sled",
            () -> EntityType.Builder.<FestiveSledEntity>of(FestiveSledEntity::new, MobCategory.MISC)
                    .sized(1.375F, 0.5F).clientTrackingRange(10).noSummon()
                    .build(MOD_ID + ":festive_sled"));

    static final Supplier<EntityType<FestiveCandyEntity>> FESTIVE_CANDY_ENTITY = ENTITIES.register("festive_candy",
            () -> EntityType.Builder.<FestiveCandyEntity>of(FestiveCandyEntity::new, MobCategory.MISC)
                    .sized(5.5F, 5.5F).clientTrackingRange(10).fireImmune().noSummon()
                    .build(MOD_ID + ":festive_candy"));

    static LootTemplate chestLoot() {
        var wildcard = LootEntries.WILDCARD;
        var frost = LootEntries.FROST;
        String nonSnowyBiome = "(?!(?:" + String.join("|", frost.getBiomes()) + ")$).*";
        var regular = LootEntry.builder()
                .dimensions(wildcard.getDimensions())
                .tables(wildcard.getTables())
                .biome(nonSnowyBiome)
                .weight(wildcard.getWeight())
                .build();
        return LootTemplate.builder().entry(regular, frost).build();
    }

    public ReliauifiedChristmas(IEventBus modBus) {
        ITEMS.register(modBus);
        DATA_COMPONENTS.register(modBus);
        modBus.addListener(SledControlInput::register);
        modBus.addListener(SantaGifts::registerWeights);
        ENTITIES.register(modBus);
        ATTACHMENTS.register(modBus);
        SCALING_MODELS.register(modBus);
    }

    @EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
    public static final class ClientRenderers {
        @SubscribeEvent
        public static void register(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(THROWN_SNOW_GLOBE.get(), ThrownSnowGlobeRenderer::new);
            event.registerEntityRenderer(SNOW_CLOUD.get(), NoopRenderer::new);
            event.registerEntityRenderer(FESTIVE_SLED_ENTITY.get(), FestiveSledRenderer::new);
            event.registerEntityRenderer(FESTIVE_CANDY_ENTITY.get(), FestiveCandyRenderer::new);
        }

        @SubscribeEvent
        public static void registerHud(RegisterGuiLayersEvent event) {
            SledBoostHud.register(event);
        }

        @SubscribeEvent
        public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(FestiveSledRenderer.LAYER, FestiveSledRenderer::createLayer);
            event.registerLayerDefinition(FestiveCandyRenderer.LAYER, FestiveCandyRenderer::createLayer);
        }
    }
}
