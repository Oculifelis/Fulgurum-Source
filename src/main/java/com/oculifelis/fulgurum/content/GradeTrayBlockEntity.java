package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.api.ShardGradeHelper;
import com.oculifelis.fulgurum.registry.FulgurumItems;
import com.oculifelis.fulgurum.world.JadeInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;

import java.util.function.Consumer;

/** Holds up to six Reaction Shards on display; the comparator reads the sum of their grade values. */
public class GradeTrayBlockEntity extends DeviceBlockEntity implements JadeInfo {
    public static final int SLOTS = 6;
    private final ItemStack[] slots = new ItemStack[SLOTS];

    public GradeTrayBlockEntity(BlockPos pos, BlockState state) {
        super(FulgurumContent.GRADE_TRAY_BE.get(), pos, state);
        java.util.Arrays.fill(slots, ItemStack.EMPTY);
    }

    public ItemStack slot(int i) {
        return slots[i];
    }

    public int count() {
        int n = 0;
        for (ItemStack s : slots) if (!s.isEmpty()) n++;
        return n;
    }

    /** Puts one shard from {@code stack} in the first free slot. */
    public boolean insert(ItemStack stack) {
        if (!stack.is(FulgurumItems.REACTION_SHARD.get())) return false;
        for (int i = 0; i < SLOTS; i++) {
            if (slots[i].isEmpty()) {
                slots[i] = stack.copyWithCount(1);
                sync();
                return true;
            }
        }
        return false;
    }

    public ItemStack takeLast() {
        for (int i = SLOTS - 1; i >= 0; i--) {
            if (!slots[i].isEmpty()) {
                ItemStack out = slots[i];
                slots[i] = ItemStack.EMPTY;
                sync();
                return out;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public InteractionResult use(ItemStack stack, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level == null) return InteractionResult.PASS;
        if (!stack.isEmpty()) {
            if (!stack.is(FulgurumItems.REACTION_SHARD.get())) return InteractionResult.PASS;
            if (!level.isClientSide()) {
                if (insert(stack)) stack.consume(1, player);
                else player.sendOverlayMessage(Component.translatable("message.fulgurum.tray_full"));
            }
            return InteractionResult.SUCCESS;
        }
        if (!level.isClientSide()) {
            ItemStack out = takeLast();
            if (!out.isEmpty()) give(player, out);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public int comparator() {
        int sum = 0;
        for (ItemStack s : slots) if (!s.isEmpty()) sum += ShardGradeHelper.value(ShardGradeHelper.getGrade(s));
        return Math.min(15, sum);
    }

    @Override
    public void dropContents() {
        for (int i = 0; i < SLOTS; i++) {
            drop(slots[i]);
            slots[i] = ItemStack.EMPTY;
        }
    }

    @Override
    public void jadeLines(Consumer<Component> out) {
        int[] counts = new int[3];
        for (ItemStack s : slots) if (!s.isEmpty()) counts[ShardGradeHelper.index(ShardGradeHelper.getGrade(s))]++;
        out.accept(Component.translatable("jade.fulgurum.tray", count(), SLOTS));
        for (int g = 2; g >= 0; g--) {
            if (counts[g] > 0) {
                out.accept(Component.translatable("jade.fulgurum.tray_grade",
                    Component.translatable("grade.fulgurum." + ShardGradeHelper.ORDER.get(g)), counts[g]));
            }
        }
        out.accept(Component.translatable("jade.fulgurum.signal", comparator()));
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        for (int i = 0; i < SLOTS; i++) {
            if (!slots[i].isEmpty()) out.store("slot" + i, ItemStack.CODEC, slots[i]);
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        for (int i = 0; i < SLOTS; i++) slots[i] = in.read("slot" + i, ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }
}
