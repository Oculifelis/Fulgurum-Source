package com.oculifelis.fulgurum.world;

import com.fundamentum.api.SoulFire;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A saltstone fire bowl. Flint and steel lights it (light 15), a soul torch soul-lights it (light 10) and a shovel puts it
 * out. A living thing standing on a soul-lit brazier catches soul fire. No ticking.
 */
public class SaltstoneBrazierBlock extends Block {
    public static final MapCodec<SaltstoneBrazierBlock> CODEC = simpleCodec(SaltstoneBrazierBlock::new);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final BooleanProperty SOUL = BooleanProperty.create("soul");
    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 10.0, 15.0);

    public SaltstoneBrazierBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(LIT, false).setValue(SOUL, false));
    }

    /** Light level for the block properties: 15 lit, 10 soul-lit, 0 out. */
    public static int lightLevel(BlockState state) {
        if (!state.getValue(LIT)) return 0;
        return state.getValue(SOUL) ? 10 : 15;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT, SOUL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        boolean lit = state.getValue(LIT);
        if (!lit && stack.is(Items.FLINT_AND_STEEL)) {
            if (!level.isClientSide()) {
                level.setBlock(pos, state.setValue(LIT, true).setValue(SOUL, false), 11);
                level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
                stack.hurtAndBreak(1, player, hand.asEquipmentSlot());
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(Items.SOUL_TORCH) && !(lit && state.getValue(SOUL))) {
            if (!level.isClientSide()) {
                level.setBlock(pos, state.setValue(LIT, true).setValue(SOUL, true), 11);
                level.playSound(null, pos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 0.8F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        if (lit && stack.getItem() instanceof ShovelItem) {
            if (!level.isClientSide()) {
                level.setBlock(pos, state.setValue(LIT, false).setValue(SOUL, false), 11);
                level.playSound(null, pos, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS, 0.8F, 1.0F);
                stack.hurtAndBreak(1, player, hand.asEquipmentSlot());
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide() && state.getValue(LIT) && state.getValue(SOUL)
            && entity instanceof LivingEntity living && !living.isSteppingCarefully()) {
            SoulFire.ignite(living, 60);
        }
        super.stepOn(level, pos, state, entity);
    }
}
