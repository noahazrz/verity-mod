package net.verity.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.verity.mod.PhotoBlockEntity;

/** Puente cliente: lo llama PhotoBlock (clase comun) solo cuando se ejecuta en el cliente. */
public final class ClientHooks {
    private ClientHooks() {}

    public static void openPicker(BlockPos pos, boolean emoji) {
        Minecraft minecraft = Minecraft.getInstance();
        if (emoji) {
            minecraft.gui.setScreen(new EmojiScreen(pos, null));
        } else {
            String current = "";
            if (minecraft.level != null && minecraft.level.getBlockEntity(pos) instanceof PhotoBlockEntity photo) {
                current = photo.getUrl();
            }
            minecraft.gui.setScreen(new PhotoScreen(pos, current));
        }
    }
}
