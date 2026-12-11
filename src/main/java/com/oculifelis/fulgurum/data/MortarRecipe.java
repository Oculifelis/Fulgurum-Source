package com.oculifelis.fulgurum.data;

import com.fundamentum.item.ItemMatcher;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.minecraft.resources.Identifier;

/**
 * One Basalt Mortar grind from {@code data/<ns>/fulgurum/mortar_grinding/*.json}. The ingredient is an item id, a
 * {@code #tag}, a list of those, or {@code {"item": ...}} / {@code {"tag": ...}}.
 */
public record MortarRecipe(ItemMatcher ingredient, Identifier resultItem, int resultCount, int strokes,
                           boolean scaleByGrade, int pestleDamage, java.util.Map<Identifier, Identifier> components) {
    public boolean matches(net.minecraft.world.item.ItemStack stack) {
        if (!ingredient.test(stack)) return false;
        for (var entry : components.entrySet()) {
            var type = net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(entry.getKey());
            if (type == null || !entry.getValue().equals(stack.get(type))) return false;
        }
        return true;
    }

    public net.minecraft.world.item.ItemStack example(net.minecraft.world.item.Item item) {
        var stack = new net.minecraft.world.item.ItemStack(item);
        components.forEach((id, value) -> {
            var type = net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(id);
            if (type != null) setExampleComponent(stack, type, value);
        });
        return stack;
    }

    private static <T> void setExampleComponent(net.minecraft.world.item.ItemStack stack,
            net.minecraft.core.component.DataComponentType<T> type, Identifier value) {
        var codec = type.codec();
        if (codec != null) codec.parse(com.mojang.serialization.JsonOps.INSTANCE, new JsonPrimitive(value.toString()))
                .result().ifPresent(parsed -> stack.set(type, parsed));
    }

    public static MortarRecipe fromJson(JsonObject obj) {
        JsonElement ing = obj.get("ingredient");
        if (ing != null && ing.isJsonObject()) {
            JsonObject io = ing.getAsJsonObject();
            ing = io.has("tag") ? new JsonPrimitive("#" + io.get("tag").getAsString()) : io.get("item");
        }
        ItemMatcher matcher = ItemMatcher.parse(ing);
        JsonElement res = obj.get("result");
        Identifier item;
        int count = 1;
        if (res.isJsonObject()) {
            JsonObject ro = res.getAsJsonObject();
            item = Identifier.parse(ro.get("id").getAsString());
            if (ro.has("count")) count = Math.max(1, ro.get("count").getAsInt());
        } else {
            item = Identifier.parse(res.getAsString());
        }
        int strokes = obj.has("strokes_required") ? Math.max(1, obj.get("strokes_required").getAsInt()) : 4;
        boolean scale = obj.has("scale_by_shard_grade") && obj.get("scale_by_shard_grade").getAsBoolean();
        int damage = obj.has("pestle_damage") ? Math.max(0, obj.get("pestle_damage").getAsInt()) : 1;
        var components = new java.util.HashMap<Identifier, Identifier>();
        if (obj.has("id_components")) {
            obj.getAsJsonObject("id_components").entrySet().forEach(e ->
                components.put(Identifier.parse(e.getKey()), Identifier.parse(e.getValue().getAsString())));
        }
        return new MortarRecipe(matcher, item, count, strokes, scale, damage, java.util.Map.copyOf(components));
    }
}
