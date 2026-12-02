package org.mirror.reliauifiedchristmas;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

final class ThrownSnowGlobe extends ThrowableItemProjectile {
    private float damage;
    private int duration;

    ThrownSnowGlobe(EntityType<? extends ThrownSnowGlobe> type, Level level) {
        super(type, level);
    }

    ThrownSnowGlobe(Level level, Player owner, float damage, int duration) {
        super(ReliauifiedChristmas.THROWN_SNOW_GLOBE.get(), owner, level);
        this.damage = damage;
        this.duration = duration;
    }

    @Override
    protected Item getDefaultItem() {
        return Items.SNOWBALL;
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel level) {
            level.addFreshEntity(new SnowCloud(level, hit.getLocation(), getOwner(), damage, duration));
            discard();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("DamagePerSecond", damage);
        tag.putInt("Duration", duration);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        damage = tag.getFloat("DamagePerSecond");
        duration = tag.getInt("Duration");
    }
}
