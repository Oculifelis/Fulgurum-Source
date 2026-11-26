package com.oculifelis.fulgurum.registry;

import com.oculifelis.fulgurum.data.ReactionEntry;
import com.oculifelis.fulgurum.data.FulgurumTables;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

public class ReactionCrystalItem extends Item {
    private final String suffixKey;

    public ReactionCrystalItem(Properties props, String suffixKey) {
        super(props);
        this.suffixKey = suffixKey;
    }

    @Override
    public Component getName(ItemStack stack) {
        Identifier id = stack.get(FulgurumComponents.REACTION_ID.get());
        if (id == null) {
            return super.getName(stack);
        }
        ReactionEntry entry = FulgurumTables.reaction(id);
        Component reactionName = entry != null
            ? Component.translatable(entry.nameKey())
            : Component.literal(id.getPath());
        Component full = Component.translatable(suffixKey, reactionName);
        if (entry != null) {
            return full.copy().withColor(entry.primaryColor());
        }
        return full;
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
            out.accept(Component.translatable("tooltip.fulgurum.unattuned").withStyle(ChatFormatting.GRAY));
            return;
        }
        ReactionEntry entry = FulgurumTables.reaction(id);
        if (entry != null) {
            out.accept(Component.translatable("tooltip.fulgurum.reaction_source", id.toString()).withStyle(ChatFormatting.DARK_GRAY));
            if (Boolean.TRUE.equals(stack.get(FulgurumComponents.TEMPERED.get()))) {
                out.accept(Component.translatable("tooltip.fulgurum.tempered").withStyle(ChatFormatting.GOLD));
            }
        }
    }
}
