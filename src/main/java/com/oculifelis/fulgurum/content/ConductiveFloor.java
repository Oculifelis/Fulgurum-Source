package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.Fulgurum;
import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.world.CatcherSpireBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Conductive Tiles (week 18). A reaction over a tile run sends its spark along the tiles to a Catcher Spire or Ground
 * Stake that touches the run. Tiles are plain blocks: the run is walked only when a reaction fires over one, at most
 * {@code max_tile_run_blocks} tiles and {@value #MAX_NODES} visited tiles, stopping at unloaded chunks.
 */
public final class ConductiveFloor {
    public static final int MAX_NODES = 64;
    private static final Rules R = Rules.CONDUCTIVE_TILES;

    private ConductiveFloor() {}

    public static int maxRun() {
        return Math.max(1, R.i("max_tile_run_blocks", 12));
    }

    public static double captureHeight() {
        return Math.max(0.0, R.d("vertical_capture_height", 2.5));
    }

    public static int visualTicks() {
        return Math.max(0, R.i("spark_travel_visual_ticks", 8));
    }

    public static double pureBonus() {
        return Math.max(0.0, R.d("floor_capture_pure_bonus", 0.0));
    }

    public static TagKey<Block> endpointsTag() {
        Identifier id = Identifier.tryParse(R.s("valid_endpoints_tag", "fulgurum:conductive_endpoints"));
        return TagKey.create(Registries.BLOCK, id != null ? id : Fulgurum.id("conductive_endpoints"));
    }

    /** A tile run from a tile to an endpoint: the endpoint and the tiles walked, in order from the start tile. */
    public record Route(BlockPos endpoint, List<BlockPos> tiles) {}

    public static boolean isTile(Level level, BlockPos p) {
        return level.isLoaded(p) && level.getBlockState(p).is(FulgurumContent.CONDUCTIVE_TILE.get());
    }

    /** The tile under a reaction at {@code at}, no more than the capture height below it, or null. */
    public static BlockPos tileUnder(Level level, BlockPos at) {
        int reach = (int) Math.floor(captureHeight()) + 1;
        for (int dy = 0; dy <= reach; dy++) {
            BlockPos p = at.below(dy);
            if (isTile(level, p)) return p;
        }
        return null;
    }

    private static boolean endpointAt(Level level, BlockPos p, TagKey<Block> tag, Predicate<BlockEntity> want) {
        if (!level.isLoaded(p) || !level.getBlockState(p).is(tag)) return false;
        return want.test(level.getBlockEntity(p));
    }

    /** The endpoint a tile touches: one beside it (level or one up) or one standing on it. */
    private static BlockPos touching(Level level, BlockPos tile, TagKey<Block> tag, Predicate<BlockEntity> want) {
        if (endpointAt(level, tile.above(), tag, want)) return tile.above();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos side = tile.relative(d);
            if (endpointAt(level, side, tag, want)) return side;
            if (endpointAt(level, side.above(), tag, want)) return side.above();
        }
        return null;
    }

    /** Walks the tile run from {@code start} to the nearest endpoint {@code want} accepts, or null. */
    public static Route routeFrom(Level level, BlockPos start, Predicate<BlockEntity> want) {
        if (start == null || !isTile(level, start)) return null;
        TagKey<Block> tag = endpointsTag();
        int max = maxRun();
        Map<BlockPos, BlockPos> parent = new HashMap<>();
        Map<BlockPos, Integer> depth = new HashMap<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        parent.put(start, start);
        depth.put(start, 1);
        queue.add(start);
        while (!queue.isEmpty()) {
            BlockPos tile = queue.poll();
            BlockPos end = touching(level, tile, tag, want);
            if (end != null) {
                List<BlockPos> path = new ArrayList<>();
                for (BlockPos p = tile; ; p = parent.get(p)) {
                    path.add(p);
                    if (p.equals(start)) break;
                }
                Collections.reverse(path);
                return new Route(end, path);
            }
            int d = depth.get(tile);
            if (d >= max) continue;
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos next = tile.relative(dir);
                if (parent.containsKey(next) || parent.size() >= MAX_NODES || !isTile(level, next)) continue;
                parent.put(next, tile);
                depth.put(next, d + 1);
                queue.add(next);
            }
        }
        return null;
    }

    /** The route from the tile under a reaction to an endpoint, or null. */
    public static Route route(Level level, BlockPos at, Predicate<BlockEntity> want) {
        return routeFrom(level, tileUnder(level, at), want);
    }

    /** Stores a reaction over a tile run in the spire the run leads to. Returns the spire, or null. */
    public static BlockPos captureSpire(Level level, BlockPos at, Identifier reaction, int shards) {
        Route r = route(level, at, be -> be instanceof CatcherSpireBlockEntity s && s.accepts(reaction));
        if (r == null || !(level.getBlockEntity(r.endpoint()) instanceof CatcherSpireBlockEntity spire)) return null;
        BlockPos sp = r.endpoint();
        int conduits = SpireExtenders.conduitsUp(level, sp) + SpireExtenders.conduitsDown(level, sp);
        if (!spire.tryCapture(reaction, shards, SpireExtenders.pureBonus(conduits) + pureBonus())) return null;
        trail(level, r);
        level.playSound(null, sp, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, 1.5F);
        BreatherSiphonBlockEntity.onCatch(level, sp, spire.lastPure());
        return sp;
    }

    /** The Ground Stake a tile run under {@code at} leads to, or null. */
    public static GroundStakeBlockEntity stake(Level level, BlockPos at) {
        Route r = route(level, at, be -> be instanceof GroundStakeBlockEntity);
        if (r == null || !(level.getBlockEntity(r.endpoint()) instanceof GroundStakeBlockEntity s)) return null;
        trail(level, r);
        return s;
    }

    /** Sparks along the walked tiles. Only particles: it does no damage to anything on the floor. */
    private static void trail(Level level, Route r) {
        if (!(level instanceof ServerLevel sl) || visualTicks() <= 0) return;
        for (BlockPos p : r.tiles()) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX() + 0.5, p.getY() + 1.05, p.getZ() + 0.5, 2,
                0.25, 0.02, 0.25, 0.0);
        }
    }
}
