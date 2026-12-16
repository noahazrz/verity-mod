package net.verity.mod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.verity.mod.client.PhotoBlockEntityRenderer;
import net.verity.mod.client.VerityTypeRenderer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class VerityModClient implements ClientModInitializer {
    /** Jugadores transformados -> URL de su skin (cadena vacia = la de serie). */
    public static final Map<UUID, String> VERITY = new ConcurrentHashMap<>();

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(VeritySyncPayload.ID, (payload, ctx) -> {
            if (payload.on()) VERITY.put(payload.player(), payload.skin());
            else VERITY.remove(payload.player());
        });
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> VERITY.clear());

        BlockEntityRenderers.register(VerityMod.PHOTO_BLOCK_ENTITY, PhotoBlockEntityRenderer::new);
        BlockEntityRenderers.register(VerityMod.TYPE_BLOCK_ENTITY, VerityTypeRenderer::new);
    }
}
