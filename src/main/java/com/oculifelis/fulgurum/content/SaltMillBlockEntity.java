package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.registry.FulgurumItems;
import com.oculifelis.fulgurum.world.JadeInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;

import java.util.function.Consumer;

/**
 * Salt Mill (week 15). Holds one stack of a single Reaction Salt. Each salt ground covers {@code meals_per_salt} meals;
 * leftover uses of a ground pinch stay in the mill and are spent first. A player seasons up to
 * {@code max_meals_per_click} meals per use. Hoppers feed salt and food in from the top or sides and pull seasoned food
 * from the bottom.
 */
public class SaltMillBlockEntity extends DeviceBlockEntity implements JadeInfo, WorldlyContainer {
    public static final int SALT = 0, FOOD = 1, OUT = 2;
    private static final int[] IN_SLOTS = {SALT, FOOD};
    private static final int[] OUT_SLOTS = {OUT};
    private ItemStack salt = ItemStack.EMPTY;
    private ItemStack food = ItemStack.EMPTY;
    private ItemStack out = ItemStack.EMPTY;
    private int partial;
    private Identifier pinch;

    public SaltMillBlockEntity(BlockPos pos, BlockState state) {
        super(FulgurumContent.SALT_MILL_BE.get(), pos, state);
    }

    public ItemStack salt() {
        return salt;
    }

    public int partial() {
        return partial;
    }

    /** The reaction the next meal gets: the leftover pinch first, then the loaded salt. */
    public Identifier nextReaction() {
        if (partial > 0 && pinch != null) return pinch;
        return salt.isEmpty() ? null : FulgurumItems.reactionId(salt);
    }

    /** Meals the mill can season with one reaction before it needs more salt. */
    public int mealsReady() {
        Identifier r = nextReaction();
        if (r == null) return 0;
        int uses = partial > 0 ? partial : 0;
        if (!salt.isEmpty() && r.equals(FulgurumItems.reactionId(salt))) uses += salt.getCount() * Seasoning.mealsPerSalt();
        return uses;
    }

    public boolean canLoad(ItemStack stack) {
        if (!Seasoning.isSalt(stack)) return false;
        return salt.isEmpty() || (ItemStack.isSameItemSameComponents(salt, stack) && salt.getCount() < salt.getMaxStackSize());
    }

    /** Loads as much of the stack as fits; returns how many went in. */
    public int load(ItemStack stack) {
        if (!canLoad(stack)) return 0;
        int n = salt.isEmpty() ? stack.getCount() : Math.min(stack.getCount(), salt.getMaxStackSize() - salt.getCount());
        if (salt.isEmpty()) salt = stack.copyWithCount(n);
        else salt.grow(n);
        sync();
        return n;
    }

    /** Swaps the loaded salt for another stack; returns what was in the mill. */
    public ItemStack swapSalt(ItemStack in) {
        ItemStack old = salt;
        salt = in;
        sync();
        return old;
    }

    public ItemStack takeSalt() {
        return swapSalt(ItemStack.EMPTY);
    }

    /** Seasons up to {@code limit} meals from the stack and returns them; the food stack is not changed. */
    public ItemStack grind(ItemStack meal, int limit) {
        if (!Seasoning.seasonable(meal)) return ItemStack.EMPTY;
        Identifier r = nextReaction();
        if (r == null) return ItemStack.EMPTY;
        int batch = Math.min(Math.min(meal.getCount(), limit), mealsReady());
        if (batch <= 0) return ItemStack.EMPTY;
        int fromPartial = Math.min(batch, partial);
        int rest = batch - fromPartial;
        int per = Seasoning.mealsPerSalt();
        int salts = (rest + per - 1) / per;
        partial = partial - fromPartial + salts * per - rest;
        if (salts > 0) salt.shrink(salts);
        if (salt.isEmpty()) salt = ItemStack.EMPTY;
        pinch = partial > 0 ? r : null;
        sync();
        return Seasoning.season(meal, r, batch);
    }

    @Override
    public boolean ticks() {
        return true;
    }

    @Override
    public void serverTick() {
        if (level == null || food.isEmpty() || level.getGameTime() % 10 != 0) return;
        Identifier r = nextReaction();
        if (r == null) return;
        if (!out.isEmpty() && !ItemStack.isSameItemSameComponents(out, Seasoning.season(food, r, 1))) return;
        int room = out.isEmpty() ? food.getMaxStackSize() : out.getMaxStackSize() - out.getCount();
        if (room <= 0) return;
        ItemStack done = grind(food, Math.min(room, Seasoning.maxPerClick()));
        if (done.isEmpty()) return;
        if (out.isEmpty()) out = done;
        else out.grow(done.getCount());
        food.shrink(done.getCount());
        if (food.isEmpty()) food = ItemStack.EMPTY;
        sync();
    }

