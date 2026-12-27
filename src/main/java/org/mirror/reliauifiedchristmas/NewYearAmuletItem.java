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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;

final class NewYearAmuletItem extends WearableRelicItem {
    private static final String ABILITY = "strange_energy";
    private static final String INTERVAL = "interval";
    private static final String DURATION = "duration";
    private static final String WILD_MAGIC = "wild_magic";
    private static final String EFFECT = "effect";
    private static final String NECKLACE_SLOT = "necklace";
    private static final int TICKS_PER_SECOND = 20;
    private static final int EFFECT_EXPERIENCE = 60;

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
                                        .star(0, 5, 4).star(1, 3, 10).star(2, 6, 14).star(3, 11, 12)
                                        .star(4, 16, 7).star(5, 19, 13).star(6, 14, 17).star(7, 10, 22)
                                        .star(8, 6, 19).star(9, 11, 27)
                                        .link(0, 1).link(1, 2).link(2, 3).link(3, 4)
                                        .link(4, 5).link(5, 6).link(6, 7).link(7, 8)
                                        .link(8, 2).link(7, 9).link(3, 6)
                                        .build())
                                .levelContribution(10)
                                .levelContributionRankModifier(0.24)
                                .stat(stat(INTERVAL, 180, 160, 80))
                                .stat(stat(DURATION, 10, 12, 22))
                                .rankModifier(2, WILD_MAGIC)
                                .experienceSources(ExperienceSourcesTemplate.builder().source(EFFECT).build())
                                .build())
                        .build())
                .build();
    }

    @Override
    public boolean canEquip(SlotContext context, ItemStack stack) {
        return NECKLACE_SLOT.equals(context.identifier());
    }

    @Override
    public void curioTick(SlotContext context, ItemStack stack) {
        if (!NECKLACE_SLOT.equals(context.identifier()) || context.cosmetic()
                || !(context.entity() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) {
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

        boolean ready = ability.getActivationCooldownCap() > 0;
        int interval = (int) Math.round(ability.getStatData(INTERVAL).getValue() * TICKS_PER_SECOND);
        ability.setActivationCooldown(interval);
        if (ready) {
            int duration = (int) Math.round(ability.getStatData(DURATION).getValue() * TICKS_PER_SECOND);
            boolean leveled = ability.getRankModifierData(WILD_MAGIC).isEnabled();
            if (applyRandomEffect(player, duration, leveled)) {
                relic.getLevelingData().addExperience(ABILITY, EFFECT, EFFECT_EXPERIENCE);
            }
        }
    }

    private static boolean applyRandomEffect(ServerPlayer player, int duration, boolean leveled) {
        var random = player.getRandom();
        var category = random.nextBoolean() ? MobEffectCategory.BENEFICIAL : MobEffectCategory.HARMFUL;
        var effects = BuiltInRegistries.MOB_EFFECT.holders().filter(effect -> effect.value().getCategory() == category).toList();
        if (effects.isEmpty()) {
            return false;
        }
        var effect = effects.get(random.nextInt(effects.size()));
        int amplifier = leveled ? random.nextInt(5) : 0;
        int ticks = effect.value().isInstantenous() ? 1 : duration;
        return player.addEffect(new MobEffectInstance(effect, ticks, amplifier));
    }

    private static AbilityStatTemplate stat(String id, double lowQuality, double highQuality, double target) {
        return AbilityStatTemplate.builder(id)
                .initialValue(lowQuality, highQuality)
                .targetValue(RelicsScalingModels.ADDITIVE.get(), target)
                .thresholdValue(Math.min(lowQuality, target), Math.max(lowQuality, target))
                .formatValue(value -> Math.round(value * 100) / 100D)
                .build();
    }
}
