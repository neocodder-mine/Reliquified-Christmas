package org.mirror.reliauifiedchristmas;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

record SledSnowCharge(float units, long updatedAt, float spentTowardExperience) {
    static final Codec<SledSnowCharge> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.fieldOf("units").forGetter(SledSnowCharge::units),
            Codec.LONG.fieldOf("updated_at").forGetter(SledSnowCharge::updatedAt),
            Codec.FLOAT.optionalFieldOf("spent_toward_experience", 0F).forGetter(SledSnowCharge::spentTowardExperience)
    ).apply(instance, SledSnowCharge::new));
}
