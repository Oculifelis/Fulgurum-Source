package com.oculifelis.fulgurum.api;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.Event;
import org.jetbrains.annotations.Nullable;

/**
 * Posted on the NeoForge event bus when a Portal Cradle tempers its shards, thrown through a portal or pulsed beside
 * one. Other mods can listen for it with no compile dependency on anything else here.
 */
public class CradleTemperedEvent extends Event {
    private final ServerLevel level;
    private final Vec3 pos;
    private final ResourceKey<Level> dimension;
    private final int cores;
    private final @Nullable Entity thrower;

    public CradleTemperedEvent(ServerLevel level, Vec3 pos, ResourceKey<Level> dimension, int cores, @Nullable Entity thrower) {
        this.level = level;
        this.pos = pos;
        this.dimension = dimension;
        this.cores = cores;
        this.thrower = thrower;
    }

    public ServerLevel getLevel() {
        return level;
    }

    public Vec3 getPos() {
        return pos;
    }

    /** The dimension the shards were tempered for. */
    public ResourceKey<Level> getDimension() {
        return dimension;
    }

    /** How many Tempered Cores this pass made. */
    public int getCores() {
        return cores;
    }

    /** The player or entity that threw the cradle, or null for a redstone pulse. */
    public @Nullable Entity getThrower() {
        return thrower;
    }
}
