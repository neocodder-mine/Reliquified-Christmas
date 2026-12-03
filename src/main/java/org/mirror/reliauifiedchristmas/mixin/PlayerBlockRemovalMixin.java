package org.mirror.reliauifiedchristmas.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.level.block.state.BlockState;
import org.mirror.reliauifiedchristmas.NewYearHatItem;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerGameMode.class)
abstract class PlayerBlockRemovalMixin {
    @Shadow
    @Final
    protected ServerPlayer player;

    @Inject(method = "removeBlock", at = @At("RETURN"))
    private void awardHatExperience(BlockPos pos, BlockState state, boolean canHarvest, CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValueZ() && !state.isAir()) {
            NewYearHatItem.onBlockMined(player);
        }
    }
}
