package org.mirror.reliauifiedchristmas;

import it.hurts.sskirillss.relics.api.relics.data.AbilityData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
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

public final class FestiveSledEntity extends Boat {
    private static final float DEFAULT_LAND_FRICTION = 0.84F;
    private static final float ICE_FRICTION = 0.94F;
    private static final double BLOCKS_PER_EXPERIENCE = 8;
    private static final double MAX_ICE_LOOKAHEAD = 3;
    private static final double MIN_RIDE_SPEED = 0.01;
    private static final float ASCENT_SPEED = 0.18F;
    private static final float DESCENT_SPEED = -0.13F;
    private static final float VERTICAL_ACCELERATION = 0.02F;
    private static final byte FLIGHT_INACTIVE = 0;
    private static final byte FLIGHT_ASCENDING = 1;
    private static final byte FLIGHT_DESCENDING = -1;
    private static final String RELIC_STACK = "RelicStack";
    private static final EntityDataAccessor<Float> LAND_FRICTION = SynchedEntityData.defineId(
            FestiveSledEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SNOW_CHARGE = SynchedEntityData.defineId(
            FestiveSledEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SNOW_CAPACITY = SynchedEntityData.defineId(
            FestiveSledEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> BOOSTING = SynchedEntityData.defineId(
            FestiveSledEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ICE_TRAIL_ACTIVE = SynchedEntityData.defineId(
            FestiveSledEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> FLIGHT_STATE = SynchedEntityData.defineId(
            FestiveSledEntity.class, EntityDataSerializers.BYTE);
    private static final float BOOST_COST_PER_TICK = 10 / 20F;
    private static final float SNOW_PER_BOOST_EXPERIENCE = 10F;

    private ItemStack relicStack = ItemStack.EMPTY;
    private Vec3 lastPosition;
    private double distanceRidden;
    private boolean boostRequested;
    private boolean boostExhausted;
    private boolean ascentRequested;
    private float flightVelocity;

    FestiveSledEntity(EntityType<? extends FestiveSledEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LAND_FRICTION, DEFAULT_LAND_FRICTION);
        builder.define(SNOW_CHARGE, 0F);
        builder.define(SNOW_CAPACITY, 0F);
        builder.define(BOOSTING, false);
        builder.define(ICE_TRAIL_ACTIVE, false);
        builder.define(FLIGHT_STATE, FLIGHT_INACTIVE);
    }

    void setRelicStack(ItemStack stack) {
        relicStack = stack.copyWithCount(1);
    }

    @Override
    public float maxUpStep() {
        return 1.0F;
    }

    @Override
    protected SoundEvent getPaddleSound() {
        return null;
    }

    @Override
    public float getGroundFriction() {
        for (BlockPos pos : surfaceBlocks(getBoundingBox())) {
            var block = level().getBlockState(pos);
            if (block.is(BlockTags.ICE) || (hasWaterSurfaceSupport() && block.is(Blocks.WATER)
                    && level().getFluidState(pos.above()).isEmpty() && getY() >= pos.getY() + 1 - 0.00001)) {
                return ICE_FRICTION;
            }
            // Boat samples collision without an entity context, which sees through powder snow.
            if (block.is(Blocks.POWDER_SNOW) && getY() >= pos.getY() + 1 - 0.001) {
                return entityData.get(LAND_FRICTION);
            }
        }
        float friction = super.getGroundFriction();
        return friction > 0 ? entityData.get(LAND_FRICTION) : friction;
    }

    @Override
    public void makeStuckInBlock(BlockState state, Vec3 multiplier) {
        if (!state.is(Blocks.POWDER_SNOW)) {
            super.makeStuckInBlock(state, multiplier);
        }
    }

    @Override
    public void move(MoverType type, Vec3 movement) {
        if (type != MoverType.SELF || !level().isClientSide || !isControlledByLocalInstance() || !isFlying()) {
            flightVelocity = 0;
            super.move(type, movement);
            return;
        }

        float targetSpeed = entityData.get(FLIGHT_STATE) == FLIGHT_ASCENDING ? ASCENT_SPEED : DESCENT_SPEED;
        flightVelocity = Mth.approach(flightVelocity, targetSpeed, VERTICAL_ACCELERATION);
        Vec3 flightMovement = new Vec3(movement.x, flightVelocity, movement.z);
        setDeltaMovement(flightMovement);
        super.move(type, flightMovement);
        if (verticalCollision) {
            flightVelocity = 0;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }

        Vec3 previous = lastPosition;
        lastPosition = position();
        if (!(getControllingPassenger() instanceof ServerPlayer rider) || relicStack.isEmpty()) {
            return;
        }

        var relic = ReliauifiedChristmas.FESTIVE_SLED.get().getRelicData(rider, relicStack);
        var abilities = relic.getAbilitiesData();
        updateBoost(rider, abilities.getAbilityData(FestiveSledItem.BOOST));

        Vec3 movement = previous == null ? Vec3.ZERO : lastPosition.subtract(previous).multiply(1, 0, 1);
        double distance = movement.horizontalDistance();
        var ability = abilities.getAbilityData(FestiveSledItem.ABILITY);
        boolean iceTrailEnabled = ability != null && ability.canPlayerUse(rider);
        entityData.set(ICE_TRAIL_ACTIVE, iceTrailEnabled && rider.getAbilities().mayBuild);
        updateFlight(iceTrailEnabled && ascentRequested && distance > MIN_RIDE_SPEED
                && ability.getRankModifierData(FestiveSledItem.FLIGHT).isEnabled());
        if (!iceTrailEnabled) {
            entityData.set(LAND_FRICTION, DEFAULT_LAND_FRICTION);
            return;
        }

        double speed = ability.getStatData(FestiveSledItem.LAND_SPEED).getValue();
        // Vanilla adds 0.04 blocks/tick per tick, so terminal speed is 20 * 0.04 / (1 - friction).
        entityData.set(LAND_FRICTION, Double.isFinite(speed) && speed > 0.8
                ? (float) (1 - 0.8 / speed) : DEFAULT_LAND_FRICTION);

        if (distance <= MIN_RIDE_SPEED) {
            return;
        }

        distanceRidden += distance;
        if (distanceRidden >= BLOCKS_PER_EXPERIENCE) {
            distanceRidden %= BLOCKS_PER_EXPERIENCE;
            relic.getLevelingData().addExperience(FestiveSledItem.ABILITY, FestiveSledItem.RIDE, 1);
        }
        if (hasWaterSurfaceSupport()) {
            var padding = ability.getStatData(FestiveSledItem.ICE_PADDING);
            freezeWater(level, rider, movement, padding.getTemplate() == null ? 0.25 : padding.getValue());
        }
    }

    public boolean hasWaterSurfaceSupport() {
        return entityData.get(ICE_TRAIL_ACTIVE) && getControllingPassenger() instanceof Player;
    }

    void setControls(boolean boost, boolean ascend) {
        ascentRequested = ascend;
        boostRequested = boost;
        if (!boost) {
            boostExhausted = false;
        }
    }

    public boolean isFlying() {
        return entityData.get(FLIGHT_STATE) != FLIGHT_INACTIVE && getControllingPassenger() instanceof Player;
    }

    private void updateFlight(boolean ascend) {
        if (ascend) {
            entityData.set(FLIGHT_STATE, FLIGHT_ASCENDING);
        } else if (isFlying()) {
            // The client may send a position exactly on the surface without triggering a server-side vertical collision.
            boolean landed = onGround() || isInWater() || !level().noCollision(this, getBoundingBox().move(0, -0.001, 0));
            entityData.set(FLIGHT_STATE, landed ? FLIGHT_INACTIVE : FLIGHT_DESCENDING);
        }
    }

    public boolean isBoosting() {
        return entityData.get(BOOSTING);
    }

    float getSnowCharge() {
        return entityData.get(SNOW_CHARGE);
    }

    float getSnowCapacity() {
        return entityData.get(SNOW_CAPACITY);
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!level().isClientSide) {
            setControls(false, false);
            entityData.set(FLIGHT_STATE, FLIGHT_INACTIVE);
            entityData.set(BOOSTING, false);
            entityData.set(ICE_TRAIL_ACTIVE, false);
            entityData.set(SNOW_CAPACITY, 0F);
        }
    }

    private void updateBoost(ServerPlayer rider, AbilityData ability) {
        if (ability == null || !ability.canPlayerUse(rider)) {
            entityData.set(BOOSTING, false);
            entityData.set(SNOW_CAPACITY, 0F);
            return;
        }

        float capacity = (float) ability.getStatData(FestiveSledItem.SNOW_CAPACITY).getValue();
        float recharge = (float) ability.getStatData(FestiveSledItem.SNOW_RECHARGE).getValue() / 20;
        var component = ReliauifiedChristmas.SLED_SNOW_CHARGE.get();
        var stored = relicStack.get(component);
        long now = level().getGameTime();
        long idleTicks = stored == null ? 0 : Math.max(0, now - stored.updatedAt() - 1);
        float charge = stored == null ? capacity : Math.min(capacity, stored.units() + idleTicks * recharge);

        boolean boosting = boostRequested && !boostExhausted && charge >= BOOST_COST_PER_TICK;
        if (boostRequested && !boosting) {
            boostExhausted = true;
        }
        float spent = stored == null ? 0F : stored.spentTowardExperience();
        if (boosting) {
            charge -= BOOST_COST_PER_TICK;
            spent += BOOST_COST_PER_TICK;
            if (spent >= SNOW_PER_BOOST_EXPERIENCE) {
                spent -= SNOW_PER_BOOST_EXPERIENCE;
                ability.getAbilitiesData().getRelicData().getLevelingData()
                        .addExperience(FestiveSledItem.BOOST, FestiveSledItem.SPEND_SNOW, 1);
            }
        } else {
            charge = Math.min(capacity, charge + recharge);
        }

        relicStack.set(component, new SledSnowCharge(charge, now, spent));
        entityData.set(SNOW_CAPACITY, capacity);
        entityData.set(SNOW_CHARGE, charge);
        entityData.set(BOOSTING, boosting);
    }

    private void freezeWater(ServerLevel level, ServerPlayer rider, Vec3 movement, double padding) {
        AABB bounds = getBoundingBox();
        double distance = movement.horizontalDistance();
        Vec3 heading = movement.scale(1 / distance);
        // Cover the last move and leave room for two more moves before block updates reach the rider.
        Vec3 trail = heading.scale(-Math.min(distance, MAX_ICE_LOOKAHEAD));
        Vec3 ahead = heading.scale(Mth.clamp(distance * 2, 1, MAX_ICE_LOOKAHEAD));
        AABB path = bounds.inflate(padding, 0, padding).expandTowards(trail).expandTowards(ahead);
        double surfaceY = Mth.floor(bounds.minY - 0.001) + 0.5;
        Vec3 center = new Vec3(getX(), surfaceY, getZ());
        Vec3 start = center.add(trail);
        Vec3 end = center.add(ahead);
        double halfWidth = bounds.getXsize() * 0.5 + padding;
        double halfDepth = bounds.getZsize() * 0.5 + padding;

        for (BlockPos pos : surfaceBlocks(path)) {
            AABB ice = new AABB(pos);
            AABB overlap = ice.inflate(halfWidth, 0, halfDepth);
            if ((!overlap.contains(start) && !overlap.contains(end) && overlap.clip(start, end).isEmpty())
                    || !level.isInWorldBounds(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)
                    || !level.getBlockState(pos).is(Blocks.WATER) || !level.getFluidState(pos.above()).isEmpty()
                    || !level.mayInteract(rider, pos)) {
                continue;
            }

            // Freeze ahead of a submerged runner before turning any water under the sled into solid ice.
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
