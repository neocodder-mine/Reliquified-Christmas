package org.mirror.reliauifiedchristmas.mixin;

import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.mirror.reliauifiedchristmas.ElfBootsItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
abstract class PlayerGrowthDimensionsMixin {
    @Inject(method = "getDefaultDimensions", at = @At("HEAD"), cancellable = true)
    private void useStandingDimensionsDuringGrowth(Pose pose, CallbackInfoReturnable<EntityDimensions> result) {
        // Standing dimensions allow 25 blocks of height within the vanilla scale limit.
        if (pose == Pose.CROUCHING && ElfBootsItem.hasGrowthModifier((Player) (Object) this)) {
            result.setReturnValue(Player.STANDING_DIMENSIONS);
        }
    }
}
