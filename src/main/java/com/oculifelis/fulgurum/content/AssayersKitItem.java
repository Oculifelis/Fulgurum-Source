package com.oculifelis.fulgurum.content;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** Assayer's Kit (week 25): use opens its slots, sneak-use opens a seated fieldbook, right-click in a slot toggles collecting. */
public class AssayersKitItem extends Item {
    public AssayersKitItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack kit = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (AssayersKits.seatedFieldbook(kit).isEmpty()) {
                if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable("message.fulgurum.kit_no_fieldbook"));
            } else if (level.isClientSide()) {
                AssayersKits.openSeatedFieldbook(kit);
            }
            return InteractionResult.SUCCESS;
        }
        if (!level.isClientSide()) {
            int slot = hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND;
            player.openMenu(new SimpleMenuProvider((id, inv, p) -> new AssayersKitMenu(id, inv, slot), kit.getHoverName()));
            level.playSound(null, player.blockPosition(), SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.5F, 1.2F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack kit, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || !other.isEmpty() || !slot.allowModification(player)) return false;
        boolean on = AssayersKits.toggleCollect(kit);
        if (!player.level().isClientSide()) {
            player.sendOverlayMessage(Component.translatable(on ? "message.fulgurum.kit_collect_on" : "message.fulgurum.kit_collect_off"));
        }
        return true;
    }

    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out,
                                TooltipFlag flag) {
        out.accept(Component.translatable(AssayersKits.collecting(stack) ? "tooltip.fulgurum.kit_collect_on" : "tooltip.fulgurum.kit_collect_off")
            .withStyle(ChatFormatting.GRAY));
    }
}
