package org.mirror.reliauifiedchristmas;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

record GingerbreadBeltState(float absorptionSpent, long shieldReadyAt, long rescueReadyAt) {
    static final GingerbreadBeltState EMPTY = new GingerbreadBeltState(0, 0, 0);
    static final Codec<GingerbreadBeltState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.fieldOf("absorption_spent").forGetter(GingerbreadBeltState::absorptionSpent),
            Codec.LONG.fieldOf("shield_ready_at").forGetter(GingerbreadBeltState::shieldReadyAt),
            Codec.LONG.fieldOf("rescue_ready_at").forGetter(GingerbreadBeltState::rescueReadyAt)
    ).apply(instance, GingerbreadBeltState::new));
}
