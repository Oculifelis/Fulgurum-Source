package com.oculifelis.fulgurum;

import com.fundamentum.thrown.ThrownWeaponRenderer;
import com.oculifelis.fulgurum.client.AccentTint;
import com.oculifelis.fulgurum.client.ElementTint;
import com.oculifelis.fulgurum.registry.FulgurumEntities;
import com.oculifelis.fulgurum.client.ReactionTint;
import com.oculifelis.fulgurum.registry.FulgurumBlocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

import java.util.List;

@Mod(value = Fulgurum.MODID, dist = Dist.CLIENT)
public final class FulgurumClient {
    public FulgurumClient(IEventBus modBus, ModContainer container) {
        modBus.addListener(FulgurumClient::itemTints);
        modBus.addListener(FulgurumClient::blockTints);
        modBus.addListener(FulgurumClient::renderers);
        modBus.addListener(FulgurumClient::layers);
    }

    private static void layers(net.neoforged.neoforge.client.event.RegisterGuiLayersEvent event) {
        event.registerAbove(net.neoforged.neoforge.client.gui.VanillaGuiLayers.CROSSHAIR, Fulgurum.id("assaying_monocle"),
            com.oculifelis.fulgurum.client.MonocleOverlay::render);
    }

    private static void itemTints(RegisterColorHandlersEvent.ItemTintSources event) {
        event.register(Fulgurum.id("reaction"), ReactionTint.MAP_CODEC);
        event.register(Fulgurum.id("element"), ElementTint.MAP_CODEC);
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(FulgurumEntities.AMPOULE.get(), ctx -> new ThrownWeaponRenderer<>(ctx, "tumble", 36F));
        event.registerBlockEntityRenderer(com.oculifelis.fulgurum.registry.FulgurumBlockEntities.REACTION_PEDESTAL.get(),
            com.oculifelis.fulgurum.client.PedestalRenderer::new);
        event.registerBlockEntityRenderer(com.oculifelis.fulgurum.content.FulgurumContent.GRADE_TRAY_BE.get(),
            com.oculifelis.fulgurum.client.GradeTrayRenderer::new);
    }

    private static void blockTints(RegisterColorHandlersEvent.BlockTintSources event) {
        event.register(List.of(new AccentTint(false), new AccentTint(true)),
            FulgurumBlocks.REACTION_LAMP.get(), FulgurumBlocks.INLAID_REACTION_TILE.get(),
            FulgurumBlocks.INLAID_BASALT_REACTION_TILE.get());
    }
}
