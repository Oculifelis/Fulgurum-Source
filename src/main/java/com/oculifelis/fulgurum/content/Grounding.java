package com.oculifelis.fulgurum.content;

import com.fundamentum.element.ElementEvents;
import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.world.ChunkBlockIndex;
import com.oculifelis.fulgurum.world.ReactionBasinBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Ground Stakes soak up stray energy from reactions near them: fire the reaction would leave nearby is put out, a
 * player's own reactions stop hurting them, and the charge runs along Insulated Wire to a linked Reaction Basin.
 */
public final class Grounding {
    private Grounding() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(Grounding::onReaction);
    }

    private static void onReaction(ElementEvents.Reaction event) {
        LivingEntity target = event.getTarget();
        Level level = target.level();
        if (level.isClientSide()) return;
        Identifier reaction = event.getId();
        if (!covers(reaction)) return;
        GroundStakeBlockEntity stake = nearest(level, target.blockPosition());
        if (stake == null) stake = ConductiveFloor.stake(level, target.blockPosition());
        if (stake == null) return;

        // A player is never hurt by a grounded reaction they or another player set off. Mobs still take full damage.
        Entity cause = event.getSource() == null ? null : event.getSource().getEntity();
        if (target instanceof Player && cause instanceof Player) event.setAmount(0.0F);
        if (target instanceof Player) target.clearFire();
        clearFire(level, target.blockPosition(), Rules.GROUNDING.i("fire_clear_radius", 2));

        long now = level.getGameTime();
        if (!stake.ready(now)) return;
        stake.trigger(now);
        ReactionBasinBlockEntity basin = route(level, stake);
        if (basin != null) basin.addGroundCharge(reaction, Rules.GROUNDING.d("basin_progress_gain", 0.15));
    }

    /** Empty list means every reaction is grounded. */
    static boolean covers(Identifier reaction) {
        List<String> ids = Rules.GROUNDING.list("reactions");
        return ids.isEmpty() || ids.contains(reaction.toString());
    }

    public static GroundStakeBlockEntity nearest(Level level, BlockPos pos) {
        double radius = Rules.GROUNDING.d("stake_protect_radius", 6.0);
        GroundStakeBlockEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos p : ChunkBlockIndex.STAKES.findWithin(level, pos, (int) Math.ceil(radius))) {
            double d = p.distSqr(pos);
            if (d > radius * radius || d >= bestDist) continue;
            if (level.getBlockEntity(p) instanceof GroundStakeBlockEntity s) {
                best = s;
                bestDist = d;
            }
        }
        return best;
    }

    /**
     * Walks wire links from a stake to the nearest basin, in at most {@code max_hops} wire spans. Links into an unloaded
     * chunk are skipped; links whose end is gone are removed and their wire dropped.
     */
    public static ReactionBasinBlockEntity route(Level level, GroundStakeBlockEntity start) {
        int maxHops = Rules.GROUNDING.i("max_hops", 3);
        ArrayDeque<GroundStakeBlockEntity> queue = new ArrayDeque<>();
        ArrayDeque<Integer> depth = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        queue.add(start);
        depth.add(0);
        seen.add(start.getBlockPos());
        while (!queue.isEmpty()) {
            GroundStakeBlockEntity stake = queue.poll();
            int d = depth.poll();
            if (d >= maxHops) continue;
            for (BlockPos link : stake.links()) {
                if (!level.isLoaded(link)) continue;
                var be = level.getBlockEntity(link);
                if (be instanceof ReactionBasinBlockEntity basin) return basin;
                if (be instanceof GroundStakeBlockEntity next) {
                    if (seen.add(link)) {
                        queue.add(next);
                        depth.add(d + 1);
                    }
                } else {
                    stake.pruneLink(link);
                }
            }
        }
        return null;
    }

    private static void clearFire(Level level, BlockPos center, int r) {
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
            if (level.isLoaded(p) && level.getBlockState(p).getBlock() instanceof BaseFireBlock) {
                level.removeBlock(p, false);
            }
        }
    }
}
