package org.mirror.reliauifiedchristmas;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.random.SimpleWeightedRandomList;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

enum SantaGifts {
    COMMON("common"), UNCOMMON("uncommon"), RARE("rare"), SPECIAL("special");

    private static final ResourceLocation RANDOM_ITEM = id("random_item");
    private static final TagKey<EntityType<?>> MOBS = TagKey.create(Registries.ENTITY_TYPE, id("sack_mobs"));
    private static final DataMapType<EntityType<?>, Integer> WEIGHTS =
            DataMapType.builder(id("sack_weights"), Registries.ENTITY_TYPE, Codec.intRange(0, 10000)).build();

    private final ResourceKey<LootTable> table;

    SantaGifts(String name) {
        table = ResourceKey.create(Registries.LOOT_TABLE, id("gifts/" + name));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ReliauifiedChristmas.MOD_ID, path);
    }

    static void registerWeights(RegisterDataMapTypesEvent event) {
        event.register(WEIGHTS);
    }

    ItemStack roll(ServerPlayer player) {
        var level = player.serverLevel();
        var loot = level.getServer().reloadableRegistries().getLootTable(table);
        var params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, player.position())
                .withParameter(LootContextParams.THIS_ENTITY, player)
                .withDynamicDrop(RANDOM_ITEM, output -> {
                    // The common tier deliberately includes all registered items, including modded ones.
                    Item item;
                    do {
                        item = BuiltInRegistries.ITEM.getRandom(player.getRandom()).orElseThrow().value();
                    } while (item == Items.AIR);
                    output.accept(new ItemStack(item));
                })
                .create(LootContextParamSets.CHEST);
        var drops = loot.getRandomItems(params);
        return drops.isEmpty() ? ItemStack.EMPTY : drops.get(0);
    }

    static boolean spawnMob(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }

        var choices = SimpleWeightedRandomList.<EntityType<?>>builder();
        for (var holder : BuiltInRegistries.ENTITY_TYPE.getTagOrEmpty(MOBS)) {
            var type = holder.value();
            if (type.getCategory() != MobCategory.MONSTER || !type.canSummon() || !type.isEnabled(level.enabledFeatures())
                    || type == EntityType.CREEPER || holder.is(Tags.EntityTypes.BOSSES)) {
                continue;
            }
            Integer weight = holder.getData(WEIGHTS);
            if (weight == null || weight > 0) {
                choices.add(type, weight == null ? 1 : weight);
            }
        }

        var random = player.getRandom();
        var type = choices.build().getRandomValue(random).orElse(null);
        if (type == null || !(type.create(level) instanceof Mob mob)) {
            return false;
        }

        var origin = player.blockPosition();
        for (var pos : BlockPos.randomBetweenClosed(random, 48, origin.getX() - 6, origin.getY() - 2, origin.getZ() - 6,
                origin.getX() + 6, origin.getY() + 2, origin.getZ() + 6)) {
            double distance = player.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            if (distance < 9 || distance > 36 || !level.isInWorldBounds(pos) || !level.hasChunkAt(pos)) {
                continue;
            }
            var below = pos.below();
            if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                continue;
            }
            mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360, 0);
            var box = mob.getBoundingBox();
            if (!level.getWorldBorder().isWithinBounds(box) || !level.noCollision(mob) || level.containsAnyLiquid(box)
                    || !level.getEntities(mob, box).isEmpty()) {
                continue;
            }

            EventHooks.finalizeMobSpawn(mob, level, level.getCurrentDifficultyAt(pos), MobSpawnType.TRIGGERED, null);
            return !mob.isSpawnCancelled() && level.tryAddFreshEntityWithPassengers(mob) && mob.isAddedToLevel();
        }
        return false;
    }
}
