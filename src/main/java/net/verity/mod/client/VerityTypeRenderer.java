package net.verity.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.verity.mod.VerityMod;
import net.verity.mod.VerityTypeBlockEntity;
import org.joml.Matrix4f;

/** Dibuja el tipo de Verity como una esfera fija con la textura envuelta, igual que /verity skin. */
public class VerityTypeRenderer implements BlockEntityRenderer<VerityTypeBlockEntity, VerityTypeRenderer.State> {
    public static class State extends BlockEntityRenderState {
        public Identifier texture;
        public float angle;
    }

    private static final float RADIUS = 0.5F;
    private static final int RINGS = 24;
    private static final int SEGMENTS = 48;
    private static final int FULL_BRIGHT = 0xF000F0;

    public VerityTypeRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(VerityTypeBlockEntity blockEntity, State state, float tickProgress, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, tickProgress, cameraPos, crumblingOverlay);
        String name = BuiltInRegistries.BLOCK.getKey(blockEntity.getBlockState().getBlock()).getPath();
        state.texture = VerityMod.id("textures/block/" + name + ".png");
        // Fija (no gira): la cara mira hacia donde la colocaste. SUR (+z) = 0 grados
        state.angle = -blockEntity.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
        if (state.texture == null) return;
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(new Matrix4f().rotationY((float) Math.toRadians(state.angle)));
        collector.submitCustomGeometry(poseStack, RenderTypes.armorCutoutNoCull(state.texture), (pose, buffer) -> {
            for (int i = 0; i < RINGS; i++) {
                for (int j = 0; j < SEGMENTS; j++) {
                    vertex(pose, buffer, i, j);
                    vertex(pose, buffer, i + 1, j);
                    vertex(pose, buffer, i + 1, j + 1);
                    vertex(pose, buffer, i, j + 1);
                }
            }
        });
        poseStack.popPose();
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, int ring, int segment) {
        float u = (float) segment / SEGMENTS;
        float v = (float) ring / RINGS;
        double lon = (u - 0.5) * 2.0 * Math.PI;
        double lat = v * Math.PI;
        float x = (float) (Math.sin(lat) * Math.sin(lon));
        float y = (float) Math.cos(lat);
        float z = (float) (Math.sin(lat) * Math.cos(lon));
        buffer.addVertex(pose, x * RADIUS, y * RADIUS, z * RADIUS)
            .setColor(0xFFFFFFFF)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(FULL_BRIGHT)
            .setNormal(pose, x, y, z);
    }
}
