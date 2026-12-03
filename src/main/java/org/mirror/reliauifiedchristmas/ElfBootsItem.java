package org.mirror.reliauifiedchristmas;

import it.hurts.sskirillss.relics.api.relics.RelicTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilitiesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilityTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.ExperienceSourcesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.AbilityStatTemplate;
import it.hurts.sskirillss.relics.init.RelicsRelicContainers;
import it.hurts.sskirillss.relics.init.RelicsScalingModels;
import it.hurts.sskirillss.relics.items.relics.base.WearableRelicItem;
import it.hurts.sskirillss.relics.items.relics.base.data.RelicAttributeModifier;
import it.hurts.sskirillss.relics.utils.RelicStacks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import top.theillusivec4.curios.api.SlotContext;

@EventBusSubscriber(modid = ReliauifiedChristmas.MOD_ID)
final class ElfBootsItem extends WearableRelicItem {
    private static final String ABILITY = "elf_stride";
    private static final String SPEED = "speed";
    private static final String JUMP_HEIGHT = "jump_height";
    private static final String JUMP = "jump";
    private static final String FEET_SLOT = "feet";
    private static final float ELF_SCALE_BONUS = 1F / Player.STANDING_DIMENSIONS.height() - 1F;
    private static final double BASE_JUMP_HEIGHT = jumpHeight(LivingEntity.BASE_JUMP_POWER);

    @Override
    public String getConfigRoute() {
        return ReliauifiedChristmas.MOD_ID;
    }

    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return super.constructDefaultRelicTemplate().toBuilder()
                .activeContainers(RelicsRelicContainers.CURIOS.get())
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder(ABILITY)
                                .levelContribution(10)
                                .levelContributionRankModifier(0.24)
                                .stat(bonusStat(SPEED))
                                .stat(bonusStat(JUMP_HEIGHT))
                                .experienceSources(ExperienceSourcesTemplate.builder().source(JUMP).build())
                                .build())
                        .build())
                .build();
    }

    @Override
    public boolean canEquip(SlotContext slotContext, ItemStack stack) {
        return FEET_SLOT.equals(slotContext.identifier());
    }

    @Override
    public RelicAttributeModifier getRelicAttributeModifiers(LivingEntity entity, ItemStack stack) {
        var modifiers = RelicAttributeModifier.builder();
        if (!(entity instanceof Player player)) {
            return modifiers.build();
        }

        var ability = getRelicData(player, stack).getAbilitiesData().getAbilityData(ABILITY);
        if (ability == null || !ability.canPlayerUse(player)) {
            return modifiers.build();
        }

        float speed = (float) ability.getStatData(SPEED).getValue();
        double jumpHeight = ability.getStatData(JUMP_HEIGHT).getValue();
        var operation = Operation.ADD_MULTIPLIED_TOTAL;
        return modifiers
                .attribute(new RelicAttributeModifier.Modifier(Attributes.SCALE, ELF_SCALE_BONUS, operation))
                .attribute(new RelicAttributeModifier.Modifier(Attributes.MOVEMENT_SPEED, speed, operation))
                .attribute(new RelicAttributeModifier.Modifier(Attributes.JUMP_STRENGTH, jumpStrengthBonus(jumpHeight), operation))
                .build();
    }

    @SubscribeEvent
    static void onJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !player.isSpectator()) {
            for (var equipped : RelicStacks.of(player, ReliauifiedChristmas.ELF_BOOTS.get(), ABILITY)) {
                equipped.addExperience(JUMP, 1);
            }
        }
    }

    private static AbilityStatTemplate bonusStat(String id) {
        return AbilityStatTemplate.builder(id)
                .initialValue(0.15, 0.20)
                .targetValue(RelicsScalingModels.ADDITIVE.get(), 0.50)
                .thresholdValue(0.15, 0.50)
                .formatValue(value -> Math.round(value * 10_000) / 100D)
                .build();
    }

    private static float jumpStrengthBonus(double heightBonus) {
        double baseStrength = LivingEntity.BASE_JUMP_POWER;
        double targetHeight = BASE_JUMP_HEIGHT * (1 + heightBonus);
        double lower = baseStrength;
        double upper = baseStrength * (1 + heightBonus);
        for (int iteration = 0; iteration < 20; iteration++) {
            double mid = (lower + upper) * 0.5;
            if (jumpHeight(mid) < targetHeight) {
                lower = mid;
            } else {
                upper = mid;
            }
        }
        return (float) ((lower + upper) * 0.5 / baseStrength - 1);
    }

    private static double jumpHeight(double strength) {
        double height = 0;
        // Match gravity and vertical drag for a normal vanilla player jump.
        for (double velocity = strength; velocity > 0; velocity = (velocity - 0.08) * 0.98F) {
            height += velocity;
        }
        return height;
    }
}
