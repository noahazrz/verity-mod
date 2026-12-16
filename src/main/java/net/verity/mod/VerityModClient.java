package net.verity.mod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;

public class VerityModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Client-side visual toggle (uses server sync in real deployment)
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            boolean verity = VerityMod.VERITY_PLAYERS.getOrDefault(
                client.player.getUuid(), false);
            // Placeholder: scale/tint via renderer mixin would go here.
        });
    }
}
