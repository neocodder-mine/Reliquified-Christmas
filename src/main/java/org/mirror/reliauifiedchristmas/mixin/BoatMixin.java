package org.mirror.reliauifiedchristmas.mixin;

import net.minecraft.world.entity.vehicle.Boat;
import org.mirror.reliauifiedchristmas.FestiveSledEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(Boat.class)
abstract class BoatMixin {
    @Shadow
    private boolean inputUp;

    @ModifyArgs(method = "controlBoat", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/phys/Vec3;add(DDD)Lnet/minecraft/world/phys/Vec3;"))
    private void boostSledThrust(Args thrust) {
        if (inputUp && (Object) this instanceof FestiveSledEntity sled && sled.isBoosting()) {
            thrust.set(0, thrust.<Double>get(0) * 2);
            thrust.set(2, thrust.<Double>get(2) * 2);
        }
    }
}
