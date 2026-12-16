package net.verity.mod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.UUID;

public record VeritySyncPayload(UUID player, boolean on) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<VeritySyncPayload> ID =
        new CustomPacketPayload.Type<>(VerityMod.id("sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, VeritySyncPayload> CODEC =
        new StreamCodec<>() {
            @Override
            public VeritySyncPayload decode(RegistryFriendlyByteBuf buf) {
                return new VeritySyncPayload(buf.readUUID(), buf.readBoolean());
            }

            @Override
            public void encode(RegistryFriendlyByteBuf buf, VeritySyncPayload value) {
                buf.writeUUID(value.player());
                buf.writeBoolean(value.on());
            }
        };

    @Override
    public Type<? extends CustomPacketPayload> type() { return ID; }
}
