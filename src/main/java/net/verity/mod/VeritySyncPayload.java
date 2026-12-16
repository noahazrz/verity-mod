package net.verity.mod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.UUID;

/** Servidor -> cliente: este jugador esta (o ya no esta) transformado, y con que skin (vacia = la de serie). */
public record VeritySyncPayload(UUID player, boolean on, String skin) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<VeritySyncPayload> ID =
        new CustomPacketPayload.Type<>(VerityMod.id("sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, VeritySyncPayload> CODEC =
        new StreamCodec<>() {
            @Override
            public VeritySyncPayload decode(RegistryFriendlyByteBuf buf) {
                return new VeritySyncPayload(buf.readUUID(), buf.readBoolean(), buf.readUtf(UrlUtil.MAX_LENGTH));
            }

            @Override
            public void encode(RegistryFriendlyByteBuf buf, VeritySyncPayload value) {
                buf.writeUUID(value.player());
                buf.writeBoolean(value.on());
                buf.writeUtf(value.skin(), UrlUtil.MAX_LENGTH);
            }
        };

    @Override
    public Type<? extends CustomPacketPayload> type() { return ID; }
}
