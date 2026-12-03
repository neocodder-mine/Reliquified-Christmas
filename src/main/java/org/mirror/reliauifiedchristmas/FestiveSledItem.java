package org.mirror.reliauifiedchristmas;

import it.hurts.sskirillss.relics.api.relics.RelicTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilitiesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilityTemplate;
import it.hurts.sskirillss.relics.init.RelicsRelicContainers;
import it.hurts.sskirillss.relics.items.relics.base.RelicItem;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.gameevent.GameEvent;

final class FestiveSledItem extends RelicItem {
    static final String ABILITY = "ice_trail";

    @Override
    public String getConfigRoute() {
        return ReliauifiedChristmas.MOD_ID;
    }

    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return super.constructDefaultRelicTemplate().toBuilder()
                .activeContainers(RelicsRelicContainers.HANDS.get())
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder(ABILITY).levelContribution(0).build())
                        .build())
                .build();
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var player = context.getPlayer();
        if (context.getClickedFace() != Direction.UP || player == null) {
            return InteractionResult.PASS;
        }

        var level = context.getLevel();
        var stack = context.getItemInHand();
        var position = context.getClickLocation();
        var sled = new FestiveSledEntity(ReliauifiedChristmas.FESTIVE_SLED_ENTITY.get(), level);
        sled.moveTo(position.x, position.y, position.z, player.getYRot(), 0);
        if (!level.getWorldBorder().isWithinBounds(sled.getBoundingBox())
                || !level.noCollision(sled, sled.getBoundingBox())) {
            return InteractionResult.FAIL;
        }

        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        sled.setRelicStack(stack);
        if (!level.addFreshEntity(sled)) {
            return InteractionResult.FAIL;
        }
        stack.consume(1, player);
        level.gameEvent(player, GameEvent.ENTITY_PLACE, position);
        return InteractionResult.CONSUME;
    }
}
