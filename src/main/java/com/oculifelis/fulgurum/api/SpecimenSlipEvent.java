package com.oculifelis.fulgurum.api;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;

import java.util.List;

/**
 * Posted on the NeoForge event bus when a Fieldbook Press stamps a Specimen Slip or a player studies one. Other mods
 * can listen with no compile dependency on anything else here.
 */
public abstract class SpecimenSlipEvent extends Event {
    private final ServerPlayer player;
    private final List<Identifier> reactions;

    protected SpecimenSlipEvent(ServerPlayer player, List<Identifier> reactions) {
        this.player = player;
        this.reactions = reactions;
    }

    public ServerPlayer getPlayer() {
        return player;
    }

    /** The reaction ids on the slip. */
    public List<Identifier> getReactions() {
        return reactions;
    }

    /** A slip came off the press. The stack can still be changed by listeners. */
    public static class Stamped extends SpecimenSlipEvent {
        private final ItemStack slip;

        public Stamped(ServerPlayer player, List<Identifier> reactions, ItemStack slip) {
            super(player, reactions);
            this.slip = slip;
        }

        public ItemStack getSlip() {
            return slip;
        }
    }

    /** A player read one or more slips. */
    public static class Studied extends SpecimenSlipEvent {
        private final int learned;

        public Studied(ServerPlayer player, List<Identifier> reactions, int learned) {
            super(player, reactions);
            this.learned = learned;
        }

        /** How many reactions were new to the player. */
        public int getLearned() {
            return learned;
        }
    }
}
