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

/** Spice Rack (week 15): a wall shelf with two rows of three salt jars. The back sits against the wall it faces away from. */
public class SpiceRackBlock extends DeviceBlock {
    public static final IntegerProperty JARS = IntegerProperty.create("jars", 0, SpiceRackBlockEntity.CAPACITY);
    public static final MapCodec<SpiceRackBlock> CODEC = simpleCodec(SpiceRackBlock::new);
    private static final VoxelShape NORTH = Block.box(0, 0, 10, 16, 16, 16);
    private static final VoxelShape SOUTH = Block.box(0, 0, 0, 16, 16, 6);
    private static final VoxelShape EAST = Block.box(0, 0, 0, 6, 16, 16);
    private static final VoxelShape WEST = Block.box(10, 0, 0, 16, 16, 16);

    public SpiceRackBlock(Properties props) {
        super(props, SpiceRackBlockEntity::new, NORTH, true);
        registerDefaultState(defaultBlockState().setValue(JARS, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(JARS);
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
