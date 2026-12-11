package com.oculifelis.fulgurum.content;

import com.fundamentum.damage.Elements;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/** The Fulgurite Rod. Catches reactions by hand; an Arc Fork can tune it to one element (week 12). */
public class FulguriteRodItem extends Item {
    public FulguriteRodItem(Properties props) {
        super(props);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(FulgurumComponents.ARC_TUNE.get()) || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out,
                                TooltipFlag flag) {
        ArcTune tune = stack.get(FulgurumComponents.ARC_TUNE.get());
        if (tune == null) return;
        out.accept(Component.translatable("tooltip.fulgurum.rod_tuned", elementName(tune),
            tune.charges(), RodTuning.chargesPerTune()).withStyle(ChatFormatting.AQUA));
        if (tune.resonance()) out.accept(Component.translatable("tooltip.fulgurum.rod_resonance").withStyle(ChatFormatting.GOLD));
    }

    static Component elementName(ArcTune tune) {
        Elements.Element e = Elements.get(tune.element());
        return e != null ? e.displayName() : Component.literal(tune.element().toString());
    }
}
