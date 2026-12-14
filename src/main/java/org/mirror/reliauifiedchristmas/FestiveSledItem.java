package org.mirror.reliauifiedchristmas;

import it.hurts.sskirillss.relics.api.relics.RelicTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilitiesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilityTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.ExperienceSourcesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.AbilityStatTemplate;
import it.hurts.sskirillss.relics.init.RelicsRelicContainers;
import it.hurts.sskirillss.relics.init.RelicsScalingModels;
import it.hurts.sskirillss.relics.items.relics.base.RelicItem;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.gameevent.GameEvent;

final class FestiveSledItem extends RelicItem {
    static final String ABILITY = "ice_trail";
    static final String FLIGHT = "flight";
    static final String LAND_SPEED = "land_speed";
    static final String ICE_PADDING = "ice_padding";
    static final String RIDE = "ride";
    static final String BOOST = "snow_boost";
    static final String SPEND_SNOW = "spend_snow";
    static final String SNOW_CAPACITY = "snow_capacity";
    static final String SNOW_RECHARGE = "snow_recharge";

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
                                .research(ReliauifiedChristmas.relicResearch())
                                .levelContribution(10)
                                .levelContributionRankModifier(0.24)
                                .stat(AbilityStatTemplate.builder(LAND_SPEED)
                                        .initialValue(7.2, 8)
                                        .targetValue(RelicsScalingModels.ADDITIVE.get(), 12)
                                        .thresholdValue(7.2, 12)
                                        .formatValue(value -> Math.round(value * 100) / 100D)
                                        .build())
                                .stat(AbilityStatTemplate.builder(ICE_PADDING)
                                        .initialValue(0.25, 0.5)
                                        .targetValue(RelicsScalingModels.ADDITIVE.get(), 1)
                                        .thresholdValue(0.25, 1)
                                        .formatValue(value -> Math.round(value * 100) / 100D)
                                        .build())
                                .rankModifier(2, FLIGHT)
                                .experienceSources(ExperienceSourcesTemplate.builder().source(RIDE).build())
                                .build())
                        .ability(AbilityTemplate.builder(BOOST)
                                .research(ReliauifiedChristmas.relicResearch())
                                .levelContribution(10)
                                .levelContributionRankModifier(0.24)
                                .stat(AbilityStatTemplate.builder(SNOW_CAPACITY)
                                        .initialValue(100, 120)
                                        .targetValue(RelicsScalingModels.ADDITIVE.get(), 200)
                                        .thresholdValue(100, 200)
                                        .formatValue(value -> Math.round(value * 10) / 10D)
                                        .build())
                                .stat(AbilityStatTemplate.builder(SNOW_RECHARGE)
                                        .initialValue(5, 6)
                                        .targetValue(RelicsScalingModels.ADDITIVE.get(), 10)
                                        .thresholdValue(5, 10)
                                        .formatValue(value -> Math.round(value * 100) / 100D)
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder().source(SPEND_SNOW).build())
                                .build())
                        .build())
                .build();
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var player = context.getPlayer();
        if (context.getClickedFace() != Direction.UP || player == null) {
            return InteractionResult.PASS;
        }

        var level = context.getLevel();
        var stack = context.getItemInHand();
        var position = context.getClickLocation();
        var sled = new FestiveSledEntity(ReliauifiedChristmas.FESTIVE_SLED_ENTITY.get(), level);
        sled.moveTo(position.x, position.y, position.z, player.getYRot(), 0);
        if (!level.getWorldBorder().isWithinBounds(sled.getBoundingBox())
                || !level.noCollision(sled, sled.getBoundingBox())) {
            return InteractionResult.FAIL;
        }

        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        sled.setRelicStack(stack);
        if (!level.addFreshEntity(sled)) {
            return InteractionResult.FAIL;
        }
        stack.consume(1, player);
        level.gameEvent(player, GameEvent.ENTITY_PLACE, position);
        return InteractionResult.CONSUME;
    }
}
