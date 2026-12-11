package com.oculifelis.fulgurum.content;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** A lodestone-like pedestal that pulls a dropped Portal Cradle in and docks it, so hoppers can take the cores. */
public class CradleAnchorBlock extends DeviceBlock {
    public static final BooleanProperty DOCKED = BooleanProperty.create("docked");
    private static final MapCodec<CradleAnchorBlock> CODEC = simpleCodec(CradleAnchorBlock::new);

    public CradleAnchorBlock(Properties props) {
        super(props, CradleAnchorBlockEntity::new, null);
        registerDefaultState(defaultBlockState().setValue(DOCKED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(DOCKED);
    }
}
