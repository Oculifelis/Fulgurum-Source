package com.oculifelis.fulgurum;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.oculifelis.fulgurum.data.ReactionEntry;
import com.oculifelis.fulgurum.world.ChunkBlockIndex;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FulgurumUnitTest {
    @Test
    void parsesReactionColorAndRules() {
        JsonObject json = JsonParser.parseString("""
            {
              "reaction": "fundamentum:overload",
              "primary_color": "#FF6A2B",
              "secondary_color": "#FFE066",
              "capture_chance": 0.75,
              "basin_yield": 2,
              "basin_inputs": ["#fundamentum:element/fire", "#fundamentum:element/electric"],
              "cairn": { "radius": 10, "damage_multiplier": 1.25 },
              "salt": { "effect": "minecraft:speed", "duration": 240, "preferred_food_group": "fundamentum:proteins" },
              "prism": { "damage_multiplier": 1.2, "chain_targets": 2 }
            }
            """).getAsJsonObject();

        ReactionEntry entry = ReactionEntry.fromJson(json);
        assertEquals(Identifier.parse("fundamentum:overload"), entry.reaction());
        assertEquals(0xFF6A2B, entry.primaryColor());
        assertEquals(0xFFE066, entry.secondaryColor());
        assertEquals(0.75, entry.captureChance(), 1e-6);
        assertEquals(2, entry.basinYield());
        assertEquals(10, entry.cairn().radius());
        assertEquals(240, entry.salt().duration());
        assertEquals(2, entry.prism().chainTargets());
    }

    @Test
    void chunkIndexFindsOnlyBlocksInsideRadius() {
        // A plain key: Level.OVERWORLD would initialise Level, which needs the game loader.
        ResourceKey<Level> overworld = ResourceKey.create(Registries.DIMENSION, Identifier.withDefaultNamespace("overworld"));
        ChunkBlockIndex index = new ChunkBlockIndex();
        BlockPos near = new BlockPos(3, 64, 4);
        BlockPos far = new BlockPos(50, 64, 50);
        index.add(overworld, near);
        index.add(overworld, far);

        List<BlockPos> found = index.findWithin(overworld, new BlockPos(0, 64, 0), 10);
        assertEquals(1, found.size());
        assertTrue(found.contains(near));
        assertFalse(found.contains(far));

        index.remove(overworld, near);
        assertTrue(index.findWithin(overworld, new BlockPos(0, 64, 0), 10).isEmpty());
    }

    @Test
    void allShippedReactionDataFilesParseCleanly() throws Exception {
        Path dir = Path.of("src/main/resources/data/fulgurum/fulgurum/reactions");
        assertTrue(Files.isDirectory(dir), "Expected reactions datapack folder");
        try (Stream<Path> files = Files.list(dir)) {
            List<Path> jsonFiles = files.filter(p -> p.toString().endsWith(".json")).toList();
            assertEquals(11, jsonFiles.size(), "Expected all 11 default Fundamentum reactions");
            for (Path p : jsonFiles) {
                JsonObject obj = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
                ReactionEntry entry = ReactionEntry.fromJson(obj);
                assertFalse(entry.basinInputs().isEmpty(), "Missing basin_inputs in " + p.getFileName());
            }
        }
    }
}
