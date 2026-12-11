package com.oculifelis.fulgurum.data;

import com.google.gson.JsonObject;

/** One lightning strike rule from {@code data/<ns>/fulgurum/strikes/*.json}. */
public record StrikeRule(
    String ground,
    String replaceable,
    String veinBlock,
    int minDepth,
    int maxDepth,
    int spireRadius,
    String reaction,
    int basinRadius,
    String basinElement
) {
    public static StrikeRule fromJson(JsonObject obj) {
        int min = Math.max(1, str(obj, "min_depth", 3));
        int max = Math.max(min, str(obj, "max_depth", 5));
        return new StrikeRule(
            text(obj, "ground", "fulgurum:strike_ground"),
            text(obj, "replaceable", "fulgurum:strike_replaceable"),
            text(obj, "vein_block", "fulgurum:fulgurite_block"),
            min,
            Math.min(16, max),
            Math.max(1, Math.min(32, str(obj, "spire_radius", 12))),
            text(obj, "reaction", "fundamentum:electrocute"),
            Math.max(0, Math.min(16, str(obj, "basin_radius", 6))),
            text(obj, "basin_element", "#fundamentum:element/electric")
        );
    }

    private static String text(JsonObject o, String k, String d) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : d;
    }

    private static int str(JsonObject o, String k, int d) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsInt() : d;
    }
}
