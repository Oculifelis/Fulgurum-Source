package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import com.oculifelis.fulgurum.world.ReactionBasinBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Click a Ground Stake, then a Reaction Basin or another stake, to run one wire between them. */
public class InsulatedWireItem extends Item {
    public InsulatedWireItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        ItemStack stack = ctx.getItemInHand();
        Player player = ctx.getPlayer();
        BlockEntity be = level.getBlockEntity(pos);
        boolean stake = be instanceof GroundStakeBlockEntity;
        boolean basin = be instanceof ReactionBasinBlockEntity;
        if (!stake && !basin) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        GlobalPos anchor = stack.get(FulgurumComponents.WIRE_ANCHOR.get());
        if (anchor == null) {
            if (!stake) {
                tell(player, Component.translatable("message.fulgurum.wire_start_stake"));
                return InteractionResult.FAIL;
            }
            stack.set(FulgurumComponents.WIRE_ANCHOR.get(), GlobalPos.of(level.dimension(), pos.immutable()));
            tell(player, Component.translatable("message.fulgurum.wire_anchored"));
            return InteractionResult.SUCCESS;
        }
        stack.remove(FulgurumComponents.WIRE_ANCHOR.get());
        if (!anchor.dimension().equals(level.dimension())) {
            tell(player, Component.translatable("message.fulgurum.wire_dimension"));
            return InteractionResult.FAIL;
        }
        Component error = connect(level, stack, anchor.pos(), pos, player);
        tell(player, error != null ? error : Component.translatable("message.fulgurum.wire_linked"));
        return error == null ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }

    /**
     * Links the stake at {@code from} to the stake or basin at {@code to}, using one wire from {@code stack}.
     * Returns the reason it failed, or null when the link was made. Nothing is used up on a failure.
     */
    public static Component connect(Level level, ItemStack stack, BlockPos from, BlockPos to, Player player) {
        if (!(level.getBlockEntity(from) instanceof GroundStakeBlockEntity source)) {
            return Component.translatable("message.fulgurum.wire_start_stake");
        }
        BlockEntity target = level.getBlockEntity(to);
        if (!(target instanceof GroundStakeBlockEntity) && !(target instanceof ReactionBasinBlockEntity)) {
            return Component.translatable("message.fulgurum.wire_bad_target");
        }
        if (from.equals(to)) return Component.translatable("message.fulgurum.wire_bad_target");
        double max = Rules.GROUNDING.d("max_wire_length", 12.0);
        if (Math.sqrt(from.distSqr(to)) > max + 1.0E-6) {
            return Component.translatable("message.fulgurum.wire_too_far", (int) max);
        }
        if (source.hasLink(to)) return Component.translatable("message.fulgurum.wire_already");
        if (source.links().size() >= GroundStakeBlockEntity.maxLinks()) {
            return Component.translatable("message.fulgurum.wire_full", GroundStakeBlockEntity.maxLinks());
        }
        if (!source.addLink(to)) return Component.translatable("message.fulgurum.wire_bad_target");
        if (player == null || !player.getAbilities().instabuild) stack.shrink(1);
        return null;
    }

    private static void tell(Player player, Component message) {
        if (player != null) player.sendOverlayMessage(message);
    }
}
