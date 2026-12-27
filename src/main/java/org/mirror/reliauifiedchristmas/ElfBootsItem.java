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
import it.hurts.sskirillss.relics.items.relics.base.data.research.ResearchTemplate;
import it.hurts.sskirillss.relics.utils.RelicStacks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import top.theillusivec4.curios.api.SlotContext;

@EventBusSubscriber(modid = ReliauifiedChristmas.MOD_ID)
public final class ElfBootsItem extends WearableRelicItem {
    private static final String ABILITY = "elf_stride";
    private static final String SPEED = "speed";
    private static final String JUMP_HEIGHT = "jump_height";
    private static final String MAX_HEIGHT = "max_height";
    private static final String GIANT_GROWTH = "giant_growth";
    private static final String JUMP = "jump";
    private static final String FEET_SLOT = "feet";
    private static final float ELF_SCALE_BONUS = 1F / Player.STANDING_DIMENSIONS.height() - 1F;
    private static final ResourceLocation GROWTH_MODIFIER = ResourceLocation.fromNamespaceAndPath(
            ReliauifiedChristmas.MOD_ID, "elf_boots_growth");
    private static final double GROWTH_SCALE_STEP = 0.08 / Player.STANDING_DIMENSIONS.height();
    private static final double SHRINK_SCALE_STEP = 0.2 / Player.STANDING_DIMENSIONS.height();
    private static final double BASE_JUMP_HEIGHT = jumpHeight(LivingEntity.BASE_JUMP_POWER);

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
                                        .star(0, 2, 15).star(1, 3, 19).star(2, 8, 19).star(3, 14, 16)
                                        .star(4, 15, 10).star(5, 19, 7).star(6, 11, 7).star(7, 7, 10)
                                        .star(8, 9, 15)
                                        .link(0, 1).link(1, 2).link(2, 3).link(3, 4)
                                        .link(4, 5).link(5, 6).link(6, 7).link(7, 8)
                                        .link(8, 3)
                                        .build())
                                .levelContribution(10)
                                .levelContributionRankModifier(0.24)
                                .stat(bonusStat(SPEED))
                                .stat(bonusStat(JUMP_HEIGHT))
                                .stat(AbilityStatTemplate.builder(MAX_HEIGHT)
                                        .initialValue(5, 6)
                                        .targetValue(RelicsScalingModels.ADDITIVE.get(), 25)
                                        .thresholdValue(5, 25)
                                        .formatValue(value -> Math.round(value * 100) / 100D)
                                        .build())
                                .rankModifier(2, GIANT_GROWTH)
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

    public static boolean hasGrowthModifier(Player player) {
        var scale = player.getAttribute(Attributes.SCALE);
        return scale != null && scale.hasModifier(GROWTH_MODIFIER);
    }

    @SubscribeEvent
    static void updateGrowth(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        var scale = player.getAttribute(Attributes.SCALE);
        var previous = scale.getModifier(GROWTH_MODIFIER);
        boolean growing = player.isShiftKeyDown();
        if (!growing && previous == null) {
            return;
        }

        Pose pose = player.getPose();
        var equipped = player.isAlive() && !player.isSpectator() && !player.isPassenger()
                && (pose == Pose.STANDING || pose == Pose.CROUCHING)
                ? RelicStacks.of(player, ReliauifiedChristmas.ELF_BOOTS.get(), ABILITY)
                        .withRank(GIANT_GROWTH).getController()
                : null;
        if (equipped == null) {
            scale.removeModifier(GROWTH_MODIFIER);
            return;
        }

        double currentScale = scale.getValue();
        double normalScale = previous == null ? currentScale : currentScale / (1 + previous.amount());
        double maxScale = equipped.ability().getStatData(MAX_HEIGHT).getValue() / Player.STANDING_DIMENSIONS.height();
        double targetScale = growing ? Math.max(normalScale, maxScale) : normalScale;
        double nextScale = currentScale < targetScale
                ? Math.min(currentScale + GROWTH_SCALE_STEP, targetScale)
                : Math.max(currentScale - SHRINK_SCALE_STEP, targetScale);
        if (nextScale <= normalScale) {
            scale.removeModifier(GROWTH_MODIFIER);
            return;
        }
        if (Math.abs(nextScale - currentScale) < 1.0E-6) {
            return;
        }
        if (nextScale > currentScale && !player.level().noBlockCollision(player,
                Player.STANDING_DIMENSIONS.scale((float) nextScale).makeBoundingBox(player.position()).deflate(1.0E-6))) {
            return;
        }

        scale.addOrUpdateTransientModifier(new AttributeModifier(
                GROWTH_MODIFIER, nextScale / normalScale - 1, Operation.ADD_MULTIPLIED_TOTAL));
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
