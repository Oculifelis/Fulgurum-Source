package com.oculifelis.fulgurum.content;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;

/** Breather Siphon (week 16): a copper finial with an amethyst tip that caps a Catcher Spire or its top Spire Conduit. */
public class BreatherSiphonBlock extends DeviceBlock {
    private static final MapCodec<BreatherSiphonBlock> CODEC = simpleCodec(BreatherSiphonBlock::new);

    public BreatherSiphonBlock(Properties props) {
        super(props, BreatherSiphonBlockEntity::new, net.minecraft.world.phys.shapes.Shapes.or(Block.box(5, 0, 5, 11, 3, 11),
            Block.box(6, 3, 6, 10, 11, 10), Block.box(7, 11, 7, 9, 15, 9)));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation,
                                   boolean moved) {
        super.neighborChanged(state, level, pos, block, orientation, moved);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof BreatherSiphonBlockEntity siphon) {
            siphon.redstone(level.hasNeighborSignal(pos));
        }
    }
}
