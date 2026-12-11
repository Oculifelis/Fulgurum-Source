package com.oculifelis.fulgurum.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

public record ReactionEntry(
    Identifier reaction,
    String nameKey,
    int primaryColor,
    int secondaryColor,
    double captureChance,
    int basinYield,
    List<String> basinInputs,
    CairnRule cairn,
    SaltRule salt,
    PrismRule prism
) {
    public record CairnRule(
        int radius,
        double damageMultiplier,
        String primeAura,
        List<String> targetCreatures,
        boolean extinguishAllies,
        int linkRange,
        int relayRadius
    ) {
        public static final CairnRule DEFAULT = new CairnRule(8, 1.15, "", List.of(), false, 12, 6);

        public static CairnRule fromJson(JsonObject obj) {
            if (obj == null) return DEFAULT;
            int radius = getInt(obj, "radius", 8);
            double dmg = getDouble(obj, "damage_multiplier", 1.15);
            String prime = getString(obj, "prime_aura", "");
            List<String> creatures = getStringList(obj, "target_creatures");
            boolean extinguish = getBoolean(obj, "extinguish_allies", false);
            int link = Math.max(0, Math.min(24, getInt(obj, "link_range", 12)));
            int relay = Math.max(0, Math.min(16, getInt(obj, "relay_radius", 6)));
            return new CairnRule(Math.max(1, Math.min(32, radius)), dmg, prime, creatures, extinguish, link, relay);
        }
    }

    public record SaltRule(
        String effectId,
        int duration,
        int amplifier,
        String preferredFoodGroup,
        double matchedDurationMultiplier,
        int matchedAmplifierBonus
    ) {
        public static final SaltRule DEFAULT = new SaltRule("minecraft:speed", 200, 0, "fundamentum:grains", 1.5, 1);

        public static SaltRule fromJson(JsonObject obj) {
            if (obj == null) return DEFAULT;
            return new SaltRule(
                getString(obj, "effect", "minecraft:speed"),
                Math.max(20, getInt(obj, "duration", 200)),
                Math.max(0, getInt(obj, "amplifier", 0)),
                getString(obj, "preferred_food_group", "fundamentum:grains"),
                Math.max(1.0, getDouble(obj, "matched_duration_multiplier", 1.5)),
                Math.max(0, getInt(obj, "matched_amplifier_bonus", 1))
            );
        }
    }

    public record PrismRule(
        double damageMultiplier,
        int chainTargets,
        double chainRadius,
        boolean igniteSoulFire,
        boolean healOnTrigger,
        String bonusCreatureType
    ) {
        public static final PrismRule DEFAULT = new PrismRule(1.15, 0, 4.0, false, false, "");

        public static PrismRule fromJson(JsonObject obj) {
            if (obj == null) return DEFAULT;
            return new PrismRule(
                getDouble(obj, "damage_multiplier", 1.15),
                Math.max(0, Math.min(4, getInt(obj, "chain_targets", 0))),
                Math.max(1.0, Math.min(12.0, getDouble(obj, "chain_radius", 4.0))),
                getBoolean(obj, "ignite_soul_fire", false),
                getBoolean(obj, "heal_on_trigger", false),
                getString(obj, "bonus_creature_type", "")
            );
        }
    }

    public static ReactionEntry fromJson(JsonObject obj) {
        String reactionStr = getString(obj, "reaction", "fundamentum:overload");
        Identifier reactionId = Identifier.parse(reactionStr);
        String defaultKey = "item.fulgurum.reaction." + reactionId.getPath();
        return new ReactionEntry(
            reactionId,
            getString(obj, "name", defaultKey),
            parseColor(getString(obj, "primary_color", "#A8B8C8"), 0xA8B8C8),
            parseColor(getString(obj, "secondary_color", "#E6EEF5"), 0xE6EEF5),
            Math.max(0.0, Math.min(1.0, getDouble(obj, "capture_chance", 1.0))),
            Math.max(1, getInt(obj, "basin_yield", 1)),
            getStringList(obj, "basin_inputs"),
            CairnRule.fromJson(obj.has("cairn") && obj.get("cairn").isJsonObject() ? obj.getAsJsonObject("cairn") : null),
            SaltRule.fromJson(obj.has("salt") && obj.get("salt").isJsonObject() ? obj.getAsJsonObject("salt") : null),
            PrismRule.fromJson(obj.has("prism") && obj.get("prism").isJsonObject() ? obj.getAsJsonObject("prism") : null)
        );
    }

    public static int parseColor(String hex, int fallback) {
        if (hex == null || hex.isBlank()) return fallback;
        String clean = hex.trim();
        if (clean.startsWith("#")) clean = clean.substring(1);
        if (clean.startsWith("0x") || clean.startsWith("0X")) clean = clean.substring(2);
        try {
            return (int) (Long.parseLong(clean, 16) & 0xFFFFFF);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static String getString(JsonObject obj, String key, String fallback) {
        return obj.has(key) && obj.get(key).isJsonPrimitive() ? obj.get(key).getAsString() : fallback;
    }

    private static int getInt(JsonObject obj, String key, int fallback) {
        return obj.has(key) && obj.get(key).isJsonPrimitive() ? obj.get(key).getAsInt() : fallback;
    }

    private static double getDouble(JsonObject obj, String key, double fallback) {
        return obj.has(key) && obj.get(key).isJsonPrimitive() ? obj.get(key).getAsDouble() : fallback;
    }

    private static boolean getBoolean(JsonObject obj, String key, boolean fallback) {
        return obj.has(key) && obj.get(key).isJsonPrimitive() ? obj.get(key).getAsBoolean() : fallback;
    }

    private static List<String> getStringList(JsonObject obj, String key) {
        List<String> out = new ArrayList<>();
        if (!obj.has(key)) return out;
        JsonElement el = obj.get(key);
        if (el.isJsonArray()) {
            JsonArray arr = el.getAsJsonArray();
            for (JsonElement e : arr) {
                if (e.isJsonPrimitive()) out.add(e.getAsString());
            }
        } else if (el.isJsonPrimitive()) {
            out.add(el.getAsString());
        }
        return List.copyOf(out);
    }
}
