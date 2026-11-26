package com.oculifelis.fulgurum.data;

import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;

/** One elemental ampoule from {@code data/<ns>/fulgurum/ampoules/*.json}. */
public record AmpouleEntry(
    Identifier id,
    String nameKey,
    String element,
    Identifier damageType,
    int color,
    double splashRadius,
    float splashDamage,
    int auraDuration,
    Identifier craftReagent
) {
    public static AmpouleEntry fromJson(JsonObject obj) {
        Identifier id = Identifier.parse(obj.get("id").getAsString());
        String name = obj.has("name") ? obj.get("name").getAsString() : "item.fulgurum.ampoule." + id.getPath();
        String element = obj.has("element") ? obj.get("element").getAsString() : "";
        Identifier damage = Identifier.parse(obj.has("damage_type") ? obj.get("damage_type").getAsString() : "minecraft:magic");
        int color = ReactionEntry.parseColor(obj.has("color") ? obj.get("color").getAsString() : null, 0xFFFFFF);
        double radius = obj.has("splash_radius") ? obj.get("splash_radius").getAsDouble() : 2.5;
        float dmg = obj.has("splash_damage") ? obj.get("splash_damage").getAsFloat() : 1.5F;
        int aura = obj.has("aura_duration") ? obj.get("aura_duration").getAsInt() : 160;
        Identifier reagent = obj.has("craft_reagent") ? Identifier.parse(obj.get("craft_reagent").getAsString()) : null;
        return new AmpouleEntry(id, name, element, damage, color, radius, dmg, aura, reagent);
    }
}
