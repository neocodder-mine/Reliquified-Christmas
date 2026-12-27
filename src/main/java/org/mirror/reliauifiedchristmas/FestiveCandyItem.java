package org.mirror.reliauifiedchristmas;

import it.hurts.sskirillss.relics.api.relics.RelicTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilitiesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilityTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.ExperienceSourcesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.AbilityStatTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.targeting.AbilityTargetingTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.targeting.SelectorType;
import it.hurts.sskirillss.relics.init.RelicsRelicContainers;
import it.hurts.sskirillss.relics.init.RelicsScalingModels;
import it.hurts.sskirillss.relics.items.relics.base.RelicItem;
import it.hurts.sskirillss.relics.items.relics.base.data.research.ResearchTemplate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

final class FestiveCandyItem extends RelicItem {
    static final String ABILITY = "candy_barriers";
    private static final String CANDY_LIFT = "candy_lift";
    private static final String RADIUS = "radius";
    private static final String COUNT = "count";
    private static final String DAMAGE = "damage";
    private static final String DURATION = "duration";
    private static final String SUMMON = "summon";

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
                                .research(ResearchTemplate.builder()
                                        .star(0, 4, 9).star(1, 8, 5).star(2, 12, 4).star(3, 14, 8)
                                        .star(4, 13, 15).star(5, 13, 23).star(6, 7, 23).star(7, 3, 18)
                                        .star(8, 3, 14).star(9, 18, 23).star(10, 18, 15)
                                        .link(0, 1).link(1, 2).link(2, 3).link(3, 4)
                                        .link(4, 5).link(5, 6).link(6, 7).link(7, 8)
                                        .link(5, 9).link(9, 10)
                                        .build())
                                .levelContribution(10)
                                .levelContributionRankModifier(0.24)
                                .targeting(AbilityTargetingTemplate.builder(SelectorType.HARMFUL).build())
                                .stat(stat(RADIUS, 5, 6, 10).build())
                                .stat(stat(COUNT, 3, 4, 7).formatValue(value -> (double) Math.round(value)).build())
                                .stat(stat(DAMAGE, 4, 5, 10).build())
                                .stat(stat(DURATION, 15, 18, 30).build())
                                .rankModifier(2, CANDY_LIFT)
                                .experienceSources(ExperienceSourcesTemplate.builder().source(SUMMON).build())
                                .build())
                        .build())
                .build();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        var relic = getRelicData(player, stack);
        var ability = relic.getAbilitiesData().getAbilityData(ABILITY);
        if (ability == null || !ability.canPlayerUse(player) || player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResultHolder.success(stack);
        }

        double radius = ability.getStatData(RADIUS).getValue();
        int count = (int) Math.round(ability.getStatData(COUNT).getValue());
        float damage = (float) ability.getStatData(DAMAGE).getValue();
        int lifetime = (int) Math.round(ability.getStatData(DURATION).getValue() * 20);
        boolean lift = ability.getRankModifierData(CANDY_LIFT).isEnabled();
        if (!summon(serverLevel, player, radius, count, damage, lifetime, lift)) {
            return InteractionResultHolder.fail(stack);
        }

        player.getCooldowns().addCooldown(this, lifetime);
        relic.getLevelingData().addExperience(ABILITY, SUMMON, 12);
        return InteractionResultHolder.consume(stack);
    }

    private static boolean summon(ServerLevel level, Player player, double radius, int count, float damage, int lifetime, boolean lift) {
        List<AABB> occupied = new ArrayList<>();
        if (lift && !player.isPassenger()) {
            float yaw = Math.round(player.getYRot() / 90F) * 90F;
            trySummon(level, player, player.position(), yaw, damage, lifetime, occupied, true);
        }

        double phase = player.getRandom().nextDouble() * Math.TAU;
        double slice = Math.TAU / count;
        for (int i = 0; i < count; i++) {
            for (int attempt = 0; attempt < 6; attempt++) {
                double angle = phase + slice * (i + (attempt % 3 - 1) * 0.23);
                double distance = radius - (attempt / 3) * Math.min(1.25, radius * 0.2);
                Vec3 start = player.position().add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
                float yaw = Math.round(angle / (Math.PI / 2)) * 90F;
                if (trySummon(level, player, start, yaw, damage, lifetime, occupied, false)) {
                    break;
                }
            }
        }
        return !occupied.isEmpty();
    }

    private static boolean trySummon(ServerLevel level, Player player, Vec3 start, float yaw, float damage,
                                     int lifetime, List<AABB> occupied, boolean lift) {
        if (!level.hasChunkAt(BlockPos.containing(start))) {
            return false;
        }
        var ground = level.clip(new ClipContext(start.add(0, lift ? 0.05 : 2, 0), start.add(0, -4, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (ground.getType() != HitResult.Type.BLOCK || ground.getDirection() != Direction.UP
                || !level.mayInteract(player, ground.getBlockPos().above())) {
            return false;
        }

        Vec3 position = ground.getLocation();
        var pose = FestiveCandyModel.pose(yaw, FestiveCandyModel.ANIMATION_TICKS);
        List<AABB> bounds = FestiveCandyModel.CUBES.stream()
                .map(cube -> FestiveCandyEntity.aboveGround(cube.bounds(pose, position), position.y))
                .toList();
        Player ignored = lift ? player : null;
        if (bounds.stream().anyMatch(box -> !canPlace(level, box, occupied, ignored))) {
            return false;
        }
        if (lift) {
            double rise = bounds.getFirst().maxY - player.getY();
            AABB riderSpace = player.getDimensions(Pose.STANDING).makeBoundingBox(player.position()).expandTowards(0, rise, 0);
            if (rise <= 0 || !canPlace(level, riderSpace, occupied, player)) {
                return false;
            }
        }

        var candy = new FestiveCandyEntity(level, player, position, ground.getBlockPos(), yaw, damage, lifetime, lift);
        if (!level.addFreshEntity(candy)) {
            return false;
        }
        occupied.addAll(bounds);
        return true;
    }

    private static boolean canPlace(ServerLevel level, AABB bounds, List<AABB> occupied, Player ignored) {
        AABB box = bounds.deflate(0.00001);
        BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ);
        BlockPos max = BlockPos.containing(box.maxX, box.maxY, box.maxZ);
        return level.isInWorldBounds(min) && level.isInWorldBounds(max)
                && level.getWorldBorder().isWithinBounds(box) && level.hasChunksAt(min, max)
                && level.noCollision(ignored, box)
                && level.getEntitiesOfClass(LivingEntity.class, box, entity -> entity != ignored && !entity.isSpectator()).isEmpty()
                && occupied.stream().noneMatch(box::intersects);
    }

    private static AbilityStatTemplate.StatTemplateBuilder stat(String id, double min, double best, double target) {
        return AbilityStatTemplate.builder(id)
                .initialValue(min, best)
                .targetValue(RelicsScalingModels.ADDITIVE.get(), target)
                .thresholdValue(min, target)
                .formatValue(value -> Math.round(value * 100) / 100D);
    }
}
