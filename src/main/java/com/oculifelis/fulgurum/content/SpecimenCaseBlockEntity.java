package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.world.JadeInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Specimen Case (week 13). Holds up to four stamped Specimen Slips. A slip in hand goes in; an empty hand records every
 * reaction on every slip shown (with a Fieldbook in the inventory); sneaking with an empty hand takes the last slip out.
 */
public class SpecimenCaseBlockEntity extends DeviceBlockEntity implements JadeInfo {
    public static final int CAPACITY = 4;
    private final List<ItemStack> slips = new ArrayList<>();

    public SpecimenCaseBlockEntity(BlockPos pos, BlockState state) {
        super(FulgurumContent.SPECIMEN_CASE_BE.get(), pos, state);
    }

    public int count() {
        return slips.size();
    }

    public boolean insert(ItemStack stack) {
        if (slips.size() >= CAPACITY || SpecimenSlips.record(stack) == null) return false;
        slips.add(stack.copyWithCount(1));
        changed();
        return true;
    }

    public ItemStack takeLast() {
        if (slips.isEmpty()) return ItemStack.EMPTY;
        ItemStack out = slips.remove(slips.size() - 1);
        changed();
        return out;
    }

    /** Every distinct reaction on the slips shown, in slip order. */
    public Set<Identifier> reactions() {
        Set<Identifier> out = new LinkedHashSet<>();
        for (ItemStack s : slips) {
            SlipRecord rec = SpecimenSlips.record(s);
            if (rec != null) out.addAll(rec.reactions());
        }
        return out;
    }

    /** Records every reaction shown that the player lacks; returns how many were new. */
    public int studyAll(ServerPlayer player) {
        return SpecimenSlips.study(player, reactions());
    }

    private void changed() {
        if (level != null && !level.isClientSide()) {
            BlockState s = getBlockState();
            if (s.hasProperty(SpecimenCaseBlock.SLIPS) && s.getValue(SpecimenCaseBlock.SLIPS) != slips.size()) {
                level.setBlock(worldPosition, s.setValue(SpecimenCaseBlock.SLIPS, slips.size()), 3);
            }
        }
        sync();
    }

    @Override
    public InteractionResult use(ItemStack stack, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level == null) return InteractionResult.PASS;
        if (SpecimenSlips.record(stack) != null) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (insert(stack)) {
                if (!player.getAbilities().instabuild) stack.shrink(1);
            } else {
                player.sendOverlayMessage(Component.translatable("message.fulgurum.case_full"));
            }
            return InteractionResult.SUCCESS;
        }
        if (!stack.isEmpty() || slips.isEmpty()) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) {
            give(player, takeLast());
            return InteractionResult.SUCCESS;
        }
        if (!SpecimenSlips.hasFieldbook(player)) {
            player.sendOverlayMessage(Component.translatable("message.fulgurum.slip_needs_fieldbook"));
            return InteractionResult.SUCCESS;
        }
        SpecimenSlips.report(player, studyAll((ServerPlayer) player));
        return InteractionResult.SUCCESS;
    }

    @Override
    public int comparator() {
        return slips.size();
    }

    @Override
    public void dropContents() {
        for (ItemStack s : slips) drop(s);
        slips.clear();
    }

    @Override
    public void jadeLines(Consumer<Component> out) {
        out.accept(Component.translatable("jade.fulgurum.case_slips", slips.size(), CAPACITY));
        for (Identifier r : reactions()) {
            out.accept(Component.literal("- ").append(SpecimenSlips.name(r)).withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.store("slips", ItemStack.CODEC.listOf(), List.copyOf(slips));
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        slips.clear();
        slips.addAll(in.read("slips", ItemStack.CODEC.listOf()).orElse(List.of()));
    }
}
