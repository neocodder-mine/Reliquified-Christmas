package org.mirror.reliauifiedchristmas;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

final class FestiveSledEntity extends Boat {
    private static final float LAND_FRICTION = 0.84F;
    private static final float ICE_FRICTION = 0.94F;
    private static final String RELIC_STACK = "RelicStack";

    private ItemStack relicStack = ItemStack.EMPTY;
    private Vec3 lastPosition;

    FestiveSledEntity(EntityType<? extends FestiveSledEntity> type, Level level) {
        super(type, level);
    }

    void setRelicStack(ItemStack stack) {
        relicStack = stack.copyWithCount(1);
    }

    @Override
    public float maxUpStep() {
        return 1.0F;
    }

    @Override
    public float getGroundFriction() {
        float friction = super.getGroundFriction();
        if (!(friction > 0)) {
            return friction;
        }

        for (BlockPos pos : surfaceBlocks(getBoundingBox())) {
            if (level().getBlockState(pos).is(BlockTags.ICE)) {
                return ICE_FRICTION;
            }
        }
        return LAND_FRICTION;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }

        Vec3 previous = lastPosition;
        lastPosition = position();
        if (previous == null || !(getControllingPassenger() instanceof ServerPlayer rider)
                || !rider.getAbilities().mayBuild) {
            return;
        }

        Vec3 movement = lastPosition.subtract(previous).multiply(1, 0, 1);
        if (movement.horizontalDistanceSqr() > 0.0001 && !relicStack.isEmpty()) {
            var sled = ReliauifiedChristmas.FESTIVE_SLED.get();
            var ability = sled.getRelicData(rider, relicStack).getAbilitiesData().getAbilityData(FestiveSledItem.ABILITY);
            if (ability != null && ability.canPlayerUse(rider)) {
                freezeWater(level, rider, movement.normalize());
            }
        }
    }

    private void freezeWater(ServerLevel level, ServerPlayer rider, Vec3 heading) {
        AABB bounds = getBoundingBox();
        AABB path = bounds.inflate(0.25, 0, 0.25).expandTowards(heading);
        for (BlockPos pos : surfaceBlocks(path)) {
            if (!level.isInWorldBounds(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)
                    || !level.getBlockState(pos).is(Blocks.WATER) || !level.getFluidState(pos.above()).isEmpty()
                    || !level.mayInteract(rider, pos)) {
                continue;
            }

            // Freeze ahead of a submerged runner before turning any water under the sled into solid ice.
            AABB ice = new AABB(pos);
            if (bounds.intersects(ice) || !level.isUnobstructed(this, Shapes.create(ice))) {
                continue;
            }

            var snapshot = BlockSnapshot.create(level.dimension(), level, pos);
            if (level.setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState())
                    && EventHooks.onBlockPlace(rider, snapshot, Direction.UP)) {
                snapshot.restore();
            }
        }
    }

    private static Iterable<BlockPos> surfaceBlocks(AABB area) {
        int y = Mth.floor(area.minY - 0.001);
        return BlockPos.betweenClosed(
                Mth.floor(area.minX), y, Mth.floor(area.minZ),
                Mth.floor(area.maxX - 0.001), y, Mth.floor(area.maxZ - 0.001));
    }

    @Override
    protected int getMaxPassengers() {
        return 1;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof Player && super.canAddPassenger(passenger);
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return new Vec3(0, 0.4375 * scale, 0);
    }

    @Override
    protected void checkFallDamage(double movementY, boolean onGround, BlockState block, BlockPos pos) {
        if (onGround) {
            resetFallDistance();
        }
        super.checkFallDamage(movementY, onGround, block, pos);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!player.isSecondaryUseActive()) {
            return super.interact(player, hand);
        }
        if (isVehicle()) {
            return InteractionResult.PASS;
        }
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }

        ItemStack stack = copyRelic();
        if (!player.addItem(stack) && spawnAtLocation(stack) == null) {
            return InteractionResult.FAIL;
        }
        discard();
        return InteractionResult.CONSUME;
    }

    @Override
    public Item getDropItem() {
        return ReliauifiedChristmas.FESTIVE_SLED.get();
    }

    @Override
    public void destroy(Item item) {
        kill();
        if (level().getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) {
            spawnAtLocation(copyRelic());
        }
    }

    private ItemStack copyRelic() {
        return relicStack.isEmpty() ? new ItemStack(getDropItem()) : relicStack.copy();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (!relicStack.isEmpty()) {
            tag.put(RELIC_STACK, relicStack.save(registryAccess()));
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ItemStack stack = ItemStack.parseOptional(registryAccess(), tag.getCompound(RELIC_STACK));
        relicStack = stack.is(getDropItem()) ? stack.copyWithCount(1) : ItemStack.EMPTY;
    }
}
