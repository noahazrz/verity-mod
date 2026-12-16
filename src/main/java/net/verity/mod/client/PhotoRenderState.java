package net.verity.mod.client;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.resources.Identifier;

public class PhotoRenderState extends BlockEntityRenderState {
    /** Textura de la foto, o null mientras se descarga (entonces solo se ve el bloque normal). */
    public Identifier texture;
}
