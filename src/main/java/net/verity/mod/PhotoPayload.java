package net.verity.mod;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public record PhotoPayload(BlockPos pos, String url) implements CustomPayload {
    public static final CustomPayload.Id<PhotoPayload> ID =
        new CustomPayload.Id<>(Identifier.of("verity", "photo"));

    public static final PacketCodec<RegistryByteBuf, PhotoPayload> CODEC =
        new PacketCodec<>() {
            @Override
            public PhotoPayload decode(RegistryByteBuf buf) {
                return new PhotoPayload(buf.readBlockPos(), buf.readString(512));
            }

            @Override
            public void encode(RegistryByteBuf buf, PhotoPayload value) {
                buf.writeBlockPos(value.pos());
                buf.writeString(value.url(), 512);
            }
        };

    @Override
    public Id<? extends CustomPayload> getId() { return ID; }
}
