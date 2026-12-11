package com.oculifelis.fulgurum.content;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** A device block that glows while its Warming Cairn burns. */
public class WarmingCairnBlock extends DeviceBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final MapCodec<WarmingCairnBlock> CODEC = simpleCodec(WarmingCairnBlock::new);

    public WarmingCairnBlock(Properties props) {
        super(props, WarmingCairnBlockEntity::new, Block.box(1, 0, 1, 15, 14, 15));
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT);
    }
}
