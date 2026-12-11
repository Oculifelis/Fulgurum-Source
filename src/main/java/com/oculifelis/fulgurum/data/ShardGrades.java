package com.oculifelis.fulgurum.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One grade table from {@code data/<ns>/fulgurum/shard_grades/*.json}: the purity grades a caught shard can form in,
 * their weights per catch source and the extra weight the pure grade gets during a thunderstorm.
 */
public record ShardGrades(double stormPureBonus, List<Grade> grades) {
    /** One grade: its cairn multiplier, salt yield, shown purity, core stability and weight per source. */
    public record Grade(String id, double cairnDurationMultiplier, int saltYield, int purity, int coreStability,
                        Map<String, Double> baseWeights) {
        public double weight(String source) {
            return Math.max(0.0, baseWeights.getOrDefault(source, 0.0));
        }
    }

    public static ShardGrades fromJson(JsonObject obj) {
        List<Grade> grades = new ArrayList<>();
        if (obj.has("grades") && obj.get("grades").isJsonArray()) {
            for (JsonElement e : obj.getAsJsonArray("grades")) {
                if (!e.isJsonObject()) continue;
                JsonObject g = e.getAsJsonObject();
                Map<String, Double> w = new LinkedHashMap<>();
                if (g.has("base_weights") && g.get("base_weights").isJsonObject()) {
                    for (Map.Entry<String, JsonElement> we : g.getAsJsonObject("base_weights").entrySet()) {
                        w.put(we.getKey(), we.getValue().getAsDouble());
                    }
                }
                grades.add(new Grade(
                    g.get("id").getAsString(),
                    Math.max(0.05, Math.min(8.0, num(g, "cairn_duration_multiplier", 1.0))),
                    Math.max(0, Math.min(64, (int) num(g, "salt_yield", 2))),
                    Math.max(0, Math.min(100, (int) num(g, "purity", 50))),
                    Math.max(0, Math.min(400, (int) num(g, "core_stability", 100))),
                    w));
            }
        }
        return new ShardGrades(Math.max(0.0, num(obj, "storm_pure_bonus", 0.0)), grades);
    }

    public static double num(JsonObject o, String k, double d) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsDouble() : d;
    }
}
