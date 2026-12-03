package org.mirror.reliauifiedchristmas;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

record SledBoostInput(int vehicleId, boolean requested) implements CustomPacketPayload {
    static final Type<SledBoostInput> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(ReliauifiedChristmas.MOD_ID, "sled_boost_input"));
    static final StreamCodec<RegistryFriendlyByteBuf, SledBoostInput> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SledBoostInput::vehicleId,
            ByteBufCodecs.BOOL, SledBoostInput::requested, SledBoostInput::new);

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, SledBoostInput::handle);
    }

    private static void handle(SledBoostInput input, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player && player.getVehicle() instanceof FestiveSledEntity sled
                    && sled.getId() == input.vehicleId() && sled.getControllingPassenger() == player) {
                sled.setBoostRequested(input.requested());
            }
        });
    }

    @Override
    public Type<SledBoostInput> type() {
        return TYPE;
    }
}
