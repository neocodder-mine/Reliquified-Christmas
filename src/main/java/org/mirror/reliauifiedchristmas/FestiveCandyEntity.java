package org.mirror.reliauifiedchristmas;

import it.hurts.sskirillss.relics.utils.TargetingUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

import java.util.Optional;
import java.util.UUID;

final class FestiveCandyEntity extends Entity {
    private static final double CONTACT_MARGIN = 0.04;
    private static final int HIT_INTERVAL = 20;
    private static final EntityDataAccessor<Long> STARTED_AT = SynchedEntityData.defineId(
            FestiveCandyEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> LIFETIME = SynchedEntityData.defineId(
            FestiveCandyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> LIFTING_PLAYER = SynchedEntityData.defineId(
            FestiveCandyEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    private final CandyPart[] parts = new CandyPart[FestiveCandyModel.CUBES.size()];
    private UUID ownerId;
    private BlockPos groundPos;
    private float damage;

    FestiveCandyEntity(EntityType<? extends FestiveCandyEntity> type, Level level) {
        super(type, level);
        for (int i = 0; i < parts.length; i++) {
            parts[i] = new CandyPart(this);
        }
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
    }

    FestiveCandyEntity(ServerLevel level, Player owner, Vec3 position, BlockPos groundPos, float yaw,
                       float damage, int lifetime, boolean lift) {
        this(ReliauifiedChristmas.FESTIVE_CANDY_ENTITY.get(), level);
        moveTo(position.x, position.y, position.z, yaw, 0);
        ownerId = owner.getUUID();
        this.groundPos = groundPos.immutable();
        this.damage = damage;
        entityData.set(STARTED_AT, level.getGameTime());
        entityData.set(LIFETIME, lifetime);
        if (lift) {
            entityData.set(LIFTING_PLAYER, Optional.of(ownerId));
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STARTED_AT, 0L);
        builder.define(LIFETIME, 0);
        builder.define(LIFTING_PLAYER, Optional.empty());
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        for (int i = 0; i < parts.length; i++) {
            parts[i].setId(id + i + 1);
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return parts;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        ServerLevel serverLevel = level() instanceof ServerLevel server ? server : null;
        if (serverLevel != null) {
            long age = elapsedTicks();
            int lifetime = entityData.get(LIFETIME);
            if (age >= lifetime) {
                discard();
                return;
            }
            playGroundEffects(serverLevel, age, lifetime);
        }

        AABB contact = updateParts();
        if (contact != null && serverLevel != null) {
            damageContacts(serverLevel, contact.inflate(CONTACT_MARGIN));
        }
    }

    private void playGroundEffects(ServerLevel level, long age, int lifetime) {
        int animationLength = FestiveCandyModel.ANIMATION_TICKS;
        long phaseTick = age < animationLength ? age : age - (lifetime - animationLength);
        if (phaseTick < 0 || phaseTick % 3 != 1) {
            return;
        }

        BlockPos ground = groundPos != null ? groundPos : BlockPos.containing(getX(), getY() - 0.01, getZ());
        if (!level.hasChunkAt(ground)) {
            return;
        }
        var state = level.getBlockState(ground);
        if (state.isAir()) {
            return;
        }

        var debris = new BlockParticleOption(ParticleTypes.BLOCK, state).setPos(ground);
        level.sendParticles(debris, getX(), getY() + 0.08, getZ(), 5, 0.32, 0.04, 0.32, 0.11);
        if (phaseTick % 6 == 1) {
            var sound = state.is(BlockTags.DIRT) ? SoundType.GRASS : state.getSoundType(level, ground, this);
            float pitch = sound.getPitch() * (0.95F + random.nextFloat() * 0.1F);
            level.playSound(null, getX(), getY(), getZ(), sound.getBreakSound(), SoundSource.BLOCKS, 0.45F * sound.getVolume(), pitch);
        }
    }

    float animationTicks(float partialTick) {
        int length = FestiveCandyModel.ANIMATION_TICKS;
        float age = elapsedTicks() + partialTick;
        float untilEnd = entityData.get(LIFETIME) - age;
        return Mth.clamp(Math.min(age, untilEnd), 0F, length);
    }

    private long elapsedTicks() {
        return Math.max(0, level().getGameTime() - entityData.get(STARTED_AT));
    }

    private AABB updateParts() {
        float frame = animationTicks(0);
        var pose = FestiveCandyModel.pose(getYRot(), frame);
        CandyPart shaft = parts[0];
        double previousTop = shaft.blocksBuilding ? shaft.getBoundingBox().maxY : getY();
        AABB total = null;
        for (int i = 0; i < parts.length; i++) {
            var part = parts[i];
            AABB transformed = FestiveCandyModel.CUBES.get(i).bounds(pose, position());
            part.blocksBuilding = transformed.maxY > getY();
            if (part.blocksBuilding) {
                AABB box = aboveGround(transformed, getY());
                Vec3 center = box.getCenter();
                part.setPos(center.x, box.minY, center.z);
                part.setBoundingBox(box);
                total = total == null ? box : total.minmax(box);
            }
        }
        if (shaft.blocksBuilding && elapsedTicks() <= FestiveCandyModel.ANIMATION_TICKS) {
            liftPlayer(previousTop, shaft.getBoundingBox());
        }
        return total;
    }

    private void liftPlayer(double previousTop, AABB support) {
        var rider = entityData.get(LIFTING_PLAYER).orElse(null);
        if (rider == null || support.maxY <= previousTop) {
            return;
        }
        Player player = level().getPlayerByUUID(rider);
        if (player == null || !player.isAlive() || player.isSpectator() || player.isPassenger()
                || (level().isClientSide && !player.isControlledByLocalInstance())
                || player.getY() < previousTop - 0.2 || player.getY() >= support.maxY) {
            return;
        }
        AABB playerBox = player.getBoundingBox();
        if (playerBox.maxX > support.minX && playerBox.minX < support.maxX
                && playerBox.maxZ > support.minZ && playerBox.minZ < support.maxZ) {
            // Use the same movement as a rising shulker shell when a solid collider lifts the player.
            player.move(MoverType.SHULKER, new Vec3(0, support.maxY - player.getY(), 0));
        }
    }

    static AABB aboveGround(AABB box, double ground) {
        return new AABB(box.minX, Math.max(box.minY, ground), box.minZ, box.maxX, box.maxY, box.maxZ);
    }

    private void damageContacts(ServerLevel level, AABB area) {
        if (ownerId == null || !(level.getEntity(ownerId) instanceof Player owner)) {
            return;
        }
        var targets = level.getEntitiesOfClass(LivingEntity.class, area);
        if (targets.isEmpty()) {
            return;
        }
        var relic = ReliauifiedChristmas.FESTIVE_CANDY.get();
        var ability = relic.getRelicData(owner, relic.getDefaultInstance()).getAbilitiesData().getAbilityData(FestiveCandyItem.ABILITY);
        if (ability == null) {
            return;
        }

        long now = level.getGameTime();
        var hitTimes = owner.getData(ReliauifiedChristmas.CANDY_HIT_TIMES.get());
        for (LivingEntity target : targets) {
            UUID id = target.getUUID();
            if (target == owner || !target.isAlive() || hitTimes.getOrDefault(id, 0L) > now
                    || (target instanceof Player player && (player.isCreative() || player.isSpectator()))
                    || !touchesPart(target.getBoundingBox()) || !TargetingUtils.canHarm(owner, target, ability)) {
                continue;
            }

            if (target.hurt(damageSources().source(DamageTypes.PLAYER_ATTACK, this, owner), damage)) {
                hitTimes.values().removeIf(until -> until <= now);
                hitTimes.put(id, now + HIT_INTERVAL);
            }
        }
    }

    private boolean touchesPart(AABB target) {
        for (CandyPart part : parts) {
            if (part.blocksBuilding && part.getBoundingBox().inflate(CONTACT_MARGIN).intersects(target)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerId != null) {
            tag.putUUID("Owner", ownerId);
        }
        if (groundPos != null) {
            tag.putLong("Ground", groundPos.asLong());
        }
        if (entityData.get(LIFTING_PLAYER).isPresent()) {
            tag.putBoolean("LiftsOwner", true);
        }
        tag.putFloat("Damage", damage);
        tag.putLong("StartedAt", entityData.get(STARTED_AT));
        tag.putInt("Lifetime", entityData.get(LIFETIME));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        groundPos = tag.contains("Ground") ? BlockPos.of(tag.getLong("Ground")) : null;
        damage = tag.getFloat("Damage");
        entityData.set(STARTED_AT, tag.getLong("StartedAt"));
        entityData.set(LIFETIME, tag.getInt("Lifetime"));
        entityData.set(LIFTING_PLAYER, tag.getBoolean("LiftsOwner") ? Optional.ofNullable(ownerId) : Optional.empty());
    }

    private static final class CandyPart extends PartEntity<FestiveCandyEntity> {
        private CandyPart(FestiveCandyEntity parent) {
            super(parent);
        }

        @Override
        public boolean canBeCollidedWith() {
            return blocksBuilding && getParent().isAlive();
        }

        @Override
        public boolean isPickable() {
            return canBeCollidedWith();
        }

        @Override
        public PushReaction getPistonPushReaction() {
            return PushReaction.IGNORE;
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            return false;
        }

        @Override
        protected void defineSynchedData(SynchedEntityData.Builder builder) {}

        @Override
        protected void addAdditionalSaveData(CompoundTag tag) {}

        @Override
        protected void readAdditionalSaveData(CompoundTag tag) {}
    }
}
