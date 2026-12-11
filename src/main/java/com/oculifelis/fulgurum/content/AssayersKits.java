package com.oculifelis.fulgurum.content;

import com.fundamentum.guide.book.GuideBooks;
import com.oculifelis.fulgurum.Fulgurum;
import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.TriState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

/**
 * Assayer's Kit (week 25). Nine slots: the first few hold instruments (one each), the rest are specimen tubes that
 * hold one kind of specimen each. Shards caught by a rod or picked up from the ground top up a tube that already holds
 * the same specimen, while the kit's collect toggle is on.
 */
public final class AssayersKits {
    private static final Rules R = Rules.ASSAYERS_KIT;
    public static final int SIZE = 9;
    public static final TagKey<Item> INSTRUMENTS = TagKey.create(Registries.ITEM, Fulgurum.id("kit_instruments"));
    public static final TagKey<Item> SPECIMENS = TagKey.create(Registries.ITEM, Fulgurum.id("kit_specimens"));

    private AssayersKits() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(AssayersKits::onPickup);
    }

    public static int instrumentSlots() {
        return Math.max(0, Math.min(SIZE, R.i("instrument_slots", 3)));
    }

    public static int specimenSlots() {
        return Math.max(0, Math.min(SIZE - instrumentSlots(), R.i("specimen_slots", 6)));
    }

    public static boolean isKit(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof AssayersKitItem;
    }

    public static boolean isInstrument(ItemStack stack) {
        return !stack.isEmpty() && !isKit(stack) && (stack.is(INSTRUMENTS) || SpecimenSlips.isFieldbook(stack));
    }

    public static boolean isSpecimen(ItemStack stack) {
        return !stack.isEmpty() && !isKit(stack) && stack.is(SPECIMENS);
    }

    /** Whether kit slot {@code i} accepts {@code stack}. Slots past the instrument and specimen counts stay shut. */
    public static boolean accepts(int i, ItemStack stack) {
        if (stack.isEmpty()) return true;
        if (isKit(stack) && R.b("forbid_nested_kits", true)) return false;
        int instr = instrumentSlots();
        if (i < instr) return isInstrument(stack);
        if (i < instr + specimenSlots()) return isSpecimen(stack);
        return false;
    }

    public static int slotLimit(int i, ItemStack stack) {
        return i < instrumentSlots() ? 1 : Math.min(64, stack.getMaxStackSize());
    }

    public static NonNullList<ItemStack> read(ItemStack kit) {
        NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        kit.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
        return items;
    }

    public static void write(ItemStack kit, NonNullList<ItemStack> items) {
        kit.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
    }

    public static boolean collecting(ItemStack kit) {
        return kit.getOrDefault(FulgurumComponents.KIT_COLLECT.get(), true);
    }

    public static boolean toggleCollect(ItemStack kit) {
        boolean on = !collecting(kit);
        kit.set(FulgurumComponents.KIT_COLLECT.get(), on);
        return on;
    }

    /** The fieldbook seated in a kit's instrument slots, or empty. */
    public static ItemStack seatedFieldbook(ItemStack kit) {
        NonNullList<ItemStack> items = read(kit);
        for (int i = 0; i < instrumentSlots(); i++) {
            if (SpecimenSlips.isFieldbook(items.get(i))) return items.get(i);
        }
        return ItemStack.EMPTY;
    }

    /** Whether a fieldbook seated in any carried kit counts for discovery. */
    public static boolean hasSeatedFieldbook(Player player) {
        if (!R.b("allow_seated_fieldbook_discovery", true)) return false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (isKit(s) && !seatedFieldbook(s).isEmpty()) return true;
        }
        return false;
    }

    /** Opens a seated fieldbook on the client. Returns false when the kit holds none. */
    public static boolean openSeatedFieldbook(ItemStack kit) {
        ItemStack book = seatedFieldbook(kit);
        if (book.isEmpty()) return false;
        GuideBooks.open(GuideBooks.BOOK.get(book));
        return true;
    }

    /**
     * Moves as much of {@code incoming} as fits into tubes of the player's kits that already hold the same specimen.
     * Shrinks {@code incoming} and returns the number moved. A kit open in a menu right now is left alone.
     */
    public static int absorb(Player player, ItemStack incoming) {
        if (!R.b("auto_collect_picked_shards", true) || !isSpecimen(incoming)) return 0;
        ItemStack open = player.containerMenu instanceof AssayersKitMenu m ? m.kit() : ItemStack.EMPTY;
        int moved = 0;
        int instr = instrumentSlots();
        int end = instr + specimenSlots();
        for (int i = 0; i < player.getInventory().getContainerSize() && !incoming.isEmpty(); i++) {
            ItemStack kit = player.getInventory().getItem(i);
            if (!isKit(kit) || kit == open || !collecting(kit)) continue;
            NonNullList<ItemStack> items = read(kit);
            boolean changed = false;
            for (int j = instr; j < end && !incoming.isEmpty(); j++) {
                ItemStack tube = items.get(j);
                if (tube.isEmpty() || !ItemStack.isSameItemSameComponents(tube, incoming)) continue;
                int room = slotLimit(j, tube) - tube.getCount();
                if (room <= 0) continue;
                int n = Math.min(room, incoming.getCount());
                tube.grow(n);
                incoming.shrink(n);
                moved += n;
                changed = true;
            }
            if (changed) write(kit, items);
        }
        return moved;
    }

    private static void onPickup(ItemEntityPickupEvent.Pre event) {
        Player player = event.getPlayer();
        if (player.level().isClientSide()) return;
        ItemEntity entity = event.getItemEntity();
        if (entity.hasPickUpDelay() || event.canPickup() == TriState.FALSE) return;
        if (entity.getTarget() != null && !entity.getTarget().equals(player.getUUID())) return;
        ItemStack left = entity.getItem().copy();
        int moved = absorb(player, left);
        if (moved <= 0) return;
        player.take(entity, moved);
        if (left.isEmpty()) {
            entity.discard();
            event.setCanPickup(TriState.FALSE);
        } else {
            entity.setItem(left);
        }
    }
}
