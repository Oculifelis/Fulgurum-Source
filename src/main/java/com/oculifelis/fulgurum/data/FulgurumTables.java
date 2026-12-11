package com.oculifelis.fulgurum.data;

import com.fundamentum.climate.Climate;
import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.fundamentum.recipeview.RecipeViews;
import com.oculifelis.fulgurum.Fulgurum;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

public final class FulgurumTables {
    public static final DataTable<ReactionEntry> REACTIONS = DataTables.register(
            Fulgurum.id("reactions"),
            "fulgurum/reactions",
            ReactionEntry::fromJson
        )
        .keyField("reaction")
        .merge(DataTable.Merge.DEEP)
        .synced()
        .onLoad(table -> RecipeViews.refresh());

    public static final DataTable<BasinReagent> BASIN_REAGENTS = DataTables.register(
            Fulgurum.id("basin_reagents"),
            "fulgurum/basin_reagents",
            BasinReagent::fromJson
        )
        .merge(DataTable.Merge.DEEP)
        .synced()
        .onLoad(table -> RecipeViews.refresh());

    public static final DataTable<BasinTransmutation> BASIN_TRANSMUTATIONS = DataTables.register(
            Fulgurum.id("basin_transmutations"),
            "fulgurum/basin_transmutations",
            BasinTransmutation::fromJson
        )
        .merge(DataTable.Merge.DEEP)
        .synced()
        .onLoad(table -> RecipeViews.refresh());

    public static final DataTable<AmpouleEntry> AMPOULES = DataTables.register(
            Fulgurum.id("ampoules"),
            "fulgurum/ampoules",
            AmpouleEntry::fromJson
        )
        .keyField("id")
        .merge(DataTable.Merge.DEEP)
        .synced()
        .onLoad(table -> RecipeViews.refresh());

    public static final DataTable<MoonBonus> MOON_BONUSES = DataTables.register(
            Fulgurum.id("moon_bonuses"),
            "fulgurum/moon_bonuses",
            MoonBonus::fromJson
        )
        .merge(DataTable.Merge.DEEP)
        .synced();

    public static final DataTable<CrucibleRecipe> CRUCIBLE_RECIPES = DataTables.register(
            Fulgurum.id("crucible_recipes"),
            "fulgurum/crucible_recipes",
            CrucibleRecipe::fromJson
        )
        .merge(DataTable.Merge.DEEP)
        .synced()
        .onLoad(table -> RecipeViews.refresh());

    public static final DataTable<StrikeRule> STRIKES = DataTables.register(
            Fulgurum.id("strikes"),
            "fulgurum/strikes",
            StrikeRule::fromJson
        )
        .merge(DataTable.Merge.DEEP)
        .synced();

    public static final DataTable<ResonanceRule> RESONANCES = DataTables.register(
            Fulgurum.id("resonances"),
            "fulgurum/resonances",
            ResonanceRule::fromJson
        )
        .merge(DataTable.Merge.DEEP)
        .synced();

    public static final DataTable<ShardGrades> SHARD_GRADES = DataTables.register(
            Fulgurum.id("shard_grades"),
            "fulgurum/shard_grades",
            ShardGrades::fromJson
        )
        .merge(DataTable.Merge.DEEP)
        .synced()
        .onLoad(table -> RecipeViews.refresh());

    // Week 04: Basalt Mortar grinds
    public static final DataTable<MortarRecipe> MORTAR_GRINDING = DataTables.register(
            Fulgurum.id("mortar_grinding"),
            "fulgurum/mortar_grinding",
            MortarRecipe::fromJson
        )
        .merge(DataTable.Merge.DEEP)
        .synced()
        .onLoad(table -> RecipeViews.refresh());

    private FulgurumTables() {}

    /** The first mortar grind whose ingredient matches {@code stack}. */
    public static Optional<MortarRecipe> findMortarRecipe(ItemStack stack) {
        if (stack.isEmpty()) return Optional.empty();
        for (MortarRecipe r : MORTAR_GRINDING.entries().values()) {
            if (r.matches(stack)) return Optional.of(r);
        }
        return Optional.empty();
    }

