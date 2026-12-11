package com.oculifelis.fulgurum.content;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * Arc Compass (week 20). Use cycles the mode; sneak-use shows the distance to the current target. Held in either hand,
 * it refreshes its target on the server (see {@link ArcCompass}).
 */
public class ArcCompassItem extends Item {
    public ArcCompassItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        ServerLevel sl = (ServerLevel) level;
        if (player.isShiftKeyDown()) {
            var target = ArcCompass.resolve(sl, player.position(), ArcCompass.mode(stack), player);
            if (target.isPresent()) {
                int d = (int) Math.round(target.get().distanceTo(player.position()));
                player.sendOverlayMessage(Component.translatable("message.fulgurum.compass_distance", d));
            } else if (ArcCompass.mode(stack) == ArcCompass.STORM && sl.isThundering()) {
                player.sendOverlayMessage(Component.translatable("message.fulgurum.compass_storm_overhead"));
            } else {
                player.sendOverlayMessage(Component.translatable("message.fulgurum.compass_none"));
            }
            return InteractionResult.SUCCESS;
        }
        int mode = ArcCompass.cycle(stack);
        stack.remove(DataComponents.LODESTONE_TRACKER);
        player.sendOverlayMessage(Component.translatable("message.fulgurum.compass_mode",
            Component.translatable("compass_mode.fulgurum." + ArcCompass.MODES[mode])));
        level.playSound(null, player.blockPosition(), SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 0.5F, 1.6F);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        if (!(entity instanceof Player player)) return;
        if (slot != EquipmentSlot.MAINHAND && slot != EquipmentSlot.OFFHAND) return;
        ArcCompass.tick(stack, level, player);
        if (ArcCompass.mode(stack) == ArcCompass.STORM && level.isThundering()
            && !stack.has(DataComponents.LODESTONE_TRACKER) && level.getRandom().nextInt(20) == 0) {
            Vec3 p = player.position();
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y + 1.2, p.z, 3, 0.25, 0.2, 0.25, 0.0);
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out,
                                TooltipFlag flag) {
        out.accept(Component.translatable("tooltip.fulgurum.compass_mode",
            Component.translatable("compass_mode.fulgurum." + ArcCompass.MODES[ArcCompass.mode(stack)]))
            .withStyle(ChatFormatting.GRAY));
    }
}
