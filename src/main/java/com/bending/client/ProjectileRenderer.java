package com.bending.client;

import com.bending.entity.BendingProjectile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class ProjectileRenderer extends EntityRenderer<BendingProjectile> {
    public ProjectileRenderer(EntityRendererProvider.Context ctx) { super(ctx); }

    @Override
    public void render(BendingProjectile e, float yaw, float partial, PoseStack pose, MultiBufferSource buffer, int light) {
        float age = e.tickCount + partial;
        if (e.isDragon() || e.kind() == BendingProjectile.SLASH) {
            Vec3 v = e.getDeltaMovement();
            pose.pushPose();
            pose.translate(0, 0.3, 0);
            pose.mulPose(Axis.YP.rotationDegrees((float) (Mth.atan2(v.x, v.z) * Mth.RAD_TO_DEG)));
            pose.mulPose(Axis.XP.rotationDegrees((float) (-Mth.atan2(v.y, v.horizontalDistance()) * Mth.RAD_TO_DEG)));
            if (e.isDragon()) dragon(e.kind() == BendingProjectile.FIRE_DRAGON, age, pose, buffer);
            else slash(pose, buffer);
            pose.popPose();
            return;
        }
        BlockState state;
        pose.pushPose();
        pose.translate(0, 0.3, 0);
        if (e.kind() == BendingProjectile.ICE) {
            Vec3 v = e.getDeltaMovement();
            pose.mulPose(Axis.YP.rotationDegrees((float) (Mth.atan2(v.x, v.z) * Mth.RAD_TO_DEG)));
            pose.mulPose(Axis.XP.rotationDegrees((float) (-Mth.atan2(v.y, v.horizontalDistance()) * Mth.RAD_TO_DEG)));
            pose.scale(0.25f, 0.25f, 1.2f);
            state = Blocks.PACKED_ICE.defaultBlockState();
        } else {
            pose.mulPose(Axis.YP.rotationDegrees(age * 20));
            pose.mulPose(Axis.XP.rotationDegrees(age * 27));
            float s = e.kind() == BendingProjectile.ROCK ? 0.9f : 0.5f;
            pose.scale(s, s, s);
            state = (e.kind() == BendingProjectile.ROCK ? Blocks.COBBLESTONE : Blocks.MAGMA_BLOCK).defaultBlockState();
            if (e.kind() == BendingProjectile.FIRE) light = 0xF000F0;
        }
        pose.translate(-0.5, -0.5, -0.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, pose, buffer, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(e, yaw, partial, pose, buffer, light);
    }

    /** +Z es el frente. Cabeza con cuernos y mandibula, cuerpo serpenteante y cola. */
    private void dragon(boolean fire, float age, PoseStack pose, MultiBufferSource buffer) {
        BlockState skin = (fire ? Blocks.MAGMA_BLOCK : Blocks.BLUE_ICE).defaultBlockState();
        BlockState glow = (fire ? Blocks.SHROOMLIGHT : Blocks.SEA_LANTERN).defaultBlockState();
        BlockState horn = (fire ? Blocks.GOLD_BLOCK : Blocks.PACKED_ICE).defaultBlockState();
        float jaw = 0.12f + 0.1f * Mth.sin(age * 0.8f);
        cube(pose, buffer, skin, 0, 0.1f, 0.2f, 1.0f, 0.7f, 1.0f);      // craneo
        cube(pose, buffer, skin, 0, 0.05f, 1.0f, 0.65f, 0.4f, 0.7f);    // hocico
        cube(pose, buffer, glow, 0, -0.3f - jaw, 0.85f, 0.55f, 0.18f, 0.85f);
        for (int side = -1; side <= 1; side += 2) {
            cube(pose, buffer, glow, side * 0.46f, 0.28f, 0.55f, 0.18f, 0.18f, 0.18f);   // ojos
            cube(pose, buffer, horn, side * 0.35f, 0.6f, -0.05f, 0.14f, 0.5f, 0.14f);
            cube(pose, buffer, horn, side * 0.4f, 0.9f, -0.3f, 0.12f, 0.14f, 0.45f);
            cube(pose, buffer, horn, side * 0.75f, 0, 0.6f, 0.7f, 0.05f, 0.05f);          // bigotes
        }
        int segments = Math.min(16, (int) (age * 1.5f));
        for (int i = 1; i <= segments; i++) {
            float x = Mth.sin(age * 0.6f - i * 0.55f) * Math.min(1f, i * 0.2f) * 0.7f;
            float y = Mth.cos(age * 0.6f - i * 0.55f) * Math.min(1f, i * 0.2f) * 0.3f;
            float size = 0.75f - i * 0.032f;
            float z = -0.45f - i * 0.45f;
            cube(pose, buffer, i % 3 == 0 ? glow : skin, x, y, z, size, size, 0.55f);
            if (i % 2 == 0) cube(pose, buffer, horn, x, y + size * 0.65f, z, 0.08f, size * 0.5f, 0.2f);
        }
    }

    private void slash(PoseStack pose, MultiBufferSource buffer) {
        BlockState glass = Blocks.WHITE_STAINED_GLASS.defaultBlockState();
        for (int i = -6; i <= 6; i++)
            cube(pose, buffer, glass, i * 0.22f, 0, -i * i * 0.03f, 0.24f, 0.07f, 0.55f - Math.abs(i) * 0.07f);
    }

    private void cube(PoseStack pose, MultiBufferSource buffer, BlockState state,
                      float x, float y, float z, float w, float h, float d) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale(w, h, d);
        pose.translate(-0.5, -0.5, -0.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, pose, buffer, 0xF000F0, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(BendingProjectile e) { return InventoryMenu.BLOCK_ATLAS; }
}
