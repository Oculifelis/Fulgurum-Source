package com.oculifelis.fulgurum.data;

import com.google.gson.JsonObject;

/** One moon bonus from {@code data/<ns>/fulgurum/moon_bonuses/*.json}. {@code moon} "*" means any special moon. */
public record MoonBonus(String moon, double shardYieldMultiplier, double captureChanceBonus, boolean crucibleBonusShard) {
    public static MoonBonus fromJson(JsonObject obj) {
        String moon = obj.has("moon") ? obj.get("moon").getAsString() : "*";
        double mult = obj.has("shard_yield_multiplier") ? obj.get("shard_yield_multiplier").getAsDouble() : 1.0;
        double capture = obj.has("capture_chance_bonus") ? obj.get("capture_chance_bonus").getAsDouble() : 0.0;
        boolean bonus = obj.has("crucible_bonus_shard") && obj.get("crucible_bonus_shard").getAsBoolean();
        return new MoonBonus(moon, mult, capture, bonus);
    }

    public boolean wildcard() {
        return "*".equals(this.moon);
    }
}
