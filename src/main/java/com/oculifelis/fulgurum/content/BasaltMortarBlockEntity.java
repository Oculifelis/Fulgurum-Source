package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.api.ShardGradeHelper;
import com.oculifelis.fulgurum.data.FulgurumTables;
import com.oculifelis.fulgurum.data.MortarRecipe;
import com.oculifelis.fulgurum.data.Rules;
import com.oculifelis.fulgurum.registry.FulgurumComponents;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import com.oculifelis.fulgurum.world.JadeInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * A basalt bowl that grinds what the mortar_grinding table names, a few pestle strokes per item. Reaction Shards give
 * one to three Reaction Salt by grade. Hoppers feed the bowl from above or the sides and pull finished salt from below.
 * A seated pestle grinds one stroke per rising redstone pulse.
 */
public class BasaltMortarBlockEntity extends DeviceBlockEntity implements JadeInfo, WorldlyContainer {
    private static final int[] TOP = {0};
    private static final int[] BOTTOM = {1};

    private ItemStack input = ItemStack.EMPTY;
    private ItemStack output = ItemStack.EMPTY;
    private ItemStack pestle = ItemStack.EMPTY;
    private int strokes;
    private boolean powered;
    private long lastPulse = Long.MIN_VALUE / 2;

    public BasaltMortarBlockEntity(BlockPos pos, BlockState state) {
        super(FulgurumContent.BASALT_MORTAR_BE.get(), pos, state);
    }

    public ItemStack input() {
        return input;
    }

    public ItemStack output() {
        return output;
    }

    public ItemStack pestle() {
        return pestle;
    }

    public int strokes() {
        return strokes;
    }

    /** True when the table has a grind for this item and the bowl is empty or holds the same thing. */
    public boolean accepts(ItemStack stack) {
        if (stack.isEmpty() || stack.is(FulgurumContent.STONE_PESTLE.get())) return false;
        if (FulgurumTables.findMortarRecipe(stack).isEmpty()) return false;
        return input.isEmpty() || ItemStack.isSameItemSameComponents(input, stack);
    }

    /** Moves as much of {@code stack} as fits into the bowl. Returns how many moved. */
    public int insertInput(ItemStack stack) {
        if (!accepts(stack)) return 0;
        int room = (input.isEmpty() ? stack.getMaxStackSize() : input.getMaxStackSize() - input.getCount());
        int n = Math.min(room, stack.getCount());
        if (n <= 0) return 0;
        if (input.isEmpty()) input = stack.copyWithCount(n);
        else input.grow(n);
        stack.shrink(n);
        sync();
        return n;
    }

    /** Seats a pestle for redstone grinding. */
    public boolean seat(ItemStack stack) {
        if (!pestle.isEmpty() || !stack.is(FulgurumContent.STONE_PESTLE.get())) return false;
        pestle = stack.copyWithCount(1);
        stack.shrink(1);
        sync();
        return true;
    }

    /** What one finished grind of {@code in} gives: the table result, scaled by shard grade and keeping the reaction. */
    public static ItemStack result(MortarRecipe recipe, ItemStack in) {
        Optional<Item> item = BuiltInRegistries.ITEM.getOptional(recipe.resultItem());
        if (item.isEmpty()) return ItemStack.EMPTY;
        int count = recipe.resultCount();
        if (recipe.scaleByGrade()) count *= Math.max(1, ShardGradeHelper.saltYield(ShardGradeHelper.getGrade(in)));
        ItemStack out = new ItemStack(item.get(), Math.max(1, count));
        Identifier reaction = in.get(FulgurumComponents.REACTION_ID.get());
        if (reaction != null) out.set(FulgurumComponents.REACTION_ID.get(), reaction);
        return out;
    }

    private boolean fits(ItemStack result) {
        if (output.isEmpty()) return result.getCount() <= result.getMaxStackSize();
        return ItemStack.isSameItemSameComponents(output, result)
            && output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    /** True when the next finished grind has nowhere to go, so strokes stop until the output is emptied. */
    public boolean blocked() {
        if (input.isEmpty()) return false;
        Optional<MortarRecipe> r = FulgurumTables.findMortarRecipe(input);
        return r.isPresent() && !fits(result(r.get(), input));
    }

    /**
     * One pestle stroke. Every {@code strokes_required} strokes one input item turns into its result and the pestle
     * loses {@code pestle_damage} durability when {@code wear} is set. Returns false when nothing was ground.
     */
    public boolean stroke(ItemStack tool, boolean wear) {
        if (level == null || input.isEmpty() || tool.isEmpty()) return false;
        Optional<MortarRecipe> found = FulgurumTables.findMortarRecipe(input);
        if (found.isEmpty()) return false;
        MortarRecipe recipe = found.get();
        ItemStack result = result(recipe, input);
        if (result.isEmpty() || !fits(result)) return false;
        strokes++;
        level.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.4F,
            0.8F + level.getRandom().nextFloat() * 0.3F);
        if (strokes >= recipe.strokes()) {
            strokes = 0;
            if (output.isEmpty()) output = result;
            else output.grow(result.getCount());
            input.shrink(1);
            if (input.isEmpty()) input = ItemStack.EMPTY;
            if (wear && wear(tool, recipe.pestleDamage())) {
                level.playSound(null, worldPosition, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 0.8F, 1.4F);
            }
        }
        sync();
        return true;
    }

    /** Wears the pestle; returns true when it broke. */
    private static boolean wear(ItemStack tool, int amount) {
        if (amount <= 0 || !tool.isDamageableItem()) return false;
        int d = tool.getDamageValue() + amount;
        if (d >= tool.getMaxDamage()) {
            tool.shrink(1);
            return true;
        }
        tool.setDamageValue(d);
        return false;
    }

