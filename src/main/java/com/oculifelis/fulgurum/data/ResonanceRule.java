package com.oculifelis.fulgurum.data;

import com.fundamentum.item.ItemMatcher;
import com.google.gson.JsonObject;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Optional;

/**
 * One resonance rule from {@code data/<ns>/fulgurum/resonances/*.json}. A mob carrying {@code effect} is easier to catch
 * and gives extra shards; a {@code bell_items} stack (carrying {@code required_component}, if one is named) used while
 * sneaking on a stocked Catcher Spire echoes the stored shard's element onto nearby mobs. Effect, items and component
 * are looked up by id when used, so the rule needs no other mod at compile time; a rule whose mods are missing does
 * nothing.
 */
public record ResonanceRule(
    Optional<Identifier> effect,
    double captureChanceBonus,
    int bonusShards,
    ItemMatcher bellItems,
    Optional<Identifier> requiredComponent,
    double echoRadius,
    int echoAuraSeconds,
    int echoCooldownTicks,
    int echoDurabilityCost
) {
    private static final ItemMatcher NOTHING = new ItemMatcher(List.of(), List.of());

    /** True when the effect is registered and {@code target} has it. */
    public boolean affects(LivingEntity target) {
        if (this.effect.isEmpty()) return false;
        Optional<Holder.Reference<MobEffect>> holder = BuiltInRegistries.MOB_EFFECT.get(this.effect.get());
        return holder.isPresent() && target.hasEffect(holder.get());
    }

    /** True when the stack is a bell for this rule and carries the required component, if one is named. */
    public boolean isBell(ItemStack stack) {
        if (stack.isEmpty() || !this.bellItems.test(stack)) return false;
        if (this.requiredComponent.isEmpty()) return true;
        DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(this.requiredComponent.get());
        return type != null && stack.has(type);
    }

    public static ResonanceRule fromJson(JsonObject obj) {
        boolean loaded = BasinReagent.modsLoaded(obj);
        Optional<Identifier> effect = loaded && obj.has("effect")
            ? Optional.of(Identifier.parse(obj.get("effect").getAsString()))
            : Optional.empty();
        ItemMatcher bells = loaded && obj.has("bell_items") ? ItemMatcher.parse(obj.get("bell_items")) : NOTHING;
        Optional<Identifier> component = obj.has("required_component")
            ? Optional.of(Identifier.parse(obj.get("required_component").getAsString()))
            : Optional.empty();
        return new ResonanceRule(
            effect,
            Math.max(0.0, num(obj, "capture_chance_bonus", 0.0)),
            Math.max(0, Math.min(16, (int) num(obj, "bonus_shards", 0))),
            bells,
            component,
            Math.max(1.0, Math.min(32.0, num(obj, "echo_radius", 8.0))),
            Math.max(1, Math.min(120, (int) num(obj, "echo_aura_seconds", 6))),
            Math.max(0, Math.min(6000, (int) num(obj, "echo_cooldown_ticks", 60))),
            Math.max(0, Math.min(64, (int) num(obj, "echo_durability_cost", 0)))
        );
    }

    private static double num(JsonObject o, String k, double d) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsDouble() : d;
    }
}
