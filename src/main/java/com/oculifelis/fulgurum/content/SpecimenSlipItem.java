package com.oculifelis.fulgurum.content;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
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
 * Specimen Slip (week 13). Blank slips are plain paper for the Fieldbook Press. A stamped slip, used by a player with a
 * Reaction Fieldbook anywhere in their inventory, records every reaction on it that the player lacks.
 */
public class SpecimenSlipItem extends Item {
    public SpecimenSlipItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack slip = player.getItemInHand(hand);
        SlipRecord rec = SpecimenSlips.record(slip);
        if (rec == null) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!SpecimenSlips.hasFieldbook(player)) {
            player.sendOverlayMessage(Component.translatable("message.fulgurum.slip_needs_fieldbook"));
            return InteractionResult.FAIL;
        }
        int learned = SpecimenSlips.study((ServerPlayer) player, rec.reactions());
        SpecimenSlips.report(player, learned);
        if (learned > 0 && SpecimenSlips.consumeOnStudy() && !player.getAbilities().instabuild) slip.shrink(1);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out,
                                TooltipFlag flag) {
        SlipRecord rec = SpecimenSlips.record(stack);
        if (rec == null) {
            out.accept(Component.translatable("tooltip.fulgurum.slip_blank").withStyle(ChatFormatting.GRAY));
            return;
        }
        if (!rec.author().isEmpty()) {
            out.accept(Component.translatable("tooltip.fulgurum.slip_author", rec.author()).withStyle(ChatFormatting.GRAY));
        }
        for (Identifier r : rec.reactions()) {
            out.accept(Component.literal("- ").append(SpecimenSlips.name(r)).withStyle(ChatFormatting.AQUA));
        }
    }
}