    /** Called on neighbour changes. A rising edge, at most once per cooldown, makes the seated pestle stroke once. */
    public void redstone(boolean on) {
        if (level == null) return;
        if (on && !powered) {
            long now = level.getGameTime();
            if (now - lastPulse >= Math.max(0, Rules.MORTAR.i("pulse_cooldown_ticks", 20))) {
                lastPulse = now;
                if (!pestle.isEmpty()) {
                    stroke(pestle, true);
                    if (pestle.isEmpty()) pestle = ItemStack.EMPTY;
                }
            }
        }
        if (powered != on) {
            powered = on;
            setChanged();
        }
    }

    @Override
    public InteractionResult use(ItemStack stack, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level == null) return InteractionResult.PASS;
        boolean sneak = player.isShiftKeyDown();
        if (stack.is(FulgurumContent.STONE_PESTLE.get())) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (sneak) {
                ItemStack seat = player.getAbilities().instabuild ? stack.copy() : stack;
                if (!seat(seat)) return InteractionResult.FAIL;
                level.playSound(null, worldPosition, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
                return InteractionResult.SUCCESS;
            }
            if (stroke(stack, !player.getAbilities().instabuild)) return InteractionResult.SUCCESS;
            if (blocked()) player.sendOverlayMessage(Component.translatable("message.fulgurum.mortar_blocked"));
            return InteractionResult.FAIL;
        }
        if (!stack.isEmpty()) {
            if (!accepts(stack)) return InteractionResult.PASS;
            if (!level.isClientSide()) {
                ItemStack from = player.getAbilities().instabuild ? stack.copy() : stack;
                insertInput(from);
            }
            return InteractionResult.SUCCESS;
        }
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (sneak && !pestle.isEmpty()) {
            give(player, pestle);
            pestle = ItemStack.EMPTY;
        } else if (!output.isEmpty()) {
            give(player, output);
            output = ItemStack.EMPTY;
        } else if (!input.isEmpty()) {
            give(player, input);
            input = ItemStack.EMPTY;
            strokes = 0;
        } else {
            return InteractionResult.PASS;
        }
        sync();
        return InteractionResult.SUCCESS;
    }

    @Override
    public int comparator() {
        if (output.isEmpty()) return 0;
        return Math.max(1, (int) Math.floor(15.0 * output.getCount() / Math.max(1, output.getMaxStackSize())));
    }

    @Override
    public void dropContents() {
        drop(input);
        drop(output);
        drop(pestle);
        input = ItemStack.EMPTY;
        output = ItemStack.EMPTY;
        pestle = ItemStack.EMPTY;
    }

    @Override
    public void jadeLines(Consumer<Component> out) {
        if (!input.isEmpty()) {
            out.accept(Component.translatable("jade.fulgurum.mortar_input", input.getCount(), input.getHoverName()));
            if (ShardGradeHelper.hasGrade(input)) {
                out.accept(Component.translatable("jade.fulgurum.mortar_grade",
                    Component.translatable("grade.fulgurum." + ShardGradeHelper.getGrade(input))));
            }
            int need = FulgurumTables.findMortarRecipe(input).map(MortarRecipe::strokes).orElse(4);
            out.accept(Component.translatable("jade.fulgurum.mortar_strokes", strokes, need));
        }
        if (!output.isEmpty()) {
            out.accept(Component.translatable("jade.fulgurum.mortar_output", output.getCount(), output.getHoverName()));
        }
        if (pestle.isEmpty()) {
            out.accept(Component.translatable("jade.fulgurum.mortar_no_pestle"));
        } else {
            out.accept(Component.translatable("jade.fulgurum.mortar_pestle",
                pestle.getMaxDamage() - pestle.getDamageValue(), pestle.getMaxDamage()));
        }
    }

    // Container: slot 0 is the bowl, slot 1 the finished output. Hoppers fill slot 0 and empty slot 1 from below.

    @Override
    public int getContainerSize() {
        return 2;
    }

    @Override
    public boolean isEmpty() {
        return input.isEmpty() && output.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot == 0 ? input : slot == 1 ? output : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack s = getItem(slot);
        if (s.isEmpty() || amount <= 0) return ItemStack.EMPTY;
        ItemStack out = s.split(amount);
        if (s.isEmpty()) setSlot(slot, ItemStack.EMPTY);
        sync();
        return out;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack s = getItem(slot);
        setSlot(slot, ItemStack.EMPTY);
        return s;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        setSlot(slot, stack);
        sync();
    }

    private void setSlot(int slot, ItemStack stack) {
        if (slot == 0) {
            if (stack.isEmpty() || !ItemStack.isSameItemSameComponents(stack, input)) strokes = 0;
            input = stack;
        } else if (slot == 1) {
            output = stack;
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        input = ItemStack.EMPTY;
        output = ItemStack.EMPTY;
        strokes = 0;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 && accepts(stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? BOTTOM : TOP;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side != Direction.DOWN && canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == 1 && side == Direction.DOWN;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (!input.isEmpty()) out.store("input", ItemStack.CODEC, input);
        if (!output.isEmpty()) out.store("output", ItemStack.CODEC, output);
        if (!pestle.isEmpty()) out.store("pestle", ItemStack.CODEC, pestle);
        out.putInt("strokes", strokes);
        out.putBoolean("powered", powered);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        input = in.read("input", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        output = in.read("output", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        pestle = in.read("pestle", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        strokes = in.getIntOr("strokes", 0);
        powered = in.getBooleanOr("powered", false);
    }
}
