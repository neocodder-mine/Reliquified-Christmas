package org.mirror.reliauifiedchristmas;

import it.hurts.sskirillss.relics.utils.TargetingUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

final class SnowCloud extends Entity {
    private static final double RADIUS = 2;
    private static final double HEIGHT = 4;
    private static final int TICKS_PER_SECOND = 20;

    private UUID ownerId;
    private float damage;
    private int duration;
    private boolean permafrost;
    private int age;

    SnowCloud(EntityType<? extends SnowCloud> type, Level level) {
        super(type, level);
    }

    SnowCloud(ServerLevel level, Vec3 impact, Entity owner, float damage, int duration, boolean permafrost) {
        this(ReliauifiedChristmas.SNOW_CLOUD.get(), level);
        setPos(impact.x, impact.y + HEIGHT, impact.z);
        ownerId = owner == null ? null : owner.getUUID();
        this.damage = damage;
        this.duration = duration;
        this.permafrost = permafrost;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (age >= duration) {
            discard();
            return;
        }

        if (age % 5 == 0) {
            emitSnowfall(level);
        }
        age++;

        if (ownerId == null || !(level.getEntity(ownerId) instanceof Player owner)) {
            return;
        }

        // Relics stores these choices per player and ability, so use the current settings every tick.
        var globe = ReliauifiedChristmas.SNOW_GLOBE.get();
        var ability = globe.getRelicData(owner, globe.getDefaultInstance())
                .getAbilitiesData().getAbilityData(SnowGlobeItem.ABILITY);
        if (ability == null) {
            return;
        }

        AABB snowfall = new AABB(getX() - RADIUS, getY() - HEIGHT - 0.25, getZ() - RADIUS,
                getX() + RADIUS, getY(), getZ() + RADIUS);
        boolean damageTick = age % TICKS_PER_SECOND == 0;
        var source = damageTick ? damageSources().source(DamageTypes.FREEZE, this, owner) : null;

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, snowfall)) {
            if (!target.isAlive() || target.getUUID().equals(ownerId) || !isUnderCloud(target)) {
                continue;
            }
            if (target instanceof Player player && (player.isCreative() || player.isSpectator() || !owner.canHarmPlayer(player))) {
                continue;
            }
            if (!TargetingUtils.canHarm(owner, target, ability)) {
                continue;
            }
            if (target.canFreeze() && !Permafrost.encased(target)) {
                // Outpace the vanilla thaw rate while the target remains under the cloud.
                target.setTicksFrozen(Math.max(target.getTicksFrozen(),
                        Math.min(target.getTicksFrozen() + 4, target.getTicksRequiredToFreeze() + 2)));
                if (permafrost) {
                    Permafrost.chill(target);
                }
            }
            if (source != null) {
                target.hurt(source, damage);
            }
        }
    }

    private boolean isUnderCloud(LivingEntity target) {
        double x = target.getX() - getX();
        double z = target.getZ() - getZ();
        return x * x + z * z <= RADIUS * RADIUS;
    }

    private void emitSnowfall(ServerLevel level) {
        for (int i = 0; i < 6; i++) {
            double angle = random.nextDouble() * Math.TAU;
            double radius = Math.sqrt(random.nextDouble()) * RADIUS;
            double x = getX() + Math.cos(angle) * radius;
            double z = getZ() + Math.sin(angle) * radius;
            if (i < 3) {
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, getY(), z, 0, 0, 0.006, 0, 1);
            }
            level.sendParticles(ParticleTypes.SNOWFLAKE, x, getY() - 0.1, z, 0, 0, -0.18, 0, 1);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerId != null) {
            tag.putUUID("Owner", ownerId);
        }
        tag.putFloat("DamagePerSecond", damage);
        tag.putInt("Duration", duration);
        tag.putBoolean("Permafrost", permafrost);
        tag.putInt("Age", age);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        damage = tag.getFloat("DamagePerSecond");
        duration = tag.getInt("Duration");
        permafrost = tag.getBoolean("Permafrost");
        age = tag.getInt("Age");
    }
}
