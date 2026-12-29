package uncraft;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record OpenPayload() implements CustomPacketPayload {
    public static final OpenPayload INSTANCE = new OpenPayload();
    public static final CustomPacketPayload.Type<OpenPayload> TYPE = new CustomPacketPayload.Type<>(Uncraft.id("open"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public CustomPacketPayload.Type<OpenPayload> type() {
        return TYPE;
    }
}
