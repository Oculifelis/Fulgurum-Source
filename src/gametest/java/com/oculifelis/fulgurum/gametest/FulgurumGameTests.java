package com.oculifelis.fulgurum.gametest;

import com.fundamentum.attribute.StatAttributes;
import com.fundamentum.climate.Climate;
import com.fundamentum.damage.SharedDamage;
import com.fundamentum.element.ElementAuras;
import com.fundamentum.element.ElementEvents;
import com.fundamentum.element.ElementReactions;
import com.fundamentum.element.ElementRef;
import com.fundamentum.food.Food;
import com.fundamentum.food.FoodValues;
import com.fundamentum.port.FVanilla;
import com.fundamentum.slots.Slots;
import com.oculifelis.fulgurum.Fulgurum;
import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.data.ReactionEntry;
import com.oculifelis.fulgurum.data.StrikeRule;
import com.oculifelis.fulgurum.mechanic.ReactionArrowHandler;
import com.oculifelis.fulgurum.mechanic.StrikeHandler;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import com.oculifelis.fulgurum.registry.FulgurumBlocks;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import com.oculifelis.fulgurum.registry.FulgurumEffects;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import com.oculifelis.fulgurum.world.CatcherSpireBlockEntity;
import com.oculifelis.fulgurum.world.ChunkBlockIndex;
import com.oculifelis.fulgurum.world.ReactionBasinBlockEntity;
import com.oculifelis.fulgurum.world.ReactionPedestalBlockEntity;
import com.oculifelis.fulgurum.world.WardingCairnBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.common.util.FakePlayer;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Server GameTests. Each test gets its own environment so tests run one batch at a time; the spire and cairn
 * indexes are global, and parallel tests would see each other's blocks.
 */
@EventBusSubscriber(modid = Fulgurum.MODID)
public final class FulgurumGameTests {
    private static final String FIRE = "#fundamentum:element/fire";
    private static final String WATER = "#fundamentum:element/water";
    private static final String ICE = "#fundamentum:element/ice";
    private static final String ELECTRIC = "#fundamentum:element/electric";
    private static final Identifier OVERLOAD = Identifier.fromNamespaceAndPath("fundamentum", "overload");
    private static final Identifier MELT = Identifier.fromNamespaceAndPath("fundamentum", "melt");

    private static final Map<String, Test> TESTS = new LinkedHashMap<>();

    private record Test(Consumer<GameTestHelper> body, int maxTicks, String structure) {
        Test(Consumer<GameTestHelper> body, int maxTicks) {
            this(body, maxTicks, "empty");
        }
    }

    static {
        TESTS.put("reactions_loaded", new Test(FulgurumGameTests::reactionsLoaded, 40));
        TESTS.put("basin_precipitation", new Test(FulgurumGameTests::basinPrecipitation, 40));
        TESTS.put("basin_transmutation", new Test(FulgurumGameTests::basinTransmutation, 40));
        TESTS.put("basin_climate_priming", new Test(FulgurumGameTests::basinClimatePriming, 40));
        TESTS.put("spire_capture", new Test(FulgurumGameTests::spireCapture, 200));
        TESTS.put("rod_capture", new Test(FulgurumGameTests::rodCapture, 60));
        TESTS.put("cairn_scaling", new Test(FulgurumGameTests::cairnScaling, 40, "cairn_field"));
        TESTS.put("prism_effect", new Test(FulgurumGameTests::prismEffect, 40));
        TESTS.put("grounding_band", new Test(FulgurumGameTests::groundingBand, 40));
        TESTS.put("seasoned_food", new Test(FulgurumGameTests::seasonedFood, 40));
        TESTS.put("tasters_charm", new Test(FulgurumGameTests::tastersCharm, 40));
        TESTS.put("portal_crafting", new Test(FulgurumGameTests::portalCrafting, 200));
        TESTS.put("thaumaturge_reagents", new Test(FulgurumGameTests::thaumaturgeReagents, 40));
        TESTS.put("crucible_double_yield", new Test(FulgurumGameTests::crucibleDoubleYield, 40));
        TESTS.put("crucible_batch", new Test(FulgurumGameTests::crucibleBatch, 40));
        TESTS.put("moon_shard_bonus", new Test(FulgurumGameTests::moonShardBonus, 40));
        TESTS.put("pedestal_radius", new Test(FulgurumGameTests::pedestalRadius, 40));
        TESTS.put("strike_vein", new Test(FulgurumGameTests::strikeVein, 40));
        TESTS.put("strike_needs_spire", new Test(FulgurumGameTests::strikeNeedsSpire, 40));
        TESTS.put("strike_basin_bonus", new Test(FulgurumGameTests::strikeBasinBonus, 40));
        TESTS.put("cairn_chain", new Test(FulgurumGameTests::cairnChain, 40));
        TESTS.put("reaction_arrow", new Test(FulgurumGameTests::reactionArrow, 40));
        TESTS.put("discordant_capture_bonus", new Test(FulgurumGameTests::discordantCaptureBonus, 40));
        TESTS.put("spire_bell_echo", new Test(FulgurumGameTests::spireBellEcho, 40));
    }

    private FulgurumGameTests() {}

