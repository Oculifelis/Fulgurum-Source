package com.oculifelis.fulgurum.world;

import com.fundamentum.port.FLife;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class ChunkBlockIndex {
    public static final ChunkBlockIndex SPIRES = new ChunkBlockIndex();
    public static final ChunkBlockIndex CAIRNS = new ChunkBlockIndex();
    public static final ChunkBlockIndex STAKES = new ChunkBlockIndex();
    public static final ChunkBlockIndex LINK_CAPS = new ChunkBlockIndex();
    public static final ChunkBlockIndex PRISMS = new ChunkBlockIndex();
    public static final ChunkBlockIndex CATCHERS = new ChunkBlockIndex();
    public static final ChunkBlockIndex TRIADS = new ChunkBlockIndex();

    private final Map<ResourceKey<Level>, Map<Long, Set<BlockPos>>> byDimension = new ConcurrentHashMap<>();

    public static void init() {
        FLife.serverStopped(server -> {
            SPIRES.clear();
            CAIRNS.clear();
            STAKES.clear();
            LINK_CAPS.clear();
            PRISMS.clear();
            CATCHERS.clear();
            TRIADS.clear();
        });
    }

    public static long chunkKey(int chunkX, int chunkZ) {
        return (((long) chunkX) << 32) | (chunkZ & 0xFFFFFFFFL);
    }

    public static long chunkKey(BlockPos pos) {
        return chunkKey(pos.getX() >> 4, pos.getZ() >> 4);
    }

    public void add(Level level, BlockPos pos) {
        if (level == null || level.isClientSide()) return;
        add(level.dimension(), pos);
    }

    public void add(ResourceKey<Level> dimension, BlockPos pos) {
        if (dimension == null || pos == null) return;
        BlockPos immutable = pos.immutable();
        byDimension
            .computeIfAbsent(dimension, k -> new ConcurrentHashMap<>())
            .computeIfAbsent(chunkKey(immutable), k -> ConcurrentHashMap.newKeySet())
            .add(immutable);
    }

    public void remove(Level level, BlockPos pos) {
        if (level == null || level.isClientSide()) return;
        remove(level.dimension(), pos);
    }

    public void remove(ResourceKey<Level> dimension, BlockPos pos) {
        if (dimension == null || pos == null) return;
        Map<Long, Set<BlockPos>> chunks = byDimension.get(dimension);
        if (chunks == null) return;
        long key = chunkKey(pos);
        Set<BlockPos> positions = chunks.get(key);
        if (positions != null) {
            positions.remove(pos);
            if (positions.isEmpty()) {
                chunks.remove(key, positions);
            }
        }
    }

    public List<BlockPos> findWithin(Level level, BlockPos center, int radius) {
        if (level == null || center == null || radius < 0) return List.of();
        List<BlockPos> found = new ArrayList<>(findWithin(level.dimension(), center, radius));
        // Never touch a chunk that is not loaded: getBlockEntity on one would load it.
        found.removeIf(p -> !level.isLoaded(p));
        return found;
    }

    public List<BlockPos> findWithin(ResourceKey<Level> dimension, BlockPos center, int radius) {
        Map<Long, Set<BlockPos>> chunks = byDimension.get(dimension);
        if (chunks == null || chunks.isEmpty()) return List.of();
        int minCx = (center.getX() - radius) >> 4;
        int maxCx = (center.getX() + radius) >> 4;
        int minCz = (center.getZ() - radius) >> 4;
        int maxCz = (center.getZ() + radius) >> 4;
        double maxDistSq = (double) radius * (double) radius;
        List<BlockPos> results = new ArrayList<>();
        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) {
                Set<BlockPos> set = chunks.get(chunkKey(cx, cz));
                if (set == null || set.isEmpty()) continue;
                for (BlockPos p : set) {
                    if (p.distSqr(center) <= maxDistSq) {
                        results.add(p);
                    }
                }
            }
        }
        return results;
    }

    public void clear() {
        byDimension.clear();
    }
}
