package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.function.Consumer;

/** The Portal Cradle as an item: fireproof, one per stack, and slow to despawn when dropped. */
public class PortalCradleItem extends BlockItem {
    public PortalCradleItem(Block block, Properties props) {
        super(block, props);
    }

    @Override
    public int getEntityLifespan(ItemStack stack, Level level) {
        return Math.max(6000, Rules.PORTAL_CRADLE.i("cradle_item_lifespan_ticks", 36000));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out,
                                TooltipFlag flag) {
        PortalCradles.describe(PortalCradles.contents(stack), stack.get(FulgurumComponents.CRADLE_TEMPERED_IN.get()),
            c -> out.accept(c.copy().withStyle(ChatFormatting.GRAY)));
    }
}
