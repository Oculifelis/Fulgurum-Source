package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.data.Rules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.VanillaGameEvent;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Chime Resonators (week 22). A Crystal Striker Plate under a bell, or beside a bell or note block, turns each ring into
 * bonus-shard progress for up to two Reaction Basins next to it. Rings are heard through vanilla game events: a vanilla
 * bell sends block_change, a note block and every Campanile ring send note_block_play. A Campanile bell is any block in
 * {@code #fulgurum:resonant_bells}; nothing here links against Campanile.
 */
public final class ChimeResonators {
    private ChimeResonators() {}

    private static final Rules R = Rules.CHIME_RESONATOR;
    public static final TagKey<Block> RESONANT_BELLS =
        TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("fulgurum", "resonant_bells"));

    public static void init() {
        NeoForge.EVENT_BUS.addListener(ChimeResonators::onGameEvent);
    }

    public static int cooldown() {
        return Math.max(0, R.i("catalyst_cooldown_ticks", 100));
    }

    public static int basinCooldown() {
        return Math.max(0, R.i("basin_cooldown_ticks", 80));
    }

    public static int maxBasins() {
        return Math.max(0, Math.min(4, R.i("max_adjacent_basins", 2)));
    }

    public static double campanileGain() {
        return Math.max(0.0, R.d("campanile_progress_gain", 0.12));
    }

    public static double soloGain() {
        return Math.max(0.0, R.d("solo_vanilla_progress_gain", 0.06));
    }

    /** Progress a Campanile storm bell toll gives each basin, stronger than an ordinary ring. */
    public static double stormGain() {
        return Math.max(0.0, R.d("storm_toll_progress_gain", 0.24));
    }

    public static int maxGap() {
        return Math.max(1, Math.min(4, R.i("max_vertical_bell_gap", 2)));
    }

    private static void onGameEvent(VanillaGameEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        boolean note = event.getVanillaEvent().is(GameEvent.NOTE_BLOCK_PLAY);
        if (!note && !event.getVanillaEvent().is(GameEvent.BLOCK_CHANGE)) return;
        BlockPos pos = BlockPos.containing(event.getEventPosition());
        BlockState state = level.getBlockState(pos);
        if (state.is(RESONANT_BELLS)) {
            resonate(level, pos, true);
        } else if (state.is(Blocks.BELL) || (note && state.is(Blocks.NOTE_BLOCK))) {
            resonate(level, pos, false);
        }
    }

    /** The plates a ring at {@code bell} reaches: up to max_vertical_bell_gap blocks below it, or beside it. */
    public static Set<CrystalStrikerPlateBlockEntity> plates(ServerLevel level, BlockPos bell) {
        Set<CrystalStrikerPlateBlockEntity> out = new LinkedHashSet<>();
        for (int dy = 1; dy <= maxGap(); dy++) {
            BlockPos p = bell.below(dy);
            if (level.getBlockEntity(p) instanceof CrystalStrikerPlateBlockEntity plate) {
                out.add(plate);
                break;
            }
            if (!level.getBlockState(p).isAir()) break;
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (level.getBlockEntity(bell.relative(d)) instanceof CrystalStrikerPlateBlockEntity plate) out.add(plate);
        }
        return out;
    }

    /** One ring. Each plate in reach that is off cooldown feeds its basins. Returns how many basins took progress. */
    public static int resonate(ServerLevel level, BlockPos bell, boolean campanile) {
        return resonate(level, bell, campanile ? campanileGain() : soloGain());
    }

    /** One ring of a given strength; used by the storm toll link. */
    public static int resonate(ServerLevel level, BlockPos bell, double gain) {
        int fed = 0;
        for (CrystalStrikerPlateBlockEntity plate : plates(level, bell)) {
            fed += plate.resonate(gain);
        }
        return fed;
    }
}
