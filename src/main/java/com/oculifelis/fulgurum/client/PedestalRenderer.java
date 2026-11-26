package com.oculifelis.fulgurum.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.fulgurum.world.ReactionPedestalBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws a Reaction Pedestal's item floating above it, turning and bobbing. */
public class PedestalRenderer implements BlockEntityRenderer<ReactionPedestalBlockEntity, PedestalRenderer.State> {
    private final ItemModelResolver itemModelResolver;

    public PedestalRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public final ItemStackRenderState item = new ItemStackRenderState();
        public float time;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ReactionPedestalBlockEntity pedestal, State state, float partialTicks, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(pedestal, state, partialTicks, camera, breakProgress);
        state.item.clear();
        ItemStack item = pedestal.item();
        if (item.isEmpty()) return;
        state.time = pedestal.getLevel() == null ? 0.0F : (pedestal.getLevel().getGameTime() % 24000L) + partialTicks;
        itemModelResolver.updateForTopItem(state.item, item, ItemDisplayContext.GROUND, pedestal.getLevel(), null,
            (int) pedestal.getBlockPos().asLong());
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.item.isEmpty()) return;
        pose.pushPose();
        pose.translate(0.5D, 1.15D + Math.sin(state.time / 10.0D) * 0.06D, 0.5D);
        pose.mulPose(Axis.YP.rotationDegrees(state.time * 2.0F % 360.0F));
        pose.scale(0.9F, 0.9F, 0.9F);
        state.item.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }
}
