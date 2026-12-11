package com.oculifelis.fulgurum.content;

import com.fundamentum.damage.Elements;
import com.fundamentum.element.ElementRef;
import com.fundamentum.slots.Slots;
import com.oculifelis.fulgurum.api.ShardGradeHelper;
import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.data.ReactionEntry;
import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Core Locket (week 17). A worn locket with a Tempered Core cuts elemental hits: a Nether core cuts hits of its own
 * reaction's elements, an End core cuts every elemental hit by less. Each cut hit spends one charge from the core, at
 * most once per {@code charge_drain_debounce_ticks}. A core with no charges left shatters and the locket stays.
 */
public final class CoreLockets {
    private static final Map<UUID, Long> LAST_DRAIN = new ConcurrentHashMap<>();

    private CoreLockets() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(CoreLockets::onIncomingDamage);
    }

    public static int baseCharges() {
        return Math.max(1, Rules.CORE_LOCKET.i("base_stability_charges", 120));
    }

    public static double netherResistance() {
        return clamp(Rules.CORE_LOCKET.d("nether_core_matching_resistance", 0.18));
    }

    public static double endResistance() {
        return clamp(Rules.CORE_LOCKET.d("end_core_all_elements_resistance", 0.10));
    }

    public static double cap() {
        return clamp(Rules.CORE_LOCKET.d("max_combined_element_resistance_cap", 0.65));
    }

    public static int debounce() {
        return Math.max(0, Rules.CORE_LOCKET.i("charge_drain_debounce_ticks", 15));
    }

    public static boolean keepLocket() {
        return Rules.CORE_LOCKET.b("prevent_locket_destruction_on_empty", true);
    }

    private static double clamp(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }

    /** The core set in a locket, or empty. */
    public static ItemStack core(ItemStack locket) {
        ItemContainerContents c = locket.get(FulgurumComponents.LOCKET_CORE.get());
        return c == null ? ItemStack.EMPTY : c.nonEmptyItemCopyStream().findFirst().orElse(ItemStack.EMPTY);
    }

    public static void setCore(ItemStack locket, ItemStack core) {
        if (core.isEmpty()) locket.remove(FulgurumComponents.LOCKET_CORE.get());
        else locket.set(FulgurumComponents.LOCKET_CORE.get(), ItemContainerContents.fromItems(List.of(core.copyWithCount(1))));
    }

    /** Charges a fresh core gives in a locket: the base scaled by the grade's core stability (100 is the base). */
    public static int maxCharges(ItemStack core) {
        int stability = ShardGradeHelper.coreStability(ShardGradeHelper.getGrade(core));
        return Math.max(1, Math.round(baseCharges() * stability / 100.0F));
    }

    /** Charges left on a core; a core part-used in a Ward Gate Jamb keeps its count. */
    public static int charges(ItemStack core) {
        Integer left = core.get(FulgurumComponents.GATE_CHARGES.get());
        int max = maxCharges(core);
        return left == null ? max : Math.max(0, Math.min(max, left));
    }

    /** The share of {@code source} this core cuts: 0 for a plain hit or an element the core does not cover. */
    public static double resistance(ItemStack core, DamageSource source) {
        if (core.isEmpty() || Elements.of(source).isEmpty()) return 0.0;
        if (WardGates.isEndCore(core)) return Math.min(cap(), endResistance());
        ReactionEntry reaction = FulgurumTables.reaction(core.get(FulgurumComponents.REACTION_ID.get()));
        if (reaction == null) return 0.0;
        for (String s : reaction.basinInputs()) {
            try {
                if (ElementRef.parse(s).matches(source)) return Math.min(cap(), netherResistance());
            } catch (RuntimeException ignored) {
                // a bad element id in a pack's reaction file covers nothing
            }
        }
        return 0.0;
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        Level level = victim.level();
        if (level.isClientSide()) return;
        Slots.Worn worn = Slots.firstMatching(victim, s -> s.is(FulgurumContent.CORE_LOCKET.get()) && !core(s).isEmpty())
            .orElse(null);
        if (worn == null) return;
        ItemStack locket = worn.stack();
        ItemStack core = core(locket);
        double cut = resistance(core, event.getSource());
        if (cut <= 0.0) return;
        event.setAmount((float) (event.getAmount() * (1.0 - cut)));

        long now = level.getGameTime();
        Long last = LAST_DRAIN.get(victim.getUUID());
        if (last != null && now >= last && now - last < debounce()) return;
        LAST_DRAIN.put(victim.getUUID(), now);
        int left = charges(core) - 1;
        if (left > 0) {
            core.set(FulgurumComponents.GATE_CHARGES.get(), left);
            setCore(locket, core);
            return;
        }
        if (keepLocket()) setCore(locket, ItemStack.EMPTY);
        else Slots.set(victim, worn.slot(), worn.index(), ItemStack.EMPTY);
        if (level instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CRIT,
                victim.getX(), victim.getY() + 1.2, victim.getZ(), 10, 0.2, 0.2, 0.2, 0.05);
            level.playSound(null, victim.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 0.8F, 1.2F);
        }
    }
}
