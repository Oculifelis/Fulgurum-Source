package com.oculifelis.fulgurum.content;

import com.fundamentum.element.ElementEvents;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.world.ChunkBlockIndex;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Signal Prisms (week 19). Every reaction that fires is heard by the prisms within {@code listen_radius_blocks} of its
 * target. The prism lookup goes through the chunk index, so a reaction with no prism near it costs one map read.
 */
public final class SignalPrisms {
    private static final Rules R = Rules.REACTION_SIGNALS;

    private SignalPrisms() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(SignalPrisms::onReaction);
    }

    public static double radius() {
        return Math.max(0.0, R.d("listen_radius_blocks", 8.0));
    }

    public static int pulseTicks() {
        return Math.max(1, R.i("filter_pulse_ticks", 40));
    }

    /** The comparator strength a reaction maps to, from {@code reaction_signal_ids}, or the unmapped default. */
    public static int signal(Identifier reaction) {
        int fallback = Math.max(0, Math.min(15, R.i("default_unmapped_signal", 1)));
        if (reaction == null) return 0;
        JsonElement map = R.obj().get("reaction_signal_ids");
        if (map instanceof JsonObject o) {
            JsonElement v = o.get(reaction.toString());
            if (v != null && v.isJsonPrimitive() && v.getAsJsonPrimitive().isNumber()) {
                return Math.max(0, Math.min(15, v.getAsInt()));
            }
        }
        return fallback;
    }

    private static void onReaction(ElementEvents.Reaction event) {
        LivingEntity target = event.getTarget();
        if (target == null) return;
        Level level = target.level();
        if (level.isClientSide()) return;
        heard(level, target.blockPosition(), event.getId());
    }

    /** Tells every prism within the listen radius of {@code at} that {@code reaction} fired. Returns how many heard. */
    public static int heard(Level level, BlockPos at, Identifier reaction) {
        double r = radius();
        if (r <= 0.0 || reaction == null) return 0;
        int n = 0;
        Vec3 c = Vec3.atCenterOf(at);
        for (BlockPos p : ChunkBlockIndex.PRISMS.findWithin(level, at, (int) Math.ceil(r))) {
            if (Vec3.atCenterOf(p).distanceTo(c) > r) continue;
            if (level.getBlockEntity(p) instanceof SignalPrismBlockEntity prism) {
                prism.heard(reaction);
                n++;
            }
        }
        return n;
    }
}
