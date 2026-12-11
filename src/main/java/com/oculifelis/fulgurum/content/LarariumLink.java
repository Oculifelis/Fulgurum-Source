package com.oculifelis.fulgurum.content;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.lang.reflect.Method;

/**
 * Soft link to Lararium's Hollow Heart, read by class and method name so Fulgurum never needs Lararium to compile or run.
 * Every call fails quietly when Lararium is absent or its methods change.
 */
public final class LarariumLink {
    private static final String HEART = "com.oculifelis.lararium.HollowHeartEntity";
    private LarariumLink() {}

    public static boolean isHeart(BlockEntity be) {
        return be != null && be.getClass().getName().equals(HEART);
    }

    /** The nearest loaded Hollow Heart within the radius, or null. Never loads chunks. */
    public static BlockEntity nearestHeart(Level level, BlockPos center, int radius) {
        BlockEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
            if (!level.isLoaded(p)) continue;
            BlockEntity be = level.getBlockEntity(p);
            if (!isHeart(be)) continue;
            double d = p.distSqr(center);
            if (d < bestD) {
                bestD = d;
                best = be;
            }
        }
        return best;
    }

    private static Object call(BlockEntity heart, String name, Class<?>[] types, Object... args) {
        try {
            Method m = heart.getClass().getMethod(name, types);
            return m.invoke(heart, args);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    public static int breaths(BlockEntity heart) {
        return call(heart, "breaths", new Class<?>[0]) instanceof Integer i ? i : 0;
    }

    public static int maxBreaths(BlockEntity heart) {
        return call(heart, "maxBreaths", new Class<?>[0]) instanceof Integer i ? i : 0;
    }

    public static String name(BlockEntity heart) {
        return call(heart, "personalName", new Class<?>[0]) instanceof String s && !s.isBlank() ? s : "";
    }

    /** Adds breaths up to the heart's own cap and returns how many went in. */
    public static int addBreaths(BlockEntity heart, int amount) {
        int before = breaths(heart);
        int room = Math.max(0, maxBreaths(heart) - before);
        int n = Math.min(room, amount);
        if (n <= 0) return 0;
        call(heart, "addBreaths", new Class<?>[]{int.class}, n);
        return Math.max(0, breaths(heart) - before);
    }
}
