package org.mirror.reliauifiedchristmas;

import it.hurts.sskirillss.relics.api.scaling_models.ScalingModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

final class SnowGlobeCurve extends ScalingModel {
    private final double rate;

    SnowGlobeCurve(double rate) {
        this.rate = rate;
    }

    @Override
    public double evaluate(LivingEntity entity, ItemStack stack, double baseValue, double modifier, double iterations) {
        return baseValue + modifier * Math.expm1(rate * iterations);
    }

    @Override
    public double calculateModifier(LivingEntity entity, ItemStack stack, double baseValue, double targetValue, int iterations) {
        return iterations <= 0 ? 0 : (targetValue - baseValue) / Math.expm1(rate * iterations);
    }
}
