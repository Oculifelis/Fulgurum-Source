package com.oculifelis.fulgurum.registry;

import com.oculifelis.fulgurum.Fulgurum;
import com.oculifelis.fulgurum.world.CatcherSpireBlock;
import com.oculifelis.fulgurum.world.ReactionAccentBlock;
import com.oculifelis.fulgurum.world.ReactionBasinBlock;
import com.oculifelis.fulgurum.world.WardingCairnBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.WaterloggedTransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

public final class FulgurumBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, Fulgurum.MODID);
    private static final List<DeferredHolder<Item, BlockItem>> BLOCK_ITEMS = new ArrayList<>();

    // Functional blocks
    public static final DeferredHolder<Block, CatcherSpireBlock> CATCHER_SPIRE = register(
        "catcher_spire",
        CatcherSpireBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(3.0F, 6.0F).sound(SoundType.COPPER).noOcclusion()
    );

    public static final DeferredHolder<Block, ReactionBasinBlock> REACTION_BASIN = register(
        "reaction_basin",
        ReactionBasinBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(3.5F, 6.0F).sound(SoundType.DEEPSLATE).noOcclusion()
    );

    public static final DeferredHolder<Block, WardingCairnBlock> WARDING_CAIRN = register(
        "warding_cairn",
        WardingCairnBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(4.0F, 8.0F).sound(SoundType.DEEPSLATE_BRICKS).lightLevel(s -> 7).noOcclusion()
    );

    // Dynamic reaction accent blocks
    public static final DeferredHolder<Block, ReactionAccentBlock> REACTION_LAMP = register(
        "reaction_lamp",
        ReactionAccentBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(2.0F, 5.0F).sound(SoundType.GLASS).lightLevel(s -> 15)
    );

    public static final DeferredHolder<Block, ReactionAccentBlock> INLAID_REACTION_TILE = register(
        "inlaid_reaction_tile",
        ReactionAccentBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(3.0F, 6.0F).sound(SoundType.DEEPSLATE_TILES).lightLevel(s -> 6)
    );

    public static final DeferredHolder<Block, ReactionAccentBlock> INLAID_BASALT_REACTION_TILE = register(
        "inlaid_basalt_reaction_tile",
        ReactionAccentBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3.0F, 6.0F).sound(SoundType.DEEPSLATE_TILES).lightLevel(s -> 6)
    );

    // Vitrified Basalt blockset (15 blocks)
    public static final DeferredHolder<Block, Block> VITRIFIED_BASALT = registerStone("vitrified_basalt", MapColor.COLOR_BLACK, SoundType.BASALT, 2.5F, 6.0F);
    public static final DeferredHolder<Block, StairBlock> VITRIFIED_BASALT_STAIRS = registerStairs("vitrified_basalt_stairs", VITRIFIED_BASALT, MapColor.COLOR_BLACK, SoundType.BASALT, 2.5F, 6.0F);
    public static final DeferredHolder<Block, SlabBlock> VITRIFIED_BASALT_SLAB = registerSlab("vitrified_basalt_slab", MapColor.COLOR_BLACK, SoundType.BASALT, 2.5F, 6.0F);
    public static final DeferredHolder<Block, WallBlock> VITRIFIED_BASALT_WALL = registerWall("vitrified_basalt_wall", MapColor.COLOR_BLACK, SoundType.BASALT, 2.5F, 6.0F);

    public static final DeferredHolder<Block, Block> POLISHED_VITRIFIED_BASALT = registerStone("polished_vitrified_basalt", MapColor.COLOR_BLACK, SoundType.POLISHED_DEEPSLATE, 2.5F, 6.0F);
    public static final DeferredHolder<Block, StairBlock> POLISHED_VITRIFIED_BASALT_STAIRS = registerStairs("polished_vitrified_basalt_stairs", POLISHED_VITRIFIED_BASALT, MapColor.COLOR_BLACK, SoundType.POLISHED_DEEPSLATE, 2.5F, 6.0F);
    public static final DeferredHolder<Block, SlabBlock> POLISHED_VITRIFIED_BASALT_SLAB = registerSlab("polished_vitrified_basalt_slab", MapColor.COLOR_BLACK, SoundType.POLISHED_DEEPSLATE, 2.5F, 6.0F);
    public static final DeferredHolder<Block, WallBlock> POLISHED_VITRIFIED_BASALT_WALL = registerWall("polished_vitrified_basalt_wall", MapColor.COLOR_BLACK, SoundType.POLISHED_DEEPSLATE, 2.5F, 6.0F);

    public static final DeferredHolder<Block, Block> VITRIFIED_BASALT_BRICKS = registerStone("vitrified_basalt_bricks", MapColor.COLOR_BLACK, SoundType.DEEPSLATE_BRICKS, 2.5F, 6.0F);
    public static final DeferredHolder<Block, StairBlock> VITRIFIED_BASALT_BRICK_STAIRS = registerStairs("vitrified_basalt_brick_stairs", VITRIFIED_BASALT_BRICKS, MapColor.COLOR_BLACK, SoundType.DEEPSLATE_BRICKS, 2.5F, 6.0F);
    public static final DeferredHolder<Block, SlabBlock> VITRIFIED_BASALT_BRICK_SLAB = registerSlab("vitrified_basalt_brick_slab", MapColor.COLOR_BLACK, SoundType.DEEPSLATE_BRICKS, 2.5F, 6.0F);
    public static final DeferredHolder<Block, WallBlock> VITRIFIED_BASALT_BRICK_WALL = registerWall("vitrified_basalt_brick_wall", MapColor.COLOR_BLACK, SoundType.DEEPSLATE_BRICKS, 2.5F, 6.0F);

    public static final DeferredHolder<Block, Block> CRACKED_VITRIFIED_BASALT_BRICKS = registerStone("cracked_vitrified_basalt_bricks", MapColor.COLOR_BLACK, SoundType.DEEPSLATE_BRICKS, 2.5F, 6.0F);
    public static final DeferredHolder<Block, Block> CHISELED_VITRIFIED_BASALT = registerStone("chiseled_vitrified_basalt", MapColor.COLOR_BLACK, SoundType.DEEPSLATE_BRICKS, 2.5F, 6.0F);
    public static final DeferredHolder<Block, RotatedPillarBlock> VITRIFIED_BASALT_PILLAR = register(
        "vitrified_basalt_pillar",
        RotatedPillarBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.5F, 6.0F).sound(SoundType.BASALT)
    );

    // Calcined Saltstone blockset (14 blocks)
    public static final DeferredHolder<Block, Block> CALCINED_SALTSTONE = registerStone("calcined_saltstone", MapColor.TERRACOTTA_WHITE, SoundType.CALCITE, 1.8F, 4.5F);
    public static final DeferredHolder<Block, StairBlock> CALCINED_SALTSTONE_STAIRS = registerStairs("calcined_saltstone_stairs", CALCINED_SALTSTONE, MapColor.TERRACOTTA_WHITE, SoundType.CALCITE, 1.8F, 4.5F);
    public static final DeferredHolder<Block, SlabBlock> CALCINED_SALTSTONE_SLAB = registerSlab("calcined_saltstone_slab", MapColor.TERRACOTTA_WHITE, SoundType.CALCITE, 1.8F, 4.5F);
    public static final DeferredHolder<Block, WallBlock> CALCINED_SALTSTONE_WALL = registerWall("calcined_saltstone_wall", MapColor.TERRACOTTA_WHITE, SoundType.CALCITE, 1.8F, 4.5F);

    public static final DeferredHolder<Block, Block> POLISHED_CALCINED_SALTSTONE = registerStone("polished_calcined_saltstone", MapColor.TERRACOTTA_WHITE, SoundType.STONE, 1.8F, 4.5F);
    public static final DeferredHolder<Block, StairBlock> POLISHED_CALCINED_SALTSTONE_STAIRS = registerStairs("polished_calcined_saltstone_stairs", POLISHED_CALCINED_SALTSTONE, MapColor.TERRACOTTA_WHITE, SoundType.STONE, 1.8F, 4.5F);
    public static final DeferredHolder<Block, SlabBlock> POLISHED_CALCINED_SALTSTONE_SLAB = registerSlab("polished_calcined_saltstone_slab", MapColor.TERRACOTTA_WHITE, SoundType.STONE, 1.8F, 4.5F);
    public static final DeferredHolder<Block, WallBlock> POLISHED_CALCINED_SALTSTONE_WALL = registerWall("polished_calcined_saltstone_wall", MapColor.TERRACOTTA_WHITE, SoundType.STONE, 1.8F, 4.5F);

    public static final DeferredHolder<Block, Block> CALCINED_SALTSTONE_BRICKS = registerStone("calcined_saltstone_bricks", MapColor.TERRACOTTA_WHITE, SoundType.TUFF_BRICKS, 1.8F, 4.5F);
    public static final DeferredHolder<Block, StairBlock> CALCINED_SALTSTONE_BRICK_STAIRS = registerStairs("calcined_saltstone_brick_stairs", CALCINED_SALTSTONE_BRICKS, MapColor.TERRACOTTA_WHITE, SoundType.TUFF_BRICKS, 1.8F, 4.5F);
    public static final DeferredHolder<Block, SlabBlock> CALCINED_SALTSTONE_BRICK_SLAB = registerSlab("calcined_saltstone_brick_slab", MapColor.TERRACOTTA_WHITE, SoundType.TUFF_BRICKS, 1.8F, 4.5F);
    public static final DeferredHolder<Block, WallBlock> CALCINED_SALTSTONE_BRICK_WALL = registerWall("calcined_saltstone_brick_wall", MapColor.TERRACOTTA_WHITE, SoundType.TUFF_BRICKS, 1.8F, 4.5F);

    public static final DeferredHolder<Block, Block> CHISELED_CALCINED_SALTSTONE = registerStone("chiseled_calcined_saltstone", MapColor.TERRACOTTA_WHITE, SoundType.TUFF_BRICKS, 1.8F, 4.5F);
    public static final DeferredHolder<Block, RotatedPillarBlock> CALCINED_SALTSTONE_PILLAR = register(
        "calcined_saltstone_pillar",
        RotatedPillarBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(1.8F, 4.5F).sound(SoundType.CALCITE)
    );

    // Fulgurite blockset (8 blocks)
    public static final DeferredHolder<Block, Block> FULGURITE_BLOCK = registerStone("fulgurite_block", MapColor.COLOR_ORANGE, SoundType.AMETHYST, 2.2F, 5.0F);
    public static final DeferredHolder<Block, Block> FULGURITE_BRICKS = registerStone("fulgurite_bricks", MapColor.COLOR_ORANGE, SoundType.COPPER, 2.2F, 5.0F);
    public static final DeferredHolder<Block, StairBlock> FULGURITE_BRICK_STAIRS = registerStairs("fulgurite_brick_stairs", FULGURITE_BRICKS, MapColor.COLOR_ORANGE, SoundType.COPPER, 2.2F, 5.0F);
    public static final DeferredHolder<Block, SlabBlock> FULGURITE_BRICK_SLAB = registerSlab("fulgurite_brick_slab", MapColor.COLOR_ORANGE, SoundType.COPPER, 2.2F, 5.0F);
    public static final DeferredHolder<Block, WallBlock> FULGURITE_BRICK_WALL = registerWall("fulgurite_brick_wall", MapColor.COLOR_ORANGE, SoundType.COPPER, 2.2F, 5.0F);
    public static final DeferredHolder<Block, TransparentBlock> FULGURITE_GLASS = register(
        "fulgurite_glass",
        TransparentBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(1.2F, 3.0F).sound(SoundType.GLASS).noOcclusion()
            .isValidSpawn(Blocks::never).isRedstoneConductor((s, l, p) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)
    );
    public static final DeferredHolder<Block, IronBarsBlock> FULGURITE_GLASS_PANE = register(
        "fulgurite_glass_pane",
        IronBarsBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(1.2F, 3.0F).sound(SoundType.GLASS).noOcclusion()
    );
    public static final DeferredHolder<Block, WaterloggedTransparentBlock> FULGURITE_GRATE = register(
        "fulgurite_grate",
        WaterloggedTransparentBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2.5F, 5.0F).sound(SoundType.COPPER_GRATE).noOcclusion()
            .isValidSpawn(Blocks::never).isRedstoneConductor((s, l, p) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)
    );

    // 1.1.0 decor
    public static final DeferredHolder<Block, LanternBlock> FULGURITE_LANTERN = register(
        "fulgurite_lantern",
        LanternBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).forceSolidOn().strength(3.5F).sound(SoundType.LANTERN)
            .lightLevel(s -> 15).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
    );
    public static final DeferredHolder<Block, com.oculifelis.fulgurum.world.SaltstoneBrazierBlock> SALTSTONE_BRAZIER = register(
        "saltstone_brazier",
        com.oculifelis.fulgurum.world.SaltstoneBrazierBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(2.0F, 4.5F).sound(SoundType.CALCITE)
            .lightLevel(com.oculifelis.fulgurum.world.SaltstoneBrazierBlock::lightLevel).noOcclusion()
    );
    public static final DeferredHolder<Block, Block> CHISELED_FULGURITE = registerStone("chiseled_fulgurite", MapColor.COLOR_ORANGE, SoundType.COPPER, 2.2F, 5.0F);
    public static final DeferredHolder<Block, Block> VITREOUS_MOSAIC = registerStone("vitreous_mosaic", MapColor.COLOR_CYAN, SoundType.GLASS, 1.8F, 4.5F);
    public static final DeferredHolder<Block, Block> HERRINGBONE_MOSAIC = registerStone("herringbone_mosaic", MapColor.COLOR_CYAN, SoundType.GLASS, 1.8F, 4.5F);
    public static final DeferredHolder<Block, Block> DIAMOND_MOSAIC = registerStone("diamond_mosaic", MapColor.COLOR_CYAN, SoundType.GLASS, 1.8F, 4.5F);
    public static final DeferredHolder<Block, Block> SHARD_MOSAIC = registerStone("shard_mosaic", MapColor.COLOR_CYAN, SoundType.GLASS, 1.8F, 4.5F);
    public static final DeferredHolder<Block, Block> ROSETTE_MOSAIC = registerStone("rosette_mosaic", MapColor.COLOR_CYAN, SoundType.GLASS, 1.8F, 4.5F);
    public static final DeferredHolder<Block, Block> BANDED_MOSAIC = registerStone("banded_mosaic", MapColor.COLOR_CYAN, SoundType.GLASS, 1.8F, 4.5F);
    public static final DeferredHolder<Block, Block> FRAMED_MOSAIC = registerStone("framed_mosaic", MapColor.COLOR_CYAN, SoundType.GLASS, 1.8F, 4.5F);
    public static final DeferredHolder<Block, Block> FRAMED_MOSAIC_2 = registerStone("framed_mosaic_2", MapColor.COLOR_CYAN, SoundType.GLASS, 1.8F, 4.5F);
    public static final DeferredHolder<Block, Block> FRAMED_MOSAIC_3 = registerStone("framed_mosaic_3", MapColor.COLOR_CYAN, SoundType.GLASS, 1.8F, 4.5F);
    public static final DeferredHolder<Block, Block> FRAMED_MOSAIC_4 = registerStone("framed_mosaic_4", MapColor.COLOR_CYAN, SoundType.GLASS, 1.8F, 4.5F);
    public static final DeferredHolder<Block, Block> GLAZED_MOSAIC = registerStone("glazed_mosaic", MapColor.COLOR_CYAN, SoundType.GLASS, 1.8F, 4.5F);
    public static final DeferredHolder<Block, IronBarsBlock> CRYSTAL_LATTICE = register(
        "crystal_lattice",
        IronBarsBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2.5F, 5.0F).sound(SoundType.AMETHYST).noOcclusion()
    );
    public static final DeferredHolder<Block, IronBarsBlock> WOVEN_CRYSTAL_LATTICE = register(
        "woven_crystal_lattice",
        IronBarsBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2.5F, 5.0F).sound(SoundType.AMETHYST).noOcclusion()
    );
    public static final DeferredHolder<Block, IronBarsBlock> HONEYCOMB_CRYSTAL_LATTICE = register(
        "honeycomb_crystal_lattice",
        IronBarsBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2.5F, 5.0F).sound(SoundType.AMETHYST).noOcclusion()
    );
    public static final DeferredHolder<Block, com.oculifelis.fulgurum.world.ReactionPedestalBlock> REACTION_PEDESTAL = register(
        "reaction_pedestal",
        com.oculifelis.fulgurum.world.ReactionPedestalBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(2.0F, 6.0F).sound(SoundType.CALCITE).noOcclusion()
    );

    private FulgurumBlocks() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
    }

    public static List<DeferredHolder<Item, BlockItem>> blockItems() {
        return Collections.unmodifiableList(BLOCK_ITEMS);
    }

    private static DeferredHolder<Block, Block> registerStone(String name, MapColor color, SoundType sound, float destroy, float blast) {
        return register(name, Block::new, () -> BlockBehaviour.Properties.of().mapColor(color).strength(destroy, blast).sound(sound));
    }

    private static DeferredHolder<Block, StairBlock> registerStairs(String name, DeferredHolder<Block, Block> base, MapColor color, SoundType sound, float destroy, float blast) {
        return register(name, props -> new StairBlock(base.get().defaultBlockState(), props),
            () -> BlockBehaviour.Properties.of().mapColor(color).strength(destroy, blast).sound(sound));
    }

    private static DeferredHolder<Block, SlabBlock> registerSlab(String name, MapColor color, SoundType sound, float destroy, float blast) {
        return register(name, SlabBlock::new, () -> BlockBehaviour.Properties.of().mapColor(color).strength(destroy, blast).sound(sound));
    }

    private static DeferredHolder<Block, WallBlock> registerWall(String name, MapColor color, SoundType sound, float destroy, float blast) {
        return register(name, WallBlock::new, () -> BlockBehaviour.Properties.of().mapColor(color).strength(destroy, blast).sound(sound));
    }

    private static <B extends Block> DeferredHolder<Block, B> register(
        String name,
        Function<BlockBehaviour.Properties, B> factory,
        Supplier<BlockBehaviour.Properties> propsSupplier
    ) {
        Identifier id = Fulgurum.id(name);
        DeferredHolder<Block, B> block = BLOCKS.register(name, () -> factory.apply(
            propsSupplier.get().setId(ResourceKey.create(Registries.BLOCK, id))
        ));
        DeferredHolder<Item, BlockItem> item = FulgurumItems.ITEMS.register(name, () -> new BlockItem(
            block.get(),
            new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).useBlockDescriptionPrefix()
        ));
        BLOCK_ITEMS.add(item);
        return block;
    }
}