    /** Every resonance rule whose effect {@code target} carries. */
    public static java.util.List<ResonanceRule> resonancesOn(net.minecraft.world.entity.LivingEntity target) {
        java.util.List<ResonanceRule> out = new java.util.ArrayList<>();
        for (ResonanceRule r : RESONANCES.entries().values()) {
            if (r.affects(target)) out.add(r);
        }
        return out;
    }

    /** The first resonance rule that counts {@code stack} as a bell. */
    public static Optional<ResonanceRule> resonanceBell(ItemStack stack) {
        for (ResonanceRule r : RESONANCES.entries().values()) {
            if (r.isBell(stack)) return Optional.of(r);
        }
        return Optional.empty();
    }

    public static AmpouleEntry ampoule(Identifier id) {
        return id == null ? null : AMPOULES.get(id);
    }

    public static Collection<AmpouleEntry> allAmpoules() {
        return AMPOULES.entries().values();
    }

    public static Optional<CrucibleRecipe> findCrucibleRecipe(Identifier reactionId, ItemStack input) {
        if (reactionId == null || input.isEmpty()) return Optional.empty();
        for (CrucibleRecipe r : CRUCIBLE_RECIPES.entries().values()) {
            if (r.reaction().equals(reactionId) && r.input().test(input)) return Optional.of(r);
        }
        return Optional.empty();
    }

    /** The bonus for the moon now up in this level: an exact match wins over "*"; empty with no special moon. */
    public static Optional<MoonBonus> moonBonus(Level level) {
        Optional<String> moon = com.fundamentum.moon.Moons.current(level).map(com.fundamentum.moon.Moon::id);
        if (moon.isEmpty()) return Optional.empty();
        MoonBonus wildcard = null;
        for (MoonBonus b : MOON_BONUSES.entries().values()) {
            if (b.moon().equals(moon.get())) return Optional.of(b);
            if (b.wildcard()) wildcard = b;
        }
        return Optional.ofNullable(wildcard);
    }

    public static void init() {
        // Ensures static DataTables registration runs during mod construction.
    }

    public static ReactionEntry reaction(Identifier id) {
        return id == null ? null : REACTIONS.get(id);
    }

    public static Collection<ReactionEntry> allReactions() {
        return REACTIONS.entries().values();
    }

    public static Optional<ReactionEntry> findReactionForElements(String first, String second) {
        if (first == null || second == null || first.isBlank() || second.isBlank()) return Optional.empty();
        for (ReactionEntry entry : REACTIONS.entries().values()) {
            if (entry.basinInputs().size() >= 2) {
                String a = entry.basinInputs().get(0);
                String b = entry.basinInputs().get(1);
                if ((a.equals(first) && b.equals(second)) || (a.equals(second) && b.equals(first))) {
                    return Optional.of(entry);
                }
            }
        }
        return Optional.empty();
    }

    public static Optional<BasinReagent> findReagent(ItemStack stack, net.minecraft.core.HolderLookup.Provider registries) {
        if (stack.isEmpty()) return Optional.empty();
        for (BasinReagent reagent : BASIN_REAGENTS.entries().values()) {
            if (reagent.matches(stack, registries)) {
                return Optional.of(reagent);
            }
        }
        return Optional.empty();
    }

    public static Optional<String> findAmbientClimateElement(Level level, BlockPos pos) {
        double temp = Climate.temperature(level, pos);
        double hum = Climate.humidity(level, pos);
        boolean raining = level.isRainingAt(pos.above());
        for (BasinReagent reagent : BASIN_REAGENTS.entries().values()) {
            if (reagent.climate().matches(temp, hum, raining)) {
                return Optional.of(reagent.element());
            }
        }
        return Optional.empty();
    }

    public static Optional<BasinTransmutation> findTransmutation(Identifier reactionId, ItemStack input) {
        if (reactionId == null || input.isEmpty()) return Optional.empty();
        for (Map.Entry<Identifier, BasinTransmutation> e : BASIN_TRANSMUTATIONS.entries().entrySet()) {
            BasinTransmutation t = e.getValue();
            if (t.reaction().equals(reactionId) && t.input().test(input)) {
                return Optional.of(t);
            }
        }
        return Optional.empty();
    }
}
