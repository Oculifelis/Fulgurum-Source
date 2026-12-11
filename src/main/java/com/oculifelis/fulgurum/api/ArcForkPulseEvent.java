package com.oculifelis.fulgurum.api;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.Event;

/**
 * Posted on the NeoForge event bus when a bell-tuned Fulgurite Rod catches a matching reaction and sends out its
 * Discord pulse. Other mods can listen for it with no compile dependency on anything else here.
 */
public class ArcForkPulseEvent extends Event {
    private final ServerPlayer player;
    private final Vec3 pos;
    private final Identifier element;
    private final int affected;

    public ArcForkPulseEvent(ServerPlayer player, Vec3 pos, Identifier element, int affected) {
        this.player = player;
        this.pos = pos;
        this.element = element;
        this.affected = affected;
    }

    public ServerPlayer getPlayer() {
        return player;
    }

    public Vec3 getPos() {
        return pos;
    }

    /** The Fundamentum element id the rod was tuned to. */
    public Identifier getElement() {
        return element;
    }

    /** How many hostile mobs took the Discord effect. */
    public int getAffected() {
        return affected;
    }
}
