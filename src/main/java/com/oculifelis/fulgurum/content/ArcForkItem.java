package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.registry.FulgurumComponents;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * Arc Fork (week 12). Used with a reaction item in the other hand it takes one element of that reaction; used again
 * with the same reaction it steps to the next element. Used on a Warding Cairn or a Reaction Basin it reads the
 * reaction there. With an element-tuned Campanile bell in the other hand it takes the bell's element and resonance.
 * With a Fulgurite Rod in the other hand it tunes the rod. Sneak-use with an empty other hand clears the fork.
 */
public class ArcForkItem extends Item {
    public ArcForkItem(Properties props) {
        super(props);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(FulgurumComponents.ARC_TUNE.get()) || super.isFoil(stack);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack fork = player.getItemInHand(hand);
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (player.isShiftKeyDown() && other.isEmpty()) {
            if (!level.isClientSide() && fork.has(FulgurumComponents.ARC_TUNE.get())) {
                fork.remove(FulgurumComponents.ARC_TUNE.get());
                player.sendOverlayMessage(Component.translatable("message.fulgurum.fork_cleared"));
            }
            return InteractionResult.SUCCESS;
        }
        if (other.is(FulgurumItems.FULGURITE_ROD.get())) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (RodTuning.tuneRod(fork, other)) {
                spark(level, player);
                player.sendOverlayMessage(Component.translatable("message.fulgurum.rod_tuned",
                    FulguriteRodItem.elementName(other.get(FulgurumComponents.ARC_TUNE.get())), RodTuning.chargesPerTune()));
            } else {
                player.sendOverlayMessage(Component.translatable("message.fulgurum.fork_blank"));
            }
            return InteractionResult.SUCCESS;
        }
        if (level.isClientSide()) return other.isEmpty() ? InteractionResult.PASS : InteractionResult.SUCCESS;
        Identifier bell = RodTuning.bellElement(other, level.getServer());
        if (bell != null) {
            fork.set(FulgurumComponents.ARC_TUNE.get(), new ArcTune(bell, 0, true));
            show(fork, player, level);
            return InteractionResult.SUCCESS;
        }
        Identifier reaction = FulgurumItems.reactionId(other);
        if (reaction != null && tuneFromReaction(fork, reaction)) {
            show(fork, player, level);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    /** Takes the next element of a reaction onto the fork. False when the reaction has no element. */
    public static boolean tuneFromReaction(ItemStack fork, @Nullable Identifier reaction) {
        Identifier element = RodTuning.nextElement(fork.get(FulgurumComponents.ARC_TUNE.get()), reaction);
        if (element == null) return false;
        fork.set(FulgurumComponents.ARC_TUNE.get(), new ArcTune(element, 0, false));
        return true;
    }

    /** A block use on a device carrying a reaction: a Warding Cairn's crystal or a Reaction Basin's held item. */
    public static boolean useOnReaction(Level level, Player player, ItemStack fork, @Nullable Identifier reaction) {
        if (reaction == null) return false;
        if (level.isClientSide()) return true;
        if (tuneFromReaction(fork, reaction)) show(fork, player, level);
        return true;
    }

    private static void show(ItemStack fork, Player player, Level level) {
        ArcTune tune = fork.get(FulgurumComponents.ARC_TUNE.get());
        if (tune == null) return;
        spark(level, player);
        player.sendOverlayMessage(Component.translatable("message.fulgurum.fork_tuned", FulguriteRodItem.elementName(tune)));
    }

    private static void spark(Level level, Player player) {
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.2, player.getZ(), 10, 0.3, 0.3, 0.3, 0.05);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out,
                                TooltipFlag flag) {
        ArcTune tune = stack.get(FulgurumComponents.ARC_TUNE.get());
        if (tune == null) {
            out.accept(Component.translatable("tooltip.fulgurum.fork_blank").withStyle(ChatFormatting.GRAY));
            return;
        }
        out.accept(Component.translatable("tooltip.fulgurum.fork_tuned", FulguriteRodItem.elementName(tune)).withStyle(ChatFormatting.AQUA));
        if (tune.resonance()) out.accept(Component.translatable("tooltip.fulgurum.rod_resonance").withStyle(ChatFormatting.GOLD));
    }
}
