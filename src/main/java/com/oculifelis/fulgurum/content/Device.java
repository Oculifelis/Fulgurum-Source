package com.oculifelis.fulgurum.content;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;

/** Hooks a {@link DeviceBlock} hands to its block entity. */
public interface Device {
    /** Right-click with {@code stack} (empty for a bare hand). PASS lets the click go on. */
    default InteractionResult use(ItemStack stack, Player player, InteractionHand hand, BlockHitResult hit) {
        return InteractionResult.PASS;
    }

    default boolean ticks() {
        return false;
    }

    /** Runs every server tick when {@link #ticks()} is true. */
    default void serverTick() {}

    /** Comparator output, or -1 for none. */
    default int comparator() {
        return -1;
    }

    /** Called before the block is removed, to drop contents. */
    default void dropContents() {}
}
