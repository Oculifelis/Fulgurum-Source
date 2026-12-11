package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.world.CatcherSpireBlockEntity;
import com.oculifelis.fulgurum.world.ChunkBlockIndex;
import com.oculifelis.fulgurum.registry.FulgurumBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Week 05: Spire Conduits stretch a Catcher Spire's catch zone up and down, and Brass Link Caps join two spires so a
 * reaction near the line between them is caught too. Every number comes from the spire_extensions rule.
 */
public final class SpireExtenders {
    private SpireExtenders() {}

    private static final Rules R = Rules.SPIRE_EXTENSIONS;

    public static int maxConduits() {
        return Math.max(0, R.i("max_conduit_height", 6));
    }

    public static double verticalPerConduit() {
        return Math.max(0.0, R.d("vertical_radius_per_conduit", 1.0));
    }

    public static int linkMaxDistance() {
        return Math.max(2, R.i("horizontal_link_max_distance", 24));
    }

    public static double spanRadius() {
        return Math.max(0.0, R.d("span_catch_radius", 4.0));
    }

    public static boolean requireClearSight() {
        return R.b("require_clear_sight", true);
    }

    public static double pureBonus(int conduits) {
        double per = Math.max(0.0, R.d("conduit_pure_grade_bonus", 0.02));
        double cap = Math.max(0.0, R.d("conduit_pure_grade_bonus_cap", 0.10));
        return Math.min(cap, per * Math.max(0, conduits));
    }

    /** True for a Catcher Spire or a Spire Conduit, the blocks a Brass Link Cap may sit on. */
    public static boolean isMast(BlockState state) {
        return state.is(FulgurumContent.SPIRE_CONDUIT.get()) || state.is(FulgurumBlocks.CATCHER_SPIRE.get());
    }

    private static boolean isConduit(Level level, BlockPos p) {
        return level.isLoaded(p) && level.getBlockState(p).is(FulgurumContent.SPIRE_CONDUIT.get());
    }

    /** Contiguous conduits straight above the spire, counted up to the rule's maximum. */
    public static int conduitsUp(Level level, BlockPos spire) {
        int max = maxConduits();
        int n = 0;
        while (n < max && isConduit(level, spire.above(n + 1))) n++;
        return n;
    }

    /** Contiguous conduits straight below the spire, sharing the maximum with those above. */
    public static int conduitsDown(Level level, BlockPos spire) {
        int max = maxConduits() - conduitsUp(level, spire);
        int n = 0;
        while (n < max && isConduit(level, spire.below(n + 1))) n++;
        return n;
    }

    /** The spire under a cap or conduit, found by walking down through conduits; null if there is none. */
    public static BlockPos spireBelow(Level level, BlockPos from) {
        BlockPos p = from.below();
        for (int i = 0; i <= maxConduits() + 1; i++) {
            if (!level.isLoaded(p)) return null;
            BlockState s = level.getBlockState(p);
            if (s.is(FulgurumBlocks.CATCHER_SPIRE.get())) return p;
            if (!s.is(FulgurumContent.SPIRE_CONDUIT.get())) return null;
            p = p.below();
        }
        return null;
    }

