package org.mirror.reliauifiedchristmas;

import it.hurts.sskirillss.relics.api.relics.RelicTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilitiesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilityTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.ExperienceSourcesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.AbilityStatTemplate;
import it.hurts.sskirillss.relics.init.RelicsRelicContainers;
import it.hurts.sskirillss.relics.init.RelicsScalingModels;
import it.hurts.sskirillss.relics.items.relics.base.WearableRelicItem;
import it.hurts.sskirillss.relics.items.relics.base.data.research.ResearchTemplate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.EventHooks;
import top.theillusivec4.curios.api.SlotContext;

final class SantaSackItem extends WearableRelicItem {
    private static final String ABILITY = "gift_delivery";
    private static final String INTERVAL = "interval";
    private static final String DELIVERY = "delivery";
    private static final String BACK_SLOT = "back";
    private static final int TICKS_PER_SECOND = 20;
    private static final int DELIVERY_EXPERIENCE = 100;

    @Override
    public String getConfigRoute() {
        return ReliauifiedChristmas.MOD_ID;
    }

    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return super.constructDefaultRelicTemplate().toBuilder()
                .loot(ReliauifiedChristmas.chestLoot())
                .activeContainers(RelicsRelicContainers.CURIOS.get())
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder(ABILITY)
                                .research(ResearchTemplate.builder()
                                        .star(0, 4, 19).star(1, 10, 19).star(2, 18, 19).star(3, 18, 26)
                                        .star(4, 10, 26).star(5, 4, 26).star(6, 10, 8).star(7, 4, 11)
                                        .star(8, 7, 4).star(9, 16, 4).star(10, 18, 10)
                                        .link(0, 1).link(1, 2).link(2, 3).link(3, 4)
                                        .link(4, 5).link(5, 0).link(4, 1).link(1, 6)
                                        .link(6, 7).link(7, 8).link(8, 6).link(6, 9)
                                        .link(9, 10).link(10, 6)
                                        .build())
                                .levelContribution(10)
                                .levelContributionRankModifier(0.24)
                                .stat(AbilityStatTemplate.builder(INTERVAL)
                                        .initialValue(396, 360)
                                        .targetValue(RelicsScalingModels.ADDITIVE.get(), 180)
                                        .thresholdValue(180, 396)
                                        .formatValue(value -> Math.round(value * 10_000) / 10_000D)
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder().source(DELIVERY).build())
                                .build())
                        .build())
                .build();
    }

    @Override
    public boolean canEquip(SlotContext slotContext, ItemStack stack) {
        return BACK_SLOT.equals(slotContext.identifier());
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (!BACK_SLOT.equals(slotContext.identifier()) || slotContext.cosmetic()
                || !(slotContext.entity() instanceof ServerPlayer player) || player.isSpectator()) {
            return;
        }

        var relic = getRelicData(player, stack);
        var ability = relic.getAbilitiesData().getAbilityData(ABILITY);
        if (ability == null || !ability.canPlayerUse(player)) {
            return;
        }

        int cooldown = ability.getActivationCooldown();
        if (cooldown > 1) {
            ability.setActivationCooldown(cooldown - 1);
            return;
        }

        if (ability.getActivationCooldownCap() > 0) {
            if (!deliverGiftOrSpawnMob(player)) {
                ability.setActivationCooldown(TICKS_PER_SECOND);
                return;
            }
            relic.getLevelingData().addExperience(ABILITY, DELIVERY, DELIVERY_EXPERIENCE);
        }

        int intervalTicks = (int) Math.round(ability.getStatData(INTERVAL).getValue() * TICKS_PER_SECOND);
        ability.setActivationCooldown(intervalTicks);
    }

    private static boolean deliverGiftOrSpawnMob(ServerPlayer player) {
        var inventory = player.getInventory();
        int slot = inventory.getFreeSlot();
        if (slot < 0) {
            return spawnHostileMob(player);
        }

        var random = player.getRandom();
        Item item;
        do {
            item = BuiltInRegistries.ITEM.getRandom(random).orElseThrow().value();
        } while (item == Items.AIR);

        inventory.setItem(slot, new ItemStack(item));
        inventory.setChanged();
        return true;
    }

    private static boolean spawnHostileMob(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        var random = level.getRandom();
        var types = BuiltInRegistries.ENTITY_TYPE.stream()
                .filter(type -> type.getCategory() == MobCategory.MONSTER && type.canSummon()
                        && type.isEnabled(level.enabledFeatures()))
                .toList();
        if (types.isEmpty()) {
            return false;
        }

        BlockPos origin = player.blockPosition();
        for (BlockPos pos : BlockPos.randomBetweenClosed(random, 24,
                origin.getX() - 4, origin.getY() - 2, origin.getZ() - 4,
                origin.getX() + 4, origin.getY() + 2, origin.getZ() + 4)) {
            if (pos.distSqr(origin) < 4 || !level.isInWorldBounds(pos) || !level.hasChunkAt(pos)) {
                continue;
            }

            var type = types.get(random.nextInt(types.size()));
            if (!(type.create(level) instanceof Mob mob)) {
                continue;
            }
            mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360, 0);
            if (!level.getWorldBorder().isWithinBounds(mob.getBoundingBox()) || !level.noCollision(mob)) {
                continue;
            }

            EventHooks.finalizeMobSpawn(mob, level, level.getCurrentDifficultyAt(pos), MobSpawnType.TRIGGERED, null);
            if (!mob.isSpawnCancelled() && level.tryAddFreshEntityWithPassengers(mob) && mob.isAddedToLevel()) {
                return true;
            }
        }

        return false;
    }
}
