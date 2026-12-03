package org.mirror.reliauifiedchristmas.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import org.mirror.reliauifiedchristmas.FestiveSledEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerVehicleFlightMixin {
    @Inject(method = "noBlocksAround", at = @At("HEAD"), cancellable = true)
    private void allowFestiveSledFlight(Entity vehicle, CallbackInfoReturnable<Boolean> result) {
        if (vehicle instanceof FestiveSledEntity sled && sled.isFlying()) {
            result.setReturnValue(false);
        }
    }
}
