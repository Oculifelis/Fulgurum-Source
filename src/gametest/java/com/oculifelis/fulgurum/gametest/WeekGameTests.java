package com.oculifelis.fulgurum.gametest;

import com.oculifelis.fulgurum.Fulgurum;
import com.oculifelis.fulgurum.api.ShardGradeHelper;
import com.oculifelis.fulgurum.content.FulgurumContent;
import com.oculifelis.fulgurum.content.GradeTrayBlockEntity;
import com.oculifelis.fulgurum.registry.FulgurumBlocks;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import com.oculifelis.fulgurum.world.WardingCairnBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** GameTests for the 1.3.0 content plan, one block of tests per week. */
@EventBusSubscriber(modid = Fulgurum.MODID)
public final class WeekGameTests {
    private static final Identifier OVERLOAD = Identifier.fromNamespaceAndPath("fundamentum", "overload");
    private static final Map<String, Test> TESTS = new LinkedHashMap<>();

    private record Test(Consumer<GameTestHelper> body, int maxTicks, String structure) {
        Test(Consumer<GameTestHelper> body, int maxTicks) {
            this(body, maxTicks, "empty");
        }
    }

    static {
        // Week 01: Shard Grading
        TESTS.put("shard_grade_default", new Test(WeekGameTests::shardGradeDefault, 40));
        TESTS.put("shard_grade_pure_cairn", new Test(WeekGameTests::shardGradePureCairn, 40));
        TESTS.put("grade_tray_comparator", new Test(WeekGameTests::gradeTrayComparator, 40));
        // Week 02: Grounding Rods
        TESTS.put("ground_stake_fire_and_basin", new Test(WeekGameTests::groundStakeFireAndBasin, 40, "wide"));
        TESTS.put("wire_length_cap", new Test(WeekGameTests::wireLengthCap, 40, "wide"));
        TESTS.put("ground_relay_hop_limit", new Test(WeekGameTests::groundRelayHopLimit, 40, "wide"));
        // Week 03: Warming Cairn
        TESTS.put("warming_cairn_thaw", new Test(WeekGameTests::warmingCairnThaw, 300, "wide"));
        TESTS.put("warming_cairn_grade_burn", new Test(WeekGameTests::warmingCairnGradeBurn, 40));
        TESTS.put("warming_cairn_cold_inert", new Test(WeekGameTests::warmingCairnColdInert, 240, "wide"));
        // Week 04: Mortar & Pestle
        TESTS.put("mortar_pure_grind", new Test(WeekGameTests::mortarPureGrind, 40));
        TESTS.put("mortar_output_mismatch", new Test(WeekGameTests::mortarOutputMismatch, 40));
        TESTS.put("mortar_redstone_pulses", new Test(WeekGameTests::mortarRedstonePulses, 160));
        if (net.neoforged.fml.ModList.get().isLoaded("perigee")) {
            TESTS.put("mortar_perigee_brine_variants", new Test(WeekGameTests::mortarPerigeeBrineVariants, 100, "wide"));
        }
        // Week 05: Spire Extenders
        TESTS.put("spire_conduit_extends_catch", new Test(WeekGameTests::spireConduitExtendsCatch, 40, "tall"));
        TESTS.put("link_cap_span_capture", new Test(WeekGameTests::linkCapSpanCapture, 40, "tall"));
        TESTS.put("link_cap_obstructed", new Test(WeekGameTests::linkCapObstructed, 40, "tall"));
        // Week 06: Cairn Lenses
        TESTS.put("cairn_corridor_lens_reach", new Test(WeekGameTests::cairnCorridorLensReach, 40));
        TESTS.put("cairn_focus_ring_potency", new Test(WeekGameTests::cairnFocusRingPotency, 40));
        TESTS.put("cairn_lens_drops_on_break", new Test(WeekGameTests::cairnLensDropsOnBreak, 40));
        // Week 07: Vitrified Ampoules
        TESTS.put("vitrified_ampoule_primer_no_damage", new Test(WeekGameTests::vitrifiedAmpoulePrimerNoDamage, 40));
        TESTS.put("vitrified_ampoule_spire_capture", new Test(WeekGameTests::vitrifiedAmpouleSpireCapture, 40));
        TESTS.put("vitrified_ampoule_team_safety", new Test(WeekGameTests::vitrifiedAmpouleTeamSafety, 40));
        TESTS.put("vitrified_ampoule_salts_must_match", new Test(WeekGameTests::vitrifiedAmpouleSaltsMustMatch, 40));
        // Week 08: Portal Cradle
        TESTS.put("cradle_batch_tempering", new Test(WeekGameTests::cradleBatchTempering, 20));
        TESTS.put("cradle_return_trip_idempotent", new Test(WeekGameTests::cradleReturnTripIdempotent, 20));
        TESTS.put("cradle_anchor_docking", new Test(WeekGameTests::cradleAnchorDocking, 80));
        TESTS.put("cradle_anchor_hopper_takes_cores", new Test(WeekGameTests::cradleAnchorHopperTakesCores, 100));
        TESTS.put("cradle_block_keeps_contents", new Test(WeekGameTests::cradleBlockKeepsContents, 40));
        TESTS.put("cradle_mob_drops_it", new Test(WeekGameTests::cradleMobDropsIt, 60));
        // Week 09: Assaying Monocle
        TESTS.put("monocle_curios_head_slot", new Test(WeekGameTests::monocleCuriosHeadSlot, 20));
        TESTS.put("monocle_hides_invisible", new Test(WeekGameTests::monocleHidesInvisible, 20, "wide"));
        TESTS.put("monocle_range_cutoff", new Test(WeekGameTests::monocleRangeCutoff, 20, "wide"));
        // Week 10: Salt Glaze
        TESTS.put("ward_wall_blocks_sphere", new Test(WeekGameTests::wardWallBlocksSphere, 40, "wide"));
        TESTS.put("ward_corridor_truncated", new Test(WeekGameTests::wardCorridorTruncated, 40));
        TESTS.put("glaze_slurry_coats_saltstone", new Test(WeekGameTests::glazeSlurryCoatsSaltstone, 20));
        // Week 11: Ward Gate
        TESTS.put("ward_gate_nether_core_matching", new Test(WeekGameTests::wardGateNetherCoreMatching, 40, "wide"));
        TESTS.put("ward_gate_end_core_strips_all", new Test(WeekGameTests::wardGateEndCoreStripsAll, 40, "wide"));
        TESTS.put("ward_gate_player_untouched", new Test(WeekGameTests::wardGatePlayerUntouched, 40, "wide"));
        TESTS.put("ward_gate_grounded_blocks_aura", new Test(WeekGameTests::wardGateGroundedBlocksAura, 80, "wide"));
        // Week 12: Fulgurite Tuning
        TESTS.put("rod_tuning_fork_steps_elements", new Test(WeekGameTests::rodTuningForkStepsElements, 20));
        TESTS.put("rod_tuning_matching_catch_spends_charge", new Test(WeekGameTests::rodTuningMatchingCatch, 20));
        TESTS.put("rod_tuning_pulse_cooldown", new Test(WeekGameTests::rodTuningPulseCooldown, 20));
        TESTS.put("rod_tuning_recipe_keeps_fork", new Test(WeekGameTests::rodTuningRecipeKeepsFork, 20));
        // Week 13: Fieldbook Press
        TESTS.put("slip_stamp_and_share", new Test(WeekGameTests::slipStampAndShare, 20));
        TESTS.put("slip_reread_idempotent", new Test(WeekGameTests::slipRereadIdempotent, 20));
        TESTS.put("specimen_case_batch_study", new Test(WeekGameTests::specimenCaseBatchStudy, 20));
        // Week 14: Moon-Tempered Shards
        TESTS.put("lunar_tray_brine_steep", new Test(WeekGameTests::lunarTrayBrineSteep, 20));
        TESTS.put("lunar_tray_solo_needs_night", new Test(WeekGameTests::lunarTraySoloNeedsNight, 20));
        TESTS.put("cairn_phase_night_radius", new Test(WeekGameTests::cairnPhaseNightRadius, 20));
        TESTS.put("phase_restep_replaces", new Test(WeekGameTests::phaseRestepReplaces, 20));
        // Week 15: Seasoning Cellar
        TESTS.put("salt_mill_batch_seasoning", new Test(WeekGameTests::saltMillBatchSeasoning, 20));
        TESTS.put("salt_mill_partial_dose", new Test(WeekGameTests::saltMillPartialDose, 20));
        TESTS.put("salt_mill_rejects_seasoned", new Test(WeekGameTests::saltMillRejectsSeasoned, 20));
        TESTS.put("salt_mill_hopper_output", new Test(WeekGameTests::saltMillHopperOutput, 40));
        TESTS.put("spice_rack_swap", new Test(WeekGameTests::spiceRackSwap, 20));
        TESTS.put("breather_siphon_solo_charge", new Test(WeekGameTests::breatherSiphonSoloCharge, 20));
        TESTS.put("breather_siphon_on_conduit", new Test(WeekGameTests::breatherSiphonOnConduit, 20));
        TESTS.put("breather_siphon_charge_cap", new Test(WeekGameTests::breatherSiphonChargeCap, 20));
        TESTS.put("breather_siphon_redstone_reset", new Test(WeekGameTests::breatherSiphonRedstoneReset, 20));
        TESTS.put("breather_siphon_unmounted", new Test(WeekGameTests::breatherSiphonUnmounted, 20));
        TESTS.put("core_locket_nether_matching", new Test(WeekGameTests::coreLocketNetherMatching, 20));
        TESTS.put("core_locket_non_matching", new Test(WeekGameTests::coreLocketNonMatching, 20));
        TESTS.put("core_locket_end_all_elements", new Test(WeekGameTests::coreLocketEndAll, 20));
        TESTS.put("core_locket_core_shatters", new Test(WeekGameTests::coreLocketShatters, 20));
        TESTS.put("core_locket_set_and_take", new Test(WeekGameTests::coreLocketSetAndTake, 20));
        TESTS.put("conductive_tile_spire_route", new Test(WeekGameTests::conductiveTileSpireRoute, 20, "wide"));
        TESTS.put("conductive_tile_run_cap", new Test(WeekGameTests::conductiveTileRunCap, 20, "wide"));
        TESTS.put("conductive_tile_ground_stake", new Test(WeekGameTests::conductiveTileGroundStake, 20, "wide"));
        TESTS.put("signal_prism_memory_latch", new Test(WeekGameTests::signalPrismMemoryLatch, 140));
        TESTS.put("signal_prism_filter_match", new Test(WeekGameTests::signalPrismFilterMatch, 80));
        TESTS.put("signal_prism_slip_and_clear", new Test(WeekGameTests::signalPrismSlipAndClear, 20));
        TESTS.put("arc_compass_shard_sweep", new Test(WeekGameTests::arcCompassShardSweep, 20, "wide"));
        TESTS.put("arc_compass_aura_ignores_players", new Test(WeekGameTests::arcCompassAuraIgnoresPlayers, 20, "wide"));
        TESTS.put("arc_compass_mode_cycle", new Test(WeekGameTests::arcCompassModeCycle, 20));
        TESTS.put("arc_compass_storm_front_needle", new Test(WeekGameTests::arcCompassStormFrontNeedle, 40));
        TESTS.put("shatter_salt_frost_zombie", new Test(WeekGameTests::shatterSaltFrostZombie, 40));
        TESTS.put("shatter_salt_ignores_player_and_pet", new Test(WeekGameTests::shatterSaltIgnoresPlayerAndPet, 20));
        TESTS.put("shatter_salt_melt_chain", new Test(WeekGameTests::shatterSaltMeltChain, 20));
        TESTS.put("chime_plate_bell_catalyzes", new Test(WeekGameTests::chimePlateBellCatalyzes, 20));
        TESTS.put("chime_plate_campanile_gain", new Test(WeekGameTests::chimePlateCampanileGain, 20));
        TESTS.put("chime_plate_idle_basin", new Test(WeekGameTests::chimePlateIdleBasin, 20));
        TESTS.put("lightning_catcher_natural_bolt", new Test(WeekGameTests::lightningCatcherNaturalBolt, 20));
        TESTS.put("lightning_catcher_trident_bolt", new Test(WeekGameTests::lightningCatcherTridentBolt, 20));
        TESTS.put("lightning_catcher_cooldown", new Test(WeekGameTests::lightningCatcherCooldown, 20));
        TESTS.put("core_stabilizer_dry", new Test(WeekGameTests::coreStabilizerDry, 240));
        TESTS.put("core_stabilizer_coolant", new Test(WeekGameTests::coreStabilizerCoolant, 240, "wide"));
        TESTS.put("core_stabilizer_no_stack", new Test(WeekGameTests::coreStabilizerNoStack, 160));
        TESTS.put("assayers_kit_seated_fieldbook", new Test(WeekGameTests::assayersKitSeatedFieldbook, 20));
        TESTS.put("assayers_kit_auto_collect", new Test(WeekGameTests::assayersKitAutoCollect, 20));
        TESTS.put("assayers_kit_rejects", new Test(WeekGameTests::assayersKitRejects, 20));
        TESTS.put("triad_core_dual_rules", new Test(WeekGameTests::triadCoreDualRules, 20));
        TESTS.put("triad_core_dormant", new Test(WeekGameTests::triadCoreDormant, 20));
        TESTS.put("triad_core_filters", new Test(WeekGameTests::triadCoreFilters, 20));
        // Hook pass: soft links through Fundamentum's signal and readout layer
        TESTS.put("link_cairn_signal_and_readout", new Test(WeekGameTests::linkCairnSignalAndReadout, 40));
        TESTS.put("link_specimen_signal", new Test(WeekGameTests::linkSpecimenSignal, 40));
        TESTS.put("link_prism_signature_readout", new Test(WeekGameTests::linkPrismSignatureReadout, 40));
        TESTS.put("link_storm_toll_feeds_plate", new Test(WeekGameTests::linkStormTollFeedsPlate, 20));
        TESTS.put("link_partner_absent_no_effect", new Test(WeekGameTests::linkPartnerAbsentNoEffect, 20));
        TESTS.put("link_lunar_beam_opens_basin", new Test(WeekGameTests::linkLunarBeamOpensBasin, 20));
    }

    private WeekGameTests() {}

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

