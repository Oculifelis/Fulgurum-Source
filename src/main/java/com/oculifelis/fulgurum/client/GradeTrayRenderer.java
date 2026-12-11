package com.oculifelis.fulgurum.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.fulgurum.content.GradeTrayBlockEntity;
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

/** Lays the Grade Tray's shards flat in two rows of three. */
public class GradeTrayRenderer implements BlockEntityRenderer<GradeTrayBlockEntity, GradeTrayRenderer.State> {
    private final ItemModelResolver itemModelResolver;

    public GradeTrayRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public final ItemStackRenderState[] items = new ItemStackRenderState[GradeTrayBlockEntity.SLOTS];

        public State() {
            for (int i = 0; i < items.length; i++) items[i] = new ItemStackRenderState();
        }
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(GradeTrayBlockEntity tray, State state, float partialTicks, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tray, state, partialTicks, camera, breakProgress);
        for (int i = 0; i < GradeTrayBlockEntity.SLOTS; i++) {
            state.items[i].clear();
            ItemStack item = tray.slot(i);
            if (!item.isEmpty()) {
                itemModelResolver.updateForTopItem(state.items[i], item, ItemDisplayContext.FIXED, tray.getLevel(), null,
                    (int) tray.getBlockPos().asLong() + i);
            }
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        for (int i = 0; i < GradeTrayBlockEntity.SLOTS; i++) {
            if (state.items[i].isEmpty()) continue;
            int col = i % 3;
            int row = i / 3;
            pose.pushPose();
            pose.translate(0.25D + col * 0.25D, 0.14D, 0.33D + row * 0.34D);
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            pose.scale(0.3F, 0.3F, 0.3F);
            state.items[i].submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
    }
}
