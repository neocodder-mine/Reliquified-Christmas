package org.mirror.reliauifiedchristmas;

import it.hurts.sskirillss.relics.api.relics.RelicTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilitiesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilityTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.ExperienceSourcesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.AbilityStatTemplate;
import it.hurts.sskirillss.relics.api.relics.data.AbilityData;
import it.hurts.sskirillss.relics.init.RelicsRelicContainers;
import it.hurts.sskirillss.relics.init.RelicsScalingModels;
import it.hurts.sskirillss.relics.items.relics.base.WearableRelicItem;
import it.hurts.sskirillss.relics.items.relics.base.data.research.ResearchTemplate;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;

final class SantaSackItem extends WearableRelicItem {
    private static final String ABILITY = "gift_delivery";
    private static final String INTERVAL = "interval";
    private static final String RARE = "rare_chance";
    private static final String SPECIAL = "special_chance";
    private static final String NICE_LIST = "nice_list";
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
                                .stat(chance(RARE, 0.03, 0.05, 0.15))
                                .stat(chance(SPECIAL, 0.005, 0.01, 0.03))
                                .rankModifier(2, NICE_LIST)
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
            if (cooldown == 10 * TICKS_PER_SECOND && player.getInventory().getFreeSlot() < 0) {
                player.displayClientMessage(Component.translatable("message.reliauified_christmas.sack_full")
                        .withStyle(ChatFormatting.RED), true);
            }
            ability.setActivationCooldown(cooldown - 1);
            return;
        }

        if (ability.getActivationCooldownCap() > 0 && deliver(player, stack, ability)) {
            relic.getLevelingData().addExperience(ABILITY, DELIVERY, DELIVERY_EXPERIENCE);
        }

        // Even a skipped delivery starts a new cycle. Unequipping pauses this stack's timer.
        int intervalTicks = (int) Math.round(ability.getStatData(INTERVAL).getValue() * TICKS_PER_SECOND);
        ability.setActivationCooldown(intervalTicks);
    }

    private static AbilityStatTemplate chance(String name, double low, double high, double target) {
        return AbilityStatTemplate.builder(name)
                .initialValue(low, high)
                .targetValue(RelicsScalingModels.ADDITIVE.get(), target)
                .thresholdValue(low, target)
                .formatValue(value -> Math.round(value * 10_000) / 100D)
                .build();
    }

    private static boolean deliver(ServerPlayer player, ItemStack stack, AbilityData ability) {
        var inventory = player.getInventory();
        int slot = inventory.getFreeSlot();
        if (slot < 0) {
            return SantaGifts.spawnMob(player);
        }

        boolean nice = ability.getRankModifierData(NICE_LIST).isEnabled();
        var counter = ReliauifiedChristmas.NICE_LIST_COUNT.get();
        int delivered = stack.getOrDefault(counter, 0);
        boolean fifth = nice && delivered == 4;
        var tier = chooseGift(ability, fifth, player.getRandom().nextDouble());
        var gift = tier.roll(player);
        if (gift.isEmpty()) {
            return false;
        }
        inventory.setItem(slot, gift);
        inventory.setChanged();
        if (nice) {
            stack.set(counter, fifth ? 0 : delivered + 1);
        }
        return true;
    }

    private static SantaGifts chooseGift(AbilityData ability, boolean fifth, double roll) {
        if (fifth) {
            return roll < 0.10 ? SantaGifts.SPECIAL : SantaGifts.RARE;
        }
        double special = ability.getStatData(SPECIAL).getValue();
        double rare = ability.getStatData(RARE).getValue();
        double uncommon = 0.20 + 0.10 * ability.getOverallProgress();
        if (roll < special) {
            return SantaGifts.SPECIAL;
        }
        if (roll < special + rare) {
            return SantaGifts.RARE;
        }
        return roll < special + rare + uncommon ? SantaGifts.UNCOMMON : SantaGifts.COMMON;
    }
}
