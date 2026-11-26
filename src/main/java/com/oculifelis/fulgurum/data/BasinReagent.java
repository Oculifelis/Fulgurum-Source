package com.oculifelis.fulgurum.data;

import com.fundamentum.item.ItemMatcher;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * One basin reagent from {@code data/<ns>/fulgurum/basin_reagents/*.json}. Besides {@code items}, a reagent may name a
 * {@code component} the held stack must carry with a given id somewhere in its value (another mod's aspect, potion or
 * spell, read without depending on that mod), a {@code remainder} item handed back after use, and NeoForge
 * {@code mod_loaded} conditions; a reagent whose mods are missing never matches.
 */
public record BasinReagent(
    ItemMatcher items,
    String element,
    int charges,
    ClimateRule climate,
    Optional<ComponentRule> component,
    Optional<Identifier> remainder
) {
    private static final ItemMatcher NOTHING = new ItemMatcher(List.of(), List.of());

    /** True when the stack is one of {@code items} and carries the component value, if one is named. */
    public boolean matches(ItemStack stack, HolderLookup.Provider registries) {
        if (!this.items.test(stack)) return false;
        return this.component.isEmpty() || this.component.get().test(stack, registries);
    }

    /** Stacks to show in recipe viewers. */
    public List<ItemStack> displayStacks(HolderLookup.Provider registries) {
        List<ItemStack> out = new ArrayList<>();
        for (Identifier id : this.items.ids()) {
            Optional<Item> item = BuiltInRegistries.ITEM.getOptional(id);
            if (item.isEmpty()) continue;
            ItemStack stack = new ItemStack(item.get());
            if (this.component.isPresent()) {
                if (registries == null || !this.component.get().applySample(stack, registries)) continue;
            }
            out.add(stack);
        }
        return out;
    }

    public ItemStack remainderStack() {
        return this.remainder.flatMap(BuiltInRegistries.ITEM::getOptional).map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    /** The stack must carry component {@code type} whose encoded value holds the string {@code contains}. */
    public record ComponentRule(Identifier type, String contains, Optional<JsonElement> sample) {
        static ComponentRule fromJson(JsonObject obj) {
            return new ComponentRule(
                Identifier.parse(obj.get("type").getAsString()),
                obj.get("contains").getAsString(),
                Optional.ofNullable(obj.get("sample"))
            );
        }

        @SuppressWarnings("unchecked")
        private DataComponentType<Object> componentType() {
            return (DataComponentType<Object>) BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(this.type);
        }

        @SuppressWarnings("unchecked")
        boolean test(ItemStack stack, HolderLookup.Provider registries) {
            if (registries == null) return false;
            DataComponentType<Object> type = componentType();
            if (type == null || type.codec() == null) return false;
            Object value = stack.get(type);
            if (value == null) return false;
            Optional<JsonElement> json = ((Codec<Object>) type.codec())
                .encodeStart(registries.createSerializationContext(JsonOps.INSTANCE), value).result();
            return json.isPresent() && holds(json.get(), this.contains);
        }

        @SuppressWarnings("unchecked")
        boolean applySample(ItemStack stack, HolderLookup.Provider registries) {
            if (this.sample.isEmpty()) return false;
            DataComponentType<Object> type = componentType();
            if (type == null || type.codec() == null) return false;
            Optional<Object> value = ((Codec<Object>) type.codec())
                .parse(registries.createSerializationContext(JsonOps.INSTANCE), this.sample.get()).result();
            value.ifPresent(v -> stack.set(type, v));
            return value.isPresent();
        }

        private static boolean holds(JsonElement json, String target) {
            if (json.isJsonPrimitive()) return json.getAsJsonPrimitive().isString() && json.getAsString().equals(target);
            if (json.isJsonArray()) {
                for (JsonElement e : json.getAsJsonArray()) if (holds(e, target)) return true;
                return false;
            }
            if (json.isJsonObject()) {
                for (var e : json.getAsJsonObject().entrySet()) if (holds(e.getValue(), target)) return true;
            }
            return false;
        }
    }
    public record ClimateRule(
        boolean enabled,
        double minTemperature,
        double maxTemperature,
        double minHumidity,
        double maxHumidity,
        boolean requireRain
    ) {
        public static final ClimateRule NONE = new ClimateRule(false, -10.0, 10.0, -10.0, 10.0, false);

        public static ClimateRule fromJson(JsonObject obj) {
            if (obj == null) return NONE;
            return new ClimateRule(
                true,
                obj.has("min_temperature") ? obj.get("min_temperature").getAsDouble() : -10.0,
                obj.has("max_temperature") ? obj.get("max_temperature").getAsDouble() : 10.0,
                obj.has("min_humidity") ? obj.get("min_humidity").getAsDouble() : -10.0,
                obj.has("max_humidity") ? obj.get("max_humidity").getAsDouble() : 10.0,
                obj.has("require_rain") && obj.get("require_rain").getAsBoolean()
            );
        }

        public boolean matches(double temperature, double humidity, boolean raining) {
            if (!enabled) return false;
            if (requireRain && !raining) return false;
            return temperature >= minTemperature && temperature <= maxTemperature
                && humidity >= minHumidity && humidity <= maxHumidity;
        }
    }

    public static BasinReagent fromJson(JsonObject obj) {
        ItemMatcher matcher = obj.has("items") && modsLoaded(obj) ? ItemMatcher.parse(obj.get("items")) : NOTHING;
        String element = obj.has("element") ? obj.get("element").getAsString() : "#fundamentum:element/fire";
        int charges = obj.has("charges") ? Math.max(1, obj.get("charges").getAsInt()) : 1;
        ClimateRule climate = obj.has("climate") && obj.get("climate").isJsonObject()
            ? ClimateRule.fromJson(obj.getAsJsonObject("climate"))
            : ClimateRule.NONE;
        Optional<ComponentRule> component = obj.has("component") && obj.get("component").isJsonObject()
            ? Optional.of(ComponentRule.fromJson(obj.getAsJsonObject("component")))
            : Optional.empty();
        Optional<Identifier> remainder = obj.has("remainder")
            ? Optional.of(Identifier.parse(obj.get("remainder").getAsString()))
            : Optional.empty();
        return new BasinReagent(matcher, element, charges, climate, component, remainder);
    }

    /** Honours {@code neoforge:mod_loaded} entries of {@code neoforge:conditions}; other condition types are ignored. */
    private static boolean modsLoaded(JsonObject obj) {
        JsonElement conditions = obj.get("neoforge:conditions");
        if (conditions == null || !conditions.isJsonArray()) return true;
        for (JsonElement c : conditions.getAsJsonArray()) {
            if (!c.isJsonObject()) continue;
            JsonObject cond = c.getAsJsonObject();
            String type = cond.has("type") ? cond.get("type").getAsString() : "";
            if ("neoforge:mod_loaded".equals(type) && cond.has("modid")
                && !ModList.get().isLoaded(cond.get("modid").getAsString())) {
                return false;
            }
        }
        return true;
    }
}
