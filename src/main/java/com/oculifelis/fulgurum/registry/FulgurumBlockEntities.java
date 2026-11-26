package com.oculifelis.fulgurum.registry;

import com.oculifelis.fulgurum.Fulgurum;
import com.oculifelis.fulgurum.world.CatcherSpireBlockEntity;
import com.oculifelis.fulgurum.world.ReactionAccentBlockEntity;
import com.oculifelis.fulgurum.world.ReactionBasinBlockEntity;
import com.oculifelis.fulgurum.world.WardingCairnBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Set;

public final class FulgurumBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Fulgurum.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CatcherSpireBlockEntity>> CATCHER_SPIRE =
        BLOCK_ENTITIES.register("catcher_spire", () -> new BlockEntityType<>(
            CatcherSpireBlockEntity::new,
            Set.of(FulgurumBlocks.CATCHER_SPIRE.get())
        ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ReactionBasinBlockEntity>> REACTION_BASIN =
        BLOCK_ENTITIES.register("reaction_basin", () -> new BlockEntityType<>(
            ReactionBasinBlockEntity::new,
            Set.of(FulgurumBlocks.REACTION_BASIN.get())
        ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WardingCairnBlockEntity>> WARDING_CAIRN =
        BLOCK_ENTITIES.register("warding_cairn", () -> new BlockEntityType<>(
            WardingCairnBlockEntity::new,
            Set.of(FulgurumBlocks.WARDING_CAIRN.get())
        ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ReactionAccentBlockEntity>> REACTION_ACCENT =
        BLOCK_ENTITIES.register("reaction_accent", () -> new BlockEntityType<>(
            ReactionAccentBlockEntity::new,
            Set.of(FulgurumBlocks.REACTION_LAMP.get(), FulgurumBlocks.INLAID_REACTION_TILE.get(),
                FulgurumBlocks.INLAID_BASALT_REACTION_TILE.get())
        ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.oculifelis.fulgurum.world.ReactionPedestalBlockEntity>> REACTION_PEDESTAL =
        BLOCK_ENTITIES.register("reaction_pedestal", () -> new BlockEntityType<>(
            com.oculifelis.fulgurum.world.ReactionPedestalBlockEntity::new,
            Set.of(FulgurumBlocks.REACTION_PEDESTAL.get())
        ));

    private FulgurumBlockEntities() {}

    public static void register(IEventBus bus) {
        BLOCK_ENTITIES.register(bus);
    }
}
