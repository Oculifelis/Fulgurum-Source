package com.oculifelis.fulgurum.data;

import com.fundamentum.item.ItemMatcher;
import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;

public record BasinTransmutation(
    Identifier reaction,
    ItemMatcher input,
    Identifier outputItem,
    int outputCount
) {
    public static BasinTransmutation fromJson(JsonObject obj) {
        Identifier reaction = Identifier.parse(obj.has("reaction") ? obj.get("reaction").getAsString() : "fundamentum:melt");
        ItemMatcher input = obj.has("input") ? ItemMatcher.parse(obj.get("input")) : new ItemMatcher(java.util.List.of(), java.util.List.of());
        Identifier output = Identifier.parse(obj.has("output") ? obj.get("output").getAsString() : "fulgurum:vitrified_basalt");
        int count = obj.has("count") ? Math.max(1, obj.get("count").getAsInt()) : 1;
        return new BasinTransmutation(reaction, input, output, count);
    }
}
