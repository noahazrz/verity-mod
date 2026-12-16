package net.verity.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import net.verity.mod.PhotoBlockEntity;
import net.verity.mod.UrlUtil;

/** Dibuja la foto en las seis caras del bloque, un pelin por fuera para que no parpadee. */
public class PhotoBlockEntityRenderer implements BlockEntityRenderer<PhotoBlockEntity, PhotoRenderState> {
    private static final float OFFSET = 0.003F;
    /** Luz maxima (15 de bloque, 15 de cielo): un bloque macizo tiene luz 0 en su propia posicion. */
    private static final int FULL_BRIGHT = 0xF000F0;

    /**
     * Una fila por cara: origen (esquina inferior izquierda vista desde fuera),
     * vector "derecha", vector "arriba" y normal. En todas, derecha x arriba = normal.
     */
    private static final float[][] FACES = {
        {1, 0, 0, -1, 0, 0, 0, 1, 0, 0, 0, -1}, // norte
        {0, 0, 1, 1, 0, 0, 0, 1, 0, 0, 0, 1},   // sur
        {1, 0, 1, 0, 0, -1, 0, 1, 0, 1, 0, 0},  // este
        {0, 0, 0, 0, 0, 1, 0, 1, 0, -1, 0, 0},  // oeste
        {0, 1, 1, 1, 0, 0, 0, 0, -1, 0, 1, 0},  // arriba
        {0, 0, 0, 1, 0, 0, 0, 0, 1, 0, -1, 0},  // abajo
    };

    public PhotoBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public PhotoRenderState createRenderState() {
        return new PhotoRenderState();
    }

    @Override
    public void extractRenderState(PhotoBlockEntity blockEntity, PhotoRenderState state, float tickProgress, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, tickProgress, cameraPos, crumblingOverlay);
        String source = blockEntity.getUrl();
        state.texture = UrlUtil.isValidEmoji(source)
            ? EmojiIndex.texture(UrlUtil.emojiCode(source))
            : RemoteTextures.get(source);
    }

    @Override
    public void submit(PhotoRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
        if (state.texture == null) return;
        collector.submitCustomGeometry(poseStack, RenderTypes.armorCutoutNoCull(state.texture), (pose, buffer) -> {
            for (float[] face : FACES) {
                vertex(pose, buffer, face, 0, 0);
                vertex(pose, buffer, face, 1, 0);
                vertex(pose, buffer, face, 1, 1);
                vertex(pose, buffer, face, 0, 1);
            }
        });
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, float[] f, float right, float up) {
        float x = f[0] + f[3] * right + f[6] * up + f[9] * OFFSET;
        float y = f[1] + f[4] * right + f[7] * up + f[10] * OFFSET;
        float z = f[2] + f[5] * right + f[8] * up + f[11] * OFFSET;
        buffer.addVertex(pose, x, y, z)
            .setColor(0xFFFFFFFF)
            .setUv(right, 1.0F - up)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(FULL_BRIGHT)
            .setNormal(pose, f[9], f[10], f[11]);
    }
}
