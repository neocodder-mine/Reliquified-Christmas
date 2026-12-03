package org.mirror.reliauifiedchristmas;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

record SledControlInput(int vehicleId, boolean boost, boolean ascend) implements CustomPacketPayload {
    static final Type<SledControlInput> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(ReliauifiedChristmas.MOD_ID, "sled_control_input"));
    static final StreamCodec<RegistryFriendlyByteBuf, SledControlInput> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SledControlInput::vehicleId,
            ByteBufCodecs.BOOL, SledControlInput::boost,
            ByteBufCodecs.BOOL, SledControlInput::ascend, SledControlInput::new);

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("2").playToServer(TYPE, STREAM_CODEC, SledControlInput::handle);
    }

    private static void handle(SledControlInput input, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player && player.getVehicle() instanceof FestiveSledEntity sled
                    && sled.getId() == input.vehicleId() && sled.getControllingPassenger() == player) {
                sled.setControls(input.boost(), input.ascend());
            }
        });
    }

    @Override
    public Type<SledControlInput> type() {
        return TYPE;
    }
}
