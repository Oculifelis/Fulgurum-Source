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
            if (com.oculifelis.fulgurum.api.ShardGradeHelper.hasGrade(stack)) {
                String g = com.oculifelis.fulgurum.api.ShardGradeHelper.getGrade(stack);
                ChatFormatting col = switch (g) {
                    case "pure" -> ChatFormatting.AQUA;
                    case "clouded" -> ChatFormatting.GRAY;
                    default -> ChatFormatting.WHITE;
                };
                out.accept(Component.translatable("tooltip.fulgurum.grade", Component.translatable("grade.fulgurum." + g)).withStyle(col));
                if (stack.is(FulgurumItems.TEMPERED_CORE.get())) {
                    out.accept(Component.translatable("tooltip.fulgurum.core_stability",
                        com.oculifelis.fulgurum.api.ShardGradeHelper.coreStability(g)).withStyle(ChatFormatting.DARK_AQUA));
                }
            }
            if (Boolean.TRUE.equals(stack.get(FulgurumComponents.TEMPERED.get()))) {
                out.accept(Component.translatable("tooltip.fulgurum.tempered").withStyle(ChatFormatting.GOLD));
            }
            net.minecraft.resources.Identifier in = stack.get(FulgurumComponents.CRADLE_TEMPERED_IN.get());
            if (in != null && stack.is(FulgurumItems.TEMPERED_CORE.get())) {
                String key = in.getPath().equals("the_end") ? "tooltip.fulgurum.tempered_end"
                    : in.getPath().equals("the_nether") ? "tooltip.fulgurum.tempered_nether" : null;
                if (key != null) out.accept(Component.translatable(key).withStyle(ChatFormatting.DARK_PURPLE));
            }
            Identifier phase = stack.get(FulgurumComponents.PHASE_TUNED.get());
            if (phase != null) {
                out.accept(Component.translatable("tooltip.fulgurum.phase_tuned",
                    com.oculifelis.fulgurum.content.PhaseSteeping.phaseName(phase),
                    com.oculifelis.fulgurum.content.PhaseSteeping.radiusBonus(phase, true)).withStyle(ChatFormatting.DARK_AQUA));
            }
            Integer charges = stack.get(FulgurumComponents.GATE_CHARGES.get());
            if (charges != null) {
                out.accept(Component.translatable("tooltip.fulgurum.gate_charges", charges).withStyle(ChatFormatting.GRAY));
            }
        }
    }
}
