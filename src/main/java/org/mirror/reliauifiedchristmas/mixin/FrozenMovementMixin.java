package org.mirror.reliauifiedchristmas.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.mirror.reliauifiedchristmas.Permafrost;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Entity.class)
abstract class FrozenMovementMixin {
    @ModifyVariable(method = "move", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private Vec3 reliauifiedChristmas$limitMovement(Vec3 movement) {
        if ((Object) this instanceof LivingEntity entity && Permafrost.encased(entity)) {
            // Keep gravity, but do not store jump velocity or knockback for the thaw.
            entity.setDeltaMovement(0, Math.min(0, entity.getDeltaMovement().y), 0);
            return new Vec3(0, Math.min(0, movement.y), 0);
        }
        return movement;
    }
}
