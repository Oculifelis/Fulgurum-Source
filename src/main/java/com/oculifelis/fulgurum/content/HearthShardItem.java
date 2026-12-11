package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.api.ShardGradeHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/** A fire shard that keeps its grade. Fuel for the Warming Cairn. */
public class HearthShardItem extends Item {
    public HearthShardItem(Properties props) {
        super(props);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out,
                                TooltipFlag flag) {
        String g = ShardGradeHelper.getGrade(stack);
        ChatFormatting col = switch (g) {
            case ShardGradeHelper.PURE -> ChatFormatting.AQUA;
            case ShardGradeHelper.CLOUDED -> ChatFormatting.GRAY;
            default -> ChatFormatting.WHITE;
        };
        out.accept(Component.translatable("tooltip.fulgurum.grade", Component.translatable("grade.fulgurum." + g)).withStyle(col));
        int secs = Warming.burnFor(stack) / 20;
        out.accept(Component.translatable("tooltip.fulgurum.hearth_burn", secs / 60).withStyle(ChatFormatting.GOLD));
    }
}
