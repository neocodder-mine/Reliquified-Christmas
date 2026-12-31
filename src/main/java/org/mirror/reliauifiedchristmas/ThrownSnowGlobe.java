package org.mirror.reliauifiedchristmas;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

final class ThrownSnowGlobe extends ThrowableItemProjectile {
    private float damage;
    private int duration;
    private boolean permafrost;

    ThrownSnowGlobe(EntityType<? extends ThrownSnowGlobe> type, Level level) {
        super(type, level);
    }

    ThrownSnowGlobe(Level level, Player owner, float damage, int duration, boolean permafrost) {
        super(ReliauifiedChristmas.THROWN_SNOW_GLOBE.get(), owner, level);
        this.damage = damage;
        this.duration = duration;
        this.permafrost = permafrost;
    }

    @Override
    protected Item getDefaultItem() {
        return ReliauifiedChristmas.SNOW_GLOBE.get();
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel level) {
            var impact = hit.getLocation();
            if (hit.getType() == HitResult.Type.BLOCK) {
                level.playSound(null, impact.x, impact.y, impact.z, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS);
            }
            level.addFreshEntity(new SnowCloud(level, impact, getOwner(), damage, duration, permafrost));
            discard();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("DamagePerSecond", damage);
        tag.putInt("Duration", duration);
        tag.putBoolean("Permafrost", permafrost);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        damage = tag.getFloat("DamagePerSecond");
        duration = tag.getInt("Duration");
        permafrost = tag.getBoolean("Permafrost");
    }
}
