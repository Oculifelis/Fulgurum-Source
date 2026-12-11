package com.oculifelis.fulgurum.content;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;

/** The Basalt Mortar: a device block that passes redstone edges to its block entity. */
public class BasaltMortarBlock extends DeviceBlock {
    private static final MapCodec<BasaltMortarBlock> CODEC = simpleCodec(BasaltMortarBlock::new);

    public BasaltMortarBlock(Properties props) {
        super(props, BasaltMortarBlockEntity::new, Block.box(2, 0, 2, 14, 7, 14));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation,
                                   boolean moved) {
        super.neighborChanged(state, level, pos, block, orientation, moved);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof BasaltMortarBlockEntity mortar) {
            mortar.redstone(level.hasNeighborSignal(pos));
        }
    }
}
