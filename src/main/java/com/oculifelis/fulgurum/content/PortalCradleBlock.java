package com.oculifelis.fulgurum.content;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;

/** The placed Portal Cradle: a basalt basket that tempers its shards on a redstone pulse while it touches a portal. */
public class PortalCradleBlock extends DeviceBlock {
    private static final MapCodec<PortalCradleBlock> CODEC = simpleCodec(PortalCradleBlock::new);

    public PortalCradleBlock(Properties props) {
        super(props, PortalCradleBlockEntity::new, Block.box(2, 0, 2, 14, 10, 14));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation,
                                   boolean moved) {
        super.neighborChanged(state, level, pos, block, orientation, moved);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof PortalCradleBlockEntity cradle) {
            cradle.redstone(level.hasNeighborSignal(pos));
        }
    }
}
