package uncraft;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record BackPayload() implements CustomPacketPayload {
    public static final BackPayload INSTANCE = new BackPayload();
    public static final CustomPacketPayload.Type<BackPayload> TYPE = new CustomPacketPayload.Type<>(Uncraft.id("back"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BackPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public CustomPacketPayload.Type<BackPayload> type() {
        return TYPE;
    }
}
