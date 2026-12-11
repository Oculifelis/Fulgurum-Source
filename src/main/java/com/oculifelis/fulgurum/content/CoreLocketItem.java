package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.registry.FulgurumItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * Core Locket (week 17). Used with a Tempered Core in the other hand it takes the core; sneak-used with an empty other
 * hand it gives the core back. Worn in the necklace slot it cuts elemental hits (see {@link CoreLockets}).
 */
public class CoreLocketItem extends Item {
    public CoreLocketItem(Properties props) {
        super(props);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return !CoreLockets.core(stack).isEmpty() || super.isFoil(stack);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack locket = player.getItemInHand(hand);
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        ItemStack held = CoreLockets.core(locket);
        if (other.is(FulgurumItems.TEMPERED_CORE.get())) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (!held.isEmpty()) {
                player.sendOverlayMessage(Component.translatable("message.fulgurum.locket_full"));
                return InteractionResult.SUCCESS;
            }
            CoreLockets.setCore(locket, other);
            other.shrink(1);
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.PLAYERS, 0.7F, 1.4F);
            player.sendOverlayMessage(Component.translatable("message.fulgurum.locket_set"));
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown() && other.isEmpty() && !held.isEmpty()) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            CoreLockets.setCore(locket, ItemStack.EMPTY);
            if (!player.getInventory().add(held)) player.drop(held, false);
            player.sendOverlayMessage(Component.translatable("message.fulgurum.locket_taken"));
            return InteractionResult.SUCCESS;
        }
        return super.use(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out,
                                TooltipFlag flag) {
        ItemStack core = CoreLockets.core(stack);
        if (core.isEmpty()) {
            out.accept(Component.translatable("tooltip.fulgurum.locket_empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        out.accept(Component.translatable("tooltip.fulgurum.locket_core", core.getHoverName()).withStyle(ChatFormatting.AQUA));
        out.accept(Component.translatable(WardGates.isEndCore(core) ? "tooltip.fulgurum.locket_end" : "tooltip.fulgurum.locket_nether",
            Math.round(100 * (WardGates.isEndCore(core) ? CoreLockets.endResistance() : CoreLockets.netherResistance())))
            .withStyle(ChatFormatting.DARK_PURPLE));
        out.accept(Component.translatable("tooltip.fulgurum.locket_charges", CoreLockets.charges(core), CoreLockets.maxCharges(core))
            .withStyle(ChatFormatting.DARK_AQUA));
    }
}
