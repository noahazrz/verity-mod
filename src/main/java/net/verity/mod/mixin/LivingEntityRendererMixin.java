package net.verity.mod.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.verity.mod.VerityModClient;
import net.verity.mod.client.RemoteTextures;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Unique
    private static final RenderStateDataKey<Boolean> VERITY_KEY =
        RenderStateDataKey.create(() -> "verity transformed");

    @Unique
    private static final RenderStateDataKey<Identifier> TEXTURE_KEY =
        RenderStateDataKey.create(() -> "verity texture");

    @Unique
    private static final Identifier VERITY_TEXTURE =
        Identifier.fromNamespaceAndPath("verity", "textures/entity/verity.png");

    // Ajustes: tamano de la bola y suavidad
    @Unique
    private static final float RADIUS = 0.5F;
    @Unique
    private static final int RINGS = 32;
    @Unique
    private static final int SEGMENTS = 64;

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void verity$extract(LivingEntity entity, LivingEntityRenderState state, float partialTicks, CallbackInfo ci) {
        String skin = entity instanceof Player ? VerityModClient.VERITY.get(entity.getUUID()) : null;
        state.setData(VERITY_KEY, skin != null);
        if (skin != null) {
            // Skin personalizada si ya se ha descargado; mientras tanto, la de serie
            Identifier custom = skin.startsWith("type:")
                ? Identifier.fromNamespaceAndPath("verity", "textures/block/verity_" + skin.substring(5) + ".png")
                : RemoteTextures.get(skin);
            state.setData(TEXTURE_KEY, custom != null ? custom : VERITY_TEXTURE);
        }
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("HEAD"), cancellable = true)
    private void verity$submit(LivingEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
        if (!Boolean.TRUE.equals(state.getData(VERITY_KEY))) return;
        ci.cancel();
        if (state.isInvisible) return;

        Identifier stored = state.getData(TEXTURE_KEY);
        final Identifier texture = stored != null ? stored : VERITY_TEXTURE;
        int light = state.lightCoords;
        poseStack.pushPose();
        poseStack.translate(0.0F, RADIUS, 0.0F);
        poseStack.mulPose(new Matrix4f().rotationY((float) Math.toRadians(-(state.bodyRot + state.yRot))));
        collector.submitCustomGeometry(poseStack, RenderTypes.armorCutoutNoCull(texture), (pose, buffer) -> {
            for (int i = 0; i < RINGS; i++) {
                for (int j = 0; j < SEGMENTS; j++) {
                    verity$vertex(pose, buffer, light, i, j);
                    verity$vertex(pose, buffer, light, i + 1, j);
                    verity$vertex(pose, buffer, light, i + 1, j + 1);
                    verity$vertex(pose, buffer, light, i, j + 1);
                }
            }
        });
        poseStack.popPose();
    }

    @Unique
    private static void verity$vertex(PoseStack.Pose pose, VertexConsumer buffer, int light, int ring, int segment) {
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
            .setLight(light)
            .setNormal(pose, x, y, z);
    }
}
