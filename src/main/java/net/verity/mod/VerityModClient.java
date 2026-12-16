package net.verity.mod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class VerityModClient implements ClientModInitializer {
    public static final Set<UUID> VERITY = ConcurrentHashMap.newKeySet();

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(VeritySyncPayload.ID, (payload, ctx) -> {
            if (payload.on()) VERITY.add(payload.player());
            else VERITY.remove(payload.player());
        });
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> VERITY.clear());
    }
}
