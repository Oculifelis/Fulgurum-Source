package com.oculifelis.fulgurum.registry;

import com.oculifelis.fulgurum.data.ReactionEntry;
import com.oculifelis.fulgurum.data.FulgurumTables;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

public class ReactionPrismItem extends Item {
    public ReactionPrismItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack prism = player.getItemInHand(hand);
        InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack other = player.getItemInHand(otherHand);
        if (other.is(FulgurumItems.REACTION_SHARD.get()) || other.is(FulgurumItems.TEMPERED_CORE.get())) {
            Identifier id = other.get(FulgurumComponents.REACTION_ID.get());
            if (id != null) {
                if (!level.isClientSide()) {
                    prism.set(FulgurumComponents.REACTION_ID.get(), id);
                    prism.set(FulgurumComponents.TEMPERED.get(), other.is(FulgurumItems.TEMPERED_CORE.get()));
                    other.consume(1, player);
                    player.sendOverlayMessage(Component.translatable("message.fulgurum.prism_attuned", id.getPath()));
                }
                return InteractionResult.SUCCESS;
            }
        }
        return super.use(level, player, hand);
    }

    @Override
    public void appendHoverText(
        ItemStack stack,
        TooltipContext context,
        TooltipDisplay display,
        Consumer<Component> out,
        TooltipFlag flag
    ) {
        Identifier id = stack.get(FulgurumComponents.REACTION_ID.get());
        if (id == null) {
            out.accept(Component.translatable("tooltip.fulgurum.prism_empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        ReactionEntry entry = FulgurumTables.reaction(id);
        Component reactionName = entry != null ? Component.translatable(entry.nameKey()) : Component.literal(id.getPath());
        out.accept(Component.translatable("tooltip.fulgurum.prism_socketed", reactionName).withStyle(ChatFormatting.AQUA));
        if (Boolean.TRUE.equals(stack.get(FulgurumComponents.TEMPERED.get()))) {
            out.accept(Component.translatable("tooltip.fulgurum.tempered").withStyle(ChatFormatting.GOLD));
        }
    }
}
