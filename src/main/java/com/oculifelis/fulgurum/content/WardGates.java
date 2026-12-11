package com.oculifelis.fulgurum.content;

import com.fundamentum.element.ElementAuras;
import com.fundamentum.element.ElementEvents;
import com.fundamentum.element.ElementRef;
import com.oculifelis.fulgurum.api.ShardGradeHelper;
import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.data.ReactionEntry;
import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Ward Gate rules and helpers (week 11). A linked pair of Ward Gate Jambs strips Fundamentum auras off hostile
 * creatures that cross the doorway, using charges from a Tempered Core. A stripped creature is Grounded for a short
 * while: no new aura can land on it. Cores remember the dimension they were tempered for; an End-tempered core strips
 * every aura, any other core strips only the auras of its own reaction's elements.
 */
public final class WardGates {
    private WardGates() {}

    private static final Map<UUID, Long> GROUNDED = new HashMap<>();

    public static void init() {
        NeoForge.EVENT_BUS.addListener(WardGates::onAuraApply);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, true, EntityTravelToDimensionEvent.class, WardGates::onTravel);
    }

    public static int maxSpan() {
        return Math.max(1, Math.min(8, Rules.WARD_GATES.i("max_span_blocks", 3)));
    }

    public static int gateHeight() {
        return Math.max(1, Math.min(8, Rules.WARD_GATES.i("gate_height_blocks", 3)));
    }

    public static int debounceTicks() {
        return Math.max(0, Rules.WARD_GATES.i("entity_debounce_ticks", 40));
    }

    /** Charges a fresh core gives: base strips scaled by the grade's core stability (100 is the base). */
    public static int maxCharges(ItemStack core) {
        int base = Math.max(1, Rules.WARD_GATES.i("base_strips_per_core", 120));
        int stability = ShardGradeHelper.coreStability(ShardGradeHelper.getGrade(core));
        return Math.max(1, Math.round(base * stability / 100.0F));
    }

    /** Charges left on a core: the stored count when it was taken out part-used, else a full core. */
    public static int charges(ItemStack core) {
        Integer left = core.get(FulgurumComponents.GATE_CHARGES.get());
        int max = maxCharges(core);
        return left == null ? max : Math.max(0, Math.min(max, left));
    }

    public static boolean isEndCore(ItemStack core) {
        Identifier in = core.get(FulgurumComponents.CRADLE_TEMPERED_IN.get());
        return in != null && in.equals(Level.END.identifier());
    }

    /** True when this core strips every aura, not only its own reaction's elements. */
    public static boolean stripsAll(ItemStack core) {
        if (isEndCore(core)) return Rules.WARD_GATES.b("end_core_strips_all_elements", true);
        return !Rules.WARD_GATES.b("nether_core_strips_matching_only", true);
    }

    /** The auras on {@code target} that {@code core} would strip. */
    public static List<ElementAuras.Aura> strippable(ItemStack core, LivingEntity target) {
        List<ElementAuras.Aura> auras = ElementAuras.get(target);
        if (auras.isEmpty() || stripsAll(core)) return auras;
        ReactionEntry reaction = FulgurumTables.reaction(core.get(FulgurumComponents.REACTION_ID.get()));
        if (reaction == null) return List.of();
        List<ElementRef> refs = new ArrayList<>();
        for (String s : reaction.basinInputs()) {
            try {
                refs.add(ElementRef.parse(s));
            } catch (RuntimeException ignored) {
                // a bad element id in a pack's reaction file strips nothing for that element
            }
        }
        List<ElementAuras.Aura> out = new ArrayList<>();
        for (ElementAuras.Aura aura : auras) {
            for (ElementRef ref : refs) {
                if (ref.covers(aura.element(), target.registryAccess())) {
                    out.add(aura);
                    break;
                }
            }
        }
        return out;
    }

    /** Strips what the core covers; true when anything came off. Grounds the creature when it did. */
    public static boolean strip(ItemStack core, LivingEntity target) {
        List<ElementAuras.Aura> list = strippable(core, target);
        if (list.isEmpty()) return false;
        for (ElementAuras.Aura aura : list) ElementAuras.remove(target, aura);
        ground(target, Math.max(0, Rules.WARD_GATES.i("grounded_duration_ticks", 40)));
        return true;
    }

    public static void ground(LivingEntity target, int ticks) {
        if (ticks <= 0) return;
        long now = target.level().getGameTime();
        GROUNDED.values().removeIf(until -> until < now - 200);
        GROUNDED.put(target.getUUID(), now + ticks);
    }

    public static boolean grounded(LivingEntity target) {
        Long until = GROUNDED.get(target.getUUID());
        return until != null && target.level().getGameTime() < until;
    }

    private static void onAuraApply(ElementEvents.AuraApply event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide() && grounded(entity)) event.setCanceled(true);
    }

    /** A Reaction Shard tempered by a portal recipe keeps the dimension it was tempered for. */
    private static void onTravel(EntityTravelToDimensionEvent event) {
        if (!event.isCanceled() || !(event.getEntity() instanceof ItemEntity item) || item.level().isClientSide()) return;
        ItemStack stack = item.getItem();
        if (!stack.is(FulgurumItems.TEMPERED_CORE.get()) || stack.has(FulgurumComponents.CRADLE_TEMPERED_IN.get())) return;
        stack.set(FulgurumComponents.CRADLE_TEMPERED_IN.get(), event.getDimension().identifier());
    }
}
