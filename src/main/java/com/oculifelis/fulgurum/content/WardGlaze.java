package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.data.Rules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Salt-glazed masonry stops Warding Cairn fields. A cairn's rule reaches a target only when the straight line from the
 * cairn's centre to the target crosses no block in the blocker tag; a corridor lens beam ends at the first blocker on
 * its axis. Sections whose palette holds no blocker are skipped without reading their blocks, so unglazed areas cost
 * one palette check per section crossed.
 */
public final class WardGlaze {
    private WardGlaze() {}

    public static final TagKey<Block> WARD_BLOCKERS = TagKey.create(Registries.BLOCK,
        Identifier.fromNamespaceAndPath("fulgurum", "ward_blockers"));
    /** Longest line walked; cairn fields never reach further than this. */
    public static final int MAX_WALK = 32;

    public static TagKey<Block> blockerTag() {
        String id = Rules.WARD_BLOCKING.s("blocker_tag", "fulgurum:ward_blockers");
        Identifier parsed = Identifier.tryParse(id);
        return parsed == null ? WARD_BLOCKERS : TagKey.create(Registries.BLOCK, parsed);
    }

    public static boolean checkSpheres() {
        return Rules.WARD_BLOCKING.b("check_spherical_cairns", true);
    }

    public static boolean checkCorridors() {
        return Rules.WARD_BLOCKING.b("check_corridor_lenses", true);
    }

    public static boolean isBlocker(BlockState state) {
        return state.is(blockerTag());
    }

    /**
     * True when a blocker sits on the line from {@code cairn}'s centre to {@code target}. The cairn's own block and
     * {@code targetBlock} (the block or entity being tested) never count.
     */
    public static boolean lineBlocked(Level level, BlockPos cairn, Vec3 target, BlockPos targetBlock) {
        Vec3 from = Vec3.atCenterOf(cairn);
        Vec3 delta = target.subtract(from);
        double dist = delta.length();
        if (dist < 0.5) return false;
        if (dist > MAX_WALK) dist = MAX_WALK;
        TagKey<Block> tag = blockerTag();
        Map<Long, Boolean> sections = new HashMap<>();
        Vec3 dir = delta.normalize();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        long last = Long.MIN_VALUE;
        for (double t = 0; t <= dist; t += 0.25) {
            cursor.set(from.x + dir.x * t, from.y + dir.y * t, from.z + dir.z * t);
            long key = cursor.asLong();
            if (key == last) continue;
            last = key;
            if (cursor.equals(cairn) || cursor.equals(targetBlock)) continue;
            if (!sectionMayHold(level, cursor, tag, sections)) continue;
            if (level.getBlockState(cursor).is(tag)) return true;
        }
        return false;
    }

    /**
     * How far a corridor beam from {@code cairn} along {@code face} runs: the full {@code length}, or up to the face of
     * the first blocker on its axis.
     */
    public static int truncatedLength(Level level, BlockPos cairn, Direction face, int length) {
        TagKey<Block> tag = blockerTag();
        Map<Long, Boolean> sections = new HashMap<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int i = 1; i <= length; i++) {
            cursor.setWithOffset(cairn, face.getStepX() * i, face.getStepY() * i, face.getStepZ() * i);
            if (!sectionMayHold(level, cursor, tag, sections)) continue;
            if (level.getBlockState(cursor).is(tag)) return i - 1;
        }
        return length;
    }

    /** Palette check: false when the section at {@code pos} holds no block in the tag, or is not loaded. */
    private static boolean sectionMayHold(Level level, BlockPos pos, TagKey<Block> tag, Map<Long, Boolean> cache) {
        long sec = SectionPos.asLong(pos);
        Boolean known = cache.get(sec);
        if (known != null) return known;
        boolean may;
        if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos)) {
            may = false;
        } else {
            LevelChunk chunk = level.getChunkAt(pos);
            int index = chunk.getSectionIndex(pos.getY());
            LevelChunkSection section = chunk.getSection(index);
            may = !section.hasOnlyAir() && section.maybeHas(s -> s.is(tag));
        }
        cache.put(sec, may);
        return may;
    }
}