    /** True when no block with a collision shape sits strictly between two caps on one axis. */
    public static boolean clearBetween(Level level, BlockPos a, BlockPos b) {
        if (level == null) return false;
        int dx = Integer.signum(b.getX() - a.getX());
        int dy = Integer.signum(b.getY() - a.getY());
        int dz = Integer.signum(b.getZ() - a.getZ());
        BlockPos p = a.offset(dx, dy, dz);
        int guard = 0;
        while (!p.equals(b) && guard++ < 256) {
            if (!level.isLoaded(p)) return false;
            if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) return false;
            p = p.offset(dx, dy, dz);
        }
        return true;
    }

    private static double distToSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double len2 = ab.lengthSqr();
        if (len2 < 1.0e-9) return p.distanceTo(a);
        double t = Math.max(0.0, Math.min(1.0, p.subtract(a).dot(ab) / len2));
        return p.distanceTo(a.add(ab.scale(t)));
    }

    /**
     * Tries to store a reaction's shards in a spire. First each spire whose capsule (radius 12 around the column its
     * conduits stretch) holds the reaction, then each linked cap pair whose line passes within the span radius. Returns
     * the spire that took the shards, or null.
     */
    public static BlockPos capture(Level level, BlockPos center, Identifier reaction, int shards) {
        int radius = CatcherSpireBlockEntity.DEFAULT_RADIUS;
        double vr = verticalPerConduit();
        Vec3 at = Vec3.atCenterOf(center);
        int reach = radius + (int) Math.ceil(maxConduits() * vr);
        List<BlockPos> spires = ChunkBlockIndex.SPIRES.findWithin(level, center, reach);
        // nearest catch zone first, so a reaction between two spires goes to the closer one
        java.util.Map<BlockPos, Double> dist = new java.util.HashMap<>();
        for (BlockPos sp : spires) {
            Vec3 c = Vec3.atCenterOf(sp);
            double d = distToSegment(at, c.add(0, -conduitsDown(level, sp) * vr, 0), c.add(0, conduitsUp(level, sp) * vr, 0));
            if (d <= radius) dist.put(sp, d);
        }
        List<BlockPos> order = new java.util.ArrayList<>(dist.keySet());
        order.sort(java.util.Comparator.comparingDouble(dist::get));
        for (BlockPos sp : order) {
            int up = conduitsUp(level, sp);
            int down = conduitsDown(level, sp);
            if (level.getBlockEntity(sp) instanceof CatcherSpireBlockEntity spire
                && spire.tryCapture(reaction, shards, pureBonus(up + down))) {
                level.playSound(null, sp, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, 1.4F);
                BreatherSiphonBlockEntity.onCatch(level, sp, spire.lastPure());
                return sp;
            }
        }
        BlockPos bySpan = captureBySpan(level, at, center, reaction, shards);
        // Week 18: a reaction over a Conductive Tile run reaches the spire the run leads to
        return bySpan != null ? bySpan : ConductiveFloor.captureSpire(level, center, reaction, shards);
    }

    private static BlockPos captureBySpan(Level level, Vec3 at, BlockPos center, Identifier reaction, int shards) {
        double span = spanRadius();
        int search = linkMaxDistance() + (int) Math.ceil(span) + 1;
        Set<BlockPos> seen = new HashSet<>();
        for (BlockPos capPos : ChunkBlockIndex.LINK_CAPS.findWithin(level, center, search)) {
            if (!seen.add(capPos)) continue;
            if (!(level.getBlockEntity(capPos) instanceof BrassLinkCapBlockEntity cap)) continue;
            BrassLinkCapBlockEntity other = cap.linkedPartner();
            if (other == null) continue;
            BlockPos otherPos = other.getBlockPos();
            seen.add(otherPos);
            Vec3 a = Vec3.atCenterOf(capPos);
            Vec3 b = Vec3.atCenterOf(otherPos);
            if (distToSegment(at, a, b) > span) continue;
            if (requireClearSight() && !clearBetween(level, capPos, otherPos)) continue;
            BlockPos sa = spireBelow(level, capPos);
            BlockPos sb = spireBelow(level, otherPos);
            CatcherSpireBlockEntity ea = sa != null && level.getBlockEntity(sa) instanceof CatcherSpireBlockEntity s1
                && s1.accepts(reaction) ? s1 : null;
            CatcherSpireBlockEntity eb = sb != null && level.getBlockEntity(sb) instanceof CatcherSpireBlockEntity s2
                && s2.accepts(reaction) ? s2 : null;
            CatcherSpireBlockEntity pick = ea;
            if (pick == null || (eb != null && at.distanceToSqr(b) < at.distanceToSqr(a))) pick = eb;
            if (pick == null) continue;
            BlockPos spPos = pick.getBlockPos();
            int n = conduitsUp(level, spPos) + conduitsDown(level, spPos);
            if (!pick.tryCapture(reaction, shards, pureBonus(n))) continue;
            arc(level, a, b);
            level.playSound(null, spPos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, 1.6F);
            BreatherSiphonBlockEntity.onCatch(level, spPos, pick.lastPure());
            return spPos;
        }
        return null;
    }

    /** A short spark line between two caps. It is only particles and does no damage. */
    private static void arc(Level level, Vec3 a, Vec3 b) {
        if (!(level instanceof ServerLevel sl)) return;
        double len = a.distanceTo(b);
        int steps = Math.max(2, (int) Math.ceil(len * 2));
        for (int i = 0; i <= steps; i++) {
            Vec3 p = a.lerp(b, i / (double) steps);
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.0);
        }
    }
}
