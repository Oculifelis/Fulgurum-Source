package com.oculifelis.fulgurum.client;

import com.oculifelis.fulgurum.world.ReactionAccentBlockEntity;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.state.BlockState;

/** Tints the inlay of reaction lamps and inlaid tiles with the colour of the reaction set into them. */
public record AccentTint(boolean secondary) implements BlockTintSource {
    static final int UNSET = 0xD6E8F5;

    @Override
    public int color(BlockState state) {
        return ARGB.opaque(UNSET);
    }

    @Override
    public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof ReactionAccentBlockEntity accent) {
            return ARGB.opaque(ReactionTint.colorOf(accent.reactionId(), secondary, UNSET));
        }
        return ARGB.opaque(UNSET);
    }
}
