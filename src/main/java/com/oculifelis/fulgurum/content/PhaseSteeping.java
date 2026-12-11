package com.oculifelis.fulgurum.content;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.oculifelis.fulgurum.Fulgurum;
import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Phase steeping (week 14). A Reaction Shard or Core steeped in a Lunar Crucible Tray carries {@code fulgurum:phase_tuned}:
 * {@code fulgurum:night} from solo night dew, or the brine item id from a Perigee brine. A Warding Cairn holding it gains
 * extra radius at night, scaled by the brine's trait in the {@code phase_steeping} rule. Perigee is read only by item ids,
 * a tag and its brine phial component, so nothing here needs Perigee to compile.
 */
public final class PhaseSteeping {
    private PhaseSteeping() {}

    public static final Identifier NIGHT = Fulgurum.id("night");
    public static final TagKey<Item> BRINES = TagKey.create(Registries.ITEM, Fulgurum.id("steeping_brines"));
    private static final Identifier BRINE_PHIAL = Identifier.fromNamespaceAndPath("perigee", "brine_phial");
    private static final Identifier BRINE_TYPE = Identifier.fromNamespaceAndPath("perigee", "brine_type");
    private static final Identifier MOON_BOTTLE = Identifier.fromNamespaceAndPath("perigee", "moon_glass_bottle");

    public static Identifier phase(ItemStack stack) {
        return stack.isEmpty() ? null : stack.get(FulgurumComponents.PHASE_TUNED.get());
    }

    public static boolean steepable(ItemStack stack) {
        return (stack.is(FulgurumItems.REACTION_SHARD.get()) || stack.is(FulgurumItems.TEMPERED_CORE.get()))
            && FulgurumItems.reactionId(stack) != null;
    }

    /** Puts the phase on a copy of the shard; an older phase is replaced, never stacked. Grade and reaction stay. */
    public static ItemStack tune(ItemStack shard, Identifier phase) {
        ItemStack out = shard.copy();
        out.set(FulgurumComponents.PHASE_TUNED.get(), phase);
        return out;
    }

    /** The brine a held item pours, or null: a tagged brine bottle, or a filled Perigee brine phial. */
    @SuppressWarnings("unchecked")
    public static Identifier brineOf(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.is(BRINES)) return BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!BRINE_PHIAL.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()))) return null;
        DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(BRINE_TYPE);
        if (type == null) return null;
        Object v = stack.get((DataComponentType<Object>) type);
        return v instanceof Identifier id ? id : null;
    }

    /** What is left in hand after pouring: the empty phial, or Perigee's moon glass bottle. */
    public static ItemStack emptied(ItemStack stack) {
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (BRINE_PHIAL.equals(id)) return new ItemStack(stack.getItem());
        return BuiltInRegistries.ITEM.getOptional(MOON_BOTTLE).map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    public static int soloTicks() {
        return Math.max(1, Rules.PHASE_STEEPING.i("solo_steep_ticks", 600));
    }

    public static int brineTicks() {
        return Math.max(1, Rules.PHASE_STEEPING.i("perigee_steep_ticks", 400));
    }

    public static int nightStart() {
        return Rules.PHASE_STEEPING.i("night_start", 13000);
    }

    public static int nightEnd() {
        return Rules.PHASE_STEEPING.i("night_end", 23000);
    }

    /** The trait object for a phase, or an empty object. */
    public static JsonObject trait(Identifier phase) {
        if (phase == null) return new JsonObject();
        JsonElement all = Rules.PHASE_STEEPING.obj().get("brine_traits");
        if (all instanceof JsonObject o && o.get(phase.toString()) instanceof JsonObject t) return t;
        return new JsonObject();
    }

    public static boolean flag(Identifier phase, String key) {
        JsonElement e = trait(phase).get(key);
        return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean() && e.getAsBoolean();
    }

    /** Night radius bonus for a phase before any trait scaling. */
    public static double baseBonus(Identifier phase) {
        if (phase == null) return 0;
        return NIGHT.equals(phase) ? Rules.PHASE_STEEPING.d("solo_night_radius_bonus", 2.0)
            : Rules.PHASE_STEEPING.d("perigee_night_radius_bonus", 4.0);
    }

    /** Extra cairn radius for a phase at night or by day. */
    public static int radiusBonus(Identifier phase, boolean night) {
        if (phase == null) return 0;
        JsonObject t = trait(phase);
        double bonus = baseBonus(phase) * Rules.d(t, "night_bonus_multiplier", 1.0);
        if (!night) bonus *= Rules.d(t, "day_bonus_fraction", 0.0);
        return (int) Math.round(bonus);
    }

    /** True in a level with a sky and a day cycle while the clock is between night_start and night_end. */
    public static boolean nightHere(Level level) {
        if (!lunar(level)) return false;
        long t = Math.floorMod(level.getDefaultClockTime(), 24000L);
        return t >= nightStart() && t < nightEnd();
    }

    /** True in a level whose sky can carry a night bonus at all (not the Nether or the End). */
    public static boolean lunar(Level level) {
        return level != null && level.dimensionType().hasSkyLight() && !level.dimensionType().hasCeiling()
            && !level.dimensionType().hasFixedTime();
    }

    public static Component phaseName(Identifier phase) {
        if (NIGHT.equals(phase)) return Component.translatable("phase.fulgurum.night");
        Item item = BuiltInRegistries.ITEM.getOptional(phase).orElse(null);
        return item != null ? new ItemStack(item).getHoverName() : Component.literal(phase.toString());
    }
}
