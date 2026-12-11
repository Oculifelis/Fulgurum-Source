package com.oculifelis.fulgurum.content;

import com.fundamentum.link.LinkIds;
import com.fundamentum.link.Readouts;
import com.fundamentum.link.Signal;
import com.fundamentum.link.Signals;
import com.fundamentum.port.FId;
import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Soft links to the other Carte Blanche mods through Fundamentum's signal and readout layer. Posting a signal
 * reaches nobody when no other mod listens, and the one listener here only runs when Campanile posts a storm toll.
 * Ids are plain strings, so there is no compile dependency on any partner mod.
 */
public final class FulgurumLinks {
    private FulgurumLinks() {}

    /**
     * Perigee's Lunar Prism beam, looked up by id so there is no compile link. Perigee registers it on the Reaction
     * Basin only when both mods are installed; without Perigee the lookup finds nothing.
     */
    public static final net.neoforged.neoforge.capabilities.BlockCapability<java.util.function.DoubleSupplier, Void> LUNAR_BEAM =
        net.neoforged.neoforge.capabilities.BlockCapability.createVoid(
            Identifier.fromNamespaceAndPath("perigee", "lunar_beam"), java.util.function.DoubleSupplier.class);

    /** The Lunar Prism beam efficiency on a block right now, 0 with no beam or no Perigee. */
    public static double lunarBeam(Level level, BlockPos pos) {
        java.util.function.DoubleSupplier beam = level.getCapability(LUNAR_BEAM, pos);
        return beam == null ? 0.0 : Math.max(0.0, beam.getAsDouble());
    }

    /**
     * True when a Reaction Basin may draw on the ambient climate: under open sky, or under a Lunar Prism beam with a
     * roll against the beam's efficiency (Perigee's {@code fulgurum_basin_efficiency}, 1.0 by default).
     */
    public static boolean basinOpen(boolean sky, double beam, net.minecraft.util.RandomSource random) {
        if (sky) return true;
        if (beam <= 0) return false;
        return beam >= 1.0 || random.nextDouble() < beam;
    }

    public static void init() {
        Readouts.register(LinkIds.MONOCLE_READ, FulgurumLinks::monocleRead);
        Readouts.register(LinkIds.PRISM_SIGNATURE, FulgurumLinks::prismSignature);
        Readouts.register(LinkIds.CAIRN_STATE, FulgurumLinks::cairnState);
        Signals.listen(LinkIds.STORM_TOLL, FulgurumLinks::stormToll);
    }

    // ---- signals ----

    public static void cradleTempered(ServerLevel level, Vec3 at, @Nullable Identifier reaction, int made, @Nullable net.minecraft.world.entity.Entity thrower) {
        Signal s = Signal.of(LinkIds.CRADLE_TEMPERED, level, BlockPos.containing(at)).kind(fid(reaction)).strength(made);
        if (thrower instanceof ServerPlayer p) s = s.by(p);
        Signals.post(s);
    }

    public static void arcForkPulse(ServerLevel level, ServerPlayer player, Vec3 center, Identifier element, int hit) {
        Signals.post(Signal.of(LinkIds.ARC_FORK_PULSE, level, BlockPos.containing(center)).by(player).kind(fid(element)).strength(hit));
    }

    public static void specimenStamped(ServerPlayer player, List<Identifier> reactions) {
        if (player.level() instanceof ServerLevel level) {
            Signals.post(Signal.of(LinkIds.SPECIMEN_STAMPED, level, player.blockPosition()).by(player)
                .kind(fid(reactions.isEmpty() ? null : reactions.get(0))).strength(reactions.size()));
        }
    }

    public static void specimenStudied(ServerPlayer player, List<Identifier> reactions, int learned) {
        if (player.level() instanceof ServerLevel level) {
            Signals.post(Signal.of(LinkIds.SPECIMEN_STUDIED, level, player.blockPosition()).by(player)
                .kind(fid(reactions.isEmpty() ? null : reactions.get(0))).strength(learned));
        }
    }

    public static void cairnWarmed(ServerLevel level, BlockPos pos, int warmthStep) {
        Signals.post(Signal.of(LinkIds.CAIRN_WARMED, level, pos).kind(FId.of("fundamentum", "fire")).strength(warmthStep));
    }

    // ---- readouts ----

    /** 1 when the asker wears a Refraction Monocle and the stack carries a reaction; text element lists its elements. */
    private static Readouts.@Nullable Reading monocleRead(Readouts.Query q) {
        ItemStack stack = q.stack();
        if (stack.isEmpty()) return null;
        Identifier reaction = stack.get(FulgurumComponents.REACTION_ID.get());
        if (reaction == null) return null;
        boolean read = q.entity() instanceof LivingEntity who && com.oculifelis.fulgurum.mechanic.Assay.wearsMonocle(who);
        String elements = RodTuning.elementsOf(reaction).stream().map(e -> e.id().toString()).collect(Collectors.joining(","));
        return Readouts.Reading.of(read).withText("element", elements);
    }

    /** A hash of the reaction a stack or a Signal Prism holds, with the reaction id as the signature text. */
    private static Readouts.@Nullable Reading prismSignature(Readouts.Query q) {
        Identifier reaction = null;
        if (!q.stack().isEmpty()) {
            reaction = q.stack().get(FulgurumComponents.REACTION_ID.get());
        } else if (q.level() != null && q.level().getBlockEntity(q.pos()) instanceof SignalPrismBlockEntity prism) {
            reaction = prism.latched() != null ? prism.latched() : prism.lastSeen();
        }
        if (reaction == null) return null;
        return Readouts.Reading.of(reaction.toString().hashCode() & 0x7fffffff).withText("signature", reaction.toString());
    }

    private static Readouts.@Nullable Reading cairnState(Readouts.Query q) {
        Level level = q.level();
        if (level == null || !(level.getBlockEntity(q.pos()) instanceof WarmingCairnBlockEntity cairn)) return null;
        int base = Math.max(1, Rules.WARMING.i("base_burn_ticks", 18000));
        return Readouts.Reading.of(cairn.lit()).with("warmth", Math.min(1.0, cairn.burnTicks() / (double) base))
            .with("charge", cairn.burnTicks() / 20.0);
    }

    // ---- listener ----

    /** A storm bell toll rings every Crystal Striker Plate near it at the stronger storm gain. */
    private static void stormToll(Signal s) {
        ServerLevel level = s.level();
        if (level == null) return;
        ChimeResonators.resonate(level, s.pos(), ChimeResonators.stormGain());
    }

    @Nullable
    private static FId fid(@Nullable Identifier id) {
        return id == null ? null : FId.tryOf(id.toString());
    }
}
