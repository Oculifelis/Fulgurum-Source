package com.oculifelis.fulgurum.content;

import com.oculifelis.fulgurum.api.SpecimenSlipEvent;
import com.oculifelis.fulgurum.world.JadeInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Fieldbook Press (week 13). A seated Reaction Fieldbook brings the reactions its owner has recorded. Ink sacs fill the
 * ink well; a sheet of paper on the press takes the selected batch of up to {@code max_reactions_per_slip} reactions
 * and comes off as a Specimen Slip. An empty hand steps to the next batch; sneaking with an empty hand takes the
 * Fieldbook back.
 */
public class FieldbookPressBlockEntity extends DeviceBlockEntity implements JadeInfo {
    private ItemStack book = ItemStack.EMPTY;
    private String author = "";
    private List<Identifier> entries = new ArrayList<>();
    private int ink;
    private int batch;

    public FieldbookPressBlockEntity(BlockPos pos, BlockState state) {
        super(FulgurumContent.FIELDBOOK_PRESS_BE.get(), pos, state);
    }

    public boolean hasBook() {
        return !book.isEmpty();
    }

    public int ink() {
        return ink;
    }

    public String author() {
        return author;
    }

    /** Seats a Fieldbook and reads the reactions its owner has recorded. */
    public boolean seat(ServerPlayer player, ItemStack stack) {
        if (hasBook() || !SpecimenSlips.isFieldbook(stack)) return false;
        book = stack.copyWithCount(1);
        author = player.getGameProfile().name();
        entries = new ArrayList<>(SpecimenSlips.known(player));
        batch = 0;
        sync();
        return true;
    }

    /** Fills the ink well from one ink item; false when it is not an ink or the well is full. */
    public boolean addInk(ItemStack stack) {
        int add = SpecimenSlips.inkFrom(stack);
        if (add <= 0 || ink >= SpecimenSlips.inkCap()) return false;
        ink = Math.min(SpecimenSlips.inkCap(), ink + add);
        sync();
        return true;
    }

    public int batches() {
        int per = SpecimenSlips.maxPerSlip();
        return Math.max(1, (entries.size() + per - 1) / per);
    }

    public int batchIndex() {
        return batches() <= 1 ? 0 : Math.floorMod(batch, batches());
    }

    /** The reactions the next slip will carry. */
    public List<Identifier> selected() {
        int per = SpecimenSlips.maxPerSlip();
        int from = batchIndex() * per;
        if (from >= entries.size()) return List.of();
        return List.copyOf(entries.subList(from, Math.min(entries.size(), from + per)));
    }

    public void nextBatch() {
        batch = (batchIndex() + 1) % batches();
        sync();
    }

    /** Stamps one sheet of paper into a slip, or returns EMPTY when the press lacks a book, ink or entries. */
    public ItemStack stamp(ServerPlayer player, ItemStack paper) {
        if (!hasBook() || ink <= 0 || !paper.is(Items.PAPER)) return ItemStack.EMPTY;
        if (player.getGameProfile().name().equals(author)) {
            entries = new ArrayList<>(SpecimenSlips.known(player));
        }
        List<Identifier> picked = selected();
        if (picked.isEmpty()) return ItemStack.EMPTY;
        ItemStack slip = SpecimenSlips.stamp(new ItemStack(FulgurumContent.SPECIMEN_SLIP.get()), picked, author);
        NeoForge.EVENT_BUS.post(new SpecimenSlipEvent.Stamped(player, picked, slip));
        FulgurumLinks.specimenStamped(player, picked);
        ink--;
        if (!player.getAbilities().instabuild) paper.shrink(1);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SQUID_INK, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                worldPosition.getZ() + 0.5, 4, 0.2, 0.05, 0.2, 0.01);
        }
        sync();
        return slip;
    }

    private ItemStack takeBook() {
        ItemStack out = book;
        book = ItemStack.EMPTY;
        author = "";
        entries = new ArrayList<>();
        batch = 0;
        sync();
        return out;
    }

    @Override
    public InteractionResult use(ItemStack stack, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level == null) return InteractionResult.PASS;
        if (SpecimenSlips.isFieldbook(stack)) {
            if (hasBook()) return InteractionResult.PASS;
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (seat((ServerPlayer) player, stack) && !player.getAbilities().instabuild) stack.shrink(1);
            return InteractionResult.SUCCESS;
        }
        if (SpecimenSlips.inkFrom(stack) > 0) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (addInk(stack)) {
                if (!player.getAbilities().instabuild) stack.shrink(1);
            } else {
                player.sendOverlayMessage(Component.translatable("message.fulgurum.press_ink_full"));
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(Items.PAPER)) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (!hasBook()) {
                player.sendOverlayMessage(Component.translatable("message.fulgurum.press_no_book"));
            } else if (ink <= 0) {
                player.sendOverlayMessage(Component.translatable("message.fulgurum.press_no_ink"));
            } else {
                ItemStack slip = stamp((ServerPlayer) player, stack);
                if (slip.isEmpty()) player.sendOverlayMessage(Component.translatable("message.fulgurum.press_nothing"));
                else give(player, slip);
            }
            return InteractionResult.SUCCESS;
        }
        if (!stack.isEmpty() || !hasBook()) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) {
            give(player, takeBook());
        } else {
            nextBatch();
            player.sendOverlayMessage(Component.translatable("message.fulgurum.press_batch", batchIndex() + 1, batches()));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public int comparator() {
        return Math.round(15.0F * ink / SpecimenSlips.inkCap());
    }

    @Override
    public void dropContents() {
        if (hasBook()) drop(takeBook());
    }

    @Override
    public void jadeLines(Consumer<Component> out) {
        if (!hasBook()) {
            out.accept(Component.translatable("jade.fulgurum.press_no_book").withStyle(ChatFormatting.GRAY));
        } else {
            out.accept(Component.translatable("jade.fulgurum.press_author", author));
        }
        out.accept(Component.translatable("jade.fulgurum.press_ink", ink, SpecimenSlips.inkCap()));
        if (!hasBook()) return;
        out.accept(Component.translatable("jade.fulgurum.press_batch", batchIndex() + 1, batches())
            .withStyle(ChatFormatting.AQUA));
        for (Identifier r : selected()) {
            MutableComponent line = Component.literal("- ").append(SpecimenSlips.name(r));
            out.accept(line.withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (!book.isEmpty()) out.store("book", ItemStack.CODEC, book);
        out.putString("author", author);
        out.store("entries", Identifier.CODEC.listOf(), entries);
        out.putInt("ink", ink);
        out.putInt("batch", batch);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        book = in.read("book", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        author = in.getStringOr("author", "");
        entries = new ArrayList<>(in.read("entries", Identifier.CODEC.listOf()).orElse(List.of()));
        ink = in.getIntOr("ink", 0);
        batch = in.getIntOr("batch", 0);
    }
}
