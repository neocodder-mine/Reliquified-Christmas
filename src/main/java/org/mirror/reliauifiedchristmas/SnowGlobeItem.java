package org.mirror.reliauifiedchristmas;

import it.hurts.sskirillss.relics.api.relics.RelicTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilitiesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilityTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.ExperienceSourcesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.AbilityStatTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.targeting.AbilityTargetingTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.targeting.SelectorType;
import it.hurts.sskirillss.relics.api.scaling_models.ScalingModel;
import it.hurts.sskirillss.relics.init.RelicsRelicContainers;
import it.hurts.sskirillss.relics.items.relics.base.RelicItem;
import it.hurts.sskirillss.relics.items.relics.base.data.research.ResearchTemplate;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

final class SnowGlobeItem extends RelicItem {
    static final String ABILITY = "snow_cloud";
    private static final String DAMAGE = "damage";
    private static final String DURATION = "duration";
    private static final String THROW = "throw";

    @Override
    public String getConfigRoute() {
        return ReliauifiedChristmas.MOD_ID;
    }

    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return super.constructDefaultRelicTemplate().toBuilder()
                .loot(ReliauifiedChristmas.chestLoot())
                .activeContainers(RelicsRelicContainers.HANDS.get())
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder(ABILITY)
                                .levelContribution(10)
                                .levelContributionRankModifier(0.24)
                                .targeting(AbilityTargetingTemplate.builder(SelectorType.HARMFUL).build())
                                .stat(stat(DAMAGE, 2.7, 3, 20, ReliauifiedChristmas.SNOW_GLOBE_DAMAGE.get()))
                                .stat(stat(DURATION, 4.5, 5, 30, ReliauifiedChristmas.SNOW_GLOBE_DURATION.get()))
                                .experienceSources(ExperienceSourcesTemplate.builder().source(THROW).build())
                                .research(ResearchTemplate.builder()
                                        .star(0, 10, 2).star(1, 10, 24).star(2, 10, 13)
                                        .link(0, 2).link(2, 1)
                                        .build())
                                .build())
                        .build())
                .build();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        var relic = getRelicData(player, stack);
        var ability = relic.getAbilitiesData().getAbilityData(ABILITY);
        if (!ability.canPlayerUse(player) || player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }

        float damage = (float) ability.getStatData(DAMAGE).getValue();
        int duration = (int) Math.round(ability.getStatData(DURATION).getValue() * 20);
        var projectile = new ThrownSnowGlobe(level, player, damage, duration);
        projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 1.25F, 0.5F);
        if (!level.addFreshEntity(projectile)) {
            return InteractionResultHolder.fail(stack);
        }

        player.getCooldowns().addCooldown(this, duration);
        player.setData(ReliauifiedChristmas.SNOW_GLOBE_COOLDOWN_END.get(), level.getGameTime() + duration);
        relic.getLevelingData().addExperience(ABILITY, THROW, 12);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.5F, 1.0F);
        return InteractionResultHolder.consume(stack);
    }

    private static AbilityStatTemplate stat(String id, double min, double best, double target, ScalingModel curve) {
        return AbilityStatTemplate.builder(id)
                .initialValue(min, best)
                .targetValue(curve, target)
                .thresholdValue(min, target)
                .formatValue(value -> Math.round(value * 10_000) / 10_000D)
                .build();
    }
}
