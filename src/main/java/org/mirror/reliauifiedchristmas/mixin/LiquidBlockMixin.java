package org.mirror.reliauifiedchristmas.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.mirror.reliauifiedchristmas.FestiveSledEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LiquidBlock.class)
abstract class LiquidBlockMixin {
    @Inject(method = "getCollisionShape", at = @At("HEAD"), cancellable = true)
    private void supportFestiveSled(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context,
                                    CallbackInfoReturnable<VoxelShape> result) {
        if (context instanceof EntityCollisionContext collision && collision.getEntity() instanceof FestiveSledEntity sled
                && sled.hasWaterSurfaceSupport() && state.is(Blocks.WATER) && level.getFluidState(pos.above()).isEmpty()
                && collision.isAbove(Shapes.block(), pos, false)) {
            result.setReturnValue(Shapes.block());
        }
    }
}