    static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) helper.fail(message);
    }

    static void near(GameTestHelper helper, double actual, double expected, String what) {
        check(helper, Math.abs(actual - expected) < 0.01, what + ": expected " + expected + ", got " + actual);
    }

    // --- Week 01: Shard Grading ---

    private static void shardGradeDefault(GameTestHelper helper) {
        ItemStack shard = new ItemStack(FulgurumItems.REACTION_SHARD.get());
        check(helper, !ShardGradeHelper.hasGrade(shard), "fresh shard already graded");
        check(helper, ShardGradeHelper.FLAWED.equals(ShardGradeHelper.getGrade(shard)), "ungraded shard is not flawed");
        near(helper, ShardGradeHelper.cairnMultiplier(ShardGradeHelper.getGrade(shard)), 1.0, "flawed multiplier");
        near(helper, ShardGradeHelper.cairnMultiplier(ShardGradeHelper.PURE), 1.5, "pure multiplier");
        near(helper, ShardGradeHelper.cairnMultiplier(ShardGradeHelper.CLOUDED), 0.75, "clouded multiplier");
        helper.succeed();
    }

    private static void shardGradePureCairn(GameTestHelper helper) {
        BlockPos rel = new BlockPos(1, 2, 1);
        helper.setBlock(rel.below(), Blocks.STONE);
        helper.setBlock(rel, FulgurumBlocks.WARDING_CAIRN.get());
        WardingCairnBlockEntity cairn = helper.getBlockEntity(rel, WardingCairnBlockEntity.class);
        cairn.socketCrystal(OVERLOAD, false, ShardGradeHelper.PURE);
        int pure = cairn.effectiveRadius();
        cairn.removeCrystal();
        cairn.socketCrystal(OVERLOAD, false, ShardGradeHelper.CLOUDED);
        int clouded = cairn.effectiveRadius();
        check(helper, pure == 15, "pure radius was " + pure);
        check(helper, clouded == 8, "clouded radius was " + clouded);
        helper.succeed();
    }

    private static void gradeTrayComparator(GameTestHelper helper) {
        BlockPos rel = new BlockPos(1, 2, 1);
        helper.setBlock(rel.below(), Blocks.STONE);
        helper.setBlock(rel, FulgurumContent.GRADE_TRAY.get());
        GradeTrayBlockEntity tray = helper.getBlockEntity(rel, GradeTrayBlockEntity.class);
        for (int i = 0; i < 3; i++) {
            ItemStack shard = new ItemStack(FulgurumItems.REACTION_SHARD.get());
            ShardGradeHelper.setGrade(shard, ShardGradeHelper.PURE);
            check(helper, tray.insert(shard), "tray refused shard " + i);
        }
        check(helper, !tray.insert(new ItemStack(Blocks.STONE)), "tray took a stone");
        check(helper, tray.comparator() == 9, "three pure shards gave " + tray.comparator());
        helper.succeed();
    }

    // --- Week 02: Grounding Rods ---

    private static BlockPos place(GameTestHelper helper, int x, net.minecraft.world.level.block.Block block) {
        BlockPos rel = new BlockPos(x, 2, 3);
        helper.setBlock(rel.below(), Blocks.STONE);
        helper.setBlock(rel, block);
        return rel;
    }

    private static void link(GameTestHelper helper, BlockPos from, BlockPos to) {
        ItemStack wire = new ItemStack(FulgurumContent.INSULATED_WIRE.get(), 4);
        var err = com.oculifelis.fulgurum.content.InsulatedWireItem.connect(helper.getLevel(), wire,
            helper.absolutePos(from), helper.absolutePos(to), null);
        check(helper, err == null, "link " + from + " -> " + to + " failed: " + (err == null ? "" : err.getString()));
    }

    private static net.minecraft.world.entity.monster.zombie.Zombie zombieAt(GameTestHelper helper, int x) {
        helper.setBlock(new BlockPos(x, 1, 1), Blocks.STONE);
        return helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityTypes.ZOMBIE, new BlockPos(x, 2, 1));
    }

    private static float overload(GameTestHelper helper, net.minecraft.world.entity.LivingEntity target, float amount) {
        var reaction = com.fundamentum.element.ElementReactions.TABLE.get(OVERLOAD);
        check(helper, reaction != null, "fundamentum:overload is not loaded");
        var event = new com.fundamentum.element.ElementEvents.Reaction(OVERLOAD, reaction, target,
            helper.getLevel().damageSources().generic(),
            new com.fundamentum.element.ElementAuras.Aura("#fundamentum:element/fire", 1.0F, 1, 0L, 200L, 0.0F), amount, 0);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
        return event.getAmount();
    }

    private static void groundStakeFireAndBasin(GameTestHelper helper) {
        BlockPos stake = place(helper, 2, FulgurumContent.GROUND_STAKE.get());
        BlockPos basin = place(helper, 10, FulgurumBlocks.REACTION_BASIN.get());
        link(helper, stake, basin);
        var zombie = zombieAt(helper, 4);
        helper.setBlock(new BlockPos(5, 1, 1), Blocks.OAK_PLANKS);
        helper.setBlock(new BlockPos(5, 2, 1), Blocks.FIRE);
        float dealt = overload(helper, zombie, 4.0F);
        helper.assertBlockNotPresent(Blocks.FIRE, new BlockPos(5, 2, 1));
        check(helper, dealt > 3.9F, "a mob near a stake lost damage: " + dealt);
        var be = helper.getBlockEntity(basin, com.oculifelis.fulgurum.world.ReactionBasinBlockEntity.class);
        near(helper, be.groundProgress(), 0.15, "basin grounded progress");
        // cooldown: a second reaction straight away adds nothing
        overload(helper, zombie, 4.0F);
        near(helper, be.groundProgress(), 0.15, "basin progress during cooldown");
        helper.succeed();
    }

    private static void wireLengthCap(GameTestHelper helper) {
        BlockPos stake = place(helper, 1, FulgurumContent.GROUND_STAKE.get());
        BlockPos basin = place(helper, 16, FulgurumBlocks.REACTION_BASIN.get());
        ItemStack wire = new ItemStack(FulgurumContent.INSULATED_WIRE.get(), 4);
        var err = com.oculifelis.fulgurum.content.InsulatedWireItem.connect(helper.getLevel(), wire,
            helper.absolutePos(stake), helper.absolutePos(basin), null);
        check(helper, err != null, "a 15 block wire was accepted");
        check(helper, wire.getCount() == 4, "a failed link used wire: " + wire.getCount());
        var be = helper.getBlockEntity(stake, com.oculifelis.fulgurum.content.GroundStakeBlockEntity.class);
        check(helper, be.links().isEmpty(), "a failed link was stored");
        helper.succeed();
    }

    private static void groundRelayHopLimit(GameTestHelper helper) {
        BlockPos s1 = place(helper, 1, FulgurumContent.GROUND_STAKE.get());
        BlockPos s2 = place(helper, 5, FulgurumContent.GROUND_STAKE.get());
        BlockPos s3 = place(helper, 9, FulgurumContent.GROUND_STAKE.get());
        BlockPos s4 = place(helper, 13, FulgurumContent.GROUND_STAKE.get());
        BlockPos basin = place(helper, 17, FulgurumBlocks.REACTION_BASIN.get());
        link(helper, s1, s2);
        link(helper, s2, s3);
        link(helper, s3, s4);
        link(helper, s4, basin);
        var zombie = zombieAt(helper, 1);
        helper.setBlock(new BlockPos(2, 1, 1), Blocks.OAK_PLANKS);
        helper.setBlock(new BlockPos(2, 2, 1), Blocks.FIRE);
        overload(helper, zombie, 4.0F);
        helper.assertBlockNotPresent(Blocks.FIRE, new BlockPos(2, 2, 1));
        var be = helper.getBlockEntity(basin, com.oculifelis.fulgurum.world.ReactionBasinBlockEntity.class);
        near(helper, be.groundProgress(), 0.0, "basin four spans away");
        // three spans still reach: from the second stake the basin is three spans off
        var zombie2 = zombieAt(helper, 6);
        helper.setBlock(new BlockPos(6, 1, 1), Blocks.STONE);
        overload(helper, zombie2, 4.0F);
        near(helper, be.groundProgress(), 0.15, "basin three spans away");
        helper.succeed();
    }

    // --- Week 03: Warming Cairn ---

    private static void ground(GameTestHelper helper, BlockPos rel, net.minecraft.world.level.block.Block block) {
        helper.setBlock(rel.below(), Blocks.STONE);
        helper.setBlock(rel, block);
    }

    private static ItemStack hearth(String grade) {
        return ShardGradeHelper.setGrade(new ItemStack(FulgurumContent.HEARTH_SHARD.get()), grade);
    }

    private static void warmingCairnThaw(GameTestHelper helper) {
        BlockPos cairnPos = place(helper, 3, FulgurumContent.WARMING_CAIRN.get());
        var cairn = helper.getBlockEntity(cairnPos, com.oculifelis.fulgurum.content.WarmingCairnBlockEntity.class);
        check(helper, cairn.fuel(hearth(ShardGradeHelper.FLAWED)), "cairn refused a flawed hearth shard");
        BlockPos snow = new BlockPos(7, 2, 3);
        BlockPos ice = new BlockPos(7, 2, 1);
        BlockPos packed = new BlockPos(7, 2, 5);
        ground(helper, snow, Blocks.SNOW);
        ground(helper, ice, Blocks.ICE);
        ground(helper, packed, Blocks.PACKED_ICE);
        check(helper, helper.getBlockState(cairnPos).getValue(com.oculifelis.fulgurum.content.WarmingCairnBlock.LIT),
            "fuelled cairn is not lit");
        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(Blocks.SNOW, snow);
            helper.assertBlockNotPresent(Blocks.ICE, ice);
            helper.assertBlockPresent(Blocks.PACKED_ICE, packed);
        });
    }

    private static void warmingCairnGradeBurn(GameTestHelper helper) {
        BlockPos a = new BlockPos(1, 2, 1);
        BlockPos b = new BlockPos(5, 2, 1);
        ground(helper, a, FulgurumContent.WARMING_CAIRN.get());
        ground(helper, b, FulgurumContent.WARMING_CAIRN.get());
        var pure = helper.getBlockEntity(a, com.oculifelis.fulgurum.content.WarmingCairnBlockEntity.class);
        var clouded = helper.getBlockEntity(b, com.oculifelis.fulgurum.content.WarmingCairnBlockEntity.class);
        ItemStack fuel = hearth(ShardGradeHelper.PURE);
        check(helper, pure.fuel(fuel), "cairn refused a pure shard");
        check(helper, fuel.isEmpty(), "fuel was not used up");
        check(helper, pure.burnTicks() == 27000, "pure burn was " + pure.burnTicks());
        check(helper, !pure.fuel(hearth(ShardGradeHelper.PURE)), "a full cairn took more fuel");
        check(helper, !pure.fuel(new ItemStack(net.minecraft.world.item.Items.CHARCOAL)), "cairn took charcoal");
        check(helper, clouded.fuel(hearth(ShardGradeHelper.CLOUDED)), "cairn refused a clouded shard");
        check(helper, clouded.burnTicks() == 13500, "clouded burn was " + clouded.burnTicks());
        helper.succeed();
    }

    private static void warmingCairnColdInert(GameTestHelper helper) {
        BlockPos cairnPos = place(helper, 3, FulgurumContent.WARMING_CAIRN.get());
        BlockPos snow = new BlockPos(7, 2, 3);
        ground(helper, snow, Blocks.SNOW);
        helper.runAtTickTime(200, () -> {
            helper.assertBlockPresent(Blocks.SNOW, snow);
            check(helper, !helper.getBlockState(cairnPos).getValue(com.oculifelis.fulgurum.content.WarmingCairnBlock.LIT),
                "unfuelled cairn is lit");
            helper.succeed();
        });
    }

    // --- Week 04: Mortar & Pestle ---

    private static final Identifier FREEZE = Identifier.fromNamespaceAndPath("fundamentum", "freeze");
    private static final Identifier VAPORIZE = Identifier.fromNamespaceAndPath("fundamentum", "vaporize");

    private static com.oculifelis.fulgurum.content.BasaltMortarBlockEntity mortar(GameTestHelper helper, BlockPos rel) {
        ground(helper, rel, FulgurumContent.BASALT_MORTAR.get());
        return helper.getBlockEntity(rel, com.oculifelis.fulgurum.content.BasaltMortarBlockEntity.class);
    }

    private static void mortarPureGrind(GameTestHelper helper) {
        var mortar = mortar(helper, new BlockPos(1, 2, 1));
        ItemStack shard = ShardGradeHelper.setGrade(FulgurumItems.createShard(OVERLOAD, 1), ShardGradeHelper.PURE);
        check(helper, mortar.insertInput(shard) == 1, "mortar refused a pure shard");
        ItemStack pestle = new ItemStack(FulgurumContent.STONE_PESTLE.get());
        for (int i = 0; i < 4; i++) check(helper, mortar.stroke(pestle, true), "stroke " + i + " did nothing");
        check(helper, mortar.input().isEmpty(), "shard still in the bowl");
        check(helper, mortar.output().is(FulgurumItems.REACTION_SALT.get()), "output is not reaction salt");
        check(helper, mortar.output().getCount() == 3, "pure shard gave " + mortar.output().getCount() + " salt");
        check(helper, OVERLOAD.equals(mortar.output().get(com.oculifelis.fulgurum.registry.FulgurumComponents.REACTION_ID.get())),
            "salt lost its reaction");
        check(helper, pestle.getDamageValue() == 1, "pestle damage was " + pestle.getDamageValue());
        helper.succeed();
    }

    private static void mortarOutputMismatch(GameTestHelper helper) {
        var mortar = mortar(helper, new BlockPos(1, 2, 1));
        mortar.setItem(1, FulgurumItems.createSalt(FREEZE, 1));
        check(helper, mortar.insertInput(FulgurumItems.createShard(VAPORIZE, 1)) == 1, "mortar refused a vaporize shard");
        ItemStack pestle = new ItemStack(FulgurumContent.STONE_PESTLE.get());
        check(helper, mortar.blocked(), "mismatched output does not block");
        for (int i = 0; i < 4; i++) mortar.stroke(pestle, true);
        check(helper, mortar.input().getCount() == 1, "the shard was ground");
        check(helper, mortar.output().getCount() == 1, "output changed to " + mortar.output().getCount());
        check(helper, FREEZE.equals(mortar.output().get(com.oculifelis.fulgurum.registry.FulgurumComponents.REACTION_ID.get())),
            "output salt changed reaction");
        check(helper, pestle.getDamageValue() == 0, "a blocked stroke wore the pestle");
        helper.succeed();
    }

    private static void mortarPerigeeBrineVariants(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
        int x = 2;
        for (String phase : List.of("full", "new", "waning", "waxing")) {
            var sample = new com.google.gson.JsonObject();
            sample.addProperty("id", "perigee:coarse_phase_salt");
            var components = new com.google.gson.JsonObject();
            components.addProperty("perigee:brine_type", "perigee:" + phase + "_brine");
            sample.add("components", components);
            ItemStack coarse = ItemStack.CODEC.parse(registries, sample).getOrThrow();
            var salt = net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(Identifier.parse("perigee:" + phase + "_salt")).orElseThrow();
            BlockPos bowl = new BlockPos(x, 2, 3);
            BlockPos power = bowl.east();
            x += 4;
            var device = mortar(helper, bowl);
            check(helper, !device.accepts(new ItemStack(coarse.getItem())), "untyped coarse salt entered the mortar");
            check(helper, device.insertInput(coarse.copy()) == 1, "mortar refused " + phase);
            ItemStack pestle = new ItemStack(FulgurumContent.STONE_PESTLE.get());
            check(helper, device.stroke(pestle, true) && device.stroke(pestle, true), "manual grind failed for " + phase);
            ItemStack out = device.removeItemNoUpdate(1);
            check(helper, out.is(salt) && out.getCount() == 2 && device.input().isEmpty(), "manual output for " + phase);
            check(helper, device.seat(pestle) && device.insertInput(coarse.copy()) == 1, "redstone setup failed for " + phase);
            helper.runAtTickTime(5, () -> helper.setBlock(power, Blocks.REDSTONE_BLOCK));
            helper.runAtTickTime(15, () -> helper.setBlock(power, Blocks.AIR));
            helper.runAtTickTime(35, () -> helper.setBlock(power, Blocks.REDSTONE_BLOCK));
            helper.runAtTickTime(50, () -> {
                check(helper, device.input().isEmpty() && device.output().is(salt) && device.output().getCount() == 2,
                    "redstone output for " + phase);
            });
        }
        helper.runAtTickTime(60, helper::succeed);
    }

    private static void mortarRedstonePulses(GameTestHelper helper) {
        BlockPos rel = new BlockPos(1, 2, 1);
        BlockPos power = new BlockPos(2, 2, 1);
        helper.setBlock(power.below(), Blocks.STONE);
        var mortar = mortar(helper, rel);
        check(helper, mortar.seat(new ItemStack(FulgurumContent.STONE_PESTLE.get())), "pestle did not seat");
        ItemStack shard = ShardGradeHelper.setGrade(FulgurumItems.createShard(OVERLOAD, 1), ShardGradeHelper.CLOUDED);
        check(helper, mortar.insertInput(shard) == 1, "mortar refused a clouded shard");
        for (int i = 0; i < 4; i++) {
            int t = 5 + i * 25;
            helper.runAtTickTime(t, () -> helper.setBlock(power, Blocks.REDSTONE_BLOCK));
            helper.runAtTickTime(t + 10, () -> helper.setBlock(power, Blocks.AIR));
        }
        helper.runAtTickTime(130, () -> {
            check(helper, mortar.input().isEmpty(), "shard not ground after four pulses");
            check(helper, mortar.output().getCount() == 1, "clouded shard gave " + mortar.output().getCount() + " salt");
            check(helper, mortar.pestle().getDamageValue() == 1, "seated pestle damage was " + mortar.pestle().getDamageValue());
            helper.succeed();
        });
    }

    // --- Week 05: Spire Extenders ---

    private static com.oculifelis.fulgurum.world.CatcherSpireBlockEntity spire(GameTestHelper helper, BlockPos rel) {
        var be = helper.getBlockEntity(rel, com.oculifelis.fulgurum.world.CatcherSpireBlockEntity.class);
        check(helper, be != null, "no spire at " + rel);
        return be;
    }

    private static BlockPos capture(GameTestHelper helper, BlockPos rel) {
        return com.oculifelis.fulgurum.content.SpireExtenders.capture(helper.getLevel(), helper.absolutePos(rel), OVERLOAD, 1);
    }

    private static void spireConduitExtendsCatch(GameTestHelper helper) {
        BlockPos tall = place(helper, 3, FulgurumBlocks.CATCHER_SPIRE.get());
        for (int i = 1; i <= 4; i++) helper.setBlock(tall.above(i), FulgurumContent.SPIRE_CONDUIT.get());
        BlockPos plain = place(helper, 26, FulgurumBlocks.CATCHER_SPIRE.get());
        check(helper, com.oculifelis.fulgurum.content.SpireExtenders.conduitsUp(helper.getLevel(), helper.absolutePos(tall)) == 4,
            "expected 4 conduits above the spire");
        near(helper, com.oculifelis.fulgurum.content.SpireExtenders.pureBonus(4), 0.08, "pure bonus for 4 conduits");
        near(helper, com.oculifelis.fulgurum.content.SpireExtenders.pureBonus(6), 0.10, "pure bonus cap");
        // 15 above the extended spire: 11 from the top of its column, inside the radius of 12
        BlockPos hit = capture(helper, tall.above(15));
        check(helper, helper.absolutePos(tall).equals(hit), "extended spire did not catch a reaction 15 above it");
        check(helper, spire(helper, tall).storedCount() == 1, "extended spire should hold 1 shard");
        // the same height over a bare spire is out of reach
        check(helper, capture(helper, plain.above(15)) == null, "bare spire caught a reaction 15 above it");
        check(helper, spire(helper, plain).storedCount() == 0, "bare spire should be empty");
        var receiver = spire(helper, plain);
        String prime = "campanile:storm_primed_until";
        receiver.getPersistentData().putLong(prime, helper.getLevel().getGameTime() + 300);
        check(helper, receiver.tryCaptureGraded(OVERLOAD, ShardGradeHelper.CLOUDED, 2), "spire refused primed batch");
        check(helper, receiver.storedOfGrade(ShardGradeHelper.FLAWED) == 1
            && receiver.storedOfGrade(ShardGradeHelper.CLOUDED) == 1, "a storm prime must raise exactly one shard");
        receiver.getPersistentData().putLong(prime, helper.getLevel().getGameTime());
        receiver.tryCaptureGraded(OVERLOAD, ShardGradeHelper.CLOUDED, 1);
        check(helper, receiver.storedOfGrade(ShardGradeHelper.CLOUDED) == 2, "an expired prime increased purity");
        helper.succeed();
    }

    private static LinkedPair linkedPair(GameTestHelper helper) {
        BlockPos a = place(helper, 2, FulgurumBlocks.CATCHER_SPIRE.get());
        BlockPos b = place(helper, 26, FulgurumBlocks.CATCHER_SPIRE.get());
        helper.setBlock(a.above(), FulgurumContent.BRASS_LINK_CAP.get());
        helper.setBlock(b.above(), FulgurumContent.BRASS_LINK_CAP.get());
        var capA = helper.getBlockEntity(a.above(), com.oculifelis.fulgurum.content.BrassLinkCapBlockEntity.class);
        var capB = helper.getBlockEntity(b.above(), com.oculifelis.fulgurum.content.BrassLinkCapBlockEntity.class);
        check(helper, capA != null && capB != null, "caps did not place");
        check(helper, capA.linkedPartner() == capB && capB.linkedPartner() == capA, "caps 24 apart did not link");
        return new LinkedPair(a, b, capA);
    }

    private record LinkedPair(BlockPos spireA, BlockPos spireB,
                                              com.oculifelis.fulgurum.content.BrassLinkCapBlockEntity capA) {}

    private static void linkCapSpanCapture(GameTestHelper helper) {
        var pair = linkedPair(helper);
        // midway between the spires and 3 above the line: out of both spires' own reach, inside the span radius
        BlockPos mid = new BlockPos(14, 6, 3);
        check(helper, capture(helper, mid) != null, "span between linked caps did not catch");
        int total = spire(helper, pair.spireA()).storedCount() + spire(helper, pair.spireB()).storedCount();
        check(helper, total == 1, "expected 1 shard across both spires, got " + total);
        // 6 above the line is outside the span radius of 4
        check(helper, capture(helper, new BlockPos(14, 9, 3)) == null, "span caught a reaction 6 off the line");
        helper.succeed();
    }

    private static void linkCapObstructed(GameTestHelper helper) {
        var pair = linkedPair(helper);
        helper.setBlock(new BlockPos(14, 3, 3), Blocks.STONE);
        check(helper, capture(helper, new BlockPos(14, 6, 3)) == null, "obstructed span still caught");
        java.util.List<net.minecraft.network.chat.Component> lines = new java.util.ArrayList<>();
        pair.capA().jadeLines(lines::add);
        boolean blocked = lines.stream().anyMatch(c -> c.getContents()
            instanceof net.minecraft.network.chat.contents.TranslatableContents t && t.getKey().equals("jade.fulgurum.link_blocked"));
        check(helper, blocked, "cap info does not report the obstruction");
        helper.succeed();
    }

    // Week 06: Cairn Lenses ------------------------------------------------------------------------------------------

    private static WardingCairnBlockEntity lensCairn(GameTestHelper helper, BlockPos rel) {
        helper.setBlock(rel.below(), Blocks.STONE);
        helper.setBlock(rel, FulgurumBlocks.WARDING_CAIRN.get());
        WardingCairnBlockEntity cairn = helper.getBlockEntity(rel, WardingCairnBlockEntity.class);
        cairn.socketCrystal(OVERLOAD, false);
        return cairn;
    }

    private static void cairnCorridorLensReach(GameTestHelper helper) {
        BlockPos rel = new BlockPos(1, 2, 1);
        WardingCairnBlockEntity cairn = lensCairn(helper, rel);
        BlockPos at = helper.absolutePos(rel);
        var level = helper.getLevel();
        check(helper, cairn.covers(at.east(3)), "bare cairn missed a block 3 east");
        cairn.mountLens(new ItemStack(FulgurumContent.CAIRN_CORRIDOR_LENS.get()), net.minecraft.core.Direction.NORTH);
        check(helper, cairn.covers(at.north(15)), "corridor missed a block 15 north");
        check(helper, cairn.covers(at.north(22).east(1).above(1)), "corridor missed its far corner");
        check(helper, !cairn.covers(at.east(3)), "corridor still covered a block 3 east");
        check(helper, !cairn.covers(at.north(24)), "corridor ran past 2.25 times the radius");
        check(helper, !cairn.covers(at.south(2)), "corridor covered behind the cairn");
        check(helper, WardingCairnBlockEntity.findCovering(level, at.north(15), OVERLOAD) == cairn, "lookup missed the corridor");
        check(helper, WardingCairnBlockEntity.findCovering(level, at.east(3), OVERLOAD) == null, "lookup ignored the corridor");
        helper.succeed();
    }

    private static void cairnFocusRingPotency(GameTestHelper helper) {
        WardingCairnBlockEntity cairn = lensCairn(helper, new BlockPos(1, 2, 1));
        int bare = cairn.effectiveRadius();
        double bareMult = cairn.effectiveDamageMultiplier();
        cairn.mountLens(new ItemStack(FulgurumContent.CAIRN_FOCUS_RING.get()), net.minecraft.core.Direction.NORTH);
        check(helper, cairn.lensFace() == net.minecraft.core.Direction.UP, "focus ring did not sit on top");
        check(helper, cairn.effectiveRadius() == Math.round(bare * 0.5), "focus radius was " + cairn.effectiveRadius());
        near(helper, cairn.effectiveDamageMultiplier(), 1.0 + (bareMult - 1.0) * 1.5, "focus damage multiplier");
        ItemStack old = cairn.mountLens(new ItemStack(FulgurumContent.CAIRN_CORRIDOR_LENS.get()), net.minecraft.core.Direction.EAST);
        check(helper, old.is(FulgurumContent.CAIRN_FOCUS_RING.get()), "swapping did not return the ring");
        check(helper, cairn.effectiveRadius() == bare, "corridor changed the radius");
        near(helper, cairn.effectiveDamageMultiplier(), bareMult, "corridor damage multiplier");
        helper.succeed();
    }

    private static void cairnLensDropsOnBreak(GameTestHelper helper) {
        BlockPos rel = new BlockPos(1, 2, 1);
        WardingCairnBlockEntity cairn = lensCairn(helper, rel);
        cairn.mountLens(new ItemStack(FulgurumContent.CAIRN_CORRIDOR_LENS.get()), net.minecraft.core.Direction.SOUTH);
        helper.getLevel().destroyBlock(helper.absolutePos(rel), true);
        helper.assertItemEntityPresent(FulgurumContent.CAIRN_CORRIDOR_LENS.get(), rel, 2.0);
        helper.assertItemEntityPresent(FulgurumItems.REACTION_SHARD.get(), rel, 2.0);
        helper.succeed();
    }

    // Week 07: Vitrified Ampoules ------------------------------------------------------------------------------------

    private static final String ICE = "#fundamentum:element/ice";

    private static ItemStack vitrified(String reaction) {
        ItemStack stack = new ItemStack(FulgurumContent.VITRIFIED_AMPOULE.get());
        stack.set(com.oculifelis.fulgurum.registry.FulgurumComponents.REACTION_ID.get(),
            Identifier.fromNamespaceAndPath("fundamentum", reaction));
        return stack;
    }

    private static com.oculifelis.fulgurum.entity.AmpouleEntity ampouleAt(GameTestHelper helper, BlockPos rel, ItemStack stack) {
        var ampoule = new com.oculifelis.fulgurum.entity.AmpouleEntity(
            com.oculifelis.fulgurum.registry.FulgurumEntities.AMPOULE.get(), helper.getLevel());
        net.minecraft.world.phys.Vec3 at = helper.absoluteVec(net.minecraft.world.phys.Vec3.atBottomCenterOf(rel));
        ampoule.setPos(at.x, at.y, at.z);
        ampoule.setItem(stack);
        return ampoule;
    }

    private static boolean hasAura(net.minecraft.world.entity.LivingEntity mob, String element) {
        return com.fundamentum.element.ElementAuras.find(mob, com.fundamentum.element.ElementRef.parse(element)) != null;
    }

    private static void vitrifiedAmpoulePrimerNoDamage(GameTestHelper helper) {
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
        var husk = helper.spawn(net.minecraft.world.entity.EntityTypes.HUSK, new BlockPos(2, 2, 2));
        float before = husk.getHealth();
        // freeze starts with ice
        ItemStack stack = vitrified("freeze");
        check(helper, com.oculifelis.fulgurum.content.VitrifiedAmpouleItem.element(stack) != null, "freeze ampoule has no element");
        ampouleAt(helper, new BlockPos(2, 2, 2), stack).splashPrimer(helper.getLevel(), stack);
        near(helper, husk.getHealth(), before, "husk health after the splash");
        check(helper, hasAura(husk, ICE), "husk has no ice aura: " + com.fundamentum.element.ElementAuras.get(husk));
        helper.succeed();
    }

    private static void vitrifiedAmpouleSpireCapture(GameTestHelper helper) {
        BlockPos spireRel = new BlockPos(1, 3, 1);
        helper.setBlock(spireRel.below(), Blocks.HOPPER.defaultBlockState()
            .setValue(net.minecraft.world.level.block.HopperBlock.FACING, net.minecraft.core.Direction.DOWN));
        helper.setBlock(spireRel, FulgurumBlocks.CATCHER_SPIRE.get());
        var spire = helper.getBlockEntity(spireRel, com.oculifelis.fulgurum.world.CatcherSpireBlockEntity.class);
        var zombie = helper.spawn(net.minecraft.world.entity.EntityTypes.ZOMBIE, new BlockPos(4, 2, 4));
        var fire = com.fundamentum.element.ElementRef.parse("#fundamentum:element/fire");
        com.fundamentum.element.ElementAuras.apply(zombie, fire,
            new com.fundamentum.element.ElementAuras.AuraDef(java.util.Optional.of(fire), 1.0F, 200, 0.0F, 3, 0.0F), null);
        // quench starts with ice; ice on a fire aura sets off quench
        ItemStack stack = vitrified("quench");
        ampouleAt(helper, new BlockPos(4, 2, 4), stack).splashPrimer(helper.getLevel(), stack);
        Identifier quench = Identifier.fromNamespaceAndPath("fundamentum", "quench");
        check(helper, !spire.isEmpty() && quench.equals(spire.storedReaction()),
            "spire did not capture quench (stored " + spire.storedReaction() + ")");
        helper.succeed();
    }

    private static void vitrifiedAmpouleTeamSafety(GameTestHelper helper) {
        var level = helper.getLevel();
        var thrower = new net.neoforged.neoforge.common.util.FakePlayer(level,
            new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "fulgurum_w07"));
        var board = level.getScoreboard();
        var team = board.getPlayerTeam("fulgurum_w07");
        if (team == null) team = board.addPlayerTeam("fulgurum_w07");
        var ally = helper.spawn(net.minecraft.world.entity.EntityTypes.ZOMBIE, new BlockPos(2, 2, 2));
        var foe = helper.spawn(net.minecraft.world.entity.EntityTypes.ZOMBIE, new BlockPos(3, 2, 2));
        board.addPlayerToTeam(thrower.getScoreboardName(), team);
        board.addPlayerToTeam(ally.getScoreboardName(), team);
        try {
            ItemStack stack = vitrified("freeze");
            var ampoule = ampouleAt(helper, new BlockPos(2, 2, 2), stack);
            ampoule.setOwner(thrower);
            ampoule.splashPrimer(level, stack);
            check(helper, !hasAura(ally, ICE), "ally on the thrower's team took an aura");
            check(helper, hasAura(foe, ICE), "mob off the team took no aura");
        } finally {
            board.removePlayerTeam(team);
        }
        helper.succeed();
    }

    private static void vitrifiedAmpouleSaltsMustMatch(GameTestHelper helper) {
        var level = helper.getLevel();
        ItemStack phial = new ItemStack(FulgurumContent.FUSED_GLASS_PHIAL.get());
        ItemStack melt = FulgurumItems.createSalt(Identifier.fromNamespaceAndPath("fundamentum", "melt"), 1);
        ItemStack quench = FulgurumItems.createSalt(Identifier.fromNamespaceAndPath("fundamentum", "quench"), 1);
        var same = net.minecraft.world.item.crafting.CraftingInput.of(3, 1, List.of(phial, melt, melt.copy()));
        var mixed = net.minecraft.world.item.crafting.CraftingInput.of(3, 1, List.of(phial, melt, quench));
        var recipes = level.recipeAccess();
        var hit = recipes.getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, same, level);
        check(helper, hit.isPresent(), "matching salts did not craft an ampoule");
        ItemStack out = hit.get().value().assemble(same);
        check(helper, out.is(FulgurumContent.VITRIFIED_AMPOULE.get()), "result was " + out);
        check(helper, Identifier.fromNamespaceAndPath("fundamentum", "melt")
            .equals(out.get(com.oculifelis.fulgurum.registry.FulgurumComponents.REACTION_ID.get())), "ampoule lost the reaction");
        check(helper, recipes.getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, mixed, level).isEmpty(),
            "mixed salts still crafted");
        helper.succeed();
    }

    // Week 08: Portal Cradle -----------------------------------------------------------------------------------------

    private static ItemStack cradleWith(ItemStack... items) {
        ItemStack cradle = new ItemStack(FulgurumContent.PORTAL_CRADLE_ITEM.get());
        com.oculifelis.fulgurum.content.PortalCradles.setContents(cradle, List.of(items));
        return cradle;
    }

    private static ItemStack pureShard() {
        return ShardGradeHelper.setGrade(FulgurumItems.createShard(OVERLOAD, 1), ShardGradeHelper.PURE);
    }

    private static ItemStack temperedCore() {
        ItemStack core = FulgurumItems.createCore(OVERLOAD, 1);
        core.set(com.oculifelis.fulgurum.registry.FulgurumComponents.TEMPERED.get(), true);
        return core;
    }

    private static void cradleBatchTempering(GameTestHelper helper) {
        ItemStack cradle = cradleWith(pureShard(), pureShard(), pureShard(), pureShard());
        int made = com.oculifelis.fulgurum.content.PortalCradles.temperStack(helper.getLevel(), cradle,
            net.minecraft.world.level.Level.NETHER, helper.absoluteVec(new net.minecraft.world.phys.Vec3(1, 2, 1)), null);
        check(helper, made == 4, "cores made " + made);
        var items = com.oculifelis.fulgurum.content.PortalCradles.contents(cradle);
        check(helper, items.size() == 4, "contents " + items);
        for (ItemStack s : items) {
            check(helper, s.is(FulgurumItems.TEMPERED_CORE.get()), "not a core: " + s);
            check(helper, ShardGradeHelper.PURE.equals(ShardGradeHelper.getGrade(s)), "grade lost: " + ShardGradeHelper.getGrade(s));
            check(helper, Boolean.TRUE.equals(s.get(com.oculifelis.fulgurum.registry.FulgurumComponents.TEMPERED.get())), "not tempered");
        }
        check(helper, net.minecraft.world.level.Level.NETHER.identifier().equals(
            cradle.get(com.oculifelis.fulgurum.registry.FulgurumComponents.CRADLE_TEMPERED_IN.get())), "tempered_in not set");
        helper.succeed();
    }

    private static void cradleReturnTripIdempotent(GameTestHelper helper) {
        var at = helper.absoluteVec(new net.minecraft.world.phys.Vec3(1, 2, 1));
        ItemStack cradle = cradleWith(pureShard(), pureShard(), pureShard());
        com.oculifelis.fulgurum.content.PortalCradles.temperStack(helper.getLevel(), cradle, net.minecraft.world.level.Level.NETHER, at, null);
        ItemStack before = cradle.copy();
        int back = com.oculifelis.fulgurum.content.PortalCradles.temperStack(helper.getLevel(), cradle,
            net.minecraft.world.level.Level.OVERWORLD, at, null);
        int again = com.oculifelis.fulgurum.content.PortalCradles.temperStack(helper.getLevel(), cradle,
            net.minecraft.world.level.Level.NETHER, at, null);
        check(helper, back == 0 && again == 0, "second trip made cores: " + back + "/" + again);
        check(helper, ItemStack.isSameItemSameComponents(before, cradle), "cradle changed on the second trip");
        helper.succeed();
    }

    private static void cradleAnchorDocking(GameTestHelper helper) {
        BlockPos anchorRel = new BlockPos(1, 1, 1);
        helper.setBlock(anchorRel, FulgurumContent.CRADLE_ANCHOR.get());
        ItemStack cradle = cradleWith(temperedCore(), temperedCore(), temperedCore(), temperedCore());
        helper.spawnItem(cradle.getItem(), new net.minecraft.world.phys.Vec3(4, 2, 4)).setItem(cradle);
        helper.succeedWhen(() -> {
            var anchor = helper.getBlockEntity(anchorRel, com.oculifelis.fulgurum.content.CradleAnchorBlockEntity.class);
            helper.assertTrue(anchor.docked(), net.minecraft.network.chat.Component.literal("cradle not docked"));
            helper.assertTrue(helper.getBlockState(anchorRel).getValue(com.oculifelis.fulgurum.content.CradleAnchorBlock.DOCKED),
                net.minecraft.network.chat.Component.literal("docked state not set"));
            helper.assertTrue(anchor.comparator() == 15,
                net.minecraft.network.chat.Component.literal("comparator " + anchor.comparator()));
            helper.assertItemEntityNotPresent(FulgurumContent.PORTAL_CRADLE_ITEM.get());
        });
    }

    private static void cradleAnchorHopperTakesCores(GameTestHelper helper) {
        BlockPos hopperRel = new BlockPos(1, 1, 1);
        BlockPos anchorRel = hopperRel.above();
        helper.setBlock(hopperRel, Blocks.HOPPER);
        helper.setBlock(anchorRel, FulgurumContent.CRADLE_ANCHOR.get());
        var anchor = helper.getBlockEntity(anchorRel, com.oculifelis.fulgurum.content.CradleAnchorBlockEntity.class);
        check(helper, anchor.dock(cradleWith(temperedCore(), pureShard(), temperedCore())), "dock failed");
        helper.succeedWhen(() -> {
            var hopper = helper.getBlockEntity(hopperRel, net.minecraft.world.level.block.entity.HopperBlockEntity.class);
            int cores = 0;
            for (int i = 0; i < hopper.getContainerSize(); i++) {
                if (hopper.getItem(i).is(FulgurumItems.TEMPERED_CORE.get())) cores += hopper.getItem(i).getCount();
                helper.assertFalse(hopper.getItem(i).is(FulgurumItems.REACTION_SHARD.get()),
                    net.minecraft.network.chat.Component.literal("hopper took a raw shard"));
            }
            helper.assertTrue(cores == 2, net.minecraft.network.chat.Component.literal("hopper cores " + cores));
            var left = com.oculifelis.fulgurum.content.PortalCradles.contents(anchor.cradle());
            helper.assertTrue(left.size() == 1 && left.get(0).is(FulgurumItems.REACTION_SHARD.get()),
                net.minecraft.network.chat.Component.literal("left in cradle " + left));
        });
    }

    private static void cradleBlockKeepsContents(GameTestHelper helper) {
        BlockPos rel = new BlockPos(1, 1, 1);
        helper.setBlock(rel.below(), Blocks.STONE);
        helper.setBlock(rel, FulgurumContent.PORTAL_CRADLE.get());
        var be = helper.getBlockEntity(rel, com.oculifelis.fulgurum.content.PortalCradleBlockEntity.class);
        check(helper, be.insert(pureShard()) && be.insert(pureShard()), "insert failed");
        // GameTestHelper.destroyBlock drops nothing, so break it the way a player's pickaxe would drop it
        helper.getLevel().destroyBlock(helper.absolutePos(rel), true);
        helper.succeedWhen(() -> {
            var found = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(helper.absolutePos(rel)).inflate(3),
                e -> e.getItem().is(FulgurumContent.PORTAL_CRADLE_ITEM.get()));
            helper.assertTrue(found.size() == 1, net.minecraft.network.chat.Component.literal("cradle drops " + found.size()));
            int shards = com.oculifelis.fulgurum.content.PortalCradles.shards(
                com.oculifelis.fulgurum.content.PortalCradles.contents(found.get(0).getItem()));
            helper.assertTrue(shards == 2, net.minecraft.network.chat.Component.literal("shards kept " + shards));
        });
    }

    private static void cradleMobDropsIt(GameTestHelper helper) {
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
        var zombie = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityTypes.ZOMBIE, new BlockPos(2, 2, 2));
        zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, cradleWith(pureShard()));
        helper.succeedWhen(() -> {
            helper.assertTrue(zombie.getMainHandItem().isEmpty(),
                net.minecraft.network.chat.Component.literal("zombie still holds the cradle"));
            helper.assertItemEntityPresent(FulgurumContent.PORTAL_CRADLE_ITEM.get());
        });
    }

    // --- Week 09: Assaying Monocle ---

    private static net.minecraft.server.level.ServerPlayer monocleWearer(GameTestHelper helper) {
        net.minecraft.server.level.ServerPlayer player = FulgurumGameTests.testPlayer(helper);
        top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).ifPresent(inv ->
            inv.getStacksHandler("head").ifPresent(h ->
                h.getStacks().setStackInSlot(0, new ItemStack(FulgurumContent.ASSAYING_MONOCLE.get()))));
        return player;
    }

    private static void monocleCuriosHeadSlot(GameTestHelper helper) {
        var player = monocleWearer(helper);
        check(helper, com.oculifelis.fulgurum.content.AssayingMonocles.hasMonocleEquipped(player),
            "monocle in the head slot was not seen");
        check(helper, com.oculifelis.fulgurum.mechanic.Assay.holdsGlass(player), "monocle did not turn on the assay readout");
        player.discard();
        helper.succeed();
    }

    private static void monocleHidesInvisible(GameTestHelper helper) {
        var player = monocleWearer(helper);
        var seen = helper.spawn(net.minecraft.world.entity.EntityTypes.HUSK, new BlockPos(11, 2, 1));
        var hidden = helper.spawn(net.minecraft.world.entity.EntityTypes.HUSK, new BlockPos(11, 2, 3));
        seen.setNoAi(true);
        hidden.setNoAi(true);
        hidden.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY, 200));
        check(helper, com.oculifelis.fulgurum.content.AssayingMonocles.canInspect(player, seen), "visible husk could not be inspected");
        check(helper, !com.oculifelis.fulgurum.content.AssayingMonocles.canInspect(player, hidden), "invisible husk was inspected");
        player.discard();
        helper.succeed();
    }

    private static void monocleRangeCutoff(GameTestHelper helper) {
        var player = monocleWearer(helper);
        var far = helper.spawn(net.minecraft.world.entity.EntityTypes.HUSK, new BlockPos(19, 2, 1));
        far.setNoAi(true);
        // 18 blocks from the wearer, past the default 16
        far.setPos(player.getX() + 18, far.getY(), player.getZ());
        check(helper, !com.oculifelis.fulgurum.content.AssayingMonocles.canInspect(player, far), "husk 18 blocks away was inspected");
        far.setPos(player.getX() + 10, far.getY(), player.getZ());
        check(helper, com.oculifelis.fulgurum.content.AssayingMonocles.canInspect(player, far), "husk 10 blocks away was not inspected");
        player.discard();
        helper.succeed();
    }

    // --- Week 10: Salt Glaze ---

    private static void wardWallBlocksSphere(GameTestHelper helper) {
        BlockPos rel = new BlockPos(5, 2, 3);
        WardingCairnBlockEntity cairn = lensCairn(helper, rel);
        BlockPos at = helper.absolutePos(rel);
        check(helper, cairn.covers(at.east(4)), "bare cairn missed a block 4 east before the wall");
        for (int y = 1; y <= 4; y++) {
            for (int z = 2; z <= 4; z++) {
                helper.setBlock(new BlockPos(7, y, z), FulgurumContent.SALT_GLAZED_BRICK.get());
            }
        }
        var west = helper.spawn(net.minecraft.world.entity.EntityTypes.HUSK, new BlockPos(4, 2, 3));
        var east = helper.spawn(net.minecraft.world.entity.EntityTypes.HUSK, new BlockPos(9, 2, 3));
        west.setNoAi(true);
        east.setNoAi(true);
        check(helper, cairn.covers(west), "husk 1 block west was not covered");
        check(helper, !cairn.covers(east), "husk behind the glazed wall was covered");
        check(helper, cairn.covers(at.west(1)), "block 1 west was not covered");
        check(helper, !cairn.covers(at.east(4)), "block behind the glazed wall was covered");
        check(helper, WardingCairnBlockEntity.findCovering(east, OVERLOAD) == null, "lookup reached through the wall");
        west.discard();
        east.discard();
        helper.succeed();
    }

    private static void wardCorridorTruncated(GameTestHelper helper) {
        BlockPos rel = new BlockPos(1, 2, 1);
        WardingCairnBlockEntity cairn = lensCairn(helper, rel);
        BlockPos at = helper.absolutePos(rel);
        var level = helper.getLevel();
        cairn.mountLens(new ItemStack(FulgurumContent.CAIRN_CORRIDOR_LENS.get()), net.minecraft.core.Direction.EAST);
        int full = cairn.corridorLength();
        check(helper, full > 5, "corridor was shorter than 6 before the brick: " + full);
        level.setBlockAndUpdate(at.east(5), FulgurumContent.SALT_GLAZED_BRICK.get().defaultBlockState());
        check(helper, cairn.corridorLength() == 4, "corridor did not stop at the brick 5 east: " + cairn.corridorLength());
        check(helper, cairn.covers(at.east(3)), "corridor missed a block 3 east");
        check(helper, !cairn.covers(at.east(7)), "corridor ran past the brick");
        level.setBlockAndUpdate(at.east(5), Blocks.AIR.defaultBlockState());
        check(helper, cairn.corridorLength() == full, "corridor did not grow back after the brick was removed");
        helper.succeed();
    }

    private static void glazeSlurryCoatsSaltstone(GameTestHelper helper) {
        BlockPos rel = new BlockPos(3, 2, 3);
        helper.setBlock(rel, com.oculifelis.fulgurum.registry.FulgurumBlocks.CALCINED_SALTSTONE.get());
        var player = FulgurumGameTests.testPlayer(helper);
        ItemStack slurry = new ItemStack(FulgurumContent.GLAZE_SLURRY.get(), 3);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, slurry);
        BlockPos at = helper.absolutePos(rel);
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at).add(0, 0.5, 0),
            net.minecraft.core.Direction.UP, at, false);
        slurry.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND, hit));
        check(helper, helper.getBlockState(rel).is(FulgurumContent.SALT_GLAZED_BRICK.get()), "saltstone was not glazed");
        check(helper, player.getMainHandItem().getCount() == 2, "slurry used: " + (3 - player.getMainHandItem().getCount()));
        helper.setBlock(rel.east(), Blocks.STONE);
        var hit2 = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at.east()).add(0, 0.5, 0),
            net.minecraft.core.Direction.UP, at.east(), false);
        player.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND, hit2));
        check(helper, helper.getBlockState(rel.east()).is(Blocks.STONE), "plain stone was glazed");
        check(helper, player.getMainHandItem().getCount() == 2, "slurry was used on plain stone");
        player.discard();
        helper.succeed();
    }

    // --- Week 11: Ward Gate ---

    private static final com.fundamentum.element.ElementRef GATE_FIRE =
        com.fundamentum.element.ElementRef.parse("#fundamentum:element/fire");
    private static final com.fundamentum.element.ElementRef GATE_ICE =
        com.fundamentum.element.ElementRef.parse("#fundamentum:element/ice");

    /** Two jambs 2 blocks apart along x at y=2, z=3; returns the west jamb. */
    private static com.oculifelis.fulgurum.content.WardGateJambBlockEntity wardGatePair(GameTestHelper helper) {
        helper.setBlock(new BlockPos(2, 2, 3), FulgurumContent.WARD_GATE_JAMB.get());
        helper.setBlock(new BlockPos(5, 2, 3), FulgurumContent.WARD_GATE_JAMB.get());
        var jamb = helper.getBlockEntity(new BlockPos(2, 2, 3), com.oculifelis.fulgurum.content.WardGateJambBlockEntity.class);
        check(helper, jamb.span() == 2, "jambs did not link across 2 blocks: " + jamb.span());
        return jamb;
    }

    private static ItemStack wardCore(@org.jetbrains.annotations.Nullable Identifier temperedIn) {
        ItemStack core = new ItemStack(FulgurumItems.TEMPERED_CORE.get());
        core.set(com.oculifelis.fulgurum.registry.FulgurumComponents.REACTION_ID.get(), OVERLOAD);
        if (temperedIn != null) core.set(com.oculifelis.fulgurum.registry.FulgurumComponents.CRADLE_TEMPERED_IN.get(), temperedIn);
        return core;
    }

    private static void giveAura(net.minecraft.world.entity.LivingEntity e, com.fundamentum.element.ElementRef ref) {
        com.fundamentum.element.ElementAuras.apply(e, ref,
            new com.fundamentum.element.ElementAuras.AuraDef(java.util.Optional.of(ref), 1.0F, 400, 0.0F, 3, 0.0F), null);
    }

    private static net.minecraft.world.entity.Mob gateHusk(GameTestHelper helper, int x) {
        var husk = helper.spawn(net.minecraft.world.entity.EntityTypes.HUSK, new BlockPos(x, 2, 3));
        husk.setNoAi(true);
        return husk;
    }

    private static void wardGateNetherCoreMatching(GameTestHelper helper) {
        var jamb = wardGatePair(helper);
        check(helper, jamb.install(wardCore(net.minecraft.world.level.Level.NETHER.identifier())), "core was refused");
        int max = jamb.charges();
        var burning = gateHusk(helper, 3);
        var frozen = gateHusk(helper, 4);
        giveAura(burning, GATE_FIRE);
        giveAura(frozen, GATE_ICE);
        int stripped = jamb.scan(helper.getLevel());
        check(helper, stripped == 1, "stripped " + stripped + " creatures, expected 1");
        check(helper, com.fundamentum.element.ElementAuras.find(burning, GATE_FIRE) == null, "fire aura stayed on");
        check(helper, com.fundamentum.element.ElementAuras.find(frozen, GATE_ICE) != null, "ice aura came off an overload core");
        check(helper, jamb.charges() == max - 1, "charges " + jamb.charges() + " of " + max);
        check(helper, jamb.scan(helper.getLevel()) == 0, "debounce let a second strip through");
        burning.discard();
        frozen.discard();
        helper.succeed();
    }

    private static void wardGateEndCoreStripsAll(GameTestHelper helper) {
        var jamb = wardGatePair(helper);
        check(helper, jamb.install(wardCore(net.minecraft.world.level.Level.END.identifier())), "core was refused");
        var frozen = gateHusk(helper, 3);
        giveAura(frozen, GATE_ICE);
        check(helper, jamb.scan(helper.getLevel()) == 1, "end core did not strip the ice aura");
        check(helper, com.fundamentum.element.ElementAuras.get(frozen).isEmpty(), "auras stayed on");
        var outside = helper.spawn(net.minecraft.world.entity.EntityTypes.HUSK, new BlockPos(3, 2, 6));
        outside.setNoAi(true);
        giveAura(outside, GATE_ICE);
        jamb.scan(helper.getLevel());
        check(helper, !com.fundamentum.element.ElementAuras.get(outside).isEmpty(), "creature outside the doorway was stripped");
        frozen.discard();
        outside.discard();
        helper.succeed();
    }

    private static void wardGatePlayerUntouched(GameTestHelper helper) {
        var jamb = wardGatePair(helper);
        check(helper, jamb.install(wardCore(net.minecraft.world.level.Level.END.identifier())), "core was refused");
        var player = FulgurumGameTests.testPlayer(helper);
        BlockPos at = helper.absolutePos(new BlockPos(3, 2, 3));
        player.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        giveAura(player, GATE_FIRE);
        check(helper, !jamb.scanOne(helper.getLevel(), player), "a walking player was stripped");
        check(helper, !com.fundamentum.element.ElementAuras.get(player).isEmpty(), "player aura came off");
        player.setShiftKeyDown(true);
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(FulgurumItems.ASSAYING_GLASS.get()));
        check(helper, jamb.scanOne(helper.getLevel(), player), "a sneaking assayer was not stripped");
        check(helper, com.fundamentum.element.ElementAuras.get(player).isEmpty(), "assayer aura stayed on");
        player.discard();
        helper.succeed();
    }

    private static void wardGateGroundedBlocksAura(GameTestHelper helper) {
        var jamb = wardGatePair(helper);
        check(helper, jamb.install(wardCore(null)), "core was refused");
        var husk = gateHusk(helper, 3);
        giveAura(husk, GATE_FIRE);
        check(helper, jamb.scan(helper.getLevel()) == 1, "fire aura was not stripped");
        check(helper, com.oculifelis.fulgurum.content.WardGates.grounded(husk), "stripped husk was not grounded");
        giveAura(husk, GATE_FIRE);
        check(helper, com.fundamentum.element.ElementAuras.get(husk).isEmpty(), "a grounded husk took a new aura");
        ItemStack second = wardCore(null);
        var partner = helper.getBlockEntity(new BlockPos(5, 2, 3), com.oculifelis.fulgurum.content.WardGateJambBlockEntity.class);
        check(helper, !partner.install(second), "partner jamb took a second core");
        helper.runAfterDelay(45, () -> {
            check(helper, !com.oculifelis.fulgurum.content.WardGates.grounded(husk), "husk stayed grounded past the rule time");
            husk.discard();
            helper.succeed();
        });
    }

    // --- Week 12: Fulgurite Tuning ---

    private static final Identifier EL_FIRE = Identifier.fromNamespaceAndPath("fundamentum", "fire");
    private static final Identifier EL_ELECTRIC = Identifier.fromNamespaceAndPath("fundamentum", "electric");
    private static final Identifier EL_ICE = Identifier.fromNamespaceAndPath("fundamentum", "ice");

    private static ArcTuneView tuneOf(ItemStack stack) {
        var t = stack.get(com.oculifelis.fulgurum.registry.FulgurumComponents.ARC_TUNE.get());
        return t == null ? null : new ArcTuneView(t.element(), t.charges(), t.resonance());
    }

    private record ArcTuneView(Identifier element, int charges, boolean resonance) {}

    private static void rodTuningForkStepsElements(GameTestHelper helper) {
        ItemStack fork = new ItemStack(FulgurumContent.ARC_FORK.get());
        check(helper, com.oculifelis.fulgurum.content.ArcForkItem.tuneFromReaction(fork, OVERLOAD), "fork did not tune");
        check(helper, EL_FIRE.equals(tuneOf(fork).element()), "first element was " + tuneOf(fork));
        com.oculifelis.fulgurum.content.ArcForkItem.tuneFromReaction(fork, OVERLOAD);
        check(helper, EL_ELECTRIC.equals(tuneOf(fork).element()), "second element was " + tuneOf(fork));
        com.oculifelis.fulgurum.content.ArcForkItem.tuneFromReaction(fork, OVERLOAD);
        check(helper, EL_FIRE.equals(tuneOf(fork).element()), "did not wrap back to fire: " + tuneOf(fork));
        check(helper, com.oculifelis.fulgurum.content.RodTuning.matches(EL_FIRE, OVERLOAD), "fire does not match overload");
        check(helper, !com.oculifelis.fulgurum.content.RodTuning.matches(EL_ICE, OVERLOAD), "ice matched overload");
        check(helper, !com.oculifelis.fulgurum.content.ArcForkItem.tuneFromReaction(fork,
            Identifier.fromNamespaceAndPath("fulgurum", "no_such_reaction")), "an unknown reaction tuned the fork");
        helper.succeed();
    }

    private static void rodTuningMatchingCatch(GameTestHelper helper) {
        var player = FulgurumGameTests.testPlayer(helper);
        var husk = helper.spawn(net.minecraft.world.entity.EntityTypes.HUSK, new BlockPos(2, 2, 2));
        husk.setNoAi(true);
        ItemStack fork = new ItemStack(FulgurumContent.ARC_FORK.get());
        fork.set(com.oculifelis.fulgurum.registry.FulgurumComponents.ARC_TUNE.get(),
            new com.oculifelis.fulgurum.content.ArcTune(EL_FIRE, 0, false));
        ItemStack rod = new ItemStack(FulgurumItems.FULGURITE_ROD.get());
        check(helper, com.oculifelis.fulgurum.content.RodTuning.tuneRod(fork, rod), "rod did not tune");
        int full = com.oculifelis.fulgurum.content.RodTuning.chargesPerTune();
        check(helper, tuneOf(rod).charges() == full, "rod charges " + tuneOf(rod));
        double bonus = com.oculifelis.fulgurum.content.RodTuning.onCatch(player, rod, OVERLOAD, husk);
        check(helper, Math.abs(bonus - 0.15) < 1e-6, "matching bonus was " + bonus);
        check(helper, tuneOf(rod).charges() == full - 1, "charge not spent: " + tuneOf(rod));
        double none = com.oculifelis.fulgurum.content.RodTuning.onCatch(player, rod, FREEZE, husk);
        check(helper, none == 0.0, "non-matching catch gave " + none);
        check(helper, tuneOf(rod).charges() == full - 1, "non-matching catch spent a charge");
        rod.set(com.oculifelis.fulgurum.registry.FulgurumComponents.ARC_TUNE.get(),
            new com.oculifelis.fulgurum.content.ArcTune(EL_FIRE, 1, false));
        com.oculifelis.fulgurum.content.RodTuning.onCatch(player, rod, OVERLOAD, husk);
        check(helper, tuneOf(rod) == null, "spent rod kept its tune");
        husk.discard();
        player.discard();
        helper.succeed();
    }

    private static void rodTuningPulseCooldown(GameTestHelper helper) {
        var player = FulgurumGameTests.testPlayer(helper);
        int cd = com.oculifelis.fulgurum.content.RodTuning.pulseCooldown();
        check(helper, com.oculifelis.fulgurum.content.RodTuning.claimPulse(player, 1000), "first pulse refused");
        check(helper, !com.oculifelis.fulgurum.content.RodTuning.claimPulse(player, 1000 + cd - 1), "pulse during cooldown");
        check(helper, com.oculifelis.fulgurum.content.RodTuning.claimPulse(player, 1000 + cd), "pulse after cooldown refused");
        player.discard();
        helper.succeed();
    }

    private static void rodTuningRecipeKeepsFork(GameTestHelper helper) {
        var level = helper.getLevel();
        ItemStack fork = new ItemStack(FulgurumContent.ARC_FORK.get());
        ItemStack rod = new ItemStack(FulgurumItems.FULGURITE_ROD.get());
        var blank = net.minecraft.world.item.crafting.CraftingInput.of(2, 1, List.of(rod, fork));
        check(helper, level.recipeAccess().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, blank, level).isEmpty(),
            "a blank fork tuned a rod");
        fork.set(com.oculifelis.fulgurum.registry.FulgurumComponents.ARC_TUNE.get(),
            new com.oculifelis.fulgurum.content.ArcTune(EL_ELECTRIC, 0, true));
        var input = net.minecraft.world.item.crafting.CraftingInput.of(2, 1, List.of(rod, fork));
        var hit = level.recipeAccess().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level);
        check(helper, hit.isPresent(), "rod and tuned fork did not match");
        ItemStack out = hit.get().value().assemble(input);
        check(helper, out.is(FulgurumItems.FULGURITE_ROD.get()), "result was " + out);
        var t = tuneOf(out);
        check(helper, t != null && EL_ELECTRIC.equals(t.element()) && t.resonance()
            && t.charges() == com.oculifelis.fulgurum.content.RodTuning.chargesPerTune(), "rod tune was " + t);
        var left = hit.get().value().getRemainingItems(input);
        boolean kept = false;
        for (ItemStack s : left) kept |= s.is(FulgurumContent.ARC_FORK.get());
        check(helper, kept, "the fork was used up");
        helper.succeed();
    }

    // --- Week 13: Fieldbook Press ---

    private static Identifier rx(String path) {
        return Identifier.fromNamespaceAndPath("fundamentum", path);
    }

    private static void slipStampAndShare(GameTestHelper helper) {
        var author = FulgurumGameTests.testPlayer(helper);
        com.fundamentum.unlock.Unlocks.grant(author, com.oculifelis.fulgurum.content.SpecimenSlips.unlockOf(rx("melt")));
        com.fundamentum.unlock.Unlocks.grant(author, com.oculifelis.fulgurum.content.SpecimenSlips.unlockOf(rx("vaporize")));
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, FulgurumContent.FIELDBOOK_PRESS.get());
        var press = helper.getBlockEntity(pos, com.oculifelis.fulgurum.content.FieldbookPressBlockEntity.class);
        check(helper, press.seat(author, FulgurumItems.createFieldbook()), "the Fieldbook was not seated");
        check(helper, press.addInk(new ItemStack(net.minecraft.world.item.Items.INK_SAC)) && press.ink() == 8,
            "ink sac gave " + press.ink());
        ItemStack paper = new ItemStack(net.minecraft.world.item.Items.PAPER, 2);
        ItemStack slip = press.stamp(author, paper);
        var rec = com.oculifelis.fulgurum.content.SpecimenSlips.record(slip);
        check(helper, rec != null && rec.reactions().equals(List.of(rx("melt"), rx("vaporize"))), "slip held " + rec);
        check(helper, paper.getCount() == 1 && press.ink() == 7, "paper or ink not used");
        var reader = FulgurumGameTests.testPlayer(helper);
        reader.getInventory().setItem(9, FulgurumItems.createFieldbook());
        reader.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, slip);
        slip.getItem().use(helper.getLevel(), reader, net.minecraft.world.InteractionHand.MAIN_HAND);
        check(helper, com.oculifelis.fulgurum.content.SpecimenSlips.known(reader).size() == 2,
            "reader knows " + com.oculifelis.fulgurum.content.SpecimenSlips.known(reader));
        check(helper, reader.totalExperience == 0, "slip gave experience with the rule off");
        check(helper, !slip.isEmpty(), "slip was used up");
        helper.succeed();
    }

    private static void slipRereadIdempotent(GameTestHelper helper) {
        ItemStack slip = com.oculifelis.fulgurum.content.SpecimenSlips.stamp(
            new ItemStack(FulgurumContent.SPECIMEN_SLIP.get()), List.of(rx("melt"), rx("vaporize")), "tester");
        var bookless = FulgurumGameTests.testPlayer(helper);
        bookless.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, slip);
        slip.getItem().use(helper.getLevel(), bookless, net.minecraft.world.InteractionHand.MAIN_HAND);
        check(helper, com.oculifelis.fulgurum.content.SpecimenSlips.known(bookless).isEmpty(), "studied with no Fieldbook");
        var reader = FulgurumGameTests.testPlayer(helper);
        var both = List.of(rx("melt"), rx("vaporize"));
        check(helper, com.oculifelis.fulgurum.content.SpecimenSlips.study(reader, both) == 2, "first read did not learn 2");
        check(helper, com.oculifelis.fulgurum.content.SpecimenSlips.study(reader, both) == 0, "second read learned again");
        check(helper, com.oculifelis.fulgurum.content.SpecimenSlips.known(reader).size() == 2, "known count changed");
        helper.succeed();
    }

    private static void specimenCaseBatchStudy(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, FulgurumContent.SPECIMEN_CASE.get());
        var box = helper.getBlockEntity(pos, com.oculifelis.fulgurum.content.SpecimenCaseBlockEntity.class);
        ItemStack blank = new ItemStack(FulgurumContent.SPECIMEN_SLIP.get());
        ItemStack one = com.oculifelis.fulgurum.content.SpecimenSlips.stamp(blank,
            List.of(rx("blight"), rx("detonate"), rx("electrocute"), rx("freeze")), "tester");
        ItemStack two = com.oculifelis.fulgurum.content.SpecimenSlips.stamp(blank, List.of(rx("melt"), rx("overload")), "tester");
        check(helper, box.insert(one) && box.insert(two), "slips were refused");
        check(helper, !box.insert(blank), "a blank slip went in");
        check(helper, helper.getBlockState(pos).getValue(com.oculifelis.fulgurum.content.SpecimenCaseBlock.SLIPS) == 2,
            "block state did not show 2 slips");
        var reader = FulgurumGameTests.testPlayer(helper);
        int learned = box.studyAll(reader);
        check(helper, learned == 6, "case taught " + learned);
        check(helper, box.insert(one) && box.insert(two) && !box.insert(one), "the case took a fifth slip");
        helper.succeed();
    }

    // --- Week 14: Moon-Tempered Shards ---

    private static void lunarTrayBrineSteep(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, FulgurumContent.LUNAR_CRUCIBLE_TRAY.get());
        var tray = helper.getBlockEntity(pos, com.oculifelis.fulgurum.content.LunarCrucibleTrayBlockEntity.class);
        Identifier full = Identifier.fromNamespaceAndPath("perigee", "full_brine");
        check(helper, tray.fill(full), "brine was not poured");
        check(helper, tray.insert(pureShard()), "shard was not placed");
        int ticks = 0;
        while (com.oculifelis.fulgurum.content.PhaseSteeping.phase(tray.shard()) == null && ticks < 2000) {
            tray.advance(false, false);
            ticks++;
        }
        ItemStack out = tray.shard();
        check(helper, full.equals(com.oculifelis.fulgurum.content.PhaseSteeping.phase(out)), "phase was "
            + com.oculifelis.fulgurum.content.PhaseSteeping.phase(out));
        check(helper, ticks == 400, "brine steep took " + ticks + " ticks");
        check(helper, ShardGradeHelper.PURE.equals(ShardGradeHelper.getGrade(out)), "grade became " + ShardGradeHelper.getGrade(out));
        check(helper, OVERLOAD.equals(FulgurumItems.reactionId(out)), "reaction changed");
        check(helper, tray.medium() == null, "brine was not used up");
        helper.succeed();
    }

    private static void lunarTraySoloNeedsNight(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, FulgurumContent.LUNAR_CRUCIBLE_TRAY.get());
        var tray = helper.getBlockEntity(pos, com.oculifelis.fulgurum.content.LunarCrucibleTrayBlockEntity.class);
        check(helper, !tray.addCatalyst(), "amethyst went in with no water");
        check(helper, tray.fill(com.oculifelis.fulgurum.content.LunarCrucibleTrayBlockEntity.WATER), "water was not poured");
        tray.insert(pureShard());
        for (int i = 0; i < 700; i++) tray.advance(true, true);
        check(helper, tray.progress() == 0, "plain water steeped without amethyst");
        check(helper, tray.addCatalyst(), "amethyst was refused");
        for (int i = 0; i < 700; i++) tray.advance(false, true);
        for (int i = 0; i < 700; i++) tray.advance(true, false);
        check(helper, tray.progress() == 0, "night dew steeped by day or under a roof, progress " + tray.progress());
        int ticks = 0;
        while (com.oculifelis.fulgurum.content.PhaseSteeping.phase(tray.shard()) == null && ticks < 2000) {
            tray.advance(true, true);
            ticks++;
        }
        check(helper, ticks == 600, "night dew took " + ticks + " ticks");
        check(helper, com.oculifelis.fulgurum.content.PhaseSteeping.NIGHT.equals(
            com.oculifelis.fulgurum.content.PhaseSteeping.phase(tray.shard())), "night phase missing");
        helper.succeed();
    }

    private static void cairnPhaseNightRadius(GameTestHelper helper) {
        BlockPos rel = new BlockPos(1, 2, 1);
        helper.setBlock(rel.below(), Blocks.STONE);
        helper.setBlock(rel, FulgurumBlocks.WARDING_CAIRN.get());
        WardingCairnBlockEntity cairn = helper.getBlockEntity(rel, WardingCairnBlockEntity.class);
        cairn.socketCrystal(OVERLOAD, false, ShardGradeHelper.FLAWED);
        int base = cairn.effectiveRadius(false);
        cairn.setPhase(Identifier.fromNamespaceAndPath("perigee", "new_brine"));
        check(helper, cairn.effectiveRadius(false) == base, "brine phase changed the day radius");
        check(helper, cairn.effectiveRadius(true) == base + 4, "brine night radius " + cairn.effectiveRadius(true) + " from " + base);
        check(helper, cairn.hidesParticles(), "new tide trait did not hide particles");
        cairn.setPhase(com.oculifelis.fulgurum.content.PhaseSteeping.NIGHT);
        check(helper, cairn.effectiveRadius(true) == base + 2, "night dew radius " + cairn.effectiveRadius(true));
        cairn.setPhase(Identifier.fromNamespaceAndPath("perigee", "waning_brine"));
        check(helper, cairn.effectiveRadius(false) == base + 2, "waning day radius " + cairn.effectiveRadius(false));
        ItemStack out = cairn.removeCrystal();
        check(helper, Identifier.fromNamespaceAndPath("perigee", "waning_brine").equals(
            com.oculifelis.fulgurum.content.PhaseSteeping.phase(out)), "phase lost when the crystal came out");
        check(helper, cairn.phase() == null, "empty cairn kept a phase");
        helper.succeed();
    }

    private static void phaseRestepReplaces(GameTestHelper helper) {
        ItemStack shard = pureShard();
        ItemStack night = com.oculifelis.fulgurum.content.PhaseSteeping.tune(shard, com.oculifelis.fulgurum.content.PhaseSteeping.NIGHT);
        Identifier full = Identifier.fromNamespaceAndPath("perigee", "full_brine");
        ItemStack again = com.oculifelis.fulgurum.content.PhaseSteeping.tune(night, full);
        check(helper, full.equals(com.oculifelis.fulgurum.content.PhaseSteeping.phase(again)), "re-steep kept the old phase");
        check(helper, ShardGradeHelper.PURE.equals(ShardGradeHelper.getGrade(again)), "re-steep changed the grade");
        check(helper, com.oculifelis.fulgurum.content.PhaseSteeping.radiusBonus(full, true) == 5,
            "full tide bonus " + com.oculifelis.fulgurum.content.PhaseSteeping.radiusBonus(full, true));
        check(helper, com.oculifelis.fulgurum.content.PhaseSteeping.radiusBonus(full, false) == 0, "full tide gave a day bonus");
        check(helper, com.oculifelis.fulgurum.content.PhaseSteeping.phase(shard) == null, "tuning changed the original stack");
        helper.succeed();
    }

    // --- Week 15: Seasoning Cellar ---

    private static com.oculifelis.fulgurum.content.SaltMillBlockEntity mill(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, FulgurumContent.SALT_MILL.get());
        return helper.getBlockEntity(pos, com.oculifelis.fulgurum.content.SaltMillBlockEntity.class);
    }

    private static void saltMillBatchSeasoning(GameTestHelper helper) {
        var mill = mill(helper, new BlockPos(1, 2, 1));
        check(helper, mill.load(FulgurumItems.createSalt(VAPORIZE, 2)) == 2, "salt was not loaded");
        ItemStack beef = new ItemStack(Items.COOKED_BEEF, 8);
        ItemStack out = mill.grind(beef, com.oculifelis.fulgurum.content.Seasoning.maxPerClick());
        check(helper, out.getCount() == 8 && out.is(Items.COOKED_BEEF), "seasoned " + out);
        check(helper, VAPORIZE.equals(out.get(com.oculifelis.fulgurum.registry.FulgurumComponents.SEASONING.get())),
            "seasoning was " + out.get(com.oculifelis.fulgurum.registry.FulgurumComponents.SEASONING.get()));
        check(helper, mill.salt().isEmpty(), "salt left " + mill.salt().getCount());
        check(helper, mill.partial() == 0, "partial uses " + mill.partial());
        helper.succeed();
    }

    private static void saltMillPartialDose(GameTestHelper helper) {
        var mill = mill(helper, new BlockPos(1, 2, 1));
        mill.load(FulgurumItems.createSalt(FREEZE, 1));
        ItemStack out = mill.grind(new ItemStack(Items.BAKED_POTATO, 1), 8);
        check(helper, out.getCount() == 1, "seasoned " + out.getCount());
        check(helper, mill.salt().isEmpty(), "salt left " + mill.salt().getCount());
        check(helper, mill.partial() == 3, "partial uses " + mill.partial());
        ItemStack more = mill.grind(new ItemStack(Items.BAKED_POTATO, 5), 8);
        check(helper, more.getCount() == 3, "leftover pinch seasoned " + more.getCount());
        check(helper, FREEZE.equals(more.get(com.oculifelis.fulgurum.registry.FulgurumComponents.SEASONING.get())), "wrong reaction");
        check(helper, mill.partial() == 0 && mill.mealsReady() == 0, "mill still has uses");
        helper.succeed();
    }

    private static void saltMillRejectsSeasoned(GameTestHelper helper) {
        var mill = mill(helper, new BlockPos(1, 2, 1));
        mill.load(FulgurumItems.createSalt(VAPORIZE, 4));
        ItemStack seasoned = com.oculifelis.fulgurum.content.Seasoning.season(new ItemStack(Items.BREAD), FREEZE, 4);
        check(helper, mill.grind(seasoned, 8).isEmpty(), "a seasoned meal was seasoned again");
        check(helper, mill.grind(new ItemStack(Items.ROTTEN_FLESH, 4), 8).isEmpty(), "rotten flesh was seasoned");
        check(helper, mill.grind(new ItemStack(Items.STONE, 4), 8).isEmpty(), "stone was seasoned");
        check(helper, mill.salt().getCount() == 4, "salt was spent on refused food");
        helper.succeed();
    }

    private static void saltMillHopperOutput(GameTestHelper helper) {
        var mill = mill(helper, new BlockPos(1, 2, 1));
        int salt = com.oculifelis.fulgurum.content.SaltMillBlockEntity.SALT;
        int food = com.oculifelis.fulgurum.content.SaltMillBlockEntity.FOOD;
        int out = com.oculifelis.fulgurum.content.SaltMillBlockEntity.OUT;
        ItemStack s = FulgurumItems.createSalt(VAPORIZE, 3);
        check(helper, mill.canPlaceItemThroughFace(salt, s, net.minecraft.core.Direction.UP), "hopper could not feed salt");
        check(helper, !mill.canPlaceItemThroughFace(food, new ItemStack(Items.STONE), net.minecraft.core.Direction.UP),
            "hopper fed stone as food");
        mill.setItem(salt, s);
        mill.setItem(food, new ItemStack(Items.COOKED_PORKCHOP, 10));
        helper.runAfterDelay(30, () -> {
            ItemStack done = mill.getItem(out);
            check(helper, done.getCount() == 10, "hopper output " + done);
            check(helper, mill.getItem(food).isEmpty(), "food left " + mill.getItem(food));
            check(helper, mill.canTakeItemThroughFace(out, done, net.minecraft.core.Direction.DOWN), "bottom could not pull output");
            check(helper, mill.partial() == 2, "partial uses " + mill.partial());
            helper.succeed();
        });
    }

    private static void spiceRackSwap(GameTestHelper helper) {
        BlockPos millPos = new BlockPos(1, 2, 1);
        var mill = mill(helper, millPos);
        BlockPos rackPos = new BlockPos(2, 2, 1);
        helper.setBlock(rackPos, FulgurumContent.SPICE_RACK.get());
        var rack = helper.getBlockEntity(rackPos, com.oculifelis.fulgurum.content.SpiceRackBlockEntity.class);
        Identifier melt = Identifier.fromNamespaceAndPath("fundamentum", "melt");
        mill.load(FulgurumItems.createSalt(VAPORIZE, 5));
        check(helper, rack.insert(0, FulgurumItems.createSalt(melt, 7)) == 7, "melt salt did not go on the rack");
        check(helper, rack.insert(0, new ItemStack(Items.SUGAR)) == 0, "sugar went on the rack");
        check(helper, rack.swapWithMill(0), "swap failed");
        check(helper, melt.equals(FulgurumItems.reactionId(mill.salt())) && mill.salt().getCount() == 7,
            "mill holds " + mill.salt());
        check(helper, VAPORIZE.equals(FulgurumItems.reactionId(rack.jar(0))) && rack.jar(0).getCount() == 5,
            "rack holds " + rack.jar(0));
        helper.succeed();
    }

    // Week 16: Hollow Catcher

    private static com.oculifelis.fulgurum.content.BreatherSiphonBlockEntity siphon(GameTestHelper helper, BlockPos rel) {
        helper.setBlock(rel, FulgurumContent.BREATHER_SIPHON.get());
        var be = helper.getBlockEntity(rel, com.oculifelis.fulgurum.content.BreatherSiphonBlockEntity.class);
        check(helper, be != null, "no siphon at " + rel);
        return be;
    }

    private static int analog(GameTestHelper helper, BlockPos rel) {
        BlockPos abs = helper.absolutePos(rel);
        var level = helper.getLevel();
        return level.getBlockState(abs).getAnalogOutputSignal(level, abs, net.minecraft.core.Direction.NORTH);
    }

    private static void breatherSiphonSoloCharge(GameTestHelper helper) {
        BlockPos sp = place(helper, 3, FulgurumBlocks.CATCHER_SPIRE.get());
        var siphon = siphon(helper, sp.above());
        check(helper, siphon.spire() != null, "siphon on a spire reads unmounted");
        check(helper, capture(helper, sp.east(2)) != null, "first reaction not caught");
        check(helper, capture(helper, sp.east(2)) != null, "second reaction not caught");
        check(helper, spire(helper, sp).storedCount() == 2, "spire should still hold both shards");
        check(helper, siphon.charges() == 2, "siphon holds " + siphon.charges() + " charges");
        check(helper, analog(helper, sp.above()) == 7, "comparator reads " + analog(helper, sp.above()));
        helper.succeed();
    }

    private static void breatherSiphonOnConduit(GameTestHelper helper) {
        BlockPos sp = place(helper, 3, FulgurumBlocks.CATCHER_SPIRE.get());
        helper.setBlock(sp.above(), FulgurumContent.SPIRE_CONDUIT.get());
        helper.setBlock(sp.above(2), FulgurumContent.SPIRE_CONDUIT.get());
        var siphon = siphon(helper, sp.above(3));
        check(helper, helper.absolutePos(sp).equals(siphon.spire()), "siphon did not find the spire under its conduits");
        check(helper, capture(helper, sp.east(2)) != null, "reaction not caught");
        check(helper, siphon.charges() == 1, "siphon on a conduit holds " + siphon.charges() + " charges");
        helper.succeed();
    }

    private static void breatherSiphonChargeCap(GameTestHelper helper) {
        BlockPos sp = place(helper, 3, FulgurumBlocks.CATCHER_SPIRE.get());
        var siphon = siphon(helper, sp.above());
        for (int i = 0; i < 6; i++) capture(helper, sp.east(2));
        check(helper, siphon.charges() == 4, "charges went to " + siphon.charges());
        check(helper, analog(helper, sp.above()) == 15, "comparator reads " + analog(helper, sp.above()));
        helper.succeed();
    }

    private static void breatherSiphonRedstoneReset(GameTestHelper helper) {
        BlockPos sp = place(helper, 3, FulgurumBlocks.CATCHER_SPIRE.get());
        var siphon = siphon(helper, sp.above());
        capture(helper, sp.east(2));
        capture(helper, sp.east(2));
        check(helper, siphon.charges() == 2, "charges before the pulse " + siphon.charges());
        helper.setBlock(sp.above().north(), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(2, () -> {
            check(helper, siphon.charges() == 0, "redstone left " + siphon.charges() + " charges");
            check(helper, analog(helper, sp.above()) == 0, "comparator reads " + analog(helper, sp.above()));
            helper.succeed();
        });
    }

    private static void breatherSiphonUnmounted(GameTestHelper helper) {
        BlockPos sp = place(helper, 3, FulgurumBlocks.CATCHER_SPIRE.get());
        helper.setBlock(sp.above(), Blocks.STONE);
        var loose = siphon(helper, sp.above(2));
        check(helper, loose.spire() == null, "siphon on stone reads mounted");
        check(helper, capture(helper, sp.east(2)) != null, "reaction not caught");
        check(helper, loose.charges() == 0, "siphon off the spire took a charge");
        check(helper, loose.caught(false) == 0 && loose.charges() == 0, "unmounted siphon took a direct catch");
        helper.succeed();
    }

    // --- week 17: Tempered Talismans ---

    private static ItemStack locketWith(@org.jetbrains.annotations.Nullable Identifier temperedIn) {
        ItemStack core = FulgurumItems.createCore(rx("melt"), 1);
        if (temperedIn != null) core.set(com.oculifelis.fulgurum.registry.FulgurumComponents.CRADLE_TEMPERED_IN.get(), temperedIn);
        ItemStack locket = new ItemStack(FulgurumContent.CORE_LOCKET.get());
        com.oculifelis.fulgurum.content.CoreLockets.setCore(locket, core);
        return locket;
    }

    private static float locketHit(GameTestHelper helper, net.minecraft.server.level.ServerPlayer player,
                                   ResourceKey<net.minecraft.world.damagesource.DamageType> type) {
        var src = com.fundamentum.damage.SharedDamage.source(helper.getLevel(), type);
        return locketHit(player, src);
    }

    private static float locketHit(net.minecraft.server.level.ServerPlayer player, net.minecraft.world.damagesource.DamageSource src) {
        var event = new net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent(player,
            new net.neoforged.neoforge.common.damagesource.DamageContainer(src, 10.0F));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
        return event.getAmount();
    }

    private static ItemStack wornLocket(net.minecraft.server.level.ServerPlayer player) {
        return com.fundamentum.slots.Slots.firstMatching(player, s -> s.is(FulgurumContent.CORE_LOCKET.get()))
            .map(com.fundamentum.slots.Slots.Worn::stack).orElse(ItemStack.EMPTY);
    }

    private static int locketCharges(net.minecraft.server.level.ServerPlayer player) {
        return com.oculifelis.fulgurum.content.CoreLockets.charges(com.oculifelis.fulgurum.content.CoreLockets.core(wornLocket(player)));
    }

    private static net.minecraft.server.level.ServerPlayer locketPlayer(GameTestHelper helper, ItemStack locket) {
        var player = FulgurumGameTests.testPlayer(helper);
        check(helper, com.fundamentum.slots.Slots.tryEquip(player, "necklace", locket).isPresent(),
            "locket would not go in the necklace slot");
        return player;
    }

    private static void coreLocketNetherMatching(GameTestHelper helper) {
        var player = locketPlayer(helper, locketWith(net.minecraft.world.level.Level.NETHER.identifier()));
        near(helper, locketHit(helper, player, com.fundamentum.damage.SharedDamage.FIRE), 8.2, "nether core fire cut");
        check(helper, locketCharges(player) == 119, "stability after one hit: " + locketCharges(player));
        // a second hit inside the debounce is still cut but spends nothing
        near(helper, locketHit(helper, player, com.fundamentum.damage.SharedDamage.FIRE), 8.2, "second fire cut");
        check(helper, locketCharges(player) == 119, "debounce failed, stability " + locketCharges(player));
        player.discard();
        helper.succeed();
    }

    private static void coreLocketNonMatching(GameTestHelper helper) {
        var player = locketPlayer(helper, locketWith(net.minecraft.world.level.Level.NETHER.identifier()));
        near(helper, locketHit(helper, player, com.fundamentum.damage.SharedDamage.ELECTRIC), 10.0, "electric hit on a melt core");
        check(helper, locketCharges(player) == 120, "uncut hit spent a charge: " + locketCharges(player));
        player.discard();
        helper.succeed();
    }

    private static void coreLocketEndAll(GameTestHelper helper) {
        var player = locketPlayer(helper, locketWith(net.minecraft.world.level.Level.END.identifier()));
        near(helper, locketHit(helper, player, com.fundamentum.damage.SharedDamage.ELECTRIC), 9.0, "end core electric cut");
        near(helper, locketHit(player, helper.getLevel().damageSources().generic()), 10.0, "plain hit was cut");
        player.discard();
        helper.succeed();
    }

    private static void coreLocketShatters(GameTestHelper helper) {
        ItemStack locket = locketWith(net.minecraft.world.level.Level.NETHER.identifier());
        ItemStack core = com.oculifelis.fulgurum.content.CoreLockets.core(locket);
        core.set(com.oculifelis.fulgurum.registry.FulgurumComponents.GATE_CHARGES.get(), 1);
        com.oculifelis.fulgurum.content.CoreLockets.setCore(locket, core);
        var player = locketPlayer(helper, locket);
        near(helper, locketHit(helper, player, com.fundamentum.damage.SharedDamage.FIRE), 8.2, "last charge still cut");
        ItemStack worn = wornLocket(player);
        check(helper, !worn.isEmpty(), "locket was destroyed with its core");
        check(helper, com.oculifelis.fulgurum.content.CoreLockets.core(worn).isEmpty(), "spent core did not shatter");
        near(helper, locketHit(helper, player, com.fundamentum.damage.SharedDamage.FIRE), 10.0, "empty locket still cut");
        player.discard();
        helper.succeed();
    }

    private static void coreLocketSetAndTake(GameTestHelper helper) {
        var player = FulgurumGameTests.testPlayer(helper);
        var main = net.minecraft.world.InteractionHand.MAIN_HAND;
        ItemStack locket = new ItemStack(FulgurumContent.CORE_LOCKET.get());
        player.setItemInHand(main, locket);
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, FulgurumItems.createCore(rx("melt"), 2));
        locket.use(helper.getLevel(), player, main);
        check(helper, !com.oculifelis.fulgurum.content.CoreLockets.core(locket).isEmpty(), "core was not set");
        check(helper, player.getOffhandItem().getCount() == 1, "core stack not used: " + player.getOffhandItem().getCount());
        locket.use(helper.getLevel(), player, main);
        check(helper, player.getOffhandItem().getCount() == 1, "a second core went into a full locket");
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        locket.use(helper.getLevel(), player, main);
        check(helper, com.oculifelis.fulgurum.content.CoreLockets.core(locket).isEmpty(), "core was not taken back");
        check(helper, player.getInventory().countItem(FulgurumItems.TEMPERED_CORE.get()) == 1, "taken core not in the inventory");
        player.discard();
        helper.succeed();
    }

    // --- week 18: Calcined Mortar ---

    private static void tileRun(GameTestHelper helper, int from, int to) {
        for (int x = from; x <= to; x++) helper.setBlock(new BlockPos(x, 1, 3), FulgurumContent.CONDUCTIVE_TILE.get());
    }

    private static void conductiveTileSpireRoute(GameTestHelper helper) {
        BlockPos sp = place(helper, 0, FulgurumBlocks.CATCHER_SPIRE.get());
        tileRun(helper, 1, 12);
        BlockPos caught = capture(helper, new BlockPos(12, 3, 3));
        check(helper, helper.absolutePos(sp).equals(caught), "tile run did not lead to the spire: " + caught);
        check(helper, spire(helper, sp).storedCount() == 1, "spire holds " + spire(helper, sp).storedCount());
        helper.succeed();
    }

    private static void conductiveTileRunCap(GameTestHelper helper) {
        BlockPos sp = place(helper, 0, FulgurumBlocks.CATCHER_SPIRE.get());
        tileRun(helper, 1, 15);
        BlockPos caught = capture(helper, new BlockPos(15, 3, 3));
        check(helper, caught == null, "a 15 tile run reached the spire");
        check(helper, spire(helper, sp).storedCount() == 0, "spire stored a reaction past the run cap");
        helper.succeed();
    }

    private static void conductiveTileGroundStake(GameTestHelper helper) {
        BlockPos basin = place(helper, 0, FulgurumBlocks.REACTION_BASIN.get());
        BlockPos stake = place(helper, 4, FulgurumContent.GROUND_STAKE.get());
        link(helper, stake, basin);
        tileRun(helper, 5, 12);
        var zombie = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityTypes.ZOMBIE, new BlockPos(12, 2, 3));
        helper.setBlock(new BlockPos(12, 1, 2), Blocks.OAK_PLANKS);
        helper.setBlock(new BlockPos(12, 2, 2), Blocks.FIRE);
        overload(helper, zombie, 4.0F);
        helper.assertBlockNotPresent(Blocks.FIRE, new BlockPos(12, 2, 2));
        var be = helper.getBlockEntity(basin, com.oculifelis.fulgurum.world.ReactionBasinBlockEntity.class);
        near(helper, be.groundProgress(), 0.15, "basin progress through the tile run");
        helper.succeed();
    }

    // --- Week 19: Reaction Prism ---

    private static void react(GameTestHelper helper, net.minecraft.world.entity.LivingEntity target, String path) {
        Identifier id = rx(path);
        var reaction = com.fundamentum.element.ElementReactions.TABLE.get(id);
        check(helper, reaction != null, id + " is not loaded");
        var event = new com.fundamentum.element.ElementEvents.Reaction(id, reaction, target,
            helper.getLevel().damageSources().generic(),
            new com.fundamentum.element.ElementAuras.Aura("#fundamentum:element/fire", 1.0F, 1, 0L, 200L, 0.0F), 1.0F, 0);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
    }

    private static com.oculifelis.fulgurum.content.SignalPrismBlockEntity prism(GameTestHelper helper) {
        BlockPos rel = place(helper, 1, FulgurumContent.SIGNAL_PRISM.get());
        return helper.getBlockEntity(rel, com.oculifelis.fulgurum.content.SignalPrismBlockEntity.class);
    }

    private static void signalPrismMemoryLatch(GameTestHelper helper) {
        var prism = prism(helper);
        check(helper, prism.comparator() == 0, "fresh prism gave " + prism.comparator());
        var zombie = zombieAt(helper, 5);
        react(helper, zombie, "melt");
        check(helper, prism.comparator() == 3, "melt gave " + prism.comparator() + ", expected 3");
        react(helper, zombie, "freeze");
        check(helper, prism.comparator() == 5, "freeze gave " + prism.comparator() + ", expected 5");
        BlockPos far = helper.absolutePos(new BlockPos(1, 2, 3)).offset(20, 0, 0);
        check(helper, com.oculifelis.fulgurum.content.SignalPrisms.heard(helper.getLevel(), far, rx("melt")) == 0,
            "a reaction 20 blocks away was heard");
        int analog = helper.getLevel().getBlockState(prism.getBlockPos())
            .getAnalogOutputSignal(helper.getLevel(), prism.getBlockPos(), net.minecraft.core.Direction.NORTH);
        check(helper, analog == 5, "block comparator output " + analog);
        zombie.discard();
        helper.runAfterDelay(100, () -> {
            check(helper, prism.comparator() == 5, "memory faded to " + prism.comparator());
            helper.succeed();
        });
    }

    private static void signalPrismFilterMatch(GameTestHelper helper) {
        var prism = prism(helper);
        var player = FulgurumGameTests.testPlayer(helper);
        ItemStack shard = FulgurumItems.createShard(rx("vaporize"), 1);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, shard);
        prism.use(shard, player, net.minecraft.world.InteractionHand.MAIN_HAND, null);
        check(helper, rx("vaporize").equals(prism.filter()), "filter not set: " + prism.filter());
        var zombie = zombieAt(helper, 5);
        react(helper, zombie, "melt");
        check(helper, prism.comparator() == 0, "unmatched melt gave " + prism.comparator());
        react(helper, zombie, "vaporize");
        check(helper, prism.comparator() == 15, "matched vaporize gave " + prism.comparator());
        zombie.discard();
        player.discard();
        helper.runAfterDelay(45, () -> {
            check(helper, prism.comparator() == 0, "pulse still on: " + prism.comparator());
            helper.succeed();
        });
    }

    private static void signalPrismSlipAndClear(GameTestHelper helper) {
        var prism = prism(helper);
        var player = FulgurumGameTests.testPlayer(helper);
        var main = net.minecraft.world.InteractionHand.MAIN_HAND;
        ItemStack blank = new ItemStack(FulgurumContent.SPECIMEN_SLIP.get(), 2);
        player.setItemInHand(main, blank);
        prism.use(blank, player, main, null);
        check(helper, blank.getCount() == 2, "a slip was used with nothing heard");
        var zombie = zombieAt(helper, 5);
        react(helper, zombie, "melt");
        zombie.discard();
        prism.use(blank, player, main, null);
        check(helper, blank.getCount() == 1, "blank slip not used: " + blank.getCount());
        boolean stamped = false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            var rec = com.oculifelis.fulgurum.content.SpecimenSlips.record(player.getInventory().getItem(i));
            if (rec != null && rec.reactions().contains(rx("melt"))) stamped = true;
        }
        check(helper, stamped, "no slip stamped with melt");
        player.setItemInHand(main, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        prism.use(ItemStack.EMPTY, player, main, null);
        check(helper, prism.latched() == null && prism.filter() == null, "prism not cleared");
        check(helper, prism.comparator() == 0, "cleared prism gave " + prism.comparator());
        player.discard();
        helper.succeed();
    }

    // --- Week 20: Arc Compass ---

    private static void arcCompassShardSweep(GameTestHelper helper) {
        var level = helper.getLevel();
        net.minecraft.world.phys.Vec3 from = helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2, 1.5));
        var shard = new net.minecraft.world.entity.item.ItemEntity(level, from.x + 20, from.y, from.z,
            FulgurumItems.createShard(rx("melt"), 1));
        shard.setNoGravity(true);
        shard.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        shard.setPickUpDelay(32767);
        level.addFreshEntity(shard);
        var stone = new net.minecraft.world.entity.item.ItemEntity(level, from.x + 4, from.y, from.z,
            new ItemStack(Blocks.COBBLESTONE));
        stone.setNoGravity(true);
        stone.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        stone.setPickUpDelay(32767);
        level.addFreshEntity(stone);
        var target = com.oculifelis.fulgurum.content.ArcCompass.resolve(level, from,
            com.oculifelis.fulgurum.content.ArcCompass.SHARD, null);
        check(helper, target.isPresent(), "no shard found");
        check(helper, target.get().distanceTo(shard.position()) < 0.01, "locked on " + target.get() + ", shard at " + shard.position());
        shard.discard();
        stone.discard();
        var none = com.oculifelis.fulgurum.content.ArcCompass.resolve(level, from,
            com.oculifelis.fulgurum.content.ArcCompass.SHARD, null);
        check(helper, none.isEmpty() || none.get().distanceTo(from) > 19.0, "still locked with the shard gone");
        helper.succeed();
    }

    private static void arcCompassAuraIgnoresPlayers(GameTestHelper helper) {
        var level = helper.getLevel();
        net.minecraft.world.phys.Vec3 from = helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2, 1.5));
        var player = levelPlayer(helper);
        try {
            player.teleportTo(from.x, from.y, from.z - 10);
            var fire = com.fundamentum.element.ElementRef.parse("#fundamentum:element/fire");
            com.fundamentum.element.ElementAuras.apply(player, fire,
                new com.fundamentum.element.ElementAuras.AuraDef(java.util.Optional.of(fire), 1.0F, 400, 0.0F, 1, 0.0F), null);
            var husk = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityTypes.HUSK, new BlockPos(1, 2, 1));
            husk.setNoGravity(true);
            husk.teleportTo(from.x, from.y, from.z + 25);
            var ice = com.fundamentum.element.ElementRef.parse("#fundamentum:element/ice");
            com.fundamentum.element.ElementAuras.apply(husk, ice,
                new com.fundamentum.element.ElementAuras.AuraDef(java.util.Optional.of(ice), 1.0F, 400, 0.0F, 1, 0.0F), null);
            check(helper, !com.fundamentum.element.ElementAuras.get(player).isEmpty(), "player has no aura");
            check(helper, !com.fundamentum.element.ElementAuras.get(husk).isEmpty(), "husk has no aura");
            var target = com.oculifelis.fulgurum.content.ArcCompass.resolve(level, from,
                com.oculifelis.fulgurum.content.ArcCompass.AURA, null);
            check(helper, target.isPresent(), "no aura target found");
            check(helper, target.get().distanceTo(husk.position()) < 0.01,
                "locked on " + target.get() + ", husk at " + husk.position() + ", player at " + player.position());
            husk.discard();
        } finally {
            level.removePlayerImmediately(player, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        }
        helper.succeed();
    }

    private static void arcCompassModeCycle(GameTestHelper helper) {
        var player = FulgurumGameTests.testPlayer(helper);
        var main = net.minecraft.world.InteractionHand.MAIN_HAND;
        ItemStack compass = new ItemStack(FulgurumContent.ARC_COMPASS.get());
        player.setItemInHand(main, compass);
        check(helper, com.oculifelis.fulgurum.content.ArcCompass.mode(compass) == 0, "fresh compass not in Shard Sweep");
        int[] want = {1, 2, 0};
        for (int w : want) {
            compass.getItem().use(helper.getLevel(), player, main);
            int m = com.oculifelis.fulgurum.content.ArcCompass.mode(player.getItemInHand(main));
            check(helper, m == w, "mode " + m + ", expected " + w);
        }
        player.discard();
        helper.succeed();
    }

    private static void arcCompassStormFrontNeedle(GameTestHelper helper) {
        BlockPos spireRel = new BlockPos(5, 2, 3);
        helper.setBlock(spireRel.below(), Blocks.STONE);
        helper.setBlock(spireRel, FulgurumBlocks.CATCHER_SPIRE.get());
        BlockPos spireAbs = helper.absolutePos(spireRel);
        var player = FulgurumGameTests.testPlayer(helper);
        ItemStack compass = new ItemStack(FulgurumContent.ARC_COMPASS.get());
        com.oculifelis.fulgurum.content.ArcCompass.cycle(compass);
        com.oculifelis.fulgurum.content.ArcCompass.cycle(compass);
        check(helper, com.oculifelis.fulgurum.content.ArcCompass.mode(compass) == com.oculifelis.fulgurum.content.ArcCompass.STORM,
            "not in Storm Front");
        helper.succeedWhen(() -> {
            com.oculifelis.fulgurum.content.ArcCompass.tick(compass, helper.getLevel(), player);
            var tracker = compass.get(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER);
            check(helper, tracker != null && tracker.target().isPresent(), "needle has no target yet");
            check(helper, tracker.target().get().pos().equals(spireAbs)
                && tracker.target().get().dimension().equals(helper.getLevel().dimension()),
                "needle points at " + tracker.target().get() + ", spire at " + spireAbs);
        });
    }

    // --- Week 21: Shatter Salts ---

    private static BlockPos saltStrip(GameTestHelper helper, int x, String reaction) {
        BlockPos rel = place(helper, x, FulgurumContent.SHATTER_SALT.get());
        var be = helper.getLevel().getBlockEntity(helper.absolutePos(rel));
        check(helper, be instanceof com.oculifelis.fulgurum.content.ShatterSaltBlockEntity, "no strip at " + rel);
        ((com.oculifelis.fulgurum.content.ShatterSaltBlockEntity) be).setReaction(rx(reaction));
        return rel;
    }

    private static void shatterSaltFrostZombie(GameTestHelper helper) {
        BlockPos strip = saltStrip(helper, 2, "freeze");
        check(helper, com.oculifelis.fulgurum.content.ShatterSalts.element(rx("freeze")) != null, "freeze has no lead element");
        var zombie = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityTypes.HUSK, strip);
        float h0 = zombie.getHealth();
        helper.succeedWhen(() -> {
            check(helper, helper.getBlockState(strip).isAir(), "strip still there");
            check(helper, !com.fundamentum.element.ElementAuras.get(zombie).isEmpty(), "zombie has no aura");
            check(helper, zombie.getHealth() == h0, "zombie took damage: " + zombie.getHealth() + " of " + h0);
        });
    }

    private static void shatterSaltIgnoresPlayerAndPet(GameTestHelper helper) {
        BlockPos strip = saltStrip(helper, 2, "freeze");
        BlockPos abs = helper.absolutePos(strip);
        var level = helper.getLevel();
        var player = levelPlayer(helper);
        try {
            player.teleportTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5);
            check(helper, !com.oculifelis.fulgurum.content.ShatterSalts.tryTrigger(level, abs), "a player set the strip off");
            var wolf = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityTypes.WOLF, strip);
            wolf.tame(player);
            check(helper, !com.oculifelis.fulgurum.content.ShatterSalts.tryTrigger(level, abs), "a tame wolf set the strip off");
            check(helper, helper.getBlockState(strip).is(FulgurumContent.SHATTER_SALT.get()), "strip broke");
            wolf.discard();
        } finally {
            level.removePlayerImmediately(player, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        }
        helper.succeed();
    }

    private static void shatterSaltMeltChain(GameTestHelper helper) {
        BlockPos frost = saltStrip(helper, 2, "freeze");
        BlockPos melt = saltStrip(helper, 5, "melt");
        var level = helper.getLevel();
        var zombie = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityTypes.HUSK, frost);
        float h0 = zombie.getHealth();
        check(helper, com.oculifelis.fulgurum.content.ShatterSalts.tryTrigger(level, helper.absolutePos(frost)), "frost strip did not break");
        check(helper, !com.fundamentum.element.ElementAuras.get(zombie).isEmpty(), "no ice aura after the frost strip");
        check(helper, zombie.getHealth() == h0, "frost strip hurt the zombie");
        BlockPos m = helper.absolutePos(melt);
        zombie.teleportTo(m.getX() + 0.5, m.getY(), m.getZ() + 0.5);
        check(helper, com.oculifelis.fulgurum.content.ShatterSalts.tryTrigger(level, m), "melt strip did not break");
        check(helper, zombie.getHealth() < h0, "melt strip did not set off a reaction (health " + zombie.getHealth() + ")");
        helper.succeed();
    }

    // --- Week 22: Chime Resonator ---

    private static com.oculifelis.fulgurum.world.ReactionBasinBlockEntity chimeBasin(GameTestHelper helper, int x, double start) {
        BlockPos basin = place(helper, x, FulgurumBlocks.REACTION_BASIN.get());
        var be = helper.getBlockEntity(basin, com.oculifelis.fulgurum.world.ReactionBasinBlockEntity.class);
        if (start > 0) be.addGroundCharge(rx("melt"), start);
        return be;
    }

    private static void chimePlateBellCatalyzes(GameTestHelper helper) {
        place(helper, 4, FulgurumContent.CRYSTAL_STRIKER_PLATE.get());
        var be = chimeBasin(helper, 5, 0.5);
        BlockPos bell = new BlockPos(4, 4, 3);
        helper.setBlock(bell.above(), Blocks.STONE);
        helper.setBlock(bell, Blocks.BELL.defaultBlockState().setValue(net.minecraft.world.level.block.BellBlock.ATTACHMENT,
            net.minecraft.world.level.block.state.properties.BellAttachType.CEILING));
        var bellBlock = (net.minecraft.world.level.block.BellBlock) Blocks.BELL;
        check(helper, bellBlock.attemptToRing(helper.getLevel(), helper.absolutePos(bell), net.minecraft.core.Direction.NORTH),
            "the bell did not ring");
        near(helper, be.groundProgress(), 0.56, "basin progress after one vanilla bell ring");
        // the plate is resting: a second ring straight away adds nothing
        bellBlock.attemptToRing(helper.getLevel(), helper.absolutePos(bell), net.minecraft.core.Direction.NORTH);
        near(helper, be.groundProgress(), 0.56, "basin progress during the plate's rest");
        helper.succeed();
    }

    private static void chimePlateCampanileGain(GameTestHelper helper) {
        place(helper, 4, FulgurumContent.CRYSTAL_STRIKER_PLATE.get());
        var be = chimeBasin(helper, 5, 0.5);
        place(helper, 6, FulgurumContent.CRYSTAL_STRIKER_PLATE.get());
        var level = helper.getLevel();
        int fed = com.oculifelis.fulgurum.content.ChimeResonators.resonate(level, helper.absolutePos(new BlockPos(4, 3, 3)), true);
        check(helper, fed == 1, "a Campanile ring fed " + fed + " basins, expected 1");
        near(helper, be.groundProgress(), 0.62, "basin progress after a Campanile ring");
        // a second plate on the same basin is blocked by the basin's own rest
        fed = com.oculifelis.fulgurum.content.ChimeResonators.resonate(level, helper.absolutePos(new BlockPos(6, 3, 3)), true);
        check(helper, fed == 0, "a second plate fed a resting basin");
        near(helper, be.groundProgress(), 0.62, "basin progress during its rest");
        helper.succeed();
    }

    private static void chimePlateIdleBasin(GameTestHelper helper) {
        place(helper, 4, FulgurumContent.CRYSTAL_STRIKER_PLATE.get());
        var be = chimeBasin(helper, 5, 0.0);
        int fed = com.oculifelis.fulgurum.content.ChimeResonators.resonate(helper.getLevel(),
            helper.absolutePos(new BlockPos(4, 3, 3)), false);
        check(helper, fed == 0 && be.lastReaction() == null, "a basin with no reaction took progress");
        near(helper, be.groundProgress(), 0.0, "idle basin progress");
        helper.succeed();
    }

    // --- Week 23: Lightning Catcher ---

    /** Spire at (x,2,3), two conduits, the catcher at (x,5,3) and a Grade Tray beside it; returns the catcher. */
    private static com.oculifelis.fulgurum.content.LightningCatcherBlockEntity catcherTower(GameTestHelper helper, int x) {
        place(helper, x, FulgurumBlocks.CATCHER_SPIRE.get());
        helper.setBlock(new BlockPos(x, 3, 3), FulgurumContent.SPIRE_CONDUIT.get());
        helper.setBlock(new BlockPos(x, 4, 3), FulgurumContent.SPIRE_CONDUIT.get());
        helper.setBlock(new BlockPos(x, 5, 3), FulgurumContent.LIGHTNING_CATCHER.get());
        helper.setBlock(new BlockPos(x + 1, 5, 3), FulgurumContent.GRADE_TRAY.get());
        BlockPos abs = helper.absolutePos(new BlockPos(x, 5, 3));
        check(helper, com.oculifelis.fulgurum.content.LightningCatchers.towerHeight(helper.getLevel(), abs) == 2,
            "tower height " + com.oculifelis.fulgurum.content.LightningCatchers.towerHeight(helper.getLevel(), abs));
        check(helper, com.oculifelis.fulgurum.content.LightningCatchers.openSky(helper.getLevel(), abs), "catcher cannot see the sky");
        var be = helper.getBlockEntity(new BlockPos(x, 5, 3), com.oculifelis.fulgurum.content.LightningCatcherBlockEntity.class);
        check(helper, be != null, "no catcher block entity");
        return be;
    }

    private static net.minecraft.world.entity.LightningBolt bolt(GameTestHelper helper, BlockPos rel) {
        var bolt = net.minecraft.world.entity.EntityTypes.LIGHTNING_BOLT.create(helper.getLevel(),
            net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        check(helper, bolt != null, "no bolt");
        BlockPos abs = helper.absolutePos(rel);
        bolt.setPos(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5);
        return bolt;
    }

    private static void lightningCatcherNaturalBolt(GameTestHelper helper) {
        var catcher = catcherTower(helper, 1);
        BlockPos top = helper.absolutePos(new BlockPos(1, 5, 3));
        var b = bolt(helper, new BlockPos(6, 2, 6));
        var r = com.oculifelis.fulgurum.content.LightningCatchers.handle(helper.getLevel(), b);
        check(helper, top.equals(r.catcher()), "bolt was not pulled to the catcher");
        check(helper, b.blockPosition().equals(top.above()), "bolt sits at " + b.blockPosition());
        check(helper, !r.shard().isEmpty() && r.shard().is(FulgurumItems.REACTION_SHARD.get()), "no shard made");
        check(helper, ShardGradeHelper.PURE.equals(ShardGradeHelper.getGrade(r.shard())), "shard grade " + ShardGradeHelper.getGrade(r.shard()));
        var tray = helper.getBlockEntity(new BlockPos(2, 5, 3), GradeTrayBlockEntity.class);
        check(helper, tray.count() == 1, "tray holds " + tray.count());
        check(helper, catcher.cooldownLeft() > 0 && catcher.comparator() == 15, "catcher is not cooling");
        b.discard();
        helper.succeed();
    }

    private static void lightningCatcherTridentBolt(GameTestHelper helper) {
        var catcher = catcherTower(helper, 1);
        var player = levelPlayer(helper);
        var far = bolt(helper, new BlockPos(6, 2, 6));
        far.setCause(player);
        var r1 = com.oculifelis.fulgurum.content.LightningCatchers.handle(helper.getLevel(), far);
        check(helper, r1.catcher() == null, "a trident bolt was pulled off its target");
        var direct = bolt(helper, new BlockPos(1, 6, 3));
        direct.setCause(player);
        var r2 = com.oculifelis.fulgurum.content.LightningCatchers.handle(helper.getLevel(), direct);
        check(helper, r2.catcher() != null && r2.shard().isEmpty(), "a trident bolt made a shard");
        check(helper, catcher.cooldownLeft() == 0, "a trident bolt started the cooldown");
        far.discard();
        direct.discard();
        helper.getLevel().removePlayerImmediately(player, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        helper.succeed();
    }

    private static void lightningCatcherCooldown(GameTestHelper helper) {
        catcherTower(helper, 1);
        var first = bolt(helper, new BlockPos(5, 2, 1));
        var r1 = com.oculifelis.fulgurum.content.LightningCatchers.handle(helper.getLevel(), first);
        check(helper, !r1.shard().isEmpty(), "first bolt made no shard");
        var second = bolt(helper, new BlockPos(5, 2, 1));
        var r2 = com.oculifelis.fulgurum.content.LightningCatchers.handle(helper.getLevel(), second);
        check(helper, r2.catcher() != null, "a bolt during the cooldown was not caught");
        check(helper, r2.shard().isEmpty(), "a bolt during the cooldown made a shard");
        var tray = helper.getBlockEntity(new BlockPos(2, 5, 3), GradeTrayBlockEntity.class);
        check(helper, tray.count() == 1, "tray holds " + tray.count());
        first.discard();
        second.discard();
        helper.succeed();
    }

    // --- Week 24: Core Stabilizer ---

    /** A lit Pure-fuelled cairn at rel, standing on stone or on a Basalt Pedestal. */
    private static com.oculifelis.fulgurum.content.WarmingCairnBlockEntity litCairn(GameTestHelper helper, BlockPos rel, boolean pedestal) {
        helper.setBlock(rel.below(), pedestal ? FulgurumContent.BASALT_PEDESTAL.get() : Blocks.STONE);
        helper.setBlock(rel, FulgurumContent.WARMING_CAIRN.get());
        var cairn = helper.getBlockEntity(rel, com.oculifelis.fulgurum.content.WarmingCairnBlockEntity.class);
        check(helper, cairn.fuel(hearth(ShardGradeHelper.PURE)), "cairn refused a pure shard");
        return cairn;
    }

    private static com.oculifelis.fulgurum.content.BasaltPedestalBlockEntity pedestalAt(GameTestHelper helper, BlockPos rel) {
        var p = helper.getBlockEntity(rel, com.oculifelis.fulgurum.content.BasaltPedestalBlockEntity.class);
        check(helper, p != null, "no pedestal at " + rel);
        return p;
    }

    private static void coreStabilizerDry(GameTestHelper helper) {
        var plain = litCairn(helper, new BlockPos(1, 2, 1), false);
        var steady = litCairn(helper, new BlockPos(5, 2, 1), true);
        int start = plain.burnTicks();
        check(helper, steady.burnTicks() == start, "cairns started unequal");
        near(helper, com.oculifelis.fulgurum.content.CoreStabilizers.reduction(helper.getLevel(),
            helper.absolutePos(new BlockPos(5, 2, 1))), 0.5, "dry pedestal cut");
        helper.runAtTickTime(200, () -> {
            int a = start - plain.burnTicks();
            int b = start - steady.burnTicks();
            check(helper, a >= 190, "plain cairn spent only " + a);
            check(helper, Math.abs(b * 2 - a) <= 3, "pedestal cairn spent " + b + " against " + a);
            helper.succeed();
        });
    }

    private static void coreStabilizerCoolant(GameTestHelper helper) {
        var plain = litCairn(helper, new BlockPos(1, 2, 1), false);
        var brined = litCairn(helper, new BlockPos(4, 2, 1), true);
        var watered = litCairn(helper, new BlockPos(7, 2, 1), true);
        var brinePed = pedestalAt(helper, new BlockPos(4, 1, 1));
        var waterPed = pedestalAt(helper, new BlockPos(7, 1, 1));
        check(helper, brinePed.fill(com.oculifelis.fulgurum.content.CoreStabilizers.BRINE, 250), "pedestal refused brine");
        check(helper, waterPed.fill(com.oculifelis.fulgurum.content.CoreStabilizers.WATER, 1000), "pedestal refused water");
        check(helper, !waterPed.fill(com.oculifelis.fulgurum.content.CoreStabilizers.BRINE, 250), "brine mixed into water");
        near(helper, brinePed.reduction(), 0.65, "brine cut");
        near(helper, waterPed.reduction(), 0.55, "water cut");
        int start = plain.burnTicks();
        helper.runAtTickTime(200, () -> {
            int a = start - plain.burnTicks();
            int brine = start - brined.burnTicks();
            int water = start - watered.burnTicks();
            check(helper, Math.abs(brine * 100 - a * 35) <= 300, "brine cairn spent " + brine + " against " + a);
            check(helper, Math.abs(water * 100 - a * 45) <= 300, "water cairn spent " + water + " against " + a);
            check(helper, brinePed.tankMb() == 249, "brine tank holds " + brinePed.tankMb());
            check(helper, waterPed.tankMb() == 999, "water tank holds " + waterPed.tankMb());
            helper.succeed();
        });
    }

    private static void coreStabilizerNoStack(GameTestHelper helper) {
        BlockPos cairnPos = new BlockPos(3, 3, 3);
        helper.setBlock(new BlockPos(3, 1, 3), FulgurumContent.BASALT_PEDESTAL.get());
        helper.setBlock(new BlockPos(3, 2, 3), FulgurumContent.BASALT_PEDESTAL.get());
        helper.setBlock(cairnPos, FulgurumContent.WARMING_CAIRN.get());
        var cairn = helper.getBlockEntity(cairnPos, com.oculifelis.fulgurum.content.WarmingCairnBlockEntity.class);
        check(helper, cairn.fuel(hearth(ShardGradeHelper.PURE)), "cairn refused a pure shard");
        var lower = pedestalAt(helper, new BlockPos(3, 1, 3));
        var upper = pedestalAt(helper, new BlockPos(3, 2, 3));
        check(helper, lower.fill(com.oculifelis.fulgurum.content.CoreStabilizers.BRINE, 250), "lower pedestal refused brine");
        double cut = com.oculifelis.fulgurum.content.CoreStabilizers.reduction(helper.getLevel(), helper.absolutePos(cairnPos));
        near(helper, cut, 0.5, "stacked pedestal cut");
        check(helper, !lower.wardActive() && upper.wardActive(), "only the top pedestal should feel the ward");
        // a pedestal under plain stone steadies nothing
        helper.setBlock(new BlockPos(7, 1, 3), FulgurumContent.BASALT_PEDESTAL.get());
        helper.setBlock(new BlockPos(7, 2, 3), Blocks.STONE);
        check(helper, com.oculifelis.fulgurum.content.CoreStabilizers.reduction(helper.getLevel(),
            helper.absolutePos(new BlockPos(7, 2, 3))) == 0.0, "stone was steadied");
        helper.runAtTickTime(130, () -> {
            check(helper, lower.tankMb() == 250, "lower pedestal drank " + (250 - lower.tankMb()));
            helper.succeed();
        });
    }

    /**
     * A fake player that stands in the level, so entity searches see it. A mock connection player would trip
     * Curios's datapack sync, which refuses to send to an unregistered channel.
     */
    private static net.minecraft.server.level.ServerPlayer levelPlayer(GameTestHelper helper) {
        var player = FulgurumGameTests.testPlayer(helper);
        helper.getLevel().addNewPlayer(player);
        return player;
    }

    // --- Week 25: Assayer's Kit ---

    private static ItemStack kitWith(int slot, ItemStack inside) {
        ItemStack kit = new ItemStack(FulgurumContent.ASSAYERS_KIT.get());
        var items = com.oculifelis.fulgurum.content.AssayersKits.read(kit);
        items.set(slot, inside);
        com.oculifelis.fulgurum.content.AssayersKits.write(kit, items);
        return kit;
    }

    private static ItemStack meltShard(int n, String grade) {
        ItemStack s = FulgurumItems.createShard(Identifier.fromNamespaceAndPath("fundamentum", "melt"), n);
        ShardGradeHelper.setGrade(s, grade);
        return s;
    }

    private static ItemStack flawedMelt(int n) {
        return meltShard(n, ShardGradeHelper.FLAWED);
    }

    private static void assayersKitSeatedFieldbook(GameTestHelper helper) {
        var player = FulgurumGameTests.testPlayer(helper);
        check(helper, !com.oculifelis.fulgurum.content.SpecimenSlips.hasFieldbook(player), "an empty player has a fieldbook");
        ItemStack book = FulgurumItems.createFieldbook();
        check(helper, com.oculifelis.fulgurum.content.AssayersKits.accepts(0, book), "instrument slot refused the fieldbook");
        check(helper, !com.oculifelis.fulgurum.content.AssayersKits.accepts(5, book), "a tube took the fieldbook");
        player.getInventory().setItem(4, kitWith(0, book));
        check(helper, com.oculifelis.fulgurum.content.SpecimenSlips.hasFieldbook(player), "seated fieldbook does not count");
        player.getInventory().setItem(4, kitWith(5, FulgurumItems.createFieldbook()));
        check(helper, !com.oculifelis.fulgurum.content.SpecimenSlips.hasFieldbook(player), "a book outside the instrument slots counted");
        helper.succeed();
    }

    private static int shardsInMain(net.minecraft.world.entity.player.Player player) {
        int n = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(FulgurumItems.REACTION_SHARD.get())) n += s.getCount();
        }
        return n;
    }

    private static net.minecraft.world.entity.item.ItemEntity touch(GameTestHelper helper, net.minecraft.world.entity.player.Player player, ItemStack stack) {
        var pos = helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 2.0, 2.5));
        var e = new net.minecraft.world.entity.item.ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, stack);
        helper.getLevel().addFreshEntity(e);
        e.setNoPickUpDelay();
        e.playerTouch(player);
        return e;
    }

    private static void assayersKitAutoCollect(GameTestHelper helper) {
        var player = FulgurumGameTests.testPlayer(helper);
        ItemStack kit = kitWith(3, flawedMelt(1));
        player.getInventory().setItem(0, kit);
        var e = touch(helper, player, flawedMelt(3));
        int tube = com.oculifelis.fulgurum.content.AssayersKits.read(player.getInventory().getItem(0)).get(3).getCount();
        check(helper, tube == 4, "tube holds " + tube);
        check(helper, e.isRemoved(), "the picked up shard entity is still there");
        check(helper, shardsInMain(player) == 0, "main inventory got " + shardsInMain(player) + " shards");
        // a different grade never starts a new tube
        var pure = meltShard(2, ShardGradeHelper.PURE);
        touch(helper, player, pure);
        check(helper, shardsInMain(player) == 2, "pure shards went " + shardsInMain(player) + " to the main inventory");
        check(helper, com.oculifelis.fulgurum.content.AssayersKits.read(player.getInventory().getItem(0)).get(4).isEmpty(),
            "a pure shard took an empty tube");
        // with collecting off the kit stays as it is
        com.oculifelis.fulgurum.content.AssayersKits.toggleCollect(player.getInventory().getItem(0));
        touch(helper, player, flawedMelt(1));
        check(helper, com.oculifelis.fulgurum.content.AssayersKits.read(player.getInventory().getItem(0)).get(3).getCount() == 4,
            "a kit with collecting off took a shard");
        check(helper, shardsInMain(player) == 3, "main inventory holds " + shardsInMain(player));
        helper.succeed();
    }

    private static void assayersKitRejects(GameTestHelper helper) {
        var player = FulgurumGameTests.testPlayer(helper);
        int sel = player.getInventory().getSelectedSlot();
        ItemStack kit = new ItemStack(FulgurumContent.ASSAYERS_KIT.get());
        player.getInventory().setItem(sel, kit);
        var menu = new com.oculifelis.fulgurum.content.AssayersKitMenu(1, player.getInventory(), sel);
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        ItemStack other = new ItemStack(FulgurumContent.ASSAYERS_KIT.get());
        check(helper, !menu.getSlot(0).mayPlace(pick) && !menu.getSlot(3).mayPlace(pick), "a pickaxe fit in the kit");
        check(helper, !menu.getSlot(0).mayPlace(other) && !menu.getSlot(3).mayPlace(other), "a kit fit in a kit");
        check(helper, !other.getItem().canFitInsideContainerItems(), "kits fit inside bundles and boxes");
        check(helper, menu.getSlot(3).mayPlace(flawedMelt(1)) && menu.getSlot(8).mayPlace(flawedMelt(1)), "a tube refused a shard");
        ItemStack glass = new ItemStack(FulgurumItems.ASSAYING_GLASS.get());
        check(helper, menu.getSlot(0).mayPlace(glass) && menu.getSlot(0).getMaxStackSize(glass) == 1, "instrument slot rules");
        menu.getSlot(0).set(glass);
        check(helper, com.oculifelis.fulgurum.content.AssayersKits.read(kit).get(0).is(FulgurumItems.ASSAYING_GLASS.get()),
            "the kit did not keep its instrument");
        int kitIndex = 9 + 27 + sel;
        check(helper, !menu.getSlot(kitIndex).mayPickup(player), "the open kit could be picked up");
        player.getInventory().setItem(9, pick.copy());
        check(helper, menu.quickMoveStack(player, 9).isEmpty() && player.getInventory().getItem(9).is(Items.DIAMOND_PICKAXE),
            "shift-click moved a pickaxe into the kit");
        menu.clicked(0, sel, net.minecraft.world.inventory.ContainerInput.SWAP, player);
        check(helper, player.getInventory().getItem(sel) == kit && menu.stillValid(player), "the open kit was swapped away");
        helper.succeed();
    }

    // --- Week 26: Triad Core ---

    /** Pedestal at y1, a cairn holding Overload at y2 and an empty Triad Core at y3, all at x2 z2. */
    private static com.oculifelis.fulgurum.content.TriadCoreBlockEntity triadColumn(GameTestHelper helper, boolean pedestal) {
        helper.setBlock(new BlockPos(2, 1, 2), pedestal ? FulgurumContent.BASALT_PEDESTAL.get() : Blocks.STONE);
        helper.setBlock(new BlockPos(2, 2, 2), FulgurumBlocks.WARDING_CAIRN.get());
        WardingCairnBlockEntity cairn = helper.getBlockEntity(new BlockPos(2, 2, 2), WardingCairnBlockEntity.class);
        cairn.socketCrystal(OVERLOAD, false);
        helper.setBlock(new BlockPos(2, 3, 2), FulgurumContent.TRIAD_CORE.get());
        return helper.getBlockEntity(new BlockPos(2, 3, 2), com.oculifelis.fulgurum.content.TriadCoreBlockEntity.class);
    }

    private static void triadCoreDualRules(GameTestHelper helper) {
        helper.setBlock(new BlockPos(2, 1, 2), FulgurumContent.BASALT_PEDESTAL.get());
        helper.setBlock(new BlockPos(2, 2, 2), FulgurumBlocks.WARDING_CAIRN.get());
        WardingCairnBlockEntity cairn = helper.getBlockEntity(new BlockPos(2, 2, 2), WardingCairnBlockEntity.class);
        cairn.socketCrystal(OVERLOAD, false);
        int before = cairn.effectiveRadius(false);
        helper.setBlock(new BlockPos(2, 3, 2), FulgurumContent.TRIAD_CORE.get());
        var core = helper.getBlockEntity(new BlockPos(2, 3, 2), com.oculifelis.fulgurum.content.TriadCoreBlockEntity.class);
        check(helper, core.harmonized(), "the column did not harmonize: " + core.dormantReason());
        ItemStack named = FulgurumItems.createCore(FREEZE, 1);
        named.set(com.oculifelis.fulgurum.registry.FulgurumComponents.CRADLE_TEMPERED_IN.get(), Identifier.parse("minecraft:the_end"));
        named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("End core"));
        check(helper, core.socket(named) != null, "the core refused a second rule");
        check(helper, cairn.hasRule(OVERLOAD) && cairn.hasRule(FREEZE), "the cairn did not run both rules");
        check(helper, !cairn.hasRule(VAPORIZE), "the cairn ran a rule nobody socketed");
        int max = com.oculifelis.fulgurum.content.TriadCores.hardMax();
        int want = Math.max(before, Math.min(before + com.oculifelis.fulgurum.content.TriadCores.radiusBonus(), max));
        check(helper, cairn.effectiveRadius(false) == want, "radius " + cairn.effectiveRadius(false) + " but wanted " + want);
        check(helper, cairn.effectiveRadius(false) <= Math.max(before, max), "the radius passed the hard cap");
        check(helper, core.comparator() == 15, "comparator read " + core.comparator() + " with both rules on");
        check(helper, core.socket(OVERLOAD, false, ShardGradeHelper.FLAWED) == null, "the core took the cairn's own rule");
        check(helper, FREEZE.equals(core.secondary()), "a refused duplicate replaced the second rule");
        var registries = helper.getLevel().registryAccess();
        var loaded = net.minecraft.world.level.block.entity.BlockEntity.loadStatic(core.getBlockPos(), core.getBlockState(),
            core.saveWithFullMetadata(registries), registries);
        check(helper, loaded instanceof com.oculifelis.fulgurum.content.TriadCoreBlockEntity copy
            && ItemStack.isSameItemSameComponents(named, copy.removeCrystal()), "the saved core lost its tempering origin");
        ItemStack out = core.removeCrystal();
        check(helper, ItemStack.isSameItemSameComponents(named, out), "the Triad Core stripped item components");
        check(helper, FREEZE.equals(FulgurumItems.reactionId(out)), "the core gave back the wrong crystal");
        check(helper, !cairn.hasRule(FREEZE) && cairn.hasRule(OVERLOAD), "the second rule outlived its crystal");
        helper.succeed();
    }

    private static void triadCoreDormant(GameTestHelper helper) {
        var core = triadColumn(helper, false);
        WardingCairnBlockEntity cairn = core.cairn();
        int plain = cairn.effectiveRadius(false);
        check(helper, "jade.fulgurum.triad_no_pedestal".equals(core.dormantReason()), "no pedestal gave " + core.dormantReason());
        core.socket(FREEZE, false, ShardGradeHelper.FLAWED);
        check(helper, FREEZE.equals(core.secondary()), "a dormant core lost its crystal");
        check(helper, !cairn.hasRule(FREEZE), "a dormant core ran its rule");
        check(helper, core.comparator() == 0, "a dormant core read " + core.comparator());
        check(helper, cairn.effectiveRadius(false) == plain, "a dormant core grew the field");
        helper.setBlock(new BlockPos(2, 1, 2), FulgurumContent.BASALT_PEDESTAL.get());
        check(helper, core.harmonized() && cairn.hasRule(FREEZE), "the column did not wake once the pedestal came back");
        helper.setBlock(new BlockPos(2, 2, 2), Blocks.AIR);
        check(helper, "jade.fulgurum.triad_no_cairn".equals(core.dormantReason()) && FREEZE.equals(core.secondary()),
            "breaking the cairn did not leave the core dormant with its crystal");
        helper.succeed();
    }

    private static void triadCoreFilters(GameTestHelper helper) {
        var tc = new Object() {
            boolean runs(String kind, boolean on, boolean night, boolean lunar) {
                return com.oculifelis.fulgurum.content.TriadCores.secondaryRuns(kind, on, night, lunar);
            }
        };
        String none = com.oculifelis.fulgurum.content.TriadCores.NONE;
        String night = com.oculifelis.fulgurum.content.TriadCores.NIGHT;
        String bell = com.oculifelis.fulgurum.content.TriadCores.BELL;
        check(helper, tc.runs(none, true, false, true), "no filter stopped the rule by day");
        check(helper, !tc.runs(night, true, false, true) && tc.runs(night, true, true, true), "the night filter ignored the clock");
        check(helper, tc.runs(night, true, false, false), "the night filter stopped the rule in a world with no moon");
        check(helper, tc.runs(bell, true, false, true) && !tc.runs(bell, false, false, true), "the bell switch did nothing");
        check(helper, com.oculifelis.fulgurum.content.TriadCores.filterKind(new ItemStack(Items.STONE)).isEmpty(), "stone counted as a filter");
        var player = FulgurumGameTests.testPlayer(helper);
        var zombie = helper.spawn(net.minecraft.world.entity.EntityTypes.ZOMBIE, new BlockPos(4, 1, 4));
        check(helper, com.oculifelis.fulgurum.content.TriadCores.isGuest(player), "a player was not a guest");
        check(helper, !com.oculifelis.fulgurum.content.TriadCores.isGuest(zombie), "a zombie was a guest");
        var core = triadColumn(helper, true);
        core.socket(FREEZE, false, ShardGradeHelper.FLAWED);
        check(helper, !core.exempts(player), "a core with no guest filter spared a player");
        check(helper, !core.bellToggle(), "a core with no bell filter answered a bell");
        check(helper, com.oculifelis.fulgurum.content.TriadCores.bellRung(helper.getLevel(), helper.absolutePos(new BlockPos(2, 1, 4))) == 0,
            "an unfiltered core flipped on a bell");
        check(helper, core.secondaryActive(false), "the second rule went off");
        zombie.discard();
        helper.succeed();
    }

    // --- Hook pass: Fundamentum signals and readouts ---

    private static final java.util.concurrent.atomic.AtomicInteger HEARD_CAIRN = new java.util.concurrent.atomic.AtomicInteger();
    private static final java.util.concurrent.atomic.AtomicInteger HEARD_STUDIED = new java.util.concurrent.atomic.AtomicInteger();
    private static boolean linksListening;

    private static void listenLinks() {
        if (linksListening) return;
        linksListening = true;
        com.fundamentum.link.Signals.listen(com.fundamentum.link.LinkIds.CAIRN_WARMED, s -> HEARD_CAIRN.incrementAndGet());
        com.fundamentum.link.Signals.listen(com.fundamentum.link.LinkIds.SPECIMEN_STUDIED, s -> HEARD_STUDIED.incrementAndGet());
    }

    private static void linkCairnSignalAndReadout(GameTestHelper helper) {
        listenLinks();
        BlockPos a = new BlockPos(1, 2, 1);
        ground(helper, a, FulgurumContent.WARMING_CAIRN.get());
        var q = com.fundamentum.link.Readouts.Query.at(helper.getLevel(), helper.absolutePos(a));
        var cold = com.fundamentum.link.Readouts.read(com.fundamentum.link.LinkIds.CAIRN_STATE, q);
        check(helper, cold.isPresent() && !cold.get().yes(), "an empty cairn read as warm");
        int before = HEARD_CAIRN.get();
        var cairn = helper.getBlockEntity(a, com.oculifelis.fulgurum.content.WarmingCairnBlockEntity.class);
        check(helper, cairn.fuel(hearth(ShardGradeHelper.FLAWED)), "cairn refused fuel");
        check(helper, HEARD_CAIRN.get() == before + 1, "the cairn did not post cairn_warmed");
        var warm = com.fundamentum.link.Readouts.read(com.fundamentum.link.LinkIds.CAIRN_STATE, q).orElseThrow();
        check(helper, warm.yes() && warm.number("warmth", 0) > 0.9 && warm.number("charge", 0) > 100, "warm cairn readout was " + warm);
        helper.succeed();
    }

    private static void linkSpecimenSignal(GameTestHelper helper) {
        listenLinks();
        var player = FulgurumGameTests.testPlayer(helper);
        int before = HEARD_STUDIED.get();
        com.oculifelis.fulgurum.content.SpecimenSlips.study(player, List.of());
        check(helper, HEARD_STUDIED.get() == before + 1, "studying did not post specimen_studied");
        helper.succeed();
    }

    private static void linkPrismSignatureReadout(GameTestHelper helper) {
        ItemStack shard = new ItemStack(FulgurumItems.REACTION_SHARD.get());
        shard.set(com.oculifelis.fulgurum.registry.FulgurumComponents.REACTION_ID.get(), rx("melt"));
        var got = com.fundamentum.link.Readouts.read(com.fundamentum.link.LinkIds.PRISM_SIGNATURE,
            com.fundamentum.link.Readouts.Query.of(shard)).orElseThrow();
        check(helper, got.text("signature", "").equals(rx("melt").toString()), "signature text was " + got.text("signature", ""));
        check(helper, got.value() == (rx("melt").toString().hashCode() & 0x7fffffff), "signature hash differed");
        check(helper, com.fundamentum.link.Readouts.read(com.fundamentum.link.LinkIds.PRISM_SIGNATURE,
            com.fundamentum.link.Readouts.Query.of(new ItemStack(Items.STONE))).isEmpty(), "a stone had a signature");
        // read through a monocle only for a wearer; nobody wearing one gives 0
        var plain = com.fundamentum.link.Readouts.read(com.fundamentum.link.LinkIds.MONOCLE_READ,
            com.fundamentum.link.Readouts.Query.of(shard)).orElseThrow();
        check(helper, !plain.yes(), "a stack read through a monocle with no wearer");
        helper.succeed();
    }

    private static void linkStormTollFeedsPlate(GameTestHelper helper) {
        place(helper, 4, FulgurumContent.CRYSTAL_STRIKER_PLATE.get());
        var be = chimeBasin(helper, 5, 0.5);
        BlockPos bell = helper.absolutePos(new BlockPos(4, 4, 3));
        com.fundamentum.link.Signals.post(com.fundamentum.link.Signal.of(com.fundamentum.link.LinkIds.STORM_TOLL, helper.getLevel(), bell).strength(32));
        near(helper, be.groundProgress(), 0.74, "basin progress after a storm toll");
        helper.succeed();
    }

    private static void linkPartnerAbsentNoEffect(GameTestHelper helper) {
        place(helper, 4, FulgurumContent.CRYSTAL_STRIKER_PLATE.get());
        var be = chimeBasin(helper, 5, 0.5);
        var query = com.fundamentum.link.Readouts.Query.at(helper.getLevel(), BlockPos.ZERO);
        for (String id : List.of("tempestas:wind", "campanile:bell_tuning", "perigee:phase", "votum:vow")) {
            var key = com.fundamentum.port.FId.of(id);
            var reading = com.fundamentum.link.Readouts.read(key, query);
            if (!net.neoforged.fml.ModList.get().isLoaded(key.namespace())) {
                check(helper, reading.isEmpty(), id + " answered with no partner mod");
            } else if (id.equals("perigee:phase")) {
                check(helper, reading.isPresent(), "installed Perigee did not report the current phase");
            }
        }
        near(helper, be.groundProgress(), 0.5, "basin progress with no partner signal");
        BlockPos basin = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().setBlock(basin, com.oculifelis.fulgurum.registry.FulgurumBlocks.REACTION_BASIN.get().defaultBlockState(), 3);
        check(helper, com.oculifelis.fulgurum.content.FulgurumLinks.lunarBeam(helper.getLevel(), basin) == 0.0,
            "a Reaction Basin with no prism received a lunar beam");
        helper.succeed();
    }

    private static void linkLunarBeamOpensBasin(GameTestHelper helper) {
        var rnd = net.minecraft.util.RandomSource.create(7L);
        check(helper, com.oculifelis.fulgurum.content.FulgurumLinks.basinOpen(true, 0.0, rnd), "open sky draws on the climate");
        check(helper, !com.oculifelis.fulgurum.content.FulgurumLinks.basinOpen(false, 0.0, rnd), "a roofed basin with no beam does not");
        check(helper, com.oculifelis.fulgurum.content.FulgurumLinks.basinOpen(false, 1.0, rnd), "a full beam opens a roofed basin");
        int open = 0;
        for (int i = 0; i < 400; i++) if (com.oculifelis.fulgurum.content.FulgurumLinks.basinOpen(false, 0.5, rnd)) open++;
        check(helper, open > 140 && open < 260, "a half beam opens about half the time, got " + open + "/400");
        helper.succeed();
    }
}
