package com.oculifelis.fulgurum.data;

import com.fundamentum.item.ItemMatcher;
import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;

/** One crucible-only recipe from {@code data/<ns>/fulgurum/crucible_recipes/*.json}. */
public record CrucibleRecipe(Identifier reaction, ItemMatcher input, Identifier outputItem, int outputCount, int maxBatch) {
    public static CrucibleRecipe fromJson(JsonObject obj) {
        Identifier reaction = Identifier.parse(obj.get("reaction").getAsString());
        ItemMatcher input = ItemMatcher.parse(obj.get("input"));
        Identifier output = Identifier.parse(obj.get("output").getAsString());
        int count = obj.has("count") ? Math.max(1, obj.get("count").getAsInt()) : 1;
        int batch = obj.has("max_batch") ? Math.max(1, obj.get("max_batch").getAsInt()) : 8;
        return new CrucibleRecipe(reaction, input, output, count, batch);
    }
}
