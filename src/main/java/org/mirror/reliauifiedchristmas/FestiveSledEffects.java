package org.mirror.reliauifiedchristmas;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = ReliauifiedChristmas.MOD_ID, value = Dist.CLIENT)
final class FestiveSledEffects {
    private static final SoundEvent RIDE_SOUND = SoundEvent.createVariableRangeEvent(
            ResourceLocation.fromNamespaceAndPath(ReliauifiedChristmas.MOD_ID, "festive_sled.ride"));
    private static final Map<FestiveSledEntity, RideSound> RIDE_SOUNDS = new HashMap<>();

    @SubscribeEvent
    static void onSledTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof FestiveSledEntity sled) || !sled.level().isClientSide
                || !(sled.getControllingPassenger() instanceof Player) || !isMoving(sled)) {
            return;
        }

        if (sled.tickCount % 3 == 0) {
            emitSnow(sled);
        }
        var manager = Minecraft.getInstance().getSoundManager();
        var sound = RIDE_SOUNDS.get(sled);
        if (!sled.isSilent() && (sound == null || !manager.isActive(sound))) {
            var nextSound = new RideSound(sled);
            manager.play(nextSound);
            RIDE_SOUNDS.put(sled, nextSound);
        }
    }

    @SubscribeEvent
    static void onSledRemoved(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof FestiveSledEntity sled) {
            var sound = RIDE_SOUNDS.get(sled);
            if (sound != null) {
                sound.finish();
            }
        }
    }

    private static boolean isMoving(FestiveSledEntity sled) {
        double dx = sled.getX() - sled.xo;
        double dz = sled.getZ() - sled.zo;
        return dx * dx + dz * dz > 0.0001;
    }

    private static void emitSnow(FestiveSledEntity sled) {
        double yaw = sled.getYRot() * Mth.DEG_TO_RAD;
        double sideX = Math.cos(yaw);
        double sideZ = Math.sin(yaw);
        double rearX = sled.getX() + sideZ * 0.43;
        double rearZ = sled.getZ() - sideX * 0.43;
        var ground = BlockPos.containing(sled.getX(), sled.getY() - 0.03, sled.getZ());

        if (sled.level().getBlockState(ground).is(BlockTags.SNOW)) {
            emitFlake(sled, rearX + sideX * 0.375, rearZ + sideZ * 0.375);
            emitFlake(sled, rearX - sideX * 0.375, rearZ - sideZ * 0.375);
        } else {
            emitFlake(sled, sled.getX(), sled.getZ());
        }
    }

    private static void emitFlake(FestiveSledEntity sled, double x, double z) {
        sled.level().addParticle(ParticleTypes.SNOWFLAKE, x, sled.getY() + 0.05, z,
                (sled.xo - sled.getX()) * 0.17, 0.035, (sled.zo - sled.getZ()) * 0.17);
    }

    private static final class RideSound extends AbstractTickableSoundInstance {
        private final FestiveSledEntity sled;
        private int stationaryTicks;

        private RideSound(FestiveSledEntity sled) {
            super(RIDE_SOUND, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
            this.sled = sled;
            looping = true;
            volume = 0.65F;
            updatePosition();
        }

        @Override
        public void tick() {
            if (sled.isRemoved() || sled.isSilent() || !(sled.getControllingPassenger() instanceof Player)) {
                finish();
                return;
            }

            // Allow a short gap between remote vehicle position updates.
            stationaryTicks = isMoving(sled) ? 0 : stationaryTicks + 1;
            if (stationaryTicks >= 3) {
                finish();
                return;
            }
            updatePosition();
        }

        private void updatePosition() {
            x = sled.getX();
            y = sled.getY() + 0.25;
            z = sled.getZ();
        }

        private void finish() {
            RIDE_SOUNDS.remove(sled, this);
            stop();
        }
    }
}
