package org.mirror.reliauifiedchristmas;

import com.mojang.serialization.Codec;
import it.hurts.sskirillss.relics.api.relics.RelicTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilitiesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilityTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.ExperienceSourcesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.AbilityStatTemplate;
import it.hurts.sskirillss.relics.init.RelicsRelicContainers;
import it.hurts.sskirillss.relics.init.RelicsScalingModels;
import it.hurts.sskirillss.relics.items.relics.base.WearableRelicItem;
import it.hurts.sskirillss.relics.items.relics.base.data.research.ResearchTemplate;
import it.hurts.sskirillss.relics.utils.RelicStacks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import top.theillusivec4.curios.api.SlotContext;

@EventBusSubscriber(modid = ReliauifiedChristmas.MOD_ID)
final class GingerbreadBeltItem extends WearableRelicItem {
    private static final String ABILITY = "gingerbread_guard";
    private static final String ABSORPTION = "absorption";
    private static final String LAST_CRUMB = "last_crumb";
    private static final String EAT_BREAD = "eat_bread";
    private static final String BELT_SLOT = "belt";
    private static final int SHIELD_COOLDOWN = 30 * 20;
    private static final int RESCUE_COOLDOWN = 360 * 20;
    private static final ResourceLocation SHIELD_MODIFIER = ResourceLocation.fromNamespaceAndPath(
            ReliauifiedChristmas.MOD_ID, "gingerbread_belt_absorption");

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
                                        .star(0, 10, 5).star(1, 4, 9).star(2, 3, 15).star(3, 6, 21)
                                        .star(4, 10, 27).star(5, 15, 21).star(6, 18, 15).star(7, 17, 9)
                                        .star(8, 10, 13).star(9, 10, 18)
                                        .link(0, 1).link(1, 2).link(2, 3).link(3, 4)
                                        .link(4, 5).link(5, 6).link(6, 7).link(7, 0)
                                        .link(1, 8).link(7, 8).link(8, 9).link(9, 4)
                                        .build())
                                .levelContribution(10)
                                .levelContributionRankModifier(0.24)
                                .stat(AbilityStatTemplate.builder(ABSORPTION)
                                        .initialValue(4, 5)
                                        .targetValue(RelicsScalingModels.ADDITIVE.get(), 9)
                                        .thresholdValue(4, 9)
                                        .formatValue(value -> Math.round(value * 100) / 100D)
                                        .build())
                                .rankModifier(2, LAST_CRUMB)
                                .experienceSources(ExperienceSourcesTemplate.builder().source(EAT_BREAD).build())
                                .build())
                        .build())
                .build();
    }

    @Override
    public boolean canEquip(SlotContext context, ItemStack stack) {
        return BELT_SLOT.equals(context.identifier());
    }

    @SubscribeEvent
    static void updateShield(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        var equipped = player.isAlive() && !player.isSpectator() ? equippedBelt(player) : null;
        var attachment = ReliauifiedChristmas.GINGERBREAD_SHIELD.get();
        AppliedShield applied = player.getExistingDataOrNull(attachment);
        if (equipped == null && applied == null) {
            return;
        }

        float absorption = player.getAbsorptionAmount();
        float beltPoints = applied == null ? 0 : Math.min(absorption, applied.points());
        ItemStack stack = equipped == null ? ItemStack.EMPTY : equipped.stack();
        long now = player.serverLevel().getGameTime();
        if (applied != null && !stack.isEmpty() && applied.stack() == stack && beltPoints < applied.points()) {
            spendShield(stack, applied.points() - beltPoints, beltPoints <= 0, now);
        }

        float remaining = equipped == null ? 0 : availableShield(equipped, now);
        var attribute = player.getAttribute(Attributes.MAX_ABSORPTION);
        var previous = attribute.getModifier(SHIELD_MODIFIER);
        if (remaining <= 0) {
            if (previous != null) {
                attribute.removeModifier(SHIELD_MODIFIER);
            }
            player.removeData(attachment);
        } else {
            if (previous == null || previous.amount() != remaining) {
                attribute.addOrUpdateTransientModifier(new AttributeModifier(
                        SHIELD_MODIFIER, remaining, AttributeModifier.Operation.ADD_VALUE));
            }
            if (applied == null || applied.stack() != stack || applied.points() != remaining) {
                player.setData(attachment, new AppliedShield(stack, remaining));
            }
        }

        float updated = absorption - beltPoints + remaining;
        if (updated != absorption) {
            player.setAbsorptionAmount(updated);
        }
    }

    @SubscribeEvent
    static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        var attachment = ReliauifiedChristmas.GINGERBREAD_SHIELD.get();
        AppliedShield applied = player.getExistingDataOrNull(attachment);
        if (applied == null || applied.stack().isEmpty()) {
            return;
        }

        float spent = Math.min(applied.points(), event.getReduction(DamageContainer.Reduction.ABSORPTION));
        if (spent > 0) {
            float remaining = applied.points() - spent;
            spendShield(applied.stack(), spent, remaining <= 0, player.serverLevel().getGameTime());
            player.setData(attachment, new AppliedShield(applied.stack(), remaining));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        var equipped = equippedBelt(player);
        if (equipped == null || !equipped.ability().getRankModifierData(LAST_CRUMB).isEnabled()) {
            return;
        }

        ItemStack stack = equipped.stack();
        var state = state(stack);
        var level = player.serverLevel();
        long now = level.getGameTime();
        if (now < state.rescueReadyAt()) {
            return;
        }

        stack.set(ReliauifiedChristmas.GINGERBREAD_BELT_STATE.get(),
                new GingerbreadBeltState(state.absorptionSpent(), state.shieldReadyAt(), now + RESCUE_COOLDOWN));
        event.setCanceled(true);
        player.setHealth(1);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.8F, 1F);
    }

    @SubscribeEvent
    static void onEat(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getItem().is(Items.BREAD)) {
            var equipped = equippedBelt(player);
            if (equipped != null) {
                equipped.addExperience(EAT_BREAD, 1);
            }
        }
    }

    private static RelicStacks.Entry equippedBelt(ServerPlayer player) {
        return RelicStacks.of(player, ReliauifiedChristmas.GINGERBREAD_BELT.get(), ABILITY).getController();
    }

    private static GingerbreadBeltState state(ItemStack stack) {
        return stack.getOrDefault(ReliauifiedChristmas.GINGERBREAD_BELT_STATE.get(), GingerbreadBeltState.EMPTY);
    }

    private static float availableShield(RelicStacks.Entry equipped, long now) {
        ItemStack stack = equipped.stack();
        var state = state(stack);
        if (now < state.shieldReadyAt()) {
            return 0;
        }
        if (state.shieldReadyAt() != 0) {
            state = new GingerbreadBeltState(0, 0, state.rescueReadyAt());
            stack.set(ReliauifiedChristmas.GINGERBREAD_BELT_STATE.get(), state);
        }

        float maximum = (float) equipped.stat(ABSORPTION);
        float remaining = Math.max(0, maximum - state.absorptionSpent());
        if (remaining == 0 && state.absorptionSpent() > 0) {
            spendShield(stack, 0, true, now);
        }
        return remaining;
    }

    private static void spendShield(ItemStack stack, float loss, boolean depleted, long now) {
        var state = state(stack);
        stack.set(ReliauifiedChristmas.GINGERBREAD_BELT_STATE.get(), depleted
                ? new GingerbreadBeltState(0, now + SHIELD_COOLDOWN, state.rescueReadyAt())
                : new GingerbreadBeltState(state.absorptionSpent() + loss, 0, state.rescueReadyAt()));
    }

    record AppliedShield(ItemStack stack, float points) {
        static final AppliedShield EMPTY = new AppliedShield(ItemStack.EMPTY, 0);
        // Vanilla saves the combined absorption amount; only persist how much of it belongs to the belt.
        static final Codec<AppliedShield> CODEC = Codec.FLOAT.xmap(
                points -> new AppliedShield(ItemStack.EMPTY, points), AppliedShield::points);
    }
}
