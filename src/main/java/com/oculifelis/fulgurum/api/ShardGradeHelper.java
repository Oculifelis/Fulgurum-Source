package com.oculifelis.fulgurum.api;

import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.data.ShardGrades;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Shard purity grades. Other mods read a stack's grade with {@link #getGrade(ItemStack)} and may raise it with
 * {@link #setGrade(ItemStack, String)}. A stack with no grade counts as flawed.
 */
public final class ShardGradeHelper {
    public static final String CLOUDED = "clouded";
    public static final String FLAWED = "flawed";
    public static final String PURE = "pure";
    public static final String ROD_CATCH = "rod_catch";
    public static final String CATCHER_SPIRE = "catcher_spire";
    public static final String BASIN_REAGENT = "basin_reagent";
    public static final String BASIN_WEATHER = "basin_weather";
    public static final List<String> ORDER = List.of(CLOUDED, FLAWED, PURE);

    private static final ShardGrades.Grade FALLBACK_FLAWED =
        new ShardGrades.Grade(FLAWED, 1.0, 2, 60, 100, java.util.Map.of());

    private ShardGradeHelper() {}

    /** The grade id on the stack, or flawed when it has none. */
    public static String getGrade(ItemStack stack) {
        String g = stack.isEmpty() ? null : stack.get(FulgurumComponents.SHARD_GRADE.get());
        return g == null || g.isBlank() ? FLAWED : g;
    }

    public static boolean hasGrade(ItemStack stack) {
        return !stack.isEmpty() && stack.has(FulgurumComponents.SHARD_GRADE.get());
    }

    public static ItemStack setGrade(ItemStack stack, String grade) {
        if (!stack.isEmpty() && grade != null) stack.set(FulgurumComponents.SHARD_GRADE.get(), grade);
        return stack;
    }

    /** Index in clouded, flawed, pure order; unknown grades count as flawed. */
    public static int index(String grade) {
        int i = ORDER.indexOf(grade);
        return i < 0 ? 1 : i;
    }

    /** One grade higher, pure stays pure. */
    public static String raise(String grade) {
        return ORDER.get(Math.min(2, index(grade) + 1));
    }

    /** Campanile marks each nearby catcher with an absolute expiry on a storm toll. Only a successful catch spends it. */
    public static String consumeStormPrime(net.minecraft.world.level.block.entity.BlockEntity catcher, String grade) {
        var level = catcher.getLevel();
        var data = catcher.getPersistentData();
        String key = "campanile:storm_primed_until";
        if (level == null || !data.contains(key)) return grade;
        boolean live = data.getLongOr(key, 0L) > level.getGameTime();
        data.remove(key);
        catcher.setChanged();
        return live ? raise(grade) : grade;
    }

    /** One grade lower, clouded stays clouded. */
    public static String lower(String grade) {
        return ORDER.get(Math.max(0, index(grade) - 1));
    }

    /** Comparator value per shard: clouded 1, flawed 2, pure 3. */
    public static int value(String grade) {
        return index(grade) + 1;
    }

    public static ShardGrades.Grade grade(String id) {
        for (ShardGrades table : FulgurumTables.SHARD_GRADES.entries().values()) {
            for (ShardGrades.Grade g : table.grades()) {
                if (g.id().equals(id)) return g;
            }
        }
        return FLAWED.equals(id) ? FALLBACK_FLAWED : grade(FLAWED);
    }

    public static double cairnMultiplier(String grade) {
        return grade(grade).cairnDurationMultiplier();
    }

    public static int saltYield(String grade) {
        return grade(grade).saltYield();
    }

    public static int purity(String grade) {
        return grade(grade).purity();
    }

    public static int coreStability(String grade) {
        return grade(grade).coreStability();
    }

    /** Rolls a grade for a catch from {@code source}; thunder in the level adds the storm bonus to pure. */
    public static String roll(Level level, String source) {
        return roll(level.getRandom(), source, level.isThundering(), 0.0);
    }

    public static String roll(RandomSource random, String source, boolean storm, double extraPure) {
        List<ShardGrades.Grade> grades = new ArrayList<>();
        double bonus = 0.0;
        for (ShardGrades table : FulgurumTables.SHARD_GRADES.entries().values()) {
            grades.addAll(table.grades());
            bonus = Math.max(bonus, table.stormPureBonus());
        }
        if (grades.isEmpty()) return FLAWED;
        double total = 0.0;
        double[] w = new double[grades.size()];
        for (int i = 0; i < grades.size(); i++) {
            ShardGrades.Grade g = grades.get(i);
            w[i] = g.weight(source) + (PURE.equals(g.id()) ? (storm ? bonus : 0.0) + extraPure : 0.0);
            total += w[i];
        }
        if (total <= 0.0) return FLAWED;
        double r = random.nextDouble() * total;
        for (int i = 0; i < w.length; i++) {
            r -= w[i];
            if (r < 0.0) return grades.get(i).id();
        }
        return grades.get(grades.size() - 1).id();
    }
}
