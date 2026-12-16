package net.verity.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record PhotoPayload(BlockPos pos, String url) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PhotoPayload> ID =
        new CustomPacketPayload.Type<>(VerityMod.id("photo"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PhotoPayload> CODEC =
        new StreamCodec<>() {
            @Override
            public PhotoPayload decode(RegistryFriendlyByteBuf buf) {
                return new PhotoPayload(buf.readBlockPos(), buf.readUtf(512));
            }

            @Override
            public void encode(RegistryFriendlyByteBuf buf, PhotoPayload value) {
                buf.writeBlockPos(value.pos());
                buf.writeUtf(value.url(), 512);
            }
        };

    @Override
    public Type<? extends CustomPacketPayload> type() { return ID; }
}
