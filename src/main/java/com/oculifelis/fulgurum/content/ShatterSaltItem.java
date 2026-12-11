package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.data.AmpouleEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** Shatter Salt as an item (week 21): named for the element it carries. Placing it keeps the reaction in the strip. */
public class ShatterSaltItem extends BlockItem {
    public ShatterSaltItem(Block block, Properties props) {
        super(block, props);
    }

    @Override
    public Component getName(ItemStack stack) {
        AmpouleEntry entry = ShatterSalts.element(stack);
        if (entry == null) return super.getName(stack);
        return Component.translatable("item.fulgurum.shatter_salt.named", Component.translatable(entry.nameKey()))
            .withColor(entry.color());
    }
}
