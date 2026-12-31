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
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import top.theillusivec4.curios.api.SlotContext;

@EventBusSubscriber(modid = ReliauifiedChristmas.MOD_ID)
public final class NewYearHatItem extends WearableRelicItem {
    private static final String ABILITY = "festive_spirit";
    private static final String MINING_SPEED = "mining_speed";
    private static final String CONSUMPTION_SPEED = "consumption_speed";
    private static final String MINE = "mine";
    private static final String EAT = "eat";
    private static final String DRINK_POTION = "drink_potion";
    private static final String FESTIVE_FEAST = "festive_feast";
    private static final ResourceLocation FEAST_SPEED = ResourceLocation.fromNamespaceAndPath(
            ReliauifiedChristmas.MOD_ID, FESTIVE_FEAST);
    private static final String HEAD_SLOT = "head";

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
                                        .star(0, 2, 17).star(1, 8, 16).star(2, 13, 16).star(3, 18, 14)
                                        .star(4, 16, 8).star(5, 11, 4).star(6, 6, 9).star(7, 10, 23)
                                        .star(8, 5, 26).star(9, 15, 26)
                                        .link(0, 1).link(1, 2).link(2, 3).link(3, 4)
                                        .link(4, 5).link(5, 6).link(6, 0).link(1, 7)
                                        .link(7, 8).link(7, 9)
                                        .build())
                                .levelContribution(10)
                                .levelContributionRankModifier(0.24)
                                .rankModifier(2, FESTIVE_FEAST)
                                .stat(bonus(MINING_SPEED, 0.22, 0.25, 0.50))
                                .stat(bonus(CONSUMPTION_SPEED, 0.15, 0.20, 0.40))
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(MINE).source(EAT).source(DRINK_POTION).build())
                                .build())
                        .build())
                .build();
    }

    @Override
    public boolean canEquip(SlotContext context, ItemStack stack) {
        return HEAD_SLOT.equals(context.identifier());
    }

    @Override
    public RelicAttributeModifier getRelicAttributeModifiers(LivingEntity entity, ItemStack stack) {
        var modifiers = RelicAttributeModifier.builder();
        if (entity instanceof Player player) {
            var ability = getRelicData(player, stack).getAbilitiesData().getAbilityData(ABILITY);
            if (ability != null && ability.canPlayerUse(player)) {
                float amount = (float) ability.getStatData(MINING_SPEED).getValue();
                modifiers.attribute(new RelicAttributeModifier.Modifier(
                        Attributes.BLOCK_BREAK_SPEED, amount, Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
        return modifiers.build();
    }

    @SubscribeEvent
    static void onUseStart(LivingEntityUseItemEvent.Start event) {
        if (!(event.getEntity() instanceof Player player) || event.getDuration() <= 1) {
            return;
        }

        ItemStack stack = event.getItem();
        UseAnim animation = stack.getUseAnimation();
        if (animation != UseAnim.EAT && animation != UseAnim.DRINK && stack.getFoodProperties(player) == null) {
            return;
        }

        var hat = equippedHat(player);
        if (hat != null) {
            double multiplier = 1 + hat.stat(CONSUMPTION_SPEED);
            int duration = (int) Math.ceil(event.getDuration() / multiplier);
            event.setDuration(Math.max(1, duration));
        }
    }

    @SubscribeEvent
    static void onUseFinish(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        var hat = equippedHat(player);
        if (hat == null) {
            return;
        }

        ItemStack consumed = event.getItem();
        int seconds;
        if (consumed.getItem() instanceof PotionItem && consumed.getUseAnimation() == UseAnim.DRINK) {
            var contents = consumed.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
            if (contents.is(Potions.WATER)) {
                return;
            }
            hat.addExperience(DRINK_POTION, 10);
            seconds = 10;
        } else {
            var food = consumed.getFoodProperties(player);
            if (food == null) {
                return;
            }
            hat.addExperience(EAT, 2);
            boolean treat = consumed.is(Items.COOKIE) || consumed.is(Items.PUMPKIN_PIE) || consumed.is(Items.SWEET_BERRIES);
            seconds = treat ? 20 : 2 * Math.min(10, food.nutrition());
        }

        if (seconds > 0 && hat.rank(FESTIVE_FEAST)) {
            long until = player.level().getGameTime() + 20L * seconds;
            var current = player.getExistingDataOrNull(ReliauifiedChristmas.FEAST);
            if (current == null || current.hat() != hat.stack() || current.until() < until) {
                player.setData(ReliauifiedChristmas.FEAST, new Feast(hat.stack(), until));
            }
        }
    }

    record Feast(ItemStack hat, long until) {}

    @SubscribeEvent
    static void updateFeast(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        var feast = player.getExistingDataOrNull(ReliauifiedChristmas.FEAST);
        if (feast == null) {
            return;
        }

        var speed = player.getAttribute(Attributes.BLOCK_BREAK_SPEED);
        var hat = player.isAlive() && !player.isSpectator() && player.level().getGameTime() < feast.until()
                ? equippedHat(player) : null;
        if (hat == null || hat.stack() != feast.hat() || !hat.rank(FESTIVE_FEAST)) {
            speed.removeModifier(FEAST_SPEED);
            player.removeData(ReliauifiedChristmas.FEAST);
            return;
        }

        // The hat already multiplies speed by (1 + bonus). The combined factor must be 1 + 2 * bonus.
        double bonus = hat.stat(MINING_SPEED);
        double extra = bonus / (1 + bonus);
        var previous = speed.getModifier(FEAST_SPEED);
        if (previous == null || previous.amount() != extra) {
            speed.addOrUpdateTransientModifier(new AttributeModifier(FEAST_SPEED, extra, Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    public static void onBlockMined(ServerPlayer player) {
        awardExperience(player, MINE, 1);
    }

    private static void awardExperience(ServerPlayer player, String source, int experience) {
        var hat = equippedHat(player);
        if (hat != null) {
            hat.addExperience(source, experience);
        }
    }

    private static RelicStacks.Entry equippedHat(Player player) {
        return RelicStacks.of(player, ReliauifiedChristmas.NEW_YEAR_HAT.get(), ABILITY).getController();
    }

    private static AbilityStatTemplate bonus(String id, double lowQuality, double highQuality, double target) {
        return AbilityStatTemplate.builder(id)
                .initialValue(lowQuality, highQuality)
                .targetValue(RelicsScalingModels.ADDITIVE.get(), target)
                .thresholdValue(lowQuality, target)
                .formatValue(value -> Math.round(value * 10_000) / 100D)
                .build();
    }
}
