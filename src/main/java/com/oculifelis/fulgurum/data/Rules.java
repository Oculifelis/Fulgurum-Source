package com.oculifelis.fulgurum.data;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.oculifelis.fulgurum.Fulgurum;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * A rule table read from {@code data/<ns>/fulgurum/<name>/*.json}. Every file's top-level fields are merged in id order,
 * so a pack can override one field by shipping a file that sorts after the built-in one. Missing fields use the defaults
 * given in code.
 */
public final class Rules {
    // Week 02
    public static final Rules GROUNDING = new Rules("grounding");
    // Week 03
    public static final Rules WARMING = new Rules("warming");
    // Week 04
    public static final Rules MORTAR = new Rules("mortar");
    // Week 05
    public static final Rules SPIRE_EXTENSIONS = new Rules("spire_extensions");
    // Week 06
    public static final Rules CAIRN_LENSES = new Rules("cairn_lenses");
    // Week 07
    public static final Rules AMPOULE_RULES = new Rules("ampoule_rules");
    // Week 08
    public static final Rules PORTAL_CRADLE = new Rules("portal_cradle");
    // Week 09
    public static final Rules MONOCLE_DISPLAY = new Rules("monocle_display");
    // Week 10
    public static final Rules WARD_BLOCKING = new Rules("ward_blocking");
    public static final Rules GLAZE_COATING = new Rules("glaze_coating");
    // Week 11
    public static final Rules WARD_GATES = new Rules("ward_gates");
    // Week 12
    public static final Rules ROD_TUNING = new Rules("rod_tuning");
    // Week 13
    public static final Rules FIELDBOOK_PRESS = new Rules("fieldbook_press");
    // Week 14
    public static final Rules PHASE_STEEPING = new Rules("phase_steeping");
    // Week 15
    public static final Rules SALT_MILL = new Rules("salt_mill");
    // Week 16
    public static final Rules BREATHER_SIPHON = new Rules("breather_siphon");
    // Week 17
    public static final Rules CORE_LOCKET = new Rules("core_locket");
    // Week 18
    public static final Rules CONDUCTIVE_TILES = new Rules("conductive_tiles");
    // Week 19
    public static final Rules REACTION_SIGNALS = new Rules("reaction_signals");
    // Week 20
    public static final Rules ARC_COMPASS = new Rules("arc_compass");
    // Week 21
    public static final Rules SHATTER_SALTS = new Rules("shatter_salts");
    // Week 22
    public static final Rules CHIME_RESONATOR = new Rules("chime_resonator");
    // Week 23
    public static final Rules LIGHTNING_CATCHER = new Rules("lightning_catcher");
    // Week 24
    public static final Rules CORE_STABILIZER = new Rules("core_stabilizer");

    // Week 25
    public static final Rules ASSAYERS_KIT = new Rules("assayers_kit");
    // Week 26
    public static final Rules TRIAD_CORE = new Rules("triad_core");

    private final DataTable<JsonObject> table;
    private JsonObject merged;

    private Rules(String name) {
        this.table = DataTables.register(Fulgurum.id(name), "fulgurum/" + name, o -> o)
            .merge(DataTable.Merge.DEEP)
            .synced()
            .onLoad(t -> merged = null);
    }

    /** Loads this class so every table above is registered before data loads. */
    public static void init() {}

    public JsonObject obj() {
        JsonObject m = merged;
        if (m == null) {
            m = new JsonObject();
            Map<Identifier, JsonObject> sorted = new TreeMap<>(table.entries());
            for (JsonObject o : sorted.values()) {
                for (Map.Entry<String, JsonElement> e : o.entrySet()) m.add(e.getKey(), e.getValue());
            }
            merged = m;
        }
        return m;
    }

    /** Every file in this table, for list-style tables where each file is one entry. */
    public Map<Identifier, JsonObject> entries() {
        return new TreeMap<>(table.entries());
    }

    public double d(String key, double def) {
        JsonElement e = obj().get(key);
        return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber() ? e.getAsDouble() : def;
    }

    public int i(String key, int def) {
        return (int) Math.round(d(key, def));
    }

    public boolean b(String key, boolean def) {
        JsonElement e = obj().get(key);
        return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean() ? e.getAsBoolean() : def;
    }

    public String s(String key, String def) {
        JsonElement e = obj().get(key);
        return e != null && e.isJsonPrimitive() ? e.getAsString() : def;
    }

    public List<String> list(String key) {
        List<String> out = new ArrayList<>();
        JsonElement e = obj().get(key);
        if (e instanceof JsonArray arr) {
            for (JsonElement x : arr) if (x.isJsonPrimitive()) out.add(x.getAsString());
        } else if (e != null && e.isJsonPrimitive()) {
            out.add(e.getAsString());
        }
        return out;
    }

    public static double d(JsonObject o, String key, double def) {
        JsonElement e = o.get(key);
        return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber() ? e.getAsDouble() : def;
    }

    public static String s(JsonObject o, String key, String def) {
        JsonElement e = o.get(key);
        return e != null && e.isJsonPrimitive() ? e.getAsString() : def;
    }
}