    @Override
    public InteractionResult use(ItemStack stack, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level == null) return InteractionResult.PASS;
        boolean free = player.getAbilities().instabuild;
        if (Seasoning.isSalt(stack)) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            int n = load(stack);
            if (n == 0) player.sendOverlayMessage(Component.translatable("message.fulgurum.mill_salt_mismatch"));
            else if (!free) stack.shrink(n);
            return InteractionResult.SUCCESS;
        }
        if (Seasoning.seasonable(stack)) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            ItemStack done = grind(stack, Seasoning.maxPerClick());
            if (done.isEmpty()) {
                player.sendOverlayMessage(Component.translatable("message.fulgurum.mill_empty"));
                return InteractionResult.SUCCESS;
            }
            if (!free) stack.shrink(done.getCount());
            int count = done.getCount();
            if (stack.isEmpty()) player.setItemInHand(hand, done);
            else give(player, done);
            level.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.4F, 1.6F);
            player.sendOverlayMessage(Component.translatable("message.fulgurum.mill_seasoned", count));
            return InteractionResult.SUCCESS;
        }
        if (!stack.isEmpty()) return InteractionResult.PASS;
        if (!player.isShiftKeyDown()) return InteractionResult.PASS;
        if (salt.isEmpty() && food.isEmpty() && out.isEmpty()) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!out.isEmpty()) {
            give(player, out);
            out = ItemStack.EMPTY;
        }
        if (!food.isEmpty()) {
            give(player, food);
            food = ItemStack.EMPTY;
        }
        if (!salt.isEmpty()) give(player, takeSalt());
        sync();
        return InteractionResult.SUCCESS;
    }

    @Override
    public int comparator() {
        if (salt.isEmpty()) return partial > 0 ? 1 : 0;
        return 1 + Math.round(14.0F * salt.getCount() / salt.getMaxStackSize());
    }

    @Override
    public void dropContents() {
        drop(salt);
        drop(food);
        drop(out);
        salt = food = out = ItemStack.EMPTY;
    }

    @Override
    public void jadeLines(Consumer<Component> lines) {
        if (salt.isEmpty() && partial == 0) {
            lines.accept(Component.translatable("jade.fulgurum.mill_empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        if (!salt.isEmpty()) lines.accept(Component.translatable("jade.fulgurum.mill_salt", salt.getHoverName(), salt.getCount()));
        lines.accept(Component.translatable("jade.fulgurum.mill_meals", mealsReady()).withStyle(ChatFormatting.AQUA));
    }

    // Hopper access

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? OUT_SLOTS : IN_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side != Direction.DOWN && canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side == Direction.DOWN && slot == OUT;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SALT) return canLoad(stack);
        if (slot == FOOD) return Seasoning.seasonable(stack) && (food.isEmpty() || ItemStack.isSameItemSameComponents(food, stack));
        return false;
    }

    @Override
    public int getContainerSize() {
        return 3;
    }

    @Override
    public boolean isEmpty() {
        return salt.isEmpty() && food.isEmpty() && out.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return switch (slot) {
            case SALT -> salt;
            case FOOD -> food;
            case OUT -> out;
            default -> ItemStack.EMPTY;
        };
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack s = getItem(slot);
        if (s.isEmpty() || amount <= 0) return ItemStack.EMPTY;
        ItemStack split = s.split(amount);
        if (s.isEmpty()) setItem(slot, ItemStack.EMPTY);
        else sync();
        return split;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack s = getItem(slot);
        setItem(slot, ItemStack.EMPTY);
        return s;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        switch (slot) {
            case SALT -> salt = stack;
            case FOOD -> food = stack;
            case OUT -> out = stack;
            default -> {
                return;
            }
        }
        sync();
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        salt = food = out = ItemStack.EMPTY;
        partial = 0;
        pinch = null;
        sync();
    }

    @Override
    protected void saveAdditional(ValueOutput o) {
        super.saveAdditional(o);
        if (!salt.isEmpty()) o.store("salt", ItemStack.CODEC, salt);
        if (!food.isEmpty()) o.store("food", ItemStack.CODEC, food);
        if (!out.isEmpty()) o.store("out", ItemStack.CODEC, out);
        o.putInt("partial_uses", partial);
        if (pinch != null) o.putString("pinch", pinch.toString());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        salt = in.read("salt", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        food = in.read("food", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        out = in.read("out", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        partial = in.getIntOr("partial_uses", 0);
        String p = in.getStringOr("pinch", "");
        pinch = p.isEmpty() ? null : Identifier.tryParse(p);
    }
}
