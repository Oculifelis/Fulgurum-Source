package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.Fulgurum;
import com.oculifelis.fulgurum.data.Rules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Core Stabilizer (week 24). A Basalt Pedestal one block under a ward slows the ward's decay: a Warming Cairn burns
 * fuel slower and a Ward Gate spends fewer charges. Only the block straight below counts, so pedestals do not stack.
 */
public final class CoreStabilizers {
    private static final Rules R = Rules.CORE_STABILIZER;
    public static final TagKey<Block> WARDS = TagKey.create(Registries.BLOCK, Fulgurum.id("stabilizable_wards"));

    public static final String DRY = "";
    public static final String WATER = "water";
    public static final String BRINE = "brine";

    private CoreStabilizers() {}

    public static double reductionFor(String coolant) {
        double r = switch (coolant) {
            case WATER -> R.d("water_cooled_decay_reduction", 0.55);
            case BRINE -> R.d("perigee_brine_decay_reduction", 0.65);
            default -> R.d("dry_decay_reduction", 0.5);
        };
        return Math.max(0.0, Math.min(0.95, r));
    }

    public static int capacity() {
        return Math.max(1, R.i("tank_capacity_mb", 1000));
    }

    public static int bucketMb() {
        return Math.max(1, R.i("water_bucket_mb", 1000));
    }

    public static int brineItemMb() {
        return Math.max(1, R.i("brine_item_mb", 250));
    }

    public static int sipInterval() {
        return Math.max(1, R.i("brine_sip_interval_ticks", 120));
    }

    /** The pedestal straight under a supported ward, or null. */
    public static BasaltPedestalBlockEntity pedestalUnder(Level level, BlockPos ward) {
        if (level == null || !level.getBlockState(ward).is(WARDS)) return null;
        return level.getBlockEntity(ward.below()) instanceof BasaltPedestalBlockEntity p ? p : null;
    }

    /** Share of decay removed for the ward at {@code ward}: 0 without a pedestal under it. */
    public static double reduction(Level level, BlockPos ward) {
        BasaltPedestalBlockEntity p = pedestalUnder(level, ward);
        return p == null ? 0.0 : p.reduction();
    }

    /**
     * Adds one tick's worth of decay to {@code carry} and returns how many whole decay steps are due, with the rest
     * kept in {@code carry[0]}. Without a pedestal this is always 1.
     */
    public static int due(Level level, BlockPos ward, double[] carry) {
        carry[0] += 1.0 - reduction(level, ward);
        int n = (int) Math.floor(carry[0] + 1.0E-9);
        carry[0] -= n;
        return n;
    }
}
