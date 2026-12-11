package com.oculifelis.fulgurum.content;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.oculifelis.fulgurum.api.ShardGradeHelper;
import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import com.oculifelis.fulgurum.world.ChunkBlockIndex;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Lightning Catcher (week 23). A catcher on top of a conduit tower over a Catcher Spire pulls natural lightning to
 * itself, turns the bolt harmless and makes one Pure Reaction Shard, then cools down before the next shard.
 */
public final class LightningCatchers {
    private static final Rules R = Rules.LIGHTNING_CATCHER;

    private LightningCatchers() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, LightningCatchers::onJoin);
    }

    public static int minConduits() {
        return Math.max(0, R.i("min_conduit_segments", 2));
    }

    public static int divertRadius() {
        return Math.max(0, R.i("divert_radius_blocks", 64));
    }

    public static int cooldown() {
        return Math.max(0, R.i("shard_cooldown_ticks", 600));
    }

    public static boolean playerBoltsPay() {
        return R.b("allow_channeling_trident_shards", false);
    }

    public static String grade() {
        return R.s("guaranteed_grade", ShardGradeHelper.PURE);
    }

    public static Map<Identifier, Integer> reactions() {
        Map<Identifier, Integer> out = new LinkedHashMap<>();
        JsonElement e = R.obj().get("possible_reactions");
        if (e instanceof JsonObject o) {
            for (Map.Entry<String, JsonElement> x : o.entrySet()) {
                Identifier id = Identifier.tryParse(x.getKey());
                if (id == null || !x.getValue().isJsonPrimitive()) continue;
                int w = x.getValue().getAsInt();
                if (w > 0) out.put(id, w);
            }
        }
        if (out.isEmpty()) out.put(Identifier.parse("fundamentum:electrocute"), 1);
        return out;
    }

    /** Conduits in an unbroken column straight under the catcher, down to a Catcher Spire; 0 without a spire. */
    public static int towerHeight(Level level, BlockPos catcher) {
        BlockPos spire = SpireExtenders.spireBelow(level, catcher);
        return spire == null ? 0 : catcher.getY() - spire.getY() - 1;
    }

    public static boolean openSky(Level level, BlockPos catcher) {
        return level.canSeeSky(catcher.above());
    }

    public static boolean ready(Level level, BlockPos catcher) {
        return towerHeight(level, catcher) >= minConduits() && openSky(level, catcher);
    }

    private static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof LightningBolt bolt)) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        handle(level, bolt);
    }

    /** What happened to one bolt: the catcher it went to (or null) and the shard it made (or empty). */
    public record Result(@Nullable BlockPos catcher, ItemStack shard) {
        static final Result NONE = new Result(null, ItemStack.EMPTY);
    }

    /** Pulls the bolt to the nearest working catcher, if any, and pays a shard when the catcher is not cooling. */
    public static Result handle(ServerLevel level, LightningBolt bolt) {
        boolean byPlayer = bolt.getCause() != null;
        BlockPos at = bolt.blockPosition();
        // A trident bolt keeps its target; it only counts when it lands on the catcher itself.
        int radius = byPlayer ? 2 : divertRadius();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos p : ChunkBlockIndex.CATCHERS.findWithin(level, at, radius)) {
            if (!(level.getBlockEntity(p) instanceof LightningCatcherBlockEntity) || !ready(level, p)) continue;
            double d = p.distSqr(at);
            if (d < bestDist) {
                bestDist = d;
                best = p;
            }
        }
        if (best == null) return Result.NONE;
        LightningCatcherBlockEntity catcher = (LightningCatcherBlockEntity) level.getBlockEntity(best);
        bolt.setPos(best.getX() + 0.5, best.getY() + 1.0, best.getZ() + 0.5);
        bolt.setVisualOnly(true);
        if (byPlayer && !playerBoltsPay()) return new Result(best, ItemStack.EMPTY);
        if (!catcher.tryStartCooldown()) return new Result(best, ItemStack.EMPTY);
        ItemStack shard = ShardGradeHelper.setGrade(FulgurumItems.createShard(pick(level), 1), ShardGradeHelper.consumeStormPrime(catcher, grade()));
        ItemStack copy = shard.copy();
        deliver(level, best, shard);
        catcher.caught(FulgurumItems.reactionId(copy));
        return new Result(best, copy);
    }

    private static Identifier pick(ServerLevel level) {
        Map<Identifier, Integer> table = reactions();
        int total = 0;
        for (int w : table.values()) total += w;
        int roll = level.getRandom().nextInt(total);
        for (Map.Entry<Identifier, Integer> e : table.entrySet()) {
            roll -= e.getValue();
            if (roll < 0) return e.getKey();
        }
        return table.keySet().iterator().next();
    }

    /** Into a Grade Tray beside the catcher, else any container beside it, else dropped on top. */
    private static void deliver(ServerLevel level, BlockPos catcher, ItemStack shard) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (level.getBlockEntity(catcher.relative(d)) instanceof GradeTrayBlockEntity tray && tray.insert(shard.copy())) return;
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (level.getBlockEntity(catcher.relative(d)) instanceof Container c) {
                ItemStack left = HopperBlockEntity.addItem(null, c, shard, d.getOpposite());
                if (left.isEmpty()) return;
                shard = left;
            }
        }
        level.addFreshEntity(new ItemEntity(level, catcher.getX() + 0.5, catcher.getY() + 1.2, catcher.getZ() + 0.5, shard));
    }
}
