package com.oculifelis.fulgurum.content;

import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The Assayer's Kit menu, laid out like a one-row chest so the vanilla screen shows it. The kit's own inventory slot is
 * locked while the menu is open, and every kit slot checks what it takes.
 */
public class AssayersKitMenu extends AbstractContainerMenu {
    private final Inventory inventory;
    private final int kitSlot;
    private final ItemStack kit;
    private final KitContainer container;

    public AssayersKitMenu(int id, Inventory inventory, int kitSlot) {
        super(MenuType.GENERIC_9x1, id);
        this.inventory = inventory;
        this.kitSlot = kitSlot;
        this.kit = inventory.getItem(kitSlot);
        this.container = new KitContainer(kit);
        for (int i = 0; i < AssayersKits.SIZE; i++) {
            addSlot(new KitSlot(container, i, 8 + i * 18, 18));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new LockSlot(inventory, col + row * 9 + 9, 8 + col * 18, 50 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new LockSlot(inventory, col, 8 + col * 18, 108));
        }
    }

    public ItemStack kit() {
        return kit;
    }

    public Container kitContainer() {
        return container;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.getInventory() == inventory && inventory.getItem(kitSlot) == kit && AssayersKits.isKit(kit);
    }

    @Override
    public void clicked(int slotId, int button, ContainerInput input, Player player) {
        if (input == ContainerInput.SWAP && button == kitSlot) return;
        super.clicked(slotId, button, input, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int size = AssayersKits.SIZE;
        if (index < size) {
            if (!moveItemStackTo(stack, size, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            int instr = AssayersKits.instrumentSlots();
            int end = instr + AssayersKits.specimenSlots();
            boolean ok = AssayersKits.isInstrument(stack) ? moveItemStackTo(stack, 0, instr, false)
                : AssayersKits.isSpecimen(stack) && moveItemStackTo(stack, instr, end, false);
            if (!ok) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    /** Kit slots backed by the kit's container component. */
    private static final class KitContainer extends SimpleContainer {
        private final ItemStack kit;
        private boolean loading = true;

        KitContainer(ItemStack kit) {
            super(AssayersKits.SIZE);
            this.kit = kit;
            NonNullList<ItemStack> items = AssayersKits.read(kit);
            for (int i = 0; i < AssayersKits.SIZE; i++) setItem(i, items.get(i));
            loading = false;
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return AssayersKits.accepts(slot, stack);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (loading || !AssayersKits.isKit(kit)) return;
            NonNullList<ItemStack> items = NonNullList.withSize(AssayersKits.SIZE, ItemStack.EMPTY);
            for (int i = 0; i < AssayersKits.SIZE; i++) items.set(i, getItem(i).copy());
            AssayersKits.write(kit, items);
        }
    }

    private static final class KitSlot extends Slot {
        KitSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return AssayersKits.accepts(getContainerSlot(), stack);
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return AssayersKits.slotLimit(getContainerSlot(), stack);
        }
    }

    /** A player inventory slot that holds still when it carries the open kit. */
    private final class LockSlot extends Slot {
        LockSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        private boolean locked() {
            return getContainerSlot() == kitSlot;
        }

        @Override
        public boolean mayPickup(Player player) {
            return !locked() && super.mayPickup(player);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !locked() && super.mayPlace(stack);
        }
    }
}
