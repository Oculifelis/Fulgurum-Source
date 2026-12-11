package com.oculifelis.fulgurum.content;

import com.fundamentum.element.ElementAuras;
import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import com.oculifelis.fulgurum.world.ChunkBlockIndex;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Arc Compass (week 20). Three tracking modes: Shard Sweep (nearest dropped Reaction Shard or Portal Cradle), Aura
 * Beacon (nearest boss, then nearest mob carrying an element aura) and Storm Front (nearest Catcher Spire). Targets are
 * found on the server every {@code scan_interval_ticks} and written as a lodestone target, so the needle turns on the
 * client with no extra packets. With no target the needle spins.
 */
public final class ArcCompass {
    public static final int SHARD = 0;
    public static final int AURA = 1;
    public static final int STORM = 2;
    public static final String[] MODES = {"shard_sweep", "aura_beacon", "storm_front"};
    private static final Rules R = Rules.ARC_COMPASS;
    public static final TagKey<EntityType<?>> BOSSES =
        TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("c", "bosses"));

    private ArcCompass() {}

    public static int mode(ItemStack stack) {
        Integer m = stack.get(FulgurumComponents.COMPASS_MODE.get());
        return m == null ? SHARD : Math.floorMod(m, MODES.length);
    }

    public static int cycle(ItemStack stack) {
        int next = (mode(stack) + 1) % MODES.length;
        stack.set(FulgurumComponents.COMPASS_MODE.get(), next);
        return next;
    }

    public static int interval() {
        return Math.max(1, R.i("scan_interval_ticks", 10));
    }

    /** The target for {@code mode} seen from {@code from}, or empty when nothing is in range. */
    public static Optional<Vec3> resolve(ServerLevel level, Vec3 from, int mode, @Nullable Entity holder) {
        return switch (mode) {
            case AURA -> aura(level, from, holder);
            case STORM -> storm(level, from);
            default -> shard(level, from);
        };
    }

    private static Optional<Vec3> shard(ServerLevel level, Vec3 from) {
        double r = Math.max(1.0, R.d("shard_scan_radius", 32.0));
        ItemEntity best = null;
        double bestD = r * r;
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(from, from).inflate(r),
                e -> e.isAlive() && isTracked(e.getItem()))) {
            double d = e.distanceToSqr(from);
            if (d <= bestD) {
                bestD = d;
                best = e;
            }
        }
        return best == null ? Optional.empty() : Optional.of(best.position());
    }

    private static boolean isTracked(ItemStack stack) {
        return stack.is(FulgurumItems.REACTION_SHARD.get()) || stack.is(FulgurumContent.PORTAL_CRADLE_ITEM.get());
    }

    private static Optional<Vec3> aura(ServerLevel level, Vec3 from, @Nullable Entity holder) {
        double r = Math.max(1.0, R.d("aura_entity_scan_radius", 64.0));
        boolean noPlayers = R.b("exclude_players_in_aura_mode", true);
        LivingEntity best = null;
        boolean bestBoss = false;
        double bestD = Double.MAX_VALUE;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, from).inflate(r),
                e -> e.isAlive() && e != holder)) {
            double d = e.distanceToSqr(from);
            if (d > r * r) continue;
            if (e instanceof Player p && (noPlayers || p.isInvisible() || p.isSpectator())) continue;
            boolean boss = e.getType().builtInRegistryHolder().is(BOSSES);
            if (!boss && ElementAuras.get(e).isEmpty()) continue;
            if (best == null || (boss && !bestBoss) || (boss == bestBoss && d < bestD)) {
                best = e;
                bestBoss = boss;
                bestD = d;
            }
        }
        return best == null ? Optional.empty() : Optional.of(best.position());
    }

    private static Optional<Vec3> storm(ServerLevel level, Vec3 from) {
        double r = Math.max(1.0, R.d("spire_scan_radius", 64.0));
        BlockPos at = BlockPos.containing(from);
        BlockPos best = null;
        double bestD = r * r;
        for (BlockPos p : ChunkBlockIndex.SPIRES.findWithin(level, at, (int) Math.ceil(r))) {
            double d = Vec3.atCenterOf(p).distanceToSqr(from);
            if (d <= bestD) {
                bestD = d;
                best = p;
            }
        }
        return best == null ? Optional.empty() : Optional.of(Vec3.atCenterOf(best));
    }

    /** Server tick for a held compass: refresh the needle target on the scan interval, only writing when it moves. */
    public static void tick(ItemStack stack, ServerLevel level, Player player) {
        if ((level.getGameTime() + player.getId()) % interval() != 0) return;
        Optional<Vec3> target = resolve(level, player.position(), mode(stack), player);
        var old = stack.get(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER);
        if (target.isEmpty()) {
            if (old != null) stack.remove(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER);
            return;
        }
        GlobalPos pos = GlobalPos.of(level.dimension(), BlockPos.containing(target.get()));
        if (old != null && old.target().isPresent() && old.target().get().equals(pos)) return;
        stack.set(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER,
            new net.minecraft.world.item.component.LodestoneTracker(Optional.of(pos), false));
    }
}