    @SubscribeEvent
    public static void registerFunctions(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, helper ->
            TESTS.forEach((name, test) -> helper.register(Fulgurum.id(name), test.body())));
    }

    @SubscribeEvent
    public static void registerTests(RegisterGameTestsEvent event) {
        TESTS.forEach((name, test) -> {
            Holder<TestEnvironmentDefinition<?>> env =
                event.registerEnvironment(Fulgurum.id("env_" + name), new TestEnvironmentDefinition.AllOf(List.of()));
            event.registerTest(Fulgurum.id(name), new FunctionGameTestInstance(
                ResourceKey.create(Registries.TEST_FUNCTION, Fulgurum.id(name)),
                new TestData<>(env, Fulgurum.id(test.structure()), test.maxTicks(), 0, true)));
        });
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) helper.fail(message);
    }

    private static void near(GameTestHelper helper, double actual, double expected, String what) {
        check(helper, Math.abs(actual - expected) < 0.01, what + ": expected " + expected + ", got " + actual);
    }

    // --- data ---

    private static void reactionsLoaded(GameTestHelper helper) {
        int count = FulgurumTables.allReactions().size();
        check(helper, count == 11, "expected 11 reactions, got " + count);
        for (String r : List.of("blight", "detonate", "electrocute", "freeze", "melt", "overload", "quench",
                "shatter", "smother", "soul_rend", "vaporize")) {
            check(helper, FulgurumTables.reaction(Identifier.fromNamespaceAndPath("fundamentum", r)) != null, "missing reaction " + r);
        }
        helper.succeed();
    }

    // --- basin ---

    private static ReactionBasinBlockEntity basin(GameTestHelper helper, BlockPos rel, boolean roofed) {
        helper.setBlock(rel.below(), Blocks.STONE);
        helper.setBlock(rel, FulgurumBlocks.REACTION_BASIN.get());
        if (roofed) helper.setBlock(rel.above(2), Blocks.STONE);
        return helper.getBlockEntity(rel, ReactionBasinBlockEntity.class);
    }

    private static void basinPrecipitation(GameTestHelper helper) {
        ReactionBasinBlockEntity basin = basin(helper, new BlockPos(1, 2, 1), true);
        basin.prime(FIRE, 2);
        check(helper, FIRE.equals(basin.primedElement()) && basin.charges() == 2, "basin did not prime with fire");
        ItemStack out = basin.introduceElement(ELECTRIC);
        check(helper, out.is(FulgurumItems.REACTION_SHARD.get()), "expected a shard, got " + out);
        check(helper, OVERLOAD.equals(FulgurumItems.reactionId(out)), "shard reaction was " + FulgurumItems.reactionId(out));
        check(helper, basin.charges() == 1, "expected 1 charge left, got " + basin.charges());
        helper.succeed();
    }

    private static void basinTransmutation(GameTestHelper helper) {
        ReactionBasinBlockEntity basin = basin(helper, new BlockPos(1, 2, 1), true);
        check(helper, basin.placeHeldItem(new ItemStack(Items.BASALT)), "basin refused basalt");
        basin.prime(ICE, 1);
        ItemStack out = basin.introduceElement(FIRE);
        check(helper, out.is(FulgurumBlocks.VITRIFIED_BASALT.get().asItem()) && out.getCount() == 4,
            "expected 4 vitrified basalt, got " + out);
        check(helper, !basin.hasHeldItem(), "held basalt was not used up");
        check(helper, basin.primedElement().isBlank(), "last charge did not clear the prime");
        helper.succeed();
    }

    /** A basin inside a built Vitreous Crucible frame (layer 0 under the basin, pillars at the basin's corners). */
    private static ReactionBasinBlockEntity crucible(GameTestHelper helper, BlockPos rel) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos floor = rel.offset(dx, -1, dz);
                boolean corner = dx != 0 && dz != 0;
                if (dx == 0 && dz == 0) helper.setBlock(floor, FulgurumBlocks.CHISELED_VITRIFIED_BASALT.get());
                else if (corner) helper.setBlock(floor, FulgurumBlocks.VITRIFIED_BASALT_BRICKS.get());
                else helper.setBlock(floor, FulgurumBlocks.FULGURITE_GRATE.get());
                if (corner) helper.setBlock(rel.offset(dx, 0, dz), FulgurumBlocks.CALCINED_SALTSTONE_PILLAR.get());
            }
        }
        helper.setBlock(rel, FulgurumBlocks.REACTION_BASIN.get());
        helper.setBlock(rel.above(2), Blocks.STONE);
        return helper.getBlockEntity(rel, ReactionBasinBlockEntity.class);
    }

    private static void crucibleDoubleYield(GameTestHelper helper) {
        ReactionBasinBlockEntity basin = crucible(helper, new BlockPos(2, 2, 2));
        check(helper, basin.crucibleFormed(), "crucible frame was not recognised");
        basin.prime(FIRE, 2);
        ItemStack out = basin.introduceElement(ELECTRIC);
        check(helper, out.is(FulgurumItems.REACTION_SHARD.get()) && out.getCount() == 2,
            "expected 2 overload shards from a formed crucible, got " + out);
        ReactionBasinBlockEntity bare = basin(helper, new BlockPos(6, 2, 2), true);
        check(helper, !bare.crucibleFormed(), "a bare basin counted as a crucible");
        helper.succeed();
    }

    private static void crucibleBatch(GameTestHelper helper) {
        ReactionBasinBlockEntity basin = crucible(helper, new BlockPos(2, 2, 2));
        for (int i = 0; i < 8; i++) {
            check(helper, basin.placeHeldItem(new ItemStack(FulgurumBlocks.FULGURITE_BRICKS.get())), "crucible refused brick " + (i + 1));
        }
        check(helper, !basin.placeHeldItem(new ItemStack(FulgurumBlocks.FULGURITE_BRICKS.get())), "crucible took a ninth brick");
        check(helper, basin.heldCount() == 8, "expected 8 held, got " + basin.heldCount());
        basin.prime(FIRE, 1);
        ItemStack out = basin.introduceElement(ELECTRIC);
        check(helper, out.is(FulgurumBlocks.CHISELED_FULGURITE.get().asItem()) && out.getCount() == 16,
            "expected 16 chiseled fulgurite, got " + out);
        check(helper, !basin.hasHeldItem(), "batch did not use up the held bricks");
        helper.succeed();
    }

    private static volatile boolean forcedNight;

    static {
        com.fundamentum.moon.Moons.registerNight(level -> forcedNight);
    }

    private static void moonShardBonus(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ReactionBasinBlockEntity basin = basin(helper, new BlockPos(1, 2, 1), true);
        forcedNight = true;
        try {
            check(helper, com.fundamentum.moon.Moons.raise(level, "fundamentum:psychedelic"), "psychedelic moon is not loaded");
            check(helper, FulgurumTables.moonBonus(level).map(b -> b.shardYieldMultiplier() == 2.0).orElse(false),
                "psychedelic moon bonus was " + FulgurumTables.moonBonus(level));
            basin.prime(FIRE, 2);
            ItemStack out = basin.introduceElement(ELECTRIC);
            check(helper, out.is(FulgurumItems.REACTION_SHARD.get()) && out.getCount() == 2,
                "expected 2 shards under the psychedelic moon, got " + out);
        } finally {
            com.fundamentum.moon.Moons.clear(level);
            forcedNight = false;
        }
        check(helper, FulgurumTables.moonBonus(level).isEmpty(), "moon bonus stayed after the moon was cleared");
        ItemStack after = basin.introduceElement(ELECTRIC);
        check(helper, after.getCount() == 1, "expected 1 shard with no moon, got " + after);
        helper.succeed();
    }

    private static void basinClimatePriming(GameTestHelper helper) {
        BlockPos rel = new BlockPos(1, 2, 1);
        ReactionBasinBlockEntity basin = basin(helper, rel, false);
        helper.setBlock(rel.east(), Blocks.MAGMA_BLOCK);
        BlockPos abs = helper.absolutePos(rel);
        double temp = Climate.temperature(helper.getLevel(), abs);
        check(helper, helper.getLevel().canSeeSky(abs.above()), "basin cannot see the sky");
        ItemStack out = basin.introduceElement(ELECTRIC);
        check(helper, OVERLOAD.equals(FulgurumItems.reactionId(out)),
            "open-air basin by magma made " + out + " (temperature " + temp + ")");
        check(helper, basin.primedElement().isBlank() && basin.charges() == 0, "climate priming spent or stored charges");
        helper.succeed();
    }

    private static ItemStack thaumStack(String id) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(Identifier.parse(id))
            .map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    /** With Thaumaturge loaded: crystals and phials prime the basin; without it the compat reagents match nothing. */
    private static void thaumaturgeReagents(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        boolean loaded = net.neoforged.fml.ModList.get().isLoaded("thaumaturge");
        long compat = FulgurumTables.BASIN_REAGENTS.entries().values().stream()
            .filter(r -> r.items().ids().stream().anyMatch(i -> i.getNamespace().equals("thaumaturge")))
            .count();
        if (!loaded) {
            check(helper, compat == 0, compat + " Thaumaturge reagents matched items with Thaumaturge absent");
            helper.succeed();
            return;
        }
        check(helper, compat == 22, "expected 22 Thaumaturge reagents, got " + compat);
        record Case(String desc, ItemStack stack, String element, boolean remainder) {}
        List<Case> cases = new java.util.ArrayList<>();
        cases.add(new Case("aer crystal", thaumStack("thaumaturge:crystal_aer"), ELECTRIC, false));
        for (var reagent : FulgurumTables.BASIN_REAGENTS.entries().values()) {
            if (reagent.component().isEmpty()) continue;
            List<ItemStack> shown = reagent.displayStacks(registries);
            check(helper, shown.size() == 1, "reagent for " + reagent.component().get().contains() + " showed " + shown);
            cases.add(new Case(reagent.component().get().type() + " " + reagent.component().get().contains(),
                shown.get(0), reagent.element(), reagent.remainder().isPresent()));
        }
        for (Case c : cases) {
            var found = FulgurumTables.findReagent(c.stack(), registries);
            check(helper, found.isPresent(), "no reagent for " + c.desc());
            check(helper, found.get().element().equals(c.element()),
                c.desc() + " primed " + found.get().element() + ", expected " + c.element());
            check(helper, found.get().remainderStack().isEmpty() != c.remainder(), c.desc() + " remainder wrong");
        }
        ItemStack emptyPhial = thaumStack("thaumaturge:phial");
        check(helper, FulgurumTables.findReagent(emptyPhial, registries).isEmpty(), "an empty phial primed the basin");

        ReactionBasinBlockEntity basin = basin(helper, new BlockPos(1, 2, 1), true);
        ItemStack ignisPhial = cases.stream().filter(c -> c.desc().equals("thaumaturge:aspects thaumaturge:ignis"))
            .findFirst().orElseThrow().stack();
        var reagent = FulgurumTables.findReagent(ignisPhial, registries).orElseThrow();
        basin.prime(reagent.element(), reagent.charges());
        ItemStack out = basin.introduceElement(ELECTRIC);
        check(helper, OVERLOAD.equals(FulgurumItems.reactionId(out)), "ignis phial then electric made " + out);

        var aspects = net.neoforged.neoforge.registries.RegistryManager.getDataMap(
            Registries.ITEM, Identifier.parse("thaumaturge:base_aspects"));
        check(helper, aspects != null, "Thaumaturge aspect data map not registered");
        for (var item : List.of(FulgurumItems.REACTION_SHARD.get(), FulgurumBlocks.REACTION_BASIN.get().asItem(),
                FulgurumBlocks.VITRIFIED_BASALT.get().asItem())) {
            check(helper, item.builtInRegistryHolder().getData(aspects) != null, "no aspects on " + item);
        }
        helper.succeed();
    }

    // --- capture ---

    private static void applyAura(Zombie zombie, String element) {
        ElementRef ref = ElementRef.parse(element);
        ElementAuras.apply(zombie, ref, new ElementAuras.AuraDef(Optional.of(ref), 1.0F, 200, 0.0F, 3, 0.0F), null);
    }

    private static void spireCapture(GameTestHelper helper) {
        BlockPos spireRel = new BlockPos(1, 3, 1);
        helper.setBlock(spireRel.below(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        helper.setBlock(spireRel, FulgurumBlocks.CATCHER_SPIRE.get());
        CatcherSpireBlockEntity spire = helper.getBlockEntity(spireRel, CatcherSpireBlockEntity.class);
        ServerLevel level = helper.getLevel();
        BlockPos spireAbs = helper.absolutePos(spireRel);
        check(helper, ChunkBlockIndex.SPIRES.findWithin(level, spireAbs, 0).contains(spireAbs), "spire not in the chunk index");

        Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(4, 2, 4));
        applyAura(zombie, FIRE);
        DamageSource electric = SharedDamage.source(level, SharedDamage.ELECTRIC);
        FVanilla.hurt(zombie, electric, 2.0F);

        check(helper, !spire.isEmpty() && OVERLOAD.equals(spire.storedReaction()),
            "spire did not capture the reaction (stored " + spire.storedReaction() + " x" + spire.storedCount() + ")");
        int signal = level.getBlockState(spireAbs).getAnalogOutputSignal(level, spireAbs, Direction.NORTH);
        check(helper, signal > 0, "spire gave no comparator signal");

        BlockPos hopperAbs = helper.absolutePos(spireRel.below());
        helper.succeedWhen(() -> {
            check(helper, spire.isEmpty(), "hopper has not pulled the shard yet");
            ItemStack pulled = ((net.minecraft.world.Container) level.getBlockEntity(hopperAbs)).getItem(0);
            check(helper, pulled.is(FulgurumItems.REACTION_SHARD.get()) && OVERLOAD.equals(FulgurumItems.reactionId(pulled)),
                "hopper holds " + pulled);
            helper.setBlock(spireRel, Blocks.AIR);
            check(helper, !ChunkBlockIndex.SPIRES.findWithin(level, spireAbs, 0).contains(spireAbs), "removed spire left in index");
        });
    }

    /**
     * A player that is never added to the player list. The mock player from GameTestHelper joins the server, and
     * Curios then tries to sync its slots over a connection that never negotiated the Curios channel.
     */
    static ServerPlayer testPlayer(GameTestHelper helper) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "fulgurum_test"));
        net.minecraft.world.phys.Vec3 at = helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2, 1.5));
        player.setPos(at.x, at.y, at.z);
        // It never joins the level, so Curios has not laid out its slots yet.
        top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).ifPresent(inv -> {
            if (inv.getCurios().isEmpty()) inv.reset();
        });
        return player;
    }

    private static void rodCapture(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = testPlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FulgurumItems.FULGURITE_ROD.get()));
        Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(2, 2, 2));
        applyAura(zombie, FIRE);
        FVanilla.hurt(zombie, SharedDamage.source(level, SharedDamage.ELECTRIC, player), 2.0F);
        boolean got = false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(FulgurumItems.REACTION_SHARD.get()) && OVERLOAD.equals(FulgurumItems.reactionId(s))) got = true;
        }
        check(helper, got, "rod holder did not get an overload shard");
        player.discard();
        helper.succeed();
    }

    // --- reaction scaling ---

    private static float postReaction(GameTestHelper helper, Zombie target, DamageSource source, float amount) {
        ElementReactions.Reaction reaction = ElementReactions.TABLE.get(OVERLOAD);
        check(helper, reaction != null, "fundamentum:overload is not loaded");
        ElementEvents.Reaction event = new ElementEvents.Reaction(OVERLOAD, reaction, target, source,
            new ElementAuras.Aura(FIRE, 1.0F, 1, 0L, 200L, 0.0F), amount, 0);
        NeoForge.EVENT_BUS.post(event);
        return event.getAmount();
    }

    private static void cairnScaling(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // Keep the target beyond the 32-block reach of cairns in neighboring test structures.
        BlockPos cairnRel = new BlockPos(1, 44, 1);
        helper.setBlock(cairnRel.below(), Blocks.STONE);
        helper.setBlock(cairnRel, FulgurumBlocks.WARDING_CAIRN.get());
        WardingCairnBlockEntity cairn = helper.getBlockEntity(cairnRel, WardingCairnBlockEntity.class);
        BlockPos cairnAbs = helper.absolutePos(cairnRel);
        Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, cairnRel.east(3));
        DamageSource src = SharedDamage.source(level, SharedDamage.ELECTRIC);

        near(helper, postReaction(helper, zombie, src, 10.0F), 10.0, "empty cairn");
        cairn.socketCrystal(OVERLOAD, false);
        check(helper, cairn.effectiveRadius() == 10, "untempered radius was " + cairn.effectiveRadius());
        near(helper, postReaction(helper, zombie, src, 10.0F), 12.5, "untempered cairn");
        cairn.socketCrystal(OVERLOAD, true);
        check(helper, cairn.effectiveRadius() == 20, "tempered radius was " + cairn.effectiveRadius());
        near(helper, postReaction(helper, zombie, src, 10.0F), 13.75, "tempered cairn");

        helper.setBlock(cairnRel, Blocks.AIR);
        check(helper, !ChunkBlockIndex.CAIRNS.findWithin(level, cairnAbs, 0).contains(cairnAbs), "removed cairn left in index");
        near(helper, postReaction(helper, zombie, src, 10.0F), 10.0, "after cairn removal");
        helper.succeed();
    }

    // --- 1.3.0: strikes, chains, arrows ---

    private static StrikeRule strikeRule() {
        return FulgurumTables.STRIKES.entries().values().iterator().next();
    }

    private static void sandColumn(GameTestHelper helper, BlockPos base, int height) {
        helper.setBlock(base.below(), Blocks.STONE);
        for (int i = 0; i < height; i++) helper.setBlock(base.above(i), Blocks.SAND);
    }

    private static void strikeVein(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        StrikeRule rule = strikeRule();
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        helper.setBlock(new BlockPos(1, 2, 1), FulgurumBlocks.CATCHER_SPIRE.get());
        CatcherSpireBlockEntity spire = helper.getBlockEntity(new BlockPos(1, 2, 1), CatcherSpireBlockEntity.class);
        BlockPos column = new BlockPos(5, 2, 5);
        sandColumn(helper, column, 6);
        BlockPos top = helper.absolutePos(column.above(6));
        check(helper, StrikeHandler.strike(level, top, rule), "strike did not apply");
        int veins = 0;
        for (int i = 0; i < 6; i++) {
            if (helper.getBlockState(column.above(i)).is(FulgurumBlocks.FULGURITE_BLOCK.get())) veins++;
        }
        check(helper, veins >= rule.minDepth() && veins <= rule.maxDepth(), "vein length was " + veins);
        check(helper, helper.getBlockState(column.above(5)).is(FulgurumBlocks.FULGURITE_BLOCK.get()), "vein did not start at the surface");
        check(helper, spire.storedCount() == 1 && Identifier.parse(rule.reaction()).equals(spire.storedReaction()),
            "spire holds " + spire.storedCount() + " of " + spire.storedReaction());
        helper.succeed();
    }

    private static void strikeNeedsSpire(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        StrikeRule rule = strikeRule();
        BlockPos column = new BlockPos(5, 2, 5);
        sandColumn(helper, column, 6);
        BlockPos top = helper.absolutePos(column.above(6));
        check(helper, !StrikeHandler.strike(level, top, rule), "a strike with no spire applied");
        check(helper, helper.getBlockState(column.above(5)).is(Blocks.SAND), "sand changed with no spire");
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        helper.setBlock(new BlockPos(1, 2, 1), FulgurumBlocks.CATCHER_SPIRE.get());
        for (int i = 0; i < 6; i++) helper.setBlock(column.above(i), Blocks.COBBLESTONE);
        check(helper, !StrikeHandler.strike(level, top, rule), "a strike on non-strike ground applied");
        helper.succeed();
    }

    private static void strikeBasinBonus(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        StrikeRule rule = strikeRule();
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        helper.setBlock(new BlockPos(1, 2, 1), FulgurumBlocks.CATCHER_SPIRE.get());
        CatcherSpireBlockEntity spire = helper.getBlockEntity(new BlockPos(1, 2, 1), CatcherSpireBlockEntity.class);
        BlockPos column = new BlockPos(5, 2, 5);
        sandColumn(helper, column, 6);
        helper.setBlock(new BlockPos(3, 1, 5), Blocks.STONE);
        helper.setBlock(new BlockPos(3, 2, 5), FulgurumBlocks.REACTION_BASIN.get());
        ReactionBasinBlockEntity basin = helper.getBlockEntity(new BlockPos(3, 2, 5), ReactionBasinBlockEntity.class);
        basin.prime(WATER, 2);
        BlockPos top = helper.absolutePos(column.above(6));
        check(helper, StrikeHandler.strike(level, top, rule), "strike did not apply");
        check(helper, basin.charges() == 1, "basin charges after a strike: " + basin.charges());
        check(helper, spire.storedCount() == 2, "spire held " + spire.storedCount() + " shards after strike and basin bonus");
        helper.succeed();
    }

    private static void cairnChain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos a = helper.absolutePos(new BlockPos(0, 2, 0));
        BlockPos b = a.offset(12, 0, 0);
        BlockPos c = a.offset(24, 0, 0);
        for (BlockPos p : List.of(a, b, c)) {
            level.setBlock(p.below(), Blocks.STONE.defaultBlockState(), 3);
            level.setBlock(p, FulgurumBlocks.WARDING_CAIRN.get().defaultBlockState(), 3);
        }
        ((WardingCairnBlockEntity) level.getBlockEntity(a)).socketCrystal(OVERLOAD, false);
        BlockPos near = c.offset(3, 0, 0);
        BlockPos far = c.offset(16, 0, 0);
        check(helper, WardingCairnBlockEntity.findCovering(level, a.offset(2, 0, 0), OVERLOAD) != null, "a cairn missed its own radius");
        WardingCairnBlockEntity found = WardingCairnBlockEntity.findCovering(level, near, OVERLOAD);
        check(helper, found != null && found.getBlockPos().equals(a), "the chain did not reach the socketed cairn");
        check(helper, WardingCairnBlockEntity.findCovering(level, far, OVERLOAD) == null, "a spot beyond the relay radius was covered");
        check(helper, WardingCairnBlockEntity.findCovering(level, near, MELT) == null, "a chain covered a reaction that is not socketed");
        level.setBlock(b, Blocks.AIR.defaultBlockState(), 3);
        check(helper, WardingCairnBlockEntity.findCovering(level, near, OVERLOAD) == null, "a broken chain still covered");
        level.setBlock(a, Blocks.AIR.defaultBlockState(), 3);
        level.setBlock(c, Blocks.AIR.defaultBlockState(), 3);
        helper.succeed();
    }

    private static void reactionArrow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack arrowStack = FulgurumItems.createArrow(OVERLOAD, 1);
        check(helper, arrowStack.has(net.minecraft.core.component.DataComponents.POTION_CONTENTS), "the arrow has no tint");
        ReactionEntry entry = FulgurumTables.reaction(OVERLOAD);
        check(helper, entry != null, "overload missing from the reaction table");
        Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(3, 2, 3));
        Arrow arrow = new Arrow(level, zombie.getX(), zombie.getY() + 1, zombie.getZ(), arrowStack, null);
        int[] reacted = new int[1];
        Consumer<ElementEvents.Reaction> listener = e -> {
            if (OVERLOAD.equals(e.getId())) reacted[0]++;
        };
        NeoForge.EVENT_BUS.addListener(listener);
        try {
            ReactionArrowHandler.apply(level, arrow, zombie, entry);
        } finally {
            NeoForge.EVENT_BUS.unregister(listener);
        }
        check(helper, zombie.getHealth() < zombie.getMaxHealth(), "the arrow did no damage");
        check(helper, reacted[0] >= 1, "the arrow did not set off overload");
        helper.succeed();
    }

    private static ReactionPedestalBlockEntity pedestal(GameTestHelper helper, BlockPos rel, ItemStack item) {
        helper.setBlock(rel, FulgurumBlocks.REACTION_PEDESTAL.get());
        ReactionPedestalBlockEntity pedestal = helper.getBlockEntity(rel, ReactionPedestalBlockEntity.class);
        pedestal.setItem(item);
        return pedestal;
    }

    private static void pedestalRadius(GameTestHelper helper) {
        BlockPos cairnRel = new BlockPos(3, 2, 3);
        helper.setBlock(cairnRel.below(), Blocks.STONE);
        helper.setBlock(cairnRel, FulgurumBlocks.WARDING_CAIRN.get());
        WardingCairnBlockEntity cairn = helper.getBlockEntity(cairnRel, WardingCairnBlockEntity.class);
        cairn.socketCrystal(OVERLOAD, false);
        check(helper, cairn.effectiveRadius() == 10, "bare radius was " + cairn.effectiveRadius());
        pedestal(helper, new BlockPos(3, 2, 6), FulgurumItems.createShard(OVERLOAD, 1));
        check(helper, cairn.effectiveRadius() == 10, "a pedestal 3 blocks away counted: " + cairn.effectiveRadius());
        pedestal(helper, new BlockPos(1, 2, 3), FulgurumItems.createShard(MELT, 1));
        check(helper, cairn.effectiveRadius() == 10, "a pedestal with the wrong reaction counted: " + cairn.effectiveRadius());
        ReactionPedestalBlockEntity first = pedestal(helper, new BlockPos(5, 2, 3), FulgurumItems.createShard(OVERLOAD, 1));
        check(helper, cairn.effectiveRadius() == 12, "one pedestal gave radius " + cairn.effectiveRadius());
        pedestal(helper, new BlockPos(3, 2, 1), FulgurumItems.createShard(OVERLOAD, 1));
        check(helper, cairn.effectiveRadius() == 14, "two pedestals gave radius " + cairn.effectiveRadius());
        pedestal(helper, new BlockPos(3, 2, 5), FulgurumItems.createShard(OVERLOAD, 1));
        check(helper, cairn.effectiveRadius() == 14, "three pedestals went past the cap: " + cairn.effectiveRadius());
        first.setItem(ItemStack.EMPTY);
        check(helper, cairn.effectiveRadius() == 14, "emptying one of three dropped below the cap: " + cairn.effectiveRadius());
        helper.setBlock(new BlockPos(3, 2, 1), Blocks.AIR);
        helper.setBlock(new BlockPos(3, 2, 5), Blocks.AIR);
        check(helper, cairn.effectiveRadius() == 10, "removed pedestals still counted: " + cairn.effectiveRadius());
        helper.succeed();
    }

    // --- curios ---

    private static void prismEffect(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = testPlayer(helper);
        ItemStack prism = new ItemStack(FulgurumItems.REACTION_PRISM.get());
        prism.set(FulgurumComponents.REACTION_ID.get(), OVERLOAD);
        check(helper, Slots.tryEquip(player, "necklace", prism).isPresent(), "prism would not go in the necklace slot");
        Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(2, 2, 2));
        DamageSource src = SharedDamage.source(level, SharedDamage.ELECTRIC, player);
        near(helper, postReaction(helper, zombie, src, 10.0F), 11.5, "prism multiplier");
        player.discard();
        helper.succeed();
    }

    private static void groundingBand(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = testPlayer(helper);
        check(helper, Slots.tryEquip(player, "ring", new ItemStack(FulgurumItems.GROUNDING_BAND.get())).isPresent(),
            "band would not go in the ring slot");
        ElementRef fire = ElementRef.parse(FIRE);
        ElementAuras.apply(player, fire, new ElementAuras.AuraDef(Optional.of(fire), 1.0F, 200, 0.0F, 3, 0.0F), null);
        check(helper, !ElementAuras.get(player).isEmpty(), "player has no aura to ground");
        Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(2, 2, 2));
        float before = zombie.getHealth();
        DamageSource hit = level.damageSources().mobAttack(zombie);
        LivingIncomingDamageEvent event = new LivingIncomingDamageEvent(player, new DamageContainer(hit, 10.0F));
        NeoForge.EVENT_BUS.post(event);
        near(helper, event.getAmount(), 8.5, "band damage reduction");
        check(helper, ElementAuras.get(player).isEmpty(), "band did not remove the aura");
        check(helper, zombie.getHealth() < before, "band did not hurt the attacker");
        player.discard();
        helper.succeed();
    }

    private static ItemStack seasoned(net.minecraft.world.item.Item food) {
        ItemStack stack = new ItemStack(food);
        stack.set(FulgurumComponents.SEASONING.get(), OVERLOAD);
        return stack;
    }

    private static MobEffectInstance speedFrom(FoodValues values) {
        for (FoodValues.Effect e : values.effects()) {
            if (e.effect().getEffect().is(MobEffects.SPEED)) return e.effect();
        }
        return null;
    }

    private static int sickness(ServerPlayer player) {
        MobEffectInstance inst = player.getEffect(FulgurumEffects.SALT_SICKNESS);
        return inst == null ? -1 : inst.getDuration();
    }

    private static void seasonedFood(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper);

        MobEffectInstance matched = speedFrom(Food.values(player, seasoned(Items.COOKED_BEEF)));
        check(helper, matched != null && matched.getDuration() == 360 && matched.getAmplifier() == 1,
            "proteins bonus gave " + matched);
        check(helper, sickness(player) == 600, "salt sickness lasted " + sickness(player));

        player.removeAllEffects();
        MobEffectInstance plain = speedFrom(Food.values(player, seasoned(Items.BREAD)));
        check(helper, plain != null && plain.getDuration() == 240 && plain.getAmplifier() == 0, "unmatched food gave " + plain);

        player.removeAllEffects();
        player.getAttribute(StatAttributes.SICKNESS_DURATION).setBaseValue(2.0);
        Food.values(player, seasoned(Items.COOKED_BEEF));
        check(helper, sickness(player) == 1200, "sickness_duration 2 gave " + sickness(player));
        player.discard();
        helper.succeed();
    }

    private static void tastersCharm(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper);
        check(helper, Slots.tryEquip(player, "charm", new ItemStack(FulgurumItems.TASTERS_CHARM.get())).isPresent(),
            "charm would not go in the charm slot");
        MobEffectInstance matched = speedFrom(Food.values(player, seasoned(Items.COOKED_BEEF)));
        check(helper, matched != null && matched.getDuration() == 444 && matched.getAmplifier() == 1, "charm gave " + matched);
        check(helper, sickness(player) == 390, "charm sickness lasted " + sickness(player));
        player.discard();
        helper.succeed();
    }

    // --- portal crafting ---

    private static void portalCrafting(GameTestHelper helper) {
        BlockPos portalRel = new BlockPos(2, 2, 1);
        for (int x = 1; x <= 4; x++) {
            helper.setBlock(new BlockPos(x, 1, 1), Blocks.OBSIDIAN);
            helper.setBlock(new BlockPos(x, 5, 1), Blocks.OBSIDIAN);
        }
        for (int y = 2; y <= 4; y++) {
            helper.setBlock(new BlockPos(1, y, 1), Blocks.OBSIDIAN);
            helper.setBlock(new BlockPos(4, y, 1), Blocks.OBSIDIAN);
            helper.setBlock(new BlockPos(2, y, 1), Blocks.NETHER_PORTAL);
            helper.setBlock(new BlockPos(3, y, 1), Blocks.NETHER_PORTAL);
        }
        ServerLevel level = helper.getLevel();
        ItemEntity item = new ItemEntity(level, 0, 0, 0, FulgurumItems.createShard(OVERLOAD, 1));
        BlockPos abs = helper.absolutePos(portalRel);
        item.setPos(abs.getX() + 0.5, abs.getY() + 0.2, abs.getZ() + 0.5);
        item.setDeltaMovement(0, 0, 0);
        level.addFreshEntity(item);
        AABB area = new AABB(helper.absolutePos(new BlockPos(0, 0, 0))).inflate(8);
        helper.succeedWhen(() -> {
            List<ItemEntity> cores = level.getEntitiesOfClass(ItemEntity.class, area,
                e -> e.getItem().is(FulgurumItems.TEMPERED_CORE.get()));
            check(helper, !cores.isEmpty(), "no tempered core came out of the portal");
            ItemStack core = cores.get(0).getItem();
            check(helper, OVERLOAD.equals(FulgurumItems.reactionId(core)), "core lost its reaction id: " + FulgurumItems.reactionId(core));
            check(helper, Boolean.TRUE.equals(core.get(FulgurumComponents.TEMPERED.get())), "core is not tempered");
        });
    }

    // --- resonance (the GameTest pack adds a rule for Glowing and a named bell; Campanile's own rule stays inert) ---

    private static void discordantCaptureBonus(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long campanileRules = FulgurumTables.RESONANCES.entries().values().stream()
            .filter(r -> r.effect().map(id -> id.getNamespace().equals("campanile")).orElse(false)).count();
        boolean campanile = net.neoforged.fml.ModList.get().isLoaded("campanile");
        check(helper, campanile || campanileRules == 0, "Campanile rule loaded with Campanile absent");

        BlockPos spireRel = new BlockPos(1, 2, 1);
        helper.setBlock(spireRel.below(), Blocks.STONE);
        helper.setBlock(spireRel, FulgurumBlocks.CATCHER_SPIRE.get());
        CatcherSpireBlockEntity spire = helper.getBlockEntity(spireRel, CatcherSpireBlockEntity.class);

        Zombie plain = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(3, 2, 3));
        applyAura(plain, FIRE);
        FVanilla.hurt(plain, SharedDamage.source(level, SharedDamage.ELECTRIC), 2.0F);
        check(helper, spire.storedCount() == 1, "plain mob gave " + spire.storedCount() + " shards, expected 1");
        plain.discard();

        Zombie marked = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(3, 2, 3));
        marked.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200));
        check(helper, FulgurumTables.resonancesOn(marked).size() == 1, "glowing mob matched " + FulgurumTables.resonancesOn(marked));
        applyAura(marked, FIRE);
        FVanilla.hurt(marked, SharedDamage.source(level, SharedDamage.ELECTRIC), 2.0F);
        check(helper, spire.storedCount() == 3, "marked mob left the spire at " + spire.storedCount() + " shards, expected 3");
        check(helper, OVERLOAD.equals(spire.storedReaction()), "spire stored " + spire.storedReaction());
        marked.discard();
        helper.succeed();
    }

    private static void spireBellEcho(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos spireRel = new BlockPos(1, 2, 1);
        helper.setBlock(spireRel.below(), Blocks.STONE);
        helper.setBlock(spireRel, FulgurumBlocks.CATCHER_SPIRE.get());
        CatcherSpireBlockEntity spire = helper.getBlockEntity(spireRel, CatcherSpireBlockEntity.class);
        BlockPos spireAbs = helper.absolutePos(spireRel);

        ServerPlayer player = testPlayer(helper);
        player.setShiftKeyDown(true);
        ItemStack bell = new ItemStack(Items.BELL);
        check(helper, com.oculifelis.fulgurum.mechanic.ResonanceEcho.bellFor(player, bell).isEmpty(),
            "a bell without the required component counted");
        bell.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Tuned"));
        var rule = com.oculifelis.fulgurum.mechanic.ResonanceEcho.bellFor(player, bell);
        check(helper, rule.isPresent(), "named bell did not count as a resonance bell");
        player.setItemInHand(InteractionHand.MAIN_HAND, bell);

        Zombie near = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(3, 2, 1));
        Zombie far = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(9, 2, 1));
        check(helper, com.oculifelis.fulgurum.mechanic.ResonanceEcho.ring(level, spireAbs, player, bell, rule.get(), spire) == -1,
            "an empty spire rang");

        spire.tryCapture(OVERLOAD, 3);
        int hit = com.oculifelis.fulgurum.mechanic.ResonanceEcho.ring(level, spireAbs, player, bell, rule.get(), spire);
        check(helper, hit == 1, "echo reached " + hit + " mobs, expected 1");
        ElementRef fire = ElementRef.parse(FIRE);
        check(helper, ElementAuras.find(near, fire) != null, "near mob has no fire aura: " + ElementAuras.get(near));
        check(helper, ElementAuras.find(far, fire) == null, "far mob took the aura");
        check(helper, spire.storedCount() == 3, "echo spent shards, " + spire.storedCount() + " left");
        check(helper, player.getCooldowns().isOnCooldown(bell), "bell is not on cooldown");
        check(helper, com.oculifelis.fulgurum.mechanic.ResonanceEcho.ring(level, spireAbs, player, bell, rule.get(), spire) == -1,
            "bell rang again during its cooldown");
        near.discard();
        far.discard();
        player.discard();
        helper.succeed();
    }
}
