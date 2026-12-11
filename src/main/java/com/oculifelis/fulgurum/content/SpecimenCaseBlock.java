package com.oculifelis.fulgurum.content;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Specimen Case (week 13): a thin wall frame that shows up to four slips. The back sits against the block it faces away from. */
public class SpecimenCaseBlock extends DeviceBlock {
    public static final IntegerProperty SLIPS = IntegerProperty.create("slips", 0, 4);
    public static final MapCodec<SpecimenCaseBlock> CODEC = simpleCodec(SpecimenCaseBlock::new);
    private static final VoxelShape NORTH = Block.box(1, 1, 14, 15, 15, 16);
    private static final VoxelShape SOUTH = Block.box(1, 1, 0, 15, 15, 2);
    private static final VoxelShape EAST = Block.box(0, 1, 1, 2, 15, 15);
    private static final VoxelShape WEST = Block.box(14, 1, 1, 16, 15, 15);

    public SpecimenCaseBlock(Properties props) {
        super(props, SpecimenCaseBlockEntity::new, NORTH, true);
        registerDefaultState(defaultBlockState().setValue(SLIPS, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SLIPS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case EAST -> EAST;
            case WEST -> WEST;
            default -> NORTH;
        };
    }
}
