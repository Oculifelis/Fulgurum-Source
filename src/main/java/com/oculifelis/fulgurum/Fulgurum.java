package com.oculifelis.fulgurum;

import com.oculifelis.fulgurum.compat.FulgurumRecipeViews;
import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.mechanic.AssayingHandler;
import com.oculifelis.fulgurum.mechanic.PrismAndBandHandler;
import com.oculifelis.fulgurum.mechanic.ReactionCaptureHandler;
import com.oculifelis.fulgurum.mechanic.SeasonedFoodHandler;
import com.oculifelis.fulgurum.registry.FulgurumBlockEntities;
import com.oculifelis.fulgurum.registry.FulgurumBlocks;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import com.oculifelis.fulgurum.registry.FulgurumEffects;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import com.oculifelis.fulgurum.registry.FulgurumRecipes;
import com.oculifelis.fulgurum.world.BlockInteractionHandler;
import com.oculifelis.fulgurum.world.ChunkBlockIndex;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(Fulgurum.MODID)
public final class Fulgurum {
    public static final String MODID = "fulgurum";

    public Fulgurum(IEventBus modBus, ModContainer container) {
        FulgurumTables.init();
        FulgurumComponents.register(modBus);
        FulgurumEffects.register(modBus);
        FulgurumBlocks.register(modBus);
        FulgurumItems.register(modBus);
        FulgurumBlockEntities.register(modBus);
        com.oculifelis.fulgurum.registry.FulgurumAdditions.register(modBus);
        com.oculifelis.fulgurum.registry.FulgurumEntities.register(modBus);
        FulgurumRecipes.register(modBus);
        modBus.addListener(com.oculifelis.fulgurum.content.VitrifiedAmpoules::setup);
        modBus.addListener(com.oculifelis.fulgurum.content.ShatterSalts::setup);

        ChunkBlockIndex.init();
        BlockInteractionHandler.init();
        ReactionCaptureHandler.init();
        com.oculifelis.fulgurum.content.AssayersKits.init();
        com.oculifelis.fulgurum.content.TriadCores.init();
        PrismAndBandHandler.init();
        com.oculifelis.fulgurum.mechanic.StrikeHandler.init();
        com.oculifelis.fulgurum.mechanic.ReactionArrowHandler.init();
        SeasonedFoodHandler.init();
        AssayingHandler.init();
        com.oculifelis.fulgurum.mechanic.MonocleHandler.init();
        FulgurumRecipeViews.init();
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
