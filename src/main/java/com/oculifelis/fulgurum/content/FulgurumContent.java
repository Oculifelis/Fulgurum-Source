package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.registry.FulgurumAdditions;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Items, blocks and block entities added by the 1.3.0 content plan, in week order. */
public final class FulgurumContent {
    private FulgurumContent() {}

    // Week 01: Shard Grading
    public static final DeferredHolder<Item, CrystalLoupeItem> CRYSTAL_LOUPE = FulgurumAdditions.item("crystal_loupe",
        CrystalLoupeItem::new, () -> new Item.Properties().stacksTo(1).durability(128));
    public static final DeferredHolder<Block, DeviceBlock> GRADE_TRAY = FulgurumAdditions.block("grade_tray",
        p -> new DeviceBlock(p, GradeTrayBlockEntity::new, Block.box(1, 0, 1, 15, 3, 15)),
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5F).sound(SoundType.WOOD).noOcclusion());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GradeTrayBlockEntity>> GRADE_TRAY_BE =
        FulgurumAdditions.blockEntity("grade_tray", GradeTrayBlockEntity::new, GRADE_TRAY);

    // Week 02: Grounding Rods
    public static final DeferredHolder<Block, DeviceBlock> GROUND_STAKE = FulgurumAdditions.block("ground_stake",
        p -> new DeviceBlock(p, GroundStakeBlockEntity::new, Block.box(6, 0, 6, 10, 15, 10)),
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2.5F).sound(SoundType.COPPER)
            .requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GroundStakeBlockEntity>> GROUND_STAKE_BE =
        FulgurumAdditions.blockEntity("ground_stake", GroundStakeBlockEntity::new, GROUND_STAKE);
    public static final DeferredHolder<Item, InsulatedWireItem> INSULATED_WIRE = FulgurumAdditions.item("insulated_wire",
        InsulatedWireItem::new, () -> new Item.Properties().stacksTo(16));

    // Week 03: Warming Cairn
    public static final DeferredHolder<Item, HearthShardItem> HEARTH_SHARD = FulgurumAdditions.item("hearth_shard",
        HearthShardItem::new, () -> new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Block, EmberSaltstoneBlock> EMBER_SALTSTONE = FulgurumAdditions.block("ember_saltstone",
        EmberSaltstoneBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).strength(2.0F, 4.5F).sound(SoundType.CALCITE)
            .lightLevel(s -> 6).requiresCorrectToolForDrops());
    public static final DeferredHolder<Block, WarmingCairnBlock> WARMING_CAIRN = FulgurumAdditions.block("warming_cairn",
        WarmingCairnBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.5F, 6.0F).sound(SoundType.BASALT)
            .lightLevel(s -> s.hasProperty(WarmingCairnBlock.LIT) && s.getValue(WarmingCairnBlock.LIT) ? 11 : 0)
            .requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WarmingCairnBlockEntity>> WARMING_CAIRN_BE =
        FulgurumAdditions.blockEntity("warming_cairn", WarmingCairnBlockEntity::new, WARMING_CAIRN);

    // Week 04: Mortar & Pestle
    public static final DeferredHolder<Item, Item> STONE_PESTLE = FulgurumAdditions.item("stone_pestle",
        () -> new Item.Properties().durability(256));
    public static final DeferredHolder<Block, BasaltMortarBlock> BASALT_MORTAR = FulgurumAdditions.block("basalt_mortar",
        BasaltMortarBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3.0F, 6.0F).sound(SoundType.BASALT)
            .requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BasaltMortarBlockEntity>> BASALT_MORTAR_BE =
        FulgurumAdditions.blockEntity("basalt_mortar", BasaltMortarBlockEntity::new, BASALT_MORTAR);

    // Week 05: Spire Extenders
    public static final DeferredHolder<Block, SpireConduitBlock> SPIRE_CONDUIT = FulgurumAdditions.block("spire_conduit",
        SpireConduitBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(2.0F, 4.0F).sound(SoundType.CALCITE)
            .requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredHolder<Block, BrassLinkCapBlock> BRASS_LINK_CAP = FulgurumAdditions.block("brass_link_cap",
        BrassLinkCapBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(2.5F, 6.0F).sound(SoundType.COPPER)
            .requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BrassLinkCapBlockEntity>> BRASS_LINK_CAP_BE =
        FulgurumAdditions.blockEntity("brass_link_cap", BrassLinkCapBlockEntity::new, BRASS_LINK_CAP);

    // Week 06: Cairn Lenses
    public static final DeferredHolder<Item, Item> LENS_FRAME = FulgurumAdditions.item("lens_frame",
        () -> new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, Item> CAIRN_CORRIDOR_LENS = FulgurumAdditions.item("cairn_corridor_lens",
        () -> new Item.Properties().stacksTo(8));
    public static final DeferredHolder<Item, Item> CAIRN_FOCUS_RING = FulgurumAdditions.item("cairn_focus_ring",
        () -> new Item.Properties().stacksTo(8));

    // Week 07: Vitrified Ampoules
    public static final DeferredHolder<Block, net.minecraft.world.level.block.TransparentBlock> VITRIFIED_GLASS =
        FulgurumAdditions.block("vitrified_glass", net.minecraft.world.level.block.TransparentBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(1.5F, 8.0F).sound(SoundType.GLASS)
                .noOcclusion().isValidSpawn(net.minecraft.world.level.block.Blocks::never)
                .isRedstoneConductor((s, l, p) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false));
    public static final DeferredHolder<Item, Item> FUSED_GLASS_PHIAL = FulgurumAdditions.item("fused_glass_phial",
        () -> new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, VitrifiedAmpouleItem> VITRIFIED_AMPOULE = FulgurumAdditions.item("vitrified_ampoule",
        VitrifiedAmpouleItem::new, () -> new Item.Properties().stacksTo(16));

    // Week 08: Portal Cradle
    public static final DeferredHolder<Block, PortalCradleBlock> PORTAL_CRADLE = FulgurumAdditions.blockOnly("portal_cradle",
        PortalCradleBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3.0F, 1200.0F).sound(SoundType.BASALT)
            .requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredHolder<Item, PortalCradleItem> PORTAL_CRADLE_ITEM = FulgurumAdditions.item("portal_cradle",
        p -> new PortalCradleItem(PORTAL_CRADLE.get(), p),
        () -> new Item.Properties().stacksTo(1).fireResistant().useBlockDescriptionPrefix());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PortalCradleBlockEntity>> PORTAL_CRADLE_BE =
        FulgurumAdditions.blockEntity("portal_cradle", PortalCradleBlockEntity::new, PORTAL_CRADLE);
    public static final DeferredHolder<Block, CradleAnchorBlock> CRADLE_ANCHOR = FulgurumAdditions.block("cradle_anchor",
        CradleAnchorBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3.5F, 12.0F).sound(SoundType.LODESTONE)
            .requiresCorrectToolForDrops());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CradleAnchorBlockEntity>> CRADLE_ANCHOR_BE =
        FulgurumAdditions.blockEntity("cradle_anchor", CradleAnchorBlockEntity::new, CRADLE_ANCHOR);

    // Week 09: Assaying Monocle
    public static final DeferredHolder<Item, Item> SPECTACLE_STRAP = FulgurumAdditions.item("spectacle_strap",
        () -> new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, Item> ASSAYING_MONOCLE = FulgurumAdditions.item("assaying_monocle",
        () -> new Item.Properties().stacksTo(1));

    // Week 10: Salt Glaze
    public static final DeferredHolder<Block, Block> SALT_GLAZED_BRICK = FulgurumAdditions.block("salt_glazed_brick",
        Block::new, WardGlazeProps::masonry);
    public static final DeferredHolder<Block, net.minecraft.world.level.block.SlabBlock> SALT_GLAZED_SLAB =
        FulgurumAdditions.block("salt_glazed_slab", net.minecraft.world.level.block.SlabBlock::new, WardGlazeProps::masonry);
    public static final DeferredHolder<Block, net.minecraft.world.level.block.WallBlock> SALT_GLAZED_WALL =
        FulgurumAdditions.block("salt_glazed_wall", net.minecraft.world.level.block.WallBlock::new, WardGlazeProps::masonry);
    public static final DeferredHolder<Item, GlazeSlurryItem> GLAZE_SLURRY = FulgurumAdditions.item("glaze_slurry",
        GlazeSlurryItem::new, () -> new Item.Properties().stacksTo(32));

    // Week 11: Ward Gate
    public static final DeferredHolder<Block, DeviceBlock> WARD_GATE_JAMB = FulgurumAdditions.block("ward_gate_jamb",
        p -> new DeviceBlock(p, WardGateJambBlockEntity::new, Block.box(2, 0, 2, 14, 16, 14)),
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.5F, 8.0F).sound(SoundType.BASALT)
            .requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WardGateJambBlockEntity>> WARD_GATE_JAMB_BE =
        FulgurumAdditions.blockEntity("ward_gate_jamb", WardGateJambBlockEntity::new, WARD_GATE_JAMB);

    // Week 12: Fulgurite Tuning
    public static final DeferredHolder<Item, ArcForkItem> ARC_FORK = FulgurumAdditions.item("arc_fork",
        ArcForkItem::new, () -> new Item.Properties().stacksTo(1));

    // Week 13: Fieldbook Press
    public static final DeferredHolder<Block, DeviceBlock> FIELDBOOK_PRESS = FulgurumAdditions.block("fieldbook_press",
        p -> new DeviceBlock(p, FieldbookPressBlockEntity::new, net.minecraft.world.phys.shapes.Shapes.or(
            Block.box(1, 0, 1, 15, 4, 15), Block.box(1, 4, 6, 3, 15, 10), Block.box(13, 4, 6, 15, 15, 10),
            Block.box(1, 12, 5, 15, 15, 11), Block.box(7, 6, 7, 9, 12, 9), Block.box(4, 4, 4, 12, 6, 12)), true),
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F).sound(SoundType.WOOD).noOcclusion());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FieldbookPressBlockEntity>> FIELDBOOK_PRESS_BE =
        FulgurumAdditions.blockEntity("fieldbook_press", FieldbookPressBlockEntity::new, FIELDBOOK_PRESS);
    public static final DeferredHolder<Item, SpecimenSlipItem> SPECIMEN_SLIP = FulgurumAdditions.item("specimen_slip",
        SpecimenSlipItem::new, () -> new Item.Properties().stacksTo(64));
    public static final DeferredHolder<Block, SpecimenCaseBlock> SPECIMEN_CASE = FulgurumAdditions.block("specimen_case",
        SpecimenCaseBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5F).sound(SoundType.WOOD).noOcclusion());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpecimenCaseBlockEntity>> SPECIMEN_CASE_BE =
        FulgurumAdditions.blockEntity("specimen_case", SpecimenCaseBlockEntity::new, SPECIMEN_CASE);
    // Week 14: Moon-Tempered Shards
    public static final DeferredHolder<Block, DeviceBlock> LUNAR_CRUCIBLE_TRAY = FulgurumAdditions.block("lunar_crucible_tray",
        p -> new DeviceBlock(p, LunarCrucibleTrayBlockEntity::new, Block.box(1, 0, 1, 15, 4, 15)),
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.5F).sound(SoundType.BASALT)
            .requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LunarCrucibleTrayBlockEntity>> LUNAR_CRUCIBLE_TRAY_BE =
        FulgurumAdditions.blockEntity("lunar_crucible_tray", LunarCrucibleTrayBlockEntity::new, LUNAR_CRUCIBLE_TRAY);

    // Week 15: Seasoning Cellar
    public static final DeferredHolder<Block, DeviceBlock> SALT_MILL = FulgurumAdditions.block("salt_mill",
        p -> new DeviceBlock(p, SaltMillBlockEntity::new, net.minecraft.world.phys.shapes.Shapes.or(Block.box(2, 0, 2, 14, 3, 14),
            Block.box(4, 3, 4, 12, 10, 12), Block.box(3, 10, 3, 13, 13, 13), Block.box(7, 13, 7, 9, 16, 9))),
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.0F).sound(SoundType.BASALT)
            .requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SaltMillBlockEntity>> SALT_MILL_BE =
        FulgurumAdditions.blockEntity("salt_mill", SaltMillBlockEntity::new, SALT_MILL);
    public static final DeferredHolder<Block, SpiceRackBlock> SPICE_RACK = FulgurumAdditions.block("spice_rack",
        SpiceRackBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5F).sound(SoundType.WOOD).noOcclusion());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpiceRackBlockEntity>> SPICE_RACK_BE =
        FulgurumAdditions.blockEntity("spice_rack", SpiceRackBlockEntity::new, SPICE_RACK);

    // Week 16: Hollow Catcher
    public static final DeferredHolder<Block, BreatherSiphonBlock> BREATHER_SIPHON = FulgurumAdditions.block("breather_siphon",
        BreatherSiphonBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2.5F).sound(SoundType.COPPER)
            .requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BreatherSiphonBlockEntity>> BREATHER_SIPHON_BE =
        FulgurumAdditions.blockEntity("breather_siphon", BreatherSiphonBlockEntity::new, BREATHER_SIPHON);

    // Week 17: Tempered Talismans
    public static final DeferredHolder<Item, Item> BASALT_CLASP = FulgurumAdditions.item("basalt_clasp",
        () -> new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, CoreLocketItem> CORE_LOCKET = FulgurumAdditions.item("core_locket",
        CoreLocketItem::new, () -> new Item.Properties().stacksTo(1));

    // Week 18: Calcined Mortar
    public static final DeferredHolder<Block, Block> CONDUCTIVE_TILE = FulgurumAdditions.block("conductive_tile",
        Block::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(2.5F, 6.0F)
            .sound(SoundType.DEEPSLATE_TILES).requiresCorrectToolForDrops());

    // Week 19: Reaction Prism
    public static final DeferredHolder<Block, DeviceBlock> SIGNAL_PRISM = FulgurumAdditions.block("signal_prism",
        p -> new DeviceBlock(p, SignalPrismBlockEntity::new, Block.box(3, 0, 3, 13, 14, 13)),
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(2.0F).sound(SoundType.AMETHYST)
            .requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 3));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SignalPrismBlockEntity>> SIGNAL_PRISM_BE =
        FulgurumAdditions.blockEntity("signal_prism", SignalPrismBlockEntity::new, SIGNAL_PRISM);

    // Week 20: Arc Compass
    public static final DeferredHolder<Item, ArcCompassItem> ARC_COMPASS = FulgurumAdditions.item("arc_compass",
        ArcCompassItem::new, () -> new Item.Properties().stacksTo(1));

    // Week 21: Shatter Salts
    public static final DeferredHolder<Block, ShatterSaltBlock> SHATTER_SALT = FulgurumAdditions.blockOnly("shatter_salt",
        ShatterSaltBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).instabreak().noCollision().noOcclusion()
            .sound(SoundType.SAND).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY));
    public static final DeferredHolder<Item, ShatterSaltItem> SHATTER_SALT_ITEM = FulgurumAdditions.item("shatter_salt",
        p -> new ShatterSaltItem(SHATTER_SALT.get(), p),
        () -> new Item.Properties().stacksTo(32).useBlockDescriptionPrefix());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ShatterSaltBlockEntity>> SHATTER_SALT_BE =
        FulgurumAdditions.blockEntity("shatter_salt", ShatterSaltBlockEntity::new, SHATTER_SALT);

    // Week 22: Chime Resonator
    public static final DeferredHolder<Block, DeviceBlock> CRYSTAL_STRIKER_PLATE = FulgurumAdditions.block("crystal_striker_plate",
        p -> new DeviceBlock(p, CrystalStrikerPlateBlockEntity::new, Block.box(0, 0, 0, 16, 4, 16)),
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2.5F, 6.0F).sound(SoundType.COPPER)
            .requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CrystalStrikerPlateBlockEntity>> CRYSTAL_STRIKER_PLATE_BE =
        FulgurumAdditions.blockEntity("crystal_striker_plate", CrystalStrikerPlateBlockEntity::new, CRYSTAL_STRIKER_PLATE);

    // Week 23: Lightning Catcher
    public static final DeferredHolder<Block, DeviceBlock> LIGHTNING_CATCHER = FulgurumAdditions.block("lightning_catcher",
        p -> new DeviceBlock(p, LightningCatcherBlockEntity::new, Block.box(4, 0, 4, 12, 16, 12)),
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(3.5F, 12.0F).sound(SoundType.COPPER)
            .requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LightningCatcherBlockEntity>> LIGHTNING_CATCHER_BE =
        FulgurumAdditions.blockEntity("lightning_catcher", LightningCatcherBlockEntity::new, LIGHTNING_CATCHER);

    // Week 24: Core Stabilizer
    public static final DeferredHolder<Block, DeviceBlock> BASALT_PEDESTAL = FulgurumAdditions.block("basalt_pedestal",
        p -> new DeviceBlock(p, BasaltPedestalBlockEntity::new, Block.box(0, 0, 0, 16, 16, 16)),
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3.0F, 9.0F).sound(SoundType.BASALT)
            .requiresCorrectToolForDrops());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BasaltPedestalBlockEntity>> BASALT_PEDESTAL_BE =
        FulgurumAdditions.blockEntity("basalt_pedestal", BasaltPedestalBlockEntity::new, BASALT_PEDESTAL);

    // Week 25: Assayer's Kit
    public static final DeferredHolder<Item, Item> SPECIMEN_TUBE = FulgurumAdditions.item("specimen_tube",
        () -> new Item.Properties().stacksTo(16));
    public static final DeferredHolder<Item, AssayersKitItem> ASSAYERS_KIT = FulgurumAdditions.item("assayers_kit",
        AssayersKitItem::new, () -> new Item.Properties().stacksTo(1)
            .component(net.minecraft.core.component.DataComponents.CONTAINER,
                net.minecraft.world.item.component.ItemContainerContents.EMPTY));

    // Week 26: Triad Core
    public static final DeferredHolder<Block, DeviceBlock> TRIAD_CORE = FulgurumAdditions.block("triad_core",
        p -> new DeviceBlock(p, TriadCoreBlockEntity::new, Block.box(3, 0, 3, 13, 14, 13)),
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(4.0F, 12.0F).sound(SoundType.AMETHYST)
            .requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 5));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TriadCoreBlockEntity>> TRIAD_CORE_BE =
        FulgurumAdditions.blockEntity("triad_core", TriadCoreBlockEntity::new, TRIAD_CORE);

    private static final class WardGlazeProps {
        static BlockBehaviour.Properties masonry() {
            return BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(2.5F, 6.0F)
                .sound(SoundType.DEEPSLATE_TILES).requiresCorrectToolForDrops();
        }
    }

    /** Loads this class so every static entry above is queued on the registers, and starts the content handlers. */
    public static void init() {
        com.oculifelis.fulgurum.data.Rules.init();
        Grounding.init();
        Warming.init();
        PortalCradles.init();
        AssayingMonocles.init();
        WardGates.init();
        CoreLockets.init();
        SignalPrisms.init();
        ChimeResonators.init();
        LightningCatchers.init();
        FulgurumLinks.init();
    }
}
