package org.mirror.reliauifiedchristmas;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = ReliauifiedChristmas.MOD_ID)
public final class Permafrost {
    private static final int HOLD = 60;
    private static final int COOLDOWN = 200;

    // All clouds share one cooldown per target. Only the ice expiry needs syncing.
    private long nextPrison;
    private long lastSnow;
    private int retained;

    public static boolean encased(Entity entity) {
        Long until = entity.getExistingDataOrNull(ReliauifiedChristmas.ICE_UNTIL);
        return until != null && until > entity.level().getGameTime();
    }

    static void chill(LivingEntity target) {
        var frost = target.getData(ReliauifiedChristmas.FROST);
        long now = target.level().getGameTime();
        frost.lastSnow = now;
        frost.retained = target.getTicksFrozen();
        if (!target.isFullyFrozen() || now < frost.nextPrison) {
            return;
        }

        frost.nextPrison = now + COOLDOWN;
        frost.retained = 0;
        var type = target.getType();
        if (type.is(Tags.EntityTypes.BOSSES) || type == EntityType.WITHER || type == EntityType.ENDER_DRAGON) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, HOLD, 1));
            target.setTicksFrozen(0);
            return;
        }
        target.setData(ReliauifiedChristmas.ICE_UNTIL, now + (target instanceof Player ? 30L : 60L));
    }

    @SubscribeEvent
    static void tick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity target) || !(target.level() instanceof ServerLevel level)) {
            return;
        }
        var frost = target.getExistingDataOrNull(ReliauifiedChristmas.FROST);
        if (frost == null) {
            return;
        }
        long now = level.getGameTime();
        Long until = target.getExistingDataOrNull(ReliauifiedChristmas.ICE_UNTIL);
        boolean immune = !target.isAlive() || !target.canFreeze() || target.isOnFire()
                || target instanceof Player player && (player.isCreative() || player.isSpectator());
        if (until != null && (now >= until || immune)) {
            target.removeData(ReliauifiedChristmas.ICE_UNTIL);
            frost.retained = 0;
            target.setTicksFrozen(0);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()),
                    target.getX(), target.getY(0.5), target.getZ(), 28,
                    target.getBbWidth() * 0.5, target.getBbHeight() * 0.4, target.getBbWidth() * 0.5, 0.08);
            level.playSound(null, target.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.7F, 1.15F);
        }
        if (immune || now - frost.lastSnow > HOLD) {
            frost.retained = 0;
            if (now >= frost.nextPrison) {
                target.removeData(ReliauifiedChristmas.FROST);
            }
        } else if (now - frost.lastSnow > 1 && target.getTicksFrozen() < frost.retained) {
            // Let vanilla thaw normally inside the cloud, regardless of entity tick order.
            target.setTicksFrozen(frost.retained);
        }
    }
}
